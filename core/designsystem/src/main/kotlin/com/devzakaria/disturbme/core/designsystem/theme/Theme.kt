package com.devzakaria.disturbme.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Emerald,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = Gold,
    onSecondary = Ink,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    background = Ivory,
    onBackground = Ink,
    surface = Ivory,
    onSurface = Ink,
    surfaceVariant = EmeraldContainer.copy(alpha = 0.45f),
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1EEE7),
    surfaceContainerHigh = Color(0xFFEBE8E0),
    surfaceContainerHighest = Color(0xFFE5E2DA),
    outline = OutlineLight,
    error = Coral,
    onError = Color.White,
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = MintEmerald,
    onPrimary = Night,
    primaryContainer = MintEmeraldContainer,
    onPrimaryContainer = OnMintEmeraldContainer,
    secondary = WarmGold,
    onSecondary = Night,
    secondaryContainer = WarmGoldContainer,
    onSecondaryContainer = OnWarmGoldContainer,
    background = Night,
    onBackground = Mist,
    surface = Night,
    onSurface = Mist,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = MistMuted,
    surfaceContainerLowest = Night,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF243530),
    outline = OutlineDark,
    error = CoralLight,
    onError = Night,
)

/**
 * The Disturb Me theme.
 *
 * - Dynamic (wallpaper) colour is off by default so the brand looks the same on every phone.
 * - Text uses Hind Siliguri when the app language is Bangla and Plus Jakarta Sans otherwise.
 * - Extra tokens live on [DmTheme]: semantic colours, timer/Arabic text styles, spacing, reduced motion.
 */
@Composable
fun DisturbMeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> DarkColors

        else -> LightColors
    }
    val isBangla = LocalConfiguration.current.locales[0].language == BANGLA
    val typography = remember(isBangla) { dmTypography(isBangla) }
    val extendedTypography = remember(isBangla) { dmExtendedTypography(isBangla) }

    CompositionLocalProvider(
        LocalDmColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
        LocalDmTypography provides extendedTypography,
        LocalDmSpacing provides DmSpacing(),
        LocalReducedMotion provides rememberReducedMotion(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DmShapes,
            content = content,
        )
    }
}

private const val BANGLA = "bn"

/** Disturb Me tokens that Material 3 has no slot for. */
object DmTheme {
    val colors: DmExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalDmColors.current

    val typography: DmTypography
        @Composable @ReadOnlyComposable
        get() = LocalDmTypography.current

    val spacing: DmSpacing
        @Composable @ReadOnlyComposable
        get() = LocalDmSpacing.current

    val reducedMotion: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalReducedMotion.current
}
