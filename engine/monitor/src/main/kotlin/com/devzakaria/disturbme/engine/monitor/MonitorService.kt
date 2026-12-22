package com.devzakaria.disturbme.engine.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.common.apps.LiveUsage
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.data.repository.UsageRepository
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.UsageSession
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.bubble.TimerBubble
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.rules.PauseState
import com.devzakaria.disturbme.engine.rules.RuleEngine
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * P6.1: watches which app is open, about once a second while the screen is on, and enforces app limits. Runs as
 * a foreground service (Android would otherwise stop it) with a quiet notification of today's usage. Sleeps
 * while the screen is off, which is where most of the battery saving comes from (P6.11).
 */
@AndroidEntryPoint
class MonitorService : Service() {
    @Inject lateinit var detector: UsageEventsDetector

    @Inject lateinit var rules: RuleRepository

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var usage: UsageRepository

    @Inject lateinit var engine: RuleEngine

    @Inject lateinit var actions: LimitActions

    @Inject lateinit var cover: CoverController

    @Inject lateinit var live: LiveUsage

    @Inject lateinit var apps: InstalledApps

    @Inject lateinit var clock: DmClock

    @Inject lateinit var bubble: TimerBubble

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val type = if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(emptyList()), type)
        MonitorStatus.running = true
        if (!started) {
            started = true
            scope.launch { run() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        MonitorStatus.running = false
        // The scope is about to be cancelled, so take the bubble down here rather than from the loop.
        android.os.Handler(mainLooper).post { bubble.hide() }
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun run() {
        val today = clock.zonedNow().toLocalDate()
        val saved = usage.observeDailyUsage(today, today).first().associate { it.packageName to it.usedMillis }
        var limitRules = limitRules(rules.getEnabledRules())
        val tracker = LimitTracker(limitRules, today, saved)
        scope.launch {
            rules.observeRules().collect {
                limitRules = limitRules(it.filter(Rule::enabled))
                tracker.updateRules(limitRules)
            }
        }
        val power = getSystemService(PowerManager::class.java)
        var lastElapsed = clock.elapsedRealtimeMillis()
        var lastNotified = 0L
        while (scope.isActive) {
            val nowElapsed = clock.elapsedRealtimeMillis()
            if (!power.isInteractive) {
                tracker.flush(clock.now()).forEach { handle(it, limitRules, PauseState()) }
                detector.clear()
                showTimer(null)
                delay(SCREEN_OFF_POLL_MS)
                lastElapsed = clock.elapsedRealtimeMillis()
                continue
            }
            val pauses = settings.pauses.first()
            val now = clock.zonedNow()
            val active = limitRules.filter { engine.isActive(it, now, pauses) }.map { it.id }.toSet()
            val step = (nowElapsed - lastElapsed).coerceIn(0, MAX_STEP_MS)
            lastElapsed = nowElapsed
            val foreground = detector.poll()
            val events = tracker.tick(
                now.toInstant(),
                now.toLocalDate(),
                foreground,
                step,
                active,
                covered = cover.isCovering,
            )
            events.forEach { handle(it, limitRules, pauses) }
            // Read after the events: a limit reached this tick has just put up its cover, so the bubble goes.
            showTimer(tracker.timerFor(foreground, active).takeUnless { cover.isCovering })
            live.publish(tracker.todayMillis)
            if (nowElapsed - lastNotified > NOTIFICATION_REFRESH_MS) {
                lastNotified = nowElapsed
                updateNotification(limitRules, tracker.todayMillis)
            }
            delay(TICK_MS)
        }
    }

    /** P12.9: the floating timer over a limited app, or nothing. */
    private suspend fun showTimer(reading: TimerReading?) = withContext(Dispatchers.Main) {
        if (reading == null) bubble.hide() else bubble.show(reading.leftMillis)
    }

    private suspend fun handle(event: LimitEvent, limitRules: List<Rule>, pauses: PauseState) {
        when (event) {
            // Data minimisation (privacy policy): only the apps the user chose to limit are ever stored.
            is LimitEvent.SessionEnded -> if (limitRules.watches(event.packageName)) {
                usage.recordSession(UsageSession(event.packageName, event.start, event.end))
            }

            is LimitEvent.Warning -> limitRules.firstOrNull {
                it.id == event.ruleId
            }?.let { actions.warn(it, event.minutesLeft) }

            // Already covered (perhaps stepped aside while another app was open): keep that cover's cooldown.
            is LimitEvent.LimitReached -> limitRules.firstOrNull {
                it.id == event.ruleId && cover.activeRuleId != it.id
            }?.let { actions.block(it, event.kind, pauses) }
        }
    }

    private fun limitRules(all: List<Rule>) = all.filter { it.trigger is Trigger.AppLimit }

    private fun updateNotification(limitRules: List<Rule>, today: Map<String, Long>) {
        val watched = limitRules.flatMap { (it.trigger as Trigger.AppLimit).packages }.distinct()
        val top = watched.map { it to (today[it] ?: 0L) }.sortedByDescending { it.second }.take(SUMMARY_APPS)
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(top))
    }

    private fun notification(top: List<Pair<String, Long>>): Notification {
        val summary = top.joinToString(" · ") { (pkg, ms) ->
            getString(R.string.monitor_app_minutes, apps.label(pkg) ?: pkg, (ms / MILLIS_PER_MINUTE).toInt())
        }
        val open = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        return NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_monitor)
            .setContentTitle(getString(R.string.monitor_title))
            .setContentText(summary.ifEmpty { getString(R.string.monitor_body_empty) })
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(open)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
            .build()
    }

    private fun createChannel() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_MONITOR,
                getString(R.string.channel_monitor),
                NotificationManager.IMPORTANCE_MIN,
            )
                .apply { description = getString(R.string.channel_monitor_desc) },
        )
    }

    private companion object {
        const val NOTIFICATION_ID = 2002
        const val CHANNEL_MONITOR = "monitor"
        const val TICK_MS = 1_000L
        const val SCREEN_OFF_POLL_MS = 3_000L

        /** A longer gap than this (process paused, phone asleep) isn't counted as app time. */
        const val MAX_STEP_MS = 3_000L
        const val NOTIFICATION_REFRESH_MS = 60_000L
        const val MILLIS_PER_MINUTE = 60_000L
        const val SUMMARY_APPS = 3
    }
}

/** Whether the usage monitor is running in this process, for the Reliability check (P9.5). */
object MonitorStatus {
    @Volatile
    var running: Boolean = false
}

private fun List<Rule>.watches(packageName: String): Boolean =
    any { (it.trigger as? Trigger.AppLimit)?.packages?.contains(packageName) == true }
