package com.devzakaria.disturbme.core.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.i18n.DigitStyle
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The whole design system on one tall page, in every variant the Definition of Done asks for.
 * Record: ./gradlew :core:ui:recordRoborazziDebug · Verify: ./gradlew :core:ui:verifyRoborazziDebug
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h3900dp-hdpi")
class ComponentCatalogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, darkTheme: Boolean, digitStyle: DigitStyle = DigitStyle.LATIN) {
        compose.setContent {
            DisturbMeTheme(darkTheme = darkTheme) {
                ComponentCatalog(
                    modifier = Modifier.background(MaterialTheme.colorScheme.background),
                    digitStyle = digitStyle,
                    scrollable = false,
                )
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/catalog_$name.png")
    }

    @Test
    fun lightEnglish() = capture("light_en", darkTheme = false)

    @Test
    @Config(qualifiers = "+night")
    fun darkEnglish() = capture("dark_en", darkTheme = true)

    @Test
    @Config(qualifiers = "+bn")
    fun lightBangla() = capture("light_bn", darkTheme = false, digitStyle = DigitStyle.BANGLA)

    @Test
    @Config(qualifiers = "+bn-night")
    fun darkBangla() = capture("dark_bn", darkTheme = true, digitStyle = DigitStyle.BANGLA)

    @Test
    @Config(qualifiers = "w411dp-h7000dp-hdpi", fontScale = 2.0f)
    fun largeTextEnglish() = capture("light_en_font200", darkTheme = false)
}
