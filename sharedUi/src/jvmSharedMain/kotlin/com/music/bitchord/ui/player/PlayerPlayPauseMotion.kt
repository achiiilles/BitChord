package com.music.bitchord.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import com.music.bitchord.ui.rememberIsForeground
import kotlin.math.sqrt

/** Geometry precision, not Apple animation parameters. No optical recentering. */
private object MorphGeometry {
    // Dense enough to resolve the ~1-unit rounded corners at ~0.03 viewport
    // units per sample (well under 0.2px at mini-player size) before each
    // outer chain is resampled to OuterChainSamples. 4096 was 4x the work.
    const val OutlineSamples = 1024
    const val OuterChainSamples = 256
    const val SplitFraction = 0.5f
    // Facing straight edges, verified in custom pause.xml and Material 1.7.3
    // rounded/Pause.kt: y280..680 / 960, or y7..17 / 24 respectively.
    const val FaceTop = 7f / 24f
    const val FaceBottom = 17f / 24f
}

/**
 * The iOS 26 symbol morph: the triangle itself opens into the two bars (and
 * closes back), at constant size — no shrink, dip or crossfade hiding a swap.
 * One near-critically-damped spring, response 2π/√300 ≈ 0.36s, carries the
 * whole transition in both directions.
 */
private object PlayPauseMotionSpec {
    const val Threshold = 0.0001f
    const val MorphDamping = 0.92f
    const val MorphStiffness = 300f
}

class PlayerPlayPauseMotion internal constructor(
    internal val playing: State<Boolean>,
    internal val visible: State<Boolean>,
    internal val reduceMotion: State<Boolean>,
) {
    internal val morph = Animatable(if (playing.value) 1f else 0f,
        visibilityThreshold = PlayPauseMotionSpec.Threshold)
    internal var previousPlaying = playing.value
    internal var wasVisible = visible.value
    // Animatable resets its velocity when a keyed effect is cancelled. Retain
    // the last frame's velocity so reversing mid-morph continues from the
    // shape and speed on screen instead of restarting from rest.
    internal var morphVelocity = 0f

    internal fun target(): Float = if (playing.value) 1f else 0f

    /**
     * The morph progress to draw this frame: 0 is the play triangle, 1 the
     * pause bars. Whenever the change must not animate — first composition,
     * hidden or backgrounded, reduced motion — this is already the settled
     * target, so no frame ever shows a transition nobody asked to see. The
     * spring's slight overshoot past an endpoint is clamped: the settled
     * glyphs are the endpoints, never an extrapolation beyond them.
     */
    fun shownProgress(): Float =
        if (visible.value && wasVisible && !reduceMotion.value) {
            morph.value.coerceIn(0f, 1f)
        } else {
            target()
        }
}

/** No local playback Boolean: both target and semantics come from the caller. */
@Composable
fun rememberPlayerPlayPauseMotion(
    isPlaying: Boolean,
    active: Boolean,
    reduceMotion: Boolean,
): PlayerPlayPauseMotion {
    val foreground = rememberIsForeground()
    val playingState = rememberUpdatedState(isPlaying)
    val visibleState = rememberUpdatedState(active && foreground)
    val reduceState = rememberUpdatedState(reduceMotion)
    val motion = remember { PlayerPlayPauseMotion(playingState, visibleState, reduceState) }
    LaunchedEffect(isPlaying, active, foreground, reduceMotion) {
        // Only a state change seen while on screen animates. The first
        // composition starts settled (previousPlaying begins at the current
        // state), a change that happened while hidden or backgrounded lands
        // already settled, and reduced motion swaps dry.
        val animate = isPlaying != motion.previousPlaying && motion.wasVisible &&
            active && foreground && !reduceMotion
        motion.previousPlaying = isPlaying
        motion.wasVisible = active && foreground
        if (animate) {
            motion.morph.animateTo(
                targetValue = motion.target(),
                animationSpec = spring(
                    dampingRatio = PlayPauseMotionSpec.MorphDamping,
                    stiffness = PlayPauseMotionSpec.MorphStiffness,
                    visibilityThreshold = PlayPauseMotionSpec.Threshold,
                ),
                initialVelocity = motion.morphVelocity,
            ) {
                motion.morphVelocity = velocity
            }
            motion.morphVelocity = 0f
        } else {
            motion.morph.snapTo(motion.target())
            motion.morphVelocity = 0f
        }
    }
    return motion
}

/**
 * The two halves of a play↔pause morph, sampled once: each half pairs the
 * outline chain of one side of the triangle with the matching pause bar, so
 * drawing at a progress between 0 and 1 interpolates the real silhouettes.
 * Coordinates live in whatever space the source paths were built in; the
 * caller scales/translates into place when drawing.
 */
