package com.devzakaria.disturbme.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.devzakaria.disturbme.HiltTestActivity
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.ui.debug.CatalogRoute
import com.devzakaria.disturbme.ui.debug.DebugMenuRoute
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class DisturbMeAppTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Before
    fun inject() = hilt.inject()

    private fun launch(showDebugMenu: Boolean = false) {
        compose.setContent {
            DisturbMeTheme { DisturbMeApp(showDebugMenu = showDebugMenu) }
        }
    }

    @Test
    fun startsOnTodayTab() {
        launch()
        compose.onNodeWithTag("tab_home").assertIsSelected()
        compose.waitForText("Set where you pray")
        compose.onNodeWithText("Set where you pray").assertIsDisplayed()
    }

    @Test
    fun eachTabOpensItsScreen() {
        launch()
        compose.onNodeWithTag("tab_prayer").performClick()
        compose.onNodeWithTag("tab_prayer").assertIsSelected()
        compose.waitForText("Where do you pray?")
        compose.onNodeWithText("Where do you pray?").assertIsDisplayed()

        compose.onNodeWithTag("tab_rules").performClick()
        compose.onNodeWithTag("tab_rules").assertIsSelected()
        compose.waitForText("No rules yet")

        compose.onNodeWithTag("tab_insights").performClick()
        compose.onNodeWithTag("tab_insights").assertIsSelected()
        compose.waitForText("This week")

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

    /** Not just hidden: in release the developer screens (with "clear all data") aren't in navigation at all. */
    @Test
    fun debugScreensAreNotRoutableInRelease() {
        lateinit var nav: NavHostController
        compose.setContent {
            nav = rememberNavController()
            DisturbMeTheme { DisturbMeApp(showDebugMenu = false, navController = nav) }
        }
        compose.waitForIdle()
        assertThat(nav.graph.findNode<DebugMenuRoute>()).isNull()
        assertThat(nav.graph.findNode<CatalogRoute>()).isNull()
    }

    @Test
    fun debugScreensAreRoutableInDebug() {
        lateinit var nav: NavHostController
        compose.setContent {
            nav = rememberNavController()
            DisturbMeTheme { DisturbMeApp(showDebugMenu = true, navController = nav) }
        }
        compose.waitForIdle()
        assertThat(nav.graph.findNode<DebugMenuRoute>()).isNotNull()
    }

    @Test
    fun debugMenuShownInDebug() {
        launch(showDebugMenu = true)
        compose.onNodeWithContentDescription("Developer menu").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "bn")
    fun tabsAreInBangla() {
        launch()
        compose.waitForText("কোথায় নামাজ পড়েন তা ঠিক করুন")
        compose.onNodeWithText("পরিসংখ্যান").assertIsDisplayed()
    }
}
