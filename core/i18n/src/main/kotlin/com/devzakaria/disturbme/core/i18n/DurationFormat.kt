package com.devzakaria.disturbme.core.i18n

import java.util.Locale

// Locale.ROOT: the device locale (e.g. Bangla) must not pick the digits; DigitStyle does.
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L
private const val HALF_DAY = 12
private val HOURS = 0..23
private val MINUTES = 0..59

/**
 * A countdown such as `4:59` or `1:04:59`, in the chosen digits. Negative values show as zero.
 * Used for the big timers on the Cover screen and the countdown ring.
 */
fun formatCountdown(totalSeconds: Long, style: DigitStyle): String {
    val s = totalSeconds.coerceAtLeast(0)
    val hours = s / SECONDS_PER_HOUR
    val minutes = (s % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
    val seconds = s % SECONDS_PER_MINUTE
    val text = if (hours > 0) {
        "%d:%02d:%02d".format(Locale.ROOT, hours, minutes, seconds)
    } else {
        "%d:%02d".format(Locale.ROOT, minutes, seconds)
    }
    return text.withDigits(style)
}

/** A clock time such as `4:05` (12-hour) or `16:05` (24-hour), without AM/PM. */
fun formatClock(hour24: Int, minute: Int, use24Hour: Boolean, style: DigitStyle): String {
    require(hour24 in HOURS && minute in MINUTES) { "Invalid time $hour24:$minute" }
    val hour = when {
        use24Hour -> hour24
        hour24 % HALF_DAY == 0 -> HALF_DAY
        else -> hour24 % HALF_DAY
    }
    val pattern = if (use24Hour) "%02d:%02d" else "%d:%02d"
    val text = pattern.format(Locale.ROOT, hour, minute)
    return text.withDigits(style)
}
