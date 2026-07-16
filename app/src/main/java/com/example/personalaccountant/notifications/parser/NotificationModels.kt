package com.example.personalaccountant.notifications.parser

import com.example.personalaccountant.data.TransactionType

data class RawNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val notificationKey: String?
)

enum class NotificationSource {
    BANCO_NACIONAL_SMS,
    SINPE_RECEIVED,
    SINPE_SENT,
    GOOGLE_WALLET,
    GENERIC_BANK,
    UNKNOWN
}

data class ParsedNotificationTransaction(
    val amount: Long?,
    val merchant: String?,
    val transactionType: TransactionType?,
    val description: String?,
    val source: NotificationSource,
    val confidence: Float,
    val rawText: String
)

interface NotificationTransactionParser {
    fun canParse(notification: RawNotification): Boolean
    fun parse(notification: RawNotification): ParsedNotificationTransaction?
}
