package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.model.PokemonType
import com.example.ui.theme.DarkPokeMetaColors
import com.example.ui.theme.LightPokeMetaColors
import com.example.ui.theme.coverColor
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    private fun assertReadable(foreground: Color, background: Color) {
        val a = foreground.luminance()
        val b = background.luminance()
        val contrast = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
        assertTrue("Contrast $contrast for $foreground on $background", contrast >= 4.5f)
    }

    @Test fun indicatorsStayReadableInBothThemes() {
        for (colors in listOf(LightPokeMetaColors, DarkPokeMetaColors)) {
            with(colors) {
                assertReadable(watch, watchSoft)
                assertReadable(mauveOnSoft, watchSoft)
                assertReadable(textPrimary, watchSoft)
                assertReadable(surfaceCard, watch)
                assertReadable(critical, criticalSoft)
                assertReadable(surfaceCard, critical)
                assertReadable(electricGreen, surfaceSubtle)
                assertReadable(mauve, surfaceSubtle)
                assertReadable(textSecondary, surfaceSubtle)
                assertNotEquals(critical, watch)
            }
        }
    }

    @Test fun warmTypeBadgesKeepTheirOwnColorsOutsideTheCover() {
        for (type in listOf(PokemonType.FIRE, PokemonType.ELECTRIC, PokemonType.GROUND, PokemonType.ROCK)) {
            assertNotEquals(type.color, type.coverColor)
            assertTrue(type.coverColor.blue > type.coverColor.red || type.coverColor.green > type.coverColor.red)
        }
    }
}
