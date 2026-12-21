package com.devzakaria.disturbme.feature.onboarding

import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OnboardingStateTest {
    @Test
    fun prayerStepOnlyForPrayerGoal() {
        assertThat(OnboardingState(goals = setOf(Goal.LESS_SOCIAL)).steps).doesNotContain(OnboardingStep.PRAYER)
        assertThat(OnboardingState(goals = setOf(Goal.PRAYER)).steps).containsExactly(
            OnboardingStep.WELCOME,
            OnboardingStep.GOALS,
            OnboardingStep.PRAYER,
            OnboardingStep.PERMISSIONS,
            OnboardingStep.FIRST_RULES,
        ).inOrder()
    }

    @Test
    fun continueNeedsAGoalAndALocation() {
        assertThat(OnboardingState(step = OnboardingStep.GOALS).canContinue).isFalse()
        assertThat(OnboardingState(step = OnboardingStep.GOALS, goals = setOf(Goal.FOCUS)).canContinue).isTrue()
        assertThat(OnboardingState(step = OnboardingStep.PRAYER, goals = setOf(Goal.PRAYER)).canContinue).isFalse()
        val located = OnboardingState(
            step = OnboardingStep.PRAYER,
            goals = setOf(Goal.PRAYER),
            location = PrayerLocation(23.8, 90.4, "Dhaka", "BD"),
        )
        assertThat(located.canContinue).isTrue()
    }

    @Test
    fun permissionsCanBeSkipped() {
        val state = OnboardingState(step = OnboardingStep.PERMISSIONS, goals = setOf(Goal.PRAYER))
        assertThat(state.canContinue).isTrue()
        assertThat(state.allPermissionsGranted).isFalse()
        assertThat(state.permissions.map { it.permission }).doesNotContain(AppPermission.USAGE_ACCESS)
    }
}
