package com.devzakaria.disturbme.engine.disturb

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/** Notification channels for disturbs. Users can tune each one in system settings. */
object DisturbNotifications {
    const val CHANNEL_PRAYER = "prayer"
    const val CHANNEL_FOCUS = "focus"
    const val CHANNEL_COVER = "cover"
    const val CHANNEL_COVER_QUIET = "cover_quiet"
    const val CHANNEL_ALARM = "alarm"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_PRAYER,
                    context.getString(R.string.channel_prayer),
                    NotificationManager.IMPORTANCE_HIGH,
                )
                    .apply { description = context.getString(R.string.channel_prayer_desc) },
                NotificationChannel(
                    CHANNEL_FOCUS,
                    context.getString(R.string.channel_focus),
                    NotificationManager.IMPORTANCE_HIGH,
                )
                    .apply { description = context.getString(R.string.channel_focus_desc) },
                // High, so its full-screen intent can open the cover over the lock screen; silent (the cover speaks).
                NotificationChannel(
                    CHANNEL_COVER,
                    context.getString(R.string.channel_cover),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.channel_cover_desc)
                    setSound(null, null)
                },
                // While the phone is unlocked the cover itself is on screen: just a quiet ongoing note.
                NotificationChannel(
                    CHANNEL_COVER_QUIET,
                    context.getString(R.string.channel_cover_quiet),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = context.getString(R.string.channel_cover_quiet_desc) },
                // Silent: the Alarm plays its own sound on the alarm stream and vibrates itself.
                NotificationChannel(
                    CHANNEL_ALARM,
                    context.getString(R.string.channel_alarm),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.channel_alarm_desc)
                    setSound(null, null)
                    enableVibration(false)
                },
            ),
        )
    }
}
