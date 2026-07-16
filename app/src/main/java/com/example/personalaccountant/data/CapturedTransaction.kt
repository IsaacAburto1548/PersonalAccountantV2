package com.example.personalaccountant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "captured_transactions")
data class CapturedTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalText: String,
    val extractedAmount: Long?,
    val extractedMerchant: String?,
    val extractedCategory: String? = null,
    val extractedType: TransactionType? = null,
    val date: Long,
    val sourcePackage: String,
    val status: CapturedTransactionStatus = CapturedTransactionStatus.PENDING,
    val captureFingerprint: String? = null,
    val isPossibleDuplicate: Boolean = false,
    val classifiedTransactionId: Int? = null,
    val classifiedDebtTransactionId: Int? = null
)
