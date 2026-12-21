/*
 * A cor da página de álbum na barra de baixo e no mini player.
 *
 * Na página de álbum, a pílula da barra de baixo e o mini player partem de uma
 * base por tema (o preto do vidro no escuro, o branco do fundo no claro),
 * recebem uma fração do tom da página por cima e ganham um fio de 1dp em volta.
 * Os cinco ícones e os cinco rótulos seguem o material do chrome: brancos no
 * escuro, escuros no claro (na página de tinta branca, a tinta escura do
 * tema). A aba selecionada usa o azul fixo; no claro o chrome é sempre a cor
 * da página lavada para perto de branco, e o azul lê em qualquer página (#274).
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.graphics.ColorUtils
import com.music.bitchord.ui.theme.ArtworkPalette


/**
 * O azul fixo da aba selecionada na barra. Não muda com a página nem com o
 * chrome; no claro quem se adapta é o chrome, sempre claro e lavado (#274).
 */
internal val SELECTED_TAB_BLUE = Color(0xFF0A84FF)

/**
 * #266/#274: piso de contraste do azul fixo da aba selecionada contra o chrome
 * claro. 3:1 é o mínimo do WCAG 2.2 (1.4.11) para componentes de interface.
 */
internal const val MIN_SELECTED_TAB_CONTRAST = 3.0f

/** Razão de contraste WCAG entre duas cores opacas (1..21). */
private fun contrastRatio(foreground: Color, background: Color): Float {
    val fg = foreground.luminance()
    val bg = background.luminance()
    return (maxOf(fg, bg) + 0.05f) / (minOf(fg, bg) + 0.05f)
}

/**
 * #274: quanto da cor do chrome se mistura com branco no tema claro.
 *
 * A receita da Apple para o chrome da página do álbum: a cor do álbum fica no
 * conteúdo; o chrome (barra, mini player e botões circulares do topo) é
 * sempre um material claro e lavado da mesma cor, nunca o tom médio saturado
 * da página. 0,75 de branco deixa o matiz e um resquício de croma da página
 * (luz HSL ~0,88 no tom médio) e o azul fixo da aba sempre legível. Abaixo de
 * 0,70 o croma da página ainda domina; 1,0 apagaria a cor.
 */
private const val PAGE_BAR_LIGHT_WASH = 0.75f

/**
 * #274: o chrome do tema claro, lavado para perto de branco.
 *
 * Sobe a luz no HSL em [PAGE_BAR_LIGHT_WASH] do que falta até o branco - que
 * é a mistura com branco conservando matiz e saturação. Se o azul fixo
 * [SELECTED_TAB_BLUE] ficar abaixo de 3:1 (o piso do #266, WCAG 1.4.11), sobe
 * só a luz o mínimo, com o mesmo matiz e saturação: o mesmo que misturar mais
 * branco. Ex.: #5690C0 -> mistura #D5E3EF (2,79:1) -> piso #E0EBF3 (3,01:1);
 * #EED09C -> #FBF3E6 (3,31:1); #F9D4CD -> #FDF4F3 (3,37:1).
 */
internal fun washedLightChrome(container: Color): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(container.toArgb(), hsl)
    val hue = hsl[0]
    val saturation = hsl[1]
    val baseLightness = hsl[2]
    fun at(lightness: Float): Color =
        Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness)))

    // #274: misturar com branco no HSL conserva matiz e saturação e sobe só
    // a luz. 0,75 de branco: o tom médio (L 0,545) vai a L 0,886.
    val washedLightness = baseLightness + PAGE_BAR_LIGHT_WASH * (1f - baseLightness)
    val washed = at(washedLightness)
    if (contrastRatio(SELECTED_TAB_BLUE, washed) >= MIN_SELECTED_TAB_CONTRAST) {
        return washed
    }

    // Abaixo de 3:1, sobe só a luz o mínimo, com o mesmo matiz e saturação -
    // o mesmo que misturar mais branco. Branco contra #0A84FF dá 3,65:1,
    // então o teto (1f) sempre passa.
    var low = washedLightness
    var high = 1f
    repeat(20) {
        val mid = (low + high) / 2f
        val passes = contrastRatio(SELECTED_TAB_BLUE, at(mid)) >= MIN_SELECTED_TAB_CONTRAST
        if (passes) high = mid else low = mid
    }
    var lightness = high
    var result = at(lightness)
    // O HSL volta em 8 bits; se o arredondamento deixar a razão em 2,99,
    // anda mais um passo para o claro até o valor medido passar de 3:1.
    while (contrastRatio(SELECTED_TAB_BLUE, result) < MIN_SELECTED_TAB_CONTRAST) {
        lightness = (lightness + 0.01f).coerceAtMost(1f)
        val next = at(lightness)
        if (next == result) break
        result = next
    }
    return result
}

