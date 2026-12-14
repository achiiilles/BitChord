package com.music.bitchord.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * O fundo dos menus que sobem por toque longo dentro da página de álbum: a
 * janela capturada uma vez, encolhida à metade, desfocada com o gaussiano do
 * próprio Android (RenderScriptBlur) e um véu escuro por cima. Sem shader:
 * PixelCopy (API 24) mais ScriptIntrinsicBlur, com dois planos atrás.
 *
 * Um só por página, não um por menu. A foto é da página; um menu abrindo
 * sobre outro herda a mesma foto, porque naquele instante a tela já tem o
 * véu e o borrão do primeiro — capturar de novo seria fotografar o próprio
 * efeito e escurecer duas vezes.
 *
 * Vida: a captura só acontece quando nenhum menu desta página está de pé
 * ([begin] com [menus] == 0) e a foto só morre quando o último terminou de
 * sair ([end] com [menus] == 0).
 */
@Stable
class AlbumMenuBackdrop internal constructor(
    private val scope: CoroutineScope,
) {

    /** A imagem capturada, ou null enquanto não chegou, ou se falhou. */
    var image: ImageBitmap? by mutableStateOf(null)
        internal set

    /** Vira true quando a captura acabou — com imagem ou sem. */
    var settled: Boolean by mutableStateOf(false)
        internal set

    /** Quantos menus estão de pé, contando o que ainda está saindo. */
    private var menus by mutableStateOf(0)

    /** O bitmap grande da captura, reaproveitado entre aberturas. */
    private var scratch: Bitmap? = null

    /**
     * Chamado quando um menu começa a abrir. Captura só se for o primeiro
     * da página; senão herda a foto que já está de pé.
     *
     * [capture] false (desfoque reduzido nas opções) deixa a foto de fora
     * e sobra só o véu.
     */
    fun begin(view: View, capture: Boolean = true) {
        menus++
        if (menus > 1 || image != null) {
            // Já há foto: nada a esperar, e nada a capturar por cima dela.
            settled = true
            return
        }
        if (!capture) {
            settled = true
            return
        }
        settled = false
        scope.launch {
            val captured = captureWindow(view, REDUCTION, this@AlbumMenuBackdrop)
            // Se a página já trocou nesse meio-tempo, a foto não vale mais.
            if (captured != null && menus > 0) image = captured.asImageBitmap()
            settled = true
        }
    }

    /** Chamado quando um menu terminou de sair, já fora da tela. */
    fun end() {
        menus = (menus - 1).coerceAtLeast(0)
        if (menus == 0) {
            image = null
            settled = false
        }
    }

    /** A composição foi embora: solta o bitmap de trabalho. */
    internal fun release() {
        menus = 0
        image = null
        settled = false
        scratch?.recycle()
        scratch = null
    }

    internal fun scratchFor(width: Int, height: Int): Bitmap {
        val current = scratch
        if (current != null && current.width == width && current.height == height && !current.isRecycled) {
            return current
        }
        current?.recycle()
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { scratch = it }
    }

    /** Buffer reaproveitado pela amostra da legenda: uma leitura por abertura. */
    private var probe = IntArray(0)

    /**
     * Cor média da foto capturada num retângulo da tela, já com o véu de 50%
     * que a superfície põe por cima — o chão que o olho vê atrás da legenda.
     * Em px da tela; null quando não há foto ou a leitura falha.
     */
    fun groundColor(left: Float, top: Float, right: Float, bottom: Float): Color? {
        val bitmap = image?.asAndroidBitmap() ?: return null
        val x0 = (left / REDUCTION).toInt().coerceIn(0, bitmap.width - 1)
        val y0 = (top / REDUCTION).toInt().coerceIn(0, bitmap.height - 1)
        val x1 = (right / REDUCTION).toInt().coerceIn(x0 + 1, bitmap.width)
        val y1 = (bottom / REDUCTION).toInt().coerceIn(y0 + 1, bitmap.height)
        val w = x1 - x0
        val h = y1 - y0
        val pixels = if (probe.size < w * h) IntArray(w * h).also { probe = it } else probe
        return try {
            bitmap.getPixels(pixels, 0, w, x0, y0, w, h)
            var r = 0L
            var g = 0L
            var b = 0L
            for (i in 0 until w * h) {
                val p = pixels[i]
                r += (p shr 16) and 0xFF
                g += (p shr 8) and 0xFF
                b += p and 0xFF
            }
            val n = (w * h).toFloat()
            val keep = 1f - VEIL_ALPHA
            Color(
                red = (r / n / 255f) * keep,
                green = (g / n / 255f) * keep,
                blue = (b / n / 255f) * keep,
            )
        } catch (_: Throwable) {
            null
        }
    }
}

@Composable
fun rememberAlbumMenuBackdrop(): AlbumMenuBackdrop {
    val scope = rememberCoroutineScope()
    val state = remember { AlbumMenuBackdrop(scope) }
    DisposableEffect(state) {
        onDispose { state.release() }
    }
    return state
}

