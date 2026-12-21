package com.devzakaria.disturbme.engine.prayer

import com.devzakaria.disturbme.core.model.PrayerCheckIn
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt
import java.time.Instant

/** Where "now" falls among the prayers. [current] is null between sunrise and Dhuhr (no prayer is due). */
data class PrayerMoment(
    val current: Waqt?,
    /** When the current prayer's time ends (the next prayer, or sunrise for Fajr); null if none is current. */
    val currentEndsAt: Instant?,
    val next: Waqt,
    val nextAt: Instant,
)

object PrayerClock {
    /**
     * Before today's Fajr, Isha (from yesterday) is current. Fajr ends at sunrise. After Isha, the next prayer
     * is tomorrow's Fajr.
     */
    fun moment(now: Instant, today: DayPrayerTimes, tomorrow: DayPrayerTimes): PrayerMoment = when {
        now < today.fajr -> PrayerMoment(Waqt.ISHA, today.fajr, Waqt.FAJR, today.fajr)
        now < today.sunrise -> PrayerMoment(Waqt.FAJR, today.sunrise, Waqt.DHUHR, today.dhuhr)
        now < today.dhuhr -> PrayerMoment(null, null, Waqt.DHUHR, today.dhuhr)
        now < today.asr -> PrayerMoment(Waqt.DHUHR, today.asr, Waqt.ASR, today.asr)
        now < today.maghrib -> PrayerMoment(Waqt.ASR, today.maghrib, Waqt.MAGHRIB, today.maghrib)
        now < today.isha -> PrayerMoment(Waqt.MAGHRIB, today.isha, Waqt.ISHA, today.isha)
        else -> PrayerMoment(Waqt.ISHA, tomorrow.fajr, Waqt.FAJR, tomorrow.fajr)
    }

    /**
     * Each prayer's status for today's strip. An answer wins; otherwise the current prayer is CURRENT,
     * prayers whose time has ended are UNMARKED (not "missed": the user simply hasn't said) and the rest UPCOMING.
     */
    fun statuses(
        now: Instant,
        today: DayPrayerTimes,
        tomorrow: DayPrayerTimes,
        checkIns: List<PrayerCheckIn>,
    ): Map<Waqt, PrayerStatus> {
        val answered = checkIns.filter { it.date == today.date }.associate { it.waqt to it.status }
        val ends = mapOf(
            Waqt.FAJR to today.sunrise,
            Waqt.DHUHR to today.asr,
            Waqt.ASR to today.maghrib,
            Waqt.MAGHRIB to today.isha,
            Waqt.ISHA to tomorrow.fajr,
        )
        return Waqt.entries.associateWith { waqt ->
            answered[waqt] ?: when {
                now < today[waqt] -> PrayerStatus.UPCOMING
                now < ends.getValue(waqt) -> PrayerStatus.CURRENT
                else -> PrayerStatus.UNMARKED
            }
        }
    }
}
