package com.devzakaria.disturbme.engine.disturb.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.AlarmConfig
import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.kind
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.Snoozer
import com.devzakaria.disturbme.engine.rules.DisturbLogger
import com.devzakaria.disturbme.engine.rules.DisturbScheduler
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs the one ringing Alarm (P12.1): plays the sound, keeps the app alive through [AlarmService], opens the Alarm
 * screen (over the lock screen through a full-screen intent, or straight away when the app may draw over others),
 * goes quiet during calls, and stops by itself after [AlarmConfig.RING_MINUTES].
 *
 * Stopping counts as a response and ends the escalation; snoozing and ringing out do not, so a rule set to
 * "Alarm, then Cover" still covers the screen if the alarm was ignored. Doesn't use DisturbDispatcher, which
 * depends on the performer that depends on this (the same as CoverController).
 */
@Singleton
class AlarmController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val player: AlarmPlayer,
    private val snoozer: Snoozer,
    private val settings: SettingsRepository,
    private val logger: DisturbLogger,
    private val scheduler: DisturbScheduler,
    private val clock: DmClock,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val _ui = MutableStateFlow<AlarmUiState?>(null)

    /** The ringing alarm; null when quiet. Drives AlarmActivity and AlarmService's notification. */
    val ui: StateFlow<AlarmUiState?> = _ui.asStateFlow()

    private var ringing: Ringing? = null
    private var ticker: Job? = null

    val actions = AlarmActions(onStop = { scope.launch { stop() } }, onSnooze = { scope.launch { snooze() } })

    /**
     * Rings [rule]'s alarm. A newer alarm replaces a ringing one (the older one counts as ignored).
     * Returns false when it can't ring (the service was refused): the caller shows a notification instead.
     */
    suspend fun start(rule: Rule, disturb: PlannedDisturb, preview: Boolean = false): Boolean =
        withContext(Dispatchers.Main) {
            end()
            val state = AlarmUiState(
                ruleId = rule.id,
                ruleName = rule.name,
                kind = rule.trigger.kind,
                waqt = OccurrenceKey.waqt(disturb.occurrenceKey),
                stopHoldSeconds = StrictnessPolicy.alarmStopHoldSeconds(rule.strictness),
                snoozesLeft = if (preview) 0 else snoozer.snoozesLeft(rule, disturb.occurrenceKey),
                snoozeMinutes = StrictnessPolicy.SNOOZE_MINUTES,
                use24Hour = settings.settings.first().use24HourClock,
                preview = preview,
            )
            // State first: the service builds its notification from it.
            ringing = Ringing(rule, disturb, preview, clock.elapsedRealtimeMillis())
            _ui.value = state
            if (!startService()) {
                end()
                return@withContext false
            }
            player.start(rule.alarm)
            showScreen()
            ticker = scope.launch(Dispatchers.Main) {
                while (isActive) {
                    delay(TICK_MS)
                    tick()
                }
            }
            true
        }

    /** Stop: the user is up. Ends the escalation and logs it. */
    suspend fun stop() = withContext(Dispatchers.Main) {
        val r = ringing ?: return@withContext
        end()
        if (!r.preview) {
            scheduler.cancelEscalation(r.rule.id, r.disturb.occurrenceKey)
            logger.log(
                DisturbLogEntry(
                    r.rule.id,
                    clock.now(),
                    r.disturb.type,
                    DisturbOutcome.DISMISSED,
                    r.disturb.occurrenceKey,
                ),
            )
        }
    }

    /** Snooze: rings again in 5 minutes if the strictness allows; otherwise keeps ringing. */
    suspend fun snooze() = withContext(Dispatchers.Main) {
        val r = ringing ?: return@withContext
        if (r.preview) return@withContext end()
        if (snoozer.snooze(r.rule, r.disturb)) end()
    }

    private fun tick() {
        val r = ringing ?: return
        val rang = clock.elapsedRealtimeMillis() - r.startElapsed
        val limit = if (r.preview) PREVIEW_MS else AlarmConfig.RING_MINUTES * MINUTE_MS
        if (rang >= limit) {
            // Rang out: nobody stopped it. Leave the escalation running.
            end()
            return
        }
        player.setMuted(player.inCall(), r.rule.alarm)
        player.onTick(rang, r.rule.alarm)
    }

    private fun end() {
        ticker?.cancel()
        ticker = null
        player.stop()
        ringing = null
        _ui.value = null
        context.stopService(Intent(context, AlarmService::class.java))
    }

    private fun startService(): Boolean = try {
        ContextCompat.startForegroundService(context, Intent(context, AlarmService::class.java))
        true
    } catch (_: IllegalStateException) {
        // ForegroundServiceStartNotAllowedException (Android 12+) is an IllegalStateException.
        false
    }

    /**
     * Unlocked phone with "Display over other apps": open the Alarm screen now. Otherwise the service's
     * full-screen notification does it (lock screen) or shows as a heads-up the user can tap.
     */
    private fun showScreen() {
        val unlocked = !context.getSystemService(KeyguardManager::class.java).isKeyguardLocked &&
            context.getSystemService(PowerManager::class.java).isInteractive
        if (unlocked && Settings.canDrawOverlays(context)) {
            runCatching { context.startActivity(AlarmActivity.intent(context)) }
        }
    }

    private data class Ringing(
        val rule: Rule,
        val disturb: PlannedDisturb,
        val preview: Boolean,
        val startElapsed: Long,
    )

    private companion object {
        const val TICK_MS = 1_000L
        const val MINUTE_MS = 60_000L
        const val PREVIEW_MS = 15_000L
    }
}
