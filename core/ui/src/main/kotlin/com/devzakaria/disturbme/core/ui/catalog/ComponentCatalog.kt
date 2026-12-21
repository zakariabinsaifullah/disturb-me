package com.devzakaria.disturbme.core.ui.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.AyahCard
import com.devzakaria.disturbme.core.designsystem.component.CountdownRing
import com.devzakaria.disturbme.core.designsystem.component.DmButton
import com.devzakaria.disturbme.core.designsystem.component.DmButtonStyle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.DmChip
import com.devzakaria.disturbme.core.designsystem.component.DmGlassCard
import com.devzakaria.disturbme.core.designsystem.component.DmSwitch
import com.devzakaria.disturbme.core.designsystem.component.PermissionCard
import com.devzakaria.disturbme.core.designsystem.component.SelectableOptionCard
import com.devzakaria.disturbme.core.designsystem.component.StepProgress
import com.devzakaria.disturbme.core.designsystem.component.TimeOfDaySky
import com.devzakaria.disturbme.core.designsystem.component.UsageProgressBar
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.designsystem.theme.SkyPhase
import com.devzakaria.disturbme.core.i18n.DigitStyle
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.ui.PrayerStrip
import com.devzakaria.disturbme.core.ui.PrayerStripItem
import com.devzakaria.disturbme.core.ui.R
import com.devzakaria.disturbme.core.ui.StrictnessBadge
import com.devzakaria.disturbme.core.ui.icon
import com.devzakaria.disturbme.core.ui.labelRes

private val SkyPhase.waqt: Waqt get() = Waqt.valueOf(name)

private const val AYAH_AN_NISA_103 = "إِنَّ ٱلصَّلَوٰةَ كَانَتْ عَلَى ٱلْمُؤْمِنِينَ كِتَٰبًا مَّوْقُوتًا"

/**
 * Every design-system component on one scrolling page (debug builds, task P1.22).
 * Screenshot tests render this page in light/dark, English/Bangla and large text.
 */
@Composable
fun ComponentCatalog(
    modifier: Modifier = Modifier,
    digitStyle: DigitStyle = DigitStyle.LATIN,
    scrollable: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md),
    ) {
        ButtonsSection()
        CardsSection(digitStyle)
        TimersSection(digitStyle)
        ChoicesSection()
        PrayerSection(digitStyle)
        ContentSection()
        IconsSection()
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(top = DmTheme.spacing.lg)
            .semantics { heading() },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonsSection() {
    SectionTitle(R.string.catalog_section_buttons)
    DmButton(stringResource(R.string.catalog_primary), onClick = {
    }, Modifier.fillMaxWidth(), leadingIcon = DmIcons.Shield)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DmButton(stringResource(R.string.catalog_tonal), onClick = {}, style = DmButtonStyle.Tonal)
        DmButton(stringResource(R.string.catalog_outline), onClick = {}, style = DmButtonStyle.Outline)
        DmButton(stringResource(R.string.catalog_text), onClick = {}, style = DmButtonStyle.Text)
        DmButton(stringResource(R.string.catalog_danger), onClick = {}, style = DmButtonStyle.Danger)
    }
}

