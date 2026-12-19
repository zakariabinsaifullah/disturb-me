package com.devzakaria.disturbme.feature.onboarding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.ui.PlaceholderScreen

@Composable
internal fun OnboardingScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.feature_onboarding_title),
        icon = Icons.Rounded.WavingHand,
        phase = 3,
        modifier = modifier,
    )
}
