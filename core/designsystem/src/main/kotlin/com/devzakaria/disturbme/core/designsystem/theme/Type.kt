package com.devzakaria.disturbme.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.devzakaria.disturbme.core.designsystem.R

private fun jakarta(weight: Int) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Latin text: headings and body (one variable font keeps the app small). */
val PlusJakartaSans = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))

/** Bangla text. It also contains Latin glyphs, so mixed text stays consistent. */
val HindSiliguri = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold),
)

/** Arabic: ayat and du'a. */
val Amiri = FontFamily(Font(R.font.amiri_regular, FontWeight.Normal))

/** Bangla has tall conjuncts (ক্ষ, ন্ত, স্ট) and vowel signs above and below, so it needs more line height. */
private const val BANGLA_LINE_HEIGHT_SCALE = 1.22f

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    lineScale: Float,
    letterSpacing: TextUnit = 0.sp,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (lineHeight * lineScale).sp,
    letterSpacing = letterSpacing,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

internal fun dmTypography(isBangla: Boolean): Typography {
    val f = if (isBangla) HindSiliguri else PlusJakartaSans
    val s = if (isBangla) BANGLA_LINE_HEIGHT_SCALE else 1f
    val tight = if (isBangla) 0.sp else (-0.02).em
    return Typography(
        displayLarge = style(f, FontWeight.Bold, 52, 60, s, tight),
        displayMedium = style(f, FontWeight.Bold, 40, 48, s, tight),
        displaySmall = style(f, FontWeight.SemiBold, 32, 40, s, tight),
        headlineLarge = style(f, FontWeight.Bold, 30, 38, s, tight),
        headlineMedium = style(f, FontWeight.Bold, 26, 34, s, tight),
        headlineSmall = style(f, FontWeight.SemiBold, 22, 30, s),
        titleLarge = style(f, FontWeight.SemiBold, 20, 28, s),
        titleMedium = style(f, FontWeight.SemiBold, 16, 24, s),
        titleSmall = style(f, FontWeight.SemiBold, 14, 20, s),
        bodyLarge = style(f, FontWeight.Normal, 16, 24, s),
        bodyMedium = style(f, FontWeight.Normal, 14, 20, s),
        bodySmall = style(f, FontWeight.Normal, 12, 16, s),
        labelLarge = style(f, FontWeight.SemiBold, 14, 20, s),
        labelMedium = style(f, FontWeight.Medium, 12, 16, s),
        labelSmall = style(f, FontWeight.Medium, 11, 16, s),
    )
}

/** Styles beyond Material's scale: timers (tabular digits so countdowns don't jitter) and Arabic. */
@Immutable
data class DmTypography(
    val timerLarge: TextStyle,
    val timerMedium: TextStyle,
    val timerSmall: TextStyle,
    val arabic: TextStyle,
    val arabicSmall: TextStyle,
)

private const val TABULAR_FIGURES = "tnum"

internal fun dmExtendedTypography(isBangla: Boolean): DmTypography {
    val f = if (isBangla) HindSiliguri else PlusJakartaSans
    fun timer(size: Int, weight: FontWeight) = TextStyle(
        fontFamily = f,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = (size * 1.15f).sp,
        letterSpacing = if (isBangla) 0.sp else (-0.03).em,
        fontFeatureSettings = TABULAR_FIGURES,
    )
    fun arabic(size: Int, lineHeight: Int) = TextStyle(
        fontFamily = Amiri,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        textDirection = TextDirection.Rtl,
    )
    return DmTypography(
        timerLarge = timer(56, FontWeight.Bold),
        timerMedium = timer(34, FontWeight.Bold),
        timerSmall = timer(20, FontWeight.SemiBold),
        arabic = arabic(26, 48),
        arabicSmall = arabic(20, 36),
    )
}

val LocalDmTypography = staticCompositionLocalOf { dmExtendedTypography(isBangla = false) }
