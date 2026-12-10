package com.music.bitchord.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.ImageBitmap
import coil3.compose.LocalPlatformContext
import com.music.bitchord.ui.graphics.ColorUtils
import com.music.bitchord.ui.graphics.forPixelAccess
import com.music.bitchord.ui.graphics.paletteSwatches
import com.music.bitchord.ui.graphics.toImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.player.PlayerPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The colours an album, playlist or artist page paints itself in.
 *
 * Apple Music's release pages are not one design tinted five ways — the whole
 * page is derived from the sleeve, down to which grey the metadata line is. So
 * rather than hand callers a raw swatch and let each of them guess, this is the
 * finished set: a page tint, an accent that is legible *on that tint*, and the
 * two text colours and hairline that go with them.
 *
 * Every value is theme-aware. The same sleeve yields a near-black tint in dark
 * mode and a pale wash of the same hue in light mode, which is the only way the
 * pages stay readable when the app's theme disagrees with the artwork's.
 */
@Immutable
data class ArtworkPalette(
    /** The page's background wash. */
    val background: Color,
    /**
     * The colour the artwork's own bottom edge blurs down to.
     *
     * A blur wide enough to lose the picture leaves the mean of what it
     * sampled, so a page that starts from this colour where the artwork stops
     * reads as that blur carrying on rather than as a second surface beginning.
     * Lighter than [background]. An artist page is this colour, flat, all the
     * way down under its photograph; a release page, whose sleeve sits in a
     * frame rather than bleeding into the page, is [background] instead.
     */
    val wash: Color,
    /** Fill for the glass buttons and chips that sit on [background]. */
    val elevated: Color,
    /** The artwork's own colour, contrast-corrected — titles, icons, Play. */
    val accent: Color,
    val onBackground: Color,
    val onBackgroundVariant: Color,
    val divider: Color,
) {
    /** Escolhe preto ou branco pelo maior contraste com a cor de destaque. */
    val onAccent: Color
        get() = if (relativeLuminance(accent.toArgb()) >= 0.179f) Color.Black else Color.White
}

/**
 * Colours that came with the artwork rather than from decoding it — Apple
 * Music publishes a background and a text colour for every artist photograph.
 */
@Immutable
data class ArtworkKeyColors(val background: Color, val accent: Color)

/**
 * Pulls [ArtworkPalette] out of the artwork at [imageUrl], or out of
 * [keyColors] when the source already supplied them and there is nothing to
 * decode.
 *
 * Artwork that has already been read once is tinted on the very first frame,
 * off [seedCache] — a sheet opened from a page it shares a cover with, or a
 * page opened twice, has nothing to wait for and nothing to fade. Only a sleeve
 * genuinely being seen for the first time starts from the theme's own colours
 * and warms into the artwork's, so it never flashes a placeholder tint.
 * "Reduce animation" turns that crossfade into a cut.
 */
@Composable
fun rememberArtworkPalette(
    imageUrl: String?,
    dark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    /**
     * The artwork size to read, which should be whichever one the surface
     * already has on screen, matching the backdrop drawn from it.
     *
     * A quantiser cares about a thumbnail's resolution no more than a blur
     * does, so the only thing this choice decides is whether the read comes
     * out of the cache or off the network.
     */
    artPx: Int = CARD_ART_PX,
    keyColors: ArtworkKeyColors? = null,
    albumPage: Boolean = false,
): ArtworkPalette {
    val scheme = MaterialTheme.colorScheme
    val reduceAnimation by PlayerPlatform.host.settings.reduceAnimation.collectAsStateWithLifecycle()
    // Always asked, so the composable call is unconditional; handed nothing to
    // read when the colours are already in hand.
    val decoded = rememberArtworkSeed(
        if (keyColors == null) imageUrl else null,
        artPx,
        albumPage,
    )
    val seed = keyColors?.toSeed() ?: decoded
    // Whether the colours were there from the first frame. If they were, there
    // is nothing to crossfade *from* and animating would only put a delay in
    // front of a surface that could already be right.
    val knownUpFront = remember(imageUrl, albumPage) { decoded != null }

    val target = seed?.toPalette(dark, albumPage) ?: ArtworkPalette(
        background = scheme.background,
        wash = scheme.background,
        elevated = scheme.surfaceVariant,
        accent = scheme.primary,
        onBackground = scheme.onBackground,
        onBackgroundVariant = scheme.onSurfaceVariant,
        divider = scheme.outline,
    )

    val spec: AnimationSpec<Color> = if (reduceAnimation || knownUpFront) {
        snap()
    } else {
        tween(TINT_FADE_MS)
    }
    return ArtworkPalette(
        background = animateColorAsState(target.background, spec, label = "tintBackground").value,
        wash = animateColorAsState(target.wash, spec, label = "tintWash").value,
        elevated = animateColorAsState(target.elevated, spec, label = "tintElevated").value,
        accent = animateColorAsState(target.accent, spec, label = "tintAccent").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "tintOn").value,
        onBackgroundVariant = animateColorAsState(
            target.onBackgroundVariant, spec, label = "tintOnVariant",
        ).value,
        divider = animateColorAsState(target.divider, spec, label = "tintDivider").value,
    )
}

