package com.devzakaria.disturbme.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.component.AyahCard
import com.devzakaria.disturbme.core.designsystem.component.CountdownRing
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.TimeOfDaySky
import com.devzakaria.disturbme.core.designsystem.component.UsageProgressBar
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.i18n.HijriLanguage
import com.devzakaria.disturbme.core.i18n.format
import com.devzakaria.disturbme.core.i18n.formatClock
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.AppIconBadge
import com.devzakaria.disturbme.core.ui.CheckInSheet
import com.devzakaria.disturbme.core.ui.PrayerStrip
import com.devzakaria.disturbme.core.ui.PrayerStripItem
import com.devzakaria.disturbme.core.ui.SectionHeader
import com.devzakaria.disturbme.core.ui.StrictnessBadge
import com.devzakaria.disturbme.core.ui.VerseReview
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.formatTime
import com.devzakaria.disturbme.core.ui.isBangla
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.core.ui.skyPhase
import com.devzakaria.disturbme.core.ui.verseReference
import com.devzakaria.disturbme.engine.prayer.PrayerDay
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun HomeRoute(
    onFixPermissions: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onCreateRule: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    HomeScreen(
        state,
        onFixPermissions,
        onOpenPrayerSettings,
        viewModel::checkIn,
        viewModel::clearCheckIn,
        pause = PauseActions(viewModel::requestPauseAll, viewModel::resume, onCreateRule),
    )
    state.pauseGuard?.let { PauseGuardDialog(it, viewModel::confirmPause, viewModel::dismissPause) }
    ReviewPromptEffect(state.onTimeStreak)
}

/** "Pause all" and the empty-state call to action. */
data class PauseActions(val onPause: () -> Unit = {}, val onResume: () -> Unit = {}, val onCreateRule: () -> Unit = {})

/** Today at a glance: next prayer, next disturb, check-ins and usage. */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onFixPermissions: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onCheckIn: (Waqt, PrayerStatus) -> Unit,
    onClearCheckIn: (Waqt) -> Unit,
    modifier: Modifier = Modifier,
    pause: PauseActions = PauseActions(),
) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    var checkInFor by rememberSaveable { mutableStateOf<Waqt?>(null) }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md),
    ) {
        if (state.missingPermissions.isNotEmpty()) {
            item { PermissionWarning(state.missingPermissions.size, onFixPermissions) }
        }
        item { DateHeader(state) }
        item { if (state.day != null) NextPrayerHero(state) else NoLocationCard(onOpenPrayerSettings) }
        item {
            if (state.hasRules) {
                NextDisturbCard(state)
            } else {
                // With no place set yet, "Choose a place" above stays the main step; this one is secondary.
                EmptyRulesCard(pause.onCreateRule, primary = state.day != null)
            }
        }
        if (state.day != null) item { PrayersCard(state, onTap = { checkInFor = it }) }
        item { UsageCard(state, pause.onCreateRule) }
        if (state.hasRules) item { PauseAllButton(state, pause) }
        item { DailyAyah() }
    }
    checkInFor?.let { waqt ->
        CheckInSheet(
            waqt = waqt,
            current = state.statuses[waqt],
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
private fun DateHeader(state: HomeUiState) {
    val locale = LocalConfiguration.current.locales[0]
    val digits = currentDigitStyle(state.digits)
    val date = state.day?.today?.date ?: state.today
    Column {
        Text(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(date).withDigits(digits),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        state.day?.let {
            Text(
                it.hijri.format(if (isBangla()) HijriLanguage.BANGLA else HijriLanguage.ENGLISH, digits),
                style = MaterialTheme.typography.bodyMedium,
                color = DmTheme.colors.goldText,
            )
        }
    }
}

@Composable
private fun NextPrayerHero(state: HomeUiState) {
    val day = state.day ?: return
    val next = day.moment.next
    val isJumuah =
        next == Waqt.DHUHR && day.today.date.dayOfWeek == DayOfWeek.FRIDAY && day.moment.nextAt == day.today.dhuhr
    val start = state.countdownStart ?: day.now
    val total = Duration.between(start, day.moment.nextAt).seconds.coerceAtLeast(1)
    val left = Duration.between(day.now, day.moment.nextAt).seconds.coerceAtLeast(0)
    TimeOfDaySky(
        (day.moment.current ?: next).skyPhase,
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.home_next_prayer),
                    style = MaterialTheme.typography.labelLarge,
                    color = DmTheme.colors.onSkyMuted,
                )
                Text(
                    if (isJumuah) stringResource(R.string.jumuah) else stringResource(next.labelRes),
                    style = MaterialTheme.typography.displaySmall,
                    color = DmTheme.colors.onSky,
                )
                Text(
                    stringResource(
                        R.string.home_prayer_at,
                        formatTime(day.moment.nextAt, state.use24Hour, state.digits),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = DmTheme.colors.onSky,
                )
            }
            CountdownRing(
                progress = left.toFloat() / total,
                // Hours and minutes: a ticking seconds display on Home would be noise.
                centerText = hoursMinutes(left).withDigits(currentDigitStyle(state.digits)),
                label = stringResource(R.string.home_time_left),
                size = 112.dp,
                color = DmTheme.colors.onSky,
                textColor = DmTheme.colors.onSky,
            )
        }
    }
}

