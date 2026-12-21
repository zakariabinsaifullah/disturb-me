package com.devzakaria.disturbme.feature.insights

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.data.repository.WeekStats
import com.devzakaria.disturbme.core.designsystem.component.CountdownRing
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.designsystem.theme.dmTween
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.model.EmergencyReason
import com.devzakaria.disturbme.core.ui.SectionHeader
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.durationText
import java.time.format.TextStyle
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun InsightsRoute(modifier: Modifier = Modifier, viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InsightsScreen(state, viewModel::previousMonth, viewModel::nextMonth, modifier)
}

@Composable
internal fun InsightsScreen(
    state: InsightsUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val week = state.week ?: return
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md),
    ) {
        item { SectionHeader(stringResource(R.string.insights_week)) }
        item { TopStats(week) }
        item { StreakCard(state.streak) }
        item { WeeklyChartCard(state) }
        item { AppsCard(state) }
        item { PrayerCalendarCard(state, onPreviousMonth, onNextMonth) }
        item { EmergencyCard(week) }
    }
}

@Composable
private fun TopStats(week: WeekStats) {
    val digits = currentDigitStyle()
    // Equal heights that grow with large text (P10.9) instead of a fixed 176 dp that clipped it.
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(DmTheme.spacing.md)) {
        // Centred like the prayer card beside it, with its title always shown (not only once there's data).
        DmCard(Modifier.weight(1f).fillMaxHeight().heightIn(min = 176.dp)) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    week.timeSavedMillis?.let { durationText(it) } ?: "—",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(R.string.insights_time_saved),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (!week.hasPreviousWeek) {
                    Text(
                        stringResource(R.string.insights_time_saved_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        DmCard(Modifier.weight(1f).fillMaxHeight().heightIn(min = 176.dp)) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val answered = week.prayers.answered > 0
                val percent = (week.prayers.onTimeRate * PERCENT).roundToInt()
                CountdownRing(
                    progress = if (answered) week.prayers.onTimeRate else 0f,
                    centerText = if (answered) "$percent%".withDigits(digits) else "—",
                    size = 92.dp,
                    strokeWidth = 10.dp,
                    color = DmTheme.colors.success,
                )
                Text(
                    stringResource(if (answered) R.string.insights_on_time else R.string.insights_no_answers),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StreakCard(streak: Int) {
    DmCard(Modifier.fillMaxWidth(), containerColor = DmTheme.colors.gold.copy(alpha = 0.16f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(DmTheme.colors.gold),
                contentAlignment = Alignment.Center,
            ) {
                Icon(DmIcons.Crescent, contentDescription = null, tint = MaterialTheme.colorScheme.surface)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (streak > 0) {
                        pluralStringResource(R.plurals.insights_streak_title, streak, streak)
                    } else {
                        stringResource(R.string.insights_streak_start_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(
                        if (streak >
                            0
                        ) {
                            R.string.insights_streak_body
                        } else {
                            R.string.insights_streak_start_body
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** P8.14: the week day by day on limited apps, and the change against last week. */
@Composable
private fun WeeklyChartCard(state: InsightsUiState) {
    val week = state.week ?: return
    val max = week.days.maxOf { it.usedMillis }.coerceAtLeast(1).toFloat()
    val locale = LocalConfiguration.current.locales[0]
    DmCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.insights_screen_time),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(R.string.insights_total, durationText(week.totalMillis)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ChangeText(week.changeVsLastWeek)
        // No time yet: say so in a line instead of seven empty bars.
        if (week.totalMillis == 0L) return@DmCard
        Row(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            week.days.forEachIndexed { i, day ->
                val label = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                DayBar(
                    fraction = day.usedMillis / max,
                    label = label,
                    a11y = stringResource(R.string.insights_day_a11y, label, durationText(day.usedMillis)),
                    isToday = day.date == state.today,
                    index = i,
                )
            }
        }
    }
}

@Composable
private fun ChangeText(change: Float?) {
    val (text, color) = when {
        change == null -> stringResource(R.string.insights_first_week) to MaterialTheme.colorScheme.onSurfaceVariant

        abs(change) < SAME_THRESHOLD -> stringResource(R.string.insights_same) to
            MaterialTheme.colorScheme.onSurfaceVariant

        change < 0 -> stringResource(R.string.insights_less, (-change * PERCENT).roundToInt()) to DmTheme.colors.success

        else -> stringResource(R.string.insights_more, (change * PERCENT).roundToInt()) to DmTheme.colors.warning
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

@Composable
private fun AppsCard(state: InsightsUiState) {
    DmCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.insights_apps), style = MaterialTheme.typography.titleMedium)
        if (state.apps.isEmpty()) {
            Text(
                stringResource(R.string.insights_no_usage),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            state.apps.forEach { row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(32.dp)) {
                        row.icon?.let { Image(it, contentDescription = null, Modifier.size(32.dp)) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(row.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(
                                R.string.insights_app_line,
                                durationText(row.stats.todayMillis),
                                durationText(row.stats.weekMillis),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** P8.17: Emergency uses this week, by reason. Honest, never shaming. */
@Composable
private fun EmergencyCard(week: WeekStats) {
    DmCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(DmTheme.colors.dangerContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = DmTheme.colors.danger)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.insights_emergency), style = MaterialTheme.typography.titleMedium)
                val reasons = EmergencyReason.entries.mapNotNull { r ->
                    week.emergencyReasons[r]?.let {
                        stringResource(R.string.insights_reason_count, it, stringResource(r.labelRes))
                    }
                }
                Text(
                    if (week.emergencyUses == 0) {
                        stringResource(R.string.insights_emergency_none)
                    } else {
                        (
                            listOf(
                                pluralStringResource(
                                    R.plurals.insights_emergency_count,
                                    week.emergencyUses,
                                    week.emergencyUses,
                                ),
                            ) +
                                reasons
                            )
                            .joinToString(" · ")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RowScope.DayBar(fraction: Float, label: String, a11y: String, isToday: Boolean, index: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val height by animateFloatAsState(fraction, dmTween(), label = "bar$index")
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics(mergeDescendants = true) { contentDescription = a11y },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(height.coerceAtLeast(MIN_BAR))
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(if (isToday) primary else primary.copy(alpha = 0.25f)),
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private val EmergencyReason.labelRes: Int
    get() = when (this) {
        EmergencyReason.CALL -> R.string.insights_reason_call
        EmergencyReason.NAVIGATION -> R.string.insights_reason_navigation
        EmergencyReason.WORK -> R.string.insights_reason_work
        EmergencyReason.OTHER -> R.string.insights_reason_other
    }

private const val PERCENT = 100f
private const val SAME_THRESHOLD = 0.05f
private const val MIN_BAR = 0.02f
