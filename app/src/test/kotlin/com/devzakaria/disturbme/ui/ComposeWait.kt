package com.devzakaria.disturbme.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule

/** Screens load from the database and settings on background threads; wait until [text] is on screen. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForText(text: String, timeoutMillis: Long = 5_000) {
    waitUntilAtLeastOneExists(hasText(text), timeoutMillis)
}
