package com.example.personalaccountant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "persons")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val balance: Long = 0L // Positive: they owe me, Negative: I owe them
)

data class PersonWithCalculatedBalance(
    val id: Int,
    val name: String,
    val storedBalance: Long,
    val calculatedBalance: Long
) {
    fun asPerson(): Person {
        return Person(id = id, name = name, balance = calculatedBalance)
    }
}
