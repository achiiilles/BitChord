package com.music.bitchord.ui.graphics

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OklchTest {

    @Test
    fun whiteIsFullLightnessAndNeutral() {
        val white = Oklch.fromColor(Color.White)
        assertEquals(1f, white.lightness, 1e-4f)
        assertEquals(0f, white.chroma, 1e-4f)
    }

    @Test
    fun blackIsZeroLightness() {
        val black = Oklch.fromColor(Color.Black)
        assertEquals(0f, black.lightness, 1e-4f)
    }

    @Test
    fun srgbColorsRoundTrip() {
        val colors = listOf(
            Color(red = 233, green = 30, blue = 99),
            Color(red = 30, green = 136, blue = 229),
            Color(red = 67, green = 160, blue = 71),
            Color(red = 251, green = 140, blue = 0),
            Color(red = 142, green = 36, blue = 170),
            Color(red = 121, green = 85, blue = 72),
        )
        colors.forEach { color ->
            val back = Oklch.fromColor(color).toColor()
            assertEquals(color.red, back.red, 1e-3f)
            assertEquals(color.green, back.green, 1e-3f)
            assertEquals(color.blue, back.blue, 1e-3f)
        }
    }

    @Test
    fun blackAgainstWhiteIsTheMaximumRatio() {
        assertEquals(21f, Oklch(0f, 0f, 0f).contrastAgainst(Oklch(1f, 0f, 0f)), 1e-3f)
    }

    @Test
    fun gamutClampingKeepsHueAndFits() {
        val wild = Oklch(0.7f, 0.5f, 320f)
        val clamped = wild.clampedToGamut()
        assertTrue(clamped.isInGamut())
        assertEquals(wild.hue, clamped.hue, 0f)
        assertTrue(clamped.chroma < wild.chroma)
    }

    @Test
    fun contrastWalkReachesTheTargetAlongTheSameHue() {
        val background = Oklch(0.165f, 0.05f, 320f)
        val accent = Oklch(0.30f, 0.20f, 320f)
            .withContrastAgainst(background, minimum = 4.5f)
        assertTrue(accent.contrastAgainst(background) >= 4.5f)
        assertEquals(320f, accent.hue, 0f)
    }
}
