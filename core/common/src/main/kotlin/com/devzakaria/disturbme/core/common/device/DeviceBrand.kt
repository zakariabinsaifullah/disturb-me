package com.devzakaria.disturbme.core.common.device

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Phone makers whose battery savers close background apps (P9.3), the ones common in Bangladesh first.
 * Each has its own guide in the Reliability screen.
 */
enum class DeviceBrand {
    XIAOMI,
    SAMSUNG,
    OPPO_REALME,
    ONEPLUS,
    VIVO,
    TRANSSION,
    HUAWEI_HONOR,
    WALTON_SYMPHONY,
    OTHER,
    ;

    companion object {
        /** Reads [manufacturer] and [brand] the way Build reports them ("Xiaomi"/"Redmi", "TECNO", "WALTON"). */
        fun detect(manufacturer: String = Build.MANUFACTURER, brand: String = Build.BRAND): DeviceBrand {
            val names = setOf(manufacturer.lowercase(), brand.lowercase())
            fun any(vararg keys: String) = names.any { n -> keys.any { n.contains(it) } }
            return when {
                any("xiaomi", "redmi", "poco") -> XIAOMI
                any("samsung") -> SAMSUNG
                any("oppo", "realme") -> OPPO_REALME
                any("oneplus") -> ONEPLUS
                any("vivo", "iqoo") -> VIVO
                any("tecno", "infinix", "itel") -> TRANSSION
                any("huawei", "honor") -> HUAWEI_HONOR
                any("walton", "symphony") -> WALTON_SYMPHONY
                else -> OTHER
            }
        }
    }
}

/** The maker's own "autostart" or background-launch screen (P9.4), when this phone has one. */
object AutostartSettings {
    private val COMPONENTS = mapOf(
        DeviceBrand.XIAOMI to listOf(
            "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
        ),
        DeviceBrand.OPPO_REALME to listOf(
            "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
            "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
        ),
        DeviceBrand.ONEPLUS to listOf(
            "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
        ),
        DeviceBrand.VIVO to listOf(
            "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
            "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
        ),
        DeviceBrand.HUAWEI_HONOR to listOf(
            "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            "com.huawei.systemmanager" to "com.huawei.systemmanager.optimize.process.ProtectActivity",
            "com.hihonor.systemmanager" to "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        ),
        DeviceBrand.TRANSSION to listOf(
            "com.transsion.phonemaster" to "com.cyin.himgr.autostart.AutoStartActivity",
        ),
        DeviceBrand.SAMSUNG to listOf(
            "com.samsung.android.lool" to "com.samsung.android.sm.battery.ui.BatteryActivity",
            "com.samsung.android.sm" to "com.samsung.android.sm.battery.ui.BatteryActivity",
        ),
    )

    /** The first of the brand's screens this phone can open, or null. */
    fun intent(context: Context, brand: DeviceBrand): Intent? = COMPONENTS[brand].orEmpty()
        .map { (pkg, cls) -> Intent().setComponent(ComponentName(pkg, cls)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        .firstOrNull { context.packageManager.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY) != null }

    /** This app's own system page (battery, permissions), which every phone has. */
    fun appDetails(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun knownBrands(): Set<DeviceBrand> = COMPONENTS.keys
}
