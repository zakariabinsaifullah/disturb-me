package com.devzakaria.disturbme.feature.home

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.common.apps.LiveUsage
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.data.repository.UsageRepository
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EditGate
import com.devzakaria.disturbme.core.model.PermissionRequirements
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.PrayerStreaks
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.StrictnessPolicy
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.prayer.PrayerClock
import com.devzakaria.disturbme.engine.prayer.PrayerDay
import com.devzakaria.disturbme.engine.prayer.PrayerTimesRepository
import com.devzakaria.disturbme.engine.rules.RuleActivity
import com.devzakaria.disturbme.engine.rules.RuleEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One app on the "Today's usage" card. [limitMinutes] is the daily limit, or the continuous one if no daily. */
data class AppUsageRow(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val usedMillis: Long,
    val limitMinutes: Int?,
)

data class NextDisturb(val type: DisturbType, val at: Instant, val ruleName: String, val strictness: Strictness)

data class HomeUiState(
    val loading: Boolean = true,
    /** Replaced on first load (LocalDate.EPOCH would need API 34). */
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val missingPermissions: List<AppPermission> = emptyList(),
    val day: PrayerDay? = null,
    /** Start of the stretch the countdown ring measures (the previous prayer, or sunrise). */
    val countdownStart: Instant? = null,
    val statuses: Map<Waqt, PrayerStatus> = emptyMap(),
    val nextDisturb: NextDisturb? = null,
    val use24Hour: Boolean = false,
    val digits: DigitPreference = DigitPreference.AUTO,
    val usage: List<AppUsageRow> = emptyList(),
    val hasRules: Boolean = true,
    /** "Pause all" is on until this moment. */
    val pausedUntil: Instant? = null,
    /** The strictness pause before "Pause all" (P8.5); null when not asking. */
    val pauseGuard: PauseGuard? = null,
    /** Days in a row with all five prayers on time (for the one-time review prompt). */
    val onTimeStreak: Int = 0,
)

/** "Pause all" follows the strictest rule that is on right now: Easy pauses at once, Normal waits 60 s. */
data class PauseGuard(val gate: EditGate, val warn: Boolean)

private data class PauseRequest(val strictness: Strictness, val anyActive: Boolean, val startedElapsed: Long)

