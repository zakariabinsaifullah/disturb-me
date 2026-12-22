package com.devzakaria.disturbme.engine.disturb.alarm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.designsystem.theme.SkyPhase
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.formatTime
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.core.ui.skyPhase
import com.devzakaria.disturbme.engine.disturb.R
import com.devzakaria.disturbme.engine.disturb.cover.holdToConfirm
import java.time.Instant
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The Alarm screen (P12.1): the prayer's sky, the time in big digits, what it is for, Snooze (as strictness
 * allows) and Stop. Easy slides to stop; Normal holds Stop for 3 seconds so a half-asleep tap can't silence it.
 * [now] is a parameter so screenshot tests can fix the time.
 */
@Composable
fun AlarmScreen(state: AlarmUiState, actions: AlarmActions, now: () -> Instant = Instant::now) {
    val sky = state.waqt?.skyPhase ?: SkyPhase.ISHA
    var time by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(CLOCK_TICK_MS)
            time = now()
        }
    }
    Box(Modifier.fillMaxSize().background(sky.brush)) {
        if (sky.hasStars) Stars()
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopLine(state)
            Spacer(Modifier.weight(1f))
            RingingBell()
            Spacer(Modifier.height(28.dp))
            Text(
                formatTime(time, state.use24Hour),
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                title(state),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            subtitle(state)?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = DmTheme.colors.onSkyMuted,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.weight(1.2f))
            if (state.snoozesLeft > 0) {
                SnoozeButton(state, actions.onSnooze)
                Spacer(Modifier.height(16.dp))
            }
            if (state.stopHoldSeconds == 0) {
                SlideToStop(actions.onStop)
            } else {
                HoldToStop(state.stopHoldSeconds, actions.onStop)
            }
        }
    }
}

@Composable
private fun TopLine(state: AlarmUiState) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.alarm_brand),
            style = MaterialTheme.typography.labelLarge,
            color = DmTheme.colors.onSkyMuted,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (state.preview) stringResource(R.string.alarm_test) else state.ruleName,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .clip(CircleShape)
                .background(PANEL)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun title(state: AlarmUiState): String = when {
    state.waqt == Waqt.FAJR -> stringResource(R.string.alarm_title_fajr)
    state.waqt != null -> stringResource(R.string.alarm_title_prayer, stringResource(state.waqt.labelRes))
    state.kind == TriggerKind.SCHEDULE -> stringResource(R.string.alarm_title_focus, state.ruleName)
    else -> state.ruleName
}

@Composable
private fun subtitle(state: AlarmUiState): String? = when {
    // From the Fajr adhan: "As-salatu khayrun min an-nawm".
    state.waqt == Waqt.FAJR -> stringResource(R.string.alarm_sub_fajr)

    state.waqt != null -> stringResource(R.string.alarm_sub_prayer)

    state.kind == TriggerKind.SCHEDULE -> stringResource(R.string.alarm_sub_focus)

    else -> null
}

/** A bell inside two soft rings that breathe outwards. */
@Composable
private fun RingingBell() {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val wave by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(PULSE_MS, easing = LinearEasing)), label = "wave")
    val tilt by pulse.animateFloat(-1f, 1f, infiniteRepeatable(tween(TILT_MS), RepeatMode.Reverse), label = "tilt")
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            listOf(wave, (wave + HALF) % 1f).forEach { w ->
                drawCircle(
                    Color.White.copy(alpha = (1f - w) * RING_ALPHA),
                    radius = size.minDimension / 2 * (RING_START + (1 - RING_START) * w),
                    style = Stroke(2.dp.toPx()),
                )
            }
        }
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(PANEL),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Alarm,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp).rotate(tilt * BELL_TILT_DEGREES),
            )
        }
    }
}

@Composable
private fun SnoozeButton(state: AlarmUiState, onSnooze: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            .clickable(role = Role.Button, onClick = onSnooze)
            .heightIn(min = 52.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Rounded.Snooze, contentDescription = null, tint = Color.White)
        Text(
            stringResource(R.string.alarm_snooze, state.snoozeMinutes),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
        Text(
            pluralStringResource(R.plurals.alarm_snoozes_left, state.snoozesLeft, state.snoozesLeft),
            style = MaterialTheme.typography.labelMedium,
            color = DmTheme.colors.onSkyMuted,
        )
    }
}

/**
 * Easy: drag the knob to the end of the track. Letting go early springs it back. TalkBack users double-tap
 * (the track exposes a "Stop alarm" click action), since a drag is hard with a screen reader.
 */
