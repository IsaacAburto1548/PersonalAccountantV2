package com.example.personalaccountant.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "debt_transactions",
    foreignKeys = [
        ForeignKey(
            entity = Person::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("personId")]
)
data class DebtTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val personId: Int,
    val amount: Double,
    val type: String, // "LENT", "BORROWED", "REPAYMENT_FROM", "REPAYMENT_TO"
    val date: Long,
    val description: String
)
