package com.example.personalaccountant.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CapturedTransactionDao {
    @Query("SELECT * FROM captured_transactions ORDER BY date DESC")
    fun getAll(): Flow<List<CapturedTransaction>>

    @Query("SELECT * FROM captured_transactions WHERE status = 'PENDING' ORDER BY date DESC")
    fun getPendingTransactions(): Flow<List<CapturedTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: CapturedTransaction): Long

    @Update
    suspend fun update(transaction: CapturedTransaction)

    @Delete
    suspend fun delete(transaction: CapturedTransaction)
    
    @Query("UPDATE captured_transactions SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Int, status: String)
}
