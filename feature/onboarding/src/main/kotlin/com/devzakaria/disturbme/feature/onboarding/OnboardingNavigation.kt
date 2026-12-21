package com.devzakaria.disturbme.feature.onboarding

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.devzakaria.disturbme.feature.onboarding.permission.PermissionHubRoute
import kotlinx.serialization.Serializable

/** First-run flow: language, goals, prayer setup, permissions, first rules. */
@Serializable
data object OnboardingRoute

/** Permissions screen opened from the Home warning (P3.13). */
@Serializable
data object PermissionsRoute

fun NavGraphBuilder.onboardingScreen(onFinished: () -> Unit) {
    composable<OnboardingRoute> { OnboardingRoute(onFinished = onFinished) }
}

fun NavGraphBuilder.permissionsScreen() {
    composable<PermissionsRoute> { PermissionHubRoute() }
}
