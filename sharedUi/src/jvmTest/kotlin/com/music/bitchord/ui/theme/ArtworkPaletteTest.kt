package com.music.bitchord.ui.theme

import androidx.compose.ui.graphics.Color
import com.music.bitchord.ui.graphics.Oklch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkPaletteTest {
    @Test
    fun grayscaleDoesNotAcquireTheDefaultRedHue() {
        assertEquals(0f, adaptedArtworkSaturation(0f, minimum = 0.20f, maximum = 0.62f), 0f)
        assertEquals(0f, adaptedArtworkSaturation(0f, minimum = 0.55f, maximum = 1f), 0f)
    }

    @Test
    fun nearlyNeutralArtworkKeepsItsSubtleSaturation() {
        assertEquals(0.08f, adaptedArtworkSaturation(0.08f, minimum = 0.20f, maximum = 0.62f), 0f)
    }

    @Test
    fun genuinelyChromaticArtworkIsStillStrengthenedAndCapped() {
        assertEquals(0.55f, adaptedArtworkSaturation(0.25f, minimum = 0.55f, maximum = 1f), 0f)
        assertEquals(0.62f, adaptedArtworkSaturation(0.90f, minimum = 0.20f, maximum = 0.62f), 0f)
    }

    @Test
    fun albumPageKeepsTheSeedHueEverywhere() {
        val seed = Color(red = 255, green = 45, blue = 160)
        val seedHue = Oklch.fromColor(seed).hue
        listOf(true, false).forEach { dark ->
            val palette = albumPaletteFromSeed(seed, dark)
            assertEquals(seedHue, Oklch.fromColor(palette.background).hue, 1.5f)
            assertEquals(seedHue, Oklch.fromColor(palette.accent).hue, 1.5f)
        }
    }

    @Test
    fun albumPageTextAndAccentClearContrast() {
        val seeds = listOf(
            Color(red = 255, green = 0, blue = 128),
            Color(red = 30, green = 80, blue = 200),
            Color(red = 20, green = 140, blue = 60),
            Color(red = 128, green = 128, blue = 128),
        )
        seeds.forEach { seed ->
            listOf(true, false).forEach { dark ->
                val palette = albumPaletteFromSeed(seed, dark)
                val background = Oklch.fromColor(palette.background)
                assertTrue(
                    "onBackground $seed dark=$dark",
                    Oklch.fromColor(palette.onBackground).contrastAgainst(background) >= 4.5f,
                )
                assertTrue(
                    "accent $seed dark=$dark",
                    Oklch.fromColor(palette.accent).contrastAgainst(background) >= 4.5f,
                )
                assertTrue(
                    "onBackgroundVariant $seed dark=$dark",
                    Oklch.fromColor(palette.onBackgroundVariant).contrastAgainst(background) >= 4.5f,
                )
                assertTrue(
                    "onAccent $seed dark=$dark",
                    Oklch.fromColor(palette.onAccent)
                        .contrastAgainst(Oklch.fromColor(palette.accent)) >= 4.5f,
                )
            }
        }
    }

    @Test
    fun albumPageRespectsTheRequestedMode() {
        val seed = Color(red = 200, green = 30, blue = 90)
        val dark = albumPaletteFromSeed(seed, dark = true)
        val light = albumPaletteFromSeed(seed, dark = false)
        assertEquals(Color.White, dark.onBackground)
        assertTrue(light.onBackground != Color.White)
        // #206: o escuro (#190) fica com L 0,27 e branco; o claro colorido
        // passa a ser a versão CLARA da mesma cor (L 0,815), croma baixo,
        // tinta escura com 7:1 ou mais e o secundário num cinza sem croma.
        assertTrue(Oklch.fromColor(dark.background).lightness in 0.22f..0.32f)
        assertTrue(Oklch.fromColor(light.background).lightness in 0.76f..0.88f)
        assertEquals(
            Oklch.fromColor(dark.background).hue,
            Oklch.fromColor(light.background).hue,
            1.5f,
        )
        assertTrue(Oklch.fromColor(light.background).chroma in 0.02f..0.07f)
        assertTrue(Oklch.fromColor(light.onBackground).lightness < 0.35f)
        assertTrue(
            Oklch.fromColor(light.onBackground)
                .contrastAgainst(Oklch.fromColor(light.background)) >= 7f,
        )
        assertTrue(Oklch.fromColor(light.onBackgroundVariant).chroma < 0.01f)
    }

    @Test
    fun neutralAlbumPageStaysNeutral() {
        val palette = albumPaletteFromSeed(Color(red = 128, green = 128, blue = 128), dark = true)
        assertTrue(Oklch.fromColor(palette.background).chroma < 0.005f)
        assertTrue(Oklch.fromColor(palette.accent).chroma < 0.005f)
        // No hue to keep, so the light page stays on the pale wash.
        val light = albumPaletteFromSeed(Color(red = 128, green = 128, blue = 128), dark = false)
        assertTrue(Oklch.fromColor(light.background).lightness > 0.9f)
        assertTrue(Oklch.fromColor(light.background).chroma < 0.005f)
    }
}