/**
 * Quanto do tom da página entra na base da pílula: 0,70 no escuro (#190;
 * antes 0,55) e 0,55 no claro NEUTRO. No claro COLORIDO (#206) o degrau é o
 * [PAGE_BAR_LIGHT_LIFT] sobre o [ArtworkPalette.elevated], que é mais claro
 * que a página: o chrome sobe um degrau, como a barra do "Soap" da Apple
 * (#DEB9B1 -> #F9D4CC).
 *
 * A base é o próprio fundo da página ([ArtworkPalette.background]) nos dois
 * temas desde o #177; o tom é sempre o [ArtworkPalette.elevated]. No escuro
 * e no claro neutro ele já era o degrau de sempre (no neutro, um tom um pouco
 * mais escuro que o fundo). No claro colorido, desde o #206, a página tem
 * tinta escura e o elevated é a versão mais CLARA da mesma cor (L 0,915
 * contra L 0,815): o chrome sobe. A direção é decidida pela própria paleta
 * (elevated mais claro que background = sobe; senão, desce).
 *
 * Exemplos (print do #206, claro):
 *   rosa Soap    #DEB9B0 -> pílula #F9D4CD (ΔL +0,085, 1,31:1)
 *   marrom       #D8BBB6 -> pílula #F3D6D2 (1,31:1)
 *   azul         #A8C7DE -> pílula #C4E3F9 (1,32:1)
 *   roxo         #CFBCC9 -> pílula #EAD8E4 (1,32:1)
 *   claro neutro #F0F0F0 -> pílula #E3E3E3 (como hoje, não muda)
 *   escuro azul  #002A41 -> pílula #004264 (como no #190, não muda)
 */
private const val PAGE_BAR_SHARE_DARK = 0.70f
private const val PAGE_BAR_SHARE_LIGHT = 0.55f

/**
 * #206: no claro colorido a pílula sobe até o elevated (L 0,915 contra a
 * página L 0,815). 0,85 deixa o container em L ~0,90 — o mesmo degrau do
 * "Soap" da Apple. Abaixo de 0,70 o degrau some; 1,0 daria o próprio
 * elevated, claro demais para o fio de 10%.
 */
private const val PAGE_BAR_LIGHT_LIFT = 0.85f

/**
 * O fio em volta da pílula: branco a 14% no escuro, a cor do texto da página a
 * 20% no claro - numa pílula clara o fio branco sumiria e ela perderia a borda.
 * 20% no claro dá o mesmo contraste do escuro (~1,5:1): a 10% o fio sumia
 * (#223). A largura é 1dp nos dois, contra os 0,5dp do resto.
 *
 * Se preferir a barra sem fio nenhum no claro, é só pôr 0f no alfa claro.
 */
