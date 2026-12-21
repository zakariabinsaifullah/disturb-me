package com.devzakaria.disturbme

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.engine.disturb.DisturbNotifications
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.monitor.MonitorKeeper
import com.devzakaria.disturbme.engine.scheduler.ScheduleKeeper
import com.devzakaria.disturbme.health.PermissionHealthWorker
import com.devzakaria.disturbme.health.WatchdogWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltAndroidApp
class DisturbMeApplication :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var scheduleKeeper: ScheduleKeeper

    @Inject
    @ApplicationScope
    lateinit var appScope: CoroutineScope

    @Inject
    lateinit var coverController: CoverController

    @Inject
    lateinit var monitorKeeper: MonitorKeeper

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Channels first: an alarm receiver in this same process start may post right away.
        PermissionHealthWorker.createChannel(this)
        DisturbNotifications.createChannels(this)
        // Off the main thread so cold start isn't held up by WorkManager's first initialisation.
        appScope.launch(Dispatchers.Default) {
            PermissionHealthWorker.schedule(this@DisturbMeApplication)
            // Every 15 minutes: lost alarms are set again, the monitor and an interrupted cover restarted.
            WatchdogWorker.schedule(this@DisturbMeApplication)
        }
        // Keeps the next 48 hours of prayer and schedule alarms in step with rules and settings.
        scheduleKeeper.start(this, appScope)
        // A cover interrupted by the app being killed comes back with the time it had left.
        appScope.launch { coverController.restore() }
        // Watches app use while any app-limit rule is on.
        monitorKeeper.start(appScope)
    }
}