/**
 * Reads top-band relative luminance from the cached palette decode.
 * Returns raw artwork luminance without applying top scrim calculations.
 */
@Composable
fun rememberArtworkTopBandLuminance(
    imageUrl: String?,
    artPx: Int = CARD_ART_PX,
): Float? = rememberArtworkSeed(imageUrl, artPx)?.topBandLuminance

@Composable
private fun rememberArtworkSeed(
    imageUrl: String?,
    artPx: Int,
    albumPage: Boolean = false,
): Seed? {
    val context = LocalPlatformContext.current
    var seed by remember(imageUrl, albumPage) {
        mutableStateOf(imageUrl?.let { seedCache[SeedCacheKey(it, albumPage)] })
    }

    LaunchedEffect(imageUrl, artPx, albumPage) {
        val url = imageUrl ?: return@LaunchedEffect
        if (seed != null) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(url.artworkAt(artPx))
            .size(PALETTE_PX)
            .forPixelAccess()
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val bitmap = (result as? SuccessResult)?.image?.toImageBitmap() ?: return@LaunchedEffect
        val found = withContext(Dispatchers.Default) { seedOf(bitmap, albumPage) } ?: return@LaunchedEffect
        seedCache[SeedCacheKey(url, albumPage)] = found
        seed = found
    }
    return seed
}

/** Cacheia separadamente a leitura comum e a leitura orientada à página de álbum. */
private data class SeedCacheKey(val imageUrl: String, val albumPage: Boolean)

private val seedCache = object : LinkedHashMap<SeedCacheKey, Seed>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<SeedCacheKey, Seed>) = size > SEED_CACHE_ENTRIES
}

/** Deep enough to cover a session's browsing without holding a screenful of colours. */
private const val SEED_CACHE_ENTRIES = 128

private const val PALETTE_PX = 128

/** Short: this is a surface settling into its colour, not an effect in itself. */
private const val TINT_FADE_MS = 260

/**
 * The raw artwork colours: what the page is mostly made of, its brightest
 * note, and what its bottom edge averages out to.
 */
private data class Seed(
    val dominant: Color,
    val vibrant: Color,
    val edge: Color,
    val topBandLuminance: Float,
)

private const val ALBUM_DOMINANT_MIN_SATURATION = 0.18f
private const val ALBUM_DOMINANT_MIN_LIGHTNESS = 0.12f
private const val ALBUM_DOMINANT_MAX_LIGHTNESS = 0.88f
private const val ALBUM_DOMINANT_MIN_POPULATION = 0.08

private fun seedOf(bitmap: ImageBitmap, albumPage: Boolean = false): Seed? {
    fun swatches(clearFilters: Boolean) =
        paletteSwatches(bitmap, SWATCH_COUNT, clearFilters)

    val all = swatches(clearFilters = true)
    if (all.isEmpty()) return null
    val accentCandidates = swatches(clearFilters = false).ifEmpty { all }

    val totalPopulation = all.sumOf { it.population.toDouble() }.coerceAtLeast(1.0)
    val albumDominantCandidates = if (albumPage) {
        all.filter { swatch ->
            val hsl = FloatArray(3).also { ColorUtils.colorToHSL(swatch.rgb, it) }
            hsl[1] >= ALBUM_DOMINANT_MIN_SATURATION &&
                hsl[2] in ALBUM_DOMINANT_MIN_LIGHTNESS..ALBUM_DOMINANT_MAX_LIGHTNESS &&
                swatch.population.toDouble() >= totalPopulation * ALBUM_DOMINANT_MIN_POPULATION
        }
    } else {
        emptyList()
    }
    val dominant = albumDominantCandidates.maxByOrNull { it.population }
        ?: all.maxBy { it.population }

    val vibrant = if (albumPage) {
        albumCompositionSwatch(bitmap, all, dominant.rgb)
    } else {
        accentCandidates.maxBy { swatch ->
            val hsl = FloatArray(3).also { ColorUtils.colorToHSL(swatch.rgb, it) }
            hsl[1] * sqrt(swatch.population.toFloat())
        }
    }

    return Seed(
        dominant = Color(dominant.rgb),
        vibrant = Color(vibrant.rgb),
        edge = bitmap.bottomEdgeColor(),
        topBandLuminance = bitmap.topBandRelativeLuminance(),
    )
}

