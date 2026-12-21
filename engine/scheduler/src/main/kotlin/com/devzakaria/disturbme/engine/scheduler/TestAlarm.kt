package com.devzakaria.disturbme.engine.scheduler

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.DisturbNotifications
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import javax.inject.Inject

/**
 * P9.5: a real test of the reminder path. Sets an alarm exactly like a prayer alarm (exact and allowed while
 * idle when permitted), then the receiver records how late it came and posts a notification on the prayer
 * channel. Lock the phone while waiting to test sleep and Doze too.
 */
class TestAlarm @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val alarms: AlarmSetter,
    private val store: ReliabilityStore,
    private val clock: DmClock,
) {
    fun start(after: Duration = DEFAULT_DELAY) {
        val at = clock.now().plus(after)
        store.testScheduled(at)
        val manager = context.getSystemService(AlarmManager::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, TestAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (alarms.canBeExact()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pending)
        }
    }

    companion object {
        val DEFAULT_DELAY: Duration = Duration.ofMinutes(1)
        private const val REQUEST_CODE = 0x7E57
    }
}

@AndroidEntryPoint
class TestAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var store: ReliabilityStore

    @Inject lateinit var clock: DmClock

    override fun onReceive(context: Context, intent: Intent) {
        store.testFired(clock.now())
        val delay = store.record.value.testDelaySeconds ?: 0
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED ||
            android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU
        if (!allowed) return
        val notification = NotificationCompat.Builder(context, DisturbNotifications.CHANNEL_PRAYER)
            .setSmallIcon(com.devzakaria.disturbme.engine.disturb.R.drawable.ic_disturb)
            .setContentTitle(context.getString(R.string.test_alarm_title))
            .setContentText(
                context.resources.getQuantityString(R.plurals.test_alarm_body, delay.toInt(), delay.toInt()),
            )
            .setAutoCancel(true)
            .setContentIntent(
                context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                    PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
                },
            )
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Notifications turned off in the meantime: the Reliability screen still shows the result.
        }
    }

    private companion object {
        const val NOTIFICATION_ID = 0x7E57
    }
}
