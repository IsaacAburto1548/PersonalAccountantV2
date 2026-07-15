package com.example.personalaccountant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "classification_rules")
data class ClassificationRule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val keyword: String,
    val suggestedPersonId: Int?, // Null if rule is for a regular transaction, not a person
    val suggestedCategory: String?,
    val suggestedTransactionType: String? // "INCOME", "EXPENSE", "LENT", "BORROWED", etc.
)
