package com.example.personalaccountant.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtTransactionDao {
    @Query("SELECT * FROM debt_transactions WHERE personId = :personId ORDER BY date DESC")
    fun getTransactionsForPerson(personId: Int): Flow<List<DebtTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: DebtTransaction): Long

    @Update
    suspend fun update(transaction: DebtTransaction)

    @Delete
    suspend fun delete(transaction: DebtTransaction)
}
