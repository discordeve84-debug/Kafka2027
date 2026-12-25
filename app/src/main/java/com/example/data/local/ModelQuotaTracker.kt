package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.network.NineRouterApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class QuotaSignalKind {
    CHAT_COMPLETION,
    WEB_SEARCH,
    MODELS_LIST,
    USAGE_PROBE,
}

data class NineRouterQuotaSignal(
    val kind: QuotaSignalKind,
    val baseUrl: String,
    val apiKey: String,
    val modelName: String,
    val httpCode: Int,
    val isSuccess: Boolean,
    val headers: Map<String, String> = emptyMap(),
    val rawBody: String = "",
    val nowMs: Long = System.currentTimeMillis(),
)

data class ModelQuotaStatus(
    val scopeKey: String = "",
    val modelName: String = "",
    val isExhausted: Boolean = false,
    val refillAtEpochMs: Long? = null,
    val providerLimitTokens: Long? = null,
    val providerRemainingTokens: Long? = null,
    val providerUsedTokens: Long? = null,
    val lastErrorCode: Int? = null,
    val statusReason: String? = null,
    val sourceLabel: String? = null,
    val updatedAtEpochMs: Long = 0L,
) {
    fun isActivelyExhausted(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isExhausted) {
            val resetAt = refillAtEpochMs
            if (resetAt == null || nowMs < resetAt) return true
        }
        val limit = providerLimitTokens ?: 0L
        val remaining = providerRemainingTokens
        return limit > 0L && remaining != null && remaining <= 0L &&
            (refillAtEpochMs == null || nowMs < refillAtEpochMs)
    }

    fun effectiveRefillAtMs(nextMidnightEpochMs: Long): Long? {
        return refillAtEpochMs ?: if (isExhausted) nextMidnightEpochMs else null
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("scopeKey", scopeKey)
        put("modelName", modelName)
        put("isExhausted", isExhausted)
        if (refillAtEpochMs != null) put("refillAtEpochMs", refillAtEpochMs)
        if (providerLimitTokens != null) put("providerLimitTokens", providerLimitTokens)
        if (providerRemainingTokens != null) put("providerRemainingTokens", providerRemainingTokens)
        if (providerUsedTokens != null) put("providerUsedTokens", providerUsedTokens)
        if (lastErrorCode != null) put("lastErrorCode", lastErrorCode)
        if (!statusReason.isNullOrBlank()) put("statusReason", statusReason)
        if (!sourceLabel.isNullOrBlank()) put("sourceLabel", sourceLabel)
        put("updatedAtEpochMs", updatedAtEpochMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): ModelQuotaStatus? {
            if (obj == null) return null
            val scopeKey = obj.optString("scopeKey").trim()
            if (scopeKey.isEmpty()) return null
            return ModelQuotaStatus(
                scopeKey = scopeKey,
                modelName = obj.optString("modelName"),
                isExhausted = obj.optBoolean("isExhausted", false),
                refillAtEpochMs = obj.optLong("refillAtEpochMs", -1L).takeIf { it > 0L },
                providerLimitTokens = obj.optLong("providerLimitTokens", -1L).takeIf { it >= 0L },
                providerRemainingTokens = obj.optLong("providerRemainingTokens", -1L).takeIf { it >= 0L },
                providerUsedTokens = obj.optLong("providerUsedTokens", -1L).takeIf { it >= 0L },
                lastErrorCode = obj.optInt("lastErrorCode", -1).takeIf { it > 0 },
                statusReason = obj.optString("statusReason").takeIf { it.isNotBlank() },
                sourceLabel = obj.optString("sourceLabel").takeIf { it.isNotBlank() },
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
            )
        }
    }
}

data class EffectiveTokenDisplayState(
    val remainingTokens: Long,
    val effectiveLimit: Long,
    val usedTokens: Long,
    val remainingRatio: Float,
    val remainingPercent: Int,
    val isExhausted: Boolean,
    val isModelQuotaExhausted: Boolean,
    val refillAtEpochMs: Long?,
    val remainingCountdownMs: Long,
    val countdownText: String,
    val quotaSourceLabel: String?,
    val statusReason: String?,
    val syncedWithModel: Boolean,
    val providerRemainingTokens: Long?,
    val providerLimitTokens: Long?,
)

object QuotaScopeKey {
    fun build(serverUrl: String, apiKey: String, modelName: String): String {
        val normalizedEndpoint = NineRouterApiClient.normalizeBaseUrl(serverUrl)
            .trim()
            .trimEnd('/')
            .lowercase(Locale.ROOT)
        val trimmedKey = apiKey.trim()
        val keyHash = if (trimmedKey.isEmpty()) {
            "nokey"
        } else {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(trimmedKey.toByteArray(StandardCharsets.UTF_8))
            digest.take(8).joinToString("") { "%02x".format(it) }
        }
        val normalizedModel = modelName.trim().lowercase(Locale.ROOT)
        return "$normalizedEndpoint|$keyHash|$normalizedModel"
    }

    fun extractProviderPrefix(modelName: String): String? {
        val trimmed = modelName.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty()) return null
        return if ('/' in trimmed) {
            trimmed.substringBefore('/').trim().takeIf { it.isNotEmpty() }
        } else {
            trimmed.substringBefore('-').trim().takeIf { it.isNotEmpty() }
        }
    }
}

