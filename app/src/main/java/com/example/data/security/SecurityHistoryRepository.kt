package com.example.data.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

private val Context.securityHistoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ai_saya_security_history",
)

data class LastSecurityScanMeta(
    val timestampMs: Long,
    val status: String,
)

class SecurityHistoryRepository(private val context: Context) {

    private object Keys {
        val SCAN_HISTORY_JSON = stringPreferencesKey("scan_history_json")
        val LAST_WEB_SCAN_TS_MS = longPreferencesKey("last_web_scan_ts_ms")
        val LAST_WEB_SCAN_STATUS = stringPreferencesKey("last_web_scan_status")
    }

    val historyFlow: Flow<List<SecurityScanRecord>> = context.securityHistoryDataStore.data.map { prefs ->
        decodeHistory(prefs[Keys.SCAN_HISTORY_JSON].orEmpty())
    }

    val lastWebScanFlow: Flow<LastSecurityScanMeta?> = context.securityHistoryDataStore.data.map { prefs ->
        val ts = prefs[Keys.LAST_WEB_SCAN_TS_MS] ?: 0L
        val status = prefs[Keys.LAST_WEB_SCAN_STATUS].orEmpty()
        if (ts > 0L && status.isNotBlank()) {
            LastSecurityScanMeta(timestampMs = ts, status = status)
        } else {
            null
        }
    }

    suspend fun saveScanRecord(record: SecurityScanRecord) {
        context.securityHistoryDataStore.edit { prefs ->
            val current = decodeHistory(prefs[Keys.SCAN_HISTORY_JSON].orEmpty())
            val updated = (listOf(record) + current).take(MAX_HISTORY_COUNT)
            prefs[Keys.SCAN_HISTORY_JSON] = encodeHistory(updated)
        }
    }

    suspend fun saveLastWebScan(
        status: String,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        val normalized = when (status.lowercase(Locale.ROOT)) {
            "aman", "waspada", "bahaya" -> status.lowercase(Locale.ROOT)
            else -> "waspada"
        }
        context.securityHistoryDataStore.edit { prefs ->
            prefs[Keys.LAST_WEB_SCAN_TS_MS] = timestampMs
            prefs[Keys.LAST_WEB_SCAN_STATUS] = normalized
        }
    }

    companion object {
        const val MAX_HISTORY_COUNT = 20

        private val SHORT_MONTHS_ID = listOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
        )

        fun formatIndonesianTimestamp(
            timestampMs: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): String {
            val zdt = Instant.ofEpochMilli(timestampMs).atZone(zoneId)
            val monthStr = SHORT_MONTHS_ID[(zdt.monthValue - 1).coerceIn(0, 11)]
            val hourStr = zdt.hour.toString().padStart(2, '0')
            val minStr = zdt.minute.toString().padStart(2, '0')
            return "${zdt.dayOfMonth} $monthStr ${zdt.year}, $hourStr.$minStr"
        }

        fun encodeHistory(records: List<SecurityScanRecord>): String {
            val arr = JSONArray()
            records.take(MAX_HISTORY_COUNT).forEach { rec ->
                val obj = JSONObject().apply {
                    put("timestampMs", rec.timestampMs)
                    put("overallSeverity", rec.overallSeverity.name)
                    put("overallTitle", rec.overallTitle)
                    put("summaryLine", rec.summaryLine)
                    val itemsArr = JSONArray()
                    rec.items.forEach { item ->
                        itemsArr.put(
                            JSONObject().apply {
                                put("checkId", item.checkId.id)
                                put("severity", item.severity.name)
                                put("statusBadge", item.statusBadge)
                                put("cardSubtitle", item.cardSubtitle)
                                put("detailExplanation", item.detailExplanation)
                                if (item.adviceProblem != null) put("adviceProblem", item.adviceProblem)
                                if (item.adviceFix != null) put("adviceFix", item.adviceFix)
                            },
                        )
                    }
                    put("items", itemsArr)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeHistory(rawJson: String): List<SecurityScanRecord> {
            if (rawJson.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(rawJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val severityName = obj.optString("overallSeverity")
                        val overallSeverity = SecuritySeverity.entries.firstOrNull {
                            it.name == severityName
                        } ?: SecuritySeverity.WASPADA
                        val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                        val items = buildList {
                            for (j in 0 until itemsArr.length()) {
                                val itemObj = itemsArr.optJSONObject(j) ?: continue
                                val checkIdStr = itemObj.optString("checkId")
                                val checkId = SecurityCheckId.entries.firstOrNull {
                                    it.id == checkIdStr
                                } ?: continue
                                val itemSev = SecuritySeverity.entries.firstOrNull {
                                    it.name == itemObj.optString("severity")
                                } ?: SecuritySeverity.TIDAK_BISA_DIPERIKSA
                                add(
                                    SecurityCheckResult(
                                        checkId = checkId,
                                        severity = itemSev,
                                        statusBadge = itemObj.optString("statusBadge", itemSev.label),
                                        cardSubtitle = itemObj.optString("cardSubtitle"),
                                        detailExplanation = itemObj.optString("detailExplanation"),
                                        adviceProblem = itemObj.optString("adviceProblem").takeIf { it.isNotBlank() },
                                        adviceFix = itemObj.optString("adviceFix").takeIf { it.isNotBlank() },
                                    ),
                                )
                            }
                        }
                        add(
                            SecurityScanRecord(
                                timestampMs = obj.optLong("timestampMs", 0L),
                                overallSeverity = overallSeverity,
                                overallTitle = obj.optString("overallTitle"),
                                summaryLine = obj.optString("summaryLine"),
                                items = items,
                            ),
                        )
                    }
                }
            } catch (_: Throwable) {
                emptyList()
            }
        }
    }
}
