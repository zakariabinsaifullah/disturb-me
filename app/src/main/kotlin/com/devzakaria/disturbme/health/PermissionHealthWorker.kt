package com.devzakaria.disturbme.health

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devzakaria.disturbme.MainActivity
import com.devzakaria.disturbme.R
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.UsageRepository
import com.devzakaria.disturbme.core.model.PermissionRequirements
import com.devzakaria.disturbme.core.model.time.DmClock
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * P3.13: every few hours, checks that the permissions the user's rules need are still on. If one was turned off
 * (by the user, an update, or a "cleaner" app), posts a notification that opens the app's warning.
 */
@HiltWorker
class PermissionHealthWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val rules: RuleRepository,
    private val checker: PermissionChecker,
    private val usage: UsageRepository,
    private val activity: ActivityRepository,
    private val clock: DmClock,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Housekeeping: Insights needs two weeks of sessions; the log is kept a year.
        usage.pruneSessions(clock.now().minus(Duration.ofDays(SESSION_DAYS)))
        activity.pruneLog(clock.now().minus(Duration.ofDays(LOG_DAYS)))
        val missing = PermissionRequirements.missingForRules(rules.getEnabledRules(), checker.granted())
        val manager = NotificationManagerCompat.from(applicationContext)
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (missing.isEmpty()) {
            manager.cancel(NOTIFICATION_ID)
        } else if (allowed) {
            try {
                manager.notify(NOTIFICATION_ID, notification(missing.size))
            } catch (_: SecurityException) {
                // Notifications were turned off between the check and the call; the Home warning still shows.
            }
        }
        return Result.success()
    }

    private fun notification(count: Int) = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
        .setSmallIcon(com.devzakaria.disturbme.engine.disturb.R.drawable.ic_disturb)
        .setContentTitle(applicationContext.getString(R.string.health_title))
        .setContentText(applicationContext.resources.getQuantityString(R.plurals.health_body, count, count))
        .setContentIntent(
            PendingIntent.getActivity(
                applicationContext,
                0,
                Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        .setOnlyAlertOnce(true)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    companion object {
        private const val WORK_NAME = "permission-health"
        private const val NOTIFICATION_ID = 1001
        private const val INTERVAL_HOURS = 6L
        private const val SESSION_DAYS = 30L
        private const val LOG_DAYS = 365L
        const val CHANNEL_ID = "status"

        /** Creates the "App status" channel. Safe to call on every start. */
        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_status),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.channel_status_desc) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<PermissionHealthWorker>(INTERVAL_HOURS, TimeUnit.HOURS).build(),
            )
        }
    }
}
