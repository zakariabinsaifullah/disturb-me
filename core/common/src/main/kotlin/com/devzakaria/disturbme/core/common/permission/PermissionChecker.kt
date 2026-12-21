package com.devzakaria.disturbme.core.common.permission

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.content.ContextCompat
import com.devzakaria.disturbme.core.model.AppPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Checks each [AppPermission] and builds the Settings screen that grants it. */
@Singleton
class PermissionChecker @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun isGranted(permission: AppPermission): Boolean = when (permission) {
        AppPermission.NOTIFICATIONS -> notificationsGranted()

        AppPermission.EXACT_ALARMS -> exactAlarmsGranted()

        AppPermission.USAGE_ACCESS -> usageAccessGranted()

        AppPermission.OVERLAY -> Settings.canDrawOverlays(context)

        AppPermission.BATTERY -> context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)
    }

    fun granted(): Set<AppPermission> = AppPermission.entries.filter(::isGranted).toSet()

    /** True when this permission is a runtime dialog rather than a Settings screen. */
    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    fun isRuntimePrompt(permission: AppPermission): Boolean =
        permission == AppPermission.NOTIFICATIONS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /**
     * Settings screens for [permission], best first: this app's own page for that setting, then the general
     * page for it, then the app's details page. Try them in order; some phones lack the specific ones.
     */
    fun settingsIntents(permission: AppPermission): List<Intent> {
        val pkg = Uri.fromParts("package", context.packageName, null)
        val intent = when (permission) {
            AppPermission.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

            AppPermission.EXACT_ALARMS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)
            } else {
                appDetails(pkg)
            }

            // Many phones open the app's own toggle when given the package; others show the full list.
            AppPermission.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, pkg)

            AppPermission.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg)

            // The list screen needs no extra permission (Play restricts REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).
            AppPermission.BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }
        return listOf(intent, Intent(intent.action), appDetails(pkg)).map { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    }

    private fun appDetails(pkg: Uri) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)

    private fun notificationsGranted(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun exactAlarmsGranted(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    @Suppress("DEPRECATION") // checkOpNoThrow is the only option below Android 10.
    private fun usageAccessGranted(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
