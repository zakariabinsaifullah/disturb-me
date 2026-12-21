package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.R
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme

/** One permission in onboarding: why we need it, and an Allow button that turns into a green tick. */
@Composable
fun PermissionCard(
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val success = DmTheme.colors.success
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    DmCard(
        modifier = modifier,
        // The ones still to do stand out; done ones go quiet (their green check says enough).
        containerColor = if (granted) {
            colors.surfaceContainerLowest
        } else {
            colors.primaryContainer
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (granted) success.copy(alpha = 0.18f) else colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = if (granted) success else colors.primary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = type.titleMedium, color = colors.onSurface)
                Text(description, style = type.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        AnimatedContent(
            targetState = granted,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
            modifier = Modifier.align(Alignment.End),
            label = "permissionState",
        ) { isGranted ->
            if (isGranted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    Icon(DmIcons.Check, contentDescription = null, tint = success)
                    Text(stringResource(R.string.dm_permission_granted), style = type.labelLarge, color = success)
                }
            } else {
                DmButton(
                    text = stringResource(R.string.dm_permission_allow),
                    onClick = onGrant,
                    style = DmButtonStyle.Tonal,
                )
            }
        }
    }
}
