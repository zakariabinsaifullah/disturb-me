package com.devzakaria.disturbme.feature.settings.reliability

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.common.device.AutostartSettings
import com.devzakaria.disturbme.core.common.device.DeviceBrand
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.i18n.formatCountdown
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.durationText
import com.devzakaria.disturbme.core.ui.formatTime
import com.devzakaria.disturbme.engine.scheduler.TestOutcome
import com.devzakaria.disturbme.feature.settings.R

@Composable
internal fun ReliabilityRoute(
    onFixPermissions: () -> Unit,
    onSetLocation: () -> Unit,
    viewModel: ReliabilityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Back from a system settings screen: read permissions and alarms again.
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val autostart = remember(state.brand) { AutostartSettings.intent(context, state.brand) }
    ReliabilityScreen(
        state = state,
        actions = ReliabilityActions(
            onFixPermissions = onFixPermissions,
            onCheckNow = viewModel::checkNow,
            onTest = viewModel::startTest,
            onAutostart = autostart?.let { { context.open(it) } },
            onAppSettings = { context.open(AutostartSettings.appDetails(context)) },
            onSetLocation = onSetLocation,
            onAllowExact = { context.open(exactAlarmSettings(context)) },
            onAllowFullScreen = { context.open(fullScreenSettings(context)) },
        ),
    )
}

data class ReliabilityActions(
    val onFixPermissions: () -> Unit = {},
    val onCheckNow: () -> Unit = {},
    val onTest: () -> Unit = {},
    /** Null when this phone has no maker autostart screen we know. */
    val onAutostart: (() -> Unit)? = null,
    val onAppSettings: () -> Unit = {},
    val onSetLocation: () -> Unit = {},
    val onAllowExact: () -> Unit = {},
    val onAllowFullScreen: () -> Unit = {},
)

@Composable
internal fun ReliabilityScreen(state: ReliabilityUiState, actions: ReliabilityActions, modifier: Modifier = Modifier) {
    if (state.loading) return
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md),
    ) {
        Text(stringResource(R.string.rel_intro), style = MaterialTheme.typography.bodyMedium)
        StatusCard(state, actions)
        TestCard(state, actions.onTest)
        GuideCard(state.brand, actions)
    }
}

@Composable
private fun StatusCard(state: ReliabilityUiState, actions: ReliabilityActions) {
    DmCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val permsOk = state.missingPermissions == 0
            StatusLine(
                ok = permsOk,
                text = if (permsOk) {
                    stringResource(R.string.rel_permissions_ok)
                } else {
                    val n = state.missingPermissions
                    pluralStringResource(R.plurals.rel_permissions_missing, n, n)
                },
                action = if (permsOk) null else stringResource(R.string.rel_fix) to actions.onFixPermissions,
            )
            AlarmStatus(state, actions)
            state.healed?.let {
                Text(
                    if (it == 0) {
                        stringResource(R.string.rel_healed_none)
                    } else {
                        pluralStringResource(R.plurals.rel_healed, it, it)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (state.needsMonitor) {
                StatusLine(
                    ok = state.monitorRunning,
                    text = stringResource(
                        if (state.monitorRunning) R.string.rel_monitor_on else R.string.rel_monitor_off,
                    ),
                )
            }
            if (!state.fullScreenAllowed) {
                StatusLine(
                    ok = false,
                    text = stringResource(R.string.rel_full_screen_off),
                    action = stringResource(R.string.rel_allow) to actions.onAllowFullScreen,
                )
            }
            val last = state.record.lastWatchdogAt
            StatusLine(
                ok = last != null,
                neutral = last == null,
                text = last?.let { stringResource(R.string.rel_watchdog, formatTime(it, use24Hour = false)) }
                    ?: stringResource(R.string.rel_watchdog_never),
            )
        }
    }
}

/** How many reminders are set, and the one thing to fix if they can't be (no place, no exact alarms, lost). */
@Composable
private fun AlarmStatus(state: ReliabilityUiState, actions: ReliabilityActions) {
    when {
        state.needsLocation -> StatusLine(
            ok = false,
            text = stringResource(R.string.rel_needs_location),
            action = stringResource(R.string.rel_set_place) to actions.onSetLocation,
        )

        !state.canBeExact -> StatusLine(
            ok = false,
            text = pluralStringResource(R.plurals.rel_alarms, state.alarmsSet, state.alarmsSet) + ". " +
                stringResource(R.string.rel_alarms_inexact),
            action = stringResource(R.string.rel_allow_exact) to actions.onAllowExact,
        )

        else -> StatusLine(
            ok = state.alarmsMissing == 0,
            text = buildList {
                add(pluralStringResource(R.plurals.rel_alarms, state.alarmsSet, state.alarmsSet))
                if (state.alarmsMissing > 0) {
                    val n = state.alarmsMissing
                    add(pluralStringResource(R.plurals.rel_alarms_missing, n, n))
                }
            }.joinToString(". "),
            action = stringResource(R.string.rel_check_now) to actions.onCheckNow,
        )
    }
}

/** The test alarm and its verdict. */
@Composable
private fun TestCard(state: ReliabilityUiState, onTest: () -> Unit) {
    val record = state.record
    val outcome = record.testOutcome(state.now)
    DmCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.rel_test_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.rel_test_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (outcome) {
                TestOutcome.WAITING -> {
                    val due = record.testScheduledFor?.epochSecond ?: state.now.epochSecond
                    val left = (due - state.now.epochSecond).coerceAtLeast(0)
                    val countdown = formatCountdown(left, currentDigitStyle())
                    StatusLine(ok = true, neutral = true, text = stringResource(R.string.rel_test_waiting, countdown))
                }

                TestOutcome.ON_TIME -> {
                    val s = record.testDelaySeconds?.toInt() ?: 0
                    StatusLine(ok = true, text = pluralStringResource(R.plurals.rel_test_on_time, s, s))
                }

                TestOutcome.LATE -> StatusLine(
                    ok = false,
                    text = stringResource(
                        R.string.rel_test_late,
                        durationText((record.testDelaySeconds ?: 0) * MILLIS_PER_SECOND),
                    ),
                )

                TestOutcome.MISSED -> StatusLine(ok = false, text = stringResource(R.string.rel_test_missed))

                TestOutcome.NOT_RUN -> Unit
            }
            DmButton(
                stringResource(R.string.rel_test_start),
                onTest,
                Modifier.fillMaxWidth(),
                enabled = outcome != TestOutcome.WAITING,
            )
        }
    }
}

