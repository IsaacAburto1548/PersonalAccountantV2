package com.example.personalaccountant.notifications.parser

import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.utils.parseCurrencyInput
import java.util.regex.Pattern

class GoogleWalletParser : NotificationTransactionParser {
    private val purchasePattern = Pattern.compile(
        "(?:pago|pagado|compra de|charge of)\\s*\\$?\\s*([\\d,.\\s]+)\\s*(?:en|a|to|at)?\\s+([A-Za-z0-9\\s._-]+)",
        Pattern.CASE_INSENSITIVE
    )
    private val walletAmountPattern = Pattern.compile(
        "(?:CRC|₡|COLONES?|COL)?\\s*([0-9][0-9,.\\s]*)",
        Pattern.CASE_INSENSITIVE
    )

    override fun canParse(notification: RawNotification): Boolean {
        return notification.packageName.contains("wallet", ignoreCase = true)
    }

    override fun parse(notification: RawNotification): ParsedNotificationTransaction? {
        val legacyMatcher = purchasePattern.matcher(notification.fullText()).takeIf { it.find() }
        val walletAmountMatcher = walletAmountPattern.matcher(notification.text).takeIf { it.find() }

        val amountText = when {
            walletAmountMatcher != null -> walletAmountMatcher.group(1)
            legacyMatcher != null -> legacyMatcher.group(1)
            else -> null
        }
        val amount = amountText?.let { parseCurrencyInput(it) } ?: return null

        val merchant = notification.title
            .trim()
            .takeIf { it.isNotBlank() && !it.isGoogleWalletTitle() }
            ?: legacyMatcher?.group(2)?.trim()

        return ParsedNotificationTransaction(
            amount = amount,
            merchant = merchant,
            transactionType = TransactionType.EXPENSE,
            description = merchant,
            source = NotificationSource.GOOGLE_WALLET,
            confidence = if (merchant != null) 0.9f else 0.75f,
            rawText = notification.text
        )
    }

    private fun String.isGoogleWalletTitle(): Boolean {
        return equals("Google Wallet", ignoreCase = true) ||
            equals("Billetera de Google", ignoreCase = true)
    }
}