/**
 * O fundo em si: a imagem esticada e o véu por cima. [fade] é lido dentro do
 * graphicsLayer, então a abertura animando não recompõe nada disto.
 */
@Composable
fun AlbumMenuBackdropSurface(
    state: AlbumMenuBackdrop,
    modifier: Modifier = Modifier,
    fade: () -> Float = { 1f },
) {
    val image = state.image
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade().coerceIn(0f, 1f) },
    ) {
        image?.let { bitmap ->
            Canvas(Modifier.fillMaxSize()) {
                drawImage(
                    image = bitmap,
                    srcSize = IntSize(bitmap.width, bitmap.height),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Low,
                )
            }
        }
        // O véu, por cima da imagem: preto puro, sem mexer em cor nem em
        // saturação.
        Box(Modifier.fillMaxSize().background(VEIL.copy(alpha = VEIL_ALPHA)))
    }
}

private suspend fun captureWindow(view: View, divisor: Int, state: AlbumMenuBackdrop): Bitmap? {
    if (!view.isAttachedToWindow) return null
    val width = view.width
    val height = view.height
    if (width <= 0 || height <= 0) return null
    val window = view.context.findActivity()?.window ?: return null

    // PixelCopy não reduz: copia 1:1, então o destino precisa ter o tamanho
    // da janela. É o único bitmap grande da operação — e ele é reaproveitado
    // entre aberturas, para não alocar 10 MB a cada toque longo.
    val full = state.scratchFor(width, height)
    val result = suspendCancellableCoroutine<Int> { continuation ->
        try {
            PixelCopy.request(
                window,
                full,
                { result -> if (continuation.isActive) continuation.resume(result) },
                Handler(Looper.getMainLooper()),
            )
        } catch (_: IllegalArgumentException) {
            continuation.resume(PixelCopy.ERROR_SOURCE_INVALID)
        }
    }
    if (result != PixelCopy.SUCCESS) return null
    return withContext(Dispatchers.Default) {
        val shrunk = try {
            shrink(full, divisor)
        } catch (_: Throwable) {
            null
        }
        val small = shrunk ?: return@withContext null

        // Plano A: o gaussiano do Android. Plano B: reescala em dois passos.
        // Plano C: null — nenhuma imagem, só o véu, que é exatamente o que o
        // AlbumMenuBackdropSurface desenha quando a imagem não chegou.
        val blurred = RenderScriptBlur.blur(view.context, small, BLUR_RADIUS) ?: rescaleBlur(small)

        // O bitmap grande da captura é reaproveitado na próxima abertura; o de
        // meia tela e o que o plano B devolver são descartados aqui.
        if (blurred == null || blurred === small) {
            small.recycle()
            null
        } else {
            small.recycle()
            blurred
        }
    }
}

/**
 * Encolhe por metades até o alvo. Cada metade com filtro ligado é a média
 * exata de 4 pixels, então nenhum detalhe fino é pulado — é isso que evita
 * o serrilhado que um 1:N direto com bilinear produz.
 */
private fun shrink(source: Bitmap, divisor: Int): Bitmap {
    val targetWidth = (source.width / divisor).coerceAtLeast(1)
    val targetHeight = (source.height / divisor).coerceAtLeast(1)
    var current = source
    var owned = false
    var width = source.width
    var height = source.height
    while (width / 2 >= targetWidth && height / 2 >= targetHeight) {
        val smaller = Bitmap.createScaledBitmap(current, width / 2, height / 2, true)
        if (owned) current.recycle()
        current = smaller
        owned = true
        width /= 2
        height /= 2
    }
    if (owned && width == targetWidth && height == targetHeight) return current
    val last = Bitmap.createScaledBitmap(current, targetWidth, targetHeight, true)
    if (owned) current.recycle()
    return last
}

/**
 * Plano B, quando o aparelho não tem RenderScript: desce para um quarto com
 * filtro e volta ao tamanho com filtro, duas vezes. Cada ida e volta é uma
 * média de verdade — 4 pixels viram 1 na descida, e o bilinear da subida
 * interpola —, então o resultado fica embaçado, não serrilhado. Não aloca
 * bitmap do tamanho da tela e não mexe no bitmap recebido: quem chamou é dono.
 */
private fun rescaleBlur(source: Bitmap): Bitmap? {
    val quarterWidth = source.width / 4
    val quarterHeight = source.height / 4
    if (quarterWidth < 2 || quarterHeight < 2) return null
    return try {
        var current = source
        var owned = false
        repeat(2) {
            val down = Bitmap.createScaledBitmap(current, quarterWidth, quarterHeight, true)
            val up = Bitmap.createScaledBitmap(down, source.width, source.height, true)
            down.recycle()
            if (owned) current.recycle()
            current = up
            owned = true
        }
        current
    } catch (_: Throwable) {
        null
    }
}

private fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

// ---- Os números. Só aqui. ----

