package com.devzakaria.disturbme.feature.prayer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.ui.PlaceholderScreen

@Composable
internal fun PrayerScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.feature_prayer_title),
        icon = Icons.Rounded.Mosque,
        phase = 4,
        modifier = modifier,
    )
}
