package com.devzakaria.disturbme.core.i18n

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private const val NOON = 12

/**
 * A clock time the way people say it: "4:21 PM" in English, "বিকেল ৪:২১" in Bangla (Bangla uses a word for
 * the part of the day instead of AM/PM). With [use24Hour], just "16:21".
 */
fun formatTimeOfDay(time: LocalTime, use24Hour: Boolean, digits: DigitStyle, bangla: Boolean): String {
    val clock = formatClock(time.hour, time.minute, use24Hour, digits)
    return when {
        use24Hour -> clock
        bangla -> "${banglaDayPart(time)} $clock"
        else -> "$clock ${if (time.hour < NOON) "AM" else "PM"}"
    }
}

fun formatTimeOfDay(instant: Instant, zone: ZoneId, use24Hour: Boolean, digits: DigitStyle, bangla: Boolean): String =
    formatTimeOfDay(instant.atZone(zone).toLocalTime(), use24Hour, digits, bangla)

/** Where each Bangla part of the day starts, in minutes after midnight (the last one runs to midnight). */
private val BanglaDayParts = listOf(
    0 to "রাত", // night
    4 * 60 to "ভোর", // dawn
    6 * 60 to "সকাল", // morning
    12 * 60 to "দুপুর", // midday
    15 * 60 to "বিকেল", // afternoon
    17 * 60 + 30 to "সন্ধ্যা", // evening
    19 * 60 to "রাত", // night
)

internal fun banglaDayPart(time: LocalTime): String {
    val minute = time.hour * MINUTES_PER_HOUR + time.minute
    return BanglaDayParts.last { (start, _) -> minute >= start }.second
}

private const val MINUTES_PER_HOUR = 60
