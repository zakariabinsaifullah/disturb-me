package com.devzakaria.disturbme.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class DisturbMeAppTest {
    @get:Rule
    val compose = createComposeRule()

    private fun launch(showDebugMenu: Boolean = false) {
        compose.setContent {
            DisturbMeTheme { DisturbMeApp(showDebugMenu = showDebugMenu) }
        }
    }

    @Test
    fun startsOnTodayTab() {
        launch()
        compose.onNodeWithTag("tab_home").assertIsSelected()
        compose.onNodeWithText("This screen is being built in Phase 8.").assertIsDisplayed()
    }

    @Test
    fun eachTabOpensItsScreen() {
        launch()
        compose.onNodeWithTag("tab_prayer").performClick()
        compose.onNodeWithTag("tab_prayer").assertIsSelected()
        compose.onNodeWithText("This screen is being built in Phase 4.").assertIsDisplayed()

        compose.onNodeWithTag("tab_rules").performClick()
        compose.onNodeWithTag("tab_rules").assertIsSelected()

        compose.onNodeWithTag("tab_insights").performClick()
        compose.onNodeWithTag("tab_insights").assertIsSelected()

        compose.onNodeWithTag("tab_home").performClick()
        compose.onNodeWithTag("tab_home").assertIsSelected()
    }

    @Test
    fun settingsOpensAndBackReturns() {
        launch()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithTag("tab_home").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("tab_home").assertIsSelected()
    }

    @Test
    fun debugMenuHiddenInRelease() {
        launch(showDebugMenu = false)
        compose.onNodeWithContentDescription("Developer menu").assertDoesNotExist()
    }

    @Test
    fun debugMenuShownInDebug() {
        launch(showDebugMenu = true)
        compose.onNodeWithContentDescription("Developer menu").performClick()
        compose.onNodeWithText("Build").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "bn")
    fun tabsAreInBangla() {
        launch()
        compose.onNodeWithText("নামাজ").assertIsDisplayed()
        compose.onNodeWithText("পরিসংখ্যান").assertIsDisplayed()
    }
}
