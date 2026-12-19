package com.devzakaria.disturbme.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.devzakaria.disturbme.feature.home.HomeRoute
import com.devzakaria.disturbme.feature.home.homeScreen
import com.devzakaria.disturbme.feature.insights.insightsScreen
import com.devzakaria.disturbme.feature.onboarding.onboardingScreen
import com.devzakaria.disturbme.feature.prayer.prayerScreen
import com.devzakaria.disturbme.feature.rules.rulesScreen
import com.devzakaria.disturbme.feature.settings.settingsScreen
import com.devzakaria.disturbme.ui.debug.DebugMenuRoute
import com.devzakaria.disturbme.ui.debug.DebugMenuScreen

@Composable
fun DisturbMeNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
    ) {
        homeScreen()
        prayerScreen()
        rulesScreen()
        insightsScreen()
        settingsScreen()
        // Shown on first launch once Phase 3 adds the "onboarding done" setting.
        onboardingScreen()
        composable<DebugMenuRoute> { DebugMenuScreen() }
    }
}
