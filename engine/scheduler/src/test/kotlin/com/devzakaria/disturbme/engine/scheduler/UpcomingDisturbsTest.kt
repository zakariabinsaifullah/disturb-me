package com.devzakaria.disturbme.engine.scheduler

import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerSettings
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.testing.SampleRules
import com.devzakaria.disturbme.engine.prayer.PrayerTimesCalculator
import com.devzakaria.disturbme.engine.rules.DisturbPlanner
import com.devzakaria.disturbme.engine.rules.OccurrenceKey
import com.devzakaria.disturbme.engine.rules.RuleEngine
import com.google.common.truth.Truth.assertThat
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test

class UpcomingDisturbsTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val upcoming = UpcomingDisturbs(DisturbPlanner(), RuleEngine())
    private val calculator = PrayerTimesCalculator()
    private val dhaka = PrayerLocation(23.8103, 90.4125, "Dhaka", "BD")
    private val timesFor = { d: java.time.LocalDate -> calculator.calculate(d, dhaka, PrayerSettings()) }

    // Sunday 2026-12-20, 16:00 (after Asr at about 15:40).
    private val now = LocalDateTime.parse("2026-12-20T16:00").atZone(zone)

    @Test
    fun prayerRuleCoversTheNext48Hours() {
        val plan = upcoming.plan(listOf(SampleRules.prayer()), now, timesFor)
        assertThat(plan.map { it.at }).isInOrder()
        assertThat(plan.all { it.at.isAfter(now.toInstant()) }).isTrue()
        assertThat(plan.last().at).isAtMost(now.plusHours(48).toInstant())
        // Today's Asr has passed; today's Maghrib is the first prayer still ahead.
        assertThat(OccurrenceKey.waqt(plan.first().occurrenceKey)).isEqualTo(Waqt.MAGHRIB)
        // Fajr gets the extra Alarm step from SampleRules.
        val fajr = plan.filter { it.occurrenceKey == "2026-12-21/FAJR" }.map { it.type.name }
        assertThat(fajr).containsExactly("NOTIFICATION", "ALARM", "COVER_SCREEN")
        // About two days of 5 prayers with 2 steps each (+1 for each Fajr).
        assertThat(plan.size).isIn(18..24)
    }

    @Test
    fun noLocationMeansNoPrayerAlarms() {
        assertThat(upcoming.plan(listOf(SampleRules.prayer()), now, { null })).isEmpty()
    }

    @Test
    fun daysOffAreSkipped() {
        val fridayOnly = SampleRules.prayer().copy(activeDays = ActiveDays.of(DayOfWeek.FRIDAY))
        assertThat(upcoming.plan(listOf(fridayOnly), now, timesFor)).isEmpty()
    }

    @Test
    fun schedulesStartAtTheirWindow() {
        val plan = upcoming.plan(listOf(SampleRules.study()), now, timesFor) // 20:00, Sat–Thu
        assertThat(plan.map { it.at.atZone(zone).toLocalDateTime().toString() })
            .containsExactly("2026-12-20T20:00", "2026-12-21T20:00").inOrder()
    }

    @Test
    fun scheduleKeepsItsClockTimeOnADaylightSavingDay() {
        // London springs forward on 29 March 2026: 01:00 becomes 02:00.
        val london = ZoneId.of("Europe/London")
        val morning = SampleRules.study().copy(
            trigger = com.devzakaria.disturbme.core.model.Trigger.Schedule(
                com.devzakaria.disturbme.core.model.ActiveHours(8 * 60, 8 * 60 + 30),
            ),
            activeDays = com.devzakaria.disturbme.core.model.ActiveDays.EVERY_DAY,
        )
        val before = LocalDateTime.parse("2026-03-28T20:00").atZone(london)
        val plan = upcoming.plan(listOf(morning), before, timesFor)
        assertThat(plan.map { it.at.atZone(london).toLocalDateTime().toString() }).contains("2026-03-29T08:00")
    }

    @Test
    fun disabledRulesAndAppLimitsPlanNothing() {
        val off = SampleRules.prayer().copy(enabled = false)
        assertThat(upcoming.plan(listOf(off, SampleRules.facebook()), now, timesFor)).isEmpty()
    }

    @Test
    fun requestCodesAreStable() {
        val a = upcoming.plan(listOf(SampleRules.prayer()), now, timesFor)
        val b = upcoming.plan(listOf(SampleRules.prayer()), now, timesFor)
        assertThat(a.map { it.requestCode() }).isEqualTo(b.map { it.requestCode() })
        assertThat(a.map { it.requestCode() }).containsNoDuplicates()
    }
}
