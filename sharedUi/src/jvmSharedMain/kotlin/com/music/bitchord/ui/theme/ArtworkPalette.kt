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
import com.music.bitchord.ui.graphics.Oklch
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
import java.io.File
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
    /**
     * #191/#206: o tom tintado da página para o rodapé da tracklist e o
     * número da faixa do álbum — claro no escuro (o #A3D2F0 da Apple sobre
     * #02314F) e escuro no claro (o #563129 do print do "Soap"), presos ao
     * piso de 4,55:1 contra [background]; capa neutra usa a tinta do tema.
     */
    val onBackgroundTint: Color = onBackgroundVariant,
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
        synchronized(seedCache) { seedCache[SeedCacheKey(url, albumPage)] = found }
        savePaletteDisk()
        seed = found
    }
    return seed
}

/** Cacheia separadamente a leitura comum e a leitura orientada à página de álbum. */
private data class SeedCacheKey(val imageUrl: String, val albumPage: Boolean)

private val seedCache = object : LinkedHashMap<SeedCacheKey, Seed>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<SeedCacheKey, Seed>) = size > SEED_CACHE_ENTRIES
}

/**
 * #163 (item 4): a paleta/semente de cada capa também em disco — uma linha
 * por capa: página(0/1), url, e as quatro cores/medidas. A página abre já na
 * cor do álbum em vez de chegar nela 260ms depois.
 */
private const val PALETTE_DISK_FILE = "artwork-palettes.tsv"
@Volatile private var paletteDiskFile: File? = null
@Volatile private var paletteDiskInstalled = false

/** Chamar uma vez, antes da composição, com o cacheDir. */
fun installArtworkPaletteCache(directoryOf: () -> File) {
    if (paletteDiskInstalled) return
    paletteDiskInstalled = true
    val directory = runCatching { directoryOf() }.getOrNull() ?: return
    val file = File(directory, PALETTE_DISK_FILE)
    paletteDiskFile = file
    if (!file.exists()) return
    runCatching {
        file.forEachLine { line ->
            val parts = line.split('\t')
            if (parts.size != 6) return@forEachLine
            val albumPage = parts[0] == "1"
            val url = parts[1].takeIf { it.isNotEmpty() } ?: return@forEachLine
            val dominant = parts[2].toIntOrNull() ?: return@forEachLine
            val vibrant = parts[3].toIntOrNull() ?: return@forEachLine
            val edge = parts[4].toIntOrNull() ?: return@forEachLine
            val top = parts[5].toFloatOrNull() ?: return@forEachLine
            synchronized(seedCache) {
                seedCache[SeedCacheKey(url, albumPage)] = Seed(
                    dominant = Color(dominant),
                    vibrant = Color(vibrant),
                    edge = Color(edge),
                    topBandLuminance = top,
                )
            }
        }
    }
}

