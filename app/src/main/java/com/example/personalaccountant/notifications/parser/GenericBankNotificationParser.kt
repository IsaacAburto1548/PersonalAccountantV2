package com.example.personalaccountant.notifications.parser

class GenericBankNotificationParser : NotificationTransactionParser {
    override fun canParse(notification: RawNotification): Boolean {
        val text = notification.fullText()
        return text.contains("BN informa", ignoreCase = true) ||
            text.contains("Ha recibido", ignoreCase = true) ||
            text.contains("debito", ignoreCase = true)
    }

    override fun parse(notification: RawNotification): ParsedNotificationTransaction {
        return ParsedNotificationTransaction(
            amount = null,
            merchant = "Notificacion no reconocida",
            transactionType = null,
            description = "Notificacion bancaria pendiente de clasificar",
            source = NotificationSource.GENERIC_BANK,
            confidence = 0.25f,
            rawText = notification.text
        )
    }
}
