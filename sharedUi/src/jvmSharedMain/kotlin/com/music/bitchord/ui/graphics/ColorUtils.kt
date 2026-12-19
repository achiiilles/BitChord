package com.music.bitchord.ui.graphics

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The parts of `androidx.core.graphics.ColorUtils` the artwork code uses,
 * ported as written so the phone's numbers do not move: HSL both ways and
 * relative luminance. Colours are packed ARGB ints, as there.
 */
object ColorUtils {

    fun colorToHSL(color: Int, outHsl: FloatArray) {
        RGBToHSL((color shr 16) and 0xFF, (color shr 8) and 0xFF, color and 0xFF, outHsl)
    }

    @Suppress("FunctionName")
    fun RGBToHSL(rf: Int, gf: Int, bf: Int, outHsl: FloatArray) {
        val r = rf / 255f
        val g = gf / 255f
        val b = bf / 255f

        val max = max(r, max(g, b))
        val min = min(r, min(g, b))
        val deltaMaxMin = max - min

        var h: Float
        val s: Float
        val l = (max + min) / 2f

        if (max == min) {
            h = 0f
            s = 0f
        } else {
            h = when (max) {
                r -> ((g - b) / deltaMaxMin) % 6f
                g -> ((b - r) / deltaMaxMin) + 2f
                else -> ((r - g) / deltaMaxMin) + 4f
            }
            s = deltaMaxMin / (1f - abs(2f * l - 1f))
        }

        h = (h * 60f) % 360f
        if (h < 0) h += 360f

        outHsl[0] = h.coerceIn(0f, 360f)
        outHsl[1] = s.coerceIn(0f, 1f)
        outHsl[2] = l.coerceIn(0f, 1f)
    }

