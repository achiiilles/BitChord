/*
 * A cor da página de álbum na barra de baixo e no mini player.
 *
 * Na página de álbum, a pílula da barra de baixo e o mini player partem de uma
 * base por tema (o preto do vidro no escuro, o branco do fundo no claro),
 * recebem uma fração do tom da página por cima e ganham um fio de 1dp em volta.
 * Os cinco ícones e os cinco rótulos seguem o texto da página: brancos no
 * escuro, pretos no claro. A aba selecionada fica no azul fixo.
 *
 * Fora da página de álbum nada muda: as duas peças ficam com o vidro (ou o
 * frost, ou a cor cheia) e as cores do tema, como hoje.
 *
 * Como a cor entra depende do aparelho e do modo ligado (ver [PageBarPaint]):
 * no Android 11 e abaixo, ou com "reduzir desfoque dinâmico" ligado, a cor
 * fecha a pílula, alfa 1, como hoje; no 12+ só com o desfoque, o mesmo
 * contêiner entra com alfa 0,32 por cima do frost; e no 12+ com o vidro
 * líquido ligado não entra cor nenhuma. A volta ao normal acontece sozinha
 * quando a página fecha.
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
 * De onde a pílula parte, por tema.
 *
 * No escuro é o preto do vidro do app, em [Modifier.liquidGlass]; no claro é o
 * branco do próprio fundo do tema (Theme.kt, LightColors.background), que é o
 * piso do claro como o 121212 é o do escuro. A cor da página entra por cima,
 * então a base nunca aparece sozinha na página de álbum.
 */
private val PAGE_BAR_BASE_DARK = Color(0xFF121212)
private val PAGE_BAR_BASE_LIGHT = Color(0xFFFFFFFF)

/**
 * O azul da aba selecionada na barra: o mesmo em qualquer página e com
 * qualquer cor de capa.
 */
internal val SELECTED_TAB_BLUE = Color(0xFF0A84FF)

/**
 * Quanto do tom da página entra na base da pílula.
 *
 * A receita é a mesma nos dois temas - base + uma fração do tom - e a fração
 * também: 0,55 nos dois. Ficam dois números separados só para você poder mexer
 * num tema sem arrastar o outro.
 *
 * A fonte do tom é que muda, e pelo mesmo motivo já anotado para o escuro: lá o
 * fundo da página é quase preto e uma parcela dele quase não muda a pílula, então
 * entra o [ArtworkPalette.elevated], o degrau acima do fundo; no claro a base é
 * branca e quem carrega a matiz é o próprio [ArtworkPalette.background].
 *
 * Com 0,55 o resultado fica, em cores da paleta:
 *   escuro, capa roxa    página #19072E -> pílula #272132 (branco 15,6:1)
 *   claro,  capa roxa    página #9D82CC -> pílula #C9BAE3 (preto 11,6:1)
 *   claro,  capa neutra  página #F0F0F0 -> pílula #F7F7F7 (preto 19,6:1)
 * Na régua de 0 a 100 a pílula fica sempre um degrau acima da página: 18,6 ->
 * 26,2 no escuro, 66 -> 81,5 no claro.
 *
 * Degraus para ajustar no olho: 0,40 deixa a pílula mais clara e com menos tom;
 * 0,70 deixa mais escura e com mais tom. Abaixo de 0,30 a matiz quase some e a
 * barra vira cinza no claro; acima de 0,80 ela encosta no fundo e some contra
 * ele.
 */
private const val PAGE_BAR_SHARE_DARK = 0.55f
private const val PAGE_BAR_SHARE_LIGHT = 0.55f

/**
 * O fio em volta da pílula: branco a 14% no escuro, a cor do texto da página a
 * 10% no claro - numa pílula clara o fio branco sumiria e ela perderia a borda.
 * A largura é 1dp nos dois, contra os 0,5dp do resto.
 *
 * Se preferir a barra sem fio nenhum no claro, é só pôr 0f no alfa claro.
 */
private const val PAGE_BAR_EDGE_ALPHA_DARK = 0.14f
private const val PAGE_BAR_EDGE_ALPHA_LIGHT = 0.10f
private val PAGE_BAR_EDGE_WIDTH = 1.dp

