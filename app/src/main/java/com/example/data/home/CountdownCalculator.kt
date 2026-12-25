package com.example.data.home

import com.example.data.settings.CountdownItemConfig
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.Year
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class CountdownRemaining(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val targetYear: Int,
    val targetMonth: Int,
    val targetDay: Int,
    val targetHour: Int,
    val targetMinute: Int,
    val isReached: Boolean,
    val isPast: Boolean = false,
    val signedDays: Long = days,
)

object CountdownCalculator {
    private val indonesianLocale = Locale.Builder()
        .setLanguage("id")
        .setRegion("ID")
        .build()

    private val targetDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM yyyy", indonesianLocale)

    private val monthNamesId = listOf(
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

    fun monthNames(): List<String> = monthNamesId

    fun monthName(month1Based: Int): String =
        monthNamesId.getOrElse(month1Based - 1) { monthNamesId.first() }

    fun maxDaysInMonth(month1Based: Int, includeLeapDay: Boolean = true): Int = when (month1Based) {
        2 -> if (includeLeapDay) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    fun formatMonthDay(month1Based: Int, day: Int): String {
        val safeMonth = month1Based.coerceIn(1, 12)
        val safeDay = day.coerceIn(1, maxDaysInMonth(safeMonth))
        return "$safeDay ${monthName(safeMonth)}"
    }

    fun formatFullDate(year: Int, month1Based: Int, day: Int): String {
        val safeMonth = month1Based.coerceIn(1, 12)
        val safeYear = year.coerceIn(1900, 2200)
        val leap = Year.isLeap(safeYear.toLong())
        val maxDay = Month.of(safeMonth).length(leap)
        val safeDay = day.coerceIn(1, maxDay)
        return LocalDate.of(safeYear, safeMonth, safeDay).format(targetDateFormatter)
    }

    fun formatHourMinute(hour: Int, minute: Int): String {
        return "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    fun formatRemainingWords(remaining: CountdownRemaining): String {
        return "%d jam %02d menit %02d detik".format(
            remaining.hours,
            remaining.minutes,
            remaining.seconds,
        )
    }

    fun formatRemainingHms(remaining: CountdownRemaining): String {
        return "%02d:%02d:%02d".format(
            remaining.hours,
            remaining.minutes,
            remaining.seconds,
        )
    }

    fun formatTargetDate(
        remaining: CountdownRemaining,
        showExamplePrefix: Boolean = false,
    ): String {
        val date = LocalDate.of(
            remaining.targetYear,
            remaining.targetMonth.coerceIn(1, 12),
            remaining.targetDay.coerceIn(1, 31),
        )
        val base = date.format(targetDateFormatter)
        val withTime = if (remaining.targetHour != 0 || remaining.targetMinute != 0) {
            "$base, %02d:%02d".format(remaining.targetHour, remaining.targetMinute)
        } else {
            base
        }
        return if (showExamplePrefix) "Contoh: $withTime" else withTime
    }

    fun greetingForHour(hourOfDay: Int): String = when (hourOfDay) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..17 -> "Selamat sore"
        else -> "Selamat malam"
    }

    fun calculateRemaining(
        config: CountdownItemConfig,
        now: LocalDateTime = LocalDateTime.now(),
    ): CountdownRemaining {
        val today = now.toLocalDate()
        val cleanMonth = config.month.coerceIn(1, 12)
        val cleanHour = config.hour.coerceIn(0, 23)
        val cleanMinute = config.minute.coerceIn(0, 59)
        val nowSeconds = now.truncatedTo(ChronoUnit.SECONDS)

        fun buildTargetDateForYear(year: Int): LocalDate {
            val safeYear = year.coerceIn(1900, 2200)
            val leap = Year.isLeap(safeYear.toLong())
            val maxMonthDays = Month.of(cleanMonth).length(leap)
            val resolvedDay = if (cleanMonth == 2 && config.day == 29 && !leap) {
                28
            } else {
                config.day.coerceIn(1, maxMonthDays)
            }
            return LocalDate.of(safeYear, cleanMonth, resolvedDay)
        }

        val targetDate = if (config.repeatYearly) {
            val currentYearTarget = buildTargetDateForYear(today.year)
            if (currentYearTarget.isBefore(today)) {
                buildTargetDateForYear((today.year + 1).coerceAtMost(2200))
            } else {
                currentYearTarget
            }
        } else {
            buildTargetDateForYear(config.year)
        }

        val calendarDays = ChronoUnit.DAYS.between(today, targetDate)
        if (calendarDays <= 0L) {
            return CountdownRemaining(
                days = 0L,
                hours = 0L,
                minutes = 0L,
                seconds = 0L,
                targetYear = targetDate.year,
                targetMonth = targetDate.monthValue,
                targetDay = targetDate.dayOfMonth,
                targetHour = cleanHour,
                targetMinute = cleanMinute,
                isReached = true,
                isPast = calendarDays < 0L,
                signedDays = calendarDays,
            )
        }

        val targetDateTime = targetDate.atTime(cleanHour, cleanMinute, 0)
        val totalSeconds = ChronoUnit.SECONDS.between(nowSeconds, targetDateTime).coerceAtLeast(0L)
        val remAfterDays = totalSeconds % 86_400L
        val hours = remAfterDays / 3_600L
        val minutes = (remAfterDays % 3_600L) / 60L
        val seconds = remAfterDays % 60L

        return CountdownRemaining(
            days = calendarDays,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            targetYear = targetDate.year,
            targetMonth = targetDate.monthValue,
            targetDay = targetDate.dayOfMonth,
            targetHour = cleanHour,
            targetMinute = cleanMinute,
            isReached = false,
            isPast = false,
            signedDays = calendarDays,
        )
    }

    fun calculateRemaining(
        config: CountdownItemConfig,
        now: ZonedDateTime,
    ): CountdownRemaining {
        return calculateRemaining(config = config, now = now.toLocalDateTime())
    }

    fun calculateRemaining(
        config: CountdownItemConfig,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): CountdownRemaining {
        val nowDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        return calculateRemaining(config = config, now = nowDateTime)
    }
}
