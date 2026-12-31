package com.music.bitchord.ui.screens

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.music.bitchord.R
import com.music.bitchord.data.metadata.ImportedTitleFont
import com.music.bitchord.data.metadata.TitleFontStore
import java.io.File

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
    /** Tamanho óptico do "Aa": script/gótica/pixel leem menor ou maior. */
    val sampleSizeSp: Float = 20f,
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
        id = "caveat",
        label = "Caveat",
        styleRes = R.string.album_editor_font_style_script,
        weightMin = 400,
        weightMax = 700,
        defaultWeight = 700,
        sampleWeight = 700,
        sampleSizeSp = 24f,
    ),
    AlbumTitleFontChoice(
        id = "jetbrains-mono",
        label = "Mono",
        styleRes = R.string.album_editor_font_style_mono,
        weightMin = 100,
        weightMax = 800,
        defaultWeight = 700,
        sampleWeight = 600,
        sampleSizeSp = 19f,
    ),
    AlbumTitleFontChoice(
        id = "bodoni-moda",
        label = "Bodoni",
        styleRes = R.string.album_editor_font_style_fashion,
        weightMin = 400,
        weightMax = 900,
        defaultWeight = 700,
        sampleWeight = 700,
        sampleSizeSp = 21f,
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
        id = "orbitron",
        label = "Orbitron",
        styleRes = R.string.album_editor_font_style_scifi,
        weightMin = 400,
        weightMax = 900,
        defaultWeight = 700,
        sampleWeight = 700,
        sampleSizeSp = 18f,
    ),
    AlbumTitleFontChoice(
        id = "unbounded",
        label = "Unbounded",
        styleRes = R.string.album_editor_font_style_wide,
        weightMin = 200,
        weightMax = 900,
        defaultWeight = 600,
        sampleWeight = 600,
        sampleSizeSp = 15f,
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
        sampleSizeSp = 19f,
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
        sampleSizeSp = 22f,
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
        sampleSizeSp = 16f,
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
