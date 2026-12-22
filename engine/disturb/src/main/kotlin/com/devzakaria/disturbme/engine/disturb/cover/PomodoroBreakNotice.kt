package com.devzakaria.disturbme.engine.disturb.cover

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devzakaria.disturbme.engine.disturb.DisturbNotifications
import com.devzakaria.disturbme.engine.disturb.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** P12.11: a quiet note once when a Pomodoro break starts; gone when focus is back. */
@Singleton
class PomodoroBreakNotice @Inject constructor(@param:ApplicationContext private val context: Context) {
    private var wasOnBreak = false

    /** Called every cover tick with the current phase (null: not a Pomodoro cover). */
    fun update(pomodoro: PomodoroPhase?) {
        val onBreak = pomodoro?.onBreak == true
        if (onBreak == wasOnBreak) return
        wasOnBreak = onBreak
        if (onBreak) post() else NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun post() {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        // Without notifications the break still happens, just without the note.
        if (!allowed) return
        val minutes = (CoverTiming.POMODORO_BREAK_MS / MILLIS_PER_MINUTE).toInt()
        val notification = NotificationCompat.Builder(context, DisturbNotifications.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_disturb)
            .setContentTitle(context.getString(R.string.pomodoro_break_title))
            .setContentText(context.resources.getQuantityString(R.plurals.pomodoro_break_body, minutes, minutes))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setTimeoutAfter(CoverTiming.POMODORO_BREAK_MS)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Turned off between the check and now.
        }
    }

    private companion object {
        const val NOTIFICATION_ID = 2004
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
