package com.example.personalaccountant

import com.example.personalaccountant.utils.parseCurrencyInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyParserTest {
    @Test
    fun parsesCostaRicanThousandsFormats() {
        assertEquals(5000L, parseCurrencyInput("5000"))
        assertEquals(5000L, parseCurrencyInput("5,000"))
        assertEquals(5000L, parseCurrencyInput("5.000"))
        assertEquals(23500L, parseCurrencyInput("\u20A123.500"))
        assertEquals(63387L, parseCurrencyInput("63,387.00 col"))
        assertEquals(23500L, parseCurrencyInput("23.500,00"))
        assertEquals(5000L, parseCurrencyInput("5 000 colones"))
    }

    @Test
    fun returnsNullForBlankOrInvalidValues() {
        assertNull(parseCurrencyInput(""))
        assertNull(parseCurrencyInput("abc"))
    }
}
