package com.music.bitchord.ui.components

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.theme.ArtworkPalette
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState

/**
 * O chrome compartilhado dos editores (álbum e tags da faixa): o toque sem
 * ripple, o véu de legibilidade atrás dos controles flutuantes e as pílulas
 * Cancelar/Pronto. Nasceu no editor do álbum e mora aqui para os dois
 * editores desenharem exatamente o mesmo topo.
 */

/** O mesmo alpha que a página usa num controle que não pode ser tocado. */
internal const val EDITOR_INERT_ALPHA = 0.38f

/**
 * A altura de um campo cápsula de uma linha e das linhas-ação da mesma
 * família, nos dois editores: 44dp, a linha de formulário do iOS — os
 * 47dp de antes ainda liam grossos dentro do painel. É altura mínima,
 * nunca fixa: fonte grande do sistema faz o campo crescer sem cortar o
 * texto, e o alvo de toque fica nos 44dp do HIG.
 */
internal val EDITOR_CAPSULE_HEIGHT = 44.dp

/** O respiro lateral do texto dentro da cápsula, proporcional à altura. */
internal val EDITOR_CAPSULE_PAD_H = 16.dp

/**
 * O toque dos botões do editor: sem ripple do Material, encolhendo para
 * 0,94 com a mola curta enquanto o dedo está nele, e o toque leve do app
 * (Select nos seletores/abas, Tap no Cancel/Done). Vai primeiro na cadeia
 * de modificadores, para a escala pegar o fundo e o fio junto.
 */
@Composable
internal fun Modifier.editorPress(
    enabled: Boolean,
    haptic: Haptic,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier {
    val haptics = rememberHaptics()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "editorPress",
    )
    // Reduzir animação tira a escala, não o retorno do toque: o
    // highlight de alfa fica, seco, como o iOS faz.
    val highlightAlpha = if (pressed && enabled && reduceMotion) 0.72f else 1f
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = highlightAlpha
            compositingStrategy =
                androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
            clip = false
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
        ) {
            haptics.play(haptic)
            onClick()
        }
}

