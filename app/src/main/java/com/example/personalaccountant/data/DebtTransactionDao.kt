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
    @Query("SELECT * FROM debt_transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<DebtTransaction>>

    @Query("SELECT * FROM debt_transactions WHERE personId = :personId ORDER BY date DESC")
    fun getTransactionsForPerson(personId: Int): Flow<List<DebtTransaction>>

    @Query("SELECT * FROM debt_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): DebtTransaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: DebtTransaction): Long

    @Update
    suspend fun update(transaction: DebtTransaction)

    @Delete
    suspend fun delete(transaction: DebtTransaction)
}
