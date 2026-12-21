package com.devzakaria.disturbme.engine.prayer

import com.devzakaria.disturbme.core.model.Waqt
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/** The prayer times of one local day, already adjusted by the user's per-prayer minutes. */
data class DayPrayerTimes(
    val date: LocalDate,
    val fajr: Instant,
    val sunrise: Instant,
    val dhuhr: Instant,
    val asr: Instant,
    val maghrib: Instant,
    val isha: Instant,
) {
    operator fun get(waqt: Waqt): Instant = when (waqt) {
        Waqt.FAJR -> fajr
        Waqt.DHUHR -> dhuhr
        Waqt.ASR -> asr
        Waqt.MAGHRIB -> maghrib
        Waqt.ISHA -> isha
    }

    /** On Fridays, Dhuhr is prayed as Jumu'ah (when the user turned that on). */
    val isFriday: Boolean get() = date.dayOfWeek == DayOfWeek.FRIDAY

    val all: List<Pair<Waqt, Instant>> get() = Waqt.entries.map { it to get(it) }
}