/**
 * O véu de legibilidade atrás dos controles flutuantes — o scroll edge do
 * iOS 26: a tracklist do cartão deixa de brigar com círculos, hex e abas
 * porque, atrás deles, o conteúdo dissolve na cor do ambiente.
 *
 * Android 12+ (o mesmo corte de [PageBarPaint]: sem desfoque reduzido) borra
 * o cartão atrás com o material de vidro da página, progressivo — nada no
 * começo da faixa, inteiro junto aos controles — e o degradê entra por cima
 * mais leve, só para assentar a tinta dos rótulos. A fonte do borrão é o
 * próprio cartão ([hazeState] é o estado registrado nele, dentro do
 * Dialog), nunca a página em tela cheia atrás do Dialog: amostrar ela
 * desenhava um fantasma desalinhado do cartão encolhido. Android 11 e
 * abaixo (ou desfoque reduzido) não têm o borrão: aí o degradê carrega sozinho, de
 * transparente até quase a cor cheia, acompanhando a cor de CORES e o álbum
 * claro/escuro porque [color] é a cor viva da página/ambiente. A curva
 * gasta o trecho de dissolução ([fadeFraction] da faixa) chegando a pouco
 * mais da metade da cor onde os controles começam e fecha o resto até o
 * fim da faixa: o começo some sem borda e o rótulo, que mora no meio da
 * faixa, já está sobre cor assentada — sem laje dura.
 *
 * A curva assenta quase inteira já onde os controles começam (a leitura
 * "Fraunces · Serifada · 205" mora bem aí): antes ela chegava a pouco
 * mais da metade nesse ponto e o texto do cartão atrás brigava com os
 * escritos, praticamente ilegível no sólido. Quem suaviza a entrada é
 * a altura da faixa de dissolução, não a fraqueza da cor assentada.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun EditorEdgeVeil(
    /** A cor em que o conteúdo dissolve: a da página embaixo, a do ambiente em cima. */
    color: Color,
    /** A fonte de borrão: o cartão do editor, não a página atrás do Dialog. */
    hazeState: HazeState?,
    /** Desfoque atrás no Android 12+ sem reduzir desfoque. Senão só o degradê. */
    blur: Boolean,
    /** true dissolve de cima para baixo. false dissolve de baixo para cima. */
    fromTop: Boolean,
    /** Fração da faixa que é só dissolução antes de os controles começarem. */
    fadeFraction: Float = 0.3f,
    /**
     * Quanto a cor já assentou onde os controles começam. Embaixo é
     * quase inteira (0,92): é onde moram leitura da fonte, hex e
     * rótulos. Em cima fica o valor antigo, mais leve: o véu do topo
     * das tags lava o começo do formulário em repouso, e assentado
     * ele viraria uma faixa de cor sobre a capa.
     */
    settledFraction: Float = 0.55f,
    /** Teto do degradê no sólido e no desfoque, na mesma régua. */
    maxAlphaSolid: Float = 0.96f,
    maxAlphaBlur: Float = 0.62f,
    /** Lido dentro do graphicsLayer: o véu acompanha animações sem recompor. */
    alpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    // A promessa mora no componente, não no chamador: reduzir desfoque
    // derruba o borrão mesmo se quem chama passar blur = true.
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val effectiveBlur = blur && !reduceDynamicBlur
    val maxAlpha = if (effectiveBlur) maxAlphaBlur else maxAlphaSolid
    val brush = remember(color, fromTop, maxAlpha, fadeFraction, settledFraction) {
        val fade = fadeFraction.coerceIn(0.05f, 0.9f)
        Brush.verticalGradient(
            colorStops = Array(25) { i ->
                val t = i / 24f
                // Distância até a borda dos controles: 0 onde a faixa
                // começa dissolvendo e 1 no fim dela.
                val run = if (fromTop) 1f - t else t
                val settled = if (run < fade) {
                    settledFraction * EaseInOut.transform(run / fade)
                } else {
                    settledFraction + (1f - settledFraction) *
                        EaseInOut.transform((run - fade) / (1f - fade))
                }
                t to color.copy(alpha = settled * maxAlpha)
            },
        )
    }
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha().coerceIn(0f, 1f) }
            .then(
                if (effectiveBlur && hazeState != null) {
                    Modifier.optimizedHazeEffect(
                        state = hazeState,
                        style = pageGlassFrost(color),
                    ) {
                        progressive = HazeProgressive.verticalGradient(
                            easing = EaseInOut,
                            startIntensity = if (fromTop) 1f else 0f,
                            endIntensity = if (fromTop) 0f else 1f,
                        )
                    }
                } else {
                    Modifier
                },
            )
            .background(brush),
    )
}

/**
 * O material de toda superfície flutuante do editor (círculos, abas,
 * painel, chip, pílulas, trilho do slider, Cancelar/Pronto), na régua
 * única do app ([rememberPageBarPaint]):
 * - Solid (Android 11 e abaixo, ou reduzir desfoque): [solidColor]
 *   fechado, tingido pela página, com o fio.
 * - BlurTint (12+ sem vidro): frost do cartão ([hazeState], registrado
 *   dentro do Dialog) tingido por [tintColor], o mesmo tom a
 *   [PAGE_BAR_BLUR_TINT_ALPHA] por cima e o fio — o par do alerta e da
 *   barra, não o cinza do tema. Fora da área do cartão o frost cai no
 *   fallback tingido do estilo.
 * - LiquidGlass (12+ com vidro): o vidro da casa, que dentro do editor
 *   amostra o backdrop do próprio editor (o cartão; fora dele, como
 *   Cancelar/Pronto acima do cartão, a amostragem é transparente) com
 *   o tint de superfície do contêiner no lugar do tint do tema — é ele
 *   que garante a tinta da página legível em qualquer desencontro
 *   tema/álbum.
 * [overlay] é o reforço de estado nos modos translúcidos (aba
 * selecionada, painel assentado): no Solid quem carrega o estado é o
 * próprio [solidColor] (a aba já anima o contêiner), e somar o reforço
 * por cima dobrava a seleção justamente no modo sólido.
 */
