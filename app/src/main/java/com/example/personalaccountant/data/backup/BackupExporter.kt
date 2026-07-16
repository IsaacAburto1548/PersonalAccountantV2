package com.example.personalaccountant.data.backup

import com.example.personalaccountant.data.AppDatabase
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupExporter @Inject constructor(
    private val database: AppDatabase
) {
    suspend fun exportJson(): String {
        val root = JSONObject()
            .put("formatVersion", 1)
            .put("application", "Financify")
            .put("developer", "IBI - Isaac Build Ideas")
            .put("exportedAt", Instant.now().toString())
            .put("accounts", JSONArray(database.accountDao().getAllAccounts().first().map { account ->
                JSONObject()
                    .put("id", account.id)
                    .put("name", account.name)
                    .put("currentBalance", account.currentBalance)
                    .put("type", account.type.name)
            }))
            .put("transactions", JSONArray(database.transactionDao().getAllTransactions().first().map { tx ->
                JSONObject()
                    .put("id", tx.id)
                    .put("type", tx.type.name)
                    .put("amount", tx.amount)
                    .put("date", tx.date)
                    .put("description", tx.description)
                    .put("category", tx.category)
                    .put("accountId", tx.accountId)
                    .put("creditCardPaymentAmount", tx.creditCardPaymentAmount)
                    .put("sourceType", tx.sourceType.name)
                    .put("sourceCapturedTransactionId", tx.sourceCapturedTransactionId)
                    .put("sourceReceiptId", tx.sourceReceiptId)
                    .put("sourceImportBatchId", tx.sourceImportBatchId)
                    .put("createdAt", tx.createdAt)
                    .put("updatedAt", tx.updatedAt)
            }))
            .put("persons", JSONArray(database.personDao().getAllPersons().first().map { person ->
                JSONObject()
                    .put("id", person.id)
                    .put("name", person.name)
                    .put("balance", person.balance)
            }))
            .put("debtTransactions", JSONArray(database.debtTransactionDao().getAllTransactions().first().map { tx ->
                JSONObject()
                    .put("id", tx.id)
                    .put("personId", tx.personId)
                    .put("amount", tx.amount)
                    .put("type", tx.type.name)
                    .put("date", tx.date)
                    .put("description", tx.description)
            }))
            .put("fixedRules", JSONArray(database.fixedTransactionDao().getAllRules().first().map { rule ->
                JSONObject()
                    .put("id", rule.id)
                    .put("type", rule.type.name)
                    .put("baseAmount", rule.baseAmount)
                    .put("dayOfMonth", rule.dayOfMonth)
                    .put("description", rule.description)
                    .put("accountId", rule.accountId)
                    .put("category", rule.category)
                    .put("lastPaidDate", rule.lastPaidDate)
                    .put("isCreditCardCharge", rule.isCreditCardCharge)
                    .put("durationMonths", rule.durationMonths)
                    .put("startDate", rule.startDate)
                    .put("timesGenerated", rule.timesGenerated)
                    .put("frequencyType", rule.frequencyType)
                    .put("intervalDays", rule.intervalDays)
                    .put("lastGeneratedDate", rule.lastGeneratedDate)
            }))
            .put("fixedInstances", JSONArray(database.fixedTransactionDao().getAllInstances().first().map { instance ->
                JSONObject()
                    .put("id", instance.id)
                    .put("ruleId", instance.ruleId)
                    .put("dueDate", instance.dueDate)
                    .put("amount", instance.amount)
                    .put("status", instance.status.name)
                    .put("transactionId", instance.transactionId)
            }))
            .put("creditCardCharges", JSONArray(database.creditCardChargeDao().getAllCharges().first().map { charge ->
                JSONObject()
                    .put("id", charge.id)
                    .put("amount", charge.amount)
                    .put("description", charge.description)
                    .put("purchaseDate", charge.purchaseDate)
                    .put("billingCycleStart", charge.billingCycleStart)
                    .put("billingCycleEnd", charge.billingCycleEnd)
                    .put("paymentDueDate", charge.paymentDueDate)
                    .put("status", charge.status.name)
                    .put("paidAmount", charge.paidAmount)
                    .put("createdFromFixedRuleId", charge.createdFromFixedRuleId)
            }))
            .put("capturedTransactions", JSONArray(database.capturedTransactionDao().getAll().first().map { tx ->
                JSONObject()
                    .put("id", tx.id)
                    .put("originalText", tx.originalText)
                    .put("extractedAmount", tx.extractedAmount)
                    .put("extractedMerchant", tx.extractedMerchant)
                    .put("extractedCategory", tx.extractedCategory)
                    .put("extractedType", tx.extractedType?.name)
                    .put("date", tx.date)
                    .put("sourcePackage", tx.sourcePackage)
                    .put("status", tx.status.name)
                    .put("captureFingerprint", tx.captureFingerprint)
                    .put("isPossibleDuplicate", tx.isPossibleDuplicate)
                    .put("classifiedTransactionId", tx.classifiedTransactionId)
                    .put("classifiedDebtTransactionId", tx.classifiedDebtTransactionId)
            }))
            .put("classificationRules", JSONArray(database.classificationRuleDao().getAllRules().first().map { rule ->
                JSONObject()
                    .put("id", rule.id)
                    .put("keyword", rule.keyword)
                    .put("suggestedPersonId", rule.suggestedPersonId)
                    .put("suggestedCategory", rule.suggestedCategory)
                    .put("suggestedTransactionType", rule.suggestedTransactionType)
            }))
            .put("settings", JSONObject())

        return root.toString(2)
    }
}
