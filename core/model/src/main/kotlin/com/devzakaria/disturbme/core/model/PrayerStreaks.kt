package com.devzakaria.disturbme.core.model

import java.time.LocalDate

/**
 * P4.12: streaks from the private prayer log. A day counts only when all five prayers have the required answer.
 * Today counts once it is complete; until then the streak runs up to yesterday, so it never "breaks" mid-day.
 */
object PrayerStreaks {
    /** Days in a row with all five prayers on time. */
    fun onTime(checkIns: List<PrayerCheckIn>, today: LocalDate): Int =
        streak(checkIns, today, setOf(PrayerStatus.ON_TIME))

    /** Days in a row with all five prayers prayed (on time or late). */
    fun prayed(checkIns: List<PrayerCheckIn>, today: LocalDate): Int =
        streak(checkIns, today, setOf(PrayerStatus.ON_TIME, PrayerStatus.LATE))

    private fun streak(checkIns: List<PrayerCheckIn>, today: LocalDate, counts: Set<PrayerStatus>): Int {
        val byDay = checkIns.groupBy { it.date }
        fun complete(day: LocalDate) =
            byDay[day].orEmpty().filter { it.status in counts }.map { it.waqt }.toSet().size == Waqt.entries.size
        var day = if (complete(today)) today else today.minusDays(1)
        var count = 0
        while (complete(day)) {
            count++
            day = day.minusDays(1)
        }
        return count
    }
}
