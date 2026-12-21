package com.devzakaria.disturbme.engine.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Runs the monitor only while some enabled rule needs it (an app limit): no rules, no battery cost. */
@Singleton
class MonitorKeeper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val rules: RuleRepository,
) {
    fun start(scope: CoroutineScope) {
        rules.observeRules()
            .map { all -> all.any(::needsMonitor) }
            .distinctUntilChanged()
            .onEach { needed -> if (needed) ensureRunning() else stop() }
            .launchIn(scope)
    }

    suspend fun ensureRunningIfNeeded() {
        if (rules.getEnabledRules().any(::needsMonitor)) ensureRunning()
    }

    private fun ensureRunning() {
        runCatching { ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java)) }
    }

    private fun stop() {
        context.stopService(Intent(context, MonitorService::class.java))
    }

    private fun needsMonitor(rule: Rule) = rule.enabled && rule.trigger is Trigger.AppLimit
}

/** P6.14: start the monitor again after a reboot or an app update. */
@AndroidEntryPoint
class MonitorBootReceiver : BroadcastReceiver() {
    @Inject lateinit var keeper: MonitorKeeper

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in BOOT_ACTIONS) return
        val pending = goAsync()
        scope.launch {
            try {
                keeper.ensureRunningIfNeeded()
            } finally {
                pending.finish()
            }
        }
    }
}

private val BOOT_ACTIONS = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    "android.intent.action.QUICKBOOT_POWERON",
    "com.htc.intent.action.QUICKBOOT_POWERON",
)
