package com.music.bitchord.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
 * Vida: a foto pertence a uma abertura, não à página. Toda abertura sem outro
 * menu de pé tira a foto de novo, na posição em que a página está; [begin]
 * devolve o token que [end] fecha, e a foto só morre quando a última abertura
 * fecha. Trocar de página (ou de cor de fundo) derruba tudo por [owner].
 */
@Stable
class AlbumMenuBackdrop internal constructor(
    private val scope: CoroutineScope,
) {

    /** A imagem capturada, ou null enquanto não chegou, ou se falhou. */
    var image: ImageBitmap? by mutableStateOf(null)
        internal set

    /** Vira true quando a captura acabou, com imagem ou sem. */
    var settled: Boolean by mutableStateOf(false)
        internal set

    /**
     * A página dona da foto: o browseId do álbum mais a cor de fundo da página,
     * escritos pelo MainActivity. Quando isso muda, tudo o que está aqui é de
     * outra página e não vale mais.
     */
    var owner: Any? = null
        set(value) {
            if (value == field) return
            field = value
            live.clear()
            drop()
        }

    /** As aberturas de pé, por token: um begin, um end. */
    private val live = HashSet<Int>()
    private var nextToken = 1

    /** Quando a foto de pé foi tirada, para ela nunca ser herdada velha. */
    private var imageAt = 0L

    /** O bitmap grande da captura, reaproveitado entre aberturas. */
    private var scratch: Bitmap? = null

    /**
     * Chamado quando um menu começa a abrir. Devolve o token que [end] precisa
     * para fechar esta abertura.
     *
     * A foto é tirada de novo a cada abertura, na posição de rolagem em que a
     * página está naquele instante: é isso que impede a foto de uma abertura
     * anterior, ou de outro álbum, de aparecer. Herda só quem abre com outro
     * menu DESTA página ainda na tela e com a foto recente, porque aí capturar
     * de novo seria fotografar o próprio véu e escurecer duas vezes.
     *
     * [capture] false (desfoque reduzido nas opções) deixa a foto de fora e
     * sobra só o véu.
     *
     * [exclude] é o retângulo, em pixels da janela, de um item que fica
     * desenhado durante a foto e tem de sair dela antes do desfoque (o card
     * segurado: ver coverHandoff em HeldContextMenu.kt). Null mantém tudo
     * como era.
     */
    fun begin(
        view: View,
        capture: Boolean = true,
        exclude: Rect? = null,
        holdExisting: Boolean = false,
    ): Int {
        val token = nextToken++
        // Um end que não veio não pode encher o conjunto para sempre.
        if (live.size > 8) live.clear()
        live.add(token)
        val now = SystemClock.uptimeMillis()
        // #202: holdExisting herda a foto de uma abertura AINDA VIVA mesmo depois
        // de REUSE_MS — a folha do artista assume a do menu que a abriu; refazer
        // a foto ali fotografaria o próprio véu (escurece duas vezes) e deixaria
        // um quadro sem fundo enquanto ela sai.
        val inherit = live.size > 1 && image != null && (holdExisting || now - imageAt <= REUSE_MS)
        if (inherit) {
            settled = true
            return token
        }
        drop()
        if (!capture) {
            settled = true
            return token
        }
        settled = false
        scope.launch {
            val captured = captureWindow(view, REDUCTION, this@AlbumMenuBackdrop, exclude)
            // Esta abertura ainda está de pé? Se já fechou, a foto não tem
            // para quem aparecer.
            if (!live.contains(token)) return@launch
            if (captured != null) {
                image = captured.asImageBitmap()
                imageAt = SystemClock.uptimeMillis()
            }
            settled = true
        }
        return token
    }

    /** Fecha a abertura [token]. A foto só morre quando a última fecha. */
    fun end(token: Int) {
        if (!live.remove(token)) return
        if (live.isEmpty()) drop()
    }

    /** A foto de pé some sem mexer em quem está aberto. */
    private fun drop() {
        image = null
        settled = false
        imageAt = 0L
    }

    /** A composição foi embora: solta o bitmap de trabalho. */
    internal fun release() {
        live.clear()
        drop()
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
    /**
     * A cor do véu. Preto nos menus da página, como sempre; o menu da capa
     * dentro do editor passa o fundo tingido do editor, porque lá o chão já
     * é escurecido e véu preto por cima lia como fundo preto puro.
     */
    veilColor: Color = VEIL,
) {
    val image = state.image
    // A foto desfocada entra com fade quando a captura fica pronta: o menu
    // já está crescendo sobre o véu tingido (a reserva), e a foto cruza
    // por cima da página ainda nítida em vez de cortar para o borrão.
    // Foto herdada de uma abertura de pé já nasce inteira, sem fade.
    val imageAlpha = remember { Animatable(if (image != null) 1f else 0f) }
    val reduceMotion by com.music.bitchord.data.settings.AppSettings
        .reduceAnimation.collectAsStateWithLifecycle()
    LaunchedEffect(image != null, reduceMotion) {
        if (image != null) {
            imageAlpha.animateTo(
                1f,
                tween(durationMillis = if (reduceMotion) 0 else 160),
            )
        } else {
            imageAlpha.snapTo(0f)
        }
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
                    .graphicsLayer { alpha = imageAlpha.value },
            ) {
                drawImage(
                    image = bitmap,
                    srcSize = IntSize(bitmap.width, bitmap.height),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Low,
                )
            }
        }
        // O véu, por cima da imagem: preto puro nos menus da página, sem
        // mexer em cor nem em saturação; tingido onde quem chama pede.
        Box(Modifier.fillMaxSize().background(veilColor.copy(alpha = VEIL_ALPHA)))
    }
}

