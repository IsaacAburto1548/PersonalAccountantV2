package com.example.personalaccountant.data.repository

import androidx.room.withTransaction
import com.example.personalaccountant.data.Account
import com.example.personalaccountant.data.AccountDao
import com.example.personalaccountant.data.AppDatabase
import com.example.personalaccountant.data.CapturedTransactionStatus
import com.example.personalaccountant.data.CreditCardCharge
import com.example.personalaccountant.data.CreditCardChargeStatus
import com.example.personalaccountant.data.DebtTransactionType
import com.example.personalaccountant.data.FixedPaymentStatus
import com.example.personalaccountant.data.Transaction
import com.example.personalaccountant.data.TransactionSourceType
import com.example.personalaccountant.data.TransactionDao
import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.utils.calculateNextMonthlyDueDate
import com.example.personalaccountant.utils.startOfDayMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

class FinanceRepository(private val database: AppDatabase) {
    private val accountDao = database.accountDao()
    private val transactionDao = database.transactionDao()
    private val fixedTransactionDao = database.fixedTransactionDao()
    private val creditCardChargeDao = database.creditCardChargeDao()
    private val capturedTransactionDao = database.capturedTransactionDao()
    private val personDao = database.personDao()
    private val debtTransactionDao = database.debtTransactionDao()
    private val classificationRuleDao = database.classificationRuleDao()

    val allAccounts: Flow<List<Account>> = accountDao.getAllAccounts()
    
    // Calculate total balance from the stream of accounts
    val totalBalance: Flow<Long> = allAccounts.map { accounts ->
        accounts.sumOf { it.currentBalance }
    }

    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()

    suspend fun addTransaction(transaction: Transaction) {
        database.withTransaction {
            // 1. Insert Transaction
            transactionDao.insert(transaction)

            // 2. Update Account Balance
            val account = accountDao.getAccountById(transaction.accountId)
            if (account != null) {
                accountDao.adjustBalance(transaction.accountId, transaction.balanceDelta())
            }

            // 3. Check and update fixed payments
            checkAndUpdateFixedPayments(transaction)
        }
    }

    suspend fun getTransactionById(id: Int): Transaction? {
        return transactionDao.getTransactionById(id)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        database.withTransaction {
            // 1. Revert Balance
            val account = accountDao.getAccountById(transaction.accountId)
            if (account != null) {
                // If it was INCOME, we subtract. If EXPENSE, we add back.
                accountDao.adjustBalance(transaction.accountId, -transaction.balanceDelta())
            }

            // 2. Clear fixed payment status if this was a matching payment
            checkAndClearFixedPayments(transaction)

            // 3. Delete Transaction
            transactionDao.delete(transaction)
        }
    }

    suspend fun updateTransaction(oldTransaction: Transaction, newTransaction: Transaction) {
        database.withTransaction {
            // 1. Revert old transaction effect
            val oldAccount = accountDao.getAccountById(oldTransaction.accountId)
            if (oldAccount != null) {
                accountDao.adjustBalance(oldTransaction.accountId, -oldTransaction.balanceDelta())
            }

            // 2. Apply new transaction effect
            // Note: Account might be different if user changed it
            val newAccount = accountDao.getAccountById(newTransaction.accountId)
            if (newAccount != null) {
                accountDao.adjustBalance(newTransaction.accountId, newTransaction.balanceDelta())
            }

            // 3. Update Transaction Record
            transactionDao.update(newTransaction)
        }
    }
    
    suspend fun addAccount(account: Account) {
        accountDao.insert(account)
    }

    suspend fun deleteAccount(account: Account) {
        database.withTransaction {
            // Option 1: Delete all transactions associated with this account
            // Option 2: Just delete the account. If there are foreign keys, it might fail or delete cascades.
            // For now, let's assume we want to clean up.
            accountDao.delete(account)
        }
    }

    suspend fun updateAccount(account: Account) {
        accountDao.update(account)
    }

    // Fixed Transaction Logic
    
