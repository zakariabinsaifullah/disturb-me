package com.devzakaria.disturbme.core.common.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Telephony
import android.telecom.TelecomManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** An app the user can launch, for pickers and usage lists. */
data class LaunchableApp(val packageName: String, val label: String)

/**
 * Installed apps. Android 11+ only reveals what the manifest's <queries> allow: the preset packages, plus every
 * app with a launcher icon (an intent query, so no QUERY_ALL_PACKAGES, which Play restricts).
 */
class InstalledApps @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val pm get() = context.packageManager

    fun isInstalled(packageName: String): Boolean = try {
        pm.getApplicationInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun installedOf(packages: List<String>): List<String> = packages.filter(::isInstalled)

    /** The app's name as the launcher shows it, or null if it isn't installed. */
    fun label(packageName: String): String? = try {
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    fun icon(packageName: String): Drawable? = try {
        pm.getApplicationIcon(packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    /** Every app with a launcher icon, sorted by name (for the app picker, P6.10). */
    fun launchable(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != context.packageName }
            .mapNotNull { pkg -> label(pkg)?.let { LaunchableApp(pkg, it) } }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Apps that must keep working during a cover: the default dialer and SMS app (P5.11). Read each time because
     * the user can change them.
     */
    fun alwaysAllowed(): Set<String> = setOfNotNull(
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage,
        Telephony.Sms.getDefaultSmsPackage(context),
    )
}
