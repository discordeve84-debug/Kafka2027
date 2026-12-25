package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "roleplay_messages",
    indices = [Index(value = ["modeId"])],
)
data class RoleplayMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeId: String,
    val role: String, // "user", "assistant", "error"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
)
