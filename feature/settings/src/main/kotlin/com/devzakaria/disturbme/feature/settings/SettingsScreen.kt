package com.devzakaria.disturbme.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.component.DmChip
import com.devzakaria.disturbme.core.designsystem.component.DmSwitch
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.DigitPreference
import com.devzakaria.disturbme.core.model.ThemePreference
import com.devzakaria.disturbme.core.ui.SectionHeader

/** The support address on the Play listing and in the privacy policy (P11.8, P11.1). */
private const val SUPPORT_EMAIL = "zbinsaifullah@gmail.com"

@Composable
internal fun SettingsRoute(links: SettingsLinks, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    SettingsScreen(
        state = state,
        version = version,
        actions = SettingsActions(
            onLanguage = viewModel::setLanguage,
            onDigits = viewModel::setDigits,
            onTheme = viewModel::setTheme,
            on24Hour = viewModel::set24Hour,
            onBattery = { context.open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
            onFeedback = { context.open(feedbackEmail(version)) },
        ),
        links = links,
    )
}

data class SettingsActions(
    val onLanguage: (AppLanguage) -> Unit = {},
    val onDigits: (DigitPreference) -> Unit = {},
    val onTheme: (ThemePreference) -> Unit = {},
    val on24Hour: (Boolean) -> Unit = {},
    val onBattery: () -> Unit = {},
    val onFeedback: () -> Unit = {},
)

/** P8.18–P8.20 in one calm list. */
@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    version: String,
    actions: SettingsActions,
    links: SettingsLinks,
    modifier: Modifier = Modifier,
) {
    val s = state.settings ?: return
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md),
    ) {
        AppearanceCard(s, actions)
        SectionHeader(stringResource(R.string.settings_prayer))
        LinkCard(
            listOf(
                Link(
                    R.string.settings_prayer_times,
                    stringResource(R.string.settings_prayer_times_body),
                    links.onPrayerSettings,
                ),
            ),
        )
        SectionHeader(stringResource(R.string.settings_protection))
        LinkCard(
            listOf(
                Link(
                    R.string.settings_permissions,
                    if (state.missingPermissions == 0) {
                        stringResource(R.string.settings_permissions_ok)
                    } else {
                        val n = state.missingPermissions
                        pluralStringResource(R.plurals.settings_permissions_missing, n, n)
                    },
                    links.onPermissions,
                    warn = state.missingPermissions > 0,
                ),
                Link(
                    R.string.settings_reliability,
                    stringResource(R.string.settings_reliability_body),
                    links.onReliability,
                ),
                Link(R.string.settings_battery, stringResource(R.string.settings_battery_body), actions.onBattery),
            ),
        )
        SectionHeader(stringResource(R.string.settings_about))
        LinkCard(
            listOf(
                Link(R.string.settings_privacy, stringResource(R.string.settings_privacy_body), links.onPrivacy),
                Link(R.string.settings_licences, null, links.onLicences),
                Link(R.string.settings_feedback, stringResource(R.string.settings_feedback_body), actions.onFeedback),
            ),
        )
        Text(
            stringResource(R.string.settings_version, version),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

/** Language, numbers, theme and clock (P8.18). */
@Composable
private fun AppearanceCard(s: com.devzakaria.disturbme.core.model.UserSettings, actions: SettingsActions) {
    SectionHeader(stringResource(R.string.settings_appearance))
    DmCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ChoiceRow(R.string.settings_language, AppLanguage.entries, s.language, actions.onLanguage) {
                it.labelRes
            }
            ChoiceRow(R.string.settings_digits, DigitPreference.entries, s.digits, actions.onDigits) { it.labelRes }
            ChoiceRow(R.string.settings_theme, ThemePreference.entries, s.theme, actions.onTheme) { it.labelRes }
            Row(
                Modifier.toggleable(s.use24HourClock, role = Role.Switch, onValueChange = actions.on24Hour),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_24h), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.settings_24h_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DmSwitch(checked = s.use24HourClock, onCheckedChange = null)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceRow(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                DmChip(stringResource(label(option)), option == selected, { onSelect(option) })
            }
        }
    }
}

private data class Link(
    @StringRes val title: Int,
    val body: String?,
    val onClick: () -> Unit,
    val warn: Boolean = false,
)

@Composable
private fun LinkCard(links: List<Link>) {
    DmCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
        links.forEachIndexed { i, link ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = ROW_INSET))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = link.onClick)
                    // The same 20 dp inset as every other card, so text lines up down the page.
                    .padding(horizontal = ROW_INSET, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(link.title), style = MaterialTheme.typography.titleSmall)
                    link.body?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (link.warn) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No browser or settings page for it on this phone: nothing to open.
    }
}

private val AppLanguage.labelRes: Int
    get() = when (this) {
        AppLanguage.SYSTEM -> R.string.settings_language_system
        AppLanguage.ENGLISH -> R.string.settings_language_english
        else -> R.string.settings_language_bangla
    }

private val DigitPreference.labelRes: Int
    get() = when (this) {
        DigitPreference.AUTO -> R.string.settings_digits_auto
        DigitPreference.LATIN -> R.string.settings_digits_latin
        DigitPreference.BANGLA -> R.string.settings_digits_bangla
    }

private val ThemePreference.labelRes: Int
    get() = when (this) {
        ThemePreference.SYSTEM -> R.string.settings_theme_system
        ThemePreference.LIGHT -> R.string.settings_theme_light
        ThemePreference.DARK -> R.string.settings_theme_dark
    }

private val ROW_INSET = 20.dp

/**
 * An email to support with the app version and phone filled in (the details a bug report needs). The user
 * sees and sends it themselves; nothing is sent automatically.
 */
private fun feedbackEmail(version: String): Intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
    putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
    putExtra(Intent.EXTRA_SUBJECT, "Disturb Me $version feedback")
    putExtra(
        Intent.EXTRA_TEXT,
        buildString {
            append(System.lineSeparator().repeat(2))
            append("---").append(System.lineSeparator())
            append("App $version · Android ${android.os.Build.VERSION.RELEASE} · ")
            append("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
        },
    )
}
