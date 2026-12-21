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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** P10.9: the main screens at 200% text in Bangla, the longer of the two languages. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "bn-w411dp-h891dp-xxhdpi")
class LargeTextScreenshotTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var rules: RuleRepository

    @Before
    fun setUp() {
        hilt.inject()
        RuntimeEnvironment.setFontScale(2f)
        runBlocking {
            rules.save(StarterRules.prayer("৫ ওয়াক্ত নামাজ"))
            rules.save(StarterRules.lessSocial("সোশ্যাল মিডিয়া কম", listOf("com.google.android.youtube")))
        }
        compose.setContent { DisturbMeTheme { DisturbMeApp(showDebugMenu = false) } }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/large_text_$name.png")
    }

    @Test
    fun home() {
        compose.waitForText("কোথায় নামাজ পড়েন তা ঠিক করুন")
        capture("home_bn")
    }

    @Test
    fun rules() {
        compose.onNodeWithTag("tab_rules").performClick()
        compose.waitForText("৫ ওয়াক্ত নামাজ")
        capture("rules_bn")
    }

    @Test
    fun insights() {
        compose.onNodeWithTag("tab_insights").performClick()
        compose.waitForText("এই সপ্তাহ")
        capture("insights_bn")
    }

    @Test
    fun ruleEditor() {
        compose.onNodeWithTag("tab_rules").performClick()
        compose.waitForText("৫ ওয়াক্ত নামাজ")
        compose.onNodeWithText("৫ ওয়াক্ত নামাজ").performClick()
        compose.waitForText("রুল বদলান")
        capture("editor_bn")
    }

    @Test
    fun settings() {
        compose.onNodeWithContentDescription("সেটিংস").performClick()
        compose.waitForText("ভাষা")
        capture("settings_bn")
    }
}
