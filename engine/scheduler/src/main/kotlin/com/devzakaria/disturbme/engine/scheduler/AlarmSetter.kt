package com.devzakaria.disturbme.engine.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/**
 * Sets and cancels the AlarmManager alarm for one disturb. Exact (to the minute, even in Doze) when the user
 * allowed exact alarms; otherwise an inexact alarm that may come a few minutes late (P4.10), and the Home
 * warning tells the user why.
 */
class AlarmSetter @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun canBeExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    /** Returns whether the alarm is exact. */
    fun set(disturb: PlannedDisturb, requestCode: Int): Boolean {
        val pending = pendingIntent(disturb, requestCode)
        val at = disturb.at.toEpochMilli()
        val exact = canBeExact()
        try {
            if (exact) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        } catch (_: SecurityException) {
            // Exact permission was revoked between the check and the call.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            return false
        }
        return exact
    }

    /**
     * Whether Android still holds our alarm for [requestCode]. A force-stop, some battery savers and "clean up"
     * apps delete alarms silently; the watchdog uses this to notice (P9.2).
     */
    fun isSet(requestCode: Int): Boolean = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, DisturbAlarmReceiver::class.java),
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    ) != null

    fun cancel(requestCode: Int) {
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, DisturbAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarms.cancel(pending)
        pending.cancel()
    }

    private fun pendingIntent(disturb: PlannedDisturb, requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, DisturbAlarmReceiver::class.java).putDisturb(disturb),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

private const val EXTRA_RULE = "rule"
private const val EXTRA_TYPE = "type"
private const val EXTRA_AT = "at"
private const val EXTRA_KEY = "key"
private const val EXTRA_LEVEL = "level"
private const val EXTRA_TRIGGER = "trigger"

internal fun Intent.putDisturb(d: PlannedDisturb): Intent = putExtra(EXTRA_RULE, d.ruleId)
    .putExtra(EXTRA_TYPE, d.type.name)
    .putExtra(EXTRA_AT, d.at.toEpochMilli())
    .putExtra(EXTRA_KEY, d.occurrenceKey)
    .putExtra(EXTRA_LEVEL, d.escalationLevel)
    .putExtra(EXTRA_TRIGGER, d.triggerAt.toEpochMilli())

internal fun Intent.getDisturb(): PlannedDisturb? {
    val type = getStringExtra(EXTRA_TYPE)?.let { name -> DisturbType.entries.firstOrNull { it.name == name } }
    val key = getStringExtra(EXTRA_KEY)
    return if (type == null || key == null) {
        null
    } else {
        PlannedDisturb(
            ruleId = getLongExtra(EXTRA_RULE, -1),
            type = type,
            at = Instant.ofEpochMilli(getLongExtra(EXTRA_AT, 0)),
            occurrenceKey = key,
            escalationLevel = getIntExtra(EXTRA_LEVEL, 0),
            triggerAt = Instant.ofEpochMilli(getLongExtra(EXTRA_TRIGGER, 0)),
        )
    }
}
