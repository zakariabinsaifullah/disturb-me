package com.devzakaria.disturbme.engine.prayer

import com.devzakaria.disturbme.core.model.PrayerCheckIn
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerSettings
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test

class PrayerClockTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val calc = PrayerTimesCalculator()
    private val dhaka = PrayerLocation(23.8103, 90.4125, "Dhaka", "BD")
    private val day = LocalDate.of(2026, 12, 20)
    private val today = calc.calculate(day, dhaka, PrayerSettings())
    private val tomorrow = calc.calculate(day.plusDays(1), dhaka, PrayerSettings())

    private fun at(time: String): Instant = LocalDateTime.parse("2026-12-20T$time").atZone(zone).toInstant()

    @Test
    fun momentsAcrossTheDay() {
        assertThat(PrayerClock.moment(at("03:00"), today, tomorrow).current).isEqualTo(Waqt.ISHA)
        assertThat(PrayerClock.moment(at("03:00"), today, tomorrow).next).isEqualTo(Waqt.FAJR)
        assertThat(PrayerClock.moment(at("05:30"), today, tomorrow).current).isEqualTo(Waqt.FAJR)
        val morning = PrayerClock.moment(at("09:00"), today, tomorrow)
        assertThat(morning.current).isNull()
        assertThat(morning.next).isEqualTo(Waqt.DHUHR)
        assertThat(PrayerClock.moment(at("16:00"), today, tomorrow).current).isEqualTo(Waqt.ASR)
        val night = PrayerClock.moment(at("22:00"), today, tomorrow)
        assertThat(night.current).isEqualTo(Waqt.ISHA)
        assertThat(night.nextAt).isEqualTo(tomorrow.fajr)
    }

    @Test
    fun statusesPreferAnswersThenTime() {
        val checkIns = listOf(PrayerCheckIn(day, Waqt.FAJR, PrayerStatus.LATE, at("07:00")))
        val s = PrayerClock.statuses(at("16:00"), today, tomorrow, checkIns)
        assertThat(s[Waqt.FAJR]).isEqualTo(PrayerStatus.LATE)
        assertThat(s[Waqt.DHUHR]).isEqualTo(PrayerStatus.UNMARKED)
        assertThat(s[Waqt.ASR]).isEqualTo(PrayerStatus.CURRENT)
        assertThat(s[Waqt.ISHA]).isEqualTo(PrayerStatus.UPCOMING)
    }
}
