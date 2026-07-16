package com.example.personalaccountant

import com.example.personalaccountant.notifications.parser.BancoNacionalSmsParser
import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.notifications.parser.GoogleWalletParser
import com.example.personalaccountant.notifications.parser.NotificationParserRegistry
import com.example.personalaccountant.notifications.parser.NotificationSource
import com.example.personalaccountant.notifications.parser.RawNotification
import com.example.personalaccountant.notifications.parser.SinpeReceivedParser
import com.example.personalaccountant.notifications.parser.SinpeSentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class NotificationParserTest {
    private val registry = NotificationParserRegistry(
        listOf(
            BancoNacionalSmsParser(),
            SinpeReceivedParser(),
            SinpeSentParser(),
            GoogleWalletParser()
        )
    )

    @Test
    fun parsesBancoNacionalDebit() {
        val parsed = registry.parse(
            RawNotification(
                packageName = "com.google.android.apps.messaging",
                title = "BN informa",
                text = "BN informa DEBITO CTA AHORROS PAGOS SERVICIOS Debito a su cuenta XX501-1 por 63,387.00 col el 30/06/2026",
                postedAt = 1L,
                notificationKey = null
            )
        )

        assertNotNull(parsed)
        assertEquals(63387L, parsed?.amount)
        assertEquals(TransactionType.EXPENSE, parsed?.transactionType)
        assertEquals(NotificationSource.BANCO_NACIONAL_SMS, parsed?.source)
    }

    @Test
    fun parsesSinpeReceived() {
        val parsed = registry.parse(
            RawNotification(
                packageName = "com.google.android.apps.messaging",
                title = "BN SINPE",
                text = "Ha recibido 23.500 colones por BN SINPE MOVIL de TERESA CAROLINA. Sin_Descripcion.",
                postedAt = 1L,
                notificationKey = null
            )
        )

        assertNotNull(parsed)
        assertEquals(23500L, parsed?.amount)
        assertEquals(TransactionType.INCOME, parsed?.transactionType)
        assertEquals(NotificationSource.SINPE_RECEIVED, parsed?.source)
    }

    @Test
    fun parsesGoogleWalletPurchase() {
        val parsed = registry.parse(
            RawNotification(
                packageName = "com.google.android.apps.walletnfcrel",
                title = "Google Wallet",
                text = "Has pagado 2305 en MEGASUPER",
                postedAt = 1L,
                notificationKey = null
            )
        )

        assertNotNull(parsed)
        assertEquals(2305L, parsed?.amount)
        assertEquals(TransactionType.EXPENSE, parsed?.transactionType)
        assertEquals(NotificationSource.GOOGLE_WALLET, parsed?.source)
    }

    @Test
    fun parsesGoogleWalletCostaRicaPurchase() {
        val parsed = registry.parse(
            RawNotification(
                packageName = "com.google.android.apps.walletnfcrel",
                title = "MINISUPER Y LICORERA J J M",
                text = "CRC3,525.00 con BN DÉBITO AGUA ••6747",
                postedAt = 1L,
                notificationKey = null
            )
        )

        assertNotNull(parsed)
        assertEquals(3525L, parsed?.amount)
        assertEquals("MINISUPER Y LICORERA J J M", parsed?.merchant)
        assertEquals(TransactionType.EXPENSE, parsed?.transactionType)
        assertEquals(NotificationSource.GOOGLE_WALLET, parsed?.source)
    }
}
