package com.example.personalaccountant.notifications.parser

class NotificationParserRegistry(
    private val parsers: List<NotificationTransactionParser>
) {
    fun parse(notification: RawNotification): ParsedNotificationTransaction? {
        return parsers.firstNotNullOfOrNull { parser ->
            if (parser.canParse(notification)) parser.parse(notification) else null
        }
    }
}
