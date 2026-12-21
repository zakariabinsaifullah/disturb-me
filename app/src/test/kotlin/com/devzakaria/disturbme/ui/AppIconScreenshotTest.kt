package com.devzakaria.disturbme.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.R
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The launcher icon as a circle, a rounded square and the monochrome themed icon. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w540dp-h160dp-xxhdpi")
class AppIconScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun launcherIcon() {
        compose.setContent {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Modifier.clip(CircleShape))
                Icon(Modifier.clip(RoundedCornerShape(28.dp)))
                // The notification icon as the status bar and a notification header show it.
                Box(
                    Modifier.size(108.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF1B1F1E)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(com.devzakaria.disturbme.engine.disturb.R.drawable.ic_disturb),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(48.dp),
                    )
                }
                Box(Modifier.size(108.dp).clip(CircleShape).background(Color(0xFFE5E2DA))) {
                    Image(
                        painterResource(R.drawable.ic_launcher_monochrome),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color(0xFF1B1F1E)),
                        modifier = Modifier.size(108.dp),
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/app_icon.png")
    }

    @Composable
    private fun Icon(modifier: Modifier) {
        Box(modifier.size(108.dp)) {
            Image(
                painterResource(R.drawable.ic_launcher_background),
                contentDescription = null,
                modifier = Modifier.size(108.dp),
            )
            Image(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(108.dp),
            )
        }
    }
}
