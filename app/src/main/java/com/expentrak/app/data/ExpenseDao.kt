package com.expentrak.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE timestamp >= :startMs ORDER BY timestamp DESC")
    fun observeSince(startMs: Long): Flow<List<Expense>>

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<Expense>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(expenses: List<Expense>): List<Long>

    @Update
    suspend fun update(expense: Expense)

    @Delete
    suspend fun delete(expense: Expense)

    @Query("SELECT COUNT(*) FROM expenses WHERE externalHash = :hash")
    suspend fun existsByHash(hash: String): Int

    @Query("DELETE FROM expenses")
    suspend fun clearAll()

    // On-device AI learning patterns
    @Query("SELECT * FROM learned_patterns")
    suspend fun getAllPatterns(): List<LearnedPattern>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPattern(pattern: LearnedPattern)

    @Query("SELECT * FROM learned_patterns WHERE keyword = :keyword LIMIT 1")
    suspend fun getPattern(keyword: String): LearnedPattern?

    @Query("SELECT COUNT(*) FROM learned_patterns")
    fun observeLearnedCount(): Flow<Int>
}
