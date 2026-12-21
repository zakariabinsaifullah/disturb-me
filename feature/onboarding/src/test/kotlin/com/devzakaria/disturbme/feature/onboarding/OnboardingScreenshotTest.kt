package com.devzakaria.disturbme.feature.onboarding

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.Goal
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Each onboarding step. Record: ./gradlew :feature:onboarding:recordRoborazziDebug */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class OnboardingScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val allGoals = setOf(Goal.PRAYER, Goal.LESS_SOCIAL, Goal.FOCUS)

    private fun capture(name: String, state: OnboardingState, dark: Boolean) {
        compose.setContent { DisturbMeTheme(darkTheme = dark) { OnboardingScreen(state, OnboardingActions()) } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private val welcome = OnboardingState(language = AppLanguage.BANGLA)
    private val goals = OnboardingState(step = OnboardingStep.GOALS, goals = setOf(Goal.PRAYER, Goal.LESS_SOCIAL))
    private val prayer = OnboardingState(
        step = OnboardingStep.PRAYER,
        goals = allGoals,
        location = City("bd-d-dhaka", "Dhaka", "ঢাকা", "BD", 23.8103, 90.4125).toLocation(useBangla = false),
    )
    private val permissions = OnboardingState(
        step = OnboardingStep.PERMISSIONS,
        goals = allGoals,
        granted = setOf(AppPermission.NOTIFICATIONS, AppPermission.EXACT_ALARMS),
    )
    private val rules =
        OnboardingState(
            step = OnboardingStep.FIRST_RULES,
            goals = allGoals,
            starterRules = setOf(Goal.PRAYER, Goal.FOCUS),
        )

    @Test
    fun welcomeLight() = capture("onb_1_welcome_light_en", welcome, dark = false)

    @Test
    fun goalsLight() = capture("onb_2_goals_light_en", goals, dark = false)

    @Test
    fun prayerLight() = capture("onb_3_prayer_light_en", prayer, dark = false)

    @Test
    fun permissionsLight() = capture("onb_4_permissions_light_en", permissions, dark = false)

    @Test
    fun rulesLight() = capture("onb_5_rules_light_en", rules, dark = false)

    @Test
    @Config(qualifiers = "+bn-night")
    fun welcomeDarkBangla() = capture("onb_1_welcome_dark_bn", welcome, dark = true)

    @Test
    @Config(qualifiers = "+bn-night")
    fun goalsDarkBangla() = capture("onb_2_goals_dark_bn", goals, dark = true)

    @Test
    @Config(qualifiers = "+bn-night")
    fun permissionsDarkBangla() = capture("onb_4_permissions_dark_bn", permissions, dark = true)
}
