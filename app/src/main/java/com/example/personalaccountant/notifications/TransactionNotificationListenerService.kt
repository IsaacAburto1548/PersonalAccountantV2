package com.example.personalaccountant.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.personalaccountant.data.CapturedTransactionStatus
import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.prefs.PreferenceManager
import com.example.personalaccountant.data.repository.FinanceRepository
import com.example.personalaccountant.notifications.parser.NotificationParserRegistry
import com.example.personalaccountant.notifications.parser.RawNotification
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.security.MessageDigest
import javax.inject.Inject

@AndroidEntryPoint
class TransactionNotificationListenerService : NotificationListenerService() {

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    @Inject
    lateinit var financeRepository: FinanceRepository

    @Inject
    lateinit var parserRegistry: NotificationParserRegistry

    @Inject
    lateinit var preferenceManager: PreferenceManager

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (!isRelevantPackage(packageName)) return

        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        val rawNotification = RawNotification(
            packageName = packageName,
            title = title,
            text = text,
            postedAt = sbn.postTime,
            notificationKey = sbn.key
        )

        val parsed = parserRegistry.parse(rawNotification) ?: return

        scope.launch {
            financeRepository.addCapturedTransaction(
                CapturedTransaction(
                    originalText = text,
                    extractedAmount = parsed.amount,
                    extractedMerchant = parsed.merchant,
                    extractedType = parsed.transactionType,
                    date = sbn.postTime,
                    sourcePackage = packageName,
                    status = CapturedTransactionStatus.PENDING,
                    captureFingerprint = buildFingerprint(packageName, text, parsed.amount, sbn.postTime)
                )
            )
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) = Unit

    private fun isRelevantPackage(packageName: String): Boolean {
        return preferenceManager.shouldMonitorNotificationPackage(packageName)
    }

    private fun buildFingerprint(packageName: String, text: String, amount: Long?, postedAt: Long): String {
        val timeBucket = postedAt / 120_000L
        val normalized = "$packageName|${text.lowercase().replace(Regex("\\s+"), " ").trim()}|$amount|$timeBucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
