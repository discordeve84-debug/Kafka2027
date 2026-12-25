package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

enum class StatsPeriodTab(val label: String, val webKey: String) {
    HARIAN("Harian", "harian"),
    MINGGUAN("Mingguan", "mingguan"),
    BULANAN("Bulanan", "bulanan"),
    ;

    companion object {
        fun fromWebKey(key: String?): StatsPeriodTab = when (key?.lowercase(Locale.ROOT)) {
            "mingguan" -> MINGGUAN
            "bulanan" -> BULANAN
            else -> HARIAN
        }
    }
}

data class StatsBucket(
    val label: String,
    val totalTokens: Long,
    val isHighest: Boolean = false,
)

data class PeriodRange(
    val startMs: Long,
    val endMs: Long,
    val subtitle: String,
)

data class TokenStatsSummary(
    val tab: StatsPeriodTab,
    val periodSubtitle: String,
    val totalTokens: Long,
    val averageTokens: Long,
    val highestTokens: Long,
    val highestLabel: String?,
    val averageCardTitle: String,
    val chartTitle: String,
    val buckets: List<StatsBucket>,
    val hasAnyUsage: Boolean,
)

data class WebModelUsage(
    val name: String,
    val tokens: Long,
)

data class WebTokenStatsData(
    val tabKey: String,
    val offset: Int,
    val values: List<Long>,
    val input: Long,
    val output: Long,
    val prevTotal: Long,
    val models: List<WebModelUsage>,
    val estimasi: Boolean,
    val modes: List<WebModelUsage> = emptyList(),
) {
    fun toJsonObject(): JSONObject {
        val valuesArr = JSONArray()
        values.forEach { valuesArr.put(it) }
        val modelsArr = JSONArray()
        models.forEach { m ->
            modelsArr.put(
                JSONObject().apply {
                    put("name", m.name)
                    put("tokens", m.tokens)
                },
            )
        }
        val modesArr = JSONArray()
        modes.forEach { mode ->
            modesArr.put(
                JSONObject().apply {
                    put("name", mode.name)
                    put("tokens", mode.tokens)
                },
            )
        }
        return JSONObject().apply {
            put("values", valuesArr)
            put("input", input)
            put("output", output)
            put("prevTotal", prevTotal)
            put("models", modelsArr)
            put("modes", modesArr)
            put("estimasi", estimasi)
        }
    }
}

object TokenStatsCalculator {

    private val indonesianDays = listOf(
        "Minggu",
        "Senin",
        "Selasa",
        "Rabu",
        "Kamis",
        "Jumat",
        "Sabtu",
    )

    private val indonesianMonths = listOf(
        "Januari",
        "Februari",
        "Maret",
        "April",
        "Mei",
        "Juni",
        "Juli",
        "Agustus",
        "September",
        "Oktober",
        "November",
        "Desember",
    )

    private val indonesianShortMonths = listOf(
        "Jan",
        "Feb",
        "Mar",
        "Apr",
        "Mei",
        "Jun",
        "Jul",
        "Agu",
        "Sep",
        "Okt",
        "Nov",
        "Des",
    )

    private val dailyBucketLabels = listOf(
        "00.00",
        "03.00",
        "06.00",
        "09.00",
        "12.00",
        "15.00",
        "18.00",
        "21.00",
    )

    private val weeklyBucketLabels = listOf(
        "Sen",
        "Sel",
        "Rab",
        "Kam",
        "Jum",
        "Sab",
        "Min",
    )

    fun formatIndonesianNumber(value: Long): String {
        val formatter = NumberFormat.getIntegerInstance(Locale("id", "ID"))
        return formatter.format(value)
    }

    fun formatCompactTokenCount(value: Long): String {
        return when {
            value >= 1_000_000L -> {
                val jt = value / 1_000_000.0
                if (jt >= 10.0 || value % 1_000_000L == 0L) {
                    "${jt.roundToLong()} jt"
                } else {
                    String.format(Locale("id", "ID"), "%.1f jt", jt)
                }
            }
            value >= 1_000L -> {
                val rb = (value / 1_000.0).roundToLong()
                "$rb rb"
            }
            else -> value.toString()
        }
    }

