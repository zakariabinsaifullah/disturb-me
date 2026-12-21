package com.devzakaria.disturbme.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** P10.10: text colours against their backgrounds meet WCAG AA (4.5:1 for body text) in both themes. */
class ContrastTest {
    private fun ratio(fg: Color, bg: Color): Double {
        val a = fg.compositeOver(bg).luminance() + 0.05
        val b = bg.luminance() + 0.05
        return maxOf(a, b).toDouble() / minOf(a, b)
    }

    private fun check(name: String, fg: Color, bg: Color, min: Double = AA) =
        name.takeIf { ratio(fg, bg) < min }?.let { "$it: ${"%.2f".format(ratio(fg, bg))}" }

    @Test
    fun lightThemeText() {
        val failures = listOfNotNull(
            check("ink on ivory", Ink, Ivory),
            check("muted ink on ivory", InkMuted, Ivory),
            check("muted ink on white card", InkMuted, Color.White),
            check("emerald on ivory", Emerald, Ivory),
            check("white on emerald button", Color.White, Emerald),
            check("on emerald container", OnEmeraldContainer, EmeraldContainer),
            check("success text", SuccessLight, Ivory),
            check("warning badge", WarningLight, WarningContainerLight),
            check("danger text", DangerLight, Ivory),
            check("gold text", Color(0xFF7D5E1F), Ivory),
        )
        assertWithMessage("light theme pairs below AA").that(failures).isEmpty()
    }

    @Test
    fun darkThemeText() {
        val failures = listOfNotNull(
            check("mist on night", Mist, Night),
            check("muted mist on card", MistMuted, NightSurface),
            check("muted mist on raised card", MistMuted, NightSurfaceHigh),
            check("mint on night", MintEmerald, Night),
            check("night on mint button", Night, MintEmerald),
            check("on mint container", OnMintEmeraldContainer, MintEmeraldContainer),
            check("success text", SuccessDark, NightSurface),
            check("warning badge", WarningDark, WarningContainerDark),
            check("danger text", CoralLight, NightSurface),
            check("gold text", WarmGold, NightSurface),
        )
        assertWithMessage("dark theme pairs below AA").that(failures).isEmpty()
    }

    @Test
    fun textOnEverySkyStop() {
        val failures = SkyPhase.entries.flatMap { sky ->
            sky.stops.mapIndexedNotNull { i, stop ->
                check("white on $sky[$i]", Color.White, stop)
                    ?: check("muted white on $sky[$i]", Color.White.copy(alpha = SKY_MUTED_ALPHA), stop)
            }
        }
        assertWithMessage("sky stops below AA").that(failures).isEmpty()
    }

    private companion object {
        const val AA = 4.5
        const val SKY_MUTED_ALPHA = 0.85f
    }
}
