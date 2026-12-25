package com.example.data.local

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId

class TokenUsageRepository(private val dao: TokenUsageDao) {

    suspend fun recordUsage(
        model: String,
        promptTokens: Int,
        completionTokens: Int,
        totalTokens: Int,
        isEstimated: Boolean,
        timestampMs: Long = System.currentTimeMillis(),
        source: String = TokenUsageEntity.SOURCE_CHAT,
        roleplayMode: String = "",
    ) {
        val safePrompt = promptTokens.coerceAtLeast(0)
        val safeCompletion = completionTokens.coerceAtLeast(0)
        val safeTotal = totalTokens.coerceAtLeast(0)
        dao.insertUsage(
            TokenUsageEntity(
                timestamp = timestampMs,
                model = model,
                promptTokens = safePrompt,
                completionTokens = safeCompletion,
                totalTokens = safeTotal,
                isEstimated = isEstimated,
                source = source,
                roleplayMode = roleplayMode,
            ),
        )
    }

    fun observeTotalTokensInRange(startMs: Long, endMs: Long): Flow<Long> =
        dao.observeTotalTokensInRange(startMs, endMs)

    fun observeTotalRoleplayTokensInRange(startMs: Long, endMs: Long): Flow<Long> =
        dao.observeTotalTokensBySourceInRange(startMs, endMs, TokenUsageEntity.SOURCE_ROLEPLAY)

    suspend fun getTotalTokensInRange(startMs: Long, endMs: Long): Long =
        dao.getTotalTokensInRange(startMs, endMs)

    fun observeUsageInRange(startMs: Long, endMs: Long): Flow<List<TokenUsageEntity>> =
        dao.observeUsageInRange(startMs, endMs)

    suspend fun getUsageInRange(startMs: Long, endMs: Long): List<TokenUsageEntity> =
        dao.getUsageInRange(startMs, endMs)

    suspend fun getRoleplayUsageInRange(startMs: Long, endMs: Long): List<TokenUsageEntity> =
        dao.getUsageBySourceInRange(startMs, endMs, TokenUsageEntity.SOURCE_ROLEPLAY)

    fun observeAllUsage(): Flow<List<TokenUsageEntity>> = dao.observeAllUsage()

    suspend fun pruneOlderThan13Months(
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int {
        val cutoffMs = Instant.ofEpochMilli(nowMs)
            .atZone(zoneId)
            .minusMonths(RETENTION_MONTHS)
            .toInstant()
            .toEpochMilli()
        return dao.deleteOlderThan(cutoffMs)
    }

    companion object {
        const val RETENTION_MONTHS = 13L
    }
}
