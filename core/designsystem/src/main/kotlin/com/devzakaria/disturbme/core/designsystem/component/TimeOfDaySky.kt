package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import com.devzakaria.disturbme.core.designsystem.theme.SkyPhase
import kotlin.random.Random

private const val STAR_COUNT = 28
private const val STAR_SEED = 1447 // fixed: the same sky every time (and stable screenshots)
private const val STAR_AREA = 0.65f // stars stay in the upper part of the sky

/**
 * A prayer-time sky: the gradient for [phase], stars at night, and a faint geometric pattern.
 * Put a [DmGlassCard] or plain text (DmTheme.colors.onSky) on top.
 */
@Composable
fun TimeOfDaySky(
    phase: SkyPhase,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    showPattern: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(phase.brush)
            .then(if (phase.hasStars) Modifier.stars() else Modifier)
            .then(if (showPattern) Modifier.geometricPattern(Color.White, alpha = 0.06f) else Modifier),
        content = content,
    )
}

private fun Modifier.stars(): Modifier = drawBehind {
    val random = Random(STAR_SEED)
    repeat(STAR_COUNT) {
        val x = random.nextFloat() * size.width
        val y = random.nextFloat() * size.height * STAR_AREA
        val radius = (0.6f + random.nextFloat() * 1.4f) * density
        drawCircle(Color.White.copy(alpha = 0.35f + random.nextFloat() * 0.5f), radius, Offset(x, y))
    }
}
