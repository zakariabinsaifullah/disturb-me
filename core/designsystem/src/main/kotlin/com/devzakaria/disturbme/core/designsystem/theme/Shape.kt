package com.devzakaria.disturbme.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Chips and small tags 8, inputs 12, buttons 16, cards 24, sheets and dialogs 28. */
internal val DmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    // Cards: a calm 16 dp everywhere (cards, option cards, the hero skies, the cover panel).
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
