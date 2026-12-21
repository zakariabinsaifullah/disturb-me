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
import com.devzakaria.disturbme.feature.onboarding.R

/** P3.2: what the user wants help with. Drives which permissions are asked and which rules are offered. */
@Composable
internal fun GoalsStep(goals: Set<Goal>, onToggle: (Goal) -> Unit, modifier: Modifier = Modifier) {
    StepScaffold(stringResource(R.string.onb_goals_title), stringResource(R.string.onb_goals_subtitle), modifier) {
        SelectableOptionCard(
            title = stringResource(R.string.onb_goal_prayer),
            description = stringResource(R.string.onb_goal_prayer_desc),
            icon = DmIcons.Mosque,
            selected = Goal.PRAYER in goals,
            onClick = { onToggle(Goal.PRAYER) },
            multiSelect = true,
        )
        SelectableOptionCard(
            title = stringResource(R.string.onb_goal_social),
            description = stringResource(R.string.onb_goal_social_desc),
            icon = Icons.Rounded.PhoneAndroid,
            selected = Goal.LESS_SOCIAL in goals,
            onClick = { onToggle(Goal.LESS_SOCIAL) },
            multiSelect = true,
        )
        SelectableOptionCard(
            title = stringResource(R.string.onb_goal_focus),
            description = stringResource(R.string.onb_goal_focus_desc),
            icon = Icons.Rounded.MenuBook,
            selected = Goal.FOCUS in goals,
            onClick = { onToggle(Goal.FOCUS) },
            multiSelect = true,
        )
    }
}