@Composable
internal fun Modifier.editorMaterial(
    shape: CornerBasedShape,
    solidColor: Color,
    edgeColor: Color,
    edgeWidth: Dp,
    hazeState: HazeState?,
    tintColor: Color = solidColor,
    overlay: Color = Color.Transparent,
): Modifier {
    val paint = rememberPageBarPaint()
    return when (paint) {
        PageBarPaint.Solid -> this
            .clip(shape)
            .background(solidColor)
            .border(edgeWidth, edgeColor, shape)
        PageBarPaint.BlurTint -> this
            .clip(shape)
            .then(
                if (hazeState != null) {
                    Modifier.optimizedHazeEffect(
                        state = hazeState,
                        style = pageGlassFrost(tintColor),
                    )
                } else {
                    Modifier
                },
            )
            // Sem fonte de borrão, o tom translúcido sozinho lia
            // lavado: cai para o sólido, como o painel do alerta.
            .background(
                if (hazeState != null) {
                    tintColor.copy(alpha = PAGE_BAR_BLUR_TINT_ALPHA)
                } else {
                    solidColor
                },
            )
            .background(overlay)
            .border(edgeWidth, edgeColor, shape)
        PageBarPaint.LiquidGlass -> this
            .liquidGlass(
                shape = shape,
                surfaceTint = tintColor.copy(alpha = EDITOR_GLASS_TINT_ALPHA),
            )
            .background(overlay, shape)
            .clip(shape)
            // O fio comum o rim do vidro já faz; o anel de seleção
            // (2dp) continua, senão o selecionado sumia no vidro.
            .then(
                if (edgeWidth > 1.dp) {
                    Modifier.border(edgeWidth, edgeColor, shape)
                } else {
                    Modifier
                },
            )
    }
}

/** O tint do vidro no editor: o contêiner a 40%, a opacidade do vidro da casa. */
private const val EDITOR_GLASS_TINT_ALPHA = 0.4f

/**
 * Cancelar/Pronto do topo do editor: pílulas com o MESMO material dos
 * círculos do topo da página do álbum (voltar/check) — cor derivada do fundo
 * da página, desfoque por padrão e vidro líquido quando o efeito está
 * ligado, na régua por versão do Android do [ArtworkTopBarSurface]
 * (Solid no 11 e abaixo, BlurTint/LiquidGlass no 12+). Só a forma muda:
 * pílula com texto em vez de círculo com glifo. Sobre o fundo tingido o
 * tom continua sendo o da página (container da paleta), não cinza novo.
 */
@Composable
internal fun EditorTopButton(
    text: String,
    palette: ArtworkPalette,
    hazeState: HazeState?,
    emphasised: Boolean,
    /** A ação primária (Pronto) em SemiBold; Cancelar fica regular. */
    primary: Boolean,
    enabled: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
) {
    val pageBar = rememberPageBarColors(palette = palette, active = true)
    // A tinta é a da página nos três modos: dentro do editor o vidro
    // amostra o ambiente tingido e o cartão, não o tema — tinta de tema
    // punha branco sobre vidro claro em álbum claro de tema escuro.
    val ink = if (emphasised) pageBar.title else pageBar.secondary
    val shape = RoundedCornerShape(999.dp)
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val dimAlpha by animateFloatAsState(
        targetValue = if (dimmed) EDITOR_INERT_ALPHA else 1f,
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "editorTopButtonDim",
    )
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .graphicsLayer { alpha = dimAlpha }
            .editorPress(
                enabled = enabled,
                haptic = Haptic.Tap,
                onClick = {
                    // Cancelar/Pronto encerram a digitação: o teclado
                    // desce antes da ação, para a folha de descartar
                    // (ou a página) nunca nascer atrás do IME.
                    focusManager.clearFocus()
                    keyboard?.hide()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .editorMaterial(
                    shape = shape,
                    solidColor = pageBar.container,
                    edgeColor = pageBar.edge,
                    edgeWidth = pageBar.edgeWidth,
                    hazeState = hazeState,
                ),
        )
        // Uma linha inteira sempre: em idioma comprido com fonte do
        // sistema maior (Abbrechen/Speichern a 1,3x) a letra encolhe
        // até 12sp dentro do teto da pílula em vez de cortar ou de as
        // duas pílulas se encostarem no meio.
        BasicText(
            text = text,
            style = TextStyle(
                color = ink,
                fontWeight = if (primary) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Normal
                },
                fontSize = 15.sp,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 13.sp,
                maxFontSize = 15.sp,
                stepSize = 0.5.sp,
            ),
            modifier = Modifier
                .widthIn(max = 140.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp),
        )
    }
}


