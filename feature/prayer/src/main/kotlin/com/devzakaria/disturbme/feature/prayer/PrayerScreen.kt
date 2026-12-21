package com.devzakaria.disturbme.feature.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.TimeOfDaySky
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.i18n.HijriLanguage
import com.devzakaria.disturbme.core.i18n.format
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.CheckInSheet
import com.devzakaria.disturbme.core.ui.SectionHeader
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.formatTime
import com.devzakaria.disturbme.core.ui.icon
import com.devzakaria.disturbme.core.ui.isBangla
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.core.ui.skyPhase

@Composable
internal fun PrayerRoute(onOpenSettings: () -> Unit, viewModel: PrayerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PrayerScreen(state, onOpenSettings, viewModel::checkIn, viewModel::clearCheckIn)
}

/** P4.14: today's times for the chosen place, check-ins, streak and each prayer's reminders. */
@Composable
internal fun PrayerScreen(
    state: PrayerUiState,
    onOpenSettings: () -> Unit,
    onCheckIn: (Waqt, PrayerStatus) -> Unit,
    onClearCheckIn: (Waqt) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) return
    if (state.day == null) {
        NoLocation(onOpenSettings, modifier)
        return
    }
    var checkInFor by rememberSaveable { mutableStateOf<Waqt?>(null) }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.sm),
    ) {
        item { LocationHero(state) }
        if (state.pausedUntil != null) item { PausedNote(state) }
        item { StreakCard(state.onTimeStreak, state.prayedStreak) }
        item { SectionHeader(stringResource(R.string.prayer_times_title), Modifier.padding(top = 8.dp)) }
        items(state.rows, key = { it.waqt }) { row ->
            PrayerRow(row, state, onClick = { checkInFor = row.waqt }.takeIf { row.status != PrayerStatus.UPCOMING })
        }
        item {
            DmButton(
                stringResource(R.string.prayer_settings),
                onClick = onOpenSettings,
                style = DmButtonStyle.Tonal,
                leadingIcon = Icons.Rounded.Tune,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
    checkInFor?.let { waqt ->
        CheckInSheet(
            waqt = waqt,
            current = state.rows.firstOrNull { it.waqt == waqt }?.status,
            onAnswer = {
                onCheckIn(waqt, it)
                checkInFor = null
            },
            onClear = {
                onClearCheckIn(waqt)
                checkInFor = null
            },
            onDismiss = { checkInFor = null },
        )
    }
}

@Composable
private fun NoLocation(onOpenSettings: () -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(
            DmIcons.Mosque,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Text(
            stringResource(R.string.prayer_no_location_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.prayer_no_location_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        DmButton(
            stringResource(R.string.prayer_set_location),
            onClick = onOpenSettings,
            leadingIcon = Icons.Rounded.LocationOn,
        )
    }
}

@Composable
private fun LocationHero(state: PrayerUiState) {
    val day = state.day ?: return
    val phase = (day.moment.current ?: day.moment.next).skyPhase
    TimeOfDaySky(phase, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = DmTheme.colors.onSky,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    day.location.name.ifEmpty { stringResource(R.string.prayer_my_location) },
                    style = MaterialTheme.typography.titleMedium,
                    color = DmTheme.colors.onSky,
                )
            }
            Text(
                day.hijri.format(
                    if (isBangla()) HijriLanguage.BANGLA else HijriLanguage.ENGLISH,
                    currentDigitStyle(state.digits),
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = DmTheme.colors.onSky,
            )
            Text(
                stringResource(day.settings.method.labelRes) + " · " +
                    stringResource(
                        R.string.prayer_sunrise,
                        formatTime(day.today.sunrise, state.use24Hour, state.digits),
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = DmTheme.colors.onSkyMuted,
            )
        }
    }
}

@Composable
private fun PausedNote(state: PrayerUiState) {
    val until = state.pausedUntil ?: return
    DmCard(Modifier.fillMaxWidth(), containerColor = DmTheme.colors.warningContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.PauseCircle, contentDescription = null, tint = DmTheme.colors.warning)
            Text(
                stringResource(R.string.prayer_paused, formatDate(until)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun StreakCard(onTime: Int, prayed: Int) {
    DmCard(Modifier.fillMaxWidth(), containerColor = DmTheme.colors.gold.copy(alpha = 0.16f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(DmTheme.colors.gold),
                contentAlignment = Alignment.Center,
            ) {
                Icon(DmIcons.Crescent, contentDescription = null, tint = MaterialTheme.colorScheme.surface)
            }
            Column(Modifier.weight(1f)) {
                when {
                    onTime > 0 -> StreakText(pluralStringResource(R.plurals.prayer_streak_on_time, onTime, onTime))

                    prayed > 0 -> StreakText(pluralStringResource(R.plurals.prayer_streak_prayed, prayed, prayed))

                    else -> Text(
                        stringResource(R.string.prayer_streak_start),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakText(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerRow(row: PrayerRowState, state: PrayerUiState, onClick: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val current = row.status == PrayerStatus.CURRENT
    DmCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        containerColor = if (current) colors.primaryContainer else colors.surfaceContainerLowest,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            WaqtIconBox(row.waqt, current)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (row.isJumuah) stringResource(R.string.jumuah) else stringResource(row.waqt.labelRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                    )
                    StatusChip(row.status)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (row.disturbs.isEmpty()) {
                        DisturbTag(
                            DmIcons.Notification,
                            stringResource(R.string.prayer_no_disturb),
                        )
                    }
                    row.disturbs.forEach { DisturbTag(it.icon(), it.label()) }
                }
            }
            Text(
                formatTime(row.time, state.use24Hour, state.digits),
                style = DmTheme.typography.timerSmall,
                color = if (current) colors.primary else colors.onSurface,
            )
        }
    }
}

@Composable
private fun WaqtIconBox(waqt: Waqt, current: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(
            44.dp,
        ).clip(MaterialTheme.shapes.medium).background(if (current) colors.primary else colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(waqt.icon, contentDescription = null, tint = if (current) colors.onPrimary else colors.primary)
    }
}
