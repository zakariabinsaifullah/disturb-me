package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devzakaria.disturbme.core.designsystem.theme.DmMotion
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.designsystem.theme.dmTween
import com.devzakaria.disturbme.core.i18n.DigitStyle
import com.devzakaria.disturbme.core.i18n.formatCountdown

private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f // 12 o'clock

/**
 * A ring that empties as time runs out, with the time left in the middle.
 * [progress] is the fraction of time *remaining* (1 = full ring, 0 = done).
 */
@Composable
fun CountdownRing(
    progress: Float,
    centerText: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 200.dp,
    strokeWidth: Dp = 12.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = color.copy(alpha = 0.16f),
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    textStyle: TextStyle = ringTextStyle(size),
    accessibilityText: String = listOfNotNull(label, centerText).joinToString(" "),
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = dmTween(DmMotion.LONG_MS),
        label = "countdownProgress",
    )
    Box(
        modifier = modifier
            .size(size)
            .semantics(mergeDescendants = true) { contentDescription = accessibilityText },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(trackColor, 0f, FULL_CIRCLE, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(
                color = color,
                startAngle = START_ANGLE,
                sweepAngle = FULL_CIRCLE * animated,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(centerText, style = textStyle.unscaled(), color = textColor, maxLines = 1, softWrap = false)
            if (label != null) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = textColor.copy(alpha = 0.72f))
            }
        }
    }
}

/**
 * The ring has a fixed size and its digits are already large, so they ignore the user's font scale
 * (otherwise "42:00" would spill out of the ring at 200% text). Labels still scale.
 */
@Composable
private fun TextStyle.unscaled(): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    if (fontScale <= 1f) return this
    return copy(fontSize = (fontSize.value / fontScale).sp, lineHeight = (lineHeight.value / fontScale).sp)
}

/** Picks a timer style that fits inside a ring of this size. */
@Composable
private fun ringTextStyle(size: Dp): TextStyle = when {
    size < SMALL_RING -> DmTheme.typography.timerSmall
    size < LARGE_RING -> DmTheme.typography.timerMedium
    else -> DmTheme.typography.timerLarge
}

private val SMALL_RING = 130.dp
private val LARGE_RING = 230.dp

/** Convenience overload: formats [remainingSeconds] as `m:ss` / `h:mm:ss` in the chosen digits. */
@Composable
fun CountdownRing(
    remainingSeconds: Long,
    totalSeconds: Long,
    digitStyle: DigitStyle,
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 200.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    CountdownRing(
        progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds else 0f,
        centerText = formatCountdown(remainingSeconds, digitStyle),
        modifier = modifier,
        label = label,
        size = size,
        color = color,
        textColor = textColor,
    )
}
