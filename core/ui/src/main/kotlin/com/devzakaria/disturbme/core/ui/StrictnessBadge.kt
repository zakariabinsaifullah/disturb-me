package com.devzakaria.disturbme.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.Strictness

/** A small pill showing a rule's strictness: the shield fills up as the rule gets stricter. */
@Composable
fun StrictnessBadge(strictness: Strictness, modifier: Modifier = Modifier) {
    val ext = DmTheme.colors
    val (icon, content, container) = when (strictness) {
        Strictness.EASY -> Triple(Icons.Outlined.Shield, ext.success, ext.successContainer)
        Strictness.NORMAL -> Triple(Icons.Rounded.GppGood, ext.warning, ext.warningContainer)
        Strictness.STRICT -> Triple(Icons.Rounded.Shield, ext.danger, ext.dangerContainer)
    }
    Surface(modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(stringResource(strictness.labelRes), style = MaterialTheme.typography.labelMedium)
        }
    }
}
