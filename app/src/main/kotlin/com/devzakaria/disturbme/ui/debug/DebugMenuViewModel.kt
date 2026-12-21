package com.devzakaria.disturbme.ui.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.data.debug.DebugSeeder
import com.devzakaria.disturbme.core.data.repository.ActivityRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduledAlarm
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.prayer.PrayerTimesRepository
import com.devzakaria.disturbme.engine.rules.DisturbPerformer
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import com.devzakaria.disturbme.engine.scheduler.ScheduleSync
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DebugMenuState(
    val rules: List<Rule> = emptyList(),
    val logEntries: Int = 0,
    val busy: Boolean = false,
    val scheduled: List<ScheduledAlarm> = emptyList(),
)

@HiltViewModel
class DebugMenuViewModel @Inject constructor(
    private val ruleRepository: RuleRepository,
    activityRepository: ActivityRepository,
    scheduleRepository: ScheduleRepository,
    private val seeder: DebugSeeder,
    private val sync: ScheduleSync,
    private val performer: DisturbPerformer,
    private val prayerTimes: PrayerTimesRepository,
    private val settings: SettingsRepository,
    private val clock: DmClock,
    private val cover: CoverController,
) : ViewModel() {
    private val busy = MutableStateFlow(false)

    val state: StateFlow<DebugMenuState> = combine(
        ruleRepository.observeRules(),
        activityRepository.observeLogCount(),
        busy,
        scheduleRepository.observeAll(),
    ) { rules, logs, isBusy, scheduled -> DebugMenuState(rules, logs, isBusy, scheduled) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DebugMenuState())

    fun seed() = run { seeder.seed() }

    fun clear() = run { seeder.clearAll() }

    fun resync() = run { sync.resync() }

    /** A quick app-limit test: YouTube + Chrome share 2 minutes, a warning at 1 minute left, then a 1-minute cover. */
    fun addTestLimit() = run {
        ruleRepository.save(
            Rule(
                name = "Test limit (YouTube + Chrome)",
                trigger = Trigger.AppLimit(
                    packages = listOf("com.google.android.youtube", "com.android.chrome"),
                    continuousLimitMinutes = 2,
                    cooldownMinutes = 1,
                    warningMinutes = listOf(1),
                ),
                steps = listOf(DisturbStep(DisturbType.NOTIFICATION), DisturbStep(DisturbType.COVER_SCREEN)),
                strictness = Strictness.EASY,
            ),
        )
    }

    /**
     * Shows the rule's strongest disturb right now, skipping days, hours and pauses (that's the point of a test).
     * Prayer rules use the current (or next) prayer so the cover shows its real title and sky.
     */
    fun fireNow(rule: Rule) = run {
        val type = rule.steps.map { it.type }.maxBy { it.ordinal }
        val today = clock.zonedNow().toLocalDate()
        val key = if (rule.trigger is Trigger.Prayer) {
            val day = prayerTimes.dayAt(clock.now(), settings.current().prayer)
            OccurrenceKey.prayer(today, day?.moment?.current ?: day?.moment?.next ?: Waqt.ASR)
        } else {
            OccurrenceKey.schedule(today)
        }
        val disturb = PlannedDisturb(rule.id, type, clock.now(), key, triggerAt = clock.now())
        // Covers run for 1 minute here, so the end (check-in) can be tested without waiting.
        if (type == DisturbType.COVER_SCREEN &&
            cover.start(rule.copy(cover = rule.cover.copy(durationMinutes = 1)), disturb)
        ) {
            return@run
        }
        performer.perform(disturb)
    }

    private fun run(block: suspend () -> Unit) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            try {
                block()
            } finally {
                busy.value = false
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
