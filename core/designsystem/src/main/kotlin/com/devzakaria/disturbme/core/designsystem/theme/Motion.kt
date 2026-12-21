package com.devzakaria.disturbme.core.designsystem.theme

import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** Motion tokens (execution.md: 200–350 ms, ease-out). */
object DmMotion {
    const val SHORT_MS = 200
    const val MEDIUM_MS = 280
    const val LONG_MS = 350

    /** Decelerate: things arriving on screen. */
    val EaseOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Standard: things moving or changing in place. */
    val Standard = CubicBezierEasing(0.2f, 0f, 0.2f, 1f)
}

/** True when the user turned on "Remove animations" (animator duration scale 0). */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
internal fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** A tween that respects "Remove animations": it snaps instead of animating. */
@Composable
@ReadOnlyComposable
fun <T> dmTween(durationMillis: Int = DmMotion.MEDIUM_MS): AnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else tween(durationMillis, easing = DmMotion.EaseOut)
