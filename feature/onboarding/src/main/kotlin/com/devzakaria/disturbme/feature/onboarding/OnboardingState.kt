package com.devzakaria.disturbme.feature.onboarding

import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PermissionRequirements
import com.devzakaria.disturbme.core.model.PrayerLocation

enum class OnboardingStep { WELCOME, GOALS, PRAYER, PERMISSIONS, FIRST_RULES }

data class PermissionItem(val permission: AppPermission, val granted: Boolean)

enum class LocationStatus { IDLE, LOCATING, FAILED }

data class OnboardingState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val goals: Set<Goal> = emptySet(),
    val location: PrayerLocation? = null,
    val locationStatus: LocationStatus = LocationStatus.IDLE,
    val cityQuery: String = "",
    val cityResults: List<City> = emptyList(),
    val method: CalculationMethod = CalculationMethod.KARACHI,
    val madhab: Madhab = Madhab.HANAFI,
    val granted: Set<AppPermission> = emptySet(),
    /** Starter rules the user keeps (one per goal); starts as all chosen goals. */
    val starterRules: Set<Goal> = emptySet(),
    val finishing: Boolean = false,
) {
    /** The steps for the chosen goals; the prayer step only appears for the Prayer goal. */
    val steps: List<OnboardingStep>
        get() = OnboardingStep.entries.filter { it != OnboardingStep.PRAYER || Goal.PRAYER in goals }

    val stepIndex: Int get() = steps.indexOf(step)

    /** Only what the chosen goals need (P3.11). */
    val permissions: List<PermissionItem>
        get() = PermissionRequirements.forGoals(goals).map { PermissionItem(it, it in granted) }

    val allPermissionsGranted: Boolean get() = permissions.all { it.granted }

    val canContinue: Boolean
        get() = when (step) {
            OnboardingStep.GOALS -> goals.isNotEmpty()
            OnboardingStep.PRAYER -> location != null
            OnboardingStep.FIRST_RULES -> !finishing
            else -> true
        }
}
