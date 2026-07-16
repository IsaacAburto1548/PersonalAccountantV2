package com.example.personalaccountant

import com.example.personalaccountant.utils.calculateNextMonthlyDueDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DateRulesTest {
    @Test
    fun clampsDayThirtyOneInShortMonth() {
        val next = calculateNextMonthlyDueDate(31, LocalDate.of(2026, 2, 10))
        assertEquals(LocalDate.of(2026, 2, 28), next)
    }

    @Test
    fun handlesLeapYearFebruary() {
        val next = calculateNextMonthlyDueDate(31, LocalDate.of(2024, 2, 10))
        assertEquals(LocalDate.of(2024, 2, 29), next)
    }

    @Test
    fun movesToNextMonthWhenDayAlreadyPassed() {
        val next = calculateNextMonthlyDueDate(15, LocalDate.of(2026, 7, 16))
        assertEquals(LocalDate.of(2026, 8, 15), next)
    }
}
