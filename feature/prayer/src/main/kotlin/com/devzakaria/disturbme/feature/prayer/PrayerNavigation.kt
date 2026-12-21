package com.devzakaria.disturbme.feature.prayer

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.devzakaria.disturbme.feature.prayer.settings.PrayerSettingsRoute
import kotlinx.serialization.Serializable

@Serializable
data object PrayerRoute

/** Location, method, adjustments and the private pause. */
@Serializable
data object PrayerSettingsRoute

fun NavGraphBuilder.prayerScreen(onOpenSettings: () -> Unit) {
    composable<PrayerRoute> { PrayerRoute(onOpenSettings = onOpenSettings) }
}

fun NavGraphBuilder.prayerSettingsScreen() {
    composable<PrayerSettingsRoute> { PrayerSettingsRoute() }
}
