package com.devzakaria.disturbme.feature.onboarding.steps

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.designsystem.component.SelectableOptionCard
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.ui.R as UiR
import com.devzakaria.disturbme.feature.onboarding.R

/** P3.12: one ready-made rule per goal, all ticked; untick to skip. */
@Composable
internal fun FirstRulesStep(
    goals: Set<Goal>,
    selected: Set<Goal>,
    onToggle: (Goal) -> Unit,
    modifier: Modifier = Modifier,
) {
    StepScaffold(stringResource(R.string.onb_rules_title), stringResource(R.string.onb_rules_subtitle), modifier) {
        if (Goal.PRAYER in goals) {
            SelectableOptionCard(
                title = stringResource(UiR.string.starter_prayer_name),
                description = stringResource(R.string.starter_prayer_desc),
                icon = DmIcons.Mosque,
                selected = Goal.PRAYER in selected,
                onClick = { onToggle(Goal.PRAYER) },
                multiSelect = true,
            )
        }
        if (Goal.LESS_SOCIAL in goals) {
            SelectableOptionCard(
                title = stringResource(UiR.string.starter_social_name),
                description = stringResource(R.string.starter_social_desc),
                icon = Icons.Rounded.PhoneAndroid,
                selected = Goal.LESS_SOCIAL in selected,
                onClick = { onToggle(Goal.LESS_SOCIAL) },
                multiSelect = true,
            )
        }
        if (Goal.FOCUS in goals) {
            SelectableOptionCard(
                title = stringResource(UiR.string.starter_focus_name),
                description = stringResource(R.string.starter_focus_desc),
                icon = Icons.Rounded.MenuBook,
                selected = Goal.FOCUS in selected,
                onClick = { onToggle(Goal.FOCUS) },
                multiSelect = true,
            )
        }
    }
}
