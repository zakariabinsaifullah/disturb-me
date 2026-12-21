package com.devzakaria.disturbme.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.devzakaria.disturbme.HiltTestActivity
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.Rule as DmRule
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.core.testing.FakeClock
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** P7.3 / P7.9 end to end: turning off a Normal rule while it is on waits 60 seconds; Easy turns off at once. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class RulesGuardTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var rules: RuleRepository

    @Inject lateinit var clock: DmClock

    @Before
    fun inject() = hilt.inject()

    /** A focus window covering the whole day, so the rule is "on now". */
    private fun focus(name: String, strictness: Strictness) = DmRule(
        name = name,
        trigger = Trigger.Schedule(ActiveHours(0, 0)),
        steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
        strictness = strictness,
    )

    private fun open(rule: DmRule): Long {
        val id = runBlocking { rules.save(rule) }
        compose.setContent { DisturbMeTheme { DisturbMeApp(showDebugMenu = false) } }
        compose.onNodeWithTag("tab_rules").performClick()
        compose.waitForText(rule.name)
        compose.waitForText("On now")
        return id
    }

    private fun enabled(id: Long) = runBlocking { rules.getRule(id)!!.enabled }

    @Test
    fun normalRuleWaitsBeforeTurningOff() {
        val id = open(focus("Study time", Strictness.NORMAL))
        compose.onNodeWithTag("rule_switch_$id").performClick()
        compose.waitForText("Keep it on")
        compose.onNodeWithText("Turn off").assertIsNotEnabled()
        assertThat(enabled(id)).isTrue()

        (clock as FakeClock).advance(Duration.ofSeconds(61))
        compose.waitUntil(5_000) {
            runCatching { compose.onNodeWithText("Turn off").assertIsEnabled() }.isSuccess
        }
        compose.onNodeWithText("Turn off").performClick()
        compose.waitUntil(5_000) { !enabled(id) }
    }

    @Test
    fun keepItOnLeavesTheRuleOn() {
        val id = open(focus("Study time", Strictness.NORMAL))
        compose.onNodeWithTag("rule_switch_$id").performClick()
        compose.waitForText("Keep it on")
        compose.onNodeWithText("Keep it on").performClick()
        compose.waitForIdle()
        assertThat(enabled(id)).isTrue()
    }

    @Test
    fun easyRuleTurnsOffAtOnce() {
        val id = open(focus("Quick break", Strictness.EASY))
        compose.onNodeWithTag("rule_switch_$id").performClick()
        compose.waitUntil(5_000) { !enabled(id) }
    }
}