/**
 * O transbordo de um campo cápsula de uma linha: a largura do texto
 * inteiro (do onTextLayout, que numa linha só mede sem o teto do campo)
 * contra a largura visível de dentro da cápsula. Só com os dois números
 * dá para saber se há texto escondido atrás de cada ponta — sem isso a
 * dissolução comeria a primeira letra de um texto curto.
 */
internal class CapsuleTextOverflow {
    var textWidthPx by mutableIntStateOf(0)
    var innerWidthPx by mutableIntStateOf(0)

    val overflows: Boolean
        get() = innerWidthPx > 0 && textWidthPx > innerWidthPx + 2
}

@Composable
internal fun rememberCapsuleTextOverflow(): CapsuleTextOverflow =
    remember { CapsuleTextOverflow() }

/** Registra a largura visível de dentro da cápsula (a caixa do decorationBox). */
internal fun Modifier.capsuleTextInnerWidth(overflow: CapsuleTextOverflow): Modifier =
    onSizeChanged { overflow.innerWidthPx = it.width }

/**
 * A dissolução das pontas do texto dentro da cápsula: quando o texto é
 * maior que o campo, o que some atrás da curva dissolve em vez de ser
 * cortado em linha reta encostando na ponta. É máscara (DstIn) sobre o
 * desenho do próprio texto, então vale igual no sólido, no desfoque e
 * no vidro — nenhuma cor de fundo é pintada por cima.
 *
 * Quem chama decide os lados pelo cursor: a ponta onde o cursor está
 * nunca dissolve (cursor e alça de seleção não somem atrás do fade), só
 * a ponta que esconde texto. Entrada e saída em 160ms; reduzir animação
 * troca seco. Em RTL, começo e fim trocam de lado físico.
 */
@Composable
internal fun Modifier.capsuleTextEdgeFade(
    startFade: Boolean,
    endFade: Boolean,
    /** Quanto o texto passa do campo: a dissolução não passa disso (+ respiro). */
    overflowPx: Int = Int.MAX_VALUE,
): Modifier {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val startAmount by animateFloatAsState(
        targetValue = if (startFade) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 160),
        label = "capsuleFadeStart",
    )
    val endAmount by animateFloatAsState(
        targetValue = if (endFade) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 160),
        label = "capsuleFadeEnd",
    )
    val leftAmount = if (rtl) endAmount else startAmount
    val rightAmount = if (rtl) startAmount else endAmount
    if (leftAmount <= 0f && rightAmount <= 0f) return this
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val w = size.width
            if (w <= 0f) return@drawWithContent
            // A dissolução mora no respiro da cápsula e um pouco além:
            // 22dp, sem passar de um terço de cada lado em campo estreito.
            val fadePx = minOf(
                22.dp.toPx(),
                maxOf(overflowPx.toFloat(), 8.dp.toPx()),
                w / 3f,
            )
            val f = fadePx / w
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.White.copy(alpha = 1f - leftAmount),
                    f to Color.White,
                    1f - f to Color.White,
                    1f to Color.White.copy(alpha = 1f - rightAmount),
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}
