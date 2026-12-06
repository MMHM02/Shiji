package com.shiji.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class AppearancePaletteTest {
    @Test fun transFlagThemeAndCustomExtremesKeepTextReadable() {
        listOf(false, true).forEach { dark ->
            val base = baseShiJiColors(dark)
            val flag = ThemeAccent.TransFlag.applyTo(base, dark)
            assertEquals(ThemeAccent.TransFlag, ThemeAccent.fromStored("TransFlag"))
            assertNotEquals(base.background, flag.background)
            assertNotEquals(flag.primary, flag.secondary)
            assertReadable(flag.primary, flag.onPrimary)
            assertReadable(flag.secondaryContainer, flag.onSecondaryContainer)
            assertReadable(flag.tertiaryContainer, flag.onTertiaryContainer)

            val custom = applyAppearanceTones(flag, mapOf(
                AppearanceTone.Background to "#000000", AppearanceTone.Surface to "#FFFF00",
                AppearanceTone.Secondary to "#000000", AppearanceTone.Tertiary to "#FFFFFF"
            ), dark)
            assertEquals(flag.primary, custom.primary)
            assertNotEquals(flag.surface, custom.surface)
            assertReadable(custom.background, custom.onBackground)
            assertReadable(custom.surface, custom.onSurface)
            assertReadable(custom.secondary, custom.onSecondary)
            assertReadable(custom.tertiary, custom.onTertiary)
            val blackPrimary = checkNotNull(ThemeAccent.custom("#000000")).applyTo(base, dark)
            assertReadable(blackPrimary.primary, blackPrimary.onPrimary)
        }
    }

    private fun assertReadable(background: Color, foreground: Color) {
        val a = background.luminance()
        val b = foreground.luminance()
        assertTrue("Contrast for $foreground on $background", (maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
    }
}
