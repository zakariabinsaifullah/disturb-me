package com.devzakaria.disturbme.feature.insights

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.ui.PlaceholderScreen

@Composable
internal fun InsightsScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.feature_insights_title),
        icon = Icons.Rounded.Insights,
        phase = 8,
        modifier = modifier,
    )
}
