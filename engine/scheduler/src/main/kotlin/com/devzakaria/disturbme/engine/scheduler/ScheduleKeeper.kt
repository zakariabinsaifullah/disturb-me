package com.devzakaria.disturbme.engine.scheduler

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Keeps alarms current: on every rule or prayer-setting change while the app runs, and every 12 hours. */
@Singleton
class ScheduleKeeper @Inject constructor(
    private val rules: RuleRepository,
    private val settings: SettingsRepository,
    private val sync: ScheduleSync,
) {
    @OptIn(FlowPreview::class)
    fun start(context: Context, scope: CoroutineScope) {
        // A force-stop (Settings → Force stop) deletes every alarm but not our record of them, and the app only
        // runs again when the user opens it. Every process start (an alarm, a button, the watchdog) passes here,
        // so check what Android really holds and rebuild only if something is missing.
        scope.launch { sync.heal() }
        // Only real changes: the first value is the current state, which heal() above already handled.
        combine(rules.observeRules(), settings.settings.map { it.prayer }.distinctUntilChanged()) { _, _ -> }
            .drop(1)
            .debounce(DEBOUNCE_MS)
            .onEach { sync.resync() }
            .launchIn(scope)
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ResyncWorker>(INTERVAL_HOURS, TimeUnit.HOURS).build(),
        )
    }

    private companion object {
        const val DEBOUNCE_MS = 500L
        const val WORK_NAME = "schedule-resync"
        const val INTERVAL_HOURS = 12L
    }
}

/** The 48-hour horizon moves forward; this tops it up even if the app is never opened. */
@HiltWorker
class ResyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sync: ScheduleSync,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        sync.resync()
        return Result.success()
    }
}
