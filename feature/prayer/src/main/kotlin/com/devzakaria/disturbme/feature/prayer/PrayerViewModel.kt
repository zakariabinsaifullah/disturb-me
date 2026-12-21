package com.devzakaria.disturbme.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.PrayerStreaks
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.prayer.PrayerClock
import com.devzakaria.disturbme.engine.prayer.PrayerDay
import com.devzakaria.disturbme.engine.prayer.PrayerTimesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PrayerRowState(
    val waqt: Waqt,
    val time: Instant,
    val isJumuah: Boolean,
    val status: PrayerStatus,
    /** The steps of the user's enabled prayer rules that apply to this prayer. */
    val disturbs: List<DisturbStep>,
)

data class PrayerUiState(
    val loading: Boolean = true,
    val day: PrayerDay? = null,
    val rows: List<PrayerRowState> = emptyList(),
    val onTimeStreak: Int = 0,
    val prayedStreak: Int = 0,
    val use24Hour: Boolean = false,
    val digits: DigitPreference = DigitPreference.AUTO,
    val pausedUntil: Instant? = null,
)

@HiltViewModel
class PrayerViewModel @Inject constructor(
    prayerTimes: PrayerTimesRepository,
    settings: SettingsRepository,
    rules: RuleRepository,
    private val prayerLog: PrayerLogRepository,
    private val clock: DmClock,
) : ViewModel() {
    private val today get() = clock.zonedNow().toLocalDate()

    val state: StateFlow<PrayerUiState> = combine(
        prayerTimes.observeDay(),
        settings.settings,
        rules.observeRules(),
        prayerLog.observeCheckIns(today.minusDays(STREAK_LOOKBACK_DAYS), today.plusDays(1)),
    ) { day, s, allRules, checkIns ->
        val prayerRules = allRules.filter { it.enabled && it.trigger is Trigger.Prayer }
        val jumuah = prayerRules.any { (it.trigger as Trigger.Prayer).jumuah }
        PrayerUiState(
            loading = false,
            day = day,
            rows = day?.let { d ->
                val statuses = PrayerClock.statuses(d.now, d.today, d.tomorrow, checkIns)
                Waqt.entries.map { waqt ->
                    PrayerRowState(
                        waqt = waqt,
                        time = d.today[waqt],
                        isJumuah = jumuah && waqt == Waqt.DHUHR && d.today.date.dayOfWeek == DayOfWeek.FRIDAY,
                        status = statuses.getValue(waqt),
                        disturbs = prayerRules.flatMap { r ->
                            r.steps.filter { it.waqt == null || it.waqt == waqt }
                        }.distinct(),
                    )
                }
            }.orEmpty(),
            onTimeStreak = PrayerStreaks.onTime(checkIns, today),
            prayedStreak = PrayerStreaks.prayed(checkIns, today),
            use24Hour = s.use24HourClock,
            digits = s.digits,
            pausedUntil = s.prayerPauseUntil?.takeIf { it.isAfter(clock.now()) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), PrayerUiState())

    fun checkIn(waqt: Waqt, status: PrayerStatus) {
        viewModelScope.launch { prayerLog.checkIn(today, waqt, status) }
    }

    fun clearCheckIn(waqt: Waqt) {
        viewModelScope.launch { prayerLog.clear(today, waqt) }
    }

    private companion object {
        const val STOP_MS = 5_000L
        const val STREAK_LOOKBACK_DAYS = 90L
    }
}
