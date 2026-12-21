package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.devzakaria.disturbme.core.designsystem.theme.DmMotion
import com.devzakaria.disturbme.core.designsystem.theme.dmTween

private const val PRESSED_SCALE = 0.97f

/** Shrinks the element slightly while pressed, so cards and buttons feel tactile. */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) PRESSED_SCALE else 1f,
        animationSpec = dmTween(DmMotion.SHORT_MS),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
