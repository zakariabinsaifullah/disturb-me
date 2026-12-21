package com.devzakaria.disturbme.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.devzakaria.disturbme.core.ui.catalog.ComponentCatalog
import com.devzakaria.disturbme.feature.home.HomeRoute
import com.devzakaria.disturbme.feature.home.homeScreen
import com.devzakaria.disturbme.feature.insights.insightsScreen
import com.devzakaria.disturbme.feature.onboarding.OnboardingRoute
import com.devzakaria.disturbme.feature.onboarding.PermissionsRoute
import com.devzakaria.disturbme.feature.onboarding.onboardingScreen
import com.devzakaria.disturbme.feature.onboarding.permissionsScreen
import com.devzakaria.disturbme.feature.prayer.PrayerSettingsRoute
import com.devzakaria.disturbme.feature.prayer.prayerScreen
import com.devzakaria.disturbme.feature.prayer.prayerSettingsScreen
import com.devzakaria.disturbme.feature.rules.RuleEditorRoute
import com.devzakaria.disturbme.feature.rules.RulesRoute
import com.devzakaria.disturbme.feature.rules.ruleEditorScreen
import com.devzakaria.disturbme.feature.rules.rulesScreen
import com.devzakaria.disturbme.feature.settings.LicencesRoute
import com.devzakaria.disturbme.feature.settings.PrivacyRoute
import com.devzakaria.disturbme.feature.settings.ReliabilityRoute
import com.devzakaria.disturbme.feature.settings.SettingsLinks
import com.devzakaria.disturbme.feature.settings.settingsScreen
import com.devzakaria.disturbme.ui.debug.CatalogRoute
import com.devzakaria.disturbme.ui.debug.DebugMenuRoute

@Composable
fun DisturbMeNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startWithOnboarding: Boolean = false,
    /** The developer screens exist only when the debug menu does (debug and staging builds). */
    showDebugMenu: Boolean = false,
) {
    NavHost(
        navController = navController,
        startDestination = if (startWithOnboarding) OnboardingRoute else HomeRoute,
        modifier = modifier,
    ) {
        homeScreen(
            onFixPermissions = { navController.navigate(PermissionsRoute) },
            onOpenPrayerSettings = { navController.navigate(PrayerSettingsRoute) },
            // Straight into the editor, which first asks what the rule should do.
            onCreateRule = { navController.navigate(RuleEditorRoute()) },
        )
        prayerScreen(onOpenSettings = { navController.navigate(PrayerSettingsRoute) })
        prayerSettingsScreen()
        rulesScreen(onOpenEditor = { navController.navigate(it) })
        ruleEditorScreen(onDone = { navController.popBackStack() })
        insightsScreen()
        settingsScreen(
            SettingsLinks(
                onPrayerSettings = { navController.navigate(PrayerSettingsRoute) },
                onPermissions = { navController.navigate(PermissionsRoute) },
                onPrivacy = { navController.navigate(PrivacyRoute) },
                onLicences = { navController.navigate(LicencesRoute) },
                onReliability = { navController.navigate(ReliabilityRoute) },
            ),
        )
        onboardingScreen(
            onFinished = {
                navController.navigate(HomeRoute) { popUpTo(OnboardingRoute) { inclusive = true } }
            },
        )
        permissionsScreen()
        if (showDebugMenu) {
            composable<DebugMenuRoute> {
                DebugMenuRoute(onOpenCatalog = { navController.navigate(CatalogRoute) })
            }
            composable<CatalogRoute> { ComponentCatalog() }
        }
    }
}
