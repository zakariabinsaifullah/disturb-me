package com.devzakaria.disturbme.feature.rules.editor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.AppPresets
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.disturb.DisturbPreview
import com.devzakaria.disturbme.feature.rules.RuleEditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** An app in the picker. Icons load lazily per row ([RuleEditorViewModel.iconFor]). */
data class AppChoice(val packageName: String, val label: String)

enum class EditorMessage { TEST_NEEDS_OVERLAY }

data class EditorUiState(
    /** Null while loading. */
    val draft: RuleDraft? = null,
    /** The create flow's step (0–3). Editing shows every section at once. */
    val step: Int = 0,
    val popular: List<AppChoice> = emptyList(),
    val apps: List<AppChoice> = emptyList(),
    val use24Hour: Boolean = false,
    val digits: DigitPreference = DigitPreference.AUTO,
    val pausedUntil: Instant? = null,
    val message: EditorMessage? = null,
    /** Set when the screen should close (saved, duplicated, deleted). */
    val done: Boolean = false,
    /** Opened without a kind (Home's "Create a rule"): ask what the rule should do first. */
    val choosingKind: Boolean = false,
    /** The draft as it was when the screen opened, to tell whether leaving would lose changes. */
    val initial: RuleDraft? = null,
    /** The user tried to continue with something missing: now say what (not before they've had a chance). */
    val showProblems: Boolean = false,
) {
    val hasChanges: Boolean get() = draft != null && draft != initial

    val isNew: Boolean get() = draft?.isNew != false

    /** Problems that block leaving the current create step. */
    val stepProblems: List<DraftProblem>
        get() = draft?.problems.orEmpty().filter { it in STEP_PROBLEMS[step] }

    fun label(pkg: String): String = (apps + popular).firstOrNull { it.packageName == pkg }?.label ?: pkg

    companion object {
        const val STEPS = 4
        private val STEP_PROBLEMS = listOf(
            setOf(DraftProblem.NO_PRAYERS, DraftProblem.NO_APPS, DraftProblem.NO_LIMIT),
            setOf(DraftProblem.NO_DISTURB),
            emptySet(),
            setOf(DraftProblem.NO_DAYS, DraftProblem.NO_NAME),
        )
    }
}

/** P8.10 create flow and P8.11 edit screen for one rule. */
@HiltViewModel
class RuleEditorViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val rules: RuleRepository,
    private val settings: SettingsRepository,
    private val apps: InstalledApps,
    private val preview: DisturbPreview,
    private val recentlyDeleted: RecentlyDeleted,
    private val clock: DmClock,
) : ViewModel() {
    private val route = savedState.toRoute<RuleEditorRoute>()
    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val s = settings.current()
            val existing = route.ruleId.takeIf { it != 0L }?.let { rules.getRule(it) }
            val draft = existing?.let(RuleDraft::from)
                ?: route.kind.takeIf {
                    it.isNotEmpty()
                }?.let { RuleDraft.new(TriggerKind.valueOf(it), route.defaultName) }
            _state.update {
                it.copy(
                    draft = draft,
                    initial = draft,
                    choosingKind = draft == null,
                    use24Hour = s.use24HourClock,
                    digits = s.digits,
                    pausedUntil = existing?.pausedUntil,
                )
            }
            loadApps()
        }
    }

    fun chooseKind(kind: TriggerKind, defaultName: String) = _state.update {
        val draft = RuleDraft.new(kind, defaultName)
        it.copy(draft = draft, initial = draft, choosingKind = false, step = 0)
    }

    fun update(transform: (RuleDraft) -> RuleDraft) = _state.update { s -> s.copy(draft = s.draft?.let(transform)) }

    fun next() = _state.update {
        if (it.stepProblems.isEmpty()) {
            it.copy(step = (it.step + 1).coerceAtMost(EditorUiState.STEPS - 1), showProblems = false)
        } else {
            it.copy(showProblems = true)
        }
    }

    /** Back inside the create flow; returns false on the first step (the screen should close). */
    fun back(): Boolean {
        if (_state.value.step == 0) return false
        _state.update { it.copy(step = it.step - 1) }
        return true
    }

    fun save() {
        val draft = _state.value.draft ?: return
        if (!draft.isValid) {
            _state.update { it.copy(showProblems = true) }
            return
        }
        viewModelScope.launch {
            rules.save(draft.toRule())
            _state.update { it.copy(done = true) }
        }
    }

    fun duplicate(copyName: String) {
        val rule = _state.value.draft?.base ?: return
        viewModelScope.launch {
            rules.save(rule.copy(id = 0, name = copyName, enabled = false))
            _state.update { it.copy(done = true) }
        }
    }

    /** Pausing is loosening, so it lives behind the same edit guard as the rest of this screen. */
    fun pauseOneHour() = setPause(clock.now().plus(Duration.ofHours(1)))

    fun resume() = setPause(null)

    fun delete() {
        val rule = _state.value.draft?.base ?: return
        viewModelScope.launch {
            recentlyDeleted.set(rule)
            rules.delete(rule.id)
            _state.update { it.copy(done = true) }
        }
    }

    fun testNow() {
        val id = _state.value.draft?.base?.id ?: return
        viewModelScope.launch {
            val rule = rules.getRule(id) ?: return@launch
            if (!preview.show(rule)) _state.update { it.copy(message = EditorMessage.TEST_NEEDS_OVERLAY) }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun setPause(until: Instant?) {
        val id = _state.value.draft?.base?.id ?: return
        viewModelScope.launch {
            rules.pause(id, until)
            _state.update { it.copy(pausedUntil = until) }
        }
    }

    private suspend fun loadApps() {
        val (popular, all) = withContext(Dispatchers.IO) {
            val presets = AppPresets.all.filter { apps.isInstalled(it.packageName) }
                .map { AppChoice(it.packageName, apps.label(it.packageName) ?: it.name) }
            val presetSet = presets.map { it.packageName }.toSet()
            val rest = apps.launchable()
                .filter { it.packageName !in presetSet }
                .map { AppChoice(it.packageName, it.label) }
            presets to rest
        }
        _state.update { it.copy(popular = popular, apps = all) }
    }

    private val icons = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

    /** One app's icon, decoded off the main thread the first time a row shows it, then cached. */
    suspend fun iconFor(pkg: String): ImageBitmap? =
        icons[pkg] ?: withContext(Dispatchers.IO) { iconOf(pkg) }?.also { icons[pkg] = it }

    private fun iconOf(pkg: String): ImageBitmap? =
        runCatching { apps.icon(pkg)?.toBitmap(ICON_PX, ICON_PX)?.asImageBitmap() }.getOrNull()

    private companion object {
        const val ICON_PX = 96
    }
}
