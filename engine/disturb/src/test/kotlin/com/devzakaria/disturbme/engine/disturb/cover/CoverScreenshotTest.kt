package com.devzakaria.disturbme.engine.disturb.cover

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.BuiltInContent
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.Waqt
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Cover screen in each phase and look. Record: ./gradlew :engine:disturb:recordRoborazziDebug */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CoverScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val asr = CoverUiState(
        ruleName = "5 waqt Salah",
        waqt = Waqt.ASR,
        remainingMillis = 9 * 60_000L + 41_000,
        totalMillis = 10 * 60_000L,
        look = CoverLook.SKY,
        text = CoverText.Ayah(BuiltInContent.verses.first()),
        emergencyEnabled = true,
        emergencyUnlockMinutes = 5,
    )

    private fun capture(name: String, state: CoverUiState) {
        compose.setContent { DisturbMeTheme(darkTheme = true) { CoverScreen(state, CoverActions()) } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun asrEnglish() = capture("cover_asr_en", asr)

    @Test
    @Config(qualifiers = "+bn")
    fun ishaBangla() =
        capture("cover_isha_bn", asr.copy(waqt = Waqt.ISHA, text = CoverText.Ayah(BuiltInContent.verses[4])))

    @Test
    fun normalHoldEmergency() = capture("cover_asr_normal_hold_en", asr.copy(emergencyHoldSeconds = 5))

    @Test
    fun emergencyReasons() = capture("cover_emergency_en", asr.copy(phase = CoverPhase.EMERGENCY_REASONS))

    @Test
    @Config(qualifiers = "+bn")
    fun checkInBangla() = capture("cover_checkin_bn", asr.copy(phase = CoverPhase.CHECK_IN, remainingMillis = 0))

    @Test
    fun focusDarkCustom() = capture(
        "cover_focus_dark_en",
        asr.copy(
            waqt = null,
            ruleName = "Study time",
            look = CoverLook.DARK,
            text = CoverText.Custom("Finish chapter 4 first."),
            emergencyEnabled = false,
        ),
    )

    @Test
    fun pomodoroFocusRound() = capture(
        "cover_pomodoro_en",
        asr.copy(
            ruleName = "Study",
            waqt = null,
            look = CoverLook.DARK,
            text = CoverText.BuiltIn(BuiltInContent.messages.first { it.id == "focus_time" }),
            remainingMillis = 17 * 60_000L,
            totalMillis = 25 * 60_000L,
            pomodoro = PomodoroPhase(round = 2, onBreak = false, phaseLeftMillis = 17 * 60_000L),
        ),
    )
}
