package com.example.personalaccountant.data.reconciliation

import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.Transaction

data class ReconciliationCandidate(
    val capturedTransaction: CapturedTransaction,
    val transaction: Transaction,
    val score: Int,
    val reason: String
)

data class ReconciliationSummary(
    val candidates: List<ReconciliationCandidate>
) {
    val totalCandidates: Int = candidates.size
}
