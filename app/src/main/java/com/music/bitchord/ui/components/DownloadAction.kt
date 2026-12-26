package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.R
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.delay

/** Os estados de um download, iguais em toda superfície que desenha um. */
internal const val DOWNLOAD_STATE_LOADING = "loading"
internal const val DOWNLOAD_STATE_DOWNLOAD = "download"
internal const val DOWNLOAD_STATE_PROGRESS = "progress"
internal const val DOWNLOAD_STATE_DOWNLOADED = "downloaded"

/**
 * O álbum terminou a fila com ao menos uma faixa que falhou. Não é estado
 * guardado: quem o calcula é a página, a partir de Downloads.active; aqui é
 * só o glifo (o mesmo exclamationmark.circle do erro) e o toque que re-tenta.
 */
internal const val DOWNLOAD_STATE_ERROR = "error"

/**
 * Nunca um estado do dado, só do glifo: o que um toque num download concluído
 * arma. Separado dos quatro acima para nada que leia o estado confundir a
 * lixeira armada com um estado real.
 */
internal const val DOWNLOAD_STATE_REMOVE = "remove"

/**
 * Quanto tempo um toque único mantém a lixeira armada antes de o glifo voltar
 * para "baixado". Tempo de um segundo toque deliberado, e curto o bastante
 * para o glifo nunca ficar parado num significado destrutivo.
 */
internal const val DOWNLOAD_ARM_MILLIS: Long = 3_000L

/** Curva das trocas do app: só o fade curto de entrada e saída do erro. */
private val DOWNLOAD_ERROR_FADE_EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * O anel de progresso na medida do SfIcons.StopCircle (o glifo do "preparando",
 * quando a fração ainda é nula): no canvas de 31 unidades do SfIcons, o círculo
 * do símbolo tem 25,44 de diâmetro mais 0,9 do traço do bold = 26,34, ou
 * 0,85·size; a espessura do anel é (25,44 − 21,80)/2 + 0,9 = 2,72 unidades, ou
 * 0,0878·size. Desenhar o arco na caixa cheia (size) fazia o círculo inchar
 * ~18% e o quadrado parecer menor ao começar a baixar de fato.
 */
private const val STOP_CIRCLE_RING_FRACTION = 0.85f
private const val STOP_CIRCLE_STROKE_FRACTION = 0.0878f

/** O que o toque faz agora, e como ele se lê. */
internal class DownloadAction(
    val state: String,
    val armed: Boolean,
    val enabled: Boolean,
    /** O rótulo curto: embaixo do glifo no menu, e o do próprio toque. */
    val label: String,
    /** O que o leitor de tela fala: a confirmação inteira, quando armado. */
    val description: String,
    val onClick: () -> Unit,
)

/**
 * O botão do cabeçalho, o tile do menu do álbum e o tile da faixa respondem a
 * esta mesma função, para os três não dizerem coisas diferentes do mesmo
 * download.
 *
 * Um toque em "baixado" arma a remoção em vez de executá-la: o glifo vira a
 * lixeira pela transição do [DownloadGlyph], e só o segundo toque chama
 * onRemove. A armação se desfaz sozinha depois de [DOWNLOAD_ARM_MILLIS], e
 * também quando o estado deixa de ser "baixado" ou quando resetKey muda, para
 * a lixeira nunca ficar esperando numa tela.
 */
@Composable
internal fun rememberDownloadAction(
    state: String,
    /** O nome do álbum ou da faixa: só o leitor de tela usa. */
    title: String,
    /** "Baixar tudo" numa página, "Baixar" num menu. */
    downloadLabel: String,
    /** Mudança aqui desarma: outro álbum, outra faixa, outro download. */
    resetKey: Any?,
    onDownload: (() -> Unit)?,
    onCancel: (() -> Unit)?,
    onRemove: (() -> Unit)?,
): DownloadAction {
    var armed by remember(resetKey) { mutableStateOf(false) }

    // O download terminou, recomeçou ou sumiu debaixo do dedo: o que o primeiro
    // toque ia apagar não é mais o que está na tela.
    LaunchedEffect(state) {
        if (state != DOWNLOAD_STATE_DOWNLOADED) armed = false
    }

    // A armação expira sozinha, para um toque seguido de saída da tela não
    // deixar uma lixeira que ninguém pediu.
    LaunchedEffect(armed) {
        if (armed) {
            delay(DOWNLOAD_ARM_MILLIS)
            armed = false
        }
    }

    val armedNow = armed && state == DOWNLOAD_STATE_DOWNLOADED
    val label = when {
        armedNow -> stringResource(R.string.delete_confirm_short)
        state == DOWNLOAD_STATE_PROGRESS -> stringResource(R.string.downloading)
        state == DOWNLOAD_STATE_DOWNLOADED -> stringResource(R.string.downloaded)
        state == DOWNLOAD_STATE_ERROR -> stringResource(R.string.retry)
        state == DOWNLOAD_STATE_LOADING -> ""
        else -> downloadLabel
    }
    // Armado, o controle não está mais informando um estado: está fazendo uma
    // pergunta, e deve dizê-la em voz alta com o nome do que vai apagar.
    val description = if (armedNow) {
        stringResource(R.string.delete_download_confirmation, title)
    } else {
        label
    }
    val enabled = when (state) {
        DOWNLOAD_STATE_DOWNLOAD -> onDownload != null
        DOWNLOAD_STATE_PROGRESS -> onCancel != null
        DOWNLOAD_STATE_DOWNLOADED -> onRemove != null
        DOWNLOAD_STATE_ERROR -> onDownload != null
        else -> false
    }

    return DownloadAction(
        state = state,
        armed = armedNow,
        enabled = enabled,
        label = label,
        description = description,
        onClick = {
            when {
                state == DOWNLOAD_STATE_DOWNLOADED && armedNow -> {
                    armed = false
                    onRemove?.invoke()
                }
                state == DOWNLOAD_STATE_DOWNLOADED -> armed = true
                state == DOWNLOAD_STATE_DOWNLOAD -> onDownload?.invoke()
                state == DOWNLOAD_STATE_PROGRESS -> onCancel?.invoke()
                state == DOWNLOAD_STATE_ERROR -> onDownload?.invoke()
            }
        },
    )
}

