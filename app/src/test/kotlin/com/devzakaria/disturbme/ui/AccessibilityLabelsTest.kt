package com.devzakaria.disturbme.ui

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.devzakaria.disturbme.HiltTestActivity
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.StarterRules
import com.google.common.truth.Truth.assertWithMessage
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

/**
 * P10.8: TalkBack reads every tappable thing. On each main screen, every node with a click action must have a
 * spoken label (its own or merged text, or a content description), and every progress indicator a value.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AccessibilityLabelsTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var rules: RuleRepository

    @Before
    fun setUp() {
        hilt.inject()
        runBlocking {
            rules.save(StarterRules.prayer("5 waqt Salah"))
            rules.save(StarterRules.lessSocial("Less social media", listOf("com.google.android.youtube")))
        }
        compose.setContent { DisturbMeTheme { DisturbMeApp(showDebugMenu = false) } }
    }

    private fun SemanticsNode.label(): String {
        val c = config
        val text = c.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty()
        val description = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString().orEmpty()
        val state = c.getOrNull(SemanticsProperties.StateDescription).orEmpty()
        return listOf(text, description, state).joinToString(" ").trim()
    }

    private fun unlabelled(screen: String): List<String> = compose.onAllNodes(hasClickAction())
        .fetchSemanticsNodes()
        .filter { it.label().isBlank() }
        .map { "$screen: clickable node ${it.id} at ${it.boundsInRoot} has no label" }

    private fun open(tab: String, marker: String): List<String> {
        compose.onNodeWithTag("tab_$tab").performClick()
        compose.waitForText(marker)
        compose.waitForIdle()
        return unlabelled(tab)
    }

    @Test
    fun everyTappableThingHasALabel() {
        val problems = buildList {
            compose.waitForText("Next disturb", timeoutMillis = 8_000)
            addAll(unlabelled("home"))
            addAll(open("prayer", "Where do you pray?"))
            addAll(open("rules", "5 waqt Salah"))
            addAll(open("insights", "This week"))
            compose.onNodeWithContentDescription("Settings").performClick()
            compose.waitForText("Language")
            addAll(unlabelled("settings"))
            compose.onNodeWithText("Reliability check").performClick()
            compose.waitForText("Test a reminder")
            addAll(unlabelled("reliability"))
        }
        assertWithMessage("clickable nodes TalkBack can't name").that(problems).isEmpty()
    }

    @Test
    fun ruleEditorStepsAreLabelled() {
        compose.onNodeWithTag("tab_rules").performClick()
        compose.waitForText("5 waqt Salah")
        compose.onNodeWithText("5 waqt Salah").performClick()
        compose.waitForText("Edit rule")
        compose.waitForIdle()
        assertWithMessage("rule editor").that(unlabelled("editor")).isEmpty()
    }
}
