package com.example.personalaccountant.data.backup

import androidx.room.withTransaction
import com.example.personalaccountant.data.Account
import com.example.personalaccountant.data.AccountType
import com.example.personalaccountant.data.AppDatabase
import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.CapturedTransactionStatus
import com.example.personalaccountant.data.ClassificationRule
import com.example.personalaccountant.data.CreditCardCharge
import com.example.personalaccountant.data.CreditCardChargeStatus
import com.example.personalaccountant.data.DebtTransaction
import com.example.personalaccountant.data.DebtTransactionType
import com.example.personalaccountant.data.FixedPaymentStatus
import com.example.personalaccountant.data.FixedTransactionRule
import com.example.personalaccountant.data.MonthlyPaymentInstance
import com.example.personalaccountant.data.Person
import com.example.personalaccountant.data.Transaction
import com.example.personalaccountant.data.TransactionSourceType
import com.example.personalaccountant.data.TransactionType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import org.json.JSONObject

@Singleton
class BackupImporter @Inject constructor(
    private val database: AppDatabase
) {
    fun preview(json: String): BackupPreview = parse(json).preview

    suspend fun importJson(json: String, mode: BackupImportMode): BackupImportResult {
        val backup = parse(json)
        return when (mode) {
            BackupImportMode.REPLACE -> replaceAll(backup)
            BackupImportMode.MERGE -> merge(backup)
        }
    }

    private suspend fun replaceAll(backup: BackupData): BackupImportResult {
        return database.withTransaction {
            clearFinancialTables()

            backup.accounts.forEach { database.accountDao().insert(it) }
            backup.transactions.forEach { database.transactionDao().insert(it) }
            backup.persons.forEach { database.personDao().insert(it) }
            backup.debtTransactions.forEach { database.debtTransactionDao().insert(it) }
            backup.fixedRules.forEach { database.fixedTransactionDao().insertRule(it) }
            backup.fixedInstances.forEach { database.fixedTransactionDao().insertInstance(it) }
            backup.creditCardCharges.forEach { database.creditCardChargeDao().insert(it) }
            backup.capturedTransactions.forEach { database.capturedTransactionDao().insert(it) }
            backup.classificationRules.forEach { database.classificationRuleDao().insert(it) }
            recalculatePersonBalances()

            BackupImportResult(
                mode = BackupImportMode.REPLACE,
                importedAccounts = backup.accounts.size,
                importedTransactions = backup.transactions.size,
                importedPersons = backup.persons.size,
                importedDebtTransactions = backup.debtTransactions.size,
                importedFixedRules = backup.fixedRules.size,
                importedFixedInstances = backup.fixedInstances.size,
                importedCreditCardCharges = backup.creditCardCharges.size,
                importedCapturedTransactions = backup.capturedTransactions.size,
                importedClassificationRules = backup.classificationRules.size,
                skippedDuplicates = 0
            )
        }
    }

    private suspend fun merge(backup: BackupData): BackupImportResult {
        return database.withTransaction {
            val existingAccounts = database.accountDao().getAllAccounts().first()
            val existingPersons = database.personDao().getAllPersons().first()
            val existingTransactions = database.transactionDao().getAllTransactions().first()
            val existingDebts = database.debtTransactionDao().getAllTransactions().first()

            val accountIdMap = mutableMapOf<Int, Int>()
            val personIdMap = mutableMapOf<Int, Int>()
            val fixedRuleIdMap = mutableMapOf<Int, Int>()
            val newlyImportedAccountIds = mutableSetOf<Int>()
            var importedAccounts = 0
            var importedPersons = 0
            var importedTransactions = 0
            var importedDebts = 0
            var importedRules = 0
            var importedInstances = 0
            var importedCharges = 0
            var importedCaptured = 0
            var importedClassificationRules = 0
            var skipped = 0

            backup.accounts.forEach { account ->
                val existing = existingAccounts.firstOrNull { it.name == account.name && it.type == account.type }
                if (existing != null) {
                    accountIdMap[account.id] = existing.id
                    skipped++
                } else {
                    val newId = database.accountDao().insert(account.copy(id = 0)).toInt()
                    accountIdMap[account.id] = newId
                    newlyImportedAccountIds.add(newId)
                    importedAccounts++
                }
            }

            backup.persons.forEach { person ->
                val existing = existingPersons.firstOrNull { it.name == person.name }
                if (existing != null) {
                    personIdMap[person.id] = existing.id
                    skipped++
                } else {
                    val newId = database.personDao().insert(person.copy(id = 0, balance = 0L)).toInt()
                    personIdMap[person.id] = newId
                    importedPersons++
                }
            }

            backup.transactions.forEach { transaction ->
                val mappedAccountId = accountIdMap[transaction.accountId] ?: return@forEach
                val candidate = transaction.copy(id = 0, accountId = mappedAccountId)
                val duplicate = existingTransactions.any {
                    it.accountId == candidate.accountId &&
                        it.date == candidate.date &&
                        it.amount == candidate.amount &&
                        it.type == candidate.type &&
                        it.description == candidate.description
                }
                if (duplicate) {
                    skipped++
                } else {
                    database.transactionDao().insert(candidate)
                    if (!newlyImportedAccountIds.contains(mappedAccountId)) {
                        database.accountDao().adjustBalance(mappedAccountId, candidate.balanceDelta())
                    }
                    importedTransactions++
                }
            }

            backup.debtTransactions.forEach { transaction ->
                val mappedPersonId = personIdMap[transaction.personId] ?: return@forEach
                val candidate = transaction.copy(id = 0, personId = mappedPersonId)
                val duplicate = existingDebts.any {
                    it.personId == candidate.personId &&
                        it.date == candidate.date &&
                        it.amount == candidate.amount &&
                        it.type == candidate.type &&
                        it.description == candidate.description
                }
                if (duplicate) {
                    skipped++
                } else {
                    database.debtTransactionDao().insert(candidate)
                    importedDebts++
                }
            }

            backup.fixedRules.forEach { rule ->
                val mappedAccountId = accountIdMap[rule.accountId] ?: return@forEach
                val newId = database.fixedTransactionDao().insertRule(rule.copy(id = 0, accountId = mappedAccountId)).toInt()
                fixedRuleIdMap[rule.id] = newId
                importedRules++
            }
            backup.fixedInstances.forEach { instance ->
                val mappedRuleId = fixedRuleIdMap[instance.ruleId] ?: return@forEach
                database.fixedTransactionDao().insertInstance(instance.copy(id = 0, ruleId = mappedRuleId, transactionId = null))
                importedInstances++
            }
            backup.creditCardCharges.forEach { charge ->
                database.creditCardChargeDao().insert(
                    charge.copy(id = 0, createdFromFixedRuleId = charge.createdFromFixedRuleId?.let(fixedRuleIdMap::get))
                )
                importedCharges++
            }
            backup.capturedTransactions.forEach {
                database.capturedTransactionDao().insert(it.copy(id = 0, classifiedTransactionId = null, classifiedDebtTransactionId = null))
                importedCaptured++
            }
            backup.classificationRules.forEach { rule ->
                database.classificationRuleDao().insert(
                    rule.copy(id = 0, suggestedPersonId = rule.suggestedPersonId?.let(personIdMap::get))
                )
                importedClassificationRules++
            }
            recalculatePersonBalances()

            BackupImportResult(
                mode = BackupImportMode.MERGE,
                importedAccounts = importedAccounts,
                importedTransactions = importedTransactions,
                importedPersons = importedPersons,
                importedDebtTransactions = importedDebts,
                importedFixedRules = importedRules,
                importedFixedInstances = importedInstances,
                importedCreditCardCharges = importedCharges,
                importedCapturedTransactions = importedCaptured,
                importedClassificationRules = importedClassificationRules,
                skippedDuplicates = skipped
            )
        }
    }

    private fun clearFinancialTables() {
        val db = database.openHelper.writableDatabase
        db.execSQL("DELETE FROM classification_rules")
        db.execSQL("DELETE FROM captured_transactions")
        db.execSQL("DELETE FROM credit_card_charges")
        db.execSQL("DELETE FROM monthly_payment_instances")
        db.execSQL("DELETE FROM fixed_transaction_rules")
        db.execSQL("DELETE FROM debt_transactions")
        db.execSQL("DELETE FROM persons")
        db.execSQL("DELETE FROM transactions")
        db.execSQL("DELETE FROM accounts")
    }

    private fun recalculatePersonBalances() {
        val db = database.openHelper.writableDatabase
        db.execSQL(
            """
            UPDATE persons
            SET balance = COALESCE((
                SELECT SUM(
                    CASE debt_transactions.type
                        WHEN 'LENT' THEN debt_transactions.amount
                        WHEN 'BORROWED' THEN -debt_transactions.amount
                        WHEN 'REPAYMENT_FROM' THEN -debt_transactions.amount
                        WHEN 'REPAYMENT_TO' THEN debt_transactions.amount
                        ELSE 0
                    END
                )
                FROM debt_transactions
                WHERE debt_transactions.personId = persons.id
            ), 0)
            """.trimIndent()
        )
    }

    private fun parse(json: String): BackupData {
        val root = JSONObject(json)
        val version = root.optInt("formatVersion", -1)
        require(version == 1) { "Formato de respaldo no soportado: $version" }

        val accounts = root.array("accounts").mapObjects { item ->
            Account(
                id = item.optInt("id"),
                name = item.optString("name"),
                currentBalance = item.optLong("currentBalance"),
                type = AccountType.fromStorage(item.optString("type"))
            )
        }
        val transactions = root.array("transactions").mapObjects { item ->
            Transaction(
                id = item.optInt("id"),
                type = TransactionType.fromStorage(item.optString("type")),
                amount = item.optLong("amount"),
                date = item.optLong("date"),
                description = item.optString("description"),
                category = item.optString("category"),
                accountId = item.optInt("accountId"),
                creditCardPaymentAmount = item.optNullableLong("creditCardPaymentAmount"),
                sourceType = TransactionSourceType.fromStorage(item.optString("sourceType", "MANUAL")),
                sourceCapturedTransactionId = item.optNullableInt("sourceCapturedTransactionId"),
                sourceReceiptId = item.optNullableInt("sourceReceiptId"),
                sourceImportBatchId = item.optNullableInt("sourceImportBatchId"),
                createdAt = item.optLong("createdAt", item.optLong("date")),
                updatedAt = item.optLong("updatedAt", item.optLong("date"))
            )
        }
        val persons = root.array("persons").mapObjects { item ->
            Person(
                id = item.optInt("id"),
                name = item.optString("name"),
                balance = item.optLong("balance")
            )
        }
        val debtTransactions = root.array("debtTransactions").mapObjects { item ->
            DebtTransaction(
                id = item.optInt("id"),
                personId = item.optInt("personId"),
                amount = item.optLong("amount"),
                type = DebtTransactionType.fromStorage(item.optString("type")),
                date = item.optLong("date"),
                description = item.optString("description")
            )
        }
        val fixedRules = root.array("fixedRules").mapObjects { item ->
            FixedTransactionRule(
                id = item.optInt("id"),
                type = TransactionType.fromStorage(item.optString("type")),
                baseAmount = item.optLong("baseAmount"),
                dayOfMonth = item.optInt("dayOfMonth"),
                description = item.optString("description"),
                accountId = item.optInt("accountId"),
                category = item.optString("category"),
                lastPaidDate = item.optNullableLong("lastPaidDate"),
                isCreditCardCharge = item.optBoolean("isCreditCardCharge"),
                durationMonths = item.optNullableInt("durationMonths"),
                startDate = item.optLong("startDate"),
                timesGenerated = item.optInt("timesGenerated"),
                frequencyType = item.optString("frequencyType", "MONTHLY"),
                intervalDays = item.optNullableInt("intervalDays"),
                lastGeneratedDate = item.optNullableLong("lastGeneratedDate")
            )
        }
        val fixedInstances = root.array("fixedInstances").mapObjects { item ->
            MonthlyPaymentInstance(
                id = item.optInt("id"),
                ruleId = item.optInt("ruleId"),
                dueDate = item.optLong("dueDate"),
                amount = item.optLong("amount"),
                status = FixedPaymentStatus.fromStorage(item.optString("status")),
                transactionId = item.optNullableInt("transactionId")
            )
        }
        val creditCardCharges = root.array("creditCardCharges").mapObjects { item ->
            CreditCardCharge(
                id = item.optInt("id"),
                amount = item.optLong("amount"),
                description = item.optString("description"),
                purchaseDate = item.optLong("purchaseDate"),
                billingCycleStart = item.optLong("billingCycleStart"),
                billingCycleEnd = item.optLong("billingCycleEnd"),
                paymentDueDate = item.optLong("paymentDueDate"),
                status = CreditCardChargeStatus.fromStorage(item.optString("status")),
                paidAmount = item.optLong("paidAmount"),
                createdFromFixedRuleId = item.optNullableInt("createdFromFixedRuleId")
            )
        }
        val capturedTransactions = root.array("capturedTransactions").mapObjects { item ->
            CapturedTransaction(
                id = item.optInt("id"),
                originalText = item.optString("originalText"),
                extractedAmount = item.optNullableLong("extractedAmount"),
                extractedMerchant = item.optNullableString("extractedMerchant"),
                extractedCategory = item.optNullableString("extractedCategory"),
                extractedType = item.optNullableString("extractedType")?.let(TransactionType::fromStorage),
                date = item.optLong("date"),
                sourcePackage = item.optString("sourcePackage"),
                status = CapturedTransactionStatus.fromStorage(item.optString("status")),
                captureFingerprint = item.optNullableString("captureFingerprint"),
                isPossibleDuplicate = item.optBoolean("isPossibleDuplicate"),
                classifiedTransactionId = item.optNullableInt("classifiedTransactionId"),
                classifiedDebtTransactionId = item.optNullableInt("classifiedDebtTransactionId")
            )
        }
        val classificationRules = root.array("classificationRules").mapObjects { item ->
            ClassificationRule(
                id = item.optInt("id"),
                keyword = item.optString("keyword"),
                suggestedPersonId = item.optNullableInt("suggestedPersonId"),
                suggestedCategory = item.optNullableString("suggestedCategory"),
                suggestedTransactionType = item.optNullableString("suggestedTransactionType")
            )
        }

        val preview = BackupPreview(
            formatVersion = version,
            application = root.optString("application", "Financify"),
            exportedAt = root.optNullableString("exportedAt"),
            accounts = accounts.size,
            transactions = transactions.size,
            persons = persons.size,
            debtTransactions = debtTransactions.size,
            fixedRules = fixedRules.size,
            fixedInstances = fixedInstances.size,
            creditCardCharges = creditCardCharges.size,
            capturedTransactions = capturedTransactions.size,
            classificationRules = classificationRules.size
        )
        return BackupData(
            preview = preview,
            accounts = accounts,
            transactions = transactions,
            persons = persons,
            debtTransactions = debtTransactions,
            fixedRules = fixedRules,
            fixedInstances = fixedInstances,
            creditCardCharges = creditCardCharges,
            capturedTransactions = capturedTransactions,
            classificationRules = classificationRules
        )
    }
}

private fun JSONObject.array(name: String) = optJSONArray(name) ?: org.json.JSONArray()

private inline fun <T> org.json.JSONArray.mapObjects(block: (JSONObject) -> T): List<T> {
    return buildList {
        for (index in 0 until length()) {
            add(block(getJSONObject(index)))
        }
    }
}

private fun JSONObject.optNullableString(name: String): String? {
    return if (!has(name) || isNull(name)) null else optString(name)
}

private fun JSONObject.optNullableLong(name: String): Long? {
    return if (!has(name) || isNull(name)) null else optLong(name)
}

private fun JSONObject.optNullableInt(name: String): Int? {
    return if (!has(name) || isNull(name)) null else optInt(name)
}

private fun Transaction.balanceDelta(): Long {
    return when (type) {
        TransactionType.INCOME -> amount
        else -> -amount
    }
}
