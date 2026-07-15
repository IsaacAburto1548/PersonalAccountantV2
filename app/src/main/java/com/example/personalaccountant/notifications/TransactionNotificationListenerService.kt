package com.example.personalaccountant.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.personalaccountant.data.AppDatabase
import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.repository.FinanceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.regex.Pattern

class TransactionNotificationListenerService : NotificationListenerService() {

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private lateinit var financeRepository: FinanceRepository

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getDatabase(applicationContext)
        financeRepository = FinanceRepository(database)
        Log.d("NotificationListener", "TransactionNotificationListenerService created")
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        Log.d("NotificationListener", "Received notification from $packageName: $title - $text")

        // Filter packages that we care about (SMS apps, Google Wallet, Banking Apps)
        // You can add more package names here if needed.
        val isRelevantPackage = packageName.contains("messaging") || // Google Messages, Samsung Messages, etc.
                packageName.contains("mms") ||
                packageName.contains("wallet") || // Google Wallet
                packageName.contains("bank") || // Generic bank app
                packageName.contains("banc") // Spanish bank app

        if (!isRelevantPackage) return

        // We only care about transactions
        val parsedData = parseNotificationText(text, title)

        if (parsedData != null) {
            val (amount, merchant) = parsedData
            Log.d("NotificationListener", "Parsed Transaction - Amount: $amount, Merchant: $merchant")
            
            scope.launch {
                val transaction = CapturedTransaction(
                    originalText = text,
                    extractedAmount = amount,
                    extractedMerchant = merchant,
                    date = sbn.postTime,
                    sourcePackage = packageName,
                    status = "PENDING"
                )
                financeRepository.addCapturedTransaction(transaction)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Not needed for now
    }

    /**
     * Tries to extract amount and merchant from notification text.
     * Returns a Pair(amount, merchant) if successful, or null if it doesn't match known patterns.
     */
    private fun parseNotificationText(text: String, title: String): Pair<Double?, String?>? {
        val fullText = "$title $text"
        
        // Pattern 1: BN informa DEBITO ... por 63,387.00 col
        // Matches: "BN informa DEBITO CTA AHORROS PAGOS SERVICIOS Debito a su cuenta XX501-1 por 63,387.00 col el 30/06/2026"
        // Also matches: "BN informa GILBERTO 83278109 Debito a su cuenta XX501-1 por 34,000.00 col..."
        val pattern1 = Pattern.compile("BN informa(.*?)(?:Debito a su cuenta|Retiro desde el CAJERO).*?por\\s+([\\d,]+\\.?\\d*)\\s*col", Pattern.CASE_INSENSITIVE)
        val matcher1 = pattern1.matcher(fullText)
        if (matcher1.find()) {
            val merchantRaw = matcher1.group(1)?.trim()?.removePrefix(".")?.trim()
            val amountStr = matcher1.group(2)?.replace(",", "")
            val amount = amountStr?.toDoubleOrNull()
            // Clean up merchant name
            val merchant = if (merchantRaw.isNullOrEmpty() || merchantRaw.contains("DEBITO CTA AHORROS")) {
                "Banco/Cajero/Pago Servicios"
            } else {
                merchantRaw
            }
            return Pair(amount, merchant)
        }

        // Pattern 2: SINPE MOVIL received
        // Matches: "Ha recibido 1845 colones por BN SINPE MOVIL de MARLIN_TORRES_RUGAMA. Sin_Descripcion."
        val pattern2 = Pattern.compile("Ha recibido\\s+([\\d,]+\\.?\\d*)\\s*colones.*?de\\s+(.*?)\\.", Pattern.CASE_INSENSITIVE)
        val matcher2 = pattern2.matcher(fullText)
        if (matcher2.find()) {
            val amountStr = matcher2.group(1)?.replace(",", "")
            val amount = amountStr?.toDoubleOrNull()
            val merchant = matcher2.group(2)?.trim()
            return Pair(amount, merchant)
        }
        
        // Pattern 3: Google Wallet or generic purchase
        // Example: "Has pagado $15.50 a Starbucks"
        val pattern3 = Pattern.compile("(?:pago|pagado|compra de|charge of)\\s*\\$?\\s*([\\d,]+\\.?\\d*)\\s*(?:en|a|to|at)?\\s+([A-Za-z0-9\\s]+)", Pattern.CASE_INSENSITIVE)
        val matcher3 = pattern3.matcher(fullText)
        if (matcher3.find()) {
             val amountStr = matcher3.group(1)?.replace(",", "")
             val amount = amountStr?.toDoubleOrNull()
             val merchant = matcher3.group(2)?.trim()
             return Pair(amount, merchant)
        }

        // If it doesn't match any strict pattern but has "BN informa" or seems like a bank message,
        // we can still capture it as an unknown format and let the user fill in the blanks.
        if (fullText.contains("BN informa", ignoreCase = true) || fullText.contains("Ha recibido", ignoreCase = true) || fullText.contains("debito", ignoreCase = true)) {
             return Pair(null, "Notificación no reconocida")
        }

        return null
    }
}
