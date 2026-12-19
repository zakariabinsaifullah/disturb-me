package com.devzakaria.disturbme.feature.prayer

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Type-safe navigation route for the Prayer screen. */
@Serializable
data object PrayerRoute

fun NavGraphBuilder.prayerScreen() {
    composable<PrayerRoute> {
        PrayerScreen()
    }
}
