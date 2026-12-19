package com.devzakaria.disturbme.feature.rules

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Type-safe navigation route for the Rules screen. */
@Serializable
data object RulesRoute

fun NavGraphBuilder.rulesScreen() {
    composable<RulesRoute> {
        RulesScreen()
    }
}
