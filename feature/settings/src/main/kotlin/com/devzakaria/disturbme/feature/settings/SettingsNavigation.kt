package com.devzakaria.disturbme.feature.settings

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Type-safe navigation route for the Settings screen. */
@Serializable
data object SettingsRoute

@Serializable
data object PrivacyRoute

@Serializable
data object LicencesRoute

@Serializable
data object ReliabilityRoute

/** Where Settings links out to screens owned by other features. */
data class SettingsLinks(
    val onPrayerSettings: () -> Unit = {},
    val onPermissions: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onLicences: () -> Unit = {},
    val onReliability: () -> Unit = {},
)

fun NavGraphBuilder.settingsScreen(links: SettingsLinks) {
    composable<SettingsRoute> { SettingsRoute(links) }
    composable<PrivacyRoute> { PrivacyScreen() }
    composable<LicencesRoute> { LicencesScreen() }
    composable<ReliabilityRoute> {
        com.devzakaria.disturbme.feature.settings.reliability.ReliabilityRoute(
            onFixPermissions = links.onPermissions,
            onSetLocation = links.onPrayerSettings,
        )
    }
}
