package com.devzakaria.disturbme.feature.insights

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Type-safe navigation route for the Insights screen. */
@Serializable
data object InsightsRoute

fun NavGraphBuilder.insightsScreen() {
    composable<InsightsRoute> {
        InsightsScreen()
    }
}