    val upcomingFixedPayments: Flow<List<com.example.personalaccountant.data.MonthlyPaymentInstance>> = 
        fixedTransactionDao.getInstancesByDateRange(System.currentTimeMillis(), System.currentTimeMillis() + 2592000000L) // Next 30 days approx

    suspend fun payFixedInstance(instance: com.example.personalaccountant.data.MonthlyPaymentInstance, accountId: Int, description: String) {
        database.withTransaction {
            // 1. Create Transaction
            val transaction = Transaction(
                type = TransactionType.EXPENSE,
                amount = instance.amount,
                date = System.currentTimeMillis(),
                description = description,
                category = "Fixed Payment",
                accountId = accountId,
                sourceType = TransactionSourceType.FIXED_PAYMENT
            )
            val transactionId = transactionDao.insert(transaction)

            // 2. Update Account Balance
            val account = accountDao.getAccountById(accountId)
            if (account != null) {
                accountDao.adjustBalance(accountId, -instance.amount)
            }
            
            // 3. Update Instance Status
            val updatedInstance = instance.copy(status = FixedPaymentStatus.PAID, transactionId = transactionId.toInt())
            fixedTransactionDao.updateInstance(updatedInstance)
        }
    }
    
    suspend fun createFixedRule(rule: com.example.personalaccountant.data.FixedTransactionRule) {
        val ruleId = fixedTransactionDao.insertRule(rule)
        // Generate next instance with the actual rule ID
        val instance = com.example.personalaccountant.data.MonthlyPaymentInstance(
            ruleId = ruleId.toInt(),
            dueDate = calculateNextMonthlyDueDate(rule.dayOfMonth).startOfDayMillis(),
            amount = rule.baseAmount,
            status = FixedPaymentStatus.PENDING
        )
        fixedTransactionDao.insertInstance(instance)
    }

    // Fixed Payments CRUD
    val allFixedRules: Flow<List<com.example.personalaccountant.data.FixedTransactionRule>> = 
        fixedTransactionDao.getAllRules()

    suspend fun updateFixedRule(rule: com.example.personalaccountant.data.FixedTransactionRule) {
        fixedTransactionDao.updateRule(rule)
    }

    suspend fun deleteFixedRule(id: Int) {
        fixedTransactionDao.deleteRule(id)
    }

    // Automatic Payment Detection
    private suspend fun checkAndUpdateFixedPayments(transaction: Transaction) {
        // Get all fixed rules as a list
        val rulesList = fixedTransactionDao.getAllRules().first()
        
        rulesList.forEach { rule ->
            // Match by category and amount (within 5% tolerance)
            val amountMatch = kotlin.math.abs(transaction.amount - rule.baseAmount) <= (rule.baseAmount * 0.05)
            val categoryMatch = transaction.category.equals(rule.category, ignoreCase = true)
            
            if (amountMatch && categoryMatch && transaction.type == rule.type) {
                // Update last paid date
                fixedTransactionDao.updateLastPaidDate(rule.id, transaction.date)
            }
        }
    }

    // Clear fixed payment status when transaction is deleted
    private suspend fun checkAndClearFixedPayments(transaction: Transaction) {
        val rulesList = fixedTransactionDao.getAllRules().first()
        
        rulesList.forEach { rule ->
            // Check if this transaction was the one that marked the payment as paid
            if (rule.lastPaidDate == transaction.date) {
                val amountMatch = kotlin.math.abs(transaction.amount - rule.baseAmount) <= (rule.baseAmount * 0.05)
                val categoryMatch = transaction.category.equals(rule.category, ignoreCase = true)
                
                if (amountMatch && categoryMatch && transaction.type == rule.type) {
                    // Clear the last paid date
                    fixedTransactionDao.updateLastPaidDate(rule.id, 0L)
                }
            }
        }
    }
    
    // ==================== CREDIT CARD MANAGEMENT ====================
    
    val allCreditCardCharges: Flow<List<CreditCardCharge>> = creditCardChargeDao.getAllCharges()
    
