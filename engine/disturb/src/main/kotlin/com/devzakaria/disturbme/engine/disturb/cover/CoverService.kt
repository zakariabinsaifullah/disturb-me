package com.devzakaria.disturbme.engine.disturb.cover

import android.app.KeyguardManager
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.engine.disturb.DisturbNotifications
import com.devzakaria.disturbme.engine.disturb.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Keeps the app alive while a cover is on (Android would otherwise kill it and the cover with it). Its
 * notification carries a full-screen intent, so on a locked phone the cover opens over the lock screen (P5.6).
 * START_STICKY: if Android kills it anyway, it comes back and restores the cover with the right time left.
 */
@AndroidEntryPoint
class CoverService : Service() {
    @Inject lateinit var controller: CoverController

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), type)
        scope.launch {
            controller.restore()
            if (controller.ui.value == null && controller.isIdle()) stopSelf()
        }
        return START_STICKY
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, CoverActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        // Locked or asleep: a loud full-screen intent wakes the screen and shows CoverActivity over the lock screen.
        // Unlocked: the overlay is already on screen, so the notification stays quiet.
        val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked ||
            !getSystemService(PowerManager::class.java).isInteractive
        val builder = NotificationCompat.Builder(
            this,
            if (locked) DisturbNotifications.CHANNEL_COVER else DisturbNotifications.CHANNEL_COVER_QUIET,
        )
            .setSmallIcon(R.drawable.ic_disturb)
            .setContentTitle(getString(R.string.cover_service_title))
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(if (locked) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (locked) builder.setFullScreenIntent(open, true)
        return builder.build()
    }

    private companion object {
        const val NOTIFICATION_ID = 2001
    }
}
