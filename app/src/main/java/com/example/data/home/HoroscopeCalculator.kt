package com.example.data.home

import java.time.LocalDate

enum class ZodiacSign(
    val id: String,
    val displayName: String,
    val glyph: String,
    val dateRange: String,
) {
    ARIES("aries", "Aries", "\u2648\uFE0E", "21 Mar \u2013 19 Apr"),
    TAURUS("taurus", "Taurus", "\u2649\uFE0E", "20 Apr \u2013 20 Mei"),
    GEMINI("gemini", "Gemini", "\u264A\uFE0E", "21 Mei \u2013 20 Jun"),
    CANCER("cancer", "Cancer", "\u264B\uFE0E", "21 Jun \u2013 22 Jul"),
    LEO("leo", "Leo", "\u264C\uFE0E", "23 Jul \u2013 22 Agu"),
    VIRGO("virgo", "Virgo", "\u264D\uFE0E", "23 Agu \u2013 22 Sep"),
    LIBRA("libra", "Libra", "\u264E\uFE0E", "23 Sep \u2013 22 Okt"),
    SCORPIO("scorpio", "Scorpio", "\u264F\uFE0E", "23 Okt \u2013 21 Nov"),
    SAGITTARIUS("sagittarius", "Sagitarius", "\u2650\uFE0E", "22 Nov \u2013 21 Des"),
    CAPRICORN("capricorn", "Capricorn", "\u2651\uFE0E", "22 Des \u2013 19 Jan"),
    AQUARIUS("aquarius", "Aquarius", "\u2652\uFE0E", "20 Jan \u2013 18 Feb"),
    PISCES("pisces", "Pisces", "\u2653\uFE0E", "19 Feb \u2013 20 Mar"),
    ;

    companion object {
        fun fromIdOrNull(raw: String?): ZodiacSign? {
            val clean = raw?.trim()?.lowercase() ?: return null
            return entries.firstOrNull { it.id == clean }
        }
    }
}

data class HoroscopeDailyMetrics(
    val sign: ZodiacSign,
    val date: LocalDate,
    val lovePercent: Int,
    val careerPercent: Int,
    val moneyPercent: Int,
)

object HoroscopeCalculator {
    private fun fnv1a32Unsigned(input: String): Long {
        var hash = 0x811C9DC5L
        for (ch in input) {
            hash = hash xor ch.code.toLong()
            hash = (hash * 16777619L) and 0xFFFFFFFFL
        }
        return hash
    }

    fun dailyPercent(signId: String, date: LocalDate, metricKey: String): Int {
        val dateKey = "${date.year}-${date.monthValue}-${date.dayOfMonth}"
        val hash = fnv1a32Unsigned("$signId|$dateKey|$metricKey")
        return 40 + (hash % 60L).toInt()
    }

    fun calculateDaily(
        sign: ZodiacSign,
        date: LocalDate = LocalDate.now(),
    ): HoroscopeDailyMetrics {
        return HoroscopeDailyMetrics(
            sign = sign,
            date = date,
            lovePercent = dailyPercent(sign.id, date, "love"),
            careerPercent = dailyPercent(sign.id, date, "career"),
            moneyPercent = dailyPercent(sign.id, date, "money"),
        )
    }
}
