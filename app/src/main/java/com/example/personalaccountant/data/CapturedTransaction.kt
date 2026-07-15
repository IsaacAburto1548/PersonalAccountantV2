package com.example.personalaccountant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "captured_transactions")
data class CapturedTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalText: String,
    val extractedAmount: Double?,
    val extractedMerchant: String?,
    val extractedCategory: String? = null,
    val extractedType: String? = null,
    val date: Long,
    val sourcePackage: String,
    val status: String = "PENDING" // "PENDING", "CLASSIFIED", "DISCARDED"
)
