package com.example.personalaccountant.notifications.parser

import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.utils.parseCurrencyInput
import java.util.regex.Pattern

class GoogleWalletParser : NotificationTransactionParser {
    private val purchasePattern = Pattern.compile(
        "(?:pago|pagado|compra de|charge of)\\s*\\$?\\s*([\\d,.\\s]+)\\s*(?:en|a|to|at)?\\s+([A-Za-z0-9\\s._-]+)",
        Pattern.CASE_INSENSITIVE
    )

    override fun canParse(notification: RawNotification): Boolean {
        return notification.packageName.contains("wallet", ignoreCase = true)
    }

    override fun parse(notification: RawNotification): ParsedNotificationTransaction? {
        val matcher = purchasePattern.matcher(notification.fullText())
        if (!matcher.find()) return null

        val merchant = matcher.group(2)?.trim()
        return ParsedNotificationTransaction(
            amount = matcher.group(1)?.let { parseCurrencyInput(it) },
            merchant = merchant,
            transactionType = TransactionType.EXPENSE,
            description = merchant,
            source = NotificationSource.GOOGLE_WALLET,
            confidence = 0.75f,
            rawText = notification.text
        )
    }
}
