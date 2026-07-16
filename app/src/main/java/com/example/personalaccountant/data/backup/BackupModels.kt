package com.example.personalaccountant.data.backup

import com.example.personalaccountant.data.Account
import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.ClassificationRule
import com.example.personalaccountant.data.CreditCardCharge
import com.example.personalaccountant.data.DebtTransaction
import com.example.personalaccountant.data.FixedTransactionRule
import com.example.personalaccountant.data.MonthlyPaymentInstance
import com.example.personalaccountant.data.Person
import com.example.personalaccountant.data.Transaction

enum class BackupImportMode {
    REPLACE,
    MERGE
}

data class BackupPreview(
    val formatVersion: Int,
    val application: String,
    val exportedAt: String?,
    val accounts: Int,
    val transactions: Int,
    val persons: Int,
    val debtTransactions: Int,
    val fixedRules: Int,
    val fixedInstances: Int,
    val creditCardCharges: Int,
    val capturedTransactions: Int,
    val classificationRules: Int
)

data class BackupImportResult(
    val mode: BackupImportMode,
    val importedAccounts: Int,
    val importedTransactions: Int,
    val importedPersons: Int,
    val importedDebtTransactions: Int,
    val importedFixedRules: Int,
    val importedFixedInstances: Int,
    val importedCreditCardCharges: Int,
    val importedCapturedTransactions: Int,
    val importedClassificationRules: Int,
    val skippedDuplicates: Int
)

data class BackupData(
    val preview: BackupPreview,
    val accounts: List<Account>,
    val transactions: List<Transaction>,
    val persons: List<Person>,
    val debtTransactions: List<DebtTransaction>,
    val fixedRules: List<FixedTransactionRule>,
    val fixedInstances: List<MonthlyPaymentInstance>,
    val creditCardCharges: List<CreditCardCharge>,
    val capturedTransactions: List<CapturedTransaction>,
    val classificationRules: List<ClassificationRule>
)
