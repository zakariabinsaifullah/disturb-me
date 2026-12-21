package com.devzakaria.disturbme.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/** "45 min", "1 h", "1 h 30 min" (Bangla: "৪৫ মিনিট", "১ ঘণ্টা ৩০ মিনিট"). */
@Composable
fun durationText(minutes: Int): String {
    val h = minutes / MINUTES_PER_HOUR
    val m = minutes % MINUTES_PER_HOUR
    return when {
        h == 0 -> pluralStringResource(R.plurals.duration_minutes, m, m)
        m == 0 -> pluralStringResource(R.plurals.duration_hours, h, h)
        else -> stringResource(R.string.duration_hours_minutes, h, m)
    }
}

/** The same for a length in milliseconds, rounded down to whole minutes. */
@Composable
fun durationText(millis: Long): String = durationText((millis / MILLIS_PER_MINUTE).toInt())

private const val MINUTES_PER_HOUR = 60
private const val MILLIS_PER_MINUTE = 60_000L
