package com.devzakaria.disturbme.engine.disturb.cover

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.CountdownRing
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.geometricPattern
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.designsystem.theme.SkyPhase
import com.devzakaria.disturbme.core.i18n.formatCountdown
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.isBangla
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.core.ui.skyPhase
import com.devzakaria.disturbme.core.ui.verseReference
import com.devzakaria.disturbme.engine.disturb.R

/** What the Cover screen can ask the app to do. */
data class CoverActions(
    val onCall: () -> Unit = {},
    val onSms: () -> Unit = {},
    val onEmergency: () -> Unit = {},
    val onEmergencyReason: (EmergencyReason) -> Unit = {},
    val onCancelEmergency: () -> Unit = {},
    val onCheckIn: (PrayerStatus) -> Unit = {},
)

internal data class CoverColors(
    val background: Brush,
    val content: Color,
    val muted: Color,
    val pattern: Color,
    val panel: Color,
)

@Composable
private fun coverColors(state: CoverUiState): CoverColors = when (state.look) {
    CoverLook.LIGHT -> CoverColors(
        SolidColor(Color(0xFFF7F5F0)),
        Color(0xFF1B1F1E),
        Color(0xFF5B6461),
        Color(0xFF0F5E4E),
        Color(0x140F5E4E),
    )

    CoverLook.DARK -> CoverColors(
        SolidColor(Color(0xFF0B1412)),
        Color.White,
        Color(0xBFFFFFFF),
        Color.White,
        Color(0x1FFFFFFF),
    )

    CoverLook.SKY -> CoverColors(
        (state.waqt?.skyPhase ?: SkyPhase.ISHA).brush,
        Color.White,
        Color(0xD9FFFFFF),
        Color.White,
        Color(0x29FFFFFF),
    )
}

/**
 * P5.8: the full-screen cover. Calm, not alarming: the prayer's sky, a faint pattern, an ayah, and a big ring
 * that empties. Call and Message always work; Emergency shows only when the rule allows it.
 */
@Composable
fun CoverScreen(
    state: CoverUiState,
    actions: CoverActions,
    modifier: Modifier = Modifier,
    /** Overlay windows may not receive system-bar insets; the host passes the bar heights as a minimum. */
    minTopInset: Dp = 0.dp,
    minBottomInset: Dp = 0.dp,
) {
    val colors = coverColors(state)
    Box(
        modifier
            .fillMaxSize()
            .background(colors.background)
            .geometricPattern(colors.pattern, alpha = 0.06f),
    ) {
        AnimatedContent(
            targetState = state.phase,
            transitionSpec = { (fadeIn() + slideInVertically { it / 8 }) togetherWith fadeOut() },
            label = "coverPhase",
        ) { phase ->
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.union(WindowInsets(top = minTopInset, bottom = minBottomInset)),
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Header(state, colors)
                when (phase) {
                    CoverPhase.RUNNING -> Running(state, colors, actions)
                    CoverPhase.EMERGENCY_REASONS -> EmergencyReasons(state, colors, actions)
                    CoverPhase.CHECK_IN -> CheckIn(state, colors, actions)
                }
            }
        }
    }
}

@Composable
private fun Header(state: CoverUiState, colors: CoverColors) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(DmIcons.Crescent, contentDescription = null, tint = DmTheme.colors.gold, modifier = Modifier.size(20.dp))
        Text(
            "Disturb Me",
            style = MaterialTheme.typography.labelLarge,
            color = colors.muted,
            modifier = Modifier.weight(1f),
        )
        Surface(shape = CircleShape, color = colors.panel, contentColor = colors.content) {
            Text(
                state.ruleName,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun ColumnScope.Running(state: CoverUiState, colors: CoverColors, actions: CoverActions) {
    Spacer(Modifier.height(36.dp))
    Title(state, colors)
    Spacer(Modifier.height(28.dp))
    CountdownRing(
        progress = if (state.totalMillis > 0) state.remainingMillis.toFloat() / state.totalMillis else 0f,
        centerText = formatCountdown(state.remainingMillis / MILLIS_PER_SECOND, currentDigitStyle()),
        label = stringResource(R.string.cover_left),
        size = 232.dp,
        strokeWidth = 14.dp,
        color = colors.content,
        textColor = colors.content,
        trackColor = colors.panel,
    )
    Spacer(Modifier.height(28.dp))
    state.text?.let { MessagePanel(it, colors) }
    Spacer(Modifier.weight(1f).height(24.dp))
    BottomActions(state, colors, actions)
}

@Composable
private fun Title(state: CoverUiState, colors: CoverColors) {
    val title =
        state.waqt?.let { stringResource(R.string.cover_prayer_title, stringResource(it.labelRes)) } ?: state.ruleName
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        color = colors.content,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(if (state.waqt != null) R.string.cover_prayer_body else R.string.cover_focus_body),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.muted,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 6.dp),
    )
    state.pomodoro?.let {
        Text(
            stringResource(R.string.pomodoro_round, it.round),
            style = MaterialTheme.typography.labelLarge,
            color = colors.content,
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(CircleShape)
                .background(colors.panel)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun MessagePanel(text: CoverText, colors: CoverColors) {
    val bangla = isBangla()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.panel,
        contentColor = colors.content,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (text) {
                is CoverText.Ayah -> {
                    Text(
                        text.verse.arabic,
                        style = DmTheme.typography.arabicSmall,
                        color = colors.content,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        if (bangla) text.verse.bangla else text.verse.english,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.content,
                    )
                    Text(
                        verseReference(text.verse, bangla),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.muted,
                    )
                }

                is CoverText.BuiltIn -> Text(
                    if (bangla) text.message.bangla else text.message.english,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.content,
                )

                is CoverText.Custom -> Text(
                    text.text,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.content,
                )
            }
        }
    }
}

@Composable
private fun BottomActions(state: CoverUiState, colors: CoverColors, actions: CoverActions) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
    ) {
        RoundAction(Icons.Rounded.Call, stringResource(R.string.cover_call), colors, actions.onCall)
        RoundAction(Icons.Rounded.Sms, stringResource(R.string.cover_sms), colors, actions.onSms)
        if (state.emergencyEnabled && state.emergencyHoldSeconds > 0) {
            HoldEmergencyAction(state.emergencyHoldSeconds, colors, actions.onEmergency)
        } else if (state.emergencyEnabled) {
            RoundAction(
                Icons.Rounded.LockOpen,
                stringResource(R.string.cover_emergency),
                colors,
                actions.onEmergency,
                danger = true,
            )
        }
    }
}

@Composable
private fun RoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    colors: CoverColors,
    onClick: () -> Unit,
    danger: Boolean = false,
) {
    // The icon and its label are one large target: this screen may be used in a hurry.
    Column(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Same 72 dp slot as the hold-to-confirm Emergency ring, so the row lines up.
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            FilledIconButton(
                onClick = onClick,
                modifier = Modifier.size(60.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (danger) DmTheme.colors.danger else colors.panel,
                    contentColor = if (danger) Color.White else colors.content,
                ),
            ) {
                Icon(icon, contentDescription = label)
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.content)
    }
}

/** A text button in the cover's own text colour (the app's green would vanish on an amber sky). */
@Composable
internal fun QuietButton(text: String, colors: CoverColors, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = colors.content)
    }
}

private const val MILLIS_PER_SECOND = 1_000L