class PlayPauseMorphContours internal constructor(
    internal val halves: List<Pair<FloatArray, FloatArray>>,
)
// The halves are read-only once built, so a contours instance can be shared
// from a process-wide cache; the mutable drawing scratch cannot, and belongs
// to each glyph instance instead (see drawPlayPauseMorph).

/**
 * Builds morph contours from a play outline and the two pause bars, all in
 * one coordinate space. [faceTop]/[faceBottom] are the y of the bars' inner
 * straight edges' ends — the anchors the triangle's cut opens into.
 */
fun playPauseMorphContours(
    play: Path,
    pauseLeft: Path,
    pauseRight: Path,
    faceTop: Float,
    faceBottom: Float,
): PlayPauseMorphContours = PlayPauseMorphContours(
    buildMorphContours(play, listOf(pauseLeft, pauseRight), faceTop, faceBottom),
)

/**
 * Draws the morph at [progress] (0 play, 1 pause) in contour space; wrap in
 * a transform to place it. [blendMode] lets a caller punch the glyph out of
 * a filled circle with [BlendMode.Clear] exactly as it draws it in colour
 * with [BlendMode.SrcOver] — the silhouette is the same either way.
 *
 * [scratch] is the caller's own reusable path (`remember { Path() }` per
 * glyph instance): it is rewound and rewritten on every draw, so it must
 * never be shared between glyphs the way the cached [contours] are.
 */
fun DrawScope.drawPlayPauseMorph(
    contours: PlayPauseMorphContours,
    scratch: Path,
    progress: Float,
    color: Color,
    blendMode: BlendMode = BlendMode.SrcOver,
    alpha: Float = 1f,
) {
    val p = progress.coerceIn(0f, 1f)
    val path = scratch
    path.rewind()
    for (contour in contours.halves) {
        val from = contour.first
        val to = contour.second
        var i = 0
        while (i < from.size) {
            val x = from[i] + (to[i] - from[i]) * p
            val y = from[i + 1] + (to[i + 1] - from[i + 1]) * p
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            i += 2
        }
        path.close()
    }
    drawPath(path, color, alpha = alpha, blendMode = blendMode)
}

/** Original painter at exact endpoints; one compound, genuinely morphing fill between them. */
@Composable
fun PlayerPlayPauseGlyph(
    motion: PlayerPlayPauseMotion,
    play: ImageVector,
    pause: ImageVector,
    playPainter: Painter,
    pausePainter: Painter,
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    // Resource vectors may be empty until loaded. Do not cache that placeholder
    // as geometry, or replace today's loading/empty-vector behavior with a crash.
    val geometry = remember(play, pause) {
        if (play.root.size == 0 || pause.root.size == 0) null else morphContours(play, pause)
    }
    // This glyph's own drawing scratch: the contours come from a shared
    // cache, so the path rewritten each draw cannot live with them.
    val scratch = remember { Path() }
    Icon(
        painter = if (motion.playing.value) pausePainter else playPainter,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.drawWithCache {
            onDrawWithContent {
                val p = motion.shownProgress()
                if (geometry == null) {
                    this@onDrawWithContent.drawContent()
                } else if (p == 0f || p == 1f) {
                    if ((p == 1f) == motion.playing.value) {
                        this@onDrawWithContent.drawContent()
                    } else {
                        // During reversal, an endpoint can still be the
                        // outgoing state. Never draw the target icon there.
                        with(if (p == 0f) playPainter else pausePainter) {
                            draw(size = size, colorFilter = ColorFilter.tint(tint))
                        }
                    }
                } else {
                    scale(size.width / play.viewportWidth, size.height / play.viewportHeight,
                        pivot = Offset.Zero) {
                        drawPlayPauseMorph(geometry, scratch, p, tint)
                    }
                }
            }
        },
    )
}

/**
 * The contours depend only on the two vectors, which every caller passes as the
 * same Material singletons. Sampling them is thousands of PathMeasure calls, so
 * build them once per process instead of once per MiniPlayer/glass-bar instance
 * (each of which re-enters composition as the bar density changes). They are
 * read-only once built; each glyph keeps its own drawing scratch.
 */
private val morphContourCache =
    java.util.concurrent.ConcurrentHashMap<Pair<ImageVector, ImageVector>, PlayPauseMorphContours>()

private fun morphContours(play: ImageVector, pause: ImageVector): PlayPauseMorphContours =
    morphContourCache.computeIfAbsent(Pair(play, pause)) {
        val pauseNodes = (pause.root[0] as VectorPath).pathData
        val split = pauseNodes.indexOfLast { it is PathNode.MoveTo }
        PlayPauseMorphContours(
            buildMorphContours(
                play = (play.root[0] as VectorPath).pathData.toPath(),
                bars = listOf(
                    pauseNodes.subList(0, split).toPath(),
                    pauseNodes.subList(split, pauseNodes.size).toPath(),
                ),
                faceTop = pause.viewportHeight * MorphGeometry.FaceTop,
                faceBottom = pause.viewportHeight * MorphGeometry.FaceBottom,
            ),
        )
    }

