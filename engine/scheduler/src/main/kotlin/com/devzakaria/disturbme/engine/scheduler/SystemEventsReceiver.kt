package com.devzakaria.disturbme.engine.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.devzakaria.disturbme.core.common.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * P4.9: alarms are wiped on reboot and become wrong when the clock, time zone or date changes, or after an app
 * update. Each of those events rebuilds the schedule. The exact-alarm permission change upgrades inexact alarms.
 */
@AndroidEntryPoint
class SystemEventsReceiver : BroadcastReceiver() {
    @Inject lateinit var sync: ScheduleSync

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        val pending = goAsync()
        scope.launch {
            try {
                sync.resync(alarmsWereCleared = intent.action in CLEARS_ALARMS)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        /** Some Xiaomi and HTC phones send these after a fast boot instead of BOOT_COMPLETED. */
        const val QUICKBOOT = "android.intent.action.QUICKBOOT_POWERON"
        const val HTC_QUICKBOOT = "com.htc.intent.action.QUICKBOOT_POWERON"
        val CLEARS_ALARMS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            QUICKBOOT,
            HTC_QUICKBOOT,
        )
        val HANDLED = CLEARS_ALARMS + setOf(
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}
