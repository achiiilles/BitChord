package com.music.bitchord.ui.screens

import android.content.Context
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.music.bitchord.R
import com.music.bitchord.data.metadata.ImportedTitleFont
import com.music.bitchord.data.metadata.TitleFontStore
import java.io.File
import kotlin.math.sqrt

/**
 * A fonte do título do álbum, resolvida: a família que desenha e o peso em
 * que ela tem de ser pedida. Cartão do editor, página do álbum, título
 * recolhido da barra e campo do painel leem o mesmo par, então os quatro
 * nunca divergem.
 */
internal class InfoTitleFont(
    val family: FontFamily,
    val weight: FontWeight,
)

/**
 * Uma fonte selecionável da aba FONTES: um círculo só, com o "Aa" desenhado
 * nela mesma. [label] é o nome curto da fonte (nome próprio, não traduz);
 * [styleRes] é a estética dela, mostrada junto do arrastador de peso.
 *
 * Fonte variável tem [discreteWeights] null e o arrastador anda contínuo
 * entre [weightMin] e [weightMax] pelo eixo wght de verdade. Fonte com
 * cortes discretos lista os pesos que existem e o arrastador encaixa neles.
 */
internal class AlbumTitleFontChoice(
    /** O id guardado em AlbumEdit.fontFamily; null é a fonte do app. */
    val id: String?,
    val label: String,
    val styleRes: Int,
    val weightMin: Int,
    val weightMax: Int,
    val defaultWeight: Int,
    val discreteWeights: List<Int>? = null,
    /** Peso do "Aa" do círculo: característico e legível, não tudo chapado. */
    val sampleWeight: Int = defaultWeight,
    /** Variável anda pelo eixo wght; estática de peso único, não. */
    val variable: Boolean = true,
)

/**
 * O catálogo do editor: uma estética por território, nenhuma variação da
 * mesma fonte reta. As embutidas são variáveis OFL subsetadas para latim e
 * latim estendido (licenças em assets/title-fonts/licenses); a padrão é a
 * fonte do app, nos cinco cortes que já existiam.
 */