private fun swatchChroma(rgb: Int): Float {
    val red = (rgb shr 16) and 0xFF
    val green = (rgb shr 8) and 0xFF
    val blue = rgb and 0xFF
    return (maxOf(red, green, blue) - minOf(red, green, blue)) / 255f
}

/**
 * Candidatos da capa inteira, inclusive vermelhos, pretos e brancos.
 * Analisa contraste com a cor dominante e com a vizinhança, além da área.
 * É uma heurística visual: não identifica pessoas, roupas nem objetos.
 */
private fun albumCompositionSwatch(
    bitmap: ImageBitmap,
    candidates: List<com.music.bitchord.ui.graphics.Swatch>,
    dominantRgb: Int,
): com.music.bitchord.ui.graphics.Swatch {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return candidates.maxBy { it.population }

    val pixels = IntArray(width * height)
    bitmap.readPixels(pixels)
    val counts = IntArray(candidates.size)
    val localContrastSum = FloatArray(candidates.size)
    var samples = 0
    val dx = (width / 12).coerceAtLeast(1)
    val dy = (height / 12).coerceAtLeast(1)

    fun distance(a: Int, b: Int): Float {
        val r = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
        val g = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
        val blue = (a and 0xFF) - (b and 0xFF)
        return sqrt((r * r + g * g + blue * blue).toFloat()) / 441.673f
    }

    for (y in 0 until height step 2) {
        for (x in 0 until width step 2) {
            val pixel = pixels[y * width + x]
            if ((pixel ushr 24) < 128) continue
            var closest = 0
            var closestDistance = Float.MAX_VALUE
            for (i in candidates.indices) {
                val d = distance(pixel, candidates[i].rgb)
                if (d < closestDistance) {
                    closest = i
                    closestDistance = d
                }
            }

            var localTotal = 0f
            var neighbors = 0
            fun compareAt(nx: Int, ny: Int) {
                if (nx !in 0 until width || ny !in 0 until height) return
                val other = pixels[ny * width + nx]
                if ((other ushr 24) < 128) return
                localTotal += distance(pixel, other)
                neighbors++
            }
            compareAt(x - dx, y)
            compareAt(x + dx, y)
            compareAt(x, y - dy)
            compareAt(x, y + dy)
            counts[closest]++
            if (neighbors > 0) localContrastSum[closest] += localTotal / neighbors
            samples++
        }
    }
    if (samples == 0) return candidates.maxBy { it.population }

    // Pequenas regiões participam sem que um ponto isolado domine a escolha.
    val minimumSamples = maxOf(2, (samples * 0.002f).toInt())
    var best = -1
    var bestScore = -1f
    for (i in candidates.indices) {
        if (counts[i] < minimumSamples) continue
        val coverage = counts[i].toFloat() / samples
        val areaWeight = sqrt(sqrt(coverage.coerceAtMost(0.12f) / 0.12f))
        val local = localContrastSum[i] / counts[i]
        val againstDominant = distance(candidates[i].rgb, dominantRgb)
        val chroma = swatchChroma(candidates[i].rgb)
        val score = areaWeight * (0.10f + 0.45f * local + 0.35f * againstDominant + 0.10f * chroma)
        if (score > bestScore) {
            best = i
            bestScore = score
        }
    }
    return if (best >= 0) candidates[best] else candidates.maxBy { it.population }
}

/**
 * Mantém o matiz; procura a luminosidade mais próxima da inicial que alcance
 * 4,5:1 contra a cor base opaca da página. O fundo desfocado pode variar.
 */