private suspend fun captureWindow(
    view: View,
    divisor: Int,
    state: AlbumMenuBackdrop,
    exclude: Rect? = null,
): Bitmap? {
    if (!view.isAttachedToWindow) return null
    val width = view.width
    val height = view.height
    if (width <= 0 || height <= 0) return null
    // Dentro de um Dialog (o editor do álbum), a janela a fotografar é a do
    // próprio Dialog: a da Activity atrás dele não é o que está na tela, e
    // fotografá-la devolvia preto/rejeitado — o menu da capa abria sobre
    // fundo preto em vez do desfoque do menu do álbum. Fora de Dialog, a
    // janela da Activity, como sempre.
    val window = (view.parent as? DialogWindowProvider)?.window
        ?: view.context.findActivity()?.window
        ?: return null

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

        // A foto é de uma página de verdade? Roda antes do gaussiano, que é
        // a parte cara: recusar aqui também poupa o desfoque.
        if (!looksLikePage(small)) return@withContext null

        // O card segurado fica no desenho durante a foto (coverHandoff em
        // HeldContextMenu.kt): o retângulo dele sai da foto antes do
        // desfoque, para não reaparecer borrado atrás do card levantado.
        exclude?.let { rect ->
            val sx = small.width / full.width.toFloat()
            val sy = small.height / full.height.toFloat()
            blankRect(
                bitmap = small,
                left = (rect.left * sx).roundToInt() - 2,
                top = (rect.top * sy).roundToInt() - 2,
                right = (rect.right * sx).roundToInt() + 2,
                bottom = (rect.bottom * sy).roundToInt() + 2,
            )
        }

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
 * Apaga da foto o retângulo de um item — o card que está sendo levantado.
 * Cada linha do retângulo é preenchida com a cor do fundo logo à esquerda e
 * logo à direita dela, misturadas na horizontal: atrás de uma fileira o fundo
 * da página é liso na horizontal, então o preenchimento não se distingue do
 * resto, e o desfoque logo em seguida dissolve a emenda. Se um dos lados não
 * existe (card cortado pela borda da tela), a linha inteira fica com a cor do
 * lado que existe.
 */
private fun blankRect(bitmap: Bitmap, left: Int, top: Int, right: Int, bottom: Int) {
    val w = bitmap.width
    val h = bitmap.height
    val l = left.coerceIn(0, w)
    val t = top.coerceIn(0, h)
    val r = right.coerceIn(0, w)
    val b = bottom.coerceIn(0, h)
    if (r <= l || b <= t) return
    val hasLeft = l > 0
    val hasRight = r < w
    if (!hasLeft && !hasRight) return
    val row = IntArray(r - l)
    val span = (r - l + 1).toFloat()
    for (y in t until b) {
        val leftColor = if (hasLeft) bitmap.getPixel(l - 1, y) else bitmap.getPixel(r, y)
        val rightColor = if (hasRight) bitmap.getPixel(r, y) else leftColor
        val ar = (leftColor shr 16) and 0xFF
        val ag = (leftColor shr 8) and 0xFF
        val ab = leftColor and 0xFF
        val br = (rightColor shr 16) and 0xFF
        val bg = (rightColor shr 8) and 0xFF
        val bb = rightColor and 0xFF
        for (x in row.indices) {
            val k = (x + 1) / span
            val cr = (ar + (br - ar) * k).roundToInt()
            val cg = (ag + (bg - ag) * k).roundToInt()
            val cb = (ab + (bb - ab) * k).roundToInt()
            row[x] = (0xFF shl 24) or (cr shl 16) or (cg shl 8) or cb
        }
        bitmap.setPixels(row, 0, row.size, l, y, row.size, 1)
    }
}

/**
 * A foto pode ser uma página? Amostra 16 x 16 pontos da foto JÁ ENCOLHIDA e
 * recusa o que não pode ser uma página: pixels que nunca foram escritos, média
 * quase preta ou quase branca, e campo liso (menos de 3 faixas de cor e menos
 * de 0,25 de contraste). Roda antes do desfoque, de propósito.
 */
private fun looksLikePage(bitmap: Bitmap): Boolean {
    val stepX = (bitmap.width / 16).coerceAtLeast(1)
    val stepY = (bitmap.height / 16).coerceAtLeast(1)
    val bins = IntArray(64)
    var samples = 0
    var empty = 0
    var minLum = 1f
    var maxLum = 0f
    var sumLum = 0f
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val p = bitmap.getPixel(x, y)
            samples++
            val alpha = (p ushr 24) and 0xFF
            if (alpha < 8 || p == 0) {
                empty++
            } else {
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
                if (lum < minLum) minLum = lum
                if (lum > maxLum) maxLum = lum
                sumLum += lum
                bins[((r shr 6) shl 4) or ((g shr 6) shl 2) or (b shr 6)]++
            }
            x += stepX
        }
        y += stepY
    }
    if (samples == 0 || empty * 20 > samples) return false
    val lit = samples - empty
    if (lit <= 0) return false
    val mean = sumLum / lit
    if (mean < 0.02f || mean > 0.98f) return false
    var distinct = 0
    for (count in bins) if (count > 0) distinct++
    return distinct >= 3 || maxLum - minLum >= 0.25f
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

