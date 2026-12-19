package com.devzakaria.disturbme.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.ui.PlaceholderScreen

@Composable
internal fun SettingsScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.feature_settings_title),
        icon = Icons.Rounded.Settings,
        phase = 8,
        modifier = modifier,
    )
}
