package com.devzakaria.disturbme.feature.onboarding.permission

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmDialog
import com.devzakaria.disturbme.core.designsystem.component.PermissionCard
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.feature.onboarding.PermissionItem
import com.devzakaria.disturbme.feature.onboarding.R

@get:StringRes
internal val AppPermission.titleRes: Int
    get() = when (this) {
        AppPermission.NOTIFICATIONS -> R.string.perm_notifications
        AppPermission.EXACT_ALARMS -> R.string.perm_exact_alarms
        AppPermission.USAGE_ACCESS -> R.string.perm_usage
        AppPermission.OVERLAY -> R.string.perm_overlay
        AppPermission.BATTERY -> R.string.perm_battery
    }

@get:StringRes
internal val AppPermission.descriptionRes: Int
    get() = when (this) {
        AppPermission.NOTIFICATIONS -> R.string.perm_notifications_desc
        AppPermission.EXACT_ALARMS -> R.string.perm_exact_alarms_desc
        AppPermission.USAGE_ACCESS -> R.string.perm_usage_desc
        AppPermission.OVERLAY -> R.string.perm_overlay_desc
        AppPermission.BATTERY -> R.string.perm_battery_desc
    }

internal val AppPermission.icon: ImageVector
    get() = when (this) {
        AppPermission.NOTIFICATIONS -> DmIcons.Notification
        AppPermission.EXACT_ALARMS -> DmIcons.Alarm
        AppPermission.USAGE_ACCESS -> Icons.Rounded.QueryStats
        AppPermission.OVERLAY -> Icons.Rounded.Layers
        AppPermission.BATTERY -> Icons.Rounded.BatteryChargingFull
    }

/** The brand-specific extra step for background running (P3.10); the full guide with pictures is P9.3. */
@StringRes
internal fun batteryTipFor(manufacturer: String): Int = when (manufacturer.lowercase()) {
    "xiaomi", "redmi", "poco" -> R.string.perm_battery_tip_xiaomi
    "samsung" -> R.string.perm_battery_tip_samsung
    "oppo", "realme", "oneplus" -> R.string.perm_battery_tip_oppo
    "vivo", "iqoo" -> R.string.perm_battery_tip_vivo
    else -> R.string.perm_battery_tip_generic
}

/** Asks for a permission: the runtime dialog the first time (notifications), otherwise its Settings screen. */
class PermissionRequester internal constructor(
    private val requestRuntime: (AppPermission) -> Unit,
    private val openSettings: (AppPermission) -> Unit,
    private val isRuntime: (AppPermission) -> Boolean,
) {
    private var runtimeAsked by mutableStateOf(false)

    /** The permission whose disclosure is on screen, waiting for "Continue" (P11.5). */
    var disclosing by mutableStateOf<AppPermission?>(null)
        private set

    fun request(permission: AppPermission) {
        if (permission in NEEDS_DISCLOSURE) {
            disclosing = permission
            return
        }
        proceed(permission)
    }

    /** The user read the disclosure and tapped "Continue": now open the system screen. */
    fun acceptDisclosure() {
        val permission = disclosing ?: return
        disclosing = null
        proceed(permission)
    }

    fun declineDisclosure() {
        disclosing = null
    }

    private fun proceed(permission: AppPermission) {
        if (isRuntime(permission) && !runtimeAsked) {
            runtimeAsked = true
            requestRuntime(permission)
        } else {
            // A denied runtime permission won't show its dialog again, so later taps go to Settings.
            openSettings(permission)
        }
    }
}

/**
 * Google Play's "prominent disclosure" for sensitive access: shown in the app, before the system screen,
 * saying what is read, why, and that it stays on the phone, and needing an explicit "Continue".
 */
private val NEEDS_DISCLOSURE = setOf(AppPermission.USAGE_ACCESS, AppPermission.OVERLAY)

/**
 * The requester for the permission cards. It also shows the disclosure dialog itself, so every screen that
 * asks for usage access or overlay (onboarding, the permissions screen) shows it the same way.
 */
@Composable
fun rememberPermissionRequester(
    settingsIntents: (AppPermission) -> List<Intent>,
    isRuntimePrompt: (AppPermission) -> Boolean,
    onResult: () -> Unit,
): PermissionRequester {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onResult() }
    var asked by rememberSaveable { mutableStateOf(false) }
    return remember(context) {
        PermissionRequester(
            requestRuntime = {
                asked = true
                if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.TIRAMISU
                ) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            openSettings = { permission ->
                // The first screen this phone has wins; if none exists the card simply stays as it is.
                settingsIntents(permission).firstOrNull { intent ->
                    try {
                        context.startActivity(intent)
                        true
                    } catch (_: ActivityNotFoundException) {
                        false
                    }
                }
            },
            isRuntime = { isRuntimePrompt(it) && !asked },
        )
    }.also { requester ->
        requester.disclosing?.let { permission ->
            DisclosureDialog(permission, requester::acceptDisclosure, requester::declineDisclosure)
        }
    }
}

@Composable
private fun DisclosureDialog(permission: AppPermission, onContinue: () -> Unit, onDismiss: () -> Unit) {
    val (title, body) = when (permission) {
        AppPermission.USAGE_ACCESS -> R.string.disclosure_usage_title to R.string.disclosure_usage_body
        else -> R.string.disclosure_overlay_title to R.string.disclosure_overlay_body
    }
    DmDialog(
        title = stringResource(title),
        text = stringResource(body),
        confirmText = stringResource(R.string.disclosure_continue),
        onConfirm = onContinue,
        onDismissRequest = onDismiss,
        dismissText = stringResource(R.string.disclosure_not_now),
        icon = permission.icon,
    )
}

/** The permission cards, with the "what to tap" animation while usage access is pending. */
@Composable
fun PermissionList(items: List<PermissionItem>, onRequest: (AppPermission) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md)) {
        val usagePending = items.any { it.permission == AppPermission.USAGE_ACCESS && !it.granted }
        if (usagePending) HowToToggle(Modifier.fillMaxWidth())
        items.forEach { item ->
            PermissionCard(
                title = stringResource(item.permission.titleRes),
                description = stringResource(item.permission.descriptionRes),
                icon = item.permission.icon,
                granted = item.granted,
                onGrant = { onRequest(item.permission) },
            )
            if (item.permission == AppPermission.BATTERY && !item.granted) {
                Text(
                    stringResource(batteryTipFor(Build.MANUFACTURER)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
