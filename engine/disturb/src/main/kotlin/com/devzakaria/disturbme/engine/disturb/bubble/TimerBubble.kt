package com.devzakaria.disturbme.engine.disturb.bubble

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.ui.durationText
import com.devzakaria.disturbme.engine.disturb.R
import com.devzakaria.disturbme.engine.disturb.cover.OverlayOwner
import com.devzakaria.disturbme.engine.disturb.cover.withAppLocale
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * P12.9: a small timer floating over a limited app, with the time left before its limit. It never takes focus
 * or touches outside itself, so the app underneath works as usual; drag it anywhere. Call on the main thread.
 */
@Singleton
class TimerBubble @Inject constructor(@param:ApplicationContext private val appContext: Context) {
    private val windowManager = appContext.getSystemService(WindowManager::class.java)
    private val timeLeft = MutableStateFlow(0L)
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var params: WindowManager.LayoutParams? = null

    /** Where the user last dragged it (offsets from the top-right corner, px); kept while the app runs. */
    private var position = START_X to START_Y

    val isShowing: Boolean get() = view != null

    /** Shows the bubble (or updates it) with [leftMillis] to go. Does nothing without "Display over other apps". */
    fun show(leftMillis: Long) {
        timeLeft.value = leftMillis
        if (view != null || !Settings.canDrawOverlays(appContext)) return
        val newOwner = OverlayOwner().also { it.start() }
        val lp = layoutParams()
        val composeView = ComposeView(appContext.withAppLocale()).apply {
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setViewTreeViewModelStoreOwner(newOwner)
            setContent { DisturbMeTheme(darkTheme = true) { BubbleContent(timeLeft, ::moveBy) } }
        }
        try {
            windowManager.addView(composeView, lp)
            view = composeView
            owner = newOwner
            params = lp
        } catch (_: RuntimeException) {
            // Permission revoked a moment ago: no bubble, the limit itself still works.
            newOwner.stop()
        }
    }

    fun hide() {
        val v = view ?: return
        runCatching { windowManager.removeViewImmediate(v) }
        owner?.stop()
        view = null
        owner = null
        params = null
    }

    private fun moveBy(dx: Float, dy: Float) {
        val lp = params ?: return
        // Gravity is top-end, so x grows to the left.
        lp.x = (lp.x - dx.roundToInt()).coerceAtLeast(0)
        lp.y = (lp.y + dy.roundToInt()).coerceAtLeast(0)
        position = lp.x to lp.y
        view?.let { runCatching { windowManager.updateViewLayout(it, lp) } }
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.END
        x = position.first
        y = position.second
    }

    private companion object {
        const val START_X = 24
        const val START_Y = 260
    }
}

@Composable
private fun BubbleContent(left: StateFlow<Long>, onDrag: (Float, Float) -> Unit) {
    val millis by left.collectAsState()
    TimerPill(millis, Modifier.pointerInput(Unit) { detectDragGestures { _, drag -> onDrag(drag.x, drag.y) } })
}

/** The pill itself; separate so screenshot tests can draw it without a window. */
@Composable
fun TimerPill(leftMillis: Long, modifier: Modifier = Modifier) {
    val text = leftText(leftMillis)
    Row(
        modifier
            .semantics(mergeDescendants = true) { contentDescription = text }
            .clip(CircleShape)
            .background(PILL)
            // A faint edge so the dark pill still stands out on dark apps.
            .border(1.dp, EDGE, CircleShape)
            .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            Icons.Rounded.HourglassBottom,
            contentDescription = null,
            tint = tint(leftMillis),
            modifier = Modifier.size(18.dp),
        )
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
        )
    }
}

@Composable
private fun leftText(millis: Long): String = if (millis >= MINUTE) {
    // Round up: "1 min left" until the last minute starts.
    stringResource(R.string.bubble_left, durationText(((millis + MINUTE - 1) / MINUTE).toInt()))
} else {
    val seconds = (millis / SECOND).toInt()
    pluralStringResource(R.plurals.bubble_seconds_left, seconds, seconds)
}

/** Mint with time to spare, amber in the last 5 minutes (when the warning comes), coral in the last one. */
private fun tint(millis: Long): Color = when {
    millis <= MINUTE -> LAST_MINUTE
    millis <= WARN_MINUTES * MINUTE -> NEARLY
    else -> PLENTY
}

private val PILL = Color(0xE60B1412)
private val EDGE = Color(0x33FFFFFF)
private val PLENTY = Color(0xFF4FC3A1)
private val NEARLY = Color(0xFFF0B85A)
private val LAST_MINUTE = Color(0xFFF08C77)
private const val WARN_MINUTES = 5
private const val SECOND = 1_000L
private const val MINUTE = 60_000L
