package com.devzakaria.disturbme.feature.home

import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.model.DisturbType
import java.util.Locale

private const val SECONDS_PER_MINUTE = 60
private const val MINUTES_PER_HOUR = 60

/** "1:49" (hours:minutes), rounded up so it says "0:01" until the very minute. */
internal fun hoursMinutes(seconds: Long): String {
    val minutes = (seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE
    return "%d:%02d".format(Locale.ROOT, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
}

internal fun DisturbType.icon() = when (this) {
    DisturbType.NOTIFICATION -> DmIcons.Notification
    DisturbType.ALARM -> DmIcons.Alarm
    DisturbType.SCREEN_LOCK -> DmIcons.ScreenLock
    DisturbType.COVER_SCREEN -> DmIcons.CoverScreen
}

internal fun DisturbType.labelRes() = when (this) {
    DisturbType.NOTIFICATION -> R.string.disturb_notification
    DisturbType.ALARM -> R.string.disturb_alarm
    DisturbType.SCREEN_LOCK -> R.string.disturb_screen_lock
    DisturbType.COVER_SCREEN -> R.string.disturb_cover
}
