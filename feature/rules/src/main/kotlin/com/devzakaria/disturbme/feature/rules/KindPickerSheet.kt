package com.devzakaria.disturbme.feature.rules

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmBottomSheet
import com.devzakaria.disturbme.core.designsystem.component.SelectableOptionCard
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.feature.rules.editor.RuleDraft

/**
 * What a new rule starts from: the three kinds, plus ready-made shapes of them. Names match [TriggerKind] for the
 * plain kinds, so a route saved with a kind name still opens.
 */
internal enum class RuleTemplate(val kind: TriggerKind) {
    PRAYER(TriggerKind.PRAYER),

    /** P12.3: only an Alarm at Fajr. */
    FAJR_WAKE_UP(TriggerKind.PRAYER),
    APP_LIMIT(TriggerKind.APP_LIMIT),
    SCHEDULE(TriggerKind.SCHEDULE),
    ;

    fun draft(defaultName: String) = when (this) {
        FAJR_WAKE_UP -> RuleDraft.fajrWakeUp(defaultName)
        else -> RuleDraft.new(kind, defaultName)
    }

    companion object {
        /** A route's kind string; unknown values (an older build's route) read as null. */
        fun parse(name: String): RuleTemplate? = entries.firstOrNull { it.name == name }
    }
}

/** "What should this rule do?": the first choice of the create flow. */
@Composable
internal fun KindPickerSheet(onPick: (RuleTemplate, String) -> Unit, onDismiss: () -> Unit) {
    DmBottomSheet(onDismissRequest = onDismiss) {
        KindOptions(onPick, Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp))
    }
}

/** The kinds of rule, each with what it does. Used by the sheet and by the editor's first screen. */
@Composable
internal fun KindOptions(onPick: (RuleTemplate, String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.kind_title), style = MaterialTheme.typography.headlineSmall)
        RuleTemplate.entries.forEach { template ->
            val name = stringResource(template.defaultNameRes)
            SelectableOptionCard(
                title = stringResource(template.titleRes),
                description = stringResource(template.bodyRes),
                icon = template.icon,
                selected = false,
                onClick = { onPick(template, name) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val RuleTemplate.icon: ImageVector
    get() = if (this == RuleTemplate.FAJR_WAKE_UP) DmIcons.Alarm else kind.icon

@get:StringRes
private val RuleTemplate.titleRes: Int
    get() = when (this) {
        RuleTemplate.PRAYER -> R.string.kind_prayer
        RuleTemplate.FAJR_WAKE_UP -> R.string.kind_fajr
        RuleTemplate.APP_LIMIT -> R.string.kind_limit
        RuleTemplate.SCHEDULE -> R.string.kind_focus
    }

@get:StringRes
private val RuleTemplate.bodyRes: Int
    get() = when (this) {
        RuleTemplate.PRAYER -> R.string.kind_prayer_body
        RuleTemplate.FAJR_WAKE_UP -> R.string.kind_fajr_body
        RuleTemplate.APP_LIMIT -> R.string.kind_limit_body
        RuleTemplate.SCHEDULE -> R.string.kind_focus_body
    }

@get:StringRes
internal val RuleTemplate.defaultNameRes: Int
    get() = when (this) {
        RuleTemplate.PRAYER -> R.string.default_name_prayer
        RuleTemplate.FAJR_WAKE_UP -> R.string.default_name_fajr
        RuleTemplate.APP_LIMIT -> R.string.default_name_limit
        RuleTemplate.SCHEDULE -> R.string.default_name_focus
    }
