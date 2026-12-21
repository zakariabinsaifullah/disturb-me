package com.devzakaria.disturbme.feature.rules.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp

/** Loads an app's icon (cached by the editor's view model); null in previews and tests. */
internal val LocalAppIcons = compositionLocalOf<suspend (String) -> ImageBitmap?> { { null } }

/** An app icon that appears once loaded, keeping its space meanwhile so rows don't jump. */
@Composable
internal fun AppIcon(packageName: String, size: Dp) {
    val loader = LocalAppIcons.current
    val icon by produceState<ImageBitmap?>(null, packageName) { value = loader(packageName) }
    Box(Modifier.size(size)) {
        icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(size)) }
    }
}
