package com.devzakaria.disturbme.engine.disturb.cover

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.engine.disturb.alarm.AlarmActivity
import com.devzakaria.disturbme.engine.disturb.alarm.AlarmController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * The cover on the lock screen (P5.6): the overlay can't draw over the keyguard, so this activity wakes the
 * screen and shows the same CoverScreen. It closes itself when the cover ends.
 */
@AndroidEntryPoint
class CoverActivity : ComponentActivity() {
    @Inject lateinit var controller: CoverController

    @Inject lateinit var alarm: AlarmController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        enableEdgeToEdge()
        // Back does nothing while covered (Emergency is the way out).
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )
        setContent {
            val state by controller.ui.collectAsStateWithLifecycle()
            val ringing by alarm.ui.collectAsStateWithLifecycle()
            // Gone when the cover ends, and during a Pomodoro break (the phone is free then).
            val free = state == null || state?.pomodoro?.onBreak == true
            LaunchedEffect(free) { if (free) finish() }
            // An Alarm that rings with a cover on (Fajr wake-up and a Salah cover at the same minute) goes on top,
            // so its Stop is reachable; when it ends, this cover is underneath again.
            LaunchedEffect(ringing != null) {
                if (ringing !=
                    null
                ) {
                    startActivity(AlarmActivity.intent(this@CoverActivity))
                }
            }
            state?.let { DisturbMeTheme(darkTheme = true) { CoverScreen(it, controller.actions) } }
        }
    }
}
