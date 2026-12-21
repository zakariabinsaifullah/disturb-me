package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.designsystem.theme.dmTween

/** At or above this fraction of the limit the bar turns amber. */
const val USAGE_WARNING_FRACTION = 0.8f

/**
 * One app's usage against its limit: "Facebook · 48 min of 1 h".
 * The bar is green under 80% of the limit, amber up to the limit, coral over it.
 * [leading] is usually the app icon (24–32 dp).
 */
@Composable
fun UsageProgressBar(
    label: String,
    valueText: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val color by animateColorAsState(usageColor(fraction), dmTween(), label = "usageColor")
    val width by animateFloatAsState(fraction.coerceIn(0f, 1f), dmTween(), label = "usageWidth")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leading != null) Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { leading() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    valueText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (fraction >= 1f) color else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(width)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun usageColor(fraction: Float): Color = when {
    fraction >= 1f -> DmTheme.colors.danger
    fraction >= USAGE_WARNING_FRACTION -> DmTheme.colors.warning
    else -> MaterialTheme.colorScheme.primary
}
