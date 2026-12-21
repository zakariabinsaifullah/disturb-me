package com.devzakaria.disturbme

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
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
            DisturbMeTheme(darkTheme = dark) {
                DisturbMeApp(showDebugMenu = BuildConfig.SHOW_DEBUG_MENU, startWithOnboarding = startWithOnboarding)
            }
        }
    }
}
