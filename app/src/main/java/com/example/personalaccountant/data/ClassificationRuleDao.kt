package com.example.personalaccountant.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClassificationRuleDao {
    @Query("SELECT * FROM classification_rules")
    fun getAllRules(): Flow<List<ClassificationRule>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ClassificationRule): Long

    @Update
    suspend fun update(rule: ClassificationRule)

    @Delete
    suspend fun delete(rule: ClassificationRule)
}
