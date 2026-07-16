package com.example.personalaccountant.data.reconciliation

import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.CapturedTransactionStatus
import com.example.personalaccountant.data.Transaction
import kotlin.math.abs

class ReconciliationEngine {
    fun findCandidates(
        capturedTransactions: List<CapturedTransaction>,
        transactions: List<Transaction>
    ): ReconciliationSummary {
        val candidates = capturedTransactions
            .filter { it.status == CapturedTransactionStatus.PENDING && it.extractedAmount != null }
            .mapNotNull { captured ->
                transactions
                    .mapNotNull { transaction -> score(captured, transaction)?.let { score -> captured to transaction to score } }
                    .maxByOrNull { it.second }
                    ?.takeIf { it.second >= 70 }
                    ?.let { match ->
                        ReconciliationCandidate(
                            capturedTransaction = match.first.first,
                            transaction = match.first.second,
                            score = match.second,
                            reason = buildReason(match.first.first, match.first.second, match.second)
                        )
                    }
            }

        return ReconciliationSummary(candidates.sortedByDescending { it.score })
    }

    private fun score(captured: CapturedTransaction, transaction: Transaction): Int? {
        val amount = captured.extractedAmount ?: return null
        if (amount != transaction.amount) return null

        var score = 55
        val dateDistance = abs(captured.date - transaction.date)
        score += when {
            dateDistance <= ONE_HOUR -> 25
            dateDistance <= ONE_DAY -> 20
            dateDistance <= THREE_DAYS -> 10
            else -> return null
        }

        val merchant = captured.extractedMerchant.orEmpty().lowercase()
        val description = transaction.description.lowercase()
        if (merchant.isNotBlank() && description.contains(merchant)) {
            score += 20
        } else if (merchant.isNotBlank() && merchant.split(" ").any { it.length >= 4 && description.contains(it) }) {
            score += 10
        }

        return score.coerceAtMost(100)
    }

    private fun buildReason(captured: CapturedTransaction, transaction: Transaction, score: Int): String {
        val parts = mutableListOf("monto igual")
        if (abs(captured.date - transaction.date) <= ONE_DAY) parts += "fecha cercana"
        if (!captured.extractedMerchant.isNullOrBlank()) parts += "comercio parecido"
        return "${parts.joinToString(", ")} · confianza $score%"
    }

    private companion object {
        const val ONE_HOUR = 60 * 60 * 1000L
        const val ONE_DAY = 24 * ONE_HOUR
        const val THREE_DAYS = 3 * ONE_DAY
    }
}
