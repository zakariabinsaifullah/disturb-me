package com.devzakaria.disturbme.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme

enum class DmButtonStyle {
    /** The one main action on a screen. */
    Primary,

    /** A secondary action that still deserves weight. */
    Tonal,

    /** A secondary action with less weight. */
    Outline,

    /** The quietest action (Cancel, Skip). */
    Text,

    /** Emergency and destructive actions only. */
    Danger,
}

private val ButtonHeight = 52.dp
private val ButtonPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)

@Composable
fun DmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DmButtonStyle = DmButtonStyle.Primary,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val sized = modifier
        .defaultMinSize(minHeight = ButtonHeight)
        .pressScale(interaction)
    val content: @Composable () -> Unit = {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
    when (style) {
        DmButtonStyle.Outline -> OutlinedButton(
            onClick = onClick,
            modifier = sized,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = ButtonPadding,
            interactionSource = interaction,
        ) { content() }

        DmButtonStyle.Text -> TextButton(
            onClick = onClick,
            modifier = sized,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            contentPadding = ButtonPadding,
            interactionSource = interaction,
        ) { content() }

        else -> Button(
            onClick = onClick,
            modifier = sized,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            colors = filledColors(style),
            contentPadding = ButtonPadding,
            interactionSource = interaction,
        ) { content() }
    }
}

@Composable
private fun filledColors(style: DmButtonStyle): ButtonColors = when (style) {
    DmButtonStyle.Tonal -> ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    DmButtonStyle.Danger -> ButtonDefaults.buttonColors(
        containerColor = DmTheme.colors.danger,
        contentColor = MaterialTheme.colorScheme.onError,
    )

    else -> ButtonDefaults.buttonColors()
}