internal val ALBUM_TITLE_FONTS = listOf(
    AlbumTitleFontChoice(
        id = null,
        label = "Padrão",
        styleRes = R.string.album_editor_font_style_default,
        weightMin = 400,
        weightMax = 800,
        defaultWeight = 800,
        discreteWeights = listOf(400, 500, 600, 700, 800),
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "space-grotesk",
        label = "Space",
        styleRes = R.string.album_editor_font_style_tech,
        weightMin = 300,
        weightMax = 700,
        defaultWeight = 600,
        sampleWeight = 600,
    ),
    AlbumTitleFontChoice(
        id = "syne",
        label = "Syne",
        styleRes = R.string.album_editor_font_style_avant,
        weightMin = 400,
        weightMax = 800,
        defaultWeight = 700,
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "nunito",
        label = "Nunito",
        styleRes = R.string.album_editor_font_style_round,
        weightMin = 200,
        weightMax = 1000,
        defaultWeight = 800,
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "fraunces",
        label = "Fraunces",
        styleRes = R.string.album_editor_font_style_serif,
        weightMin = 100,
        weightMax = 900,
        defaultWeight = 600,
        sampleWeight = 600,
    ),
    AlbumTitleFontChoice(
        id = "archivo-condensed",
        label = "Archivo",
        styleRes = R.string.album_editor_font_style_condensed,
        weightMin = 100,
        weightMax = 900,
        defaultWeight = 700,
        sampleWeight = 600,
    ),
    AlbumTitleFontChoice(
        id = "six-caps",
        label = "Six Caps",
        styleRes = R.string.album_editor_font_style_condensed,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "caveat",
        label = "Caveat",
        styleRes = R.string.album_editor_font_style_script,
        weightMin = 400,
        weightMax = 700,
        defaultWeight = 700,
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "knewave",
        label = "Knewave",
        styleRes = R.string.album_editor_font_style_brush,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "permanent-marker",
        label = "Marker",
        styleRes = R.string.album_editor_font_style_marker,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "jetbrains-mono",
        label = "Mono",
        styleRes = R.string.album_editor_font_style_mono,
        weightMin = 100,
        weightMax = 800,
        defaultWeight = 700,
        sampleWeight = 600,
    ),
    AlbumTitleFontChoice(
        id = "bodoni-moda",
        label = "Bodoni",
        styleRes = R.string.album_editor_font_style_fashion,
        weightMin = 400,
        weightMax = 900,
        defaultWeight = 700,
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "bodoni-sc",
        label = "Bodoni SC",
        styleRes = R.string.album_editor_font_style_fashion,
        weightMin = 400,
        weightMax = 900,
        defaultWeight = 700,
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "italiana",
        label = "Italiana",
        styleRes = R.string.album_editor_font_style_fashion,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "marcellus",
        label = "Marcellus",
        styleRes = R.string.album_editor_font_style_serif,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "cinzel",
        label = "Cinzel",
        styleRes = R.string.album_editor_font_style_epic,
        weightMin = 400,
        weightMax = 900,
        defaultWeight = 700,
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "limelight",
        label = "Limelight",
        styleRes = R.string.album_editor_font_style_deco,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "poiret-one",
        label = "Poiret",
        styleRes = R.string.album_editor_font_style_deco,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "monoton",
        label = "Monoton",
        styleRes = R.string.album_editor_font_style_neon,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "anton",
        label = "Anton",
        styleRes = R.string.album_editor_font_style_poster,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "bungee",
        label = "Bungee",
        styleRes = R.string.album_editor_font_style_display,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "fascinate",
        label = "Fascinate",
        styleRes = R.string.album_editor_font_style_display,
        weightMin = 900,
        weightMax = 900,
        defaultWeight = 900,
        discreteWeights = listOf(900),
        sampleWeight = 900,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "alfa-slab",
        label = "Alfa Slab",
        styleRes = R.string.album_editor_font_style_heavy_slab,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "righteous",
        label = "Righteous",
        styleRes = R.string.album_editor_font_style_retro,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "shrikhand",
        label = "Shrikhand",
        styleRes = R.string.album_editor_font_style_psychedelic,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "keania-one",
        label = "Keania",
        styleRes = R.string.album_editor_font_style_display,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "orbitron",
        label = "Orbitron",
        styleRes = R.string.album_editor_font_style_scifi,
        weightMin = 400,
        weightMax = 900,
        defaultWeight = 700,
        sampleWeight = 700,
    ),
    AlbumTitleFontChoice(
        id = "audiowide",
        label = "Audiowide",
        styleRes = R.string.album_editor_font_style_techno,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "chakra-petch",
        label = "Chakra",
        styleRes = R.string.album_editor_font_style_tech,
        weightMin = 700,
        weightMax = 700,
        defaultWeight = 700,
        discreteWeights = listOf(700),
        sampleWeight = 700,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "michroma",
        label = "Michroma",
        styleRes = R.string.album_editor_font_style_scifi,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "unbounded",
        label = "Unbounded",
        styleRes = R.string.album_editor_font_style_wide,
        weightMin = 200,
        weightMax = 900,
        defaultWeight = 600,
        sampleWeight = 600,
    ),
    AlbumTitleFontChoice(
        id = "codystar",
        label = "Codystar",
        styleRes = R.string.album_editor_font_style_dots,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "megrim",
        label = "Megrim",
        styleRes = R.string.album_editor_font_style_experimental,
        weightMin = 500,
        weightMax = 500,
        defaultWeight = 500,
        discreteWeights = listOf(500),
        sampleWeight = 500,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "pacifico",
        label = "Pacifico",
        styleRes = R.string.album_editor_font_style_retro_script,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "lobster",
        label = "Lobster",
        styleRes = R.string.album_editor_font_style_retro_script,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "great-vibes",
        label = "Great Vibes",
        styleRes = R.string.album_editor_font_style_elegant_script,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "pinyon-script",
        label = "Pinyon",
        styleRes = R.string.album_editor_font_style_elegant_script,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "pirata-one",
        label = "Pirata",
        styleRes = R.string.album_editor_font_style_gothic,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "creepster",
        label = "Creepster",
        styleRes = R.string.album_editor_font_style_horror,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "metal-mania",
        label = "Metal",
        styleRes = R.string.album_editor_font_style_metal,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "silkscreen",
        label = "Silkscreen",
        styleRes = R.string.album_editor_font_style_pixel,
        weightMin = 700,
        weightMax = 700,
        defaultWeight = 700,
        discreteWeights = listOf(700),
        sampleWeight = 700,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "rubik-glitch",
        label = "Glitch",
        styleRes = R.string.album_editor_font_style_glitch,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "rokkitt",
        label = "Rokkitt",
        styleRes = R.string.album_editor_font_style_slab,
        weightMin = 100,
        weightMax = 900,
        defaultWeight = 600,
        sampleWeight = 600,
    ),
    AlbumTitleFontChoice(
        id = "rye",
        label = "Rye",
        styleRes = R.string.album_editor_font_style_western,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "vast-shadow",
        label = "Vast",
        styleRes = R.string.album_editor_font_style_vintage,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "stardos",
        label = "Stardos",
        styleRes = R.string.album_editor_font_style_stencil,
        weightMin = 700,
        weightMax = 700,
        defaultWeight = 700,
        discreteWeights = listOf(700),
        sampleWeight = 700,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "black-ops",
        label = "Black Ops",
        styleRes = R.string.album_editor_font_style_military,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
    AlbumTitleFontChoice(
        id = "ewert",
        label = "Ewert",
        styleRes = R.string.album_editor_font_style_circus,
        weightMin = 400,
        weightMax = 400,
        defaultWeight = 400,
        discreteWeights = listOf(400),
        sampleWeight = 400,
        variable = false,
    ),
)

/** A escolha do catálogo para [id], ou a padrão quando o id é dela. */
internal fun albumTitleFontChoice(id: String?): AlbumTitleFontChoice? =
    ALBUM_TITLE_FONTS.firstOrNull { it.id == id }

/**
 * A escolha de uma fonte importada, no mesmo formato do catálogo: variável
 * anda contínuo no eixo dela; estática tem o peso único dela como parada.
 */
internal fun importedTitleFontChoice(font: ImportedTitleFont): AlbumTitleFontChoice =
    AlbumTitleFontChoice(
        id = font.id,
        label = font.familyName,
        styleRes = R.string.album_editor_font_style_imported,
        weightMin = font.weightMin,
        weightMax = font.weightMax,
        defaultWeight = font.defaultWeight,
        discreteWeights = if (font.variable) null else listOf(font.defaultWeight),
        variable = font.variable,
    )

/**
 * Os ids antigos da aba FONTES, quando ela era só pesos da fonte do app.
 * A migração de verdade acontece na leitura do JSON
 * ([com.music.bitchord.data.metadata.MetadataEditStore]); isto aqui é a
 * rede de segurança para qualquer id legado que chegue por outro caminho.
 */
private val LEGACY_TITLE_FONT_WEIGHTS = mapOf(
    "regular" to 400,
    "medium" to 500,
    "semibold" to 600,
    "bold" to 700,
    "heavy" to 800,
)

/** O peso legado de [id], ou null quando [id] não é um corte antigo. */
internal fun legacyTitleFontWeight(id: String?): Int? = LEGACY_TITLE_FONT_WEIGHTS[id]

/**
 * Os cinco cortes da fonte do app, cada um na família dele: pedir o peso
 * certo é o que deixa a escolha explícita em cada lugar que desenha.
 */
private val APP_TITLE_FONT_CUTS = mapOf(
    400 to FontFamily(Font(R.font.sf_pro_display_regular, FontWeight.W400)),
    500 to FontFamily(Font(R.font.sf_pro_display_medium, FontWeight.W500)),
    600 to FontFamily(Font(R.font.sf_pro_display_semibold, FontWeight.W600)),
    700 to FontFamily(Font(R.font.sf_pro_display_bold, FontWeight.W700)),
    800 to FontFamily(Font(R.font.sf_pro_display_heavy, FontWeight.W800)),
)

/** O corte da fonte do app mais perto de [weight]. */
private fun appTitleFont(weight: Int): InfoTitleFont {
    val cut = APP_TITLE_FONT_CUTS.keys.minByOrNull { kotlin.math.abs(it - weight) } ?: 800
    return InfoTitleFont(APP_TITLE_FONT_CUTS.getValue(cut), FontWeight(cut))
}

/**
 * Cache das famílias de arquivo por fonte e peso: o arrastador pede um peso
 * novo a cada quadro, e recriar a família do mesmo peso a cada recomposição
 * da página era trabalho à toa. Teto simples, limpa inteiro ao encher.
 */
private val fileFontCache = HashMap<String, InfoTitleFont>()

@OptIn(ExperimentalTextApi::class)
private fun fileTitleFont(id: String, file: File, weight: Int, variable: Boolean): InfoTitleFont {
    val key = "$id:$weight:$variable"
    fileFontCache[key]?.let { return it }
    if (fileFontCache.size > 128) fileFontCache.clear()
    val family = if (variable) {
        FontFamily(
            Font(
                file = file,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            ),
        )
    } else {
        FontFamily(Font(file = file, weight = FontWeight(weight)))
    }
    return InfoTitleFont(family, FontWeight(weight)).also { fileFontCache[key] = it }
}

/**
 * A leitura única da escolha do título: [key] é o id guardado em
 * AlbumEdit.fontFamily e [weight] o peso guardado ao lado.
 *
 * Null só quando não há escolha nenhuma (a fonte do app no ExtraBold de
 * sempre, que quem desenha já sabe pedir). Id desconhecido, importada
 * removida ou embutida que não materializou caem na fonte do app no peso
 * escolhido, sem quebrar a página.
 */
internal fun albumTitleFont(key: String?, weight: Int? = null): InfoTitleFont? {
    legacyTitleFontWeight(key)?.let { return appTitleFont(weight ?: it) }
    if (key == null) {
        return weight?.let { appTitleFont(it) }
    }
    val choice = albumTitleFontChoice(key)
    if (choice != null) {
        val file = TitleFontStore.bundledFile(key)
            ?: return appTitleFont(weight ?: choice.defaultWeight)
        val resolved = (weight ?: choice.defaultWeight)
            .coerceIn(choice.weightMin, choice.weightMax)
        return fileTitleFont(key, file, resolved, variable = choice.variable)
    }
    val imported = TitleFontStore.importedFont(key)
    val file = TitleFontStore.importedFile(key)
    if (imported == null || file == null) {
        return weight?.let { appTitleFont(it) }
    }
    val resolved = if (imported.variable) {
        (weight ?: imported.defaultWeight).coerceIn(imported.weightMin, imported.weightMax)
    } else {
        imported.defaultWeight
    }
    return fileTitleFont(key, file, resolved, variable = imported.variable)
}

/**
 * O peso que o arrastador mostra para a escolha atual: o guardado, ou o
 * padrão da fonte quando ele ainda não existe, encaixado nos cortes quando
 * a fonte é discreta.
 */
internal fun albumTitleFontShownWeight(choice: AlbumTitleFontChoice, weight: Int?): Int {
    val raw = (weight ?: choice.defaultWeight).coerceIn(choice.weightMin, choice.weightMax)
    val stops = choice.discreteWeights ?: return raw
    return stops.minByOrNull { kotlin.math.abs(it - raw) } ?: raw
}

/**
 * Os limites visuais de um texto numa fonte do título, em frações do
 * corpo (em): a caixa que os glifos realmente pintam, com a origem no
 * começo da linha de base — [top] é negativo, acima dela. É a medida
 * que a caixa de linha não dá: fonte manuscrita importada declara
 * ascendente/descendente enormes e glifo pequeno no corpo, então pelo
 * tamanho nominal o "Aa" do círculo nascia pequeno e fora do centro, e
 * o título lia menor que o das outras fontes no mesmo tamanho.
 */
internal class TitleFontGlyphBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

/** Typefaces de medição por fonte e peso, como o cache das famílias. */
private val typefaceCache = HashMap<String, Typeface?>()
private val glyphBoundsCache = HashMap<String, TitleFontGlyphBounds?>()
private val opticalScaleCache = HashMap<String, Float>()
private val lineHeightFactorCache = HashMap<String, Float>()

/** O corte da fonte do app mais perto de [weight], como Typeface. */
private fun appTitleTypeface(context: Context, weight: Int): Typeface? {
    val cut = APP_TITLE_FONT_CUTS.keys.minByOrNull { kotlin.math.abs(it - weight) } ?: 800
    val resId = when (cut) {
        400 -> R.font.sf_pro_display_regular
        500 -> R.font.sf_pro_display_medium
        600 -> R.font.sf_pro_display_semibold
        700 -> R.font.sf_pro_display_bold
        else -> R.font.sf_pro_display_heavy
    }
    return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
}

/**
 * O Typeface de medição da mesma fonte que [albumTitleFont] desenha,
 * no mesmo peso e com o mesmo eixo variável: medir numa fonte e
 * desenhar noutra devolveria limites de outro desenho. Fonte que não
 * materializou ou importada removida caem na fonte do app, igual ao
 * desenho.
 */
private fun titleTypeface(
    context: Context,
    key: String?,
    weight: Int,
): Pair<Typeface?, Boolean> {
    val cacheKey = "$key:$weight"
    typefaceCache[cacheKey]?.let { return it to true }
    if (typefaceCache.size > 128) typefaceCache.clear()
    val legacy = legacyTitleFontWeight(key)
    val choice = if (key != null && legacy == null) albumTitleFontChoice(key) else null
    val imported = if (key != null && legacy == null && choice == null) {
        TitleFontStore.importedFont(key)
    } else {
        null
    }
    val file: File?
    val variable: Boolean
    val resolved: Int
    when {
        legacy != null -> {
            file = null
            variable = false
            resolved = weight
        }
        key == null -> {
            file = null
            variable = false
            resolved = weight
        }
        choice != null -> {
            file = TitleFontStore.bundledFile(key)
            variable = choice.variable
            resolved = weight.coerceIn(choice.weightMin, choice.weightMax)
        }
        imported != null -> {
            file = TitleFontStore.importedFile(key)
            variable = imported.variable
            resolved = if (imported.variable) {
                weight.coerceIn(imported.weightMin, imported.weightMax)
            } else {
                imported.defaultWeight
            }
        }
        else -> {
            file = null
            variable = false
            resolved = weight
        }
    }
    // A fonte do app é a medida de verdade quando ela é a escolha
    // (null/legado); quando ela é só o reserva de um arquivo que
    // faltou, a medida não entra no cache — remover e reimportar a
    // mesma fonte na mesma sessão tem de medir a fonte nova, não
    // herdar os limites da reserva.
    val appFontIsTheChoice = key == null || legacy != null
    val fromFile = if (file == null) {
        null
    } else if (variable) {
        runCatching {
            Typeface.Builder(file)
                .setFontVariationSettings("'wght' $resolved")
                .build()
        }.getOrNull() ?: runCatching { Typeface.createFromFile(file) }.getOrNull()
    } else {
        runCatching { Typeface.createFromFile(file) }.getOrNull()
    }
    val real = fromFile != null || appFontIsTheChoice
    val typeface = fromFile ?: appTitleTypeface(context, resolved)
    if (real && typeface != null) typefaceCache[cacheKey] = typeface
    return typeface to real
}

/**
 * Os limites visuais de [text] na fonte [key] no peso [weight], ou
 * null quando a fonte não mede (arquivo ilegível, glifo vazio) — quem
 * chama cai no tamanho nominal de sempre. Medido num corpo grande e
 * devolvido em frações do em, então vale para qualquer tamanho.
 */
internal fun albumTitleFontGlyphBounds(
    context: Context,
    key: String?,
    weight: Int,
    text: String,
): TitleFontGlyphBounds? {
    val cacheKey = "$key:$weight:$text"
    if (glyphBoundsCache.containsKey(cacheKey)) return glyphBoundsCache[cacheKey]
    if (glyphBoundsCache.size > 128) glyphBoundsCache.clear()
    val (typeface, real) = titleTypeface(context, key, weight)
    val bounds = if (typeface == null) {
        null
    } else {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = GLYPH_MEASURE_EM
        }
        val rect = Rect()
        paint.getTextBounds(text, 0, text.length, rect)
        if (rect.isEmpty) {
            null
        } else {
            TitleFontGlyphBounds(
                left = rect.left / GLYPH_MEASURE_EM,
                top = rect.top / GLYPH_MEASURE_EM,
                right = rect.right / GLYPH_MEASURE_EM,
                bottom = rect.bottom / GLYPH_MEASURE_EM,
            )
        }
    }
    if (real && bounds != null) glyphBoundsCache[cacheKey] = bounds
    return bounds
}