/** P9.3 / P9.4: what to change on this make of phone, with a button straight to the right screen. */
@Composable
private fun GuideCard(brand: DeviceBrand, actions: ReliabilityActions) {
    DmCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                brand.nameRes?.let { stringResource(R.string.rel_guide_title, stringResource(it)) }
                    ?: stringResource(R.string.rel_guide_title_other),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(brand.guideRes), style = MaterialTheme.typography.bodyMedium)
            actions.onAutostart?.let {
                DmButton(stringResource(R.string.rel_open_autostart), it, Modifier.fillMaxWidth())
            }
            DmButton(
                stringResource(R.string.rel_open_app_settings),
                actions.onAppSettings,
                Modifier.fillMaxWidth(),
                style = DmButtonStyle.Tonal,
            )
        }
    }
}

@Composable
private fun StatusLine(ok: Boolean, text: String, neutral: Boolean = false, action: Pair<String, () -> Unit>? = null) {
    val (icon, tint) = when {
        neutral -> Icons.Rounded.Info to MaterialTheme.colorScheme.onSurfaceVariant
        ok -> Icons.Rounded.CheckCircle to DmTheme.colors.success
        else -> Icons.Rounded.ErrorOutline to DmTheme.colors.danger
    }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            // Text buttons have inner padding; pull this one back so its label lines up with the text above.
            action?.let { (label, onClick) ->
                DmButton(label, onClick, Modifier.offset(x = (-12).dp), style = DmButtonStyle.Text)
            }
        }
    }
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // The maker removed that screen in this version; the app settings button still works.
    } catch (_: SecurityException) {
        // Some makers protect their screens from other apps.
    }
}

private val DeviceBrand.nameRes: Int?
    get() = when (this) {
        DeviceBrand.XIAOMI -> R.string.brand_xiaomi
        DeviceBrand.SAMSUNG -> R.string.brand_samsung
        DeviceBrand.OPPO_REALME -> R.string.brand_oppo
        DeviceBrand.ONEPLUS -> R.string.brand_oneplus
        DeviceBrand.VIVO -> R.string.brand_vivo
        DeviceBrand.TRANSSION -> R.string.brand_transsion
        DeviceBrand.HUAWEI_HONOR -> R.string.brand_huawei
        DeviceBrand.WALTON_SYMPHONY -> R.string.brand_walton
        DeviceBrand.OTHER -> null
    }

private val DeviceBrand.guideRes: Int
    get() = when (this) {
        DeviceBrand.XIAOMI -> R.string.guide_xiaomi
        DeviceBrand.SAMSUNG -> R.string.guide_samsung
        DeviceBrand.OPPO_REALME -> R.string.guide_oppo
        DeviceBrand.ONEPLUS -> R.string.guide_oneplus
        DeviceBrand.VIVO -> R.string.guide_vivo
        DeviceBrand.TRANSSION -> R.string.guide_transsion
        DeviceBrand.HUAWEI_HONOR -> R.string.guide_huawei
        DeviceBrand.WALTON_SYMPHONY -> R.string.guide_walton
        DeviceBrand.OTHER -> R.string.guide_other
    }

private const val MILLIS_PER_SECOND = 1_000L

private fun exactAlarmSettings(context: Context): Intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null))
} else {
    AutostartSettings.appDetails(context)
}

private fun fullScreenSettings(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.fromParts("package", context.packageName, null))
    } else {
        AutostartSettings.appDetails(context)
    }