/** Quanto tempo a pílula leva para ir de um álbum a outro, e para voltar. */
private const val PAGE_BAR_FADE_MS = 300

/**
 * Como a cor da página entra na pílula da barra de baixo e do mini player:
 * uma decisão só, pela capacidade do aparelho e pelo modo ligado.
 */
enum class PageBarPaint {
    /** Android 11 e abaixo (ou "reduzir desfoque dinâmico"): cor fechada, como hoje. */
    Solid,
    /** Android 12+ sem vidro líquido: o desfoque (Haze) com o contêiner em alfa reduzido por cima. */
    BlurTint,
    /** Android 12+ com vidro líquido ligado: só o vidro, sem cor da página. */
    LiquidGlass,
}

/**
 * Quanto do contêiner entra sobre o desfoque no [PageBarPaint.BlurTint]:
 * o mesmo número para a barra, o mini player, os círculos do topo e o painel
 * dos menus da página do álbum (#136).
 *
 * 0,32: o contêiner continua mandando no tom (base + 55% do tom da página),
 * e 68% do fundo desfocado passam através da pílula. Em 0,60 o desfoque quase
 * sumia; acima de 0,40 o fundo já briga com o texto.
 */
internal const val PAGE_BAR_BLUR_TINT_ALPHA = 0.32f

/**
 * As cores da barra e do mini player, já animadas: o que as duas desenham.
 *
 * [presence] é 0 fora da página de álbum e 1 nela — é ele que dissolve o fio e
 * as tintas de volta para as do tema, e que dá a opacidade do preenchimento.
 */
@Immutable
data class PageBarColors(
    /** O contêiner opaco da página: base + 55% do tom. Entra com alfa conforme [paint]. */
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
    /** Como o contêiner entra: pela capacidade do aparelho e pelo modo ligado. */
    val paint: PageBarPaint = PageBarPaint.Solid,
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
    // O tema em que a página está aberta. Vem do esquema do Material, que o app
    // troca inteiro em BitChordTheme - é o mesmo sinal que
    // rememberArtworkPalette usa para escolher a paleta da página
    // (ArtworkPalette.kt, parâmetro `dark`). Ver a parte C.
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val white = Color.White

    // O tom que a pílula recebe, por tema: no escuro o "elevated" da paleta, o
    // degrau acima do fundo da página; no claro o fundo da página, que sobre
    // uma base branca é quem carrega a matiz. A página já anima a própria
    // paleta quando a capa é nova e corta quando já a leu; esta é a transição
    // que falta no segundo caso.
    val tone by animateColorAsState(
        targetValue = if (dark) palette.elevated else palette.background,
        animationSpec = colorSpec,
        label = "pageBarTone",
    )

    val paint = rememberPageBarPaint()

    return PageBarColors(
        container = lerp(
            if (dark) PAGE_BAR_BASE_DARK else PAGE_BAR_BASE_LIGHT,
            tone,
            if (dark) PAGE_BAR_SHARE_DARK else PAGE_BAR_SHARE_LIGHT,
        ),
        // Texto: no escuro branco, como hoje; no claro a cor do texto da
        // página, que é a que a tracklist já usa.
        title = if (dark) {
            lerp(scheme.onBackground, white, presence)
        } else {
            lerp(scheme.onBackground, palette.onBackground, presence)
        },
        // Secundário (artista, selo): no escuro branco a 70%; no claro o
        // onBackgroundVariant, o mesmo par da tracklist.
        secondary = if (dark) {
            lerp(scheme.onSurfaceVariant, white.copy(alpha = 0.70f), presence)
        } else {
            lerp(scheme.onSurfaceVariant, palette.onBackgroundVariant, presence)
        },
        selectedTab = SELECTED_TAB_BLUE,
        // Aba não selecionada: no escuro branca; no claro a cor do texto da
        // página - é o par do title, como hoje o branco é.
        tab = if (dark) {
            lerp(scheme.onSurfaceVariant, white, presence)
        } else {
            lerp(scheme.onSurfaceVariant, palette.onBackground, presence)
        },
        indicator = lerp(
            scheme.primary.copy(alpha = 0.14f),
            white.copy(alpha = 0.14f),
            presence,
        ),
        edge = if (dark) {
            lerp(GLASS_EDGE_COLOR, white.copy(alpha = PAGE_BAR_EDGE_ALPHA_DARK), presence)
        } else {
            lerp(
                GLASS_EDGE_COLOR,
                palette.onBackground.copy(alpha = PAGE_BAR_EDGE_ALPHA_LIGHT),
                presence,
            )
        },
        edgeWidth = lerpDp(GLASS_EDGE_WIDTH, PAGE_BAR_EDGE_WIDTH, presence),
        presence = presence,
        paint = paint,
    )
}