@Composable
private fun SlideToStop(onStop: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val offset = remember { Animatable(0f) }
    val label = stringResource(R.string.alarm_slide_to_stop)
    val stopLabel = stringResource(R.string.alarm_stop_a11y)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(TRACK_HEIGHT)
            .clip(CircleShape)
            .background(PANEL)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
                onClick(stopLabel) {
                    onStop()
                    true
                }
            },
    ) {
        val knob = TRACK_HEIGHT - KNOB_INSET * 2
        val maxPx = with(LocalDensity.current) { (maxWidth - knob - KNOB_INSET * 2).toPx() }
        Row(
            Modifier.fillMaxSize().padding(start = knob + KNOB_INSET * 2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Icon(Icons.Rounded.KeyboardDoubleArrowRight, contentDescription = null, tint = DmTheme.colors.onSkyMuted)
        }
        SlideKnob(knob, maxPx, offset) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onStop()
        }
    }
}

/** The draggable knob: past [STOP_AT] of the track it stops, otherwise it springs back. */
@Composable
private fun SlideKnob(size: Dp, maxPx: Float, offset: Animatable<Float, *>, onStop: () -> Unit) {
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .padding(KNOB_INSET)
            .offset { IntOffset(offset.value.roundToInt(), 0) }
            .size(size)
            .clip(CircleShape)
            .background(Color.White)
            .pointerInput(maxPx) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (offset.value >= maxPx * STOP_AT) {
                                offset.animateTo(maxPx)
                                onStop()
                            } else {
                                offset.animateTo(0f)
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f) } },
                ) { change, drag ->
                    change.consume()
                    scope.launch { offset.snapTo((offset.value + drag).coerceIn(0f, maxPx)) }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Stop, contentDescription = null, tint = STOP_ICON)
    }
}

/** Normal: hold Stop while a ring fills; a tick each second and a buzz at the end. Letting go early empties it. */
@Composable
private fun HoldToStop(holdSeconds: Int, onStop: () -> Unit) {
    val progress = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    val a11y = pluralStringResource(R.plurals.alarm_hold_a11y, holdSeconds, holdSeconds)
    Column(
        Modifier
            .clip(MaterialTheme.shapes.large)
            .semantics(mergeDescendants = true) {
                contentDescription = a11y
                role = Role.Button
            }
            .holdToConfirm(holdSeconds, progress, { holding = it }, onStop)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 5.dp.toPx()
                drawCircle(PANEL, style = Stroke(stroke))
                drawArc(
                    Color.White,
                    START_ANGLE,
                    FULL_CIRCLE * progress.value,
                    false,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Box(Modifier.size(78.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Stop, contentDescription = null, tint = STOP_ICON, modifier = Modifier.size(36.dp))
            }
        }
        Text(
            stringResource(if (holding) R.string.alarm_keep_holding else R.string.alarm_hold_to_stop),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
        Text(
            pluralStringResource(R.plurals.alarm_hold_seconds, holdSeconds, holdSeconds),
            style = MaterialTheme.typography.labelMedium,
            color = DmTheme.colors.onSkyMuted,
        )
    }
}

/** A light scatter of stars for the night and dawn skies; fixed positions so it doesn't flicker. */
@Composable
private fun Stars() {
    Canvas(Modifier.fillMaxSize()) {
        STAR_POSITIONS.forEachIndexed { i, (x, y) ->
            drawCircle(
                Color.White.copy(alpha = if (i % 3 == 0) 0.55f else 0.3f),
                radius = (if (i % 4 == 0) 1.6f else 1f).dp.toPx(),
                center = Offset(size.width * x, size.height * y),
            )
        }
    }
}

private val PANEL = Color.White.copy(alpha = 0.16f)
private val STOP_ICON = Color(0xFFB4472F)
private val TRACK_HEIGHT = 68.dp
private val KNOB_INSET = 6.dp
private const val STOP_AT = 0.85f
private const val CLOCK_TICK_MS = 1_000L
private const val PULSE_MS = 2_400
private const val TILT_MS = 180
private const val BELL_TILT_DEGREES = 12f
private const val HALF = 0.5f
private const val RING_ALPHA = 0.5f
private const val RING_START = 0.56f
private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f
private val STAR_POSITIONS = listOf(
    0.08f to 0.06f, 0.22f to 0.14f, 0.35f to 0.04f, 0.5f to 0.11f, 0.64f to 0.03f, 0.78f to 0.13f, 0.91f to 0.07f,
    0.14f to 0.24f, 0.42f to 0.21f, 0.71f to 0.26f, 0.88f to 0.31f, 0.05f to 0.36f, 0.58f to 0.33f, 0.27f to 0.4f,
)