@Composable
private fun NoLocationCard(onOpenPrayerSettings: () -> Unit) {
    DmCard(Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            stringResource(R.string.home_no_location_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            stringResource(R.string.home_no_location_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        DmButton(
            stringResource(R.string.home_choose_place),
            onClick = onOpenPrayerSettings,
            leadingIcon = Icons.Rounded.LocationOn,
        )
    }
}

@Composable
private fun NextDisturbCard(state: HomeUiState) {
    val next = state.nextDisturb
    DmCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    next?.type?.icon() ?: DmIcons.Notification,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.home_next_disturb),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (next == null) {
                    Text(
                        stringResource(R.string.home_nothing_scheduled),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(R.string.home_nothing_scheduled_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        stringResource(
                            R.string.home_next_disturb_at,
                            stringResource(next.type.labelRes()),
                            formatTime(next.at, state.use24Hour, state.digits),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        next.ruleName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (next != null) StrictnessBadge(next.strictness)
        }
    }
}

@Composable
private fun PrayersCard(state: HomeUiState, onTap: (Waqt) -> Unit) {
    val day = state.day ?: return
    val answered = state.statuses.values.count { it == PrayerStatus.ON_TIME || it == PrayerStatus.LATE }
    val digits = currentDigitStyle(state.digits)
    Column {
        SectionHeader(
            title = stringResource(R.string.home_prayers_title),
            trailing = stringResource(R.string.home_prayers_answered, answered, Waqt.entries.size).withDigits(digits),
        )
        DmCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(8.dp)) {
            PrayerStrip(
                items = Waqt.entries.map { waqt ->
                    PrayerStripItem(
                        waqt,
                        formatTime(day.today[waqt], state.use24Hour, state.digits),
                        state.statuses[waqt] ?: PrayerStatus.UPCOMING,
                    )
                },
                onItemClick = onTap,
            )
        }
    }
}

@Composable
private fun UsageCard(state: HomeUiState, onAddLimit: () -> Unit) {
    Column {
        SectionHeader(title = stringResource(R.string.home_usage_title))
        DmCard(Modifier.fillMaxWidth()) {
            if (state.usage.isEmpty()) {
                Text(
                    stringResource(R.string.home_usage_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DmButton(
                    stringResource(R.string.home_add_limit),
                    onAddLimit,
                    Modifier.padding(top = 12.dp),
                    style = DmButtonStyle.Tonal,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                state.usage.forEach { row ->
                    val minutes = (row.usedMillis / MILLIS_PER_MINUTE).toInt()
                    UsageProgressBar(
                        label = row.label,
                        valueText = row.limitMinutes?.let { stringResource(R.string.home_usage_value, minutes, it) }
                            ?: stringResource(R.string.home_usage_minutes, minutes),
                        fraction = row.limitMinutes?.let { row.usedMillis.toFloat() / (it * MILLIS_PER_MINUTE) } ?: 0f,
                        leading = { AppIcon(row) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppIcon(row: AppUsageRow) {
    val icon = row.icon
    if (icon != null) {
        Image(icon, contentDescription = null, modifier = Modifier.size(32.dp).clip(MaterialTheme.shapes.small))
    } else {
        AppIconBadge(row.label.take(1), MaterialTheme.colorScheme.secondary)
    }
}

private const val MILLIS_PER_MINUTE = 60_000L

/** P8.6 / P10.3: an ayah on Home, only once a qualified reviewer approved it (debug builds show drafts). */
@Composable
private fun DailyAyah() {
    val context = LocalContext.current
    val verse = remember { VerseReview.visibleVerses(context).firstOrNull { it.id == HOME_VERSE_ID } } ?: return
    AyahCard(
        title = stringResource(R.string.home_ayah_title),
        arabic = verse.arabic,
        translation = if (isBangla()) verse.bangla else verse.english,
        reference = verseReference(verse),
    )
}

/** An-Nisa 4:103, "prayer at specified times". */
private const val HOME_VERSE_ID = "4_103"