private fun albumAccentForBackground(source: Color, background: Color, dark: Boolean): Color {
    val seed = source.withHsl(
        saturation = { if (it < 0.12f) it else it.coerceAtLeast(0.50f) },
        lightness = { if (dark) it.coerceIn(0.50f, 0.72f) else it.coerceIn(0.30f, 0.48f) },
    )
    val original = FloatArray(3).also { ColorUtils.colorToHSL(seed.toArgb(), it) }
    val backgroundLuminance = relativeLuminance(background.toArgb())
    fun ratio(color: Color): Float {
        val luminance = relativeLuminance(color.toArgb())
        return (maxOf(luminance, backgroundLuminance) + 0.05f) /
            (minOf(luminance, backgroundLuminance) + 0.05f)
    }

    var best: Color? = null
    var smallestChange = Float.MAX_VALUE
    for (step in 0..100) {
        val lightness = step / 100f
        val candidate = seed.withHsl(lightness = { lightness })
        val change = kotlin.math.abs(lightness - original[2])
        if (ratio(candidate) >= 4.5f && change < smallestChange) {
            best = candidate
            smallestChange = change
        }
    }
    return best ?: if (ratio(Color.White) >= ratio(Color.Black)) Color.White else Color.Black
}

/**
 * A seed with every note taken from the supplied colours: the page is the
 * background from top to edge, and the accent is the supplied one.
 */
private fun ArtworkKeyColors.toSeed() = Seed(
    dominant = background,
    vibrant = accent,
    edge = background,
    topBandLuminance = relativeLuminance(background.toArgb()),
)

private const val SWATCH_COUNT = 24

/**
 * The mean of the artwork's bottom band — what a blur wide enough to lose the
 * picture leaves behind at that edge.
 *
 * A flat mean rather than a quantised swatch on purpose: a blur has no notion
 * of which colour is *important*, and the page under the artwork has to match
 * what the blur actually produced, not what the picture is about.
 */
private fun ImageBitmap.bottomEdgeColor(): Color {
    val band = (height * EDGE_BAND).toInt().coerceIn(1, height)
    val pixels = IntArray(width * band)
    readPixels(pixels, startX = 0, startY = height - band, width = width, height = band)

    var red = 0L
    var green = 0L
    var blue = 0L
    pixels.forEach { pixel ->
        red += (pixel shr 16) and 0xFF
        green += (pixel shr 8) and 0xFF
        blue += pixel and 0xFF
    }
    val count = pixels.size.coerceAtLeast(1)
    return Color(
        red = (red / count).toInt(),
        green = (green / count).toInt(),
        blue = (blue / count).toInt(),
    )
}

/** How much of the artwork's height the edge colour is read from. */
private const val EDGE_BAND = 0.18f

/**
 * The status inset occupies only the upper sliver of the full-bleed hero on a
 * phone. Keep this tight so titles or faces lower in the cover do not decide
 * the icon colour for pixels that are never behind the system bar.
 */
private const val TOP_BAND = 0.10f

private fun ImageBitmap.topBandRelativeLuminance(): Float {
    val band = (height * TOP_BAND).toInt().coerceIn(1, height)
    val pixels = IntArray(width * band)
    readPixels(pixels, startX = 0, startY = 0, width = width, height = band)
    return averageRelativeLuminance(pixels)
}

/** WCAG relative luminance: average in linear light, never gamma-encoded RGB. */
internal fun averageRelativeLuminance(pixels: IntArray): Float {
    if (pixels.isEmpty()) return 0f
    return pixels.sumOf { relativeLuminance(it).toDouble() }.div(pixels.size).toFloat()
}