/** Today at a glance (P8.1–P8.4 early: the prayer parts are real; app usage waits for Phase 6). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val rules: RuleRepository,
    private val settings: SettingsRepository,
    prayerTimes: PrayerTimesRepository,
    private val schedule: ScheduleRepository,
    private val prayerLog: PrayerLogRepository,
    private val checker: PermissionChecker,
    private val clock: DmClock,
    private val apps: InstalledApps,
    usageRepository: UsageRepository,
    liveUsage: LiveUsage,
    private val engine: RuleEngine,
) : ViewModel() {
    private val pauseRequest = MutableStateFlow<PauseRequest?>(null)
    private val ticker = flow {
        while (true) {
            emit(Unit)
            delay(TICK_MS)
        }
    }

    /** Ticks only while the "Pause all" guard is open; otherwise Home does no once-a-second work. */
    private val pauseGuard = pauseRequest.flatMapLatest { request ->
        if (request == null) flowOf(null) else ticker.map { guardFor(request) }
    }

    private val icons = mutableMapOf<String, ImageBitmap?>()
    private val labels = mutableMapOf<String, String?>()

    /** Today's date, updated on the minute so Home moves to the new day after midnight. */
    private val dates = flow {
        while (true) {
            emit(clock.zonedNow().toLocalDate())
            delay(MINUTE_MS)
        }
    }.distinctUntilChanged()

    private val streak = dates.flatMapLatest { date ->
        prayerLog.observeCheckIns(date.minusDays(STREAK_WINDOW_DAYS), date).map { PrayerStreaks.onTime(it, date) }
    }

    private val granted = MutableStateFlow(checker.granted())
    private val today get() = clock.zonedNow().toLocalDate()

    /** Today's minutes per app: the monitor's live count, or the saved log when the monitor isn't running. */
    private val todayUsage = dates.flatMapLatest { date ->
        combine(usageRepository.observeDailyUsage(date, date), liveUsage.today) { saved, live -> saved to live }
    }.map { (saved, live) ->
        val savedMap = saved.associate { it.packageName to it.usedMillis }
        (savedMap.keys + live.keys).associateWith { maxOf(savedMap[it] ?: 0L, live[it] ?: 0L) }
    }

    private val usageRows = combine(rules.observeRules(), todayUsage) { all, used ->
        all.filter { it.enabled }.mapNotNull { it.trigger as? Trigger.AppLimit }
            .flatMap { t -> t.packages.map { it to (t.dailyLimitMinutes ?: t.continuousLimitMinutes) } }
            .distinctBy { it.first }
            .mapNotNull { (pkg, limit) ->
                labelFor(pkg)?.let { label -> AppUsageRow(pkg, label, iconFor(pkg), used[pkg] ?: 0L, limit) }
            }
            .sortedByDescending { it.usedMillis }
    }.distinctUntilChanged().flowOn(Dispatchers.Default) // PackageManager lookups stay off the main thread

    val state: StateFlow<HomeUiState> = combine(
        combine(rules.observeRules(), granted) { r, g -> r to PermissionRequirements.missingForRules(r, g) },
        prayerTimes.observeDay(),
        dates.flatMapLatest { date -> prayerLog.observeCheckIns(date, date) },
        schedule.observeNext(clock.now()),
        combine(settings.settings, usageRows, pauseGuard, streak) { s, u, g, k -> Extras(s, u, g, k) },
    ) { (allRules, missing), day, checkIns, next, (s, usage, guard, streakDays) ->
        val nextRule = next?.let { n -> allRules.firstOrNull { it.id == n.disturb.ruleId } }
        HomeUiState(
            loading = false,
            today = clock.zonedNow().toLocalDate(),
            missingPermissions = missing,
            day = day,
            countdownStart = day?.let { d ->
                val current = d.moment.current
                when {
                    current == null -> d.today.sunrise

                    // After midnight, Isha started yesterday (about a day before today's Isha).
                    current == Waqt.ISHA && d.now < d.today.fajr -> d.today.isha.minus(Duration.ofDays(1))

                    else -> d.today[current]
                }
            },
            statuses = day?.let { PrayerClock.statuses(it.now, it.today, it.tomorrow, checkIns) }.orEmpty(),
            nextDisturb = if (next != null && nextRule != null && next.disturb.at.isAfter(clock.now())) {
                NextDisturb(next.disturb.type, next.disturb.at, nextRule.name, nextRule.strictness)
            } else {
                null
            },
            use24Hour = s.use24HourClock,
            digits = s.digits,
            usage = usage,
            hasRules = allRules.isNotEmpty(),
            pausedUntil = s.pauseAllUntil?.takeIf { it.isAfter(clock.now()) },
            pauseGuard = guard,
            onTimeStreak = streakDays,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), HomeUiState())

    private fun labelFor(pkg: String): String? = synchronized(labels) { labels.getOrPut(pkg) { apps.label(pkg) } }

    private fun iconFor(pkg: String): ImageBitmap? = synchronized(icons) {
        icons.getOrPut(pkg) { apps.icon(pkg)?.toBitmap(ICON_PX, ICON_PX)?.asImageBitmap() }
    }

    /** Called when Home comes back on screen (the user may have changed something in Settings). */
    fun refresh() {
        granted.value = checker.granted()
    }

    /** "Pause all for 1 hour": instant when nothing strict is on now, otherwise through the guard. */
    fun requestPauseAll() {
        viewModelScope.launch {
            val now = clock.zonedNow()
            val pauses = settings.pauses.first()
            val alarms = schedule.all()
            val active = rules.getEnabledRules().filter { rule ->
                val next = alarms.map { it.disturb }.filter { it.ruleId == rule.id && !it.at.isBefore(now.toInstant()) }
                    .minOfOrNull { it.at }
                RuleActivity.isActive(rule, now, engine.isActive(rule, now, pauses), null, next)
            }
            val strictest = active.maxOfOrNull { it.strictness } ?: Strictness.EASY
            val request = PauseRequest(strictest, active.isNotEmpty(), clock.elapsedRealtimeMillis())
            val guard = guardFor(request)
            if (guard.gate == EditGate.Allowed && !guard.warn) pauseAll() else pauseRequest.value = request
        }
    }

    fun confirmPause() {
        val request = pauseRequest.value ?: return
        if (guardFor(request).gate != EditGate.Allowed) return
        pauseRequest.value = null
        pauseAll()
    }

    fun dismissPause() {
        pauseRequest.value = null
    }

    fun resume() {
        viewModelScope.launch { settings.pauseAll(null) }
    }

    private fun pauseAll() {
        viewModelScope.launch { settings.pauseAll(clock.now().plus(Duration.ofHours(1))) }
    }

    private fun guardFor(r: PauseRequest): PauseGuard {
        val waited = (clock.elapsedRealtimeMillis() - r.startedElapsed) / MILLIS_PER_SECOND
        return PauseGuard(
            gate = StrictnessPolicy.editGate(r.strictness, r.anyActive, waited),
            warn = r.anyActive && StrictnessPolicy.warnsBeforeStopping(r.strictness),
        )
    }

    fun checkIn(waqt: Waqt, status: PrayerStatus) {
        viewModelScope.launch { prayerLog.checkIn(today, waqt, status) }
    }

    fun clearCheckIn(waqt: Waqt) {
        viewModelScope.launch { prayerLog.clear(today, waqt) }
    }

    private companion object {
        const val STOP_MS = 5_000L
        const val ICON_PX = 96
        const val TICK_MS = 1_000L
        const val MINUTE_MS = 60_000L
        const val STREAK_WINDOW_DAYS = 30L
        const val MILLIS_PER_SECOND = 1_000L
    }
}

private data class Extras(
    val settings: com.devzakaria.disturbme.core.model.UserSettings,
    val usage: List<AppUsageRow>,
    val guard: PauseGuard?,
    val streak: Int,
)
