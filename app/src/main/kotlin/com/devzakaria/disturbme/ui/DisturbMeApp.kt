package com.devzakaria.disturbme.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.devzakaria.disturbme.R
import com.devzakaria.disturbme.core.designsystem.component.DmBottomBar
import com.devzakaria.disturbme.core.designsystem.component.DmBottomBarItem
import com.devzakaria.disturbme.core.designsystem.component.DmTopBar
import com.devzakaria.disturbme.feature.onboarding.OnboardingRoute
import com.devzakaria.disturbme.feature.onboarding.PermissionsRoute
import com.devzakaria.disturbme.feature.prayer.PrayerSettingsRoute
import com.devzakaria.disturbme.feature.rules.R as RulesR
import com.devzakaria.disturbme.feature.rules.RuleEditorRoute
import com.devzakaria.disturbme.feature.settings.LicencesRoute
import com.devzakaria.disturbme.feature.settings.PrivacyRoute
import com.devzakaria.disturbme.feature.settings.R as SettingsR
import com.devzakaria.disturbme.feature.settings.ReliabilityRoute
import com.devzakaria.disturbme.feature.settings.SettingsRoute
import com.devzakaria.disturbme.navigation.DisturbMeNavHost
import com.devzakaria.disturbme.navigation.TopLevelDestination
import com.devzakaria.disturbme.ui.debug.CatalogRoute
import com.devzakaria.disturbme.ui.debug.DebugMenuRoute

/** The app shell: top bar, the four bottom tabs and the navigation host. */
@Composable
fun DisturbMeApp(
    showDebugMenu: Boolean,
    modifier: Modifier = Modifier,
    startWithOnboarding: Boolean = false,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = TopLevelDestination.entries.firstOrNull { destination.isOn(it) }
    // Onboarding draws its own header and has no tabs.
    val inOnboarding = destination?.hasRoute(OnboardingRoute::class) == true ||
        (destination == null && startWithOnboarding)

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (!inOnboarding) {
                DisturbMeTopBar(
                    title = stringResource(
                        if (destination?.hasRoute(RuleEditorRoute::class) == true) {
                            if (backStackEntry?.toRoute<RuleEditorRoute>()?.isNew == true) {
                                RulesR.string.editor_new_title
                            } else {
                                RulesR.string.editor_edit_title
                            }
                        } else {
                            destination.titleRes(currentTab)
                        },
                    ),
                    isTopLevel = currentTab != null,
                    showDebugMenu = showDebugMenu,
                    onBack = { navController.navigateUp() },
                    onOpenDebugMenu = { navController.navigate(DebugMenuRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                )
            }
        },
        bottomBar = {
            if (currentTab != null) {
                DisturbMeBottomBar(
                    currentTab = currentTab,
                    onTabSelected = { navController.navigateToTab(it) },
                )
            }
        },
    ) { padding ->
        DisturbMeNavHost(
            navController = navController,
            startWithOnboarding = startWithOnboarding,
            modifier = if (inOnboarding) Modifier else Modifier.padding(padding),
        )
    }
}

@Composable
private fun DisturbMeTopBar(
    title: String,
    isTopLevel: Boolean,
    showDebugMenu: Boolean,
    onBack: () -> Unit,
    onOpenDebugMenu: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    DmTopBar(
        title = title,
        onBack = if (isTopLevel) null else onBack,
        actions = {
            if (isTopLevel) {
                if (showDebugMenu) {
                    IconButton(onClick = onOpenDebugMenu) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = stringResource(R.string.debug_menu_title),
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                    )
                }
            }
        },
    )
}

@Composable
private fun DisturbMeBottomBar(currentTab: TopLevelDestination, onTabSelected: (TopLevelDestination) -> Unit) {
    DmBottomBar {
        TopLevelDestination.entries.forEach { tab ->
            DmBottomBarItem(
                label = stringResource(tab.label),
                selected = tab == currentTab,
                onClick = { onTabSelected(tab) },
                selectedIcon = tab.selectedIcon,
                unselectedIcon = tab.unselectedIcon,
                modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
            )
        }
    }
}

private fun NavDestination?.isOn(tab: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true

private fun NavDestination?.titleRes(tab: TopLevelDestination?): Int = when {
    tab != null -> tab.label
    this?.hasRoute(SettingsRoute::class) == true -> R.string.action_settings
    this?.hasRoute(PrivacyRoute::class) == true -> SettingsR.string.privacy_title
    this?.hasRoute(LicencesRoute::class) == true -> SettingsR.string.licences_title
    this?.hasRoute(ReliabilityRoute::class) == true -> SettingsR.string.rel_title
    this?.hasRoute(DebugMenuRoute::class) == true -> R.string.debug_menu_title
    this?.hasRoute(CatalogRoute::class) == true -> R.string.debug_tool_components
    this?.hasRoute(PermissionsRoute::class) == true -> R.string.permissions_title
    this?.hasRoute(PrayerSettingsRoute::class) == true -> R.string.prayer_settings_title
    else -> R.string.app_name
}

/** Switches tabs like a bottom bar should: one copy of each tab, state saved and restored. */
private fun NavHostController.navigateToTab(tab: TopLevelDestination) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