/** O corpo em que os glifos são medidos: grande, para a fração ser fina. */
private const val GLYPH_MEASURE_EM = 1000f

/**
 * A escala óptica da fonte [key] para o título: quanto o tamanho
 * nominal precisa andar para a fonte ler do mesmo tamanho que a fonte
 * do app lê. O tamanho percebido mora entre a altura da caixa alta e
 * a do x — manuscrita de x baixo lê pequena mesmo com caixa alta
 * normal — então a razão é a média geométrica das duas alturas
 * visuais, medida no peso padrão da família (o arrastador não muda a
 * escala, como não muda o tamanho medido). Os limites seguram os
 * extremos: fonte de glifo minúsculo no corpo cresce até 1,45×, e
 * nenhuma encolhe mais que 0,92× do tamanho que já tinha.
 */
internal fun albumTitleFontOpticalScale(context: Context, key: String?): Float {
    if (key == null || legacyTitleFontWeight(key) != null) return 1f
    val choice = albumTitleFontChoice(key)
    val imported = if (choice == null) TitleFontStore.importedFont(key) else null
    val weight = choice?.defaultWeight ?: imported?.defaultWeight ?: return 1f
    opticalScaleCache[key]?.let { return it }
    val cap = albumTitleFontGlyphBounds(context, key, weight, "H")?.height
    val xHeight = albumTitleFontGlyphBounds(context, key, weight, "x")?.height
    val refCap = albumTitleFontGlyphBounds(context, null, 800, "H")?.height
    val refX = albumTitleFontGlyphBounds(context, null, 800, "x")?.height
    if (
        cap == null || xHeight == null || refCap == null || refX == null ||
        cap <= 0f || xHeight <= 0f || refCap <= 0f || refX <= 0f
    ) {
        // Sem medida de verdade não cacheia: a fonte pode aparecer
        // depois (reimportada) e a escala tem de nascer dela.
        return 1f
    }
    val scale = sqrt((refCap * refX) / (cap * xHeight)).coerceIn(0.92f, 1.45f)
    if (opticalScaleCache.size > 128) opticalScaleCache.clear()
    opticalScaleCache[key] = scale
    return scale
}

