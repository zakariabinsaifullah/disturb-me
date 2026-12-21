package com.devzakaria.disturbme.core.data.repository

import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.time.DmClock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Prayer answers in a date range. Prayers with no answer are not counted here. */
data class PrayerSummary(val onTime: Int, val late: Int, val missed: Int) {
    val answered: Int get() = onTime + late + missed

    /** Share prayed on time among answered prayers, 0..1. */
    val onTimeRate: Float get() = if (answered == 0) 0f else onTime.toFloat() / answered
}

data class DayUsage(val date: LocalDate, val usedMillis: Long)

/** One limited app's time today, this week and the week before (P8.14). */
data class AppWeek(val packageName: String, val todayMillis: Long, val weekMillis: Long, val previousWeekMillis: Long)

/** The numbers the Insights tab shows (P8.14–P8.17). */
data class WeekStats(
    val days: List<DayUsage>,
    val previousWeekMillis: Long,
    val prayers: PrayerSummary,
    val emergencyUses: Int,
    val apps: List<AppWeek> = emptyList(),
    val emergencyReasons: Map<EmergencyReason, Int> = emptyMap(),
) {
    val totalMillis: Long get() = days.sumOf { it.usedMillis }

    /** True once there is a week before this one to compare with. */
    val hasPreviousWeek: Boolean get() = previousWeekMillis > 0

    /**
     * P8.15, an honest estimate: how much less time went to limited apps than the week before. Null until there is
     * a previous week; zero when this week was heavier.
     */
    val timeSavedMillis: Long? get() = if (hasPreviousWeek) {
        (previousWeekMillis - totalMillis).coerceAtLeast(
            0,
        )
    } else {
        null
    }

    /** Change against last week, e.g. -0.22 for 22% less; null without a previous week. */
    val changeVsLastWeek: Float? get() = if (hasPreviousWeek) {
        (totalMillis - previousWeekMillis).toFloat() /
            previousWeekMillis
    } else {
        null
    }
}

interface StatsRepository {
    /** The 7 days ending on [lastDay] (inclusive), compared with the 7 days before. */
    fun observeWeek(lastDay: LocalDate): Flow<WeekStats>
}

internal class DefaultStatsRepository @Inject constructor(
    private val usage: UsageRepository,
    private val prayers: PrayerLogRepository,
    private val activity: ActivityRepository,
    private val clock: DmClock,
) : StatsRepository {
    override fun observeWeek(lastDay: LocalDate): Flow<WeekStats> {
        val first = lastDay.minusDays(DAYS - 1)
        val previousFirst = first.minusDays(DAYS)
        val zone = clock.zone()
        return combine(
            usage.observeDailyUsage(previousFirst, lastDay),
            prayers.observeCheckIns(first, lastDay),
            activity.observeEmergencies(
                first.atStartOfDay(zone).toInstant(),
                lastDay.plusDays(1).atStartOfDay(zone).toInstant(),
            ),
        ) { daily, checkIns, emergencies ->
            val byDay = daily.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.usedMillis } }
            val apps = daily.groupBy { it.packageName }.map { (pkg, list) ->
                AppWeek(
                    packageName = pkg,
                    todayMillis = list.filter { it.date == lastDay }.sumOf { it.usedMillis },
                    weekMillis = list.filter { !it.date.isBefore(first) }.sumOf { it.usedMillis },
                    previousWeekMillis = list.filter { it.date.isBefore(first) }.sumOf { it.usedMillis },
                )
            }.filter { it.weekMillis > 0 }.sortedByDescending { it.weekMillis }
            WeekStats(
                days = (0 until DAYS).map { first.plusDays(it) }.map { DayUsage(it, byDay[it] ?: 0) },
                previousWeekMillis = byDay.filterKeys { it.isBefore(first) }.values.sum(),
                prayers = PrayerSummary(
                    onTime = checkIns.count { it.status == PrayerStatus.ON_TIME },
                    late = checkIns.count { it.status == PrayerStatus.LATE },
                    missed = checkIns.count { it.status == PrayerStatus.MISSED },
                ),
                emergencyUses = emergencies.size,
                apps = apps,
                emergencyReasons = emergencies.groupingBy { it.reason }.eachCount(),
            )
        }
    }

    private companion object {
        const val DAYS = 7L
    }
}