data class HeaderQuotaSnapshot(
    val limitTokens: Long? = null,
    val remainingTokens: Long? = null,
    val usedTokens: Long? = null,
    val resetAtEpochMs: Long? = null,
    val hasExplicitZeroRemaining: Boolean = false,
    val sourceLabel: String? = null,
)

object ModelQuotaParser {
    private val QUOTA_ERROR_KEYWORDS = listOf(
        "quota",
        "rate limit",
        "rate_limit",
        "ratelimit",
        "resource_exhausted",
        "resource exhausted",
        "insufficient_quota",
        "insufficient quota",
        "limit reached",
        "limit exceeded",
        "exceeded your current quota",
        "too many requests",
        "tokens per day",
        "tokens per minute",
        "credit",
        "credits exhausted",
        "exhausted",
        "token habis",
        "kuota habis",
        "batas token",
        "balance",
        "cooldown",
    )

    private val DAILY_QUOTA_KEYWORDS = listOf(
        "daily",
        "per day",
        "tpd",
        "rpd",
        "harian",
        "midnight",
        "hari ini",
    )

    private val COMPOUND_DURATION_REGEX = Regex(
        """(\d+(?:\.\d+)?)\s*(ms|s|m|h|d)(?![a-zA-Z])""",
        RegexOption.IGNORE_CASE,
    )

    private val NATURAL_DURATION_REGEX = Regex(
        """(?i)(?:retry|try again|wait|cooldown|reset|isi ulang|ulangi|tunggu|available)\s*(?:in|after|for|dalam)?\s*:?\s*(\d+(?:\.\d+)?)\s*(seconds?|secs?|detik|minutes?|mins?|menit|hours?|hrs?|jam|days?|hari|ms|s|m|h|d)\b""",
    )

    fun parseDurationToMs(raw: String?): Long? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        // Exact numeric seconds (e.g. "120" or "34.5")
        trimmed.toDoubleOrNull()?.let { num ->
            if (num <= 0.0) return null
            return ceil(num * 1000.0).toLong().coerceAtLeast(1_000L)
        }

        // Go / Gemini style e.g. "1h30m15s", "54.32s", "500ms"
        val compoundMatches = COMPOUND_DURATION_REGEX.findAll(trimmed).toList()
        val compactCheck = trimmed.replace(" ", "")
        if (compoundMatches.isNotEmpty() && compoundMatches.sumOf { it.value.replace(" ", "").length } == compactCheck.length) {
            var totalMs = 0.0
            for (match in compoundMatches) {
                val value = match.groupValues[1].toDoubleOrNull() ?: continue
                val unit = match.groupValues[2].lowercase(Locale.ROOT)
                totalMs += when (unit) {
                    "ms" -> value
                    "s" -> value * 1000.0
                    "m" -> value * 60_000.0
                    "h" -> value * 3_600_000.0
                    "d" -> value * 86_400_000.0
                    else -> 0.0
                }
            }
            if (totalMs > 0.0) return ceil(totalMs).toLong().coerceAtLeast(1_000L)
        }

