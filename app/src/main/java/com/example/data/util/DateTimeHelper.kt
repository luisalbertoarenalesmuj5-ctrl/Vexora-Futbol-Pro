package com.example.data.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class AgendaDay(
    val apiDateYmd: String,
    val shortDayName: String,
    val dayNumber: String,
    val fullLabel: String,
    val isToday: Boolean,
)

object DateTimeHelper {
    private val spanishLocale = Locale.forLanguageTag("es-ES")

    fun resolveTimeZone(tzSetting: String): TimeZone =
        if (tzSetting.isBlank() || tzSetting == "AUTO") TimeZone.getDefault()
        else TimeZone.getTimeZone(tzSetting)

    fun parseIsoToEpochMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next format
            }
        }
        return 0L
    }

    fun formatMatchTime(epochMs: Long, tzSetting: String): String {
        if (epochMs <= 0L) return "--:--"
        val sdf = SimpleDateFormat("HH:mm", spanishLocale).apply {
            timeZone = resolveTimeZone(tzSetting)
        }
        return sdf.format(Date(epochMs))
    }

    fun formatMatchDateShort(epochMs: Long, tzSetting: String): String {
        if (epochMs <= 0L) return ""
        val tz = resolveTimeZone(tzSetting)
        val nowCal = Calendar.getInstance(tz)
        val matchCal = Calendar.getInstance(tz).apply { timeInMillis = epochMs }

        return when {
            isSameDay(nowCal, matchCal) -> "Hoy"
            isTomorrow(nowCal, matchCal) -> "Mañana"
            else -> SimpleDateFormat("EEE d MMM", spanishLocale).apply { timeZone = tz }
                .format(Date(epochMs))
                .replace(".", "")
                .replaceFirstChar { it.uppercase(spanishLocale) }
        }
    }

    fun formatTimestamp(epochMs: Long, tzSetting: String): String {
        val sdf = SimpleDateFormat("dd/MM HH:mm:ss", spanishLocale).apply {
            timeZone = resolveTimeZone(tzSetting)
        }
        return sdf.format(Date(epochMs))
    }

    fun dateKeyYmd(epochMs: Long, tzSetting: String): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = resolveTimeZone(tzSetting)
        }
        return sdf.format(Date(epochMs))
    }

    fun todayYmd(tzSetting: String): String = dateKeyYmd(System.currentTimeMillis(), tzSetting)

    fun buildAgendaDays(tzSetting: String, daysBefore: Int = 1, daysAfter: Int = 5): List<AgendaDay> {
        val tz = resolveTimeZone(tzSetting)
        val result = mutableListOf<AgendaDay>()
        for (offset in -daysBefore..daysAfter) {
            val cal = Calendar.getInstance(tz)
            cal.add(Calendar.DAY_OF_YEAR, offset)
            val ymd = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = tz }.format(cal.time)
            val dayName = SimpleDateFormat("EEE", spanishLocale).apply { timeZone = tz }
                .format(cal.time)
                .replace(".", "")
                .uppercase(spanishLocale)
            val dayNum = SimpleDateFormat("d", Locale.US).apply { timeZone = tz }.format(cal.time)
            val label = when (offset) {
                0 -> "Hoy"
                1 -> "Mañana"
                -1 -> "Ayer"
                else -> SimpleDateFormat("d MMM", spanishLocale).apply { timeZone = tz }
                    .format(cal.time).replace(".", "")
            }
            result += AgendaDay(
                apiDateYmd = ymd,
                shortDayName = if (offset == 0) "HOY" else dayName.take(3),
                dayNumber = dayNum,
                fullLabel = label,
                isToday = offset == 0,
            )
        }
        return result
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun isTomorrow(today: Calendar, other: Calendar): Boolean {
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        return isSameDay(tomorrow, other)
    }
}
