package com.devzakaria.disturbme.engine.disturb.alarm

import android.content.Context
import android.content.Intent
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
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** The ringing Alarm, over the lock screen too. Closes itself when the alarm stops, snoozes or rings out. */
@AndroidEntryPoint
class AlarmActivity : ComponentActivity() {
    @Inject lateinit var controller: AlarmController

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
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        // Back doesn't silence it: Stop or Snooze do.
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )
        setContent {
            val state by controller.ui.collectAsStateWithLifecycle()
            LaunchedEffect(state == null) { if (state == null) finish() }
            state?.let { DisturbMeTheme(darkTheme = true) { AlarmScreen(it, controller.actions) } }
        }
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, AlarmActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}