        // Natural language snippets e.g. "try again in 15 minutes", "Please retry in 42.5s"
        val naturalMatches = NATURAL_DURATION_REGEX.findAll(trimmed).toList()
        if (naturalMatches.isNotEmpty()) {
            var totalMs = 0.0
            for (match in naturalMatches) {
                val value = match.groupValues[1].toDoubleOrNull() ?: continue
                val unit = match.groupValues[2].lowercase(Locale.ROOT)
                totalMs += when {
                    unit == "ms" -> value
                    unit.startsWith("s") || unit == "detik" -> value * 1000.0
                    unit.startsWith("m") -> value * 60_000.0
                    unit.startsWith("h") || unit == "jam" -> value * 3_600_000.0
                    unit.startsWith("d") || unit == "hari" -> value * 86_400_000.0
                    else -> 0.0
                }
            }
            if (totalMs > 0.0) return ceil(totalMs).toLong().coerceAtLeast(1_000L)
        }
        return null
    }

    fun parseResetTimestampMs(raw: Any?, nowMs: Long): Long? {
        when (raw) {
            is Number -> {
                val num = raw.toDouble()
                if (num <= 0.0) return null
                return when {
                    num >= 1_000_000_000_000.0 -> num.toLong()
                    num >= 1_000_000_000.0 -> (num * 1000.0).toLong()
                    else -> nowMs + ceil(num * 1000.0).toLong().coerceAtLeast(1_000L)
                }
            }
            is String -> {
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) return null
                trimmed.toDoubleOrNull()?.let { numeric ->
                    return parseResetTimestampMs(numeric, nowMs)
                }
                // Try ISO-8601
                runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()?.let { epoch ->
                    if (epoch > nowMs) return epoch
                }
                runCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }.getOrNull()?.let { epoch ->
                    if (epoch > nowMs) return epoch
                }
                // Try HTTP RFC 1123 date (Retry-After)
                runCatching {
                    ZonedDateTime.parse(trimmed, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
                }.getOrNull()?.let { epoch ->
                    if (epoch > nowMs) return epoch
                }
                // Try relative duration string ("54s", "1h2m", etc.)
                parseDurationToMs(trimmed)?.let { deltaMs ->
                    return nowMs + deltaMs
                }
                return null
            }
            else -> return null
        }
    }

    fun parseHeadersSnapshot(
        headers: Map<String, String>,
        nowMs: Long = System.currentTimeMillis(),
    ): HeaderQuotaSnapshot? {
        if (headers.isEmpty()) return null
        val lower = headers.entries.associate { (k, v) ->
            k.trim().lowercase(Locale.ROOT) to v.trim()
        }

        val limit4h = lower["x-ratelimit-limit-4h"]?.toLongOrNull()
        val rem4h = lower["x-ratelimit-remaining-4h"]?.toLongOrNull()
        val reset4h = parseResetTimestampMs(lower["x-ratelimit-reset-4h"], nowMs)

        val credLimit = lower["x-credits-limit"]?.toLongOrNull()
        val credRem = lower["x-credits-remaining"]?.toLongOrNull()
        val credReset = parseResetTimestampMs(lower["x-credits-reset"], nowMs)

        val tokLimit = lower["x-ratelimit-limit-tokens"]?.toLongOrNull()
            ?: lower["x-quota-limit"]?.toLongOrNull()
            ?: lower["x-quota-limit-tokens"]?.toLongOrNull()
        val tokRem = lower["x-ratelimit-remaining-tokens"]?.toLongOrNull()
            ?: lower["x-quota-remaining"]?.toLongOrNull()
            ?: lower["x-quota-remaining-tokens"]?.toLongOrNull()
        val tokReset = parseResetTimestampMs(
            lower["x-ratelimit-reset-tokens"] ?: lower["x-quota-reset"],
            nowMs,
        )

        val genLimit = lower["ratelimit-limit"]?.toLongOrNull()
        val genRem = lower["ratelimit-remaining"]?.toLongOrNull()
        val genReset = parseResetTimestampMs(
            lower["ratelimit-reset"] ?: lower["x-ratelimit-reset"],
            nowMs,
        )

        val reqRem = lower["x-ratelimit-remaining-requests"]?.toLongOrNull()
        val reqReset = parseResetTimestampMs(lower["x-ratelimit-reset-requests"], nowMs)

        val retryAfterMs = parseResetTimestampMs(lower["retry-after"], nowMs)

        val chosenLimit: Long?
        val chosenRem: Long?
        val chosenReset: Long?
        val sourceLabel: String?

        when {
            limit4h != null || rem4h != null -> {
                chosenLimit = limit4h
                chosenRem = rem4h
                chosenReset = retryAfterMs ?: reset4h ?: genReset
                sourceLabel = "9Router (4 jam)"
            }
            credLimit != null || credRem != null -> {
                chosenLimit = credLimit
                chosenRem = credRem
                chosenReset = retryAfterMs ?: credReset ?: genReset
                sourceLabel = "Kredit API key"
            }
            tokLimit != null || tokRem != null -> {
                chosenLimit = tokLimit
                chosenRem = tokRem
                chosenReset = retryAfterMs ?: tokReset ?: genReset
                sourceLabel = "Kuota token model"
            }
            genLimit != null || genRem != null -> {
                chosenLimit = genLimit
                chosenRem = genRem
                chosenReset = retryAfterMs ?: genReset
                sourceLabel = "Rate limit API key"
            }
            retryAfterMs != null -> {
                chosenLimit = null
                chosenRem = if (reqRem == 0L) 0L else null
                chosenReset = retryAfterMs
                sourceLabel = "9Router Retry-After"
            }
            reqRem == 0L || reqReset != null -> {
                chosenLimit = null
                chosenRem = reqRem
                chosenReset = reqReset
                sourceLabel = "Rate limit request"
            }
            else -> return null
        }

        val used = if (chosenLimit != null && chosenRem != null && chosenLimit >= chosenRem) {
            chosenLimit - chosenRem
        } else {
            null
        }
        val zeroRemaining = chosenRem != null && chosenRem <= 0L

        return HeaderQuotaSnapshot(
            limitTokens = chosenLimit,
            remainingTokens = chosenRem,
            usedTokens = used,
            resetAtEpochMs = chosenReset,
            hasExplicitZeroRemaining = zeroRemaining,
            sourceLabel = sourceLabel,
        )
    }

    fun isQuotaExhaustedError(httpCode: Int, rawBody: String): Boolean {
        if (httpCode == 429 || httpCode == 402) return true
        if (httpCode !in setOf(400, 403, 500, 502, 503)) return false
        val lowerBody = rawBody.lowercase(Locale.ROOT)
        return QUOTA_ERROR_KEYWORDS.any { keyword -> lowerBody.contains(keyword) }
    }

    fun parseErrorQuotaExhaustion(
        scopeKey: String,
        modelName: String,
        httpCode: Int,
        rawBody: String,
        headers: Map<String, String>,
        nowMs: Long = System.currentTimeMillis(),
        nextMidnightEpochMs: Long = nowMs + TokenStatsCalculator.millisUntilNextMidnight(nowMs),
    ): ModelQuotaStatus? {
        val headerSnap = parseHeadersSnapshot(headers, nowMs)
        val bodyExhausted = isQuotaExhaustedError(httpCode, rawBody)
        val headerExhausted = headerSnap?.hasExplicitZeroRemaining == true
        if (!bodyExhausted && !headerExhausted) return null

        var bodyResetMs: Long? = null
        var bodyMessage = ""

        val trimmed = rawBody.trim()
        if (trimmed.startsWith("{")) {
            runCatching {
                val root = JSONObject(trimmed)
                val errObj = root.optJSONObject("error")
                val candidateResetValues = listOfNotNull(
                    root.opt("resetAt"),
                    root.opt("reset_at"),
                    root.opt("cooldownUntil"),
                    root.opt("rateLimitedUntil"),
                    root.opt("retry_after"),
                    root.opt("retryAfter"),
                    root.opt("quotaResetTimeStamp"),
                    errObj?.opt("resetAt"),
                    errObj?.opt("reset_at"),
                    errObj?.opt("cooldownUntil"),
                    errObj?.opt("retry_after"),
                    errObj?.opt("retryAfter"),
                    errObj?.opt("retryDelay"),
                    errObj?.opt("quotaResetTimeStamp"),
                )
                for (candidate in candidateResetValues) {
                    val parsed = parseResetTimestampMs(candidate, nowMs)
                    if (parsed != null && parsed > nowMs) {
                        bodyResetMs = parsed
                        break
                    }
                }
                if (bodyResetMs == null && errObj != null) {
                    val details = errObj.optJSONArray("details")
                    if (details != null) {
                        for (i in 0 until details.length()) {
                            val item = details.optJSONObject(i) ?: continue
                            val delayRaw = item.opt("retryDelay")
                                ?: item.optJSONObject("metadata")?.opt("quotaResetTimeStamp")
                                ?: item.optJSONObject("metadata")?.opt("quotaResetDelay")
                            val parsed = parseResetTimestampMs(delayRaw, nowMs)
                            if (parsed != null && parsed > nowMs) {
                                bodyResetMs = parsed
                                break
                            }
                        }
                    }
                }
                bodyMessage = errObj?.optString("message").orEmpty()
                    .ifBlank { root.optString("message") }
                    .ifBlank { root.optString("detail") }
            }
        }

        if (bodyResetMs == null) {
            bodyResetMs = parseDurationToMs(bodyMessage.ifBlank { rawBody })?.let { delta ->
                nowMs + delta
            }
        }

        val lowerFull = (bodyMessage + "\n" + rawBody).lowercase(Locale.ROOT)
        val fallbackResetMs = if (DAILY_QUOTA_KEYWORDS.any { lowerFull.contains(it) }) {
            nextMidnightEpochMs
        } else {
            nowMs + 3_600_000L // Default 1 hour cooldown if upstream omitted explicit reset time
        }

        val resolvedResetMs = listOfNotNull(
            headerSnap?.resetAtEpochMs?.takeIf { it > nowMs },
            bodyResetMs?.takeIf { it > nowMs },
        ).minOrNull() ?: fallbackResetMs

        val reason = bodyMessage.takeIf { it.isNotBlank() }?.take(140)
            ?: "Kuota model/API key habis (HTTP $httpCode)"

        return ModelQuotaStatus(
            scopeKey = scopeKey,
            modelName = modelName,
            isExhausted = true,
            refillAtEpochMs = resolvedResetMs,
            providerLimitTokens = headerSnap?.limitTokens,
            providerRemainingTokens = 0L,
            providerUsedTokens = headerSnap?.limitTokens,
            lastErrorCode = httpCode,
            statusReason = reason,
            sourceLabel = headerSnap?.sourceLabel ?: "API Key 9Router (HTTP $httpCode)",
            updatedAtEpochMs = nowMs,
        )
    }

    fun parseUsageOrProvidersJson(
        scopeKey: String,
        modelName: String,
        rawJson: String,
        nowMs: Long = System.currentTimeMillis(),
        nextMidnightEpochMs: Long = nowMs + TokenStatsCalculator.millisUntilNextMidnight(nowMs),
    ): ModelQuotaStatus? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || (!trimmed.startsWith("{") && !trimmed.startsWith("["))) return null
        val providerPrefix = QuotaScopeKey.extractProviderPrefix(modelName)
        val normalizedModel = modelName.trim().lowercase(Locale.ROOT)

        return runCatching {
            if (trimmed.startsWith("[")) {
                extractStatusFromArray(
                    arr = JSONArray(trimmed),
                    scopeKey = scopeKey,
                    modelName = modelName,
                    providerPrefix = providerPrefix,
                    normalizedModel = normalizedModel,
                    nowMs = nowMs,
                    nextMidnightEpochMs = nextMidnightEpochMs,
                )
            } else {
                val root = JSONObject(trimmed)
                val nestedArrays = listOfNotNull(
                    root.optJSONArray("providers"),
                    root.optJSONArray("connections"),
                    root.optJSONArray("accounts"),
                    root.optJSONArray("quotas"),
                    root.optJSONArray("data"),
                    root.optJSONArray("items"),
                )
                for (arr in nestedArrays) {
                    val matched = extractStatusFromArray(
                        arr = arr,
                        scopeKey = scopeKey,
                        modelName = modelName,
                        providerPrefix = providerPrefix,
                        normalizedModel = normalizedModel,
                        nowMs = nowMs,
                        nextMidnightEpochMs = nextMidnightEpochMs,
                    )
                    if (matched != null) return@runCatching matched
                }

                // Direct usage/quota object
                extractStatusFromObject(
                    obj = root.optJSONObject("quota")
                        ?: root.optJSONObject("rateLimit")
                        ?: root.optJSONObject("usage")
                        ?: root,
                    scopeKey = scopeKey,
                    modelName = modelName,
                    nowMs = nowMs,
                    nextMidnightEpochMs = nextMidnightEpochMs,
                    sourceLabel = "9Router Usage API",
                )
            }
        }.getOrNull()
    }

    private fun extractStatusFromArray(
        arr: JSONArray,
        scopeKey: String,
        modelName: String,
        providerPrefix: String?,
        normalizedModel: String,
        nowMs: Long,
        nextMidnightEpochMs: Long,
    ): ModelQuotaStatus? {
        var bestMatch: ModelQuotaStatus? = null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val nameCandidates = listOf(
                obj.optString("id"),
                obj.optString("provider"),
                obj.optString("name"),
                obj.optString("model"),
                obj.optString("alias"),
            ).map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }

            val matchesModel = normalizedModel.isNotEmpty() && nameCandidates.any { cand ->
                cand == normalizedModel || normalizedModel.contains(cand) || cand.contains(normalizedModel)
            }
            val matchesProvider = providerPrefix != null && nameCandidates.any { cand ->
                cand == providerPrefix || cand.startsWith("$providerPrefix-") || cand.contains(providerPrefix)
            }
            if (!matchesModel && !matchesProvider) continue

            val quotaObj = obj.optJSONObject("quota")
                ?: obj.optJSONObject("rateLimit")
                ?: obj.optJSONObject("usage")
                ?: obj
            val extracted = extractStatusFromObject(
                obj = quotaObj,
                scopeKey = scopeKey,
                modelName = modelName,
                nowMs = nowMs,
                nextMidnightEpochMs = nextMidnightEpochMs,
                sourceLabel = "9Router Provider (${obj.optString("provider").ifBlank { obj.optString("name").ifBlank { providerPrefix ?: modelName } }})",
                parentObj = obj,
            )
            if (extracted != null) {
                bestMatch = extracted
                if (matchesModel) break
            }
        }
        return bestMatch
    }

    private fun extractStatusFromObject(
        obj: JSONObject,
        scopeKey: String,
        modelName: String,
        nowMs: Long,
        nextMidnightEpochMs: Long,
        sourceLabel: String,
        parentObj: JSONObject? = null,
    ): ModelQuotaStatus? {
        val statusText = listOfNotNull(
            obj.optString("status").takeIf { it.isNotBlank() },
            parentObj?.optString("status")?.takeIf { it.isNotBlank() },
            parentObj?.optString("testStatus")?.takeIf { it.isNotBlank() },
        ).joinToString(" ").lowercase(Locale.ROOT)

        val limit = listOf("limit", "tokenLimit", "quotaLimit", "maxTokens", "dailyLimit")
            .firstNotNullOfOrNull { key ->
                obj.optLong(key, -1L).takeIf { it > 0L }
            }
        val used = listOf("used", "usedTokens", "tokensUsed", "totalTokens", "consumed")
            .firstNotNullOfOrNull { key ->
                obj.optLong(key, -1L).takeIf { it >= 0L }
            }
        val remainingExplicit = listOf("remaining", "remainingTokens", "quotaRemaining", "available")
            .firstNotNullOfOrNull { key ->
                obj.optLong(key, -1L).takeIf { it >= 0L }
            }

        val resetMs = listOf(
            "resetAt", "reset_at", "cooldownUntil", "rateLimitedUntil", "quotaResetAt", "expiresAt",
        ).firstNotNullOfOrNull { key ->
            parseResetTimestampMs(obj.opt(key) ?: parentObj?.opt(key), nowMs)
        }

        val isFlaggedExhausted = obj.optBoolean("exhausted", false) ||
            obj.optBoolean("isExhausted", false) ||
            obj.optBoolean("rateLimited", false) ||
            (parentObj?.optBoolean("rateLimited", false) == true) ||
            statusText.contains("cooldown") ||
            statusText.contains("rate_limit") ||
            statusText.contains("exhausted") ||
            statusText.contains("quota") ||
            (resetMs != null && resetMs > nowMs && (remainingExplicit == null || remainingExplicit <= 0L))

        val computedRemaining = remainingExplicit ?: if (limit != null && used != null) {
            (limit - used).coerceAtLeast(0L)
        } else {
            null
        }
        val computedUsed = used ?: if (limit != null && computedRemaining != null) {
            (limit - computedRemaining).coerceAtLeast(0L)
        } else {
            null
        }

        val isZeroRemaining = (computedRemaining != null && computedRemaining <= 0L && (limit != null && limit > 0L))
        if (!isFlaggedExhausted && !isZeroRemaining && limit == null && computedRemaining == null) {
            return null
        }

        val finalExhausted = isFlaggedExhausted || isZeroRemaining
        val finalRefill = if (finalExhausted) {
            resetMs?.takeIf { it > nowMs } ?: nextMidnightEpochMs
        } else {
            resetMs
        }

        return ModelQuotaStatus(
            scopeKey = scopeKey,
            modelName = modelName,
            isExhausted = finalExhausted,
            refillAtEpochMs = finalRefill,
            providerLimitTokens = limit,
            providerRemainingTokens = if (finalExhausted) 0L else computedRemaining,
            providerUsedTokens = computedUsed,
            statusReason = if (finalExhausted) "Kuota $modelName habis" else null,
            sourceLabel = sourceLabel,
            updatedAtEpochMs = nowMs,
        )
    }
}

