package com.devzakaria.disturbme.feature.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.EditGate
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.cover.CoverController
import com.devzakaria.disturbme.engine.rules.RuleActivity
import com.devzakaria.disturbme.engine.rules.RuleEngine
import com.devzakaria.disturbme.feature.rules.editor.RecentlyDeleted
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * One rule on the Rules tab. [active]: protecting right now, so loosening it is guarded (P7.9).
 * [nextAt]: when its next scheduled disturb fires (prayer and focus rules; app limits fire on use).
 */
data class RuleRow(val rule: Rule, val active: Boolean, val appLabels: List<String>, val nextAt: Instant? = null)

enum class GuardAction { TURN_OFF, EDIT }

/** The "are you sure" step before turning off or changing a rule. [gate] counts down once a second. */
data class GuardState(val row: RuleRow, val action: GuardAction, val gate: EditGate, val warn: Boolean)

data class RulesUiState(
    val loading: Boolean = true,
    val rows: List<RuleRow> = emptyList(),
    val use24Hour: Boolean = false,
    val digits: DigitPreference = DigitPreference.AUTO,
    val guard: GuardState? = null,
    /** The rule to open in the editor (consumed by the screen). */
    val openEditor: Long? = null,
    /** Just deleted from the editor: offer Undo. */
    val deleted: Rule? = null,
)

private data class GuardRequest(val ruleId: Long, val action: GuardAction, val startedElapsed: Long)

/** Lists the user's rules and applies Easy/Normal strictness to turning them off and changing them. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RulesViewModel @Inject constructor(
    private val rules: RuleRepository,
    schedule: ScheduleRepository,
    settings: SettingsRepository,
    cover: CoverController,
    private val apps: InstalledApps,
    private val engine: RuleEngine,
    private val clock: DmClock,
    private val recentlyDeleted: RecentlyDeleted,
) : ViewModel() {
    private val guardRequest = MutableStateFlow<GuardRequest?>(null)
    private val editingId = MutableStateFlow<Long?>(null)
    private val labels = mutableMapOf<String, String>()

    /** Every second while a guard countdown is open; otherwise every 30 s (enough for "On now" and "Next"). */
    private val ticker = guardRequest.flatMapLatest { guard ->
        val period = if (guard != null) TICK_MS else IDLE_TICK_MS
        flow {
            while (true) {
                emit(Unit)
                delay(period)
            }
        }
    }

    private val rows = combine(
        rules.observeRules(),
        schedule.observeAll(),
        settings.pauses,
        cover.ui.map { it?.ruleId },
        ticker,
    ) { all, alarms, pauses, coveringId, _ ->
        val now = clock.zonedNow()
        all.map { rule ->
            val next = alarms.asSequence()
                .map { it.disturb }
                .filter { it.ruleId == rule.id && !it.at.isBefore(now.toInstant()) }
                .minOfOrNull { it.at }
            val active = RuleActivity.isActive(rule, now, engine.isActive(rule, now, pauses), coveringId, next)
            RuleRow(rule, active, labelsFor(rule), next)
        }
    }

    val state: StateFlow<RulesUiState> = combine(
        rows,
        settings.settings,
        guardRequest,
        editingId,
        recentlyDeleted.rule,
    ) { rows, s, guard, editing, deleted ->
        RulesUiState(
            loading = false,
            rows = rows,
            use24Hour = s.use24HourClock,
            digits = s.digits,
            guard = guard?.let { g -> rows.find { it.rule.id == g.ruleId }?.let { guardState(it, g) } },
            openEditor = editing,
            deleted = deleted,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), RulesUiState())

    /** Turning on is always instant; turning off goes through the rule's strictness. */
    fun setEnabled(row: RuleRow, on: Boolean) {
        if (on) {
            viewModelScope.launch { rules.setEnabled(row.rule.id, true) }
            return
        }
        val gate = StrictnessPolicy.editGate(row.rule.strictness, row.active)
        if (gate == EditGate.Allowed && !StrictnessPolicy.warnsBeforeStopping(row.rule.strictness)) {
            viewModelScope.launch { rules.setEnabled(row.rule.id, false) }
        } else {
            guardRequest.value = GuardRequest(row.rule.id, GuardAction.TURN_OFF, clock.elapsedRealtimeMillis())
        }
    }

    fun openSettings(row: RuleRow) {
        if (StrictnessPolicy.editGate(row.rule.strictness, row.active) == EditGate.Allowed) {
            editingId.value = row.rule.id
        } else {
            guardRequest.value = GuardRequest(row.rule.id, GuardAction.EDIT, clock.elapsedRealtimeMillis())
        }
    }

    /** The guard's confirm button: only works once the wait is over. */
    fun confirmGuard() {
        val guard = state.value.guard ?: return
        if (guard.gate != EditGate.Allowed) return
        guardRequest.value = null
        when (guard.action) {
            GuardAction.TURN_OFF -> viewModelScope.launch { rules.setEnabled(guard.row.rule.id, false) }
            GuardAction.EDIT -> editingId.value = guard.row.rule.id
        }
    }

    fun dismissGuard() = guardRequest.update { null }

    fun editorOpened() = editingId.update { null }

    /** Brings back the rule deleted in the editor, with its id, steps and history links. */
    fun undoDelete() {
        val rule = recentlyDeleted.take() ?: return
        viewModelScope.launch { rules.save(rule) }
    }

    fun deletedShown() {
        recentlyDeleted.take()
    }

    private fun guardState(row: RuleRow, g: GuardRequest): GuardState {
        val waited = (clock.elapsedRealtimeMillis() - g.startedElapsed) / MILLIS_PER_SECOND
        return GuardState(
            row = row,
            action = g.action,
            gate = StrictnessPolicy.editGate(row.rule.strictness, row.active, waited),
            warn = g.action == GuardAction.TURN_OFF && StrictnessPolicy.warnsBeforeStopping(row.rule.strictness),
        )
    }

    private fun labelsFor(rule: Rule): List<String> {
        val packages = when (val t = rule.trigger) {
            is Trigger.AppLimit -> t.packages
            is Trigger.Schedule -> t.blockedPackages
            is Trigger.Prayer -> emptyList()
        }
        return packages.mapNotNull { pkg -> labels[pkg] ?: apps.label(pkg)?.also { labels[pkg] = it } }
    }

    private companion object {
        const val TICK_MS = 1_000L
        const val IDLE_TICK_MS = 30_000L
        const val STOP_MS = 5_000L
        const val MILLIS_PER_SECOND = 1_000L
    }
}
