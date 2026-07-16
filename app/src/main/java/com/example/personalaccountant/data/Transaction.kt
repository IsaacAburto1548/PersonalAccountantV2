package com.example.personalaccountant.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("accountId"),
        Index("sourceCapturedTransactionId"),
        Index("sourceImportBatchId")
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: TransactionType,
    val amount: Long,
    val date: Long, // Timestamp
    val description: String,
    val category: String,
    val accountId: Int,
    val creditCardPaymentAmount: Long? = null, // Amount applied to credit card (for CREDIT_PAYMENT type)
    val sourceType: TransactionSourceType = TransactionSourceType.MANUAL,
    val sourceCapturedTransactionId: Int? = null,
    val sourceReceiptId: Int? = null,
    val sourceImportBatchId: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