/**
 * Os glifos do controle, trocados com o efeito de símbolo que o cabeçalho já
 * tinha: o que entra salta de pequeno com um pouco de ultrapassagem enquanto o
 * que sai encolhe. O mesmo desenho serve ao botão do cabeçalho e ao
 * glifo do menu.
 *
 * activeTint pinta o "baixado" e tint pinta o resto; armedTint pinta a lixeira
 * armada, que é vermelha só onde o vermelho já significa algo.
 *
 * [progressFraction] não nulo troca o círculo de parar do estado de progresso
 * pelo anel que persegue a fração, com o quadrado de parar dentro — o desenho
 * que o cabeçalho já tinha. Nulo (os menus) fica no glifo parado.
 */
@Composable
internal fun DownloadGlyph(
    action: DownloadAction,
    tint: Color,
    activeTint: Color,
    size: Dp = 30.dp,
    armedTint: Color = activeTint,
    progressFraction: Float? = null,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = if (action.armed) DOWNLOAD_STATE_REMOVE else action.state,
        modifier = modifier,
        transitionSpec = {
            if (initialState == DOWNLOAD_STATE_ERROR || targetState == DOWNLOAD_STATE_ERROR) {
                // Entrar ou sair do erro é só troca de glifo: mesmos 24dp na
                // mesma caixa, um fade curto na curva do app — sem escala,
                // sem mola, nada crescendo nem diminuindo.
                fadeIn(tween(160, easing = DOWNLOAD_ERROR_FADE_EASING)) togetherWith
                    fadeOut(tween(120, easing = DOWNLOAD_ERROR_FADE_EASING))
            } else {
                (fadeIn(tween(120)) + scaleIn(
                    initialScale = 0.55f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )) togetherWith (fadeOut(tween(100)) + scaleOut(
                    targetScale = 0.55f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ))
            }
        },
        label = "downloadGlyph",
    ) { state ->
        when (state) {
            DOWNLOAD_STATE_LOADING -> Box(Modifier.size(size))

            DOWNLOAD_STATE_DOWNLOAD -> Icon(
                imageVector = SfIcons.Download,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size),
            )

            DOWNLOAD_STATE_PROGRESS -> if (progressFraction != null) {
                DownloadProgressRing(
                    fraction = progressFraction,
                    color = tint,
                    size = size,
                )
            } else {
                Icon(
                    imageVector = SfIcons.StopCircle,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(size),
                )
            }

            // O mesmo exclamationmark.circle em círculo do SfIcons.ErrorOutline,
            // no mesmo size do DownloadGlyph/Download: o mesmo enquadramento de
            // 24dp no cabeçalho e o do selo da linha.
            DOWNLOAD_STATE_ERROR -> Icon(
                imageVector = SfIcons.ErrorOutline,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size),
            )

            DOWNLOAD_STATE_REMOVE -> Icon(
                imageVector = SfIcons.Trash,
                contentDescription = null,
                tint = armedTint,
                modifier = Modifier.size(size),
            )

            else -> Icon(
                imageVector = SfIcons.DownloadFill,
                contentDescription = null,
                tint = activeTint,
                modifier = Modifier.size(size),
            )
        }
    }
}

/**
 * O anel do estado de progresso: o arco persegue a fração com um tween e
 * ponta arredondada, com um mínimo de 2% para nunca ler como travado, e o
 * quadrado de parar no meio. É o anel que o cabeçalho da página de álbum já
 * desenhava em [com.music.bitchord.ui.screens] — mora aqui agora para o
 * glifo compartilhado não perder o progresso animado.
 */
@Composable
private fun DownloadProgressRing(
    fraction: Float,
    color: Color,
    size: Dp,
) {
    // Nunca zero absoluto: um anel parado no nada lê como travado, e o primeiro
    // traço já lê como começando.
    val swept by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f).coerceAtLeast(0.02f),
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        label = "downloadProgressRing",
    )
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        // O arco mora na circunferência do StopCircle, não na caixa cheia: é o
        // mesmo círculo (e o mesmo traço) do estado preparando, só que andando.
        Canvas(Modifier.size(size * STOP_CIRCLE_RING_FRACTION)) {
            val stroke = (size * STOP_CIRCLE_STROKE_FRACTION).toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = color.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke),
            )
            val sweep = 360f * swept
            if (sweep > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        // O mesmo lado do quadrado do SfIcons.StopCircle (o que substitui o
        // botão ao clicar): lá ele mede 10,03 de 31 unidades (0,3236·size).
        // Do Icons.Rounded.Stop o quadrado é 12 de 24 do próprio ícone, então
        // o ícone precisa de 0,3236 × 2 = 0,647·size para o lado bater.
        Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.647f),
        )
    }
}
