package com.example.personalaccountant

import com.example.personalaccountant.data.AccountType
import com.example.personalaccountant.data.CapturedTransactionStatus
import com.example.personalaccountant.data.DebtTransactionType
import com.example.personalaccountant.data.FinancialTypeConverters
import com.example.personalaccountant.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class FinancialTypeConvertersTest {
    private val converters = FinancialTypeConverters()

    @Test
    fun convertsTransactionTypes() {
        assertEquals("INCOME", converters.transactionTypeToString(TransactionType.INCOME))
        assertEquals(TransactionType.EXPENSE, converters.stringToTransactionType("EXPENSE"))
        assertEquals(TransactionType.EXPENSE, converters.stringToTransactionType("UNKNOWN"))
    }

    @Test
    fun convertsCapturedStatuses() {
        assertEquals("PENDING", converters.capturedStatusToString(CapturedTransactionStatus.PENDING))
        assertEquals(CapturedTransactionStatus.DISCARDED, converters.stringToCapturedStatus("DISCARDED"))
        assertEquals(CapturedTransactionStatus.PENDING, converters.stringToCapturedStatus("???"))
    }

    @Test
    fun convertsDebtTypesAndAccountTypes() {
        assertEquals(DebtTransactionType.REPAYMENT_TO, converters.stringToDebtType("REPAYMENT_TO"))
        assertEquals(AccountType.BANK, converters.stringToAccountType("BANK"))
        assertEquals(AccountType.OTHER, converters.stringToAccountType("NOPE"))
    }
}
