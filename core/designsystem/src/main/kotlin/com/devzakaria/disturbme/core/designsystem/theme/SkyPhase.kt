package com.devzakaria.disturbme.core.designsystem.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * The sky for each prayer time, used on the Home hero card, the Prayer tab and the Cover screen.
 * Kept separate from the prayer model so the design system has no domain dependency.
 */
enum class SkyPhase(internal val stops: List<Color>) {
    /** Indigo night turning to dawn pink. */
    FAJR(listOf(Color(0xFF1F2560), Color(0xFF5B4E93), Color(0xFFD98FA6))),

    /** Clear midday blue. */
    DHUHR(listOf(Color(0xFF145C9E), Color(0xFF3E8FD0), Color(0xFF79B8E6))),

    /** Warm afternoon amber. */
    ASR(listOf(Color(0xFF8E4F17), Color(0xFFC07A2C), Color(0xFFE0A85A))),

    /** Orange sunset fading to violet. */
    MAGHRIB(listOf(Color(0xFF3E2766), Color(0xFF9A3F68), Color(0xFFDB6B3A))),

    /** Deep navy night with stars. */
    ISHA(listOf(Color(0xFF060B1F), Color(0xFF0F1D45), Color(0xFF1C2E63))),
    ;

    val brush: Brush get() = Brush.verticalGradient(stops)

    /** Whether to scatter stars over this sky. */
    val hasStars: Boolean get() = this == ISHA || this == FAJR
}