    fun todayBoundsMillis(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone,
    ): Pair<Long, Long> = todayBoundsMillis(nowMs = nowMs, zoneId = timeZone.toZoneId())

    fun todayBoundsMillis(
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<Long, Long> {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val start = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return start to end
    }

    fun millisUntilNextMidnight(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone,
    ): Long = millisUntilNextMidnight(nowMs = nowMs, zoneId = timeZone.toZoneId())

    fun millisUntilNextMidnight(
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val (_, endOfToday) = todayBoundsMillis(nowMs, zoneId)
        return (endOfToday - nowMs).coerceAtLeast(1_000L)
    }

    fun computePeriodRange(
        tab: StatsPeriodTab,
        offset: Int,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone,
    ): PeriodRange = computePeriodRange(
        tab = tab,
        offset = offset,
        nowMs = nowMs,
        zoneId = timeZone.toZoneId(),
    )

    fun computePeriodRange(
        tab: StatsPeriodTab,
        offset: Int,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PeriodRange {
        val baseDate = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()

        return when (tab) {
            StatsPeriodTab.HARIAN -> {
                val targetDay = baseDate.plusDays(offset.toLong())
                val startMs = targetDay.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val endMs = targetDay.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                val dayIdx = when (targetDay.dayOfWeek) {
                    DayOfWeek.SUNDAY -> 0
                    else -> targetDay.dayOfWeek.value
                }
                val dayName = indonesianDays[dayIdx.coerceIn(0, 6)]
                val monthName = indonesianMonths[(targetDay.monthValue - 1).coerceIn(0, 11)]
                PeriodRange(
                    startMs = startMs,
                    endMs = endMs,
                    subtitle = "$dayName, ${targetDay.dayOfMonth} $monthName ${targetDay.year}",
                )
            }

            StatsPeriodTab.MINGGUAN -> {
                val thisMonday = baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val targetMonday = thisMonday.plusWeeks(offset.toLong())
                val targetSunday = targetMonday.plusDays(6)
                val nextMonday = targetMonday.plusWeeks(1)

                val startMs = targetMonday.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val endMs = nextMonday.atStartOfDay(zoneId).toInstant().toEpochMilli()

                val startMonthIdx = (targetMonday.monthValue - 1).coerceIn(0, 11)
                val endMonthIdx = (targetSunday.monthValue - 1).coerceIn(0, 11)
                val subtitle = when {
                    targetMonday.year != targetSunday.year -> {
                        "${targetMonday.dayOfMonth} ${indonesianShortMonths[startMonthIdx]} ${targetMonday.year} – ${targetSunday.dayOfMonth} ${indonesianShortMonths[endMonthIdx]} ${targetSunday.year}"
                    }
                    targetMonday.monthValue != targetSunday.monthValue -> {
                        "${targetMonday.dayOfMonth} ${indonesianShortMonths[startMonthIdx]} – ${targetSunday.dayOfMonth} ${indonesianShortMonths[endMonthIdx]} ${targetSunday.year}"
                    }
                    else -> {
                        "${targetMonday.dayOfMonth} – ${targetSunday.dayOfMonth} ${indonesianMonths[endMonthIdx]} ${targetSunday.year}"
                    }
                }
                PeriodRange(startMs = startMs, endMs = endMs, subtitle = subtitle)
            }

            StatsPeriodTab.BULANAN -> {
                val baseMonth = YearMonth.from(baseDate).plusMonths(offset.toLong())
                val firstDay = baseMonth.atDay(1)
                val nextMonthFirstDay = baseMonth.plusMonths(1).atDay(1)
                val startMs = firstDay.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val endMs = nextMonthFirstDay.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val monthName = indonesianMonths[(baseMonth.monthValue - 1).coerceIn(0, 11)]
                PeriodRange(
                    startMs = startMs,
                    endMs = endMs,
                    subtitle = "$monthName ${baseMonth.year}",
                )
            }
        }
    }

    fun calculateStats(
        tab: StatsPeriodTab,
        entries: List<TokenUsageEntity>,
        range: PeriodRange,
        timeZone: TimeZone,
    ): TokenStatsSummary = calculateStats(
        tab = tab,
        entries = entries,
        range = range,
        zoneId = timeZone.toZoneId(),
    )

    fun calculateStats(
        tab: StatsPeriodTab,
        entries: List<TokenUsageEntity>,
        range: PeriodRange,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): TokenStatsSummary {
        val filtered = entries.filter { it.timestamp in range.startMs until range.endMs }

        return when (tab) {
            StatsPeriodTab.HARIAN -> {
                val sums = LongArray(8)
                filtered.forEach { entry ->
                    val hour = Instant.ofEpochMilli(entry.timestamp).atZone(zoneId).hour.coerceIn(0, 23)
                    val bucketIndex = (hour / 3).coerceIn(0, 7)
                    sums[bucketIndex] += entry.totalTokens.toLong().coerceAtLeast(0L)
                }
                buildSummary(
                    tab = tab,
                    subtitle = range.subtitle,
                    labels = dailyBucketLabels,
                    sums = sums,
                    averageCardTitle = "RATA-RATA / 3 JAM",
                    chartTitle = "Token per 3 jam",
                    highestPrefix = null,
                )
            }

            StatsPeriodTab.MINGGUAN -> {
                val sums = LongArray(7)
                filtered.forEach { entry ->
                    val dow = Instant.ofEpochMilli(entry.timestamp).atZone(zoneId).dayOfWeek
                    val bucketIndex = (dow.value - 1).coerceIn(0, 6)
                    sums[bucketIndex] += entry.totalTokens.toLong().coerceAtLeast(0L)
                }
                buildSummary(
                    tab = tab,
                    subtitle = range.subtitle,
                    labels = weeklyBucketLabels,
                    sums = sums,
                    averageCardTitle = "RATA-RATA / HARI",
                    chartTitle = "Token per hari",
                    highestPrefix = null,
                )
            }

            StatsPeriodTab.BULANAN -> {
                val startMonth = YearMonth.from(Instant.ofEpochMilli(range.startMs).atZone(zoneId))
                val daysInMonth = startMonth.lengthOfMonth().coerceIn(28, 31)
                val labels = (1..daysInMonth).map { it.toString() }
                val sums = LongArray(daysInMonth)
                filtered.forEach { entry ->
                    val dayIdx = (Instant.ofEpochMilli(entry.timestamp).atZone(zoneId).dayOfMonth - 1)
                        .coerceIn(0, daysInMonth - 1)
                    sums[dayIdx] += entry.totalTokens.toLong().coerceAtLeast(0L)
                }
                buildSummary(
                    tab = tab,
                    subtitle = range.subtitle,
                    labels = labels,
                    sums = sums,
                    averageCardTitle = "RATA-RATA / HARI",
                    chartTitle = "Token per tanggal",
                    highestPrefix = "tgl ",
                )
            }
        }
    }

    fun calculateWebStatsData(
        tabKey: String,
        offset: Int,
        entries: List<TokenUsageEntity>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): WebTokenStatsData {
        val tab = StatsPeriodTab.fromWebKey(tabKey)
        val range = computePeriodRange(tab = tab, offset = offset, nowMs = nowMs, zoneId = zoneId)
        val prevRange = computePeriodRange(tab = tab, offset = offset - 1, nowMs = nowMs, zoneId = zoneId)

        val currentEntries = entries.filter { it.timestamp in range.startMs until range.endMs }
        val prevTotal = entries
            .asSequence()
            .filter { it.timestamp in prevRange.startMs until prevRange.endMs }
            .sumOf { it.totalTokens.toLong().coerceAtLeast(0L) }

        val values = when (tab) {
            StatsPeriodTab.HARIAN -> {
                val arr = LongArray(24)
                currentEntries.forEach { entry ->
                    val hour = Instant.ofEpochMilli(entry.timestamp).atZone(zoneId).hour.coerceIn(0, 23)
                    arr[hour] += entry.totalTokens.toLong().coerceAtLeast(0L)
                }
                arr.toList()
            }
            StatsPeriodTab.MINGGUAN -> {
                val arr = LongArray(7)
                currentEntries.forEach { entry ->
                    val dow = Instant.ofEpochMilli(entry.timestamp).atZone(zoneId).dayOfWeek
                    val idx = (dow.value - 1).coerceIn(0, 6) // Monday=0..Sunday=6
                    arr[idx] += entry.totalTokens.toLong().coerceAtLeast(0L)
                }
                arr.toList()
            }
            StatsPeriodTab.BULANAN -> {
                val ym = YearMonth.from(Instant.ofEpochMilli(range.startMs).atZone(zoneId))
                val daysInMonth = ym.lengthOfMonth().coerceIn(28, 31)
                val arr = LongArray(daysInMonth)
                currentEntries.forEach { entry ->
                    val dayIdx = (Instant.ofEpochMilli(entry.timestamp).atZone(zoneId).dayOfMonth - 1)
                        .coerceIn(0, daysInMonth - 1)
                    arr[dayIdx] += entry.totalTokens.toLong().coerceAtLeast(0L)
                }
                arr.toList()
            }
        }

        val totalInput = currentEntries.sumOf { it.promptTokens.toLong().coerceAtLeast(0L) }
        val totalOutput = currentEntries.sumOf { it.completionTokens.toLong().coerceAtLeast(0L) }
        val hasEstimated = currentEntries.any { it.isEstimated }

        val models = currentEntries
            .groupBy { it.model.trim().ifBlank { "Tidak diketahui" } }
            .map { (modelName, rows) ->
                WebModelUsage(
                    name = modelName,
                    tokens = rows.sumOf { it.totalTokens.toLong().coerceAtLeast(0L) },
                )
            }
            .sortedByDescending { it.tokens }

        val modes = currentEntries
            .filter { it.source == TokenUsageEntity.SOURCE_ROLEPLAY || it.roleplayMode.isNotBlank() }
            .groupBy { it.roleplayMode.trim().ifBlank { "Lainnya" } }
            .map { (modeName, rows) ->
                WebModelUsage(
                    name = modeName,
                    tokens = rows.sumOf { it.totalTokens.toLong().coerceAtLeast(0L) },
                )
            }
            .sortedByDescending { it.tokens }

        return WebTokenStatsData(
            tabKey = tab.webKey,
            offset = offset,
            values = values,
            input = totalInput,
            output = totalOutput,
            prevTotal = prevTotal,
            models = models,
            estimasi = hasEstimated,
            modes = modes,
        )
    }

    private fun buildSummary(
        tab: StatsPeriodTab,
        subtitle: String,
        labels: List<String>,
        sums: LongArray,
        averageCardTitle: String,
        chartTitle: String,
        highestPrefix: String?,
    ): TokenStatsSummary {
        val total = sums.sum()
        val maxVal = sums.maxOrNull() ?: 0L
        val maxIndex = if (maxVal > 0L) sums.indexOfFirst { it == maxVal } else -1
        val avg = if (sums.isNotEmpty()) {
            (total.toDouble() / sums.size.toDouble()).roundToLong()
        } else {
            0L
        }
        val highestLabel = if (maxIndex >= 0) {
            if (highestPrefix != null) "$highestPrefix${labels[maxIndex]}" else labels[maxIndex]
        } else {
            null
        }
        val buckets = labels.mapIndexed { idx, label ->
            val value = sums[idx]
            StatsBucket(
                label = label,
                totalTokens = value,
                isHighest = maxVal > 0L && value == maxVal,
            )
        }
        return TokenStatsSummary(
            tab = tab,
            periodSubtitle = subtitle,
            totalTokens = total,
            averageTokens = avg,
            highestTokens = maxVal,
            highestLabel = highestLabel,
            averageCardTitle = averageCardTitle,
            chartTitle = chartTitle,
            buckets = buckets,
            hasAnyUsage = total > 0L,
        )
    }
}
