package com.devzakaria.disturbme.engine.disturb.cover

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.engine.disturb.R
import kotlinx.coroutines.launch

/**
 * P7.5: the Normal-strictness Emergency button. Press and hold: a ring fills over [holdSeconds] with a light
 * tick each second; at the end a firm buzz and the reasons open. Letting go early empties the ring.
 * TalkBack users double-tap and hold, which reaches this as the same long press.
 */
@Composable
internal fun HoldEmergencyAction(holdSeconds: Int, colors: CoverColors, onConfirmed: () -> Unit) {
    val progress = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    val a11y = pluralStringResource(R.plurals.cover_emergency_hold_a11y, holdSeconds, holdSeconds)
    Column(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .semantics(mergeDescendants = true) {
                contentDescription = a11y
                role = Role.Button
            }
            .holdToConfirm(holdSeconds, progress, { holding = it }, onConfirmed)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HoldRing(progress.value, colors)
        Text(
            if (holding) {
                stringResource(R.string.cover_emergency_keep_holding)
            } else {
                stringResource(R.string.cover_emergency)
            },
            style = MaterialTheme.typography.labelMedium,
            color = colors.content,
        )
        Text(
            pluralStringResource(R.plurals.cover_emergency_hold, holdSeconds, holdSeconds),
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
        )
    }
}

/** Fills [progress] while the finger stays down; a tick each second, a buzz and [onConfirmed] at the end. */
@Composable
internal fun Modifier.holdToConfirm(
    holdSeconds: Int,
    progress: Animatable<Float, *>,
    onHolding: (Boolean) -> Unit,
    onConfirmed: () -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    return pointerInput(holdSeconds) {
        detectTapGestures(
            onPress = {
                onHolding(true)
                val fill = scope.launch {
                    for (second in 1..holdSeconds) {
                        progress.animateTo(
                            second / holdSeconds.toFloat(),
                            tween(MILLIS_PER_SECOND, easing = LinearEasing),
                        )
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirmed()
                }
                tryAwaitRelease()
                onHolding(false)
                if (fill.isActive) {
                    fill.cancel()
                    scope.launch { progress.animateTo(0f, tween(EMPTY_MILLIS)) }
                }
            },
        )
    }
}

@Composable
private fun HoldRing(progress: Float, colors: CoverColors) {
    val danger = DmTheme.colors.danger
    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx()
            drawArc(colors.panel, 0f, FULL_CIRCLE, false, style = Stroke(stroke))
            drawArc(
                colors.content,
                START_ANGLE,
                FULL_CIRCLE * progress,
                false,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Box(Modifier.size(56.dp).clip(CircleShape).background(danger), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = Color.White)
        }
    }
}

private const val MILLIS_PER_SECOND = 1_000
private const val EMPTY_MILLIS = 250
private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f
