package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.DisturbLogEntry
import com.devzakaria.disturbme.core.model.DisturbOutcome
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EscalationStep
import com.devzakaria.disturbme.core.testing.FakeClock
import com.devzakaria.disturbme.core.testing.SampleRules
import com.google.common.truth.Truth.assertThat
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DisturbDispatcherTest {
    private val clock = FakeClock()
    private val performed = mutableListOf<PlannedDisturb>()
    private val logged = mutableListOf<DisturbLogEntry>()
    private val scheduled = mutableListOf<PlannedDisturb>()
    private val cancelled = mutableListOf<String>()

    private val scheduler = object : DisturbScheduler {
        override suspend fun schedule(disturbs: List<PlannedDisturb>) {
            scheduled += disturbs
        }

        override suspend fun cancelEscalation(ruleId: Long, occurrenceKey: String) {
            cancelled += occurrenceKey
        }
    }

    private val dispatcher = DisturbDispatcher(
        engine = RuleEngine(),
        planner = DisturbPlanner(),
        performer = { performed += it },
        scheduler = scheduler,
        logger = { logged += it },
        clock = clock,
    )

    private val escalating = SampleRules.prayer().copy(
        escalation = listOf(EscalationStep(DisturbType.ALARM, 2), EscalationStep(DisturbType.COVER_SCREEN, 5)),
    )

    private fun disturb(type: DisturbType, level: Int = 0) =
        PlannedDisturb(escalating.id, type, clock.now(), "2026-12-20/ASR", level)

    @Test
    fun activeRuleShowsLogsAndStartsEscalation() = runTest {
        val shown = dispatcher.fire(escalating, disturb(DisturbType.NOTIFICATION), PauseState())
        assertThat(shown).isTrue()
        assertThat(performed.map { it.type }).containsExactly(DisturbType.NOTIFICATION)
        assertThat(logged.single().outcome).isEqualTo(DisturbOutcome.SHOWN)
        assertThat(scheduled.map { it.type }).containsExactly(DisturbType.ALARM, DisturbType.COVER_SCREEN).inOrder()
        assertThat(scheduled.first().at).isEqualTo(clock.now().plus(Duration.ofMinutes(2)))
    }

    @Test
    fun pausedRuleIsSkippedAndLogged() = runTest {
        val shown = dispatcher.fire(
            escalating,
            disturb(DisturbType.NOTIFICATION),
            PauseState(pauseAllUntil = clock.now().plusSeconds(3600)),
        )
        assertThat(shown).isFalse()
        assertThat(performed).isEmpty()
        assertThat(scheduled).isEmpty()
        assertThat(logged.single().outcome).isEqualTo(DisturbOutcome.SKIPPED)
    }

    @Test
    fun strongStepsAndChainStepsDoNotRestartEscalation() = runTest {
        dispatcher.fire(escalating, disturb(DisturbType.COVER_SCREEN), PauseState())
        dispatcher.fire(escalating, disturb(DisturbType.ALARM, level = 1), PauseState())
        assertThat(scheduled).isEmpty()
        assertThat(logged.map { it.outcome }).containsExactly(DisturbOutcome.SHOWN, DisturbOutcome.ESCALATED).inOrder()
    }

    @Test
    fun acknowledgingCancelsOnlyTheEscalation() = runTest {
        val first = disturb(DisturbType.NOTIFICATION)
        dispatcher.fire(escalating, first, PauseState())
        clock.advance(Duration.ofSeconds(30))
        dispatcher.acknowledge(escalating, first, DisturbOutcome.DISMISSED)
        assertThat(cancelled).containsExactly("2026-12-20/ASR")
        assertThat(logged.last().outcome).isEqualTo(DisturbOutcome.DISMISSED)
        assertThat(logged.last().at).isEqualTo(clock.now())
    }

    @Test
    fun snoozeAcrossMidnightStillShows() = runTest {
        // 00:03 Monday in Dhaka; the Sunday-only rule's Isha reminder was snoozed at 23:58 Sunday.
        val night = FakeClock(Instant.parse("2026-12-20T18:03:00Z"))
        val sundayOnly = SampleRules.prayer().copy(activeDays = ActiveDays.of(DayOfWeek.SUNDAY))
        val d =
            DisturbDispatcher(RuleEngine(), DisturbPlanner(), { performed += it }, scheduler, { logged += it }, night)
        val snoozed = PlannedDisturb(
            sundayOnly.id,
            DisturbType.NOTIFICATION,
            night.now(),
            "2026-12-20/ISHA",
            SNOOZE_LEVEL,
            triggerAt = Instant.parse("2026-12-20T17:58:00Z"),
        )
        assertThat(d.fire(sundayOnly, snoozed, PauseState())).isTrue()
        assertThat(performed.single().occurrenceKey).isEqualTo("2026-12-20/ISHA")
        assertThat(scheduled).isEmpty() // snoozes never escalate
        // A fresh Monday firing of the same rule is still skipped.
        val fresh = snoozed.copy(escalationLevel = 0, triggerAt = night.now())
        assertThat(d.fire(sundayOnly, fresh, PauseState())).isFalse()
    }

    @Test
    fun pauseStillStopsAFollowUp() = runTest {
        val snoozed = disturb(DisturbType.NOTIFICATION, level = SNOOZE_LEVEL)
        val shown = dispatcher.fire(escalating, snoozed, PauseState(pauseAllUntil = clock.now().plusSeconds(60)))
        assertThat(shown).isFalse()
    }

    @Test
    fun emergencyDuringEscalationStopsTheRestOfTheChain() = runTest {
        val first = disturb(DisturbType.NOTIFICATION)
        dispatcher.fire(escalating, first, PauseState())
        clock.advance(Duration.ofMinutes(2))
        dispatcher.fire(escalating, disturb(DisturbType.ALARM, level = 1), PauseState())
        dispatcher.acknowledge(escalating, first, DisturbOutcome.EMERGENCY)
        assertThat(cancelled).containsExactly("2026-12-20/ASR")
        assertThat(logged.last().outcome).isEqualTo(DisturbOutcome.EMERGENCY)
    }
}
