package com.devzakaria.disturbme.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.devzakaria.disturbme.HiltTestActivity
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.StarterRules
import com.github.takahirom.roborazzi.captureRoboImage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshots of every tab. Record: ./gradlew :app:recordRoborazziDebug
 * Verify against the committed images: ./gradlew :app:verifyRoborazziDebug
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class DisturbMeAppScreenshotTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var rules: RuleRepository

    @Before
    fun inject() = hilt.inject()

    /** The three starter rules, named in the screenshot's language. */
    private fun seedRules(bangla: Boolean) = runBlocking {
        val apps = listOf("com.facebook.katana", "com.google.android.youtube")
        rules.save(StarterRules.prayer(if (bangla) "৫ ওয়াক্ত নামাজ" else "5 waqt Salah"))
        rules.save(StarterRules.lessSocial(if (bangla) "সোশ্যাল মিডিয়া কম" else "Less social media", apps))
        rules.save(StarterRules.focus(if (bangla) "পড়ার সময়" else "Study time", apps).copy(enabled = false))
    }

    /** A line that only appears once each tab has loaded (English and Bangla). */
    private val loaded = mapOf(
        "home" to listOf("Set where you pray", "কোথায় নামাজ পড়েন তা ঠিক করুন"),
        "prayer" to listOf("Where do you pray?", "আপনি কোথায় নামাজ পড়েন?"),
        "rules" to listOf("5 waqt Salah", "৫ ওয়াক্ত নামাজ"),
        "insights" to listOf("This week", "এই সপ্তাহ"),
    )

    private fun capture(tab: String, variant: String, darkTheme: Boolean) {
        if (tab == "rules") seedRules(bangla = variant.endsWith("bn"))
        compose.setContent {
            DisturbMeTheme(darkTheme = darkTheme) { DisturbMeApp(showDebugMenu = false) }
        }
        compose.onNodeWithTag("tab_$tab").performClick()
        val (english, bangla) = loaded.getValue(tab)
        compose.waitForText(if (variant.endsWith("bn")) bangla else english)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/${tab}_$variant.png")
    }

    @Test
    fun homeLightEnglish() = capture("home", "light_en", darkTheme = false)

    @Test
    @Config(qualifiers = "+night")
    fun homeDarkEnglish() = capture("home", "dark_en", darkTheme = true)

    @Test
    @Config(qualifiers = "+bn")
    fun homeLightBangla() = capture("home", "light_bn", darkTheme = false)

    @Test
    @Config(qualifiers = "+bn-night")
    fun homeDarkBangla() = capture("home", "dark_bn", darkTheme = true)

    @Test
    fun prayerLightEnglish() = capture("prayer", "light_en", darkTheme = false)

    @Test
    @Config(qualifiers = "+bn-night")
    fun prayerDarkBangla() = capture("prayer", "dark_bn", darkTheme = true)

    @Test
    fun rulesLightEnglish() = capture("rules", "light_en", darkTheme = false)

    @Test
    @Config(qualifiers = "+bn-night")
    fun rulesDarkBangla() = capture("rules", "dark_bn", darkTheme = true)

    @Test
    fun insightsLightEnglish() = capture("insights", "light_en", darkTheme = false)

    @Test
    @Config(qualifiers = "+bn-night")
    fun insightsDarkBangla() = capture("insights", "dark_bn", darkTheme = true)

    private fun captureScreen(
        name: String,
        darkTheme: Boolean,
        bangla: Boolean,
        open: () -> Unit,
        marker: Pair<String, String>,
    ) {
        compose.setContent {
            DisturbMeTheme(darkTheme = darkTheme) { DisturbMeApp(showDebugMenu = false) }
        }
        compose.waitForIdle()
        open()
        compose.waitForText(if (bangla) marker.second else marker.first)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun openSettings(bangla: Boolean) {
        compose.onNodeWithContentDescription(if (bangla) "সেটিংস" else "Settings").performClick()
    }

    @Test
    fun settingsLightEnglish() =
        captureScreen("settings_light_en", false, false, { openSettings(false) }, "Language" to "ভাষা")

    @Test
    @Config(qualifiers = "+bn")
    fun settingsDarkBangla() = captureScreen(
        "settings_dark_bn",
        true,
        true,
        { openSettings(true) },
        "Language" to "ভাষা",
    )

    @Test
    fun ruleEditorLightEnglish() = captureScreen(
        "rule_editor_light_en",
        darkTheme = false,
        bangla = false,
        open = {
            compose.onNodeWithTag("tab_rules").performClick()
            compose.waitForText("Create your first rule")
            compose.onNodeWithText("Create your first rule").performClick()
            compose.waitForText("Limit an app")
            compose.onNodeWithText("Limit an app").performClick()
        },
        marker = "Step 1 of 4" to "",
    )

    @Test
    fun reliabilityLightEnglish() = captureScreen(
        "reliability_light_en",
        darkTheme = false,
        bangla = false,
        open = {
            openSettings(false)
            compose.waitForText("Reliability check")
            compose.onNodeWithText("Reliability check").performClick()
        },
        marker = "Test a reminder" to "",
    )
}