internal fun relativeLuminance(argb: Int): Float {
    fun linear(channel: Int): Float {
        val srgb = channel / 255f
        return if (srgb <= 0.04045f) srgb / 12.92f else ((srgb + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }
    return 0.2126f * linear((argb shr 16) and 0xFF) +
        0.7152f * linear((argb shr 8) and 0xFF) +
        0.0722f * linear(argb and 0xFF)
}

/**
 * Maps artwork luminance to top scrim opacity to keep white status bar
 * icons legible over light album covers while staying subtle on dark ones.
 */
internal fun topBandScrimAlpha(artworkLuminance: Float?): Float {
    val luminance = artworkLuminance?.coerceIn(0f, 1f) ?: 0f
    return PLAYER_STATUS_SCRIM_MIN_ALPHA +
        (PLAYER_STATUS_SCRIM_MAX_ALPHA - PLAYER_STATUS_SCRIM_MIN_ALPHA) * luminance
}

private const val PLAYER_STATUS_SCRIM_MIN_ALPHA = 0.16f
private const val PLAYER_STATUS_SCRIM_MAX_ALPHA = 0.65f

private const val ALBUM_DARK_BACKGROUND_LIGHTNESS = 0.24f
private const val ALBUM_DARK_ELEVATED_LIGHTNESS = 0.32f
private const val ALBUM_DARK_WASH_MIN_LIGHTNESS = 0.20f
private const val ALBUM_DARK_WASH_MAX_LIGHTNESS = 0.34f

private fun Seed.toPalette(dark: Boolean, albumPage: Boolean = false): ArtworkPalette =
    if (albumPage) toAlbumPalette(dark) else if (dark) {
    ArtworkPalette(
        // Deep enough that white body text clears contrast on any sleeve, but
        // not so deep the hue is gone — the whole point is that the page is
        // recognisably *this* record's colour.
        background = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.20f, maximum = 0.62f) },
            lightness = { 0.13f },
        ),
        // Follows the edge's own brightness within a band that stays clear of
        // white body text at the top and of [background] at the bottom: a
        // sleeve that ends dark hands over almost invisibly, one that ends
        // bright leaves a page that is visibly lit from under the artwork.
        wash = edge.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.18f, maximum = 0.58f) },
            lightness = { it.coerceIn(0.14f, 0.24f) },
        ),
        elevated = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.20f, maximum = 0.62f) },
            lightness = { 0.22f },
        ),
        accent = vibrant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.55f, maximum = 1f) },
            lightness = { it.coerceIn(0.62f, 0.78f) },
        ),
        onBackground = Color.White,
        // A pale tint of the page's own hue rather than a translucent white —
        // Apple Music's secondary lines are the sleeve's colour, lifted, so a
        // blue record's credits read light blue on its blue page. Bright
        // enough that it still clears contrast on [background].
        onBackgroundVariant = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.22f, maximum = 0.50f) },
            lightness = { 0.80f },
        ),
        divider = Color.White.copy(alpha = 0.12f),
    )
} else {
    ArtworkPalette(
        background = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.14f, maximum = 0.50f) },
            lightness = { 0.91f },
        ),
        wash = edge.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.12f, maximum = 0.46f) },
            lightness = { it.coerceIn(0.78f, 0.90f) },
        ),
        elevated = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.14f, maximum = 0.50f) },
            lightness = { 0.83f },
        ),
        accent = vibrant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.55f, maximum = 1f) },
            lightness = { it.coerceIn(0.30f, 0.44f) },
        ),
        onBackground = Color.Black,
        // The same hue taken down rather than up, for the pale page.
        onBackgroundVariant = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.22f, maximum = 0.55f) },
            lightness = { 0.34f },
        ),
        divider = Color.Black.copy(alpha = 0.10f),
    )
}

private fun Seed.toAlbumPalette(dark: Boolean): ArtworkPalette {
    val background = if (dark) {
        dominant.withHsl(
            saturation = { albumArtworkSaturation(it, minimum = 0.14f, maximum = 0.36f) },
            lightness = { ALBUM_DARK_BACKGROUND_LIGHTNESS },
        )
    } else {
        dominant.withHsl(
            saturation = { albumArtworkSaturation(it, minimum = 0.14f, maximum = 0.50f) },
            lightness = { 0.91f },
        )
    }
    val wash = if (dark) {
        edge.withHsl(
            saturation = { albumArtworkSaturation(it, minimum = 0.12f, maximum = 0.46f) },
            lightness = {
                it.coerceIn(ALBUM_DARK_WASH_MIN_LIGHTNESS, ALBUM_DARK_WASH_MAX_LIGHTNESS)
            },
        )
    } else {
        edge.withHsl(
            saturation = { albumArtworkSaturation(it, minimum = 0.12f, maximum = 0.46f) },
            lightness = { it.coerceIn(0.78f, 0.90f) },
        )
    }
    val elevated = if (dark) {
        dominant.withHsl(
            saturation = { albumArtworkSaturation(it, minimum = 0.14f, maximum = 0.36f) },
            lightness = { ALBUM_DARK_ELEVATED_LIGHTNESS },
        )
    } else {
        dominant.withHsl(
            saturation = { albumArtworkSaturation(it, minimum = 0.14f, maximum = 0.50f) },
            lightness = { 0.83f },
        )
    }
    val onBackground = if (dark) Color.White else Color.Black
    val accent = albumAccentForBackground(vibrant, background, dark)
    val secondarySeed = dominant.withHsl(
        saturation = {
            albumArtworkSaturation(
                it,
                minimum = 0.22f,
                maximum = if (dark) 0.50f else 0.55f,
            )
        },
        lightness = { if (dark) 0.80f else 0.34f },
    )
    val onBackgroundVariant = secondarySeed.withMinimumContrastAgainst(
        background = background,
        target = onBackground,
        minimumContrast = 4.5f,
    )

    return ArtworkPalette(
        background = background,
        wash = wash,
        elevated = elevated,
        accent = accent,
        onBackground = onBackground,
        onBackgroundVariant = onBackgroundVariant,
        divider = if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f),
    )
}

