package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TokenUsageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsage(entry: TokenUsageEntity): Long

    @Query("SELECT COALESCE(SUM(total_tokens), 0) FROM token_usage WHERE ts_millis >= :startMs AND ts_millis < :endMs")
    fun observeTotalTokensInRange(startMs: Long, endMs: Long): Flow<Long>

    @Query("SELECT COALESCE(SUM(total_tokens), 0) FROM token_usage WHERE ts_millis >= :startMs AND ts_millis < :endMs")
    suspend fun getTotalTokensInRange(startMs: Long, endMs: Long): Long

    @Query("SELECT COALESCE(SUM(total_tokens), 0) FROM token_usage WHERE ts_millis >= :startMs AND ts_millis < :endMs AND source = :source")
    fun observeTotalTokensBySourceInRange(startMs: Long, endMs: Long, source: String): Flow<Long>

    @Query("SELECT * FROM token_usage WHERE ts_millis >= :startMs AND ts_millis < :endMs ORDER BY ts_millis ASC")
    fun observeUsageInRange(startMs: Long, endMs: Long): Flow<List<TokenUsageEntity>>

    @Query("SELECT * FROM token_usage WHERE ts_millis >= :startMs AND ts_millis < :endMs ORDER BY ts_millis ASC")
    suspend fun getUsageInRange(startMs: Long, endMs: Long): List<TokenUsageEntity>

    @Query("SELECT * FROM token_usage WHERE ts_millis >= :startMs AND ts_millis < :endMs AND source = :source ORDER BY ts_millis ASC")
    suspend fun getUsageBySourceInRange(startMs: Long, endMs: Long, source: String): List<TokenUsageEntity>

    @Query("SELECT * FROM token_usage ORDER BY ts_millis ASC")
    fun observeAllUsage(): Flow<List<TokenUsageEntity>>

    @Query("DELETE FROM token_usage WHERE ts_millis < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long): Int
}
