package com.devzakaria.disturbme.feature.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.PrayerStatus

// Small pieces of a prayer row: the status chip and the reminder tags.

@Composable
internal fun StatusChip(status: PrayerStatus) {
    val (text, container, content) = when (status) {
        PrayerStatus.CURRENT -> Triple(
            R.string.prayer_status_now,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
        )

        PrayerStatus.ON_TIME -> Triple(
            R.string.prayer_status_on_time,
            DmTheme.colors.successContainer,
            DmTheme.colors.success,
        )

        PrayerStatus.LATE -> Triple(
            R.string.prayer_status_late,
            DmTheme.colors.warningContainer,
            DmTheme.colors.warning,
        )

        PrayerStatus.MISSED -> Triple(
            R.string.prayer_status_missed,
            DmTheme.colors.dangerContainer,
            DmTheme.colors.danger,
        )

        PrayerStatus.UNMARKED -> Triple(
            R.string.prayer_status_unmarked,
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )

        PrayerStatus.UPCOMING -> return
    }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content) {
        Text(
            stringResource(text),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun DisturbTag(icon: ImageVector, text: String) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun DisturbStep.icon(): ImageVector = when (type) {
    DisturbType.NOTIFICATION -> DmIcons.Notification
    DisturbType.ALARM -> DmIcons.Alarm
    DisturbType.SCREEN_LOCK -> DmIcons.ScreenLock
    DisturbType.COVER_SCREEN -> DmIcons.CoverScreen
}

@Composable
internal fun DisturbStep.label(): String = if (offsetMinutes < 0) {
    pluralStringResource(R.plurals.prayer_disturb_before, -offsetMinutes, -offsetMinutes)
} else {
    stringResource(R.string.prayer_disturb_at_time)
}