private const val PAGE_BAR_EDGE_ALPHA_DARK = 0.14f
private const val PAGE_BAR_EDGE_ALPHA_LIGHT = 0.20f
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
    /** O contêiner opaco do chrome: no escuro base + 70% do tom; no claro a mesma base lavada 75% para perto de branco, com o piso de 3:1 do azul fixo (#274). Entra com alfa conforme [paint]. */
    val container: Color,
    /** Título e glifos: no escuro branco; no claro a tinta escura do chrome (#274). */
    val title: Color,
    /** Artista, selo e o resto do texto secundário: no escuro branco a 70%; no claro a tinta secundária escura do chrome. */
    val secondary: Color,
    /** A aba selecionada: sempre o azul fixo [SELECTED_TAB_BLUE]. */
    val selectedTab: Color,
    /** As outras abas: no escuro brancas; no claro a tinta escura do chrome. */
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
    // #274: o material do chrome é escuro só no tema escuro. No claro ele é
    // sempre a página lavada para perto de branco, então a tinta do chrome é
    // escura mesmo na página de tinta branca (#231) - a cor do álbum fica no
    // conteúdo. Na página de tinta escura, a tinta continua sendo a dela.
    val whiteInk = dark
    val pageInkDark = palette.onBackground.luminance() < 0.5f
    val titleInk = if (pageInkDark) palette.onBackground else scheme.onBackground
    val secondaryInk = if (pageInkDark) palette.onBackgroundVariant else scheme.onSurfaceVariant

    // O tom que a pílula recebe é o "elevated" da paleta nos dois temas: no
    // escuro é o degrau acima do fundo; no claro neutro é um pouco mais
    // escuro que o fundo, como sempre foi; no claro colorido (#206) é mais
    // claro que a página (L 0,915 contra 0,815), então o chrome sobe um
    // degrau, como a barra do "Soap" da Apple. A página já anima a própria
    // paleta quando a capa é nova e corta quando já a leu; esta é a transição
    // que falta no segundo caso.
    val liftedLight = !dark && palette.elevated.luminance() > palette.background.luminance()
    val tone by animateColorAsState(
        targetValue = palette.elevated,
        animationSpec = colorSpec,
        label = "pageBarTone",
    )

    val paint = rememberPageBarPaint()

    val chrome = lerp(
        palette.background,
        tone,
        when {
            dark -> PAGE_BAR_SHARE_DARK
            liftedLight -> PAGE_BAR_LIGHT_LIFT
            else -> PAGE_BAR_SHARE_LIGHT
        },
    )
    // #274: no claro o chrome é sempre a cor da página lavada para perto de
    // branco (mistura 75% com branco e o piso de 3:1 do azul fixo). Barra,
    // mini player e botões circulares saem todos deste mesmo container. No
    // escuro, igual ao de hoje.
    val containerColor = if (dark) chrome else washedLightChrome(chrome)
    return PageBarColors(
        container = containerColor,
        // Texto: no escuro branco, como hoje; no claro a tinta escura do
        // chrome - a da página quando ela tem tinta escura, senão a do tema.
        title = if (whiteInk) {
            lerp(scheme.onBackground, white, presence)
        } else {
            lerp(scheme.onBackground, titleInk, presence)
        },
        // Secundário (artista, selo): no escuro branco a 70%; no claro o
        // onBackgroundVariant da página, ou o do tema na página de tinta branca.
        secondary = if (whiteInk) {
            lerp(scheme.onSurfaceVariant, white.copy(alpha = 0.70f), presence)
        } else {
            lerp(scheme.onSurfaceVariant, secondaryInk, presence)
        },
        selectedTab = SELECTED_TAB_BLUE,
        // Aba não selecionada: no escuro branca; no claro a tinta escura do
        // chrome - é o par do title.
        tab = if (whiteInk) {
            lerp(scheme.onSurfaceVariant, white, presence)
        } else {
            lerp(scheme.onSurfaceVariant, titleInk, presence)
        },
        // No claro o chrome é claro como a barra normal do tema, e a pílula da
        // aba é a do tema (primary a 14%); no escuro, o branco a 14% de hoje.
        indicator = if (whiteInk) {
            white.copy(alpha = 0.14f)
        } else {
            scheme.primary.copy(alpha = 0.14f)
        },
        edge = if (whiteInk) {
            lerp(GLASS_EDGE_COLOR, white.copy(alpha = PAGE_BAR_EDGE_ALPHA_DARK), presence)
        } else {
            lerp(
                GLASS_EDGE_COLOR,
                titleInk.copy(alpha = PAGE_BAR_EDGE_ALPHA_LIGHT),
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