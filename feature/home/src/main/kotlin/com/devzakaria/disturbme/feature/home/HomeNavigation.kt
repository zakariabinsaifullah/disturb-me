package com.devzakaria.disturbme.feature.home

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Type-safe navigation route for the Today screen. */
@Serializable
data object HomeRoute

fun NavGraphBuilder.homeScreen(
    onFixPermissions: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onCreateRule: () -> Unit = {},
) {
    composable<HomeRoute> {
        HomeRoute(
            onFixPermissions = onFixPermissions,
            onOpenPrayerSettings = onOpenPrayerSettings,
            onCreateRule = onCreateRule,
        )
    }
}
