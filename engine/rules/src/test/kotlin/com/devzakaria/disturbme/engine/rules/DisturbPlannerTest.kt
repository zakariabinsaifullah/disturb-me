package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EscalationStep
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.testing.SampleRules
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

class DisturbPlannerTest {
    private val planner = DisturbPlanner()
    private val asr = Instant.parse("2026-12-20T10:21:00Z")

    @Test
    fun stepsBecomeTimesAroundTheTrigger() {
        val plan = planner.plan(SampleRules.prayer(), asr, "2026-12-20/ASR", Waqt.ASR)
        assertThat(plan.map { it.type to it.at }).containsExactly(
            DisturbType.NOTIFICATION to asr.minusSeconds(15 * 60),
            DisturbType.COVER_SCREEN to asr,
        ).inOrder()
        assertThat(plan.map { it.occurrenceKey }.toSet()).containsExactly("2026-12-20/ASR")
    }

    @Test
    fun perPrayerStepsOnlyApplyToTheirPrayer() {
        val fajr = planner.plan(SampleRules.prayer(), asr, "k", Waqt.FAJR)
        assertThat(fajr.map { it.type }).containsExactly(
            DisturbType.NOTIFICATION,
            DisturbType.ALARM,
            DisturbType.COVER_SCREEN,
        ).inOrder()
    }

    @Test
    fun escalationStepsCountFromThePreviousStep() {
        val rule = SampleRules.prayer().copy(
            escalation = listOf(EscalationStep(DisturbType.ALARM, 2), EscalationStep(DisturbType.COVER_SCREEN, 5)),
        )
        val chain = planner.escalation(rule, asr, "k")
        assertThat(chain.map { it.at }).containsExactly(asr.plusSeconds(120), asr.plusSeconds(420)).inOrder()
        assertThat(chain.map { it.escalationLevel }).containsExactly(1, 2).inOrder()
    }

    @Test
    fun noEscalationWhenNoneConfigured() {
        assertThat(planner.escalation(SampleRules.prayer(), asr, "k")).isEmpty()
    }
}
