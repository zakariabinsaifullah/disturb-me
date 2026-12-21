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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

/**
 * Today's five prayers, one per row: icon, name (with its check-in status once there is one), time, and a
 * round check-circle on the right. Tap a past or current prayer to check in; the current one is highlighted.
 */
@Composable
fun PrayerStrip(items: List<PrayerStripItem>, onItemClick: (Waqt) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEach { item -> PrayerRow(item, onClick = { onItemClick(item.waqt) }) }
    }
}

@Composable
private fun PrayerRow(item: PrayerStripItem, onClick: () -> Unit) {
    val isCurrent = item.status == PrayerStatus.CURRENT
    val upcoming = item.status == PrayerStatus.UPCOMING
    val name = stringResource(item.waqt.labelRes)
    val statusText = stringResource(item.status.labelRes)
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = !upcoming,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = "$name ${item.time}, $statusText" },
        shape = MaterialTheme.shapes.medium,
        color = if (isCurrent) colors.primaryContainer else Color.Transparent,
        border = if (isCurrent) BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                item.waqt.icon,
                contentDescription = null,
                tint = if (isCurrent) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1,
                )
                // Status under the name only when it says something (not for prayers still to come).
                if (!upcoming) {
                    Text(
                        statusText.replaceFirstChar { it.titlecase() },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor(item.status),
                        maxLines = 1,
                    )
                }
            }
            Text(
                item.time,
                style = DmTheme.typography.timerSmall.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                color = if (upcoming) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 1,
            )
            StatusDot(item.status)
        }
    }
}

@Composable
private fun statusColor(status: PrayerStatus): Color = when (status) {
    PrayerStatus.ON_TIME -> DmTheme.colors.success
    PrayerStatus.LATE -> DmTheme.colors.warning
    PrayerStatus.MISSED -> DmTheme.colors.danger
    PrayerStatus.CURRENT -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun StatusDot(status: PrayerStatus) {
    val ext = DmTheme.colors
    val colors = MaterialTheme.colorScheme
    val dotModifier = Modifier.size(26.dp).clip(CircleShape)
    when (status) {
        PrayerStatus.UPCOMING -> Box(dotModifier.border(2.dp, colors.outlineVariant, CircleShape))

        PrayerStatus.CURRENT -> {
            // The value is read in the draw phase (graphicsLayer), so the pulse redraws only this dot instead of
            // recomposing the strip every frame.
            val scale: State<Float> = if (DmTheme.reducedMotion) {
                remember { mutableFloatStateOf(1f) }
            } else {
                rememberInfiniteTransition(label = "currentPulse").animateFloat(
                    initialValue = PULSE_MIN_SCALE,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse),
                    label = "pulseScale",
                )
            }
            Box(
                dotModifier
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .border(2.dp, colors.primary, CircleShape)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }

        PrayerStatus.ON_TIME -> IconDot(DmIcons.Check, ext.success, dotModifier)

        PrayerStatus.LATE -> IconDot(DmIcons.Check, ext.warning, dotModifier)

        PrayerStatus.MISSED -> IconDot(DmIcons.Close, ext.danger, dotModifier)

        // Past, not answered yet: an empty circle waiting for a tap.
        PrayerStatus.UNMARKED -> Box(dotModifier.border(2.dp, colors.outline, CircleShape))
    }
}

@Composable
private fun IconDot(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier) {
    Box(modifier.background(color), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}
