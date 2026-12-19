package com.devzakaria.disturbme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.ui.DisturbMeApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DisturbMeTheme {
                DisturbMeApp(showDebugMenu = BuildConfig.SHOW_DEBUG_MENU)
            }
        }
    }
}