/**
 * Quanto a captura encolhe antes de desfocar. 2 = meia tela (540 x 1170 numa
 * tela de 1080 x 2340). O desfoque é aplicado aqui, em meia tela, e a imagem é
 * esticada de volta na hora de desenhar: um gaussiano de meia tela esticado 2x
 * é indistinguível de um de tela cheia, e custa um quarto.
 */
private const val REDUCTION = 2

/**
 * Raio do gaussiano, em pixels do bitmap de MEIA tela. É a única constante
 * a mexer para calibrar, e ela vale para os três menus (toque longo, ⋮ da
 * faixa, ⋮ do cabeçalho):
 *   10 = o texto ainda se lê (o de hoje)
 *   12 a 18 = a faixa boa: formas de pé, texto ilegível
 *   20 para cima = a linha do texto some e começa a mancha
 * O ScriptIntrinsicBlur aceita no máximo 25.
 *
 * Nunca abaixo de 6: com menos que isso o gaussiano fica mais fino que a
 * grade do bitmap pequeno, e aí o esticamento de 2× mostra quadradinho.
 */
private const val BLUR_RADIUS = 14f

/** Preto do véu. */
private val VEIL = Color.Black
/** Força do véu: 0.50f = 50% de preto. */
private const val VEIL_ALPHA = 0.50f
/** Teto de espera pela captura antes de o menu abrir sem ela. */
const val ALBUM_MENU_CAPTURE_WAIT_MS = 90L

/** Onde a legenda cai: do pé do card segurado para baixo, na largura dele. */
internal val CAPTION_SAMPLE_BAND = 44.dp

/** Tinta e véu da legenda do card, medidos contra o chão da foto. */
internal data class CaptionTone(
    val ink: Color,
    val subtitleAlpha: Float,
    val veilColor: Color,
    val veilAlpha: Float,
)

/** Alvo confortável: acima do AA (4,5) e abaixo do AAA (7). */
private const val CAPTION_COMFORT = 5.5f
/** Piso de leitura, do subtítulo e do título quando o véu chega no teto. */
private const val CAPTION_FLOOR = 4.5f
/** Acima disto o véu já é placa: a tinta é trocada em vez de escurecer. */
private const val CAPTION_VEIL_CAP = 0.45f
/** Piso do subtítulo — o 0,65 de hoje, para o tema escuro não mudar. */
private const val CAPTION_SUBTITLE_MIN = 0.65f

internal fun captionTone(
    ground: Color?,
    pageBackground: Color,
    elevated: Color,
    paletteInk: Color,
): CaptionTone {
    // Sem foto (desfoque reduzido): o chão é a página com o mesmo véu de 50%.
    val base = ground ?: Color(
        red = pageBackground.red * (1f - VEIL_ALPHA),
        green = pageBackground.green * (1f - VEIL_ALPHA),
        blue = pageBackground.blue * (1f - VEIL_ALPHA),
    )
    val other = if (paletteInk.luminance() < 0.5f) Color.White else Color.Black
    if (contrast(paletteInk, base) >= CAPTION_COMFORT) {
        return toneOf(paletteInk, base, elevated, 0f)
    }
    if (contrast(other, base) >= CAPTION_COMFORT) {
        return toneOf(other, base, elevated, 0f)
    }
    val options = listOf(paletteInk, other).mapNotNull { ink ->
        minVeil(ink, base, elevated, CAPTION_COMFORT)?.let { ink to it }
    }
    val picked = options.minByOrNull { it.second } ?: (paletteInk to CAPTION_VEIL_CAP)
    return toneOf(picked.first, base, elevated, picked.second)
}

private fun toneOf(
    ink: Color,
    ground: Color,
    veil: Color,
    veilAlpha: Float,
): CaptionTone {
    val lit = if (veilAlpha <= 0f) ground else lerp(ground, veil, veilAlpha)
    return CaptionTone(ink, subtitleAlpha(ink, lit), veil, veilAlpha)
}

/** Menor alfa do véu que leva a tinta ao alvo; null se nem no teto chega. */
private fun minVeil(ink: Color, ground: Color, veil: Color, target: Float): Float? {
    if (contrast(ink, ground) >= target) return 0f
    if (contrast(ink, lerp(ground, veil, CAPTION_VEIL_CAP)) < target) return null
    var lo = 0f
    var hi = CAPTION_VEIL_CAP
    repeat(12) {
        val mid = (lo + hi) / 2f
        if (contrast(ink, lerp(ground, veil, mid)) >= target) hi = mid else lo = mid
    }
    return hi
}

/** Menor alfa do subtítulo, nunca abaixo do de hoje. */
private fun subtitleAlpha(ink: Color, ground: Color): Float {
    if (contrast(lerp(ground, ink, CAPTION_SUBTITLE_MIN), ground) >= CAPTION_FLOOR) {
        return CAPTION_SUBTITLE_MIN
    }
    var lo = CAPTION_SUBTITLE_MIN
    var hi = 1f
    repeat(12) {
        val mid = (lo + hi) / 2f
        if (contrast(lerp(ground, ink, mid), ground) >= CAPTION_FLOOR) hi = mid else lo = mid
    }
    return hi
}

private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}