/**
 * A decisão única de como a cor da página entra na pílula, pela capacidade do
 * aparelho e pelo modo ligado:
 *
 * - Android 11 e abaixo não têm RenderEffect: o mesmo corte de
 *   [isGlassSupported] (API 31, LiquidGlass.kt:60) que o vidro líquido usa, e
 *   abaixo dele o Haze não borra. A pílula fica com a cor fechada de hoje.
 * - Android 12+ com "reduzir desfoque dinâmico": não há desfoque para mostrar
 *   (a base vira uma cor sólida), então também fica a cor fechada, como hoje.
 * - Android 12+ com o vidro líquido ligado: quem desenha é a [GlassNavBar],
 *   com o vidro puro do app; nenhuma cor entra por cima.
 * - Android 12+ com o vidro líquido desligado: o Haze borra o fundo, e o
 *   contêiner entra por cima com alfa reduzido ([PAGE_BAR_BLUR_TINT_ALPHA]).
 */
@Composable
fun rememberPageBarPaint(): PageBarPaint {
    val glassOn = LocalLiquidGlassEnabled.current
    val reduceBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    return when {
        !isGlassSupported() -> PageBarPaint.Solid
        reduceBlur -> PageBarPaint.Solid
        glassOn -> PageBarPaint.LiquidGlass
        else -> PageBarPaint.BlurTint
    }
}

/**
 * A superfície que a barra e o mini player dividem: o recorte na pílula, o
 * material que cada uma já montava (vem em [behind]), a cor da página por cima
 * e o fio em volta.
 *
 * O shape entra uma vez por peça porque cada uma tem a altura e o raio dela
 * (percent = 50, largura própria); o preenchimento e o fio, que são os mesmos
 * nas duas, moram só aqui.
 *
 * [paint] diz como o contêiner entra por cima de [behind]: [PageBarPaint.Solid]
 * é o desenho de sempre (alfa 1, fio de 1dp), [PageBarPaint.BlurTint] usa o
 * mesmo contêiner com [PAGE_BAR_BLUR_TINT_ALPHA] multiplicado pela presença, e
 * [PageBarPaint.LiquidGlass] não desenha nem contêiner nem fio da página — o
 * vidro já tem o seu. Null é [PageBarPaint.Solid], então quem não passa nada
 * (a barra da seleção da tracklist, em AlbumTrackSelection.kt) continua
 * idêntico.
 */
internal fun Modifier.pageBarSurface(
    shape: RoundedCornerShape,
    colors: PageBarColors?,
    behind: Modifier,
    paint: PageBarPaint? = null,
): Modifier {
    val mode = paint ?: PageBarPaint.Solid
    val shown = colors?.takeIf { it.presence > 0f }
    val fillAlpha = when {
        shown == null -> 0f
        mode == PageBarPaint.Solid -> shown.presence
        mode == PageBarPaint.BlurTint -> shown.presence * PAGE_BAR_BLUR_TINT_ALPHA
        else -> 0f
    }
    return clip(shape)
        .then(behind)
        .then(
            if (shown != null && fillAlpha > 0f) {
                Modifier.background(shown.container.copy(alpha = fillAlpha))
            } else {
                Modifier
            },
        )
        .then(
            if (shown != null && mode == PageBarPaint.LiquidGlass) {
                Modifier
            } else {
                Modifier.border(
                    colors?.edgeWidth ?: GLASS_EDGE_WIDTH,
                    colors?.edge ?: GLASS_EDGE_COLOR,
                    shape,
                )
            },
        )
}