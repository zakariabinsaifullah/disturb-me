package com.devzakaria.disturbme.engine.disturb.cover

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.core.common.apps.ForegroundApps
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.CoverEndAction
import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EmergencyEvent
import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.rules.DisturbLogger
import com.devzakaria.disturbme.engine.rules.DisturbScheduler
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs the one active Cover screen: shows it, counts down on elapsed time, steps aside for calls, Emergency and
 * allowed apps, then ends with the rule's end action. Survives process death through [CoverSessionStore].
 */
@Singleton
class CoverController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val overlay: OverlayHost,
    private val store: CoverSessionStore,
    private val content: CoverContent,
    private val prayerLog: PrayerLogRepository,
    private val activity: ActivityRepository,
    private val logger: DisturbLogger,
    private val scheduler: DisturbScheduler,
    private val foreground: ForegroundApps,
    private val apps: InstalledApps,
    private val clock: DmClock,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val _ui = MutableStateFlow<CoverUiState?>(null)

    /** What the cover shows; null when no cover is active. Also drives CoverActivity on the lock screen. */
    val ui: StateFlow<CoverUiState?> = _ui.asStateFlow()

    private var session: CoverSession? = null
    private var phase = CoverPhase.RUNNING
    private var ticker: Job? = null
    private val audio = context.getSystemService(AudioManager::class.java)

    /**
     * Starts a cover for [rule]. Returns false when it can't be drawn (no overlay permission).
     * A [preview] ("Test this rule now") runs 10 seconds over the whole phone, so it shows even inside this app.
     */
    suspend fun start(rule: Rule, disturb: PlannedDisturb, preview: Boolean = false): Boolean =
        withContext(Dispatchers.Main) {
            if (!overlay.canShow()) return@withContext false
            val (durationMillis, scope) = if (preview) {
                PREVIEW_MS to emptyList()
            } else {
                CoverPlacement.shape(rule, clock.zonedNow())
            }
            val incoming = CoverSession(
                ruleId = rule.id,
                ruleName = rule.name,
                occurrenceKey = disturb.occurrenceKey,
                waqt = OccurrenceKey.waqt(disturb.occurrenceKey),
                startElapsed = clock.elapsedRealtimeMillis(),
                startWall = clock.now(),
                durationMillis = durationMillis,
                message = rule.cover.message,
                look = rule.cover.look,
                strictness = rule.strictness,
                emergencyEnabled = rule.cover.emergencyEnabled,
                emergencyUnlockMinutes = rule.cover.emergencyUnlockMinutes,
                endAction = rule.cover.endAction,
                allowedPackages = rule.cover.allowedPackages,
                scopePackages = scope,
            )
            val current = session
            val chosen = if (current == null || current.awaitingCheckIn) {
                incoming
            } else {
                CoverTiming.pickLaterEnding(current, incoming, clock.elapsedRealtimeMillis(), clock.now())
            }
            activate(chosen)
            true
        }

    /** After the app was killed (service restart, app start): bring back a cover that should still be on. */
    suspend fun restore() = withContext(Dispatchers.Main) {
        if (session != null) return@withContext
        val saved = store.load() ?: return@withContext
        val left = CoverTiming.remainingMillis(saved, clock.elapsedRealtimeMillis(), clock.now())
        if (left > 0 || saved.awaitingCheckIn) activate(saved) else store.clear()
    }

    private fun activate(s: CoverSession) {
        session = s
        phase = if (s.awaitingCheckIn) CoverPhase.CHECK_IN else CoverPhase.RUNNING
        store.save(s)
        ContextCompat.startForegroundService(context, Intent(context, CoverService::class.java))
        ticker?.cancel()
        ticker = scope.launch(Dispatchers.Main) {
            while (isActive) {
                tick()
                delay(TICK_MS)
            }
        }
    }

    private suspend fun tick() {
        val s = session ?: return
        val now = clock.elapsedRealtimeMillis()
        val left = CoverTiming.remainingMillis(s, now, clock.now())
        val timeUp = left == 0L && phase == CoverPhase.RUNNING
        when {
            timeUp && s.endAction == CoverEndAction.CHECK_IN -> {
                phase = CoverPhase.CHECK_IN
                session = s.copy(awaitingCheckIn = true, pausedUntilElapsed = 0).also(store::save)
                session?.let { render(it, now, left) }
            }

            timeUp -> finish(DisturbOutcome.COMPLETED)

            else -> render(s, now, left)
        }
    }

    private fun render(current: CoverSession, now: Long, left: Long) {
        _ui.value = CoverUiState(
            ruleName = current.ruleName,
            waqt = current.waqt,
            remainingMillis = left,
            totalMillis = current.durationMillis,
            look = current.look,
            text = content.textFor(current.message, current.occurrenceKey, current.waqt != null),
            emergencyEnabled = current.emergencyEnabled,
            emergencyUnlockMinutes = current.emergencyUnlockMinutes,
            phase = phase,
            emergencyHoldSeconds = StrictnessPolicy.emergencyHoldSeconds(current.strictness),
            ruleId = current.ruleId,
        )
        // Step aside during a call (ringing, phone or internet call) and while paused; never cover the call screen.
        val stepAside =
            phase == CoverPhase.RUNNING &&
                (
                    CoverTiming.isPaused(current, now) || inCall ||
                        CoverPlacement.shouldStepAside(current, foreground.current.value) { apps.alwaysAllowed() }
                    )
        if (stepAside) {
            overlay.hide()
        } else if (!overlay.isShowing) {
            overlay.show { CoverWindow(this, overlay.systemBarHeightsDp()) }
        }
    }

    val actions = CoverActions(
        onCall = { stepAsideFor(Intent(Intent.ACTION_DIAL)) },
        onSms = { stepAsideFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)) },
        onEmergency = { setPhase(CoverPhase.EMERGENCY_REASONS) },
        onCancelEmergency = { setPhase(CoverPhase.RUNNING) },
        onEmergencyReason = ::emergency,
        onCheckIn = ::checkIn,
    )

    private fun setPhase(p: CoverPhase) {
        phase = p
        _ui.value = _ui.value?.copy(phase = p)
    }

    /** Call and SMS always work: step aside for a short grace period while the user uses them (P5.11). */
    private fun stepAsideFor(intent: Intent) {
        val s = session ?: return
        session = s.copy(pausedUntilElapsed = clock.elapsedRealtimeMillis() + ALLOWED_APP_GRACE_MS).also(store::save)
        overlay.hide()
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Emergency: log why, step aside for the rule's unlock time, then the cover continues (P7.6). */
    private fun emergency(reason: EmergencyReason) {
        val s = session ?: return
        val unlockMs = s.emergencyUnlockMinutes * MILLIS_PER_MINUTE
        session = s.copy(pausedUntilElapsed = clock.elapsedRealtimeMillis() + unlockMs).also(store::save)
        setPhase(CoverPhase.RUNNING)
        overlay.hide()
        if (OccurrenceKey.isPreview(s.occurrenceKey)) return
        scope.launch {
            // Emergency during an escalation: nothing further fires for this occurrence (P7.11).
            scheduler.cancelEscalation(s.ruleId, s.occurrenceKey)
            activity.logEmergency(EmergencyEvent(s.ruleId, clock.now(), reason, s.emergencyUnlockMinutes))
            logger.logCover(s, DisturbOutcome.EMERGENCY, clock.now())
        }
    }

    private fun checkIn(status: PrayerStatus) {
        val s = session ?: return
        scope.launch {
            val date = OccurrenceKey.date(s.occurrenceKey)
            if (s.waqt != null && date != null &&
                status != PrayerStatus.UNMARKED
            ) {
                prayerLog.checkIn(date, s.waqt, status)
            }
            withContext(Dispatchers.Main) { finish(DisturbOutcome.COMPLETED) }
        }
    }

    /** Ends the cover now (timer done, check-in answered). */
    private suspend fun finish(outcome: DisturbOutcome) {
        val s = session ?: return
        session = null
        ticker?.cancel()
        overlay.hide()
        store.clear()
        _ui.value = null
        context.stopService(Intent(context, CoverService::class.java))
        // The cover is the end of this firing: nothing should escalate after it.
        scheduler.cancelEscalation(s.ruleId, s.occurrenceKey)
        logger.logCover(s, outcome, clock.now())
    }

    /** True while the cover is actually on screen (the monitor doesn't count that time as app use). */
    val isCovering: Boolean get() = overlay.isShowing

    /** True when no cover is active or saved (the service can stop). */
    fun isIdle(): Boolean = session == null && store.load() == null

    private val inCall: Boolean get() = audio.mode in IN_CALL_MODES

    private companion object {
        const val TICK_MS = 1_000L
        const val MILLIS_PER_MINUTE = 60_000L
        const val ALLOWED_APP_GRACE_MS = 2 * 60_000L
        const val PREVIEW_MS = 10_000L
        val IN_CALL_MODES =
            setOf(AudioManager.MODE_RINGTONE, AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION)
    }
}

/** The overlay's content: the live cover state, drawn with the app theme. */
@Composable
private fun CoverWindow(controller: CoverController, bars: Pair<Float, Float>) {
    val state by controller.ui.collectAsStateWithLifecycle()
    val s = state ?: return
    DisturbMeTheme(darkTheme = true) {
        CoverScreen(s, controller.actions, minTopInset = bars.first.dp, minBottomInset = bars.second.dp)
    }
}

private suspend fun DisturbLogger.logCover(s: CoverSession, outcome: DisturbOutcome, at: Instant) = log(
    DisturbLogEntry(
        ruleId = s.ruleId,
        at = at,
        type = DisturbType.COVER_SCREEN,
        outcome = outcome,
        occurrenceKey = s.occurrenceKey,
    ),
)
