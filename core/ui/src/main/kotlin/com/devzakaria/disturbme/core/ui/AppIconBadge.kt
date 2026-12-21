package com.devzakaria.disturbme.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A letter badge standing in for an app's icon in mock screens. Phase 6 (P6.10) replaces it with the real
 * icon from the package manager.
 */
@Composable
fun AppIconBadge(letter: String, color: Color, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Surface(shape = MaterialTheme.shapes.small, color = color, modifier = modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) {
            Text(letter, style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}
