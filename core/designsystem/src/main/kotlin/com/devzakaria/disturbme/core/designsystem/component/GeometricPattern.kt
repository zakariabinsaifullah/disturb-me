package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val STAR_POINTS = 8
private const val INNER_RADIUS_RATIO = 0.62f
private const val OUTER_RADIUS_RATIO = 0.42f

/**
 * Draws a tiled eight-point-star (khatam) pattern over the content's background.
 * Use at low alpha (4–8%) on hero cards and the Cover screen: ornament, never noise.
 */
fun Modifier.geometricPattern(
    color: Color,
    alpha: Float = 0.07f,
    tileSize: Dp = 56.dp,
    strokeWidth: Dp = 1.dp,
): Modifier = drawWithCache {
    val tile = tileSize.toPx()
    val outer = tile * OUTER_RADIUS_RATIO
    val star = eightPointStar(Offset(tile / 2, tile / 2), outer, outer * INNER_RADIUS_RATIO)
    val stroke = Stroke(width = strokeWidth.toPx())
    val tint = color.copy(alpha = alpha)
    val columns = (size.width / tile).toInt() + 1
    val rows = (size.height / tile).toInt() + 1
    onDrawBehind {
        for (row in 0..rows) {
            for (col in 0..columns) {
                translate(left = col * tile, top = row * tile) {
                    drawPath(star, tint, style = stroke)
                }
                // Small diamonds where four tiles meet complete the lattice.
                translate(left = col * tile - tile / 2, top = row * tile - tile / 2) {
                    drawCircle(tint, radius = strokeWidth.toPx() * 1.5f, center = Offset(tile / 2, tile / 2))
                }
            }
        }
    }
}

private fun eightPointStar(center: Offset, outer: Float, inner: Float): Path = Path().apply {
    val vertices = STAR_POINTS * 2
    for (i in 0 until vertices) {
        val radius = if (i % 2 == 0) outer else inner
        val angle = PI * i / STAR_POINTS - PI / 2
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
