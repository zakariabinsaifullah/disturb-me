package com.devzakaria.disturbme.engine.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.engine.rules.DisturbDispatcher
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** An alarm went off: check the rule is still on and show its disturb. */
@AndroidEntryPoint
class DisturbAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var rules: RuleRepository

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var dispatcher: DisturbDispatcher

    @Inject lateinit var sync: ScheduleSync

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val disturb = intent.getDisturb() ?: return
        val pending = goAsync()
        scope.launch {
            try {
                sync.markFired(disturb)
                val rule = rules.getRule(disturb.ruleId) ?: return@launch
                dispatcher.fire(rule, disturb, settings.pauses.first())
            } finally {
                pending.finish()
            }
        }
    }
}
