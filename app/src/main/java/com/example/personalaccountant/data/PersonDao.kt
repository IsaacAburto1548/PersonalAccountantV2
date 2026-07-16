package com.example.personalaccountant.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM persons ORDER BY name ASC")
    fun getAllPersons(): Flow<List<Person>>

    @Query("""
        SELECT
            persons.id AS id,
            persons.name AS name,
            persons.balance AS storedBalance,
            COALESCE(SUM(
                CASE debt_transactions.type
                    WHEN 'LENT' THEN debt_transactions.amount
                    WHEN 'BORROWED' THEN -debt_transactions.amount
                    WHEN 'REPAYMENT_FROM' THEN -debt_transactions.amount
                    WHEN 'REPAYMENT_TO' THEN debt_transactions.amount
                    ELSE 0
                END
            ), 0) AS calculatedBalance
        FROM persons
        LEFT JOIN debt_transactions ON debt_transactions.personId = persons.id
        GROUP BY persons.id
        ORDER BY persons.name ASC
    """)
    fun getAllPersonsWithCalculatedBalance(): Flow<List<PersonWithCalculatedBalance>>

    @Query("SELECT * FROM persons WHERE id = :id LIMIT 1")
    suspend fun getPersonById(id: Int): Person?

    @Query("""
        SELECT COALESCE(SUM(
            CASE type
                WHEN 'LENT' THEN amount
                WHEN 'BORROWED' THEN -amount
                WHEN 'REPAYMENT_FROM' THEN -amount
                WHEN 'REPAYMENT_TO' THEN amount
                ELSE 0
            END
        ), 0)
        FROM debt_transactions
        WHERE personId = :personId
    """)
    suspend fun calculateBalance(personId: Int): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(person: Person): Long

    @Update
    suspend fun update(person: Person)

    @Delete
    suspend fun delete(person: Person)
    
    @Query("UPDATE persons SET balance = :newBalance WHERE id = :id")
    suspend fun updateBalance(id: Int, newBalance: Long)

    @Query("UPDATE persons SET balance = balance + :delta WHERE id = :id")
    suspend fun adjustBalance(id: Int, delta: Long): Int
}
