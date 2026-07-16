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

    @Query("SELECT * FROM captured_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): CapturedTransaction?

    @Query("SELECT * FROM captured_transactions WHERE captureFingerprint = :fingerprint AND status = 'PENDING' LIMIT 1")
    suspend fun getPendingByFingerprint(fingerprint: String): CapturedTransaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: CapturedTransaction): Long

    @Update
    suspend fun update(transaction: CapturedTransaction)

    @Delete
    suspend fun delete(transaction: CapturedTransaction)
    
    @Query("UPDATE captured_transactions SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Int, status: CapturedTransactionStatus)

    @Query("UPDATE captured_transactions SET status = 'CLASSIFIED', classifiedTransactionId = :transactionId WHERE id = :id")
    suspend fun markClassifiedAsTransaction(id: Int, transactionId: Int)

    @Query("UPDATE captured_transactions SET status = 'CLASSIFIED', classifiedDebtTransactionId = :debtTransactionId WHERE id = :id")
    suspend fun markClassifiedAsDebt(id: Int, debtTransactionId: Int)
}
