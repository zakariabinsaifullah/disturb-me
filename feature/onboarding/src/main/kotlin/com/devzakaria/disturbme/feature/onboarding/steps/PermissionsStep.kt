package com.devzakaria.disturbme.feature.onboarding.steps

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.feature.onboarding.PermissionItem
import com.devzakaria.disturbme.feature.onboarding.R
import com.devzakaria.disturbme.feature.onboarding.permission.PermissionList

/** P3.4: only the permissions the chosen goals need, each explained, turning green when granted. */
@Composable
internal fun PermissionsStep(
    items: List<PermissionItem>,
    onRequest: (AppPermission) -> Unit,
    modifier: Modifier = Modifier,
) {
    StepScaffold(
        stringResource(R.string.onb_permissions_title),
        stringResource(R.string.onb_permissions_subtitle),
        modifier,
    ) {
        if (items.all { it.granted }) {
            Text(
                stringResource(R.string.onb_permissions_done),
                style = MaterialTheme.typography.titleMedium,
                color = DmTheme.colors.success,
            )
        }
        PermissionList(items, onRequest)
    }
}