private fun savePaletteDisk() {
    val file = paletteDiskFile ?: return
    val snapshot = synchronized(seedCache) { seedCache.toList() }
    runCatching {
        val text = buildString {
            snapshot.forEach { (key, seed) ->
                append(if (key.albumPage) "1" else "0")
                append('\t')
                append(key.imageUrl)
                append('\t')
                append(seed.dominant.toArgb())
                append('\t')
                append(seed.vibrant.toArgb())
                append('\t')
                append(seed.edge.toArgb())
                append('\t')
                append(seed.topBandLuminance)
                append('\n')
            }
        }
        file.parentFile?.mkdirs()
        val temporary = File(file.parentFile, file.name + ".tmp")
        temporary.writeText(text)
        if (!temporary.renameTo(file)) {
            file.writeText(text)
            temporary.delete()
        }
    }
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
        paletteSwatches(
            bitmap,
            if (albumPage) ALBUM_SWATCH_COUNT else SWATCH_COUNT,
            clearFilters,
        )

    val all = swatches(clearFilters = true)
    if (all.isEmpty()) return null
    val accentCandidates = if (albumPage) {
        all
    } else {
        swatches(clearFilters = false).ifEmpty { all }
    }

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
        // OKLCH chroma is what the eye reads as "how colourful", so a neon
        // wins over a large pale area here even when the pale area is bigger.
        accentCandidates.maxBy { swatch ->
            Oklch.fromColor(Color(swatch.rgb)).chroma * sqrt(swatch.population.toFloat())
        }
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
private const val ALBUM_SWATCH_COUNT = 48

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

private fun Seed.toAlbumPalette(dark: Boolean): ArtworkPalette = albumPaletteFromSeed(vibrant, dark)

/** Below this chroma the artwork is neutral and the page must not invent a hue. */
private const val ALBUM_NEUTRAL_CHROMA = 0.02f

/**
 * The album page's colours, all from the sleeve's most recognisable hue.
 *
 * The page used to mix hues: the background came from the most populous
 * swatch while the accent came from the most vivid one, so a cover could
 * paint a blue page under a pink title. Here one seed decides the hue of
 * everything; lightness and chroma are then set per role in OKLCH, so the
 * page reads as *that* cover in dark mode and in light mode alike. Text
 * colours are never assumed: the accent is walked along the lightness axis
 * until it clears 4.5:1 against the page, and [ArtworkPalette.onAccent] picks
 * black or white by contrast.
 */
internal fun albumPaletteFromSeed(seedColor: Color, dark: Boolean): ArtworkPalette {
    val seed = Oklch.fromColor(seedColor)
    val hue = seed.hue
    val tint = if (seed.chroma < ALBUM_NEUTRAL_CHROMA) 0f else seed.chroma.coerceAtMost(0.25f)
    val accentChroma = if (tint == 0f) seed.chroma else maxOf(seed.chroma, 0.09f)

    if (dark) {
        // #190: a mesma cor do claro, só mais funda. Com cor, o escuro usa o
        // mesmo matiz e o mesmo croma do claro (presos ao máximo do sRGB na L
        // nova) e desce até a profundidade da mancha da capa (L 0,27; antes
        // 0,36, o que puxava marrom, azul e roxo para fora da família). A
        // capa neutra fica no quase-preto de antes.
        val colored = tint > 0f
        val background = if (colored) {
            Oklch(0.27f, (tint * 1.90f).coerceAtMost(0.22f), hue).clampedToGamut()
        } else {
            Oklch(0.185f, 0f, hue).clampedToGamut()
        }
        val wash = if (colored) {
            Oklch(0.32f, (tint * 1.40f).coerceAtMost(0.20f), hue).clampedToGamut()
        } else {
            Oklch(0.265f, 0f, hue).clampedToGamut()
        }
        val elevated = if (colored) {
            Oklch(0.40f, (tint * 1.70f).coerceAtMost(0.21f), hue).clampedToGamut()
        } else {
            Oklch(0.325f, 0f, hue).clampedToGamut()
        }
        val accent = Oklch(
            lightness = seed.lightness.coerceIn(0.70f, 0.84f),
            chroma = accentChroma,
            hue = hue,
        ).clampedToGamut().withContrastAgainst(background, minimum = 4.55f)
        val onBackgroundVariant = Oklch(0.745f, (tint * 0.16f).coerceAtMost(0.03f), hue)
            .clampedToGamut()
            .withContrastAgainst(background, minimum = 4.55f)
        // #191: o tom claro tintado da capa (L 0,845, croma do seed ate 0,075).
        val onBackgroundTint = Oklch(0.845f, tint.coerceAtMost(0.075f), hue)
            .clampedToGamut()
            .withContrastAgainst(background, minimum = 4.55f)
        return ArtworkPalette(
            background = background.toColor(),
            wash = wash.toColor(),
            elevated = elevated.toColor(),
            accent = accent.toColor(),
            onBackground = Color.White,
            onBackgroundVariant = onBackgroundVariant.toColor(),
            divider = Color.White.copy(alpha = 0.12f),
            onBackgroundTint = onBackgroundTint.toColor(),
        )
    }

    // A neutral sleeve has no hue to deepen, so it keeps the pale wash.
    if (tint == 0f) {
        val background = Oklch(0.955f, 0f, hue).clampedToGamut()
        val wash = Oklch(0.900f, 0f, hue).clampedToGamut()
        val elevated = Oklch(0.885f, 0f, hue).clampedToGamut()
        val accent = Oklch(
            lightness = seed.lightness.coerceIn(0.36f, 0.50f),
            chroma = seed.chroma,
            hue = hue,
        ).clampedToGamut().withContrastAgainst(background, minimum = 4.5f)
        val onBackgroundVariant = Oklch(0.40f, 0f, hue)
            .clampedToGamut()
            .withContrastAgainst(background, minimum = 4.5f)
        return ArtworkPalette(
            background = background.toColor(),
            wash = wash.toColor(),
            elevated = elevated.toColor(),
            accent = accent.toColor(),
        onBackground = Color.Black,
        onBackgroundVariant = onBackgroundVariant.toColor(),
        divider = Color.Black.copy(alpha = 0.10f),
        // #191: capa neutra clara não tem matiz; fica a tinta do tema.
        onBackgroundTint = Color.Black,
    )
    }

    // #206: o claro colorido é a versão CLARA da mesma cor da capa — L 0,815
    // (a do "Soap" da Apple, #DEB9B1), croma baixo (0,75 do tint, teto 0,055)
    // — com TINTA ESCURA (onBackground quase preto, 9,6 a 9,8:1), secundário
    // em cinza-escuro neutro (piso 4,55:1) e o rodapé/número no tom ESCURO
    // tintado (onBackgroundTint, L 0,36, ~6,2:1). O matiz é o do seed, sem
    // mover; o croma do seed também não muda — só a luz e a tinta do tema
    // claro mudaram. O escuro (#190) e a capa neutra ficam como estavam.
    val background = Oklch(0.815f, (tint * 0.75f).coerceAtMost(0.055f), hue).clampedToGamut()
    val wash = Oklch(0.86f, (tint * 0.60f).coerceAtMost(0.045f), hue).clampedToGamut()
    val elevated = Oklch(0.915f, (tint * 0.70f).coerceAtMost(0.05f), hue).clampedToGamut()
    val accent = Oklch(
        lightness = 0.50f,
        chroma = accentChroma.coerceAtMost(0.16f),
        hue = hue,
    ).clampedToGamut().withContrastAgainst(background, minimum = 4.55f)
    val onBackground = Oklch(0.22f, (tint * 0.30f).coerceAtMost(0.03f), hue).clampedToGamut()
    val onBackgroundVariant = Oklch(0.42f, 0f, hue)
        .clampedToGamut()
        .withContrastAgainst(background, minimum = 4.55f)
    // #206: no claro o rodapé e o número da faixa são o tom ESCURO tintado da
    // capa (o #563129 do print do "Soap"), não mais o tom claro do #191.
    val onBackgroundTint = Oklch(0.36f, tint.coerceAtMost(0.06f), hue)
        .clampedToGamut()
        .withContrastAgainst(background, minimum = 4.55f)
    return ArtworkPalette(
        background = background.toColor(),
        wash = wash.toColor(),
        elevated = elevated.toColor(),
        accent = accent.toColor(),
        onBackground = onBackground.toColor(),
        onBackgroundVariant = onBackgroundVariant.toColor(),
        divider = Color.Black.copy(alpha = 0.14f),
        onBackgroundTint = onBackgroundTint.toColor(),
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
