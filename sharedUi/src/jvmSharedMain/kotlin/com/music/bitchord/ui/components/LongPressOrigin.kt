package com.music.bitchord.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * One held row or card: where it sat on screen, and what it looked like.
 *
 * The picture is taken from the item's own drawing, so the menu it lifts
 * into shows exactly the thing that was held — a grid tile as a grid tile, a
 * search row as a search row — rather than a second, generic rendition of
 * the same song. It arrives a frame after the hold, which is why it is state.
 */
@Stable
class HeldItem internal constructor(
    /** The item's bounds in window coordinates. */
    val bounds: Rect,
) {
    var image: ImageBitmap? by mutableStateOf(null)
        internal set
}

/**
 * The last hold, for a menu that wants to lift the held item out of its list
 * rather than slide a sheet up from the bottom.
 *
 * Only a *hold* records anything. The ⋮ on the same row opens the same menu
 * through the same callback, and that path has to hang the menu off the button
 * instead (see [MenuAnchor]) — so the menu's host asks [consume] whether this
 * particular opening came from a finger held on an item, and gets null for
 * everything else.
 *
 * A single slot rather than state threaded through every list: only one item
 * can be held at a time, and the host reads it in the same call stack the hold
 * fired in. The timestamp is the guard against a hold whose host never asked —
 * Downloads' multi-select, or the desktop build — being claimed later by an
 * unrelated tap on a ⋮.
 */
object LongPressOrigin {
    private var held: HeldItem? = null
    private var recordedAt = 0L

    /**
     * The held item's bounds for as long as its picture is being taken, so
     * the ⋮ inside it can step out of the shot — see [leftOutOfHeldPicture].
     */
    internal var capturing: Rect? by mutableStateOf(null)

    /**
     * O item de onde um card está levantado, enquanto o card o cobre, e quanto
     * do item o card cobre (0 parado, 1 levantado). Quem tem card levantado sai
     * do desenho: o que fica na tela é o item, não ele e uma cópia em cima.
     * O espaço continua no layout, então nada abaixo se mexe.
     */
    internal var covering: Rect? by mutableStateOf(null)
    internal var coverage: (() -> Float)? by mutableStateOf(null)

    fun cover(bounds: Rect, amount: () -> Float) {
        covering = bounds
        coverage = amount
    }

    fun uncover() {
        covering = null
        coverage = null
    }

    internal fun record(item: HeldItem) {
        held = item
        recordedAt = System.nanoTime()
    }

    /** The item this opening was a hold on, or null when it wasn't a hold. */
    fun consume(): HeldItem? {
        val item = held?.takeIf { System.nanoTime() - recordedAt < FRESH_NANOS }
        held = null
        return item
    }

    private const val FRESH_NANOS = 500_000_000L
}

/**
 * [combinedClickable] that also tells [LongPressOrigin] what was held.
 *
 * Nothing is paid until a hold actually lands: the coordinates are kept by
 * reference, and the item's drawing is recorded once, on the frame after the
 * hold, into a layer that is turned into a bitmap and released. The recording
 * sits inside the click's own ripple, so the picture is of the item and not of
 * the press highlight over it.
 *
 * [liftPadding] is the side padding the row draws inside itself, between its
 * edge and its content — a list row's page gutter, kept inside so the press
 * reaches the screen's edge. The lifted picture leaves it off, so the row's
 * content sits as close to its plate as a row without one does, rather than a
 * gutter in from both sides.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.longPressMenuClickable(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    enabled: Boolean = true,
    liftPadding: PaddingValues = NoLiftPadding,
): Modifier {
    val capture = remember { HoldCapture() }
    val graphicsContext = LocalGraphicsContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val longClick = onLongClick?.let { held ->
        {
            capture.coordinates?.takeIf { it.isAttached }?.let { coordinates ->
                // Not clipped to what shows: a card half off the screen is
                // lifted whole, rather than its whole picture squeezed into the
                // slice of it that was on screen.
                val whole = Rect(coordinates.positionInWindow(), coordinates.size.toSize())
                with(density) {
                    capture.trimLeft = liftPadding.calculateLeftPadding(layoutDirection).toPx()
                    capture.trimRight = liftPadding.calculateRightPadding(layoutDirection).toPx()
                }
                val item = HeldItem(
                    Rect(whole.left + capture.trimLeft, whole.top, whole.right - capture.trimRight, whole.bottom),
                )
                LongPressOrigin.record(item)
                // Before the frame that records it, so the row's ⋮ is
                // already out of the row when it does.
                LongPressOrigin.capturing = item.bounds
                capture.pending = item
                capture.requests++
            }
            held()
        }
    }
    return this
        .onPlaced {
            capture.coordinates = it
            capture.bounds = it.boundsInWindow()
        }
        .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = longClick)
        .graphicsLayer {
            // POR FORA da foto: este modificador tem de ficar ANTES do
            // .drawWithContent logo abaixo. Com ele por dentro, o desenho que a
            // foto registra já vem com o alpha aplicado, e com a cobertura em 1
            // (página de álbum) a foto sai transparente e o card sobe vazio.
            // Um item de onde um card foi levantado sai do desenho enquanto o card
            // o cobre. O alpha volta junto com o pouso do card, na saída.
            val covering = LongPressOrigin.covering
            val mine = capture.bounds
            val amount = if (covering != null && mine != null && covering.contains(mine.center)) {
                LongPressOrigin.coverage?.invoke() ?: 0f
            } else {
                0f
            }
            alpha = 1f - amount.coerceIn(0f, 1f)
        }
        .drawWithContent {
            drawContent()
            // Reading the counter is what subscribes this draw to a hold;
            // nothing state-backed is written back from inside the draw.
            val request = capture.requests
            if (request == capture.handled) return@drawWithContent
            capture.handled = request
            val item = capture.pending ?: return@drawWithContent
            capture.pending = null
            val layer = graphicsContext.createGraphicsLayer()
            val trimLeft = capture.trimLeft
            // A couple of pixels of bleed on each side: glyphs whose ink
            // falls just outside their layout box (a "2", an accented
            // capital) were sliced flat where the layer edge cut the
            // drawing, reading as the first letter nibbled away.
            val bleed = 2f
            val width = (size.width - trimLeft - capture.trimRight + bleed * 2f)
                .roundToInt().coerceAtLeast(1)
            layer.record(size = IntSize(width, size.height.roundToInt())) {
                translate(left = -trimLeft + bleed) { this@drawWithContent.drawContent() }
            }
            scope.launch {
                try {
                    item.image = layer.toImageBitmap()
                } finally {
                    graphicsContext.releaseGraphicsLayer(layer)
                    // Only once rendered: the row goes back to the layout
                    // with its ⋮ the frame after this.
                    if (LongPressOrigin.capturing == item.bounds) LongPressOrigin.capturing = null
                }
            }
        }
}

private class HoldCapture {
    var coordinates: LayoutCoordinates? = null
    var pending: HeldItem? = null
    /** Onde este item está na janela, do último posicionamento. */
    var bounds: Rect? = null
    /** [longPressMenuClickable]'s liftPadding in pixels, left and right, as of the hold. */
    var trimLeft = 0f
    var trimRight = 0f
    /** Read while drawing, so bumping it is what asks for a frame to record. */
    var requests by mutableIntStateOf(0)
    var handled = 0
}

private val NoLiftPadding = PaddingValues()
