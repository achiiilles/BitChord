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
    fun albumPageTextFollowsPageLuminance() {
        val seed = Color(red = 200, green = 30, blue = 90)
        val dark = albumPaletteFromSeed(seed, dark = true)
        val light = albumPaletteFromSeed(seed, dark = false)
        // #231: o escuro fica em L 0,30 e branco; este seed rende uma página
        // clara (no sentido de tema) funda (#A71F4C, lum 0,097), então o texto
        // também é BRANCO, como manda a claridade da página e não o modo.
        assertTrue(Oklch.fromColor(dark.background).lightness in 0.27f..0.33f)
        assertEquals(Color.White, dark.onBackground)
        assertEquals(Color.White, light.onBackground)
        assertTrue(Oklch.fromColor(light.background).lightness in 0.44f..0.56f)
        assertTrue(Oklch.fromColor(light.background).chroma in 0.15f..0.19f)
        assertEquals(
            Oklch.fromColor(dark.background).hue,
            Oklch.fromColor(light.background).hue,
            1.5f,
        )
        assertTrue(
            Oklch.fromColor(light.onBackground)
                .contrastAgainst(Oklch.fromColor(light.background)) >= 4.5f,
        )
        assertTrue(
            Oklch.fromColor(light.onBackgroundVariant)
                .contrastAgainst(Oklch.fromColor(light.background)) >= 4.5f,
        )
    }

    @Test
    fun pastelAlbumPageKeepsDarkInk() {
        // #231: Soap aprovado (#DEB9B1) - página clara de verdade, tinta escura.
        val light = albumPaletteFromSeed(Color(red = 222, green = 185, blue = 177), dark = false)
        val bg = Oklch.fromColor(light.background)
        assertTrue(bg.lightness in 0.78f..0.82f)
        assertTrue(light.onBackground != Color.White)
        assertTrue(Oklch.fromColor(light.onBackground).contrastAgainst(bg) >= 7f)
        assertTrue(Oklch.fromColor(light.onBackgroundVariant).contrastAgainst(bg) >= 4.5f)
    }

    @Test
    fun bratGreenLightPageMatchesApple() {
        // #231: o verde do "brat" (#8ACE00) - a Apple usa #80B62A (L 0,713,
        // C 0,173, h 129) com texto BRANCO (2,4:1 no título).
        val brat = Color(red = 138, green = 206, blue = 0)
        val light = albumPaletteFromSeed(brat, dark = false)
        val bg = Oklch.fromColor(light.background)
        assertTrue(bg.lightness in 0.69f..0.73f)
        assertTrue(bg.chroma in 0.16f..0.19f)
        assertEquals(129.4f, bg.hue, 1.5f)
        assertEquals(Color.White, light.onBackground)
        assertTrue(Oklch.fromColor(light.onBackground).contrastAgainst(bg) in 2.3f..2.6f)
        assertTrue(Oklch.fromColor(light.onBackgroundVariant).contrastAgainst(bg) >= 4.5f)
        assertTrue(Oklch.fromColor(light.onBackgroundTint).contrastAgainst(bg) >= 2f)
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
