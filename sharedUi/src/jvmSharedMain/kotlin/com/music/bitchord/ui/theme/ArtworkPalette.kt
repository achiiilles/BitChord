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
import com.music.bitchord.ui.graphics.Swatch
import com.music.bitchord.ui.graphics.forPixelAccess
import com.music.bitchord.ui.graphics.paletteSwatches
import com.music.bitchord.ui.graphics.toImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.player.PlayerPlatform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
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
    /**
     * #255: a tintura única dos textos secundários da página do álbum —
     * linha de metadados, descrição, números/minutos/⋮ da tracklist, rodapé,
     * a linha do artista (feat) e o artista nas prateleiras de recomendação.
     * Derivada da cor da página: na tinta branca é o fundo + 0,55 por canal
     * (a linha do Keep It Together, #FFB6F8); na tinta escura é o matiz da
     * página em L 0,36, croma até 0,06 (o #583129 do Soap); o tom é caminhado
     * até o piso de 4,5:1 contra [background]. Capa neutra usa a tinta neutra
     * de sempre. Fora da página do álbum o padrão devolve
     * [onBackgroundVariant], então nada mais muda.
     */
    val onBackgroundDetail: Color = onBackgroundVariant,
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
    /**
     * The user's own background colour (ARGB) for this page, picked in the
     * album editor (eyedropper on the cover, swatches). When it is there it
     * becomes the seed — dominant, vibrant and edge all read from it, through
     * the very same derivation as a decoded sleeve, so buttons, texts and
     * dividers adapt exactly as they do for the automatic colour. Null keeps
     * the automatic colour the app generates from the artwork.
     */
    seedColor: Int? = null,
): ArtworkPalette {
    val scheme = MaterialTheme.colorScheme
    val reduceAnimation by PlayerPlatform.host.settings.reduceAnimation.collectAsStateWithLifecycle()
    // Always asked, so the composable call is unconditional; handed nothing to
    // read when the colours are already in hand.
    val decoded = rememberArtworkSeed(
        if (keyColors == null && seedColor == null) imageUrl else null,
        artPx,
        albumPage,
    )
    val seed = seedColor?.let { argb ->
        Seed(
            dominant = Color(argb),
            vibrant = Color(argb),
            edge = Color(argb),
            topBandLuminance = relativeLuminance(argb),
        )
    } ?: keyColors?.toSeed() ?: decoded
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
        onBackgroundDetail = animateColorAsState(
            target.onBackgroundDetail, spec, label = "tintOnDetail",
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

/**
 * Uma sugestão da aba CORES do editor do álbum: a semente que o toque grava
 * em `backgroundColor` e o fundo que a página ganha com ela. O círculo
 * mostra [background] e o rótulo é o hex dele; a semente é a identidade que
 * volta ao abrir o editor e marca a sugestão como selecionada. Mostrar a
 * semente no círculo prometeria um tom e a página entregaria outro, porque
 * a derivação clareia ou escurece a semente até o fundo da página.
 */
@Immutable
data class AlbumColorSuggestion(
    val seedColor: Int,
    val background: Color,
)

/**
 * As sugestões de cor da aba CORES para a capa em [imageUrl]: as cores reais
 * da capa lidas pela mesma quantização da semente (androidx Palette via
 * [paletteSwatches]) e completadas com harmonias da semente quando a capa
 * tem poucas cores. Ver [albumColorSuggestions] para a ordem e a dedupe.
 *
 * Nunca trava quem chama: capa já lida nesta sessão responde do cache de
 * sementes no primeiro quadro; capa nova decodifica fora da composição e a
 * lista chega pronta de uma vez (vazia enquanto carrega, para nenhum
 * círculo trocar de cor debaixo do dedo depois de assentado). A leitura
 * reaproveita o cache de sementes da página e guarda o resultado nele,
 * então abrir o editor de novo ou trocar de aba não relê a capa. Com
 * [enabled] falso nada é decodificado: o editor só pede a leitura depois
 * que a entrada assenta ou quando a aba CORES abre, e a abertura em CAPA
 * não disputa CPU com a mola.
 *
 * Sem capa, ou com uma capa que não pôde ser lida, as sugestões são as
 * harmonias de [fallbackSeedColor] (a cor salva ou o fundo atual, congelado
 * por quem chama para a lista não se refazer a cada toque). Capa
 * monocromática cai no mesmo caminho de harmonias dentro de
 * [albumColorSuggestions]. Nunca volta a grade fixa antiga nem fica vazia.
 *
 * [savedSeedColor] é a cor salva ao abrir o editor, congelada por quem
 * chama: se a grade refeita não a trouxer, ela entra como primeira
 * sugestão, para o círculo salvo voltar presente e marcado ao reabrir.
 */
@Composable
fun rememberAlbumColorSuggestions(
    imageUrl: String?,
    fallbackSeedColor: Int,
    savedSeedColor: Int? = null,
    enabled: Boolean,
    dark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
): List<AlbumColorSuggestion> {
    val context = LocalPlatformContext.current
    val cacheKey = remember(imageUrl) { seedCacheKey(imageUrl, albumPage = true) }
    var swatches by remember(cacheKey) {
        mutableStateOf(cacheKey?.let { cachedSeed(it) }?.swatches?.takeIf { it.isNotEmpty() })
    }
    var loadFailed by remember(cacheKey) { mutableStateOf(false) }
    LaunchedEffect(cacheKey, enabled) {
        if (!enabled || swatches != null || loadFailed) return@LaunchedEffect
        val url = imageUrl ?: return@LaunchedEffect
        val key = cacheKey ?: return@LaunchedEffect
        val loaded = loadSeedSwatches(context, url, key)
        if (loaded.isNullOrEmpty()) {
            loadFailed = true
        } else {
            swatches = loaded
        }
    }
    return remember(
        swatches, loadFailed, imageUrl, fallbackSeedColor, savedSeedColor, dark, enabled,
    ) {
        if (!enabled) {
            // Nem a montagem da grade roda antes da hora: ela espera a
            // entrada do editor assentar ou a aba CORES abrir.
            emptyList()
        } else if (imageUrl != null && swatches == null && !loadFailed) {
            // Ainda lendo a capa: lista vazia até a leitura assentar.
            emptyList()
        } else {
            albumColorSuggestions(
                swatches.orEmpty(),
                Color(fallbackSeedColor),
                dark,
                savedSeedColor,
            )
        }
    }
}

/** Teto da grade: a quantidade de sempre, sem virar rolagem infinita. */
private const val SUGGESTION_MAX_COUNT = 20

/** As harmonias só completam até aqui; capa rica passa disso só com cor real. */
private const val SUGGESTION_FILL_COUNT = 16

/** Abaixo desta fatia da capa a cor é ruído de quantização, não sugestão. */
private const val SUGGESTION_MIN_SHARE = 0.002

/** Croma OKLCH a partir do qual a cor da capa entra na fileira vibrante. */
private const val SUGGESTION_VIBRANT_CHROMA = 0.085f

/** Abaixo deste croma a cor é neutra: no máximo um círculo neutro na grade. */
private const val SUGGESTION_NEUTRAL_CHROMA = 0.02f

/**
 * Distância mínima entre dois fundos já derivados, em OKLab. A dedupe é no
 * fundo que a página ganha e não na semente: no tema escuro o fundo mora
 * sempre na mesma luz e duas sementes de luzes diferentes e mesmo matiz
 * viram o mesmo círculo, então é o círculo que precisa diferir do vizinho.
 */
private const val SUGGESTION_MIN_DISTANCE = 0.032f
private const val SUGGESTION_HARMONY_MIN_DISTANCE = 0.026f

/**
 * Monta a grade de sugestões a partir das cores reais da capa.
 *
 * Ordem, como uma paleta da Apple apresentaria: primeiro as vibrantes da
 * capa pela mesma conta da semente automática (croma vezes a raiz da
 * população, então a primeira sugestão é a cor automática do álbum e
 * tocá-la fixa essa cor), depois as mudas e profundas ou claras pela fatia
 * que ocupam na capa, depois o neutro se houver, e só então as harmonias
 * da semente vibrante completando até [SUGGESTION_FILL_COUNT]: escada de
 * croma no próprio matiz, rotações análogas e complementares em croma
 * contido e um anel mudo em outra luz. Capa monocromática ou sem cor real
 * nenhuma vive só das harmonias, derivadas do matiz da semente ou de
 * [fallbackSeed] quando nem semente há.
 *
 * Cada sugestão passa por [albumPaletteFromSeed], a mesma derivação do
 * fundo automático com o mesmo contraste calculado para textos e botões:
 * o fundo guardado na sugestão é exatamente o fundo que a página ganha ao
 * tocar, e a legibilidade é a da página de sempre, nem mais nem menos.
 */
internal fun albumColorSuggestions(
    swatches: List<Swatch>,
    fallbackSeed: Color,
    dark: Boolean,
    savedSeedColor: Int? = null,
): List<AlbumColorSuggestion> {
    val totalPopulation = swatches.sumOf { it.population.toDouble() }.coerceAtLeast(1.0)
    val candidates = swatches.mapNotNull { swatch ->
        val share = swatch.population / totalPopulation
        if (share < SUGGESTION_MIN_SHARE) {
            null
        } else {
            val seed = 0xFF000000.toInt() or (swatch.rgb and 0xFFFFFF)
            Triple(seed, Oklch.fromColor(Color(seed)), share)
        }
    }
    val vibrant = candidates
        .filter { it.second.chroma >= SUGGESTION_VIBRANT_CHROMA }
        .sortedByDescending { it.second.chroma * sqrt(it.third.toFloat()) }
    val muted = candidates
        .filter {
            it.second.chroma >= SUGGESTION_NEUTRAL_CHROMA &&
                it.second.chroma < SUGGESTION_VIBRANT_CHROMA
        }
        .sortedByDescending { it.third }
    val neutral = candidates
        .filter { it.second.chroma < SUGGESTION_NEUTRAL_CHROMA }
        .sortedByDescending { it.third }

    val accepted = mutableListOf<AlbumColorSuggestion>()
    val acceptedBackgrounds = mutableListOf<Oklch>()
    fun tryAccept(seed: Int, minDistance: Float, limit: Int) {
        if (accepted.size >= limit) return
        if (accepted.any { it.seedColor == seed }) return
        val background = albumPaletteFromSeed(Color(seed), dark).background
        val backgroundOklch = Oklch.fromColor(background)
        if (acceptedBackgrounds.any { it.distanceTo(backgroundOklch) < minDistance }) return
        accepted += AlbumColorSuggestion(seedColor = seed, background = background)
        acceptedBackgrounds += backgroundOklch
    }

    (vibrant + muted + neutral).forEach { candidate ->
        tryAccept(candidate.first, SUGGESTION_MIN_DISTANCE, SUGGESTION_MAX_COUNT)
    }
    if (accepted.size >= SUGGESTION_FILL_COUNT) {
        return withSavedSeedSuggestion(accepted, savedSeedColor, dark)
    }

    // A base das harmonias é a semente vibrante da capa; sem cor vibrante
    // nem muda, a de reserva de quem chamou. O croma das rotações tem piso
    // para a capa monocromática ainda render tons distinguíveis no fundo
    // escuro, onde a luz do fundo é fixa e só matiz e croma separam um
    // círculo do outro, e teto para não inventar neon onde a capa é muda.
    val base = vibrant.firstOrNull()?.second
        ?: muted.firstOrNull()?.second
        ?: Oklch.fromColor(fallbackSeed)
    val harmonyChroma = (base.chroma * 0.9f).coerceIn(0.085f, 0.14f)
    val baseLightness = base.lightness.coerceIn(0.40f, 0.75f)
    val harmonies = mutableListOf<Oklch>()
    listOf(0.035f, 0.06f, 0.09f, 0.13f, 0.18f).forEach { chroma ->
        harmonies += Oklch(baseLightness, chroma, base.hue)
    }
    listOf(30f, -30f, 60f, -60f, 90f, -90f, 120f, -120f, 150f, -150f, 180f)
        .forEach { offset ->
            harmonies += Oklch(baseLightness, harmonyChroma, base.hue + offset)
        }
    listOf(15f, -15f, 45f, -45f, 75f, -75f, 105f, -105f, 135f, -135f, 165f, -165f, 0f, 180f)
        .forEach { offset ->
            harmonies += Oklch(
                (baseLightness + 0.22f).coerceAtMost(0.85f),
                0.05f,
                base.hue + offset,
            )
        }
    listOf(45f, -45f, 105f, -105f, 165f, -165f).forEach { offset ->
        harmonies += Oklch(
            (baseLightness - 0.15f).coerceAtLeast(0.30f),
            harmonyChroma,
            base.hue + offset,
        )
    }
    harmonies.forEach { harmony ->
        val seed = harmony.clampedToGamut().toColor().toArgb()
        tryAccept(seed, SUGGESTION_HARMONY_MIN_DISTANCE, SUGGESTION_FILL_COUNT)
    }
    return withSavedSeedSuggestion(accepted, savedSeedColor, dark)
}

/**
 * A cor já salva no álbum tem de estar na grade e marcada ao reabrir o
 * editor: harmonia salva vira a semente de reserva e as harmonias novas
 * nascem em volta dela, sem ela mesma — o círculo selecionado sumia. Se a
 * grade refeita não traz a semente salva, ela entra na frente (o fundo é a
 * mesma derivação das outras sugestões) e a última sai para o teto da
 * grade ficar. Semente já presente não muda nada, sem duplicar.
 */
private fun withSavedSeedSuggestion(
    suggestions: List<AlbumColorSuggestion>,
    savedSeedColor: Int?,
    dark: Boolean,
): List<AlbumColorSuggestion> {
    if (savedSeedColor == null || suggestions.any { it.seedColor == savedSeedColor }) {
        return suggestions
    }
    val saved = AlbumColorSuggestion(
        seedColor = savedSeedColor,
        background = albumPaletteFromSeed(Color(savedSeedColor), dark).background,
    )
    return listOf(saved) + suggestions.take(SUGGESTION_MAX_COUNT - 1)
}

/** Distância euclidiana em OKLab entre duas cores em OKLCH. */
private fun Oklch.distanceTo(other: Oklch): Float {
    val lightnessDelta = lightness - other.lightness
    val hueDelta = Math.toRadians((hue - other.hue).toDouble())
    val chromaTerm = chroma * chroma + other.chroma * other.chroma -
        2f * chroma * other.chroma * cos(hueDelta).toFloat()
    return sqrt(lightnessDelta * lightnessDelta + chromaTerm.coerceAtLeast(0f))
}

@Composable
private fun rememberArtworkSeed(
    imageUrl: String?,
    artPx: Int,
    albumPage: Boolean = false,
): Seed? {
    val context = LocalPlatformContext.current
    val cacheKey = remember(imageUrl, albumPage) { seedCacheKey(imageUrl, albumPage) }
    var seed by remember(cacheKey) {
        mutableStateOf(cacheKey?.let { cachedSeed(it) })
    }

    LaunchedEffect(cacheKey, artPx) {
        val url = imageUrl ?: return@LaunchedEffect
        val key = cacheKey ?: return@LaunchedEffect
        if (seed != null) return@LaunchedEffect
        seed = loadSeed(context, url, key, artPx) ?: return@LaunchedEffect
    }
    return seed
}

/**
 * O fundo que a página do álbum pintaria para esta capa — a mesma conta de
 * [rememberArtworkPalette] com `albumPage = true`, sem Compose, para quem
 * está fora da UI (a notificação de mídia) tingir igual à página em vez de
 * deixar o sistema extrair outra cor da capa.
 *
 * Com [seedColor] (a cor editada no editor) nada é decodificado: a semente
 * passa pela derivação de sempre. Sem ela, vale a semente já lida desta
 * capa; só uma capa nunca lida é decodificada aqui, e o que for lido fica
 * no mesmo cache (memória e disco) que a página usa. Null quando não há
 * capa nem semente, ou quando a capa não pôde ser lida.
 */
suspend fun albumPageBackgroundColor(
    context: PlatformContext,
    imageUrl: String?,
    seedColor: Int?,
    dark: Boolean,
): Int? = try {
    cachedAlbumPageBackgroundColor(imageUrl, seedColor, dark)
        ?: imageUrl?.let { url ->
            val key = seedCacheKey(url, albumPage = true)
            val seed = key?.let { loadSeed(context, url, it, CARD_ART_PX) }
            seed?.toAlbumPalette(dark)?.background?.toArgb()
        }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    // Quem chama está fora da UI (a notificação): uma capa ilegível vira
    // "sem cor", nunca um processo derrubado.
    null
}

/**
 * [albumPageBackgroundColor] só com o que já está em mãos — a semente
 * editada ou a semente desta capa já no cache — sem decodificar nada.
 * Null quando a cor só sairia lendo a capa.
 */
fun cachedAlbumPageBackgroundColor(
    imageUrl: String?,
    seedColor: Int?,
    dark: Boolean,
): Int? = try {
    if (seedColor != null) {
        albumPaletteFromSeed(Color(seedColor), dark).background.toArgb()
    } else {
        val key = seedCacheKey(imageUrl, albumPage = true)
        val seed = key?.let { cachedSeed(it) }
        seed?.toAlbumPalette(dark)?.background?.toArgb()
    }
} catch (e: Exception) {
    null
}

/**
 * A chave da semente desta capa no cache. O arquivo de uma capa
 * personalizada é trocado no MESMO caminho quando o usuário escolhe outra
 * foto: a data do arquivo entra na chave para a paleta não ficar presa nas
 * cores da capa anterior.
 *
 * Fora isso, a chave é a URL canonizada em [CARD_ART_PX]: a mesma capa
 * chega em tamanhos diferentes conforme a superfície — a página com a URL
 * crua, a notificação com a miniatura em 544 — e sem canonizar cada uma
 * lia (e cacheava) a sua própria semente. [artworkAt] só reescreve a dica
 * de tamanho, então aplicar de novo devolve a mesma URL. Entradas antigas
 * em disco, gravadas com a URL crua, viram órfãs inofensivas.
 */
private fun seedCacheKey(imageUrl: String?, albumPage: Boolean): SeedCacheKey? =
    imageUrl?.let { url ->
        val keyed = if (url.startsWith("file://")) {
            "$url?${File(url.removePrefix("file://")).lastModified()}"
        } else {
            url.artworkAt(CARD_ART_PX) ?: url
        }
        SeedCacheKey(keyed, albumPage)
    }

private fun cachedSeed(key: SeedCacheKey): Seed? =
    synchronized(seedCache) { seedCache[key] }

/**
 * Lê a semente de [imageUrl] — do cache, se já foi lida, senão decodificando
 * a capa em [PALETTE_PX] e guardando o resultado no cache e no disco, como
 * a página sempre fez. Null quando a capa não pôde ser lida.
 */
private suspend fun loadSeed(
    context: PlatformContext,
    imageUrl: String,
    key: SeedCacheKey,
    artPx: Int,
): Seed? {
    cachedSeed(key)?.let { return it }
    return decodeSeed(context, imageUrl, key, artPx)
}

/**
 * As cores reais da capa para as sugestões da aba CORES. A semente em
 * memória já as carrega; a restaurada do disco não (o disco guarda só a
 * semente), e aí a capa é relida uma vez no mesmo tamanho e pelo mesmo
 * caminho da página, guardando o resultado no mesmo cache. Null quando a
 * capa não pôde ser lida.
 */
private suspend fun loadSeedSwatches(
    context: PlatformContext,
    imageUrl: String,
    key: SeedCacheKey,
): List<Swatch>? {
    cachedSeed(key)?.swatches?.takeIf { it.isNotEmpty() }?.let { return it }
    return decodeSeed(context, imageUrl, key, CARD_ART_PX)?.swatches
}

/** Decodifica a capa e guarda a semente lida no cache e no disco. */
private suspend fun decodeSeed(
    context: PlatformContext,
    imageUrl: String,
    key: SeedCacheKey,
    artPx: Int,
): Seed? {
    // Erro de leitura vira null — a página fica na cor do tema e a
    // notificação na do sistema — em vez de derrubar quem chamou. O
    // cancelamento, esse sim, continua subindo.
    return try {
        val request = ImageRequest.Builder(context)
            .data(imageUrl.artworkAt(artPx))
            .size(PALETTE_PX)
            .forPixelAccess()
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val bitmap = (result as? SuccessResult)?.image?.toImageBitmap()
        val found = bitmap?.let {
            withContext(Dispatchers.Default) { seedOf(it, key.albumPage) }
        }
        if (found != null) {
            synchronized(seedCache) { seedCache[key] = found }
            savePaletteDisk()
        }
        found
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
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
    /**
     * Todas as cores que a quantização achou na capa, para as sugestões da
     * aba CORES. Vazia na semente restaurada do disco e nas sementes
     * montadas de uma cor só: o disco continua guardando só a semente.
     */
    val swatches: List<Swatch> = emptyList(),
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
        swatches = all,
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

/** #231: abaixo de 0,06 o ganho de croma do claro não sobe; em 0,20 chega ao máximo. */
private const val LIGHT_SAT_START = 0.06f
private const val LIGHT_SAT_SPAN = 0.14f
/** #231: teto do croma do claro (brat fica em ~0,176) e faixa de luz da página clara colorida. */
private const val LIGHT_MAX_CHROMA = 0.18f
private const val LIGHT_MIN_LIGHTNESS = 0.44f
private const val LIGHT_MAX_LIGHTNESS = 0.815f
/** #231: quanto a luz do claro desce por unidade de croma do seed acima de LIGHT_SAT_START. */
private const val LIGHT_CHROMA_DARKEN = 0.44f
/**
 * #231: limiar de luminância relativa da página para escolher a tinta.
 * Abaixo dele (página escura/média) o texto é branco; de 0,40 para cima, escuro.
 * Prints Apple: branco até 0,382 (#80B62A do brat claro), escuro a partir de
 * 0,498 (#D8B3AB do Soap claro).
 */
private const val PAGE_LIGHT_TEXT_THRESHOLD = 0.40f
/** #231: luz e escala de croma do escuro nos prints Apple (L 0,299-0,305, C ~0,78 do seed). */
private const val DARK_PAGE_LIGHTNESS = 0.30f
private const val DARK_CHROMA_SCALE = 0.78f

/** #255: quanto a tintura clara sobe do fundo, por canal (a cor da linha do Keep It Together). */
private const val ALBUM_DETAIL_LIFT = 0.55f
/** #255: piso WCAG da tintura única dos textos secundários da página do álbum. */
private const val ALBUM_DETAIL_CONTRAST = 4.5f
/** #255: luz e teto de croma da tintura no lado escuro (o #583129 do Soap). */
private const val ALBUM_DETAIL_DARK_LIGHTNESS = 0.36f
private const val ALBUM_DETAIL_DARK_CHROMA = 0.06f

private fun Color.liftedChannels(amount: Float): Color = Color(
    red = (red + amount).coerceAtMost(1f),
    green = (green + amount).coerceAtMost(1f),
    blue = (blue + amount).coerceAtMost(1f),
)

/**
 * #255: a tintura única dos textos secundários da página do álbum.
 *
 * A mesma regra em qualquer matiz: na tinta branca parte do fundo + 0,55 por
 * canal (a linha rosa do Keep It Together), na tinta escura parte do matiz da
 * página em L 0,36, croma até 0,06 (o marrom do Soap); capa neutra devolve o
 * cinza de sempre. O tom é caminhado na luz (na mesma direção da tinta) até
 * passar de 4,5:1 contra a página; quando o próprio lado da tinta não alcança
 * o piso (o branco sobre o brat claro dá 2,44:1, sobre a página do Positions
 * 4,44:1), cai no lado oposto, com o matiz da página, até 4,5:1.
 */
private fun albumDetailTint(
    background: Oklch,
    backgroundColor: Color,
    tint: Float,
    hue: Float,
    whiteInk: Boolean,
    neutralSecondary: Color,
): Color {
    val lightBase = Oklch.fromColor(backgroundColor.liftedChannels(ALBUM_DETAIL_LIFT))
    if (tint == 0f) {
        return if (whiteInk) lightBase.toColor() else neutralSecondary
    }
    val darkBase = Oklch(
        ALBUM_DETAIL_DARK_LIGHTNESS,
        tint.coerceAtMost(ALBUM_DETAIL_DARK_CHROMA),
        hue,
    )
    val lightReachesFloor = Oklch(1f, 0f, hue).contrastAgainst(background) >= ALBUM_DETAIL_CONTRAST
    return if (whiteInk && lightReachesFloor) {
        lightBase.withContrastToward(background, ALBUM_DETAIL_CONTRAST, towardLight = true).toColor()
    } else {
        darkBase.withContrastToward(background, ALBUM_DETAIL_CONTRAST, towardLight = false).toColor()
    }
}

/** Caminha a luz até [minimum] contra [background], sem trocar de lado. */
private fun Oklch.withContrastToward(
    background: Oklch,
    minimum: Float,
    towardLight: Boolean,
): Oklch {
    var candidate = clampedToGamut()
    if (candidate.contrastAgainst(background) >= minimum) return candidate
    val step = if (towardLight) 0.01f else -0.01f
    while (candidate.lightness + step in 0f..1f) {
        candidate = copy(lightness = candidate.lightness + step).clampedToGamut()
        if (candidate.contrastAgainst(background) >= minimum) return candidate
    }
    return if (towardLight) Oklch(1f, 0f, candidate.hue) else Oklch(0f, 0f, candidate.hue)
}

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
        val darkChroma = (tint * DARK_CHROMA_SCALE).coerceAtMost(0.22f)
        val background = if (colored) {
            Oklch(DARK_PAGE_LIGHTNESS, darkChroma, hue).clampedToGamut()
        } else {
            Oklch(0.185f, 0f, hue).clampedToGamut()
        }
        val wash = if (colored) {
            Oklch(DARK_PAGE_LIGHTNESS + 0.045f, darkChroma * 0.80f, hue).clampedToGamut()
        } else {
            Oklch(0.265f, 0f, hue).clampedToGamut()
        }
        val elevated = if (colored) {
            Oklch(DARK_PAGE_LIGHTNESS + 0.100f, darkChroma * 0.90f, hue).clampedToGamut()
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
        // #255: no escuro a tintura única é o fundo + 0,55 (capa neutra fica
        // no cinza de sempre).
        val onBackgroundDetail = albumDetailTint(
            background = background,
            backgroundColor = background.toColor(),
            tint = tint,
            hue = hue,
            whiteInk = true,
            neutralSecondary = onBackgroundVariant.toColor(),
        )
        return ArtworkPalette(
            background = background.toColor(),
            wash = wash.toColor(),
            elevated = elevated.toColor(),
            accent = accent.toColor(),
            onBackground = Color.White,
            onBackgroundVariant = onBackgroundVariant.toColor(),
            divider = Color.White.copy(alpha = 0.12f),
            onBackgroundTint = onBackgroundTint.toColor(),
            onBackgroundDetail = onBackgroundDetail,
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
        // #255: na capa neutra clara a tintura fica no cinza de sempre (#484848).
        onBackgroundDetail = onBackgroundVariant.toColor(),
    )
    }

    // #231: o claro colorido segue a luz e o croma do próprio seed, como nos
    // prints Apple (brat #80B62A L 0,713 C 0,173; Soap #D8B3AB L 0,797 C 0,045;
    // Rose #2B58B5 L 0,483 C 0,156). Ganho de croma 0,75 até tint 0,06 e 0,85
    // a partir de 0,20 (teto 0,18); luz = luz do seed menos 0,44 do excesso de
    // croma acima de 0,06, presa entre 0,44 e 0,815 (o Soap aprovado). Matiz é
    // o do seed, sem mover; capa neutra e ramo HSL não mudam.
    val tintGain = 0.75f + 0.10f * ((tint - LIGHT_SAT_START) / LIGHT_SAT_SPAN).coerceIn(0f, 1f)
    val lightChroma = (tint * tintGain).coerceAtMost(LIGHT_MAX_CHROMA)
    val lightLightness = (seed.lightness - LIGHT_CHROMA_DARKEN * (tint - LIGHT_SAT_START).coerceAtLeast(0f))
        .coerceIn(LIGHT_MIN_LIGHTNESS, LIGHT_MAX_LIGHTNESS)
    val background = Oklch(lightLightness, lightChroma, hue).clampedToGamut()
    val wash = Oklch(lightLightness + 0.045f, lightChroma * 0.80f, hue).clampedToGamut()
    val elevated = Oklch(lightLightness + 0.100f, lightChroma * (0.70f / 0.75f), hue).clampedToGamut()
    val accent = Oklch(
        lightness = 0.50f,
        chroma = accentChroma.coerceAtMost(0.16f),
        hue = hue,
    ).clampedToGamut().withContrastAgainst(background, minimum = 4.55f)

    // #231: a tinta segue a claridade da página, não o modo do tema.
    val lightPage = background.relativeLuminance() >= PAGE_LIGHT_TEXT_THRESHOLD
    val onBackground: Color = if (lightPage) {
        Oklch(0.22f, (tint * 0.30f).coerceAtMost(0.03f), hue)
            .clampedToGamut()
            .withContrastAgainst(background, minimum = 7f)
            .toColor()
    } else {
        Color.White
    }
    // No claro de tinta escura o secundário é o cinza neutro #4D4D4D de antes;
    // na página média (tinta branca) é o tom claro tintado, preso a 4,55:1 -
    // no brat claro, onde nem o branco passa de 2,44:1, resolve para #2E3E1B.
    val onBackgroundVariant: Color = if (lightPage) {
        Oklch(0.42f, 0f, hue)
            .clampedToGamut()
            .withContrastAgainst(background, minimum = 4.55f)
            .toColor()
    } else {
        Oklch(0.80f, (tint * 0.50f).coerceAtMost(0.06f), hue)
            .clampedToGamut()
            .withContrastAgainst(background, minimum = 4.55f)
            .toColor()
    }
    // Rodapé/número: tom ESCURO tintado na página clara (#583129 no Soap) e,
    // seguindo a Apple, branco levemente tintado na página média (#EDF5E7 no brat).
    val onBackgroundTint: Color = if (lightPage) {
        Oklch(0.36f, tint.coerceAtMost(0.06f), hue)
            .clampedToGamut()
            .withContrastAgainst(background, minimum = 4.55f)
            .toColor()
    } else {
        Oklch(0.96f, (tint * 0.15f).coerceAtMost(0.02f), hue).clampedToGamut().toColor()
    }
    // #255: a tintura única da página do álbum (o tom claro no fundo escuro ou
    // médio, o tom escuro tintado no fundo claro), presa a 4,5:1.
    val onBackgroundDetail = albumDetailTint(
        background = background,
        backgroundColor = background.toColor(),
        tint = tint,
        hue = hue,
        whiteInk = !lightPage,
        neutralSecondary = onBackgroundVariant,
    )
    return ArtworkPalette(
        background = background.toColor(),
        wash = wash.toColor(),
        elevated = elevated.toColor(),
        accent = accent.toColor(),
        onBackground = onBackground,
        onBackgroundVariant = onBackgroundVariant,
        divider = if (lightPage) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.12f),
        onBackgroundTint = onBackgroundTint,
        onBackgroundDetail = onBackgroundDetail,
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
