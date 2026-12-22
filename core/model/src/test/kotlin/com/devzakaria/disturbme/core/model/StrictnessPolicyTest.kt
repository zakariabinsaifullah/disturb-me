package com.devzakaria.disturbme.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class StrictnessPolicyTest {
    @Test
    fun snoozesFollowTheTable() {
        assertThat(StrictnessPolicy.canSnooze(Strictness.EASY, 2)).isTrue()
        assertThat(StrictnessPolicy.canSnooze(Strictness.EASY, 3)).isFalse()
        assertThat(StrictnessPolicy.canSnooze(Strictness.NORMAL, 0)).isTrue()
        assertThat(StrictnessPolicy.canSnooze(Strictness.NORMAL, 1)).isFalse()
        assertThat(StrictnessPolicy.canSnooze(Strictness.STRICT, 0)).isFalse()
    }

    @Test
    fun emergencyOpensRightAwayOnEasyAndAfterAHoldOnNormal() {
        assertThat(StrictnessPolicy.emergencyHoldSeconds(Strictness.EASY)).isEqualTo(0)
        assertThat(StrictnessPolicy.emergencyHoldSeconds(Strictness.NORMAL)).isEqualTo(5)
    }

    @Test
    fun easyRulesCanAlwaysBeEdited() {
        assertThat(StrictnessPolicy.editGate(Strictness.EASY, ruleIsActive = true)).isEqualTo(EditGate.Allowed)
    }

    @Test
    fun normalRuleWaitsSixtySecondsOnlyWhileActive() {
        assertThat(StrictnessPolicy.editGate(Strictness.NORMAL, ruleIsActive = false)).isEqualTo(EditGate.Allowed)
        assertThat(StrictnessPolicy.editGate(Strictness.NORMAL, true, waitedSeconds = 0)).isEqualTo(EditGate.Wait(60))
        assertThat(StrictnessPolicy.editGate(Strictness.NORMAL, true, waitedSeconds = 45)).isEqualTo(EditGate.Wait(15))
        assertThat(StrictnessPolicy.editGate(Strictness.NORMAL, true, waitedSeconds = 60)).isEqualTo(EditGate.Allowed)
    }

    @Test
    fun strictIsLockedWhileActive() {
        assertThat(StrictnessPolicy.editGate(Strictness.STRICT, true, waitedSeconds = 999)).isEqualTo(EditGate.Locked)
    }

    @Test
    fun stoppingWarnsExceptOnEasy() {
        assertThat(StrictnessPolicy.warnsBeforeStopping(Strictness.EASY)).isFalse()
        assertThat(StrictnessPolicy.warnsBeforeStopping(Strictness.NORMAL)).isTrue()
    }

    @Test
    fun escalationChoicesRoundTrip() {
        EscalationChoice.entries.forEach { assertThat(EscalationChoice.of(it.steps)).isEqualTo(it) }
        assertThat(EscalationChoice.THEN_COVER.steps.single().afterMinutes).isEqualTo(5)
        // v1.1: the Alarm step is real now, so every choice can be picked.
        assertThat(EscalationChoice.entries.all { it.available }).isTrue()
        assertThat(EscalationChoice.THEN_ALARM_THEN_COVER.steps.map { it.type })
            .containsExactly(DisturbType.ALARM, DisturbType.COVER_SCREEN).inOrder()
    }

    @Test
    fun alarmSlidesToStopOnEasyAndNeedsAHoldOtherwise() {
        assertThat(StrictnessPolicy.alarmStopHoldSeconds(Strictness.EASY)).isEqualTo(0)
        assertThat(StrictnessPolicy.alarmStopHoldSeconds(Strictness.NORMAL)).isEqualTo(3)
        assertThat(StrictnessPolicy.alarmStopHoldSeconds(Strictness.STRICT)).isGreaterThan(3)
    }

    @Test
    fun onlyEasyAndNormalAreSelectableInV1() {
        assertThat(StrictnessPolicy.SELECTABLE).containsExactly(Strictness.EASY, Strictness.NORMAL)
        assertThat(StrictnessPolicy.EMERGENCY_UNLOCK_CHOICES).containsExactly(5, 15)
    }
}
