package com.devzakaria.disturbme.core.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt

@Immutable
data class PrayerStripItem(
    val waqt: Waqt,
    /** Already formatted for the user's digits and clock style, e.g. "৪:০৫". */
    val time: String,
    val status: PrayerStatus,
)

private const val PULSE_MIN_SCALE = 0.85f
private const val PULSE_MS = 1_100

/** Today's five prayers with a check-in dot each. Tap a past or current prayer to check in. */
@Composable
fun PrayerStrip(items: List<PrayerStripItem>, onItemClick: (Waqt) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            PrayerStripCell(item, onClick = { onItemClick(item.waqt) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PrayerStripCell(item: PrayerStripItem, onClick: () -> Unit, modifier: Modifier) {
    val isCurrent = item.status == PrayerStatus.CURRENT
    val name = stringResource(item.waqt.labelRes)
    val statusText = stringResource(item.status.labelRes)
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = item.status != PrayerStatus.UPCOMING,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$name ${item.time}, $statusText"
        },
        shape = MaterialTheme.shapes.medium,
        color = if (isCurrent) colors.primaryContainer else Color.Transparent,
        border = if (isCurrent) BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)) else null,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                item.waqt.icon,
                contentDescription = null,
                tint = if (isCurrent) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Text(
                name,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) colors.onPrimaryContainer else colors.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                item.time,
                style = DmTheme.typography.timerSmall.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            StatusDot(item.status)
        }
    }
}

@Composable
private fun StatusDot(status: PrayerStatus) {
    val ext = DmTheme.colors
    val colors = MaterialTheme.colorScheme
    val dotModifier = Modifier.size(18.dp).clip(CircleShape)
    when (status) {
        PrayerStatus.UPCOMING -> Box(dotModifier.border(1.5.dp, colors.outline, CircleShape))

        PrayerStatus.CURRENT -> {
            val scale = if (DmTheme.reducedMotion) {
                1f
            } else {
                val pulse = rememberInfiniteTransition(label = "currentPulse")
                val value by pulse.animateFloat(
                    initialValue = PULSE_MIN_SCALE,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse),
                    label = "pulseScale",
                )
                value
            }
            Box(
                dotModifier.scale(
                    scale,
                ).border(2.dp, colors.primary, CircleShape).padding(4.dp).clip(CircleShape).background(colors.primary),
            )
        }

        PrayerStatus.ON_TIME -> IconDot(DmIcons.Check, ext.success, dotModifier)

        PrayerStatus.LATE -> IconDot(DmIcons.Check, ext.warning, dotModifier)

        PrayerStatus.MISSED -> IconDot(DmIcons.Close, ext.danger, dotModifier)

        PrayerStatus.UNMARKED -> Box(
            dotModifier.border(1.5.dp, colors.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(width = 8.dp, height = 2.dp).background(colors.outline))
        }
    }
}

@Composable
private fun IconDot(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier) {
    Box(modifier.background(color), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
    }
}
