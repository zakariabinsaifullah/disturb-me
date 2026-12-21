package com.devzakaria.disturbme.feature.onboarding.permission

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.feature.onboarding.R

private const val LOOP_MS = 2_400

/**
 * A tiny looping picture of the Settings row the user will see: a finger taps the Disturb Me switch and it
 * turns on. Shows the static "on" picture when animations are off.
 */
@Composable
internal fun HowToToggle(modifier: Modifier = Modifier) {
    val progress = if (DmTheme.reducedMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "howTo")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = LOOP_MS
                    0f at 0 using LinearEasing
                    0f at 900
                    1f at 1_200
                    1f at LOOP_MS
                },
                RepeatMode.Restart,
            ),
            label = "toggle",
        )
        value
    }
    val colors = MaterialTheme.colorScheme
    DmCard(modifier, containerColor = colors.surfaceContainer) {
        Text(
            stringResource(R.string.perm_howto_title),
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary,
        )
        Text(
            stringResource(R.string.perm_howto_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        FakeSettingsRow(progress)
    }
}

@Composable
private fun FakeSettingsRow(progress: Float) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLowest)
            .padding(12.dp)
            .clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(28.dp).clip(MaterialTheme.shapes.small).background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                DmIcons.Crescent,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text("Disturb Me", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Box(Modifier.width(72.dp).height(6.dp).clip(CircleShape).background(colors.outline.copy(alpha = 0.4f)))
        }
        FakeSwitch(progress)
    }
}

@Composable
private fun FakeSwitch(progress: Float) {
    val colors = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .width(44.dp)
                .height(24.dp)
                .clip(CircleShape)
                .background(lerp(colors.surfaceContainerHighest, colors.primary, progress)),
        )
        Box(
            Modifier
                .offset(x = (4 + 20 * progress).dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(lerp(colors.outline, colors.onPrimary, progress)),
        )
        // The "finger": a soft ring centred on the switch that fades as it flips (it used to hang below it).
        Box(
            Modifier
                .offset(x = 11.dp)
                .size(22.dp)
                .alpha(if (progress < 1f) 0.25f else 0f)
                .clip(CircleShape)
                .background(colors.onSurface),
        )
    }
}
