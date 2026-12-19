package com.devzakaria.disturbme.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.devzakaria.disturbme.R
import com.devzakaria.disturbme.feature.home.HomeRoute
import com.devzakaria.disturbme.feature.insights.InsightsRoute
import com.devzakaria.disturbme.feature.prayer.PrayerRoute
import com.devzakaria.disturbme.feature.rules.RulesRoute
import kotlin.reflect.KClass

/** The four bottom-navigation tabs, in display order. */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(HomeRoute, HomeRoute::class, R.string.tab_home, Icons.Rounded.Home, Icons.Outlined.Home),
    PRAYER(PrayerRoute, PrayerRoute::class, R.string.tab_prayer, Icons.Rounded.Mosque, Icons.Outlined.Mosque),
    RULES(RulesRoute, RulesRoute::class, R.string.tab_rules, Icons.Rounded.Tune, Icons.Outlined.Tune),
    INSIGHTS(
        InsightsRoute,
        InsightsRoute::class,
        R.string.tab_insights,
        Icons.Rounded.Insights,
        Icons.Outlined.Insights,
    ),
}
