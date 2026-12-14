/*
 * A cor da página de álbum na barra de baixo e no mini player.
 *
 * Na página de álbum, a pílula da barra de baixo e o mini player ficam no
 * preto do vidro com um tom da cor da página por cima, e ganham um fio claro
 * de 1dp em volta. Os cinco ícones e os cinco rótulos continuam brancos; a aba
 * selecionada fica no azul fixo.
 *
 * Fora da página de álbum nada muda: as duas peças ficam com o vidro (ou o
 * frost, ou a cor cheia) e as cores do tema, como hoje. Na página, a superfície
 * escurece e ganha um tom da cor de fundo dela, com um fio claro de 1dp em
 * volta; os ícones e rótulos continuam brancos e a aba selecionada fica no
 * azul fixo.
 *
 * A cor entra por cima do material em vez de o substituir: no fim da transição
 * a pílula é um quase-preto com o tom da página e o vidro não aparece; no meio,
 * é o vidro tingido. O mesmo desenho serve ao vidro, ao frost e à cor cheia, e a
 * volta ao normal acontece sozinha quando a página fecha.
 */
package com.music.bitchord.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.theme.ArtworkPalette

/**
 * O preto de onde a pílula parte — o mesmo tom do vidro do app, em
 * [Modifier.liquidGlass]. A cor da página entra por cima dele, então ele nunca
 * aparece sozinho na página de álbum.
 */
private val PAGE_BAR_BASE = Color(0xFF121212)

/**
 * O azul da aba selecionada na barra: o mesmo em qualquer página e com
 * qualquer cor de capa.
 */
internal val SELECTED_TAB_BLUE = Color(0xFF0A84FF)

/**
 * Quanto do tom da página entra no preto da pílula.
 *
 * A fonte é [ArtworkPalette.elevated], o degrau acima do fundo da página: no
 * escuro ele já é um quase-preto com matiz, e pouco mais da metade dele deixa a
 * pílula num tom logo acima da página. No claro a mesma cor é pálida, então
 * entra bem menos, e a pílula continua escura, que é como ela fica na
 * referência nos dois temas.
 *
 * O fundo da página (background) não serve de fonte no escuro: ele é quase
 * preto, e uma parcela dele quase não muda a pílula.
 */
private const val PAGE_BAR_SHARE_DARK = 0.55f
private const val PAGE_BAR_SHARE_LIGHT = 0.22f

/** O fio em volta da pílula na página: claro e de 1dp, contra os 0,5dp do resto. */
private const val PAGE_BAR_EDGE_ALPHA = 0.14f
private val PAGE_BAR_EDGE_WIDTH = 1.dp

/** Quanto tempo a pílula leva para ir de um álbum a outro, e para voltar. */
private const val PAGE_BAR_FADE_MS = 300

/**
 * As cores da barra e do mini player, já animadas: o que as duas desenham.
 *
 * [presence] é 0 fora da página de álbum e 1 nela — é ele que dissolve o fio e
 * as tintas de volta para as do tema, e que dá a opacidade do preenchimento.
 */
@Immutable
data class PageBarColors(
    /** O preto com o tom da página, opaco. Desenhado com [presence] de alfa. */
    val container: Color,
    /** Título e glifos: a cor do texto do tema, branca na página. */
    val title: Color,
    /** Artista, selo e o resto do texto secundário: branco a 70% na página. */
    val secondary: Color,
    /** A aba selecionada: o azul fixo da barra, em qualquer página. */
    val selectedTab: Color,
    /** As outras abas: onSurfaceVariant do tema, branco na página. */
    val tab: Color,
    /** A pílula atrás da aba selecionada. */
    val indicator: Color,
    /** O fio em volta. */
    val edge: Color,
    val edgeWidth: Dp,
    val presence: Float,
)

/**
 * As cores de um estado a partir da paleta da página aberta.
 *
 * [active] é a página de álbum: as cores da paleta entram com 1, e com 0 elas
 * voltam exatamente às do tema de hoje. A paleta é sempre a corrente — fora da
 * página ela é a do tema, então a saída atravessa as cores do tema.
 */
@Composable
fun rememberPageBarColors(
    palette: ArtworkPalette,
    active: Boolean,
): PageBarColors {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val floatSpec: AnimationSpec<Float> =
        if (reduceAnimation) snap() else tween(PAGE_BAR_FADE_MS)
    val colorSpec: AnimationSpec<Color> =
        if (reduceAnimation) snap() else tween(PAGE_BAR_FADE_MS)

    val presence by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = floatSpec,
        label = "pageBarPresence",
    )
    // O tom que a pílula recebe: o "elevated" da paleta, que é a cor de um
    // degrau acima do fundo da página e carrega a matiz da capa. A página já
    // anima a própria paleta quando a capa é nova e corta quando já a leu; esta
    // é a transição que falta no segundo caso.
    val tone by animateColorAsState(
        targetValue = palette.elevated,
        animationSpec = colorSpec,
        label = "pageBarTone",
    )

    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val share = if (dark) PAGE_BAR_SHARE_DARK else PAGE_BAR_SHARE_LIGHT
    val white = Color.White

    return PageBarColors(
        container = lerp(PAGE_BAR_BASE, tone, share),
        title = lerp(scheme.onBackground, white, presence),
        secondary = lerp(scheme.onSurfaceVariant, white.copy(alpha = 0.70f), presence),
        selectedTab = SELECTED_TAB_BLUE,
        tab = lerp(scheme.onSurfaceVariant, white, presence),
        indicator = lerp(
            scheme.primary.copy(alpha = 0.14f),
            white.copy(alpha = 0.14f),
            presence,
        ),
        edge = lerp(GLASS_EDGE_COLOR, white.copy(alpha = PAGE_BAR_EDGE_ALPHA), presence),
        edgeWidth = lerpDp(GLASS_EDGE_WIDTH, PAGE_BAR_EDGE_WIDTH, presence),
        presence = presence,
    )
}

/**
 * A superfície que a barra e o mini player dividem: o recorte na pílula, o
 * material que cada uma já montava (vem em [behind]), a cor da página por cima
 * e o fio em volta.
 *
 * O shape entra uma vez por peça porque cada uma tem a altura e o raio dela
 * (percent = 50, largura própria); o preenchimento e o fio, que são os mesmos
 * nas duas, moram só aqui.
 */
internal fun Modifier.pageBarSurface(
    shape: RoundedCornerShape,
    colors: PageBarColors?,
    behind: Modifier,
): Modifier = clip(shape)
    .then(behind)
    .then(
        if (colors == null || colors.presence <= 0f) {
            Modifier
        } else {
            Modifier.background(colors.container.copy(alpha = colors.presence))
        },
    )
    .border(
        colors?.edgeWidth ?: GLASS_EDGE_WIDTH,
        colors?.edge ?: GLASS_EDGE_COLOR,
        shape,
    )
