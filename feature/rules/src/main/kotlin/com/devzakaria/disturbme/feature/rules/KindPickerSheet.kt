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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmBottomSheet
import com.devzakaria.disturbme.core.designsystem.component.SelectableOptionCard
import com.devzakaria.disturbme.core.model.TriggerKind

/** "What should this rule do?": the first choice of the create flow. */
@Composable
internal fun KindPickerSheet(onPick: (TriggerKind, String) -> Unit, onDismiss: () -> Unit) {
    DmBottomSheet(onDismissRequest = onDismiss) {
        KindOptions(onPick, Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp))
    }
}

/** The three kinds of rule, each with what it does. Used by the sheet and by the editor's first screen. */
@Composable
internal fun KindOptions(onPick: (TriggerKind, String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.kind_title), style = MaterialTheme.typography.headlineSmall)
        TriggerKind.entries.forEach { kind ->
            val name = stringResource(kind.defaultNameRes)
            SelectableOptionCard(
                title = stringResource(kind.titleRes),
                description = stringResource(kind.bodyRes),
                icon = kind.icon,
                selected = false,
                onClick = { onPick(kind, name) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@get:StringRes
private val TriggerKind.titleRes: Int
    get() = when (this) {
        TriggerKind.PRAYER -> R.string.kind_prayer
        TriggerKind.APP_LIMIT -> R.string.kind_limit
        TriggerKind.SCHEDULE -> R.string.kind_focus
    }

@get:StringRes
private val TriggerKind.bodyRes: Int
    get() = when (this) {
        TriggerKind.PRAYER -> R.string.kind_prayer_body
        TriggerKind.APP_LIMIT -> R.string.kind_limit_body
        TriggerKind.SCHEDULE -> R.string.kind_focus_body
    }

@get:StringRes
internal val TriggerKind.defaultNameRes: Int
    get() = when (this) {
        TriggerKind.PRAYER -> R.string.default_name_prayer
        TriggerKind.APP_LIMIT -> R.string.default_name_limit
        TriggerKind.SCHEDULE -> R.string.default_name_focus
    }