object TokenBarQuotaMath {
    fun formatRefillCountdown(remainingMs: Long): String {
        val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L)
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (days > 0L) {
            String.format(Locale.US, "%dh %02d:%02d:%02d", days, hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        }
    }

    fun resolveBarState(
        localUsedTokens: Long,
        localDailyLimit: Long,
        modelQuota: ModelQuotaStatus?,
        nowMs: Long = System.currentTimeMillis(),
        nextMidnightEpochMs: Long = nowMs + TokenStatsCalculator.millisUntilNextMidnight(nowMs),
    ): EffectiveTokenDisplayState {
        val safeUsed = localUsedTokens.coerceAtLeast(0L)
        val safeLocalLimit = localDailyLimit.coerceAtLeast(0L)
        val localRemaining = if (safeLocalLimit <= 0L) 0L else (safeLocalLimit - safeUsed).coerceAtLeast(0L)

        val activeQuota = modelQuota?.takeIf { it.isActivelyExhausted(nowMs) }
        if (activeQuota != null) {
            val refillAt = activeQuota.effectiveRefillAtMs(nextMidnightEpochMs) ?: nextMidnightEpochMs
            val countdownMs = (refillAt - nowMs).coerceAtLeast(0L)
            val effectiveLimit = activeQuota.providerLimitTokens?.takeIf { it > 0L } ?: safeLocalLimit
            return EffectiveTokenDisplayState(
                remainingTokens = 0L,
                effectiveLimit = effectiveLimit,
                usedTokens = safeUsed,
                remainingRatio = 0f,
                remainingPercent = 0,
                isExhausted = true,
                isModelQuotaExhausted = true,
                refillAtEpochMs = refillAt,
                remainingCountdownMs = countdownMs,
                countdownText = formatRefillCountdown(countdownMs),
                quotaSourceLabel = activeQuota.sourceLabel ?: "API Key 9Router",
                statusReason = activeQuota.statusReason,
                syncedWithModel = true,
                providerRemainingTokens = 0L,
                providerLimitTokens = activeQuota.providerLimitTokens,
            )
        }

        // Check if upstream API key / 9Router provided live token/credit quota numbers (ignore stale pre-reset values)
        val hasResetElapsed = modelQuota?.refillAtEpochMs != null && nowMs >= modelQuota.refillAtEpochMs
        val pLimit = if (hasResetElapsed) null else modelQuota?.providerLimitTokens?.takeIf { it >= 100L }
        val pRem = if (hasResetElapsed) null else modelQuota?.providerRemainingTokens?.takeIf { it >= 0L }
        val syncedProviderQuota = (pLimit != null && pRem != null)

        val effectiveLimit = if (pLimit != null && pRem != null) pLimit else safeLocalLimit
        val remainingTokens = when {
            pLimit != null && pRem != null && safeLocalLimit > 0L -> minOf(pRem, localRemaining)
            pLimit != null && pRem != null -> pRem
            else -> localRemaining
        }
        val ratio = if (effectiveLimit <= 0L) {
            0f
        } else {
            (remainingTokens.toFloat() / effectiveLimit.toFloat()).coerceIn(0f, 1f)
        }
        val percent = (ratio * 100f).roundToInt().coerceIn(0, 100)
        val isLocalExhausted = effectiveLimit > 0L && remainingTokens <= 0L
        val refillAt = when {
            isLocalExhausted -> modelQuota?.refillAtEpochMs?.takeIf { it > nowMs } ?: nextMidnightEpochMs
            else -> modelQuota?.refillAtEpochMs?.takeIf { it > nowMs }
        }
        val countdownMs = if (isLocalExhausted && refillAt != null) {
            (refillAt - nowMs).coerceAtLeast(0L)
        } else {
            0L
        }

        return EffectiveTokenDisplayState(
            remainingTokens = remainingTokens,
            effectiveLimit = effectiveLimit,
            usedTokens = safeUsed,
            remainingRatio = ratio,
            remainingPercent = percent,
            isExhausted = isLocalExhausted,
            isModelQuotaExhausted = false,
            refillAtEpochMs = if (isLocalExhausted) refillAt else null,
            remainingCountdownMs = countdownMs,
            countdownText = if (isLocalExhausted) formatRefillCountdown(countdownMs) else "",
            quotaSourceLabel = modelQuota?.sourceLabel,
            statusReason = modelQuota?.statusReason,
            syncedWithModel = syncedProviderQuota || modelQuota?.sourceLabel != null,
            providerRemainingTokens = pRem,
            providerLimitTokens = pLimit,
        )
    }
}