/**
 * A altura de linha que a fonte [key] precisa, em fração do corpo:
 * ascendente + descendente das métricas dela, nunca menos que o ritmo
 * de sempre do título (36/28). Manuscrita tem rabinho fundo (g, y) e
 * ascendente alto; com a altura de linha fixa herdada do estilo, o
 * glifo saía da caixa de linha e o cartão do editor — camada escalada
 * e recortada — cortava o descendente, enquanto a página desenhava o
 * transbordo inteiro. Medido no peso padrão da família: o arrastador
 * não muda o ritmo, como não muda a escala óptica. Sem medida de
 * verdade, o ritmo de sempre.
 */
internal fun albumTitleFontLineHeightFactor(context: Context, key: String?): Float {
    val cacheKey = key ?: ""
    lineHeightFactorCache[cacheKey]?.let { return it }
    val choice = if (key != null) albumTitleFontChoice(key) else null
    val imported = if (key != null && choice == null) {
        TitleFontStore.importedFont(key)
    } else {
        null
    }
    val weight = choice?.defaultWeight ?: imported?.defaultWeight ?: 800
    val (typeface, real) = titleTypeface(context, key, weight)
    if (typeface == null || !real) return TITLE_LINE_HEIGHT_FLOOR
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = GLYPH_MEASURE_EM
    }
    val metrics = paint.fontMetrics
    // Métrica declarada e tinta de verdade, o maior dos dois: há
    // fonte cujo glifo desce além do descendente declarado, e há
    // métrica maior que qualquer teto razoável (Pacifico declara
    // 1,756em) — teto baixo aqui é descendente cortado de novo.
    val glyphHeight = albumTitleFontGlyphBounds(
        context, key, weight, "ÁgjypQ",
    )?.height?.plus(0.14f) ?: 0f
    // Folga de tinta sempre: métrica declarada de manuscrita
    // importada subestima o rabinho real, e caixa de linha justa
    // demais corta o descendente no cartão recortado.
    val factor = (maxOf(
        (metrics.descent - metrics.ascent) / GLYPH_MEASURE_EM,
        glyphHeight,
    ) + 0.08f).coerceIn(TITLE_LINE_HEIGHT_FLOOR, 2.1f)
    if (lineHeightFactorCache.size > 128) lineHeightFactorCache.clear()
    lineHeightFactorCache[cacheKey] = factor
    return factor
}

/** O ritmo de sempre do título: 36 de linha para 28 de corpo. */
private const val TITLE_LINE_HEIGHT_FLOOR = 36f / 28f
