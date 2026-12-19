package com.devzakaria.disturbme.feature.rules

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.ui.PlaceholderScreen

@Composable
internal fun RulesScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.feature_rules_title),
        icon = Icons.Rounded.Tune,
        phase = 8,
        modifier = modifier,
    )
}
