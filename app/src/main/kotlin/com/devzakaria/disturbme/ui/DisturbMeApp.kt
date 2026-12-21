package com.devzakaria.disturbme.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import com.devzakaria.disturbme.core.designsystem.component.DmBrandTopBar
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
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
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
                    // Through the back dispatcher, so screens with a BackHandler (the rule editor's "Discard
                    // changes?") see the top-bar arrow too.
                    onBack = { backDispatcher?.onBackPressed() ?: navController.navigateUp() },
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
            showDebugMenu = showDebugMenu,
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
    if (!isTopLevel) {
        DmTopBar(title = title, onBack = onBack)
        return
    }
    // The main tabs show the brand: logo and name on the left, settings (and the debug menu) on the right.
    DmBrandTopBar(
        name = stringResource(R.string.app_name),
        logo = { AppLogo() },
        actions = {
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
        },
    )
}

/**
 * The launcher icon as a small badge. The icon's art lives in the central 66 of its 108 units (the adaptive
 * safe zone), so it is drawn larger than the badge and clipped, the way a launcher shows it.
 */
@Composable
private fun AppLogo() {
    Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.requiredSize(LOGO_ART))
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(LOGO_ART))
    }
}

private val LOGO_ART = 50.dp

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
