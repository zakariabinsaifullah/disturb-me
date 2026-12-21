package com.devzakaria.disturbme.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.devzakaria.disturbme.HiltTestActivity
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Trigger
import com.google.common.truth.Truth.assertThat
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

/** P8.10 / P8.11 end to end: create a prayer rule in four steps, then rename it. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class RuleEditorTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var rules: RuleRepository

    @Before
    fun inject() = hilt.inject()

    private fun ruleNames() = runBlocking { rules.getEnabledRules().map { it.name } }

    @Test
    fun createsAPrayerRuleInFourSteps() {
        compose.setContent { DisturbMeTheme { DisturbMeApp(showDebugMenu = false) } }
        compose.onNodeWithTag("tab_rules").performClick()
        compose.waitForText("Create your first rule")
        compose.onNodeWithText("Create your first rule").performClick()
        compose.waitForText("Remind me to pray")
        compose.onNodeWithText("Remind me to pray").performClick()

        compose.waitForText("Step 1 of 4")
        // Unpick every prayer: Next explains what's missing and stays on this step.
        listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("Next").performClick()
        compose.waitForText("Pick at least one prayer.")
        compose.onNodeWithText("Step 1 of 4").assertExists()
        compose.onNodeWithText("Fajr").performClick()

        compose.onNodeWithText("Next").performClick()
        compose.waitForText("Step 2 of 4")
        compose.onNodeWithText("Next").performClick()
        compose.waitForText("Step 3 of 4")
        compose.onNodeWithText("Next").performClick()
        compose.waitForText("Step 4 of 4")
        compose.onNodeWithText("Create rule").performClick()

        compose.waitUntil(5_000) { "Salah reminder" in ruleNames() }
        val rule = runBlocking { rules.getEnabledRules().single() }
        assertThat((rule.trigger as Trigger.Prayer).waqts.map { it.name }).containsExactly("FAJR")
        assertThat(rule.disturbTypes).containsExactly(DisturbType.NOTIFICATION, DisturbType.COVER_SCREEN)
        compose.waitForText("Salah reminder")
    }

    @Test
    fun editingRenamesTheRule() {
        runBlocking { rules.save(com.devzakaria.disturbme.core.model.StarterRules.prayer("5 waqt Salah")) }
        compose.setContent { DisturbMeTheme { DisturbMeApp(showDebugMenu = false) } }
        compose.onNodeWithTag("tab_rules").performClick()
        compose.waitForText("5 waqt Salah")
        compose.onNodeWithText("5 waqt Salah").performClick()
        compose.waitForText("Edit rule")
        compose.onAllNodesWithText("5 waqt Salah").onFirst()
        compose.onNodeWithText("Name").performScrollTo().performTextReplacement("Fajr first")
        compose.onNodeWithText("Save").performClick()
        compose.waitUntil(5_000) { "Fajr first" in ruleNames() }
    }
}
