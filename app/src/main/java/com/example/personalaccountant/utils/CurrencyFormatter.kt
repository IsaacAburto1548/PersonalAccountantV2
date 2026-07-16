package com.example.personalaccountant.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

fun formatCurrency(amount: Long): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ' '
    }
    val formatter = DecimalFormat("#,##0", symbols)
    return formatter.format(amount)
}

fun formatCurrency(amount: Double): String = formatCurrency(amount.roundToLong())

fun formatCurrencyWithSymbol(amount: Long): String {
    return "\u20A1${formatCurrency(amount)}"
}

fun formatCurrencyWithSymbol(amount: Double): String = formatCurrencyWithSymbol(amount.roundToLong())

fun parseCurrencyInput(value: String): Long? {
    val cleaned = value
        .replace("\u20A1", "")
        .replace("CRC", "", ignoreCase = true)
        .replace("colones", "", ignoreCase = true)
        .replace("col", "", ignoreCase = true)
        .trim()
        .replace(" ", "")

    if (cleaned.isBlank()) return null

    val normalized = when {
        cleaned.contains(".") && cleaned.contains(",") -> {
            val lastDot = cleaned.lastIndexOf('.')
            val lastComma = cleaned.lastIndexOf(',')
            if (lastComma > lastDot) {
                cleaned.replace(".", "").replace(",", ".")
            } else {
                cleaned.replace(",", "")
            }
        }
        cleaned.count { it == ',' } == 1 && cleaned.substringAfter(',').length <= 2 -> {
            cleaned.replace(",", ".")
        }
        cleaned.count { it == '.' } == 1 && cleaned.substringAfter('.').length <= 2 -> {
            cleaned
        }
        else -> cleaned.replace(",", "").replace(".", "")
    }

    return normalized.toDoubleOrNull()?.roundToLong()
}
