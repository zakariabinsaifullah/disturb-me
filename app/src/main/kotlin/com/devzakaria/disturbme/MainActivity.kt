package com.devzakaria.disturbme

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.ThemePreference
import com.devzakaria.disturbme.ui.DisturbMeApp
import dagger.hilt.android.AndroidEntryPoint

/** AppCompatActivity: required for the per-app language API to work below Android 13. */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash until settings are read, so the first screen is the right one (no flash of Home).
        installSplashScreen().setKeepOnScreenCondition { viewModel.state.value is MainUiState.Loading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val ready = state as? MainUiState.Ready ?: return@setContent
            // Read once: the start screen must not change under the user's feet when onboarding completes.
            val startWithOnboarding = remember { !ready.onboardingDone }
            val dark = when (ready.theme) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            // Status and navigation bar icons follow the app's theme, not only the phone's: a Light app on a phone
            // in dark mode would otherwise get white icons on a white bar.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
                )
                onDispose {}
            }
            DisturbMeTheme(darkTheme = dark) {
                DisturbMeApp(showDebugMenu = BuildConfig.SHOW_DEBUG_MENU, startWithOnboarding = startWithOnboarding)
            }
        }
    }
}

// The default edge-to-edge navigation bar scrims (androidx.activity).
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