/**
 * Keeps neutral artwork neutral instead of inventing a hue for it.
 *
 * HSL represents grey with hue zero. Raising that grey to a saturation floor
 * therefore does not make it "more colourful"; it manufactures red, which
 * becomes brown/maroon once the page lightness is lowered. A small real amount
 * of colour is kept as-is, while an unmistakably chromatic swatch can still be
 * strengthened enough to make controls legible and the page recognisable.
 */
internal fun adaptedArtworkSaturation(source: Float, minimum: Float, maximum: Float): Float {
    val saturation = source.coerceIn(0f, 1f)
    return if (saturation < CHROMATIC_SATURATION_THRESHOLD) {
        saturation
    } else {
        saturation.coerceIn(minimum, maximum)
    }
}

/** Below this, boosting saturation makes quantisation noise visible as a tint. */
private const val CHROMATIC_SATURATION_THRESHOLD = 0.12f

private const val ALBUM_CHROMATIC_SATURATION_THRESHOLD = 0.07f

internal fun albumArtworkSaturation(source: Float, minimum: Float, maximum: Float): Float {
    val saturation = source.coerceIn(0f, 1f)
    if (saturation < ALBUM_CHROMATIC_SATURATION_THRESHOLD) return saturation

    val floor = minimum.coerceIn(ALBUM_CHROMATIC_SATURATION_THRESHOLD, maximum)
    if (saturation >= floor) return saturation.coerceAtMost(maximum)

    val progress = ((saturation - ALBUM_CHROMATIC_SATURATION_THRESHOLD) /
        (floor - ALBUM_CHROMATIC_SATURATION_THRESHOLD)).coerceIn(0f, 1f)
    val eased = progress * progress * (3f - 2f * progress)
    return (saturation + (floor - saturation) * eased).coerceIn(0f, maximum)
}

private fun Color.withMinimumContrastAgainst(
    background: Color,
    target: Color,
    minimumContrast: Float,
): Color {
    fun contrastRatio(candidate: Color): Float {
        val foregroundLuminance = relativeLuminance(candidate.toArgb())
        val backgroundLuminance = relativeLuminance(background.toArgb())
        val lighter = maxOf(foregroundLuminance, backgroundLuminance)
        val darker = minOf(foregroundLuminance, backgroundLuminance)
        return (lighter + 0.05f) / (darker + 0.05f)
    }
    val source = this
    fun mixTowardTarget(amount: Float) = Color(
        red = source.red + (target.red - source.red) * amount,
        green = source.green + (target.green - source.green) * amount,
        blue = source.blue + (target.blue - source.blue) * amount,
        alpha = 1f,
    )

    if (contrastRatio(this) >= minimumContrast) return this
    var low = 0f
    var high = 1f
    repeat(14) {
        val middle = (low + high) / 2f
        if (contrastRatio(mixTowardTarget(middle)) >= minimumContrast) high = middle else low = middle
    }
    return mixTowardTarget(high)
}

private fun Color.withHsl(
    saturation: (Float) -> Float = { it },
    lightness: (Float) -> Float = { it },
): Color {
    val hsl = FloatArray(3).also { ColorUtils.colorToHSL(toArgb(), it) }
    hsl[1] = saturation(hsl[1]).coerceIn(0f, 1f)
    hsl[2] = lightness(hsl[2]).coerceIn(0f, 1f)
    return Color(ColorUtils.HSLToColor(hsl))
}

/** Perceived brightness, used only to tell a dark theme from a light one. */
private fun Color.luminance(): Float = ColorUtils.calculateLuminance(toArgb()).toFloat()
