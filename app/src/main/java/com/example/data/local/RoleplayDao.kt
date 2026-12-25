package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoleplayDao {
    @Query("SELECT * FROM roleplay_messages WHERE modeId = :modeId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(modeId: String): Flow<List<RoleplayMessageEntity>>

    @Query("SELECT * FROM roleplay_messages WHERE modeId = :modeId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessages(modeId: String): List<RoleplayMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: RoleplayMessageEntity): Long

    @Query("DELETE FROM roleplay_messages WHERE modeId = :modeId")
    suspend fun clearModeMessages(modeId: String)
}
