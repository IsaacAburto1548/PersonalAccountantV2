# Notification Parser Plan

## Goal

The notification listener should capture raw Android notifications and delegate parsing to pure Kotlin parsers that can be unit tested.

## Raw Model

```kotlin
data class RawNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val notificationKey: String?
)
```

## Parsed Model

```kotlin
data class ParsedNotificationTransaction(
    val amount: Long?,
    val currency: CurrencyCode?,
    val merchant: String?,
    val transactionType: TransactionType?,
    val description: String?,
    val source: NotificationSource,
    val confidence: Float,
    val rawText: String
)
```

## Parser Interface

```kotlin
interface NotificationTransactionParser {
    fun canParse(notification: RawNotification): Boolean
    fun parse(notification: RawNotification): ParsedNotificationTransaction?
}
```

## Parsers

- `BancoNacionalSmsParser`
- `SinpeReceivedParser`
- `SinpeSentParser`
- `GoogleWalletParser`
- `GenericBankNotificationParser`

The generic parser should be conservative and only run for explicitly allowed packages.

## App Filtering

Avoid broad checks such as:

```kotlin
packageName.contains("bank")
```

Use user-configurable exact package names instead.

## Privacy

Do not log:

- Full notification text.
- Account numbers.
- Personal names.
- Amounts.
- API keys.
- Imported statement contents.

## Duplicate Handling

Create a fingerprint from:

- Source package.
- Normalized text.
- Parsed amount.
- Rounded timestamp window.

If a likely duplicate exists, mark it as possible duplicate instead of auto-deleting it.

## Classification Idempotency

Classification must:

1. Check the captured transaction is still pending.
2. Create the final transaction or debt record.
3. Link the created record back to the capture.
4. Mark the capture classified.
5. Do all steps in one Room transaction.
