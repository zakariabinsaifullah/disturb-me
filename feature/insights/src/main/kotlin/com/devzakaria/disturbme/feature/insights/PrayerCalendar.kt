package com.devzakaria.disturbme.feature.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.currentDigitStyle
import com.devzakaria.disturbme.core.ui.labelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** P8.16: a month of check-ins. Each day shows five dots, one per prayer, coloured by the answer. */
@Composable
internal fun PrayerCalendarCard(state: InsightsUiState, onPrevious: () -> Unit, onNext: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val digits = currentDigitStyle(state.digits)
    DmCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.insights_prayer_log), style = MaterialTheme.typography.titleMedium)
                Text(
                    state.month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).withDigits(digits),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.insights_prev_month))
            }
            IconButton(onClick = onNext, enabled = state.canGoToNextMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.insights_next_month))
            }
        }
        Row(Modifier.padding(top = 8.dp)) {
            MonthGrid.weekDays.forEach { day ->
                Text(
                    day.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        MonthGrid.weeks(state.month).forEach { week ->
            Row {
                week.forEach { date ->
                    Box(Modifier.weight(1f).aspectRatio(CELL_RATIO)) {
                        if (date != null) DayCell(date, state, digits)
                    }
                }
            }
        }
        Legend()
    }
}

@Composable
private fun DayCell(date: LocalDate, state: InsightsUiState, digits: com.devzakaria.disturbme.core.i18n.DigitStyle) {
    val log = state.monthLog[date].orEmpty()
    val isToday = date == state.today
    val future = date.isAfter(state.today)
    val description = Waqt.entries.map { w ->
        "${stringResource(w.labelRes)} ${log[w]?.let { stringResource(it.legendRes) } ?: "—"}"
    }.joinToString(", ")
    Column(
        Modifier
            .fillMaxWidth()
            .padding(2.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (isToday) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .semantics(mergeDescendants = true) {
                contentDescription = "${date.dayOfMonth.toString().withDigits(digits)}: $description"
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            date.dayOfMonth.toString().withDigits(digits),
            style = MaterialTheme.typography.labelMedium,
            color = if (future) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Waqt.entries.forEach { w ->
                Dot(log[w]?.let { statusColor(it) } ?: MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun Legend() {
    Row(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(PrayerStatus.ON_TIME, PrayerStatus.LATE, PrayerStatus.MISSED).forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Dot(statusColor(s), size = 8)
                Text(stringResource(s.legendRes), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun Dot(color: Color, size: Int = 5) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(color))
}

@Composable
private fun statusColor(status: PrayerStatus): Color = when (status) {
    PrayerStatus.ON_TIME -> DmTheme.colors.success
    PrayerStatus.LATE -> DmTheme.colors.warning
    PrayerStatus.MISSED -> DmTheme.colors.danger
    else -> MaterialTheme.colorScheme.outlineVariant
}

private val PrayerStatus.legendRes: Int
    get() = when (this) {
        PrayerStatus.LATE -> R.string.insights_legend_late
        PrayerStatus.MISSED -> R.string.insights_legend_missed
        else -> R.string.insights_legend_on_time
    }

private const val CELL_RATIO = 0.9f
