package com.music.bitchord.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.music.bitchord.ui.graphics.Oklch
import com.music.bitchord.ui.graphics.Swatch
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

    private fun swatch(red: Int, green: Int, blue: Int, population: Int) =
        Swatch(Color(red = red, green = green, blue = blue).toArgb(), population)

    @Test
    fun colorSuggestionsComeFromTheCoverAndShowTheDerivedBackground() {
        val swatches = listOf(
            swatch(30, 80, 200, 2000),
            swatch(255, 45, 160, 4000),
            swatch(20, 140, 60, 1500),
            swatch(240, 240, 240, 1000),
        )
        listOf(true, false).forEach { dark ->
            val suggestions = albumColorSuggestions(swatches, Color.Gray, dark)
            assertTrue(suggestions.size in 16..20)
            // O círculo é o fundo que a página ganha com a semente, pela
            // mesma derivação do fundo automático.
            suggestions.forEach { suggestion ->
                assertEquals(
                    albumPaletteFromSeed(Color(suggestion.seedColor), dark).background,
                    suggestion.background,
                )
            }
            // Sem fundos quase idênticos repetidos na grade.
            val backgrounds = suggestions.map { Oklch.fromColor(it.background) }
            backgrounds.forEachIndexed { index, background ->
                backgrounds.drop(index + 1).forEach { other ->
                    val lightnessDelta = background.lightness - other.lightness
                    val distance = kotlin.math.sqrt(
                        lightnessDelta * lightnessDelta +
                            background.chroma * background.chroma +
                            other.chroma * other.chroma -
                            2f * background.chroma * other.chroma *
                            kotlin.math.cos(
                                Math.toRadians((background.hue - other.hue).toDouble()),
                            ).toFloat(),
                    )
                    assertTrue("dark=$dark distance=$distance", distance >= 0.026f)
                }
            }
            // A primeira é a vibrante da capa, a mesma semente automática.
            assertEquals(
                Color(red = 255, green = 45, blue = 160).toArgb(),
                suggestions.first().seedColor,
            )
        }
    }

    @Test
    fun monochromeCoverFallsBackToHarmoniesNeverAnEmptyGrid() {
        val swatches = listOf(
            swatch(20, 20, 20, 4000),
            swatch(90, 90, 90, 3000),
            swatch(160, 160, 160, 3000),
            swatch(240, 240, 240, 2000),
        )
        listOf(true, false).forEach { dark ->
            val suggestions = albumColorSuggestions(swatches, Color(red = 40, green = 40, blue = 40), dark)
            assertTrue("dark=$dark size=${suggestions.size}", suggestions.size >= 16)
            assertEquals(
                suggestions.size,
                suggestions.map { it.background.toArgb() }.distinct().size,
            )
        }
    }

    @Test
    fun noCoverFallsBackToHarmoniesOfTheFallbackSeed() {
        val fallback = Color(red = 30, green = 80, blue = 200)
        listOf(true, false).forEach { dark ->
            val suggestions = albumColorSuggestions(emptyList(), fallback, dark)
            assertTrue("dark=$dark size=${suggestions.size}", suggestions.size >= 16)
            // A escada no próprio matiz abre a grade de reserva.
            assertEquals(
                Oklch.fromColor(fallback).hue,
                Oklch.fromColor(suggestions.first().background).hue,
                1.5f,
            )
        }
    }

    @Test
    fun savedHarmonySeedReturnsPresentAndFirstWhenTheGridMissesIt() {
        // Sem capa, a reserva é a própria harmonia salva e as harmonias
        // novas nascem em volta dela: sem a injeção, o círculo salvo não
        // voltava selecionado ao reabrir o editor.
        val saved = Color(red = 123, green = 45, blue = 200).toArgb()
        listOf(true, false).forEach { dark ->
            val plain = albumColorSuggestions(emptyList(), Color(saved), dark)
            val suggestions = albumColorSuggestions(
                emptyList(),
                Color(saved),
                dark,
                savedSeedColor = saved,
            )
            assertEquals(1, suggestions.count { it.seedColor == saved })
            assertEquals(
                albumPaletteFromSeed(Color(saved), dark).background,
                suggestions.first { it.seedColor == saved }.background,
            )
            if (plain.none { it.seedColor == saved }) {
                assertEquals(saved, suggestions.first().seedColor)
                assertEquals(plain.size.coerceAtMost(19) + 1, suggestions.size)
            } else {
                assertEquals(plain, suggestions)
            }
        }
        // Semente salva já na grade: nada muda, sem duplicar.
        val swatches = listOf(swatch(30, 80, 200, 2000), swatch(255, 45, 160, 4000))
        val plain = albumColorSuggestions(swatches, Color.Gray, dark = true)
        val withSaved = albumColorSuggestions(
            swatches,
            Color.Gray,
            dark = true,
            savedSeedColor = plain.first().seedColor,
        )
        assertEquals(plain, withSaved)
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
