package com.devzakaria.disturbme.engine.scheduler

import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduledAlarm
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerSettings
import com.devzakaria.disturbme.core.model.UserSettings
import com.devzakaria.disturbme.core.testing.FakeClock
import com.devzakaria.disturbme.core.testing.SampleRules
import com.devzakaria.disturbme.engine.prayer.PrayerTimesCalculator
import com.devzakaria.disturbme.engine.rules.DisturbPlanner
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import com.devzakaria.disturbme.engine.rules.RuleEngine
import com.devzakaria.disturbme.engine.rules.SNOOZE_LEVEL
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ScheduleSyncTest {
    private val clock = FakeClock().apply { setLocal(LocalDateTime.parse("2026-12-20T13:00")) }
    private val dhaka = PrayerLocation(23.8103, 90.4125, "Dhaka", "BD")

    /** An in-memory schedule record. */
    private val record = mutableMapOf<Int, ScheduledAlarm>()
    private val schedule = object : ScheduleRepository {
        override suspend fun all() = record.values.sortedBy { it.disturb.at }
        override fun observeAll(): Flow<List<ScheduledAlarm>> = flowOf(record.values.toList())
        override fun observeNext(after: Instant): Flow<ScheduledAlarm?> = flowOf(null)
        override suspend fun escalations(ruleId: Long, occurrenceKey: String) = record.values.filter {
            it.disturb.ruleId == ruleId && it.disturb.occurrenceKey == occurrenceKey &&
                it.disturb.escalationLevel > 0
        }
        override suspend fun save(alarms: List<ScheduledAlarm>) = alarms.forEach { record[it.requestCode] = it }
        override suspend fun remove(requestCodes: List<Int>) = requestCodes.forEach { record.remove(it) }
    }

    /** Android's alarm list, which a reboot empties. */
    private val androidAlarms = mutableSetOf<Int>()
    private val setter = mockk<AlarmSetter> {
        every { canBeExact() } returns true
        every { set(any(), any()) } answers {
            androidAlarms += secondArg<Int>()
            true
        }
        every { cancel(any()) } answers { androidAlarms -= firstArg<Int>() }
    }
    private val rules = mockk<RuleRepository> { coEvery { getEnabledRules() } returns listOf(SampleRules.prayer()) }
    private val settings = mockk<SettingsRepository> {
        coEvery { current() } returns UserSettings(prayer = PrayerSettings(location = dhaka))
    }
    private val sync = ScheduleSync(
        rules,
        settings,
        schedule,
        UpcomingDisturbs(DisturbPlanner(), RuleEngine()),
        PrayerTimesCalculator(),
        setter,
        clock,
    )

    @Test
    fun secondResyncChangesNothing() = runTest {
        val first = sync.resync()
        assertThat(first.added).isGreaterThan(0)
        val second = sync.resync()
        assertThat(second.added).isEqualTo(0)
        assertThat(second.removed).isEqualTo(0)
        assertThat(androidAlarms).isEqualTo(record.keys)
    }

    @Test
    fun afterRebootEverythingIsSetAgain() = runTest {
        sync.resync()
        val before = record.keys.toSet()
        androidAlarms.clear() // reboot
        val result = sync.resync(alarmsWereCleared = true)
        assertThat(result.added).isEqualTo(before.size)
        assertThat(androidAlarms).isEqualTo(before)
    }

    @Test
    fun escalationSurvivesARebuildAndCanStillBeCancelled() = runTest {
        sync.resync()
        val key = "2026-12-20/ASR"
        val escalation =
            PlannedDisturb(1, DisturbType.COVER_SCREEN, clock.now().plusSeconds(300), key, escalationLevel = 1)
        sync.schedule(listOf(escalation))
        val code = escalation.requestCode()
        androidAlarms.clear() // reboot, or a process start that rebuilds

        sync.resync(alarmsWereCleared = true)
        assertThat(record.keys).contains(code)
        assertThat(androidAlarms).contains(code)

        // The user taps "Okay": the escalation is found and cancelled.
        sync.cancelEscalation(1, key)
        assertThat(record.keys).doesNotContain(code)
        assertThat(androidAlarms).doesNotContain(code)
    }

    @Test
    fun followUpsThatWereDueDuringTheRebootAreDropped() = runTest {
        val late =
            PlannedDisturb(1, DisturbType.NOTIFICATION, clock.now().minusSeconds(60), "2026-12-20/ASR", SNOOZE_LEVEL)
        sync.schedule(listOf(late))
        sync.resync(alarmsWereCleared = true)
        assertThat(record.keys).doesNotContain(late.requestCode())
    }

    @Test
    fun disablingTheRuleCancelsItsAlarms() = runTest {
        sync.resync()
        coEvery { rules.getEnabledRules() } returns emptyList()
        val result = sync.resync()
        assertThat(result.removed).isGreaterThan(0)
        assertThat(androidAlarms).isEmpty()
        assertThat(record).isEmpty()
    }
}
