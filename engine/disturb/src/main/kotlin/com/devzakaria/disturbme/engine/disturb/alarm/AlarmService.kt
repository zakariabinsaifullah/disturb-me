package com.devzakaria.disturbme.engine.disturb.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.engine.disturb.DisturbNotifications
import com.devzakaria.disturbme.engine.disturb.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Keeps the app alive while an Alarm rings (it plays audio, hence the media playback type). Its notification has
 * a full-screen intent, so on a locked phone the Alarm screen opens over the lock screen; on an unlocked phone it
 * shows as a heads-up with Snooze (and Stop on Easy: Normal must hold Stop on the Alarm screen).
 */
@AndroidEntryPoint
class AlarmService : Service() {
    @Inject lateinit var controller: AlarmController

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        // Always go foreground first (Android requires it within seconds), then leave if nothing rings.
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), type)
        if (controller.ui.value == null) stopSelf()
        // Not sticky: after process death the moment has passed; the rule's escalation carries on.
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val state = controller.ui.value
        val open = PendingIntent.getActivity(
            this,
            0,
            AlarmActivity.intent(this),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(this, DisturbNotifications.CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_disturb)
            .setContentTitle(state?.let { title(it.kind, it.waqt, it.ruleName) } ?: getString(R.string.alarm_ringing))
            .setContentText(getString(R.string.alarm_notification_body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (state != null && state.snoozesLeft > 0) {
            builder.addAction(
                0,
                getString(R.string.alarm_snooze, state.snoozeMinutes),
                AlarmActionReceiver.pending(this, AlarmActionReceiver.ACTION_SNOOZE),
            )
        }
        if (state != null && state.stopHoldSeconds == 0) {
            builder.addAction(
                0,
                getString(R.string.alarm_stop),
                AlarmActionReceiver.pending(this, AlarmActionReceiver.ACTION_STOP),
            )
        }
        return builder.build()
    }

    private fun title(kind: TriggerKind, waqt: Waqt?, ruleName: String): String = when {
        waqt == Waqt.FAJR -> getString(R.string.alarm_title_fajr)
        waqt != null -> getString(R.string.alarm_title_prayer, getString(waqt.labelRes))
        kind == TriggerKind.SCHEDULE -> getString(R.string.alarm_title_focus, ruleName)
        else -> ruleName
    }

    private companion object {
        // 2001 Cover, 2002 Monitor, 2003 Alarm: each foreground service needs its own.
        const val NOTIFICATION_ID = 2003
    }
}