class ModelQuotaTracker(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()
    private var activeServerUrl: String = ""
    private var activeApiKey: String = ""
    private var activeModelName: String = ""
    private var activeScopeKey: String = ""

    private val _quotaState = MutableStateFlow(ModelQuotaStatus())
    val quotaState: StateFlow<ModelQuotaStatus> = _quotaState.asStateFlow()

    fun selectScope(
        serverUrl: String,
        apiKey: String,
        modelName: String,
        nowMs: Long = System.currentTimeMillis(),
    ): ModelQuotaStatus {
        val newScope = QuotaScopeKey.build(serverUrl, apiKey, modelName)
        val status = synchronized(lock) {
            activeServerUrl = serverUrl
            activeApiKey = apiKey
            activeModelName = modelName
            activeScopeKey = newScope
            val loaded = loadScopeFromPrefsLocked(newScope)
            if (loaded != null) {
                val resetAt = loaded.refillAtEpochMs
                if (loaded.isExhausted && resetAt != null && nowMs >= resetAt) {
                    val refreshed = loaded.copy(
                        isExhausted = false,
                        refillAtEpochMs = null,
                        providerRemainingTokens = if (loaded.providerLimitTokens != null) loaded.providerLimitTokens else null,
                        statusReason = null,
                        updatedAtEpochMs = nowMs,
                    )
                    saveScopeToPrefsLocked(refreshed)
                    refreshed
                } else {
                    loaded
                }
            } else {
                ModelQuotaStatus(
                    scopeKey = newScope,
                    modelName = modelName.trim(),
                )
            }
        }
        _quotaState.value = status
        return status
    }

    fun expireIfRefilled(nowMs: Long = System.currentTimeMillis()): Boolean {
        val current = _quotaState.value
        val resetAt = current.refillAtEpochMs ?: return false
        if (!current.isExhausted || nowMs < resetAt) return false
        val refreshed = synchronized(lock) {
            val latest = if (activeScopeKey == current.scopeKey) current else loadScopeFromPrefsLocked(current.scopeKey)
            val latestReset = latest?.refillAtEpochMs ?: return@synchronized null
            if (!latest.isExhausted || nowMs < latestReset) return@synchronized null
            val cleared = latest.copy(
                isExhausted = false,
                refillAtEpochMs = null,
                providerRemainingTokens = latest.providerLimitTokens,
                providerUsedTokens = if (latest.providerLimitTokens != null) 0L else null,
                lastErrorCode = null,
                statusReason = null,
                updatedAtEpochMs = nowMs,
            )
            saveScopeToPrefsLocked(cleared)
            cleared
        } ?: return false
        if (refreshed.scopeKey == activeScopeKey) {
            _quotaState.value = refreshed
        }
        return true
    }

    fun recordNetworkSignal(signal: NineRouterQuotaSignal) {
        val resolvedModel = signal.modelName.ifBlank { activeModelName }
        val scopeKey = QuotaScopeKey.build(
            serverUrl = signal.baseUrl.ifBlank { activeServerUrl },
            apiKey = signal.apiKey,
            modelName = resolvedModel,
        )
        val nextMidnight = signal.nowMs + TokenStatsCalculator.millisUntilNextMidnight(signal.nowMs)

        val updated = synchronized(lock) {
            val existing = loadScopeFromPrefsLocked(scopeKey)
                ?: ModelQuotaStatus(scopeKey = scopeKey, modelName = resolvedModel)
            val headerSnap = ModelQuotaParser.parseHeadersSnapshot(signal.headers, signal.nowMs)

            val candidate: ModelQuotaStatus? = when {
                !signal.isSuccess -> {
                    val errorQuota = ModelQuotaParser.parseErrorQuotaExhaustion(
                        scopeKey = scopeKey,
                        modelName = resolvedModel,
                        httpCode = signal.httpCode,
                        rawBody = signal.rawBody,
                        headers = signal.headers,
                        nowMs = signal.nowMs,
                        nextMidnightEpochMs = nextMidnight,
                    )
                    errorQuota ?: if (headerSnap != null) {
                        existing.copy(
                            modelName = resolvedModel,
                            providerLimitTokens = headerSnap.limitTokens ?: existing.providerLimitTokens,
                            providerRemainingTokens = headerSnap.remainingTokens ?: existing.providerRemainingTokens,
                            providerUsedTokens = headerSnap.usedTokens ?: existing.providerUsedTokens,
                            refillAtEpochMs = headerSnap.resetAtEpochMs ?: existing.refillAtEpochMs,
                            sourceLabel = headerSnap.sourceLabel ?: existing.sourceLabel,
                            updatedAtEpochMs = signal.nowMs,
                        )
                    } else null
                }

                signal.kind == QuotaSignalKind.USAGE_PROBE -> {
                    val probed = ModelQuotaParser.parseUsageOrProvidersJson(
                        scopeKey = scopeKey,
                        modelName = resolvedModel,
                        rawJson = signal.rawBody,
                        nowMs = signal.nowMs,
                        nextMidnightEpochMs = nextMidnight,
                    )
                    when {
                        probed != null -> probed
                        headerSnap != null -> {
                            val zeroRem = headerSnap.hasExplicitZeroRemaining
                            existing.copy(
                                modelName = resolvedModel,
                                isExhausted = if (zeroRem) true else existing.isExhausted,
                                refillAtEpochMs = if (zeroRem) {
                                    headerSnap.resetAtEpochMs ?: existing.refillAtEpochMs ?: nextMidnight
                                } else {
                                    headerSnap.resetAtEpochMs ?: existing.refillAtEpochMs
                                },
                                providerLimitTokens = headerSnap.limitTokens ?: existing.providerLimitTokens,
                                providerRemainingTokens = headerSnap.remainingTokens ?: existing.providerRemainingTokens,
                                providerUsedTokens = headerSnap.usedTokens ?: existing.providerUsedTokens,
                                sourceLabel = headerSnap.sourceLabel ?: existing.sourceLabel,
                                updatedAtEpochMs = signal.nowMs,
                            )
                        }
                        else -> null
                    }
                }

                signal.kind == QuotaSignalKind.MODELS_LIST -> {
                    // /v1/models 200 OK updates rate-limit headers if returned, without clearing
                    // an active chat completion cooldown on the selected upstream model.
                    if (headerSnap != null) {
                        val zeroRem = headerSnap.hasExplicitZeroRemaining
                        existing.copy(
                            modelName = resolvedModel,
                            isExhausted = if (zeroRem) true else existing.isExhausted,
                            refillAtEpochMs = if (zeroRem) {
                                headerSnap.resetAtEpochMs ?: existing.refillAtEpochMs ?: nextMidnight
                            } else {
                                headerSnap.resetAtEpochMs ?: existing.refillAtEpochMs
                            },
                            providerLimitTokens = headerSnap.limitTokens ?: existing.providerLimitTokens,
                            providerRemainingTokens = headerSnap.remainingTokens ?: existing.providerRemainingTokens,
                            providerUsedTokens = headerSnap.usedTokens ?: existing.providerUsedTokens,
                            sourceLabel = headerSnap.sourceLabel ?: existing.sourceLabel,
                            updatedAtEpochMs = signal.nowMs,
                        )
                    } else {
                        null
                    }
                }

                // CHAT_COMPLETION or WEB_SEARCH HTTP 200 succeeded!
                else -> {
                    if (headerSnap?.hasExplicitZeroRemaining == true) {
                        existing.copy(
                            modelName = resolvedModel,
                            isExhausted = true,
                            refillAtEpochMs = headerSnap.resetAtEpochMs ?: nextMidnight,
                            providerLimitTokens = headerSnap.limitTokens ?: existing.providerLimitTokens,
                            providerRemainingTokens = 0L,
                            providerUsedTokens = headerSnap.usedTokens ?: existing.providerUsedTokens,
                            lastErrorCode = null,
                            statusReason = "Kuota model habis",
                            sourceLabel = headerSnap.sourceLabel ?: "API Key 9Router",
                            updatedAtEpochMs = signal.nowMs,
                        )
                    } else {
                        existing.copy(
                            modelName = resolvedModel,
                            isExhausted = false,
                            refillAtEpochMs = null,
                            providerLimitTokens = headerSnap?.limitTokens ?: existing.providerLimitTokens,
                            providerRemainingTokens = headerSnap?.remainingTokens ?: existing.providerRemainingTokens,
                            providerUsedTokens = headerSnap?.usedTokens ?: existing.providerUsedTokens,
                            lastErrorCode = null,
                            statusReason = null,
                            sourceLabel = headerSnap?.sourceLabel ?: existing.sourceLabel ?: "Terhubung ke 9Router",
                            updatedAtEpochMs = signal.nowMs,
                        )
                    }
                }
            }

            if (candidate != null) {
                saveScopeToPrefsLocked(candidate)
            }
            candidate
        }

        if (updated != null && updated.scopeKey == activeScopeKey) {
            _quotaState.value = updated
        }
    }

    private fun loadAllScopesLocked(): MutableMap<String, ModelQuotaStatus> {
        val raw = prefs.getString(KEY_SCOPES_JSON, null).orEmpty()
        if (raw.isBlank()) return linkedMapOf()
        val result = linkedMapOf<String, ModelQuotaStatus>()
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                ModelQuotaStatus.fromJsonObject(obj.optJSONObject(k))?.let { status ->
                    result[k] = status
                }
            }
        }
        return result
    }

    private fun loadScopeFromPrefsLocked(scopeKey: String): ModelQuotaStatus? {
        return loadAllScopesLocked()[scopeKey]
    }

    private fun saveScopeToPrefsLocked(status: ModelQuotaStatus) {
        val all = loadAllScopesLocked()
        all[status.scopeKey] = status
        // Keep most recent 24 entries
        val trimmedEntries = all.entries
            .sortedByDescending { it.value.updatedAtEpochMs }
            .take(MAX_STORED_SCOPES)
        val out = JSONObject()
        trimmedEntries.forEach { (k, v) ->
            out.put(k, v.toJsonObject())
        }
        prefs.edit().putString(KEY_SCOPES_JSON, out.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "model_quota_tracker_prefs"
        private const val KEY_SCOPES_JSON = "quota_scopes_v1"
        private const val MAX_STORED_SCOPES = 24
    }
}
