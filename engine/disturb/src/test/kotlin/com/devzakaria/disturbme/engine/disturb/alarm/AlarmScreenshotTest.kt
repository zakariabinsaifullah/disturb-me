package com.devzakaria.disturbme.engine.disturb.alarm

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Alarm screen. Record: ./gradlew :engine:disturb:recordRoborazziDebug */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AlarmScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val fajr = AlarmUiState(
        ruleId = 1,
        ruleName = "Fajr wake-up",
        kind = TriggerKind.PRAYER,
        waqt = Waqt.FAJR,
        stopHoldSeconds = 3,
        snoozesLeft = 1,
        snoozeMinutes = 5,
        use24Hour = false,
    )
    private val at = LocalDateTime.of(2026, 12, 22, 5, 7).atZone(ZoneId.systemDefault()).toInstant()

    private fun capture(name: String, state: AlarmUiState) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DisturbMeTheme(darkTheme = true) { AlarmScreen(state, AlarmActions({}, {}), now = { at }) }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun fajrNormalHoldEnglish() = capture("alarm_fajr_normal_en", fajr)

    @Test
    @Config(qualifiers = "+bn")
    fun fajrNormalHoldBangla() = capture("alarm_fajr_normal_bn", fajr)

    @Test
    fun easySlideWithSnoozes() = capture("alarm_fajr_easy_en", fajr.copy(stopHoldSeconds = 0, snoozesLeft = 3))

    @Test
    fun focusNoSnooze() = capture(
        "alarm_focus_en",
        fajr.copy(ruleName = "Study", kind = TriggerKind.SCHEDULE, waqt = null, snoozesLeft = 0),
    )
}
