package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "token_usage",
    indices = [Index(value = ["ts_millis"])],
)
data class TokenUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "ts_millis") val timestamp: Long,
    @ColumnInfo(name = "model") val model: String,
    @ColumnInfo(name = "prompt_tokens") val promptTokens: Int,
    @ColumnInfo(name = "completion_tokens") val completionTokens: Int,
    @ColumnInfo(name = "total_tokens") val totalTokens: Int,
    @ColumnInfo(name = "estimasi") val isEstimated: Boolean,
    @ColumnInfo(name = "source") val source: String = SOURCE_CHAT,
    @ColumnInfo(name = "roleplay_mode") val roleplayMode: String = "",
) {
    companion object {
        const val SOURCE_CHAT = "chat"
        const val SOURCE_ROLEPLAY = "roleplay"
    }
}
