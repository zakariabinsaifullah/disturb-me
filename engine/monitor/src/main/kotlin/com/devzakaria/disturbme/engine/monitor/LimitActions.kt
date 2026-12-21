package com.devzakaria.disturbme.engine.monitor

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.rules.DisturbDispatcher
import com.devzakaria.disturbme.engine.rules.PauseState
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** What the monitor does when the tracker says so: warn (P6.7) and block (P6.8). */
class LimitActions @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dispatcher: DisturbDispatcher,
    private val clock: DmClock,
) {
    private var firings = 0

    fun warn(rule: Rule, minutesLeft: Int) {
        val title = context.resources.getQuantityString(
            R.plurals.limit_warning_title,
            minutesLeft,
            rule.name,
            minutesLeft,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_monitor)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.limit_warning_body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setTimeoutAfter(minutesLeft * MILLIS_PER_MINUTE)
            .setContentIntent(openApp())
            .build()
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) {
            try {
                NotificationManagerCompat.from(context).notify(WARNING_ID_BASE + rule.id.toInt(), notification)
            } catch (_: SecurityException) {
                // Notifications turned off: the block itself still works.
            }
        }
    }

    /** Runs the rule's at-the-limit steps (offset 0) now: usually a Cover screen over the limited apps. */
    suspend fun block(rule: Rule, kind: LimitKind, pauses: PauseState) {
        val now = clock.now()
        val key = "${clock.zonedNow().toLocalDate()}/limit/${rule.id}/${kind.name.lowercase()}-${++firings}"
        rule.steps.filter { it.offsetMinutes >= 0 }.map { it.type }.distinct().forEach { type ->
            dispatcher.fire(rule, PlannedDisturb(rule.id, type, now, key, triggerAt = now), pauses)
        }
    }

    private fun openApp(): PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        /** The "Focus and limits" channel, created by engine:disturb. */
        const val CHANNEL_FOCUS = "focus"
        private const val WARNING_ID_BASE = 3_000
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