@Composable
private fun CardsSection(digitStyle: DigitStyle) {
    SectionTitle(R.string.catalog_section_cards)
    DmCard(Modifier.fillMaxWidth(), onClick = {}) {
        Text(
            stringResource(R.string.catalog_card_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(stringResource(R.string.catalog_card_body), style = MaterialTheme.typography.titleMedium)
    }
    SkyPhase.entries.chunked(3).forEach { phases ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            phases.forEach { phase ->
                TimeOfDaySky(phase, Modifier.weight(1f).height(72.dp), shape = MaterialTheme.shapes.medium) {
                    Text(
                        stringResource(phase.waqt.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = DmTheme.colors.onSky,
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    )
                }
            }
            repeat(3 - phases.size) { Box(Modifier.weight(1f)) }
        }
    }
    TimeOfDaySky(SkyPhase.ASR, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        DmGlassCard(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CountdownRing(
                    remainingSeconds = 42 * 60L,
                    totalSeconds = 3 * 3_600L,
                    digitStyle = digitStyle,
                    size = 96.dp,
                    color = DmTheme.colors.onSky,
                    textColor = DmTheme.colors.onSky,
                )
                Column {
                    Text(
                        stringResource(R.string.catalog_sky_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = DmTheme.colors.onSkyMuted,
                    )
                    Text(
                        stringResource(Waqt.ASR.labelRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = DmTheme.colors.onSky,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimersSection(digitStyle: DigitStyle) {
    SectionTitle(R.string.catalog_section_timers)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        CountdownRing(
            remainingSeconds = 9 * 60L + 41,
            totalSeconds = 15 * 60L,
            digitStyle = digitStyle,
            size = 150.dp,
            label = stringResource(R.string.catalog_time_left),
        )
        CountdownRing(
            remainingSeconds = 75,
            totalSeconds = 15 * 60L,
            digitStyle = digitStyle,
            size = 150.dp,
            color = DmTheme.colors.warning,
        )
    }
    UsageProgressBar("YouTube", stringResource(R.string.catalog_usage_value_ok), fraction = 0.66f, leading = {
        AppDot("Y")
    })
    UsageProgressBar("Facebook", stringResource(R.string.catalog_usage_value_warn), fraction = 0.8f, leading = {
        AppDot("f")
    })
    UsageProgressBar("TikTok", stringResource(R.string.catalog_usage_value_over), fraction = 1.16f, leading = {
        AppDot("T")
    })
    StepProgress(current = 2, total = 4, title = stringResource(R.string.catalog_step_title))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoicesSection() {
    SectionTitle(R.string.catalog_section_choices)
    var selected by remember { mutableIntStateOf(0) }
    SelectableOptionCard(
        title = stringResource(R.string.catalog_option_cover),
        description = stringResource(R.string.catalog_option_cover_desc),
        icon = DmIcons.CoverScreen,
        selected = selected == 0,
        onClick = { selected = 0 },
    )
    SelectableOptionCard(
        title = stringResource(R.string.catalog_option_notification),
        description = stringResource(R.string.catalog_option_notification_desc),
        icon = DmIcons.Notification,
        selected = selected == 1,
        onClick = { selected = 1 },
    )
    var day by remember { mutableIntStateOf(0) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            R.string.catalog_chip_daily,
            R.string.catalog_chip_weekdays,
            R.string.catalog_chip_friday,
        ).forEachIndexed {
                i,
                label,
            ->
            DmChip(stringResource(label), selected = day == i, onClick = { day = i })
        }
    }
    var on by remember { mutableStateOf(true) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.catalog_switch),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        DmSwitch(checked = on, onCheckedChange = { on = it })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Strictness.entries.forEach { StrictnessBadge(it) }
    }
    var granted by remember { mutableStateOf(false) }
    PermissionCard(
        title = stringResource(R.string.catalog_permission_title),
        description = stringResource(R.string.catalog_permission_desc),
        icon = DmIcons.Hourglass,
        granted = granted,
        onGrant = { granted = true },
    )
    PermissionCard(
        title = stringResource(R.string.catalog_permission_alarm_title),
        description = stringResource(R.string.catalog_permission_alarm_desc),
        icon = DmIcons.Alarm,
        granted = true,
        onGrant = {},
    )
}

@Composable
private fun PrayerSection(digitStyle: DigitStyle) {
    SectionTitle(R.string.catalog_section_prayer)
    val times = listOf("4:52", "12:05", "4:21", "5:28", "6:46")
    val statuses =
        listOf(
            PrayerStatus.ON_TIME,
            PrayerStatus.LATE,
            PrayerStatus.CURRENT,
            PrayerStatus.UPCOMING,
            PrayerStatus.UPCOMING,
        )
    DmCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(8.dp)) {
        PrayerStrip(
            items = Waqt.entries.mapIndexed { i, waqt ->
                PrayerStripItem(waqt, times[i].withDigits(digitStyle), statuses[i])
            },
            onItemClick = {},
        )
    }
    DmCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(8.dp)) {
        PrayerStrip(
            items = Waqt.entries.mapIndexed { i, waqt ->
                PrayerStripItem(waqt, times[i], if (i == 2) PrayerStatus.MISSED else PrayerStatus.ON_TIME)
            },
            onItemClick = {},
        )
    }
}

@Composable
private fun ContentSection() {
    SectionTitle(R.string.catalog_section_content)
    AyahCard(
        title = stringResource(R.string.catalog_ayah_title),
        arabic = AYAH_AN_NISA_103,
        translation = stringResource(R.string.catalog_ayah_translation),
        reference = stringResource(R.string.catalog_ayah_reference),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsSection() {
    SectionTitle(R.string.catalog_section_icons)
    val icons = Waqt.entries.map { it.icon } + listOf(
        DmIcons.Crescent,
        DmIcons.Mosque,
        DmIcons.CoverScreen,
        DmIcons.Notification,
        DmIcons.Alarm,
        DmIcons.ScreenLock,
        DmIcons.Hourglass,
        DmIcons.Shield,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        icons.forEach { icon ->
            Box(
                Modifier
                    .size(52.dp)
                    .padding(2.dp),
                contentAlignment = Alignment.Center,
            ) {
                DmCard(contentPadding = PaddingValues(12.dp)) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/** Stand-in for an app icon in samples (real app icons come from the package manager in Phase 6). */
@Composable
private fun AppDot(letter: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(32.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                letter,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
