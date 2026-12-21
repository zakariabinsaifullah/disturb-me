package com.devzakaria.disturbme.feature.insights

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.data.repository.AppWeek
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.data.repository.StatsRepository
import com.devzakaria.disturbme.core.data.repository.WeekStats
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.PrayerStreaks
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** One limited app on the Insights tab. */
data class AppStatRow(val label: String, val icon: ImageBitmap?, val stats: AppWeek)

data class InsightsUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val week: WeekStats? = null,
    val apps: List<AppStatRow> = emptyList(),
    /** Days in a row with all five prayers on time. */
    val streak: Int = 0,
    val month: YearMonth = YearMonth.from(LocalDate.ofEpochDay(0)),
    val monthLog: Map<LocalDate, Map<Waqt, PrayerStatus>> = emptyMap(),
    val digits: DigitPreference = DigitPreference.AUTO,
) {
    val canGoToNextMonth: Boolean get() = month.isBefore(YearMonth.from(today))
}

/** P8.14–P8.17: this week's numbers, the prayer calendar and Emergency uses, all from the local database. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    stats: StatsRepository,
    prayerLog: PrayerLogRepository,
    settings: SettingsRepository,
    private val apps: InstalledApps,
    private val clock: DmClock,
) : ViewModel() {
    private val today = clock.zonedNow().toLocalDate()
    private val month = MutableStateFlow(YearMonth.from(today))
    private val icons = mutableMapOf<String, ImageBitmap?>()

    private val monthLog = month.flatMapLatest { m ->
        prayerLog.observeCheckIns(m.atDay(1), m.atEndOfMonth()).map { list ->
            m to list.groupBy { it.date }.mapValues { (_, day) -> day.associate { it.waqt to it.status } }
        }
    }

    private val streak = prayerLog.observeCheckIns(today.minusDays(STREAK_WINDOW_DAYS), today)
        .map { PrayerStreaks.onTime(it, today) }

    val state: StateFlow<InsightsUiState> = combine(
        stats.observeWeek(today),
        streak,
        monthLog,
        settings.settings,
    ) { week, streakDays, (m, log), s ->
        InsightsUiState(
            loading = false,
            today = today,
            week = week,
            apps = week.apps.map {
                AppStatRow(apps.label(it.packageName) ?: it.packageName, iconFor(it.packageName), it)
            },
            streak = streakDays,
            month = m,
            monthLog = log,
            digits = s.digits,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), InsightsUiState())

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { if (it.isBefore(YearMonth.from(today))) it.plusMonths(1) else it }

    private fun iconFor(pkg: String): ImageBitmap? = icons.getOrPut(pkg) {
        runCatching { apps.icon(pkg)?.toBitmap(ICON_PX, ICON_PX)?.asImageBitmap() }.getOrNull()
    }

    private companion object {
        const val STOP_MS = 5_000L
        const val ICON_PX = 96
        const val STREAK_WINDOW_DAYS = 120L
    }
}
