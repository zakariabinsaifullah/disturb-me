package com.devzakaria.disturbme.engine.disturb.bubble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The floating timer at plenty of time, under 5 minutes and in the last minute. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h300dp-xxhdpi")
class TimerPillScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String) {
        compose.setContent {
            DisturbMeTheme(darkTheme = true) {
                Column(
                    Modifier.background(Color(0xFFEEEEEE)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TimerPill(12 * 60_000L + 5_000)
                    TimerPill(4 * 60_000L)
                    TimerPill(45_000)
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun english() = capture("timer_pill_en")

    @Test
    @Config(qualifiers = "+bn")
    fun bangla() = capture("timer_pill_bn")
}
