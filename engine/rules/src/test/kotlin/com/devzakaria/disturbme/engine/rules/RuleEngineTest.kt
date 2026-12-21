package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.testing.SampleRules
import com.google.common.truth.Truth.assertThat
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Test

class RuleEngineTest {
    private val engine = RuleEngine()
    private val dhaka = ZoneId.of("Asia/Dhaka")

    // 2026-12-20 is a Sunday.
    private fun at(text: String, zone: ZoneId = dhaka): ZonedDateTime = LocalDateTime.parse(text).atZone(zone)

    private fun reason(e: Evaluation) = (e as? Evaluation.Inactive)?.reason

    @Test
    fun enabledEverydayRuleIsActive() {
        assertThat(engine.evaluate(SampleRules.prayer(), at("2026-12-20T16:21"))).isEqualTo(Evaluation.Active)
    }

    @Test
    fun disabledRuleIsInactive() {
        val rule = SampleRules.prayer().copy(enabled = false)
        assertThat(reason(engine.evaluate(rule, at("2026-12-20T16:21")))).isEqualTo(InactiveReason.DISABLED)
    }

    @Test
    fun dayOffIsInactive() {
        val rule = SampleRules.prayer().copy(activeDays = ActiveDays.of(DayOfWeek.FRIDAY))
        assertThat(reason(engine.evaluate(rule, at("2026-12-20T12:00")))).isEqualTo(InactiveReason.DAY_OFF)
        assertThat(engine.isActive(rule, at("2026-12-25T12:00"))).isTrue()
    }

    @Test
    fun activeHoursAreStartInclusiveEndExclusive() {
        val rule = SampleRules.facebook() // 09:00–17:00
        assertThat(reason(engine.evaluate(rule, at("2026-12-20T08:59")))).isEqualTo(InactiveReason.OUTSIDE_HOURS)
        assertThat(engine.isActive(rule, at("2026-12-20T09:00"))).isTrue()
        assertThat(engine.isActive(rule, at("2026-12-20T16:59"))).isTrue()
        assertThat(reason(engine.evaluate(rule, at("2026-12-20T17:00")))).isEqualTo(InactiveReason.OUTSIDE_HOURS)
    }

    @Test
    fun scheduleWindowControlsSchedules() {
        val rule = SampleRules.study() // 20:00–22:00, Sat–Thu
        assertThat(reason(engine.evaluate(rule, at("2026-12-20T19:59")))).isEqualTo(InactiveReason.OUTSIDE_SCHEDULE)
        assertThat(engine.isActive(rule, at("2026-12-20T21:30"))).isTrue()
        // Friday 2026-12-25 is not a study day.
        assertThat(reason(engine.evaluate(rule, at("2026-12-25T21:00")))).isEqualTo(InactiveReason.DAY_OFF)
    }

    @Test
    fun overnightWindowBelongsToTheDayItStarts() {
        val rule = SampleRules.sleep() // 23:30–06:00, Sat–Thu
        // Thursday night 23:45 → active.
        assertThat(engine.isActive(rule, at("2026-12-24T23:45"))).isTrue()
        // Friday 01:00 is the tail of Thursday's window → still active.
        assertThat(engine.isActive(rule, at("2026-12-25T01:00"))).isTrue()
        // Friday 23:45 starts a Friday window → off.
        assertThat(reason(engine.evaluate(rule, at("2026-12-25T23:45")))).isEqualTo(InactiveReason.DAY_OFF)
        // Saturday 01:00 is the tail of Friday's window → off.
        assertThat(reason(engine.evaluate(rule, at("2026-12-26T01:00")))).isEqualTo(InactiveReason.DAY_OFF)
        // Saturday 06:00 is after the window.
        assertThat(reason(engine.evaluate(rule, at("2026-12-26T06:00")))).isEqualTo(InactiveReason.OUTSIDE_SCHEDULE)
    }

    @Test
    fun activeHoursCanCrossMidnight() {
        val rule = SampleRules.facebook().copy(activeHours = ActiveHours(23 * 60, 2 * 60))
        assertThat(engine.isActive(rule, at("2026-12-20T23:30"))).isTrue()
        assertThat(engine.isActive(rule, at("2026-12-21T01:59"))).isTrue()
        assertThat(engine.isActive(rule, at("2026-12-21T02:00"))).isFalse()
        assertThat(engine.isActive(rule, at("2026-12-20T22:59"))).isFalse()
    }

    @Test
    fun pausesWinOverTime() {
        val now = at("2026-12-20T16:21")
        val later = now.plusHours(1).toInstant()
        val earlier = now.minusMinutes(1).toInstant()
        val prayer = SampleRules.prayer()
        assertThat(
            reason(engine.evaluate(prayer, now, PauseState(pauseAllUntil = later))),
        ).isEqualTo(InactiveReason.PAUSED_ALL)
        assertThat(engine.isActive(prayer, now, PauseState(pauseAllUntil = earlier))).isTrue()
        assertThat(reason(engine.evaluate(prayer.copy(pausedUntil = later), now))).isEqualTo(InactiveReason.RULE_PAUSED)
    }

    @Test
    fun privatePrayerPauseOnlyAffectsPrayerRules() {
        val now = at("2026-12-20T10:00")
        val pauses = PauseState(prayerPauseUntil = now.plusDays(5).toInstant())
        assertThat(reason(engine.evaluate(SampleRules.prayer(), now, pauses))).isEqualTo(InactiveReason.PRAYER_PAUSED)
        assertThat(engine.isActive(SampleRules.facebook(), now, pauses)).isTrue()
    }

    @Test
    fun localTimeDecidesAfterTimeZoneChange() {
        val rule = SampleRules.facebook() // 09:00–17:00 local
        val instant = at("2026-12-20T16:30").toInstant() // 16:30 in Dhaka
        assertThat(engine.isActive(rule, instant.atZone(dhaka))).isTrue()
        // Same moment after flying to London: 10:30 local, still inside; to New York: 05:30, outside.
        assertThat(engine.isActive(rule, instant.atZone(ZoneId.of("Europe/London")))).isTrue()
        assertThat(engine.isActive(rule, instant.atZone(ZoneId.of("America/New_York")))).isFalse()
    }

    @Test
    fun daylightSavingGapAndOverlapUseLocalTime() {
        val ny = ZoneId.of("America/New_York")
        val night = SampleRules.facebook().copy(activeHours = ActiveHours(1 * 60, 4 * 60))
        // 2026-03-08: clocks jump 02:00 → 03:00. 02:30 does not exist; Java moves it to 03:30, still inside.
        assertThat(engine.isActive(night, at("2026-03-08T02:30", ny))).isTrue()
        // 2026-11-01: 01:30 happens twice; both are inside the window.
        val first = at("2026-11-01T01:30", ny)
        assertThat(engine.isActive(night, first)).isTrue()
        assertThat(engine.isActive(night, first.withLaterOffsetAtOverlap())).isTrue()
    }
}
