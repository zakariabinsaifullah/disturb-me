package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme

private val DefaultCardPadding = PaddingValues(20.dp)

/** The standard content card: soft surface, 24 dp corners, flat with a hairline border. */
@Composable
fun DmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentPadding: PaddingValues = DefaultCardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    val body: @Composable () -> Unit = { Column(Modifier.padding(contentPadding), content = content) }
    if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.pressScale(interaction),
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            border = border,
            interactionSource = interaction,
            content = body,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            border = border,
            content = body,
        )
    }
}

/** A translucent card for use on top of a [TimeOfDaySky]. Text inside should use DmTheme.colors.onSky. */
@Composable
fun DmGlassCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = DefaultCardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = DmTheme.colors.glass,
        contentColor = DmTheme.colors.onSky,
        border = BorderStroke(1.dp, DmTheme.colors.glassBorder),
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}
