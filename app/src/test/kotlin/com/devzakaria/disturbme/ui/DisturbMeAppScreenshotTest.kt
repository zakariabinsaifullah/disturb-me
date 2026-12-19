package com.devzakaria.disturbme.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshot tests for the app shell. Record: ./gradlew :app:recordRoborazziDebug
 * Compare against the committed images: ./gradlew :app:compareRoborazziDebug
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class DisturbMeAppScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, darkTheme: Boolean) {
        compose.setContent {
            DisturbMeTheme(darkTheme = darkTheme) { DisturbMeApp(showDebugMenu = true) }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun shellLightEnglish() = capture("shell_light_en", darkTheme = false)

    @Test
    fun shellDarkEnglish() = capture("shell_dark_en", darkTheme = true)

    @Test
    @Config(qualifiers = "+bn")
    fun shellLightBangla() = capture("shell_light_bn", darkTheme = false)

    @Test
    @Config(qualifiers = "+bn-night")
    fun shellDarkBangla() = capture("shell_dark_bn", darkTheme = true)
}