/**
 * Anchor the cut's endpoints, not an arbitrary full-perimeter starting vertex.
 * Left outer chain is bottom -> top; right is top -> bottom. Closing each chain
 * makes the inner edge open linearly into the original Pause gap, without a twist.
 */
private fun buildMorphContours(
    play: Path,
    bars: List<Path>,
    faceTop: Float,
    faceBottom: Float,
): List<Pair<FloatArray, FloatArray>> {
    val triangle = sampleOutline(play)
    var left = triangle[0].x
    var right = left
    for (point in triangle) { left = minOf(left, point.x); right = maxOf(right, point.x) }
    val cut = left + (right - left) * MorphGeometry.SplitFraction
    val barOutlines = bars.map { sampleOutline(it) }
    val result = ArrayList<Pair<FloatArray, FloatArray>>(2)
    for (side in 0..1) {
        val half = clipAtCut(triangle, cut, side == 0)
        var top = half[0]
        var bottom = half[0]
        for (point in half) {
            if (point.x == cut) {
                if (top.x != cut || point.y < top.y) top = point
                if (bottom.x != cut || point.y > bottom.y) bottom = point
            }
        }
        val bar = barOutlines[side]
        var faceX = bar[0].x
        for (point in bar) faceX = if (side == 0) maxOf(faceX, point.x) else minOf(faceX, point.x)
        val faceTopPoint = Offset(faceX, faceTop)
        val faceBottomPoint = Offset(faceX, faceBottom)
        val from = if (side == 0) outerChain(half, bottom, top) else outerChain(half, top, bottom)
        val to = if (side == 0) {
            outerChain(bar, faceBottomPoint, faceTopPoint)
        } else {
            outerChain(bar, faceTopPoint, faceBottomPoint)
        }
        result.add(Pair(from, to))
    }
    return result
}

private fun sampleOutline(path: Path): List<Offset> {
    val measure = PathMeasure()
    measure.setPath(path, forceClosed = true)
    val length = measure.length
    val points = List(MorphGeometry.OutlineSamples) {
        measure.getPosition(length * it / MorphGeometry.OutlineSamples)
    }
    var area = 0f
    for (i in points.indices) {
        val a = points[i]
        val b = points[(i + 1) % points.size]
        area += a.x * b.y - a.y * b.x
    }
    // Material Pause has opposite winding to the custom player vectors.
    return if (area < 0f) points.asReversed() else points
}

private fun clipAtCut(points: List<Offset>, cut: Float, left: Boolean): List<Offset> {
    val result = ArrayList<Offset>()
    for (i in points.indices) {
        val a = points[i]
        val b = points[(i + 1) % points.size]
        val aInside = if (left) a.x <= cut else a.x >= cut
        val bInside = if (left) b.x <= cut else b.x >= cut
        if (aInside) result.add(a)
        if (aInside != bInside) {
            val t = (cut - a.x) / (b.x - a.x)
            result.add(Offset(cut, a.y + (b.y - a.y) * t))
        }
    }
    return result
}

private fun outerChain(points: List<Offset>, start: Offset, end: Offset): FloatArray {
    fun nearest(target: Offset): Int {
        var best = 0
        var distance = Float.POSITIVE_INFINITY
        for (i in points.indices) {
            val dx = points[i].x - target.x
            val dy = points[i].y - target.y
            val candidate = dx * dx + dy * dy
            if (candidate < distance) { distance = candidate; best = i }
        }
        return best
    }
    val chain = ArrayList<Offset>()
    chain.add(start)
    var i = nearest(start)
    val last = nearest(end)
    while (i != last) { chain.add(points[i]); i = (i + 1) % points.size }
    chain.add(end)
    val distances = FloatArray(chain.size)
    for (j in 1 until chain.size) {
        val dx = chain[j].x - chain[j - 1].x
        val dy = chain[j].y - chain[j - 1].y
        distances[j] = distances[j - 1] + sqrt(dx * dx + dy * dy)
    }
    val result = FloatArray(MorphGeometry.OuterChainSamples * 2)
    var segment = 1
    for (j in 0 until MorphGeometry.OuterChainSamples) {
        val d = distances[distances.size - 1] * j / (MorphGeometry.OuterChainSamples - 1)
        while (segment < distances.size - 1 && distances[segment] < d) segment++
        val span = distances[segment] - distances[segment - 1]
        val t = if (span > 0f) (d - distances[segment - 1]) / span else 0f
        result[2 * j] = chain[segment - 1].x + (chain[segment].x - chain[segment - 1].x) * t
        result[2 * j + 1] = chain[segment - 1].y + (chain[segment].y - chain[segment - 1].y) * t
    }
    return result
}
