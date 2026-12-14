package com.music.bitchord.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * O fundo dos menus que sobem por toque longo dentro da página de álbum: a
 * janela capturada uma vez, encolhida e esticada de volta (o desfoque) e um
 * véu escuro por cima. Sem shader, sem RenderEffect: PixelCopy (API 24) e
 * reamostragem bilinear, nada de blur do sistema.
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
    val reveal = remember { Animatable(0f) }
    val image = state.image
    LaunchedEffect(image) {
        if (image == null) reveal.snapTo(0f) else reveal.animateTo(1f, tween(ENTRY_MS))
    }
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade().coerceIn(0f, 1f) },
    ) {
        image?.let { bitmap ->
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = reveal.value },
            ) {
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
        val small = shrink(full, divisor)
        val blurred = boxBlur(small, BLUR_RADIUS, BLUR_PASSES)
        // O bitmap grande da captura é reaproveitado na próxima abertura; só o
        // intermediário do encolhimento é descartado.
        if (small !== full && small !== blurred) small.recycle()
        blurred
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
 * A média que faz o desfoque: uma caixa deslizante por eixo, N passes.
 * O custo está no número de pixels, não no raio: a soma entra e sai da
 * janela em vez de somar tudo de novo, então raio 4 e raio 10 custam o
 * mesmo. Quem pesa é BLUR_PASSES.
 */
private fun boxBlur(source: Bitmap, radius: Int, passes: Int): Bitmap {
    if (radius <= 0 || passes <= 0) return source
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    val scratch = IntArray(width * height)
    repeat(passes) {
        blurPass(pixels, scratch, width, height, radius, horizontal = true)
        blurPass(scratch, pixels, width, height, radius, horizontal = false)
    }
    source.setPixels(pixels, 0, width, 0, 0, width, height)
    return source
}

/**
 * Um eixo da caixa. A janela tem sempre o mesmo tamanho, com a borda
 * repetida nas pontas, então a primeira e a última coluna borram para o
 * que está dentro e não escurecem.
 */
private fun blurPass(
    src: IntArray,
    dst: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    horizontal: Boolean,
) {
    val length = if (horizontal) width else height
    val lines = if (horizontal) height else width
    val lineStep = if (horizontal) width else 1
    val pixelStep = if (horizontal) 1 else width
    val window = radius * 2 + 1
    val scale = 1f / window
    for (line in 0 until lines) {
        val start = line * lineStep
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val p = src[start + i.coerceIn(0, length - 1) * pixelStep]
            a += p ushr 24 and 0xFF
            r += p ushr 16 and 0xFF
            g += p ushr 8 and 0xFF
            b += p and 0xFF
        }
        for (i in 0 until length) {
            val at = start + i * pixelStep
            dst[at] = ((a * scale).toInt() shl 24) or
                ((r * scale).toInt() shl 16) or
                ((g * scale).toInt() shl 8) or
                (b * scale).toInt()
            val add = src[start + (i + radius + 1).coerceAtMost(length - 1) * pixelStep]
            a += add ushr 24 and 0xFF
            r += add ushr 16 and 0xFF
            g += add ushr 8 and 0xFF
            b += add and 0xFF
            val remove = src[start + (i - radius).coerceAtLeast(0) * pixelStep]
            a -= remove ushr 24 and 0xFF
            r -= remove ushr 16 and 0xFF
            g -= remove and 0xFF
            b -= remove and 0xFF
        }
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
 * Quanto a captura encolhe antes de desfocar. 2 = meia tela.
 * Era 5: esticar 5x deixava o texto em blocos. Quem apaga o detalhe agora
 * é a média (BLUR_RADIUS/BLUR_PASSES), não a falta de pixels.
 */
private const val REDUCTION = 2

/** Raio da média, em pixels do bitmap de meia tela. 6 dá cerca de 12 px na tela cheia. */
private const val BLUR_RADIUS = 6

/** Um passe deixa a borda em degrau; dois arredondam. Cada passe a mais custa +50% de tempo. */
private const val BLUR_PASSES = 2
/** Preto do véu. */
private val VEIL = Color.Black
/** Força do véu: 0.50f = 50% de preto. */
private const val VEIL_ALPHA = 0.50f
/** Quanto a imagem leva para aparecer depois de chegar. */
private const val ENTRY_MS = 140
/** Teto de espera pela captura antes de o menu abrir sem ela. */
const val ALBUM_MENU_CAPTURE_WAIT_MS = 90L
