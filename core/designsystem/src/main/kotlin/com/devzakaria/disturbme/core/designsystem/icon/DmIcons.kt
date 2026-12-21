package com.devzakaria.disturbme.core.designsystem.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The app's icon set: Material Symbols (rounded) for general UI, plus custom line icons drawn on the same
 * 24 dp grid with a 2 dp stroke for the five prayer times, the crescent and the Cover screen.
 */
object DmIcons {
    val Fajr: ImageVector by lazy {
        lineIcon(
            "Fajr",
            "M3,18 L21,18", // horizon
            "M8,18 A4,4 0 0,1 16,18", // sun about to rise
            "M8,21 L16,21",
        ) { filled("M18,3.5 L18.8,5.2 L20.5,6 L18.8,6.8 L18,8.5 L17.2,6.8 L15.5,6 L17.2,5.2 Z") }
    }

    val Dhuhr: ImageVector by lazy {
        lineIcon(
            "Dhuhr",
            "M12,8 A4,4 0 1,1 11.99,8 Z",
            "M12,2.5 L12,4.5",
            "M12,19.5 L12,21.5",
            "M2.5,12 L4.5,12",
            "M19.5,12 L21.5,12",
            "M5.3,5.3 L6.7,6.7",
            "M17.3,17.3 L18.7,18.7",
            "M5.3,18.7 L6.7,17.3",
            "M17.3,6.7 L18.7,5.3",
        )
    }

    val Asr: ImageVector by lazy {
        lineIcon(
            "Asr",
            "M15,7 A3.5,3.5 0 1,1 14.99,7 Z", // sun past its peak, lower right
            "M15,2.5 L15,4",
            "M20.5,10.5 L22,10.5",
            "M18.9,6.6 L20,5.5",
            "M3,20 L21,20", // ground
            "M6,20 L6,14 L9,11 L12,14 L12,20", // a long afternoon shadow-casting roof
        )
    }

    val Maghrib: ImageVector by lazy {
        lineIcon(
            "Maghrib",
            "M3,15 L21,15", // horizon
            "M7,15 A5,5 0 0,1 17,15", // sun setting
            "M7,18.5 L17,18.5", // reflection
            "M9.5,21.5 L14.5,21.5",
            "M12,3 L12,6.5",
            "M10,5 L12,7 L14,5", // going down
        )
    }

    val Isha: ImageVector by lazy {
        lineIcon(
            "Isha",
            "M14.5,3.5 A8.5,8.5 0 1,0 20.5,15.5 A7,7 0 0,1 14.5,3.5 Z",
        ) { filled("M19,3 L19.8,4.7 L21.5,5.5 L19.8,6.3 L19,8 L18.2,6.3 L16.5,5.5 L18.2,4.7 Z") }
    }

    /** Filled crescent, for the app mark and Ramadan accents. */
    val Crescent: ImageVector by lazy {
        icon("Crescent") { filled("M14.5,2.5 A9.5,9.5 0 1,0 21.5,16 A7.8,7.8 0 0,1 14.5,2.5 Z") }
    }

    /** A phone with its screen fully covered: the Cover screen disturb type. */
    val CoverScreen: ImageVector by lazy {
        lineIcon(
            "CoverScreen",
            "M8,2.5 L16,2.5 A2,2 0 0,1 18,4.5 L18,19.5 A2,2 0 0,1 16,21.5 L8,21.5 A2,2 0 0,1 6,19.5 " +
                "L6,4.5 A2,2 0 0,1 8,2.5 Z",
            "M10.5,18.5 L13.5,18.5",
        ) { filled("M8.5,5 L15.5,5 L15.5,15.5 L8.5,15.5 Z") }
    }

    // Material Symbols used across the app, collected here so screens import one place.
    val Mosque = Icons.Rounded.Mosque
    val Notification = Icons.Rounded.NotificationsActive
    val Alarm = Icons.Rounded.Alarm
    val ScreenLock = Icons.Rounded.Lock
    val Hourglass = Icons.Rounded.HourglassBottom
    val Shield = Icons.Rounded.Shield
    val Check = Icons.Rounded.Check
    val Close = Icons.Rounded.Close
}

private class IconScope(val builder: ImageVector.Builder) {
    fun filled(path: String) {
        builder.addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
    }
}

private fun icon(name: String, block: IconScope.() -> Unit): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
)
    .also { IconScope(it).block() }
    .build()

private fun lineIcon(name: String, vararg strokes: String, extra: IconScope.() -> Unit = {}): ImageVector = icon(name) {
    strokes.forEach { path ->
        builder.addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    extra()
}
