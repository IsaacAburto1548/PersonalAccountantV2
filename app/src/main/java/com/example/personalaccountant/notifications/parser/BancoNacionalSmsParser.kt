package com.example.personalaccountant.notifications.parser

import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.utils.parseCurrencyInput
import java.util.regex.Pattern

class BancoNacionalSmsParser : NotificationTransactionParser {
    private val debitPattern = Pattern.compile(
        "BN informa(.*?)(?:Debito a su cuenta|Retiro desde el CAJERO).*?por\\s+([\\d,.\\s]+)\\s*col",
        Pattern.CASE_INSENSITIVE
    )

    override fun canParse(notification: RawNotification): Boolean {
        val text = notification.fullText()
        return text.contains("BN informa", ignoreCase = true) &&
            (text.contains("Debito", ignoreCase = true) || text.contains("Retiro", ignoreCase = true))
    }

    override fun parse(notification: RawNotification): ParsedNotificationTransaction? {
        val matcher = debitPattern.matcher(notification.fullText())
        if (!matcher.find()) return null

        val merchantRaw = matcher.group(1)?.trim()?.removePrefix(".")?.trim()
        val merchant = if (merchantRaw.isNullOrEmpty() || merchantRaw.contains("DEBITO CTA AHORROS")) {
            "Banco/Cajero/Pago Servicios"
        } else {
            merchantRaw
        }

        return ParsedNotificationTransaction(
            amount = matcher.group(2)?.let { parseCurrencyInput(it) },
            merchant = merchant,
            transactionType = TransactionType.EXPENSE,
            description = merchant,
            source = NotificationSource.BANCO_NACIONAL_SMS,
            confidence = 0.9f,
            rawText = notification.text
        )
    }
}

internal fun RawNotification.fullText(): String = "$title $text"
