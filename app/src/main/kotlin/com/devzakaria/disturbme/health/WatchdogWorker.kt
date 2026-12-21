package com.devzakaria.disturbme.health

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.monitor.MonitorKeeper
import com.devzakaria.disturbme.engine.scheduler.ReliabilityStore
import com.devzakaria.disturbme.engine.scheduler.ScheduleSync
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * P9.2: every 15 minutes (WorkManager's shortest period), checks that what should be running is running and
 * repairs it quietly: lost alarms are set again, the usage monitor restarted, an interrupted cover restored.
 * WorkManager itself survives reboots and app updates, so this also covers phones that never deliver
 * BOOT_COMPLETED to apps until they are opened.
 */
@HiltWorker
class WatchdogWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sync: ScheduleSync,
    private val monitor: MonitorKeeper,
    private val cover: CoverController,
    private val store: ReliabilityStore,
    private val clock: DmClock,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val missing = sync.heal()
        monitor.ensureRunningIfNeeded()
        cover.restore()
        store.watchdogRan(clock.now(), missing)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "watchdog"
        private const val INTERVAL_MINUTES = 15L

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WatchdogWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES).build(),
            )
        }
    }
}