    val pendingCreditCardCharges: Flow<List<CreditCardCharge>> = creditCardChargeDao.getPendingCharges()
    
    val totalPendingCreditCardBalance: Flow<Long> = creditCardChargeDao.getTotalPendingBalance().map { it ?: 0L }
    
    /**
     * Calculate billing cycle for a given purchase date.
     * Billing cycle is from 4th of one month to 3rd of next month.
     * - Purchases from 4th to end of month: belong to cycle starting on 4th of current month
     * - Purchases from 1st to 3rd: belong to cycle starting on 4th of previous month
     * 
     * Returns Pair(cycleStart, cycleEnd) as timestamps
     */
    fun calculateBillingCycle(purchaseDate: Long): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = purchaseDate
        
        val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
        
        // Determine cycle start
        val cycleStartCalendar = Calendar.getInstance()
        cycleStartCalendar.timeInMillis = purchaseDate
        cycleStartCalendar.set(Calendar.HOUR_OF_DAY, 0)
        cycleStartCalendar.set(Calendar.MINUTE, 0)
        cycleStartCalendar.set(Calendar.SECOND, 0)
        cycleStartCalendar.set(Calendar.MILLISECOND, 0)
        
        if (dayOfMonth >= 4) {
            // Purchase is from 4th onwards, cycle starts on 4th of current month
            cycleStartCalendar.set(Calendar.DAY_OF_MONTH, 4)
        } else {
            // Purchase is from 1st to 3rd, cycle starts on 4th of previous month
            cycleStartCalendar.add(Calendar.MONTH, -1)
            cycleStartCalendar.set(Calendar.DAY_OF_MONTH, 4)
        }
        
        val cycleStart = cycleStartCalendar.timeInMillis
        
        // Cycle end is 3rd of next month (at end of day)
        val cycleEndCalendar = Calendar.getInstance()
        cycleEndCalendar.timeInMillis = cycleStart
        cycleEndCalendar.add(Calendar.MONTH, 1)
        cycleEndCalendar.set(Calendar.DAY_OF_MONTH, 3)
        cycleEndCalendar.set(Calendar.HOUR_OF_DAY, 23)
        cycleEndCalendar.set(Calendar.MINUTE, 59)
        cycleEndCalendar.set(Calendar.SECOND, 59)
        cycleEndCalendar.set(Calendar.MILLISECOND, 999)
        val cycleEnd = cycleEndCalendar.timeInMillis
        
