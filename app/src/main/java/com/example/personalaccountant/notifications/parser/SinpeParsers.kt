package com.example.personalaccountant.notifications.parser

import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.utils.parseCurrencyInput
import java.util.regex.Pattern

class SinpeReceivedParser : NotificationTransactionParser {
    private val pattern = Pattern.compile(
        "Ha recibido\\s+([\\d,.\\s]+)\\s*colones.*?de\\s+(.*?)\\.",
        Pattern.CASE_INSENSITIVE
    )

    override fun canParse(notification: RawNotification): Boolean {
        return notification.fullText().contains("Ha recibido", ignoreCase = true) &&
            notification.fullText().contains("SINPE", ignoreCase = true)
    }

    override fun parse(notification: RawNotification): ParsedNotificationTransaction? {
        val matcher = pattern.matcher(notification.fullText())
        if (!matcher.find()) return null

        val sender = matcher.group(2)?.trim()
        return ParsedNotificationTransaction(
            amount = matcher.group(1)?.let { parseCurrencyInput(it) },
            merchant = sender,
            transactionType = TransactionType.INCOME,
            description = sender,
            source = NotificationSource.SINPE_RECEIVED,
            confidence = 0.9f,
            rawText = notification.text
        )
    }
}

class SinpeSentParser : NotificationTransactionParser {
    private val pattern = Pattern.compile(
        "(?:enviado|transferido|pagado)\\s+([\\d,.\\s]+)\\s*colones.*?(?:a|para)\\s+(.*?)\\.",
        Pattern.CASE_INSENSITIVE
    )

    override fun canParse(notification: RawNotification): Boolean {
        return notification.fullText().contains("SINPE", ignoreCase = true) &&
            !notification.fullText().contains("Ha recibido", ignoreCase = true)
    }

    override fun parse(notification: RawNotification): ParsedNotificationTransaction? {
        val matcher = pattern.matcher(notification.fullText())
        if (!matcher.find()) return null

        val recipient = matcher.group(2)?.trim()
        return ParsedNotificationTransaction(
            amount = matcher.group(1)?.let { parseCurrencyInput(it) },
            merchant = recipient,
            transactionType = TransactionType.EXPENSE,
            description = recipient,
            source = NotificationSource.SINPE_SENT,
            confidence = 0.75f,
            rawText = notification.text
        )
    }
}
