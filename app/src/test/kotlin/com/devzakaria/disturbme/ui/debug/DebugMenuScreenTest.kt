package com.devzakaria.disturbme.ui.debug

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.testing.SampleRules
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1400dp")
class DebugMenuScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsRulesAndRunsActions() {
        var seeded = false
        var catalog = false
        compose.setContent {
            DisturbMeTheme {
                DebugMenuScreen(
                    state = DebugMenuState(
                        rules = listOf(SampleRules.prayer(), SampleRules.study().copy(enabled = false)),
                        logEntries = 4,
                    ),
                    onOpenCatalog = { catalog = true },
                    onSeed = { seeded = true },
                    onClear = {},
                )
            }
        }
        compose.onNodeWithText("2 rules · 4 log entries").assertIsDisplayed()
        compose.onNodeWithText("● 5 waqt · PRAYER · NORMAL").assertIsDisplayed()
        compose.onNodeWithText("○ Study · SCHEDULE · STRICT (off)").assertIsDisplayed()
        compose.onNodeWithText("Seed sample data").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Component catalogue"))
        compose.onNodeWithText("Component catalogue").performClick()
        assertThat(seeded).isTrue()
        assertThat(catalog).isTrue()
    }

    @Test
    fun buttonsAreDisabledWhileBusy() {
        compose.setContent {
            DisturbMeTheme {
                DebugMenuScreen(DebugMenuState(busy = true), onOpenCatalog = {}, onSeed = {}, onClear = {})
            }
        }
        compose.onNodeWithText("Seed sample data").assertIsNotEnabled()
    }
}