        return Pair(cycleStart, cycleEnd)
    }
    
    /**
     * Calculate payment due date for a billing cycle.
     * Payment is due on the 15th of the SAME month as the cycle end.
     * 
     * Example: Cycle Nov 4 - Dec 3 → Payment due Dec 15
     * 
     * @param billingCycleEnd The end timestamp of the billing cycle
     * @return Timestamp of payment due date (15th of same month as cycle end)
     */
    fun calculatePaymentDueDate(billingCycleEnd: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = billingCycleEnd
        
        // Set to 15th of the same month as cycle end
        calendar.set(Calendar.DAY_OF_MONTH, 15)
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        
        return calendar.timeInMillis
    }
    
    /**
     * Add a new credit card charge
     */
    suspend fun addCreditCardCharge(amount: Long, description: String, purchaseDate: Long, createdFromFixedRuleId: Int? = null) {
        val (cycleStart, cycleEnd) = calculateBillingCycle(purchaseDate)
        val dueDate = calculatePaymentDueDate(cycleEnd)
        
        val charge = CreditCardCharge(
            amount = amount,
            description = description,
            purchaseDate = purchaseDate,
            billingCycleStart = cycleStart,
            billingCycleEnd = cycleEnd,
            paymentDueDate = dueDate,
            status = CreditCardChargeStatus.PENDING,
            paidAmount = 0L,
            createdFromFixedRuleId = createdFromFixedRuleId
        )
        
        creditCardChargeDao.insert(charge)
    }
    
    /**
     * Make a payment towards credit card balance.
     * This will:
     * 1. Create a CREDIT_PAYMENT transaction
     * 2. Deduct from the account balance
     * 3. Apply payment to pending charges (oldest first)
     * 4. Update charge statuses
     */
    suspend fun makeCreditCardPayment(amount: Long, accountId: Int, description: String = "Abono Tarjeta de Crédito") {
        database.withTransaction {
            // 1. Create transaction
            val transaction = Transaction(
                type = TransactionType.CREDIT_PAYMENT,
                amount = amount,
                date = System.currentTimeMillis(),
                description = description,
                category = "Abono Tarjeta",
                accountId = accountId,
                creditCardPaymentAmount = amount,
                sourceType = TransactionSourceType.CREDIT_CARD_PAYMENT
            )
            transactionDao.insert(transaction)
            
            // 2. Update account balance (deduct payment amount)
            val account = accountDao.getAccountById(accountId)
            if (account != null) {
                accountDao.adjustBalance(accountId, -amount)
            }
            
            // 3. Apply payment to charges
            applyPaymentToCharges(amount)
        }
    }
    
    /**
     * Apply payment amount to pending charges, starting with oldest first.
     * Marks charges as PAID when fully covered.
     */
    private suspend fun applyPaymentToCharges(paymentAmount: Long) {
        val pendingCharges = creditCardChargeDao.getPendingCharges().first()
        var remainingPayment = paymentAmount
        
        for (charge in pendingCharges) {
            if (remainingPayment <= 0) break
            
            val amountOwed = charge.amount - charge.paidAmount
            val amountToApply = minOf(remainingPayment, amountOwed)
            
            val newPaidAmount = charge.paidAmount + amountToApply
            val newStatus = if (newPaidAmount >= charge.amount) CreditCardChargeStatus.PAID else CreditCardChargeStatus.PENDING
            
            creditCardChargeDao.updateChargeStatus(charge.id, newStatus, newPaidAmount)
            
            remainingPayment -= amountToApply
        }
    }
    
    /**
     * Delete a credit card charge
     */
    suspend fun deleteCreditCardCharge(charge: CreditCardCharge) {
        creditCardChargeDao.delete(charge)
    }
    
    /**
     * Generate credit card charges from fixed rules.
     * Should be called periodically (e.g., on app startup) to auto-generate charges.
     */
    suspend fun generateFixedCreditCardCharges() {
        val allRules = fixedTransactionDao.getAllRules().first()
        val currentTime = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = currentTime
        
        for (rule in allRules) {
            // Only process credit card charges
            if (!rule.isCreditCardCharge) continue
            
            // Check if duration has expired
            if (rule.durationMonths != null) {
                val monthsElapsed = rule.timesGenerated
                if (monthsElapsed >= rule.durationMonths) {
                    // Duration expired, skip this rule
                    continue
                }
            }

            // Calculate next payment date based on frequency type
            val nextPaymentCalendar = Calendar.getInstance()
            val targetMonth: Int
            val targetYear: Int
            
            if (rule.frequencyType == "INTERVAL" && rule.intervalDays != null) {
                // For interval-based payments
                val lastGenerated = rule.lastGeneratedDate ?: rule.startDate
                nextPaymentCalendar.timeInMillis = lastGenerated
                nextPaymentCalendar.add(Calendar.DAY_OF_YEAR, rule.intervalDays)
                
                // If next payment is in the past, keep adding intervals until we get a future date
                while (nextPaymentCalendar.timeInMillis < currentTime) {
                    nextPaymentCalendar.add(Calendar.DAY_OF_YEAR, rule.intervalDays)
                }
                
                targetMonth = nextPaymentCalendar.get(Calendar.MONTH)
                targetYear = nextPaymentCalendar.get(Calendar.YEAR)
            } else {
                // For monthly payments (original logic)
                val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
                
                nextPaymentCalendar.timeInMillis = currentTime
                nextPaymentCalendar.set(Calendar.DAY_OF_MONTH, rule.dayOfMonth)
                
                // If today is past the payment day, the next payment is next month
                if (currentDay > rule.dayOfMonth) {
                    nextPaymentCalendar.add(Calendar.MONTH, 1)
                }
                
                targetMonth = nextPaymentCalendar.get(Calendar.MONTH)
                targetYear = nextPaymentCalendar.get(Calendar.YEAR)
            }
            
            // Calculate days until next payment
            val diffInMillis = nextPaymentCalendar.timeInMillis - currentTime
            val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()
            
            // Only generate if it's "Upcoming" (<= 7 days) or overdue (negative days but not too old)
            // We use 7 days as the threshold for "Upcoming"
            if (daysUntil > 7) {
                continue
            }
            
            // Check if we already generated a charge for this target date
            val allCharges = creditCardChargeDao.getAllCharges().first()
            val alreadyGeneratedForTargetDate = allCharges.any { charge ->
                charge.createdFromFixedRuleId == rule.id &&
                Calendar.getInstance().apply {
                    timeInMillis = charge.purchaseDate
                }.let { chargeCalendar ->
                    if (rule.frequencyType == "INTERVAL") {
                        // For interval: check if charge date is close to target date (within 1 day)
                        val chargeDiff = kotlin.math.abs(chargeCalendar.timeInMillis - nextPaymentCalendar.timeInMillis)
                        chargeDiff < (2 * 24 * 60 * 60 * 1000L) // Within 2 days
                    } else {
                        // For monthly: check month and year
                        chargeCalendar.get(Calendar.MONTH) == targetMonth &&
                        chargeCalendar.get(Calendar.YEAR) == targetYear
                    }
                }
            }
            
            if (alreadyGeneratedForTargetDate) {
                // Already generated for this specific due date, skip
                continue
            }
            
            // Generate the charge for the calculated target date
            val chargeDate = nextPaymentCalendar.timeInMillis
            
            addCreditCardCharge(
                amount = rule.baseAmount,
                description = rule.description,
                purchaseDate = chargeDate,
                createdFromFixedRuleId = rule.id
            )
            
            // Increment counter and update lastGeneratedDate
            fixedTransactionDao.incrementTimesGenerated(rule.id)
            
            // Update lastGeneratedDate for interval-based payments
            if (rule.frequencyType == "INTERVAL") {
                fixedTransactionDao.updateLastGeneratedDate(rule.id, chargeDate)
            }
        }
    }
    
    // ==================== CAPTURED TRANSACTIONS ====================
    val allCapturedTransactions = capturedTransactionDao.getAll()
    val pendingCapturedTransactions = capturedTransactionDao.getPendingTransactions()
    
    suspend fun addCapturedTransaction(transaction: com.example.personalaccountant.data.CapturedTransaction): Long {
        val existing = transaction.captureFingerprint?.let { capturedTransactionDao.getPendingByFingerprint(it) }
        return capturedTransactionDao.insert(
            if (existing != null) transaction.copy(isPossibleDuplicate = true) else transaction
        )
    }
    
    suspend fun updateCapturedTransactionStatus(id: Int, status: CapturedTransactionStatus) {
        capturedTransactionDao.updateStatus(id, status)
    }
    
    suspend fun deleteCapturedTransaction(transaction: com.example.personalaccountant.data.CapturedTransaction) {
        capturedTransactionDao.delete(transaction)
    }

    suspend fun classifyCapturedAsTransaction(
        capturedTransactionId: Int,
        transaction: Transaction
    ): Boolean {
        return database.withTransaction {
            val captured = capturedTransactionDao.getById(capturedTransactionId) ?: return@withTransaction false
            if (captured.status != CapturedTransactionStatus.PENDING) return@withTransaction false

            val transactionId = transactionDao.insert(
                transaction.copy(
                    sourceType = TransactionSourceType.NOTIFICATION,
                    sourceCapturedTransactionId = capturedTransactionId
                )
            ).toInt()
            accountDao.adjustBalance(transaction.accountId, transaction.balanceDelta())
            checkAndUpdateFixedPayments(transaction)
            capturedTransactionDao.markClassifiedAsTransaction(capturedTransactionId, transactionId)
            true
        }
    }

    suspend fun classifyCapturedAsDebt(
        capturedTransactionId: Int,
        transaction: com.example.personalaccountant.data.DebtTransaction
    ): Boolean {
        return database.withTransaction {
            val captured = capturedTransactionDao.getById(capturedTransactionId) ?: return@withTransaction false
            if (captured.status != CapturedTransactionStatus.PENDING) return@withTransaction false

            val debtTransactionId = debtTransactionDao.insert(transaction).toInt()
            recalculatePersonBalance(transaction.personId)
            capturedTransactionDao.markClassifiedAsDebt(capturedTransactionId, debtTransactionId)
            true
        }
    }
    
    // ==================== PERSONS & DEBTS ====================
    val allPersons = personDao.getAllPersonsWithCalculatedBalance().map { persons ->
        persons.map { it.asPerson() }
    }
    
    suspend fun getPersonById(id: Int): com.example.personalaccountant.data.Person? {
        return personDao.getPersonById(id)
    }
    
    suspend fun addPerson(person: com.example.personalaccountant.data.Person): Long {
        return personDao.insert(person)
    }
    
    suspend fun updatePerson(person: com.example.personalaccountant.data.Person) {
        personDao.update(person)
    }
    
    suspend fun deletePerson(person: com.example.personalaccountant.data.Person) {
        personDao.delete(person)
    }
    
    fun getTransactionsForPerson(personId: Int) = debtTransactionDao.getTransactionsForPerson(personId)
    
    suspend fun addDebtTransaction(transaction: com.example.personalaccountant.data.DebtTransaction) {
        database.withTransaction {
            debtTransactionDao.insert(transaction)
            recalculatePersonBalance(transaction.personId)
        }
    }

    suspend fun updateDebtTransaction(
        oldTransaction: com.example.personalaccountant.data.DebtTransaction,
        newTransaction: com.example.personalaccountant.data.DebtTransaction
    ) {
        database.withTransaction {
            debtTransactionDao.update(newTransaction)
            recalculatePersonBalance(oldTransaction.personId)
            if (oldTransaction.personId != newTransaction.personId) {
                recalculatePersonBalance(newTransaction.personId)
            }
        }
    }

    suspend fun deleteDebtTransaction(transaction: com.example.personalaccountant.data.DebtTransaction) {
        database.withTransaction {
            debtTransactionDao.delete(transaction)
            recalculatePersonBalance(transaction.personId)
        }
    }

    suspend fun recalculateAllPersonBalances() {
        database.withTransaction {
            personDao.getAllPersons().first().forEach { person ->
                recalculatePersonBalance(person.id)
            }
        }
    }

    suspend fun findPersonBalanceMismatches(): List<com.example.personalaccountant.data.PersonWithCalculatedBalance> {
        return personDao.getAllPersonsWithCalculatedBalance()
            .first()
            .filter { it.storedBalance != it.calculatedBalance }
    }

    private suspend fun recalculatePersonBalance(personId: Int) {
        personDao.updateBalance(personId, personDao.calculateBalance(personId))
    }

    private fun Transaction.balanceDelta(): Long {
        return when (type) {
            TransactionType.INCOME -> amount
            else -> -amount
        }
    }

    private fun com.example.personalaccountant.data.DebtTransaction.balanceDelta(): Long {
        return when (type) {
            DebtTransactionType.LENT -> amount
            DebtTransactionType.BORROWED -> -amount
            DebtTransactionType.REPAYMENT_FROM -> -amount
            DebtTransactionType.REPAYMENT_TO -> amount
        }
    }
    
    // ==================== CLASSIFICATION RULES ====================
    val allClassificationRules = classificationRuleDao.getAllRules()
    
    suspend fun addClassificationRule(rule: com.example.personalaccountant.data.ClassificationRule) {
        classificationRuleDao.insert(rule)
    }
    
    suspend fun deleteClassificationRule(rule: com.example.personalaccountant.data.ClassificationRule) {
        classificationRuleDao.delete(rule)
    }
}