    @Suppress("FunctionName")
    fun HSLToColor(hsl: FloatArray): Int {
        val h = hsl[0]
        val s = hsl[1]
        val l = hsl[2]

        val c = (1f - abs(2 * l - 1f)) * s
        val m = l - 0.5f * c
        val x = c * (1f - abs((h / 60f % 2f) - 1f))

        val hueSegment = h.toInt() / 60

        var r = 0
        var g = 0
        var b = 0

        when (hueSegment) {
            0 -> {
                r = (255 * (c + m)).roundToInt()
                g = (255 * (x + m)).roundToInt()
                b = (255 * m).roundToInt()
            }
            1 -> {
                r = (255 * (x + m)).roundToInt()
                g = (255 * (c + m)).roundToInt()
                b = (255 * m).roundToInt()
            }
            2 -> {
                r = (255 * m).roundToInt()
                g = (255 * (c + m)).roundToInt()
                b = (255 * (x + m)).roundToInt()
            }
            3 -> {
                r = (255 * m).roundToInt()
                g = (255 * (x + m)).roundToInt()
                b = (255 * (c + m)).roundToInt()
            }
            4 -> {
                r = (255 * (x + m)).roundToInt()
                g = (255 * m).roundToInt()
                b = (255 * (c + m)).roundToInt()
            }
            5, 6 -> {
                r = (255 * (c + m)).roundToInt()
                g = (255 * m).roundToInt()
                b = (255 * (x + m)).roundToInt()
            }
        }

        r = r.coerceIn(0, 255)
        g = g.coerceIn(0, 255)
        b = b.coerceIn(0, 255)

        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** Relative luminance, 0 for black and 1 for white. */
    fun calculateLuminance(color: Int): Double {
        val sr = linear(((color shr 16) and 0xFF) / 255.0)
        val sg = linear(((color shr 8) and 0xFF) / 255.0)
        val sb = linear((color and 0xFF) / 255.0)
        // The Y of XYZ, which is what ColorUtils returns (divided back out of 100).
        return (100 * (sr * 0.2126 + sg * 0.7152 + sb * 0.0722)) / 100
    }

    private fun linear(channel: Double): Double =
        if (channel < 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}

/**
 * A colour in OKLCH: perceptual lightness 0..1, chroma, and hue in degrees.
 *
 * HSL is handy for "keep this hue, move that lightness" but lies about how a
 * colour looks: two hues at the same HSL lightness and saturation have very
 * different perceived brightness. OKLCH is uniform in perception, so a page
 * tone built here keeps the artwork's hue *and* looks like it belongs to the
 * same family when the lightness moves.
 */
internal data class Oklch(
    val lightness: Float,
    val chroma: Float,
    val hue: Float,
) {
    fun isInGamut(): Boolean {
        val linear = linearComponents()
        return linear.all { it >= -GAMUT_EPSILON && it <= 1f + GAMUT_EPSILON }
    }

    /** The same hue and lightness with chroma reduced until sRGB can show it. */
    fun clampedToGamut(): Oklch {
        if (isInGamut()) return this
        var low = 0f
        var high = chroma
        repeat(20) {
            val middle = (low + high) / 2f
            if (copy(chroma = middle).isInGamut()) low = middle else high = middle
        }
        return copy(chroma = low)
    }

    fun toColor(): Color {
        val linear = linearComponents()
        return Color(
            red = delinearize(linear[0]).coerceIn(0f, 1f),
            green = delinearize(linear[1]).coerceIn(0f, 1f),
            blue = delinearize(linear[2]).coerceIn(0f, 1f),
        )
    }

    fun relativeLuminance(): Float {
        val linear = linearComponents()
        return 0.2126f * linear[0].coerceIn(0f, 1f) +
            0.7152f * linear[1].coerceIn(0f, 1f) +
            0.0722f * linear[2].coerceIn(0f, 1f)
    }

    /** WCAG contrast ratio, 1..21. */
    fun contrastAgainst(other: Oklch): Float {
        val mine = relativeLuminance()
        val theirs = other.relativeLuminance()
        return (max(mine, theirs) + 0.05f) / (min(mine, theirs) + 0.05f)
    }

    /**
     * This colour walked along the lightness axis (hue and chroma kept, gamut
     * clamped at every step) until it clears [minimum] against [background].
     */
    fun withContrastAgainst(background: Oklch, minimum: Float): Oklch {
        var candidate = clampedToGamut()
        if (candidate.contrastAgainst(background) >= minimum) return candidate
        // O lado que ainda pode alcançar o mínimo decide a direção: num fundo
        // escuro (ou fundo colorido fundo) é clarear; num fundo pálido é escurecer.
        val white = Oklch(1f, 0f, hue).contrastAgainst(background)
        val black = Oklch(0f, 0f, hue).contrastAgainst(background)
        val step = if (white >= black) 0.01f else -0.01f
        while (candidate.lightness + step in 0f..1f) {
            candidate = copy(lightness = candidate.lightness + step).clampedToGamut()
            if (candidate.contrastAgainst(background) >= minimum) return candidate
        }
        return if (step > 0f) Oklch(1f, 0f, hue) else Oklch(0f, 0f, hue)
    }

    private fun linearComponents(): FloatArray {
        val radians = Math.toRadians(hue.toDouble())
        val a = chroma * cos(radians).toFloat()
        val b = chroma * sin(radians).toFloat()
        val lPrime = lightness + 0.3963377774f * a + 0.2158037573f * b
        val mPrime = lightness - 0.1055613458f * a - 0.0638541728f * b
        val sPrime = lightness - 0.0894841775f * a - 1.2914855480f * b
        val l = lPrime * lPrime * lPrime
        val m = mPrime * mPrime * mPrime
        val s = sPrime * sPrime * sPrime
        return floatArrayOf(
            4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s,
            -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s,
            -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s,
        )
    }

    companion object {
        private const val GAMUT_EPSILON = 1e-4f

        fun fromColor(color: Color): Oklch {
            val r = linear(color.red.toDouble())
            val g = linear(color.green.toDouble())
            val b = linear(color.blue.toDouble())
            val l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
            val m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
            val s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
            val lightness = (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s).toFloat()
            val a = (1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s).toFloat()
            val bComponent = (0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s).toFloat()
            val chroma = hypot(a, bComponent)
            val hue = ((Math.toDegrees(atan2(bComponent.toDouble(), a.toDouble())) + 360.0) % 360.0).toFloat()
            return Oklch(lightness, chroma, hue)
        }

        private fun linear(channel: Double): Double =
            if (channel < 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
    }
}

private fun delinearize(channel: Float): Float =
    if (channel <= 0.0031308f) 12.92f * channel else 1.055f * channel.pow(1f / 2.4f) - 0.055f