/** Até quanto tempo a foto de uma abertura serve para a abertura seguinte. */
private const val REUSE_MS = 2_000L

/** Onde a legenda cai: do pé do card segurado para baixo, na largura dele. */
internal val CAPTION_SAMPLE_BAND = 44.dp

/** Tinta da legenda do card, medida contra o chão da foto. */
internal data class CaptionTone(
    val ink: Color,
    val subtitleAlpha: Float,
)

/** Piso de leitura da legenda e do subtítulo. */
private const val CAPTION_FLOOR = 4.5f
/** Piso do subtítulo — o 0,65 de hoje, para o tema escuro não mudar. */
private const val CAPTION_SUBTITLE_MIN = 0.65f

internal fun captionTone(
    ground: Color?,
    pageBackground: Color,
    paletteInk: Color,
): CaptionTone {
    // Sem foto (desfoque reduzido): o chão é a página com o mesmo véu de 50%.
    val base = ground ?: Color(
        red = pageBackground.red * (1f - VEIL_ALPHA),
        green = pageBackground.green * (1f - VEIL_ALPHA),
        blue = pageBackground.blue * (1f - VEIL_ALPHA),
    )
    // A tinta de maior contraste, e nada atrás dela. O piso de 4,5 não depende
    // do véu: o contraste do preto e o do branco contra o mesmo chão se
    // multiplicam por 21, então a melhor das duas é sempre >= 4,58.
    val other = if (paletteInk.luminance() < 0.5f) Color.White else Color.Black
    val ink = if (contrast(paletteInk, base) >= contrast(other, base)) paletteInk else other
    return CaptionTone(ink, subtitleAlpha(ink, base))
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
