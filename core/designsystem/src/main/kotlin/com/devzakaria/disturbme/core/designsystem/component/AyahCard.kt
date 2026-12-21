package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme

/** An ayah or hadith: Arabic (right to left, Amiri), a translation, and the reference in gold. */
@Composable
fun AyahCard(
    arabic: String,
    translation: String,
    reference: String,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    DmCard(modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = arabic,
                style = DmTheme.typography.arabic,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start, // Start is the right edge for right-to-left text
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                translation,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(reference, style = MaterialTheme.typography.labelMedium, color = DmTheme.colors.goldText)
        }
    }
}
