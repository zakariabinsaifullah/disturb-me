package com.devzakaria.disturbme.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colours Material 3 has no slot for. Read them with `DmTheme.colors`. */
@Immutable
data class DmExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val gold: Color,
    /** Gold dark enough for text on light surfaces (AA contrast). */
    val goldText: Color,
    /** Tint for the geometric pattern drawn behind hero cards (used at low alpha). */
    val pattern: Color,
    /** Fill and border of glass cards placed on top of sky gradients. */
    val glass: Color,
    val glassBorder: Color,
    /** Text and icons drawn on sky gradients. */
    val onSky: Color,
    val onSkyMuted: Color,
)

internal val LightExtendedColors = DmExtendedColors(
    success = SuccessLight,
    successContainer = SuccessContainerLight,
    warning = WarningLight,
    warningContainer = WarningContainerLight,
    danger = DangerLight,
    dangerContainer = DangerContainerLight,
    gold = Gold,
    goldText = Color(0xFF7D5E1F),
    pattern = Emerald,
    glass = Color.White.copy(alpha = 0.16f),
    glassBorder = Color.White.copy(alpha = 0.28f),
    onSky = Color.White,
    onSkyMuted = Color.White.copy(alpha = 0.78f),
)

internal val DarkExtendedColors = DmExtendedColors(
    success = SuccessDark,
    successContainer = SuccessContainerDark,
    warning = WarningDark,
    warningContainer = WarningContainerDark,
    danger = CoralLight,
    dangerContainer = DangerContainerDark,
    gold = WarmGold,
    goldText = WarmGold,
    pattern = MintEmerald,
    glass = Color.White.copy(alpha = 0.10f),
    glassBorder = Color.White.copy(alpha = 0.18f),
    onSky = Color.White,
    onSkyMuted = Color.White.copy(alpha = 0.74f),
)

val LocalDmColors = staticCompositionLocalOf { LightExtendedColors }
