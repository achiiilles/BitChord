package com.music.bitchord.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Grey stand-ins for content still on the wire, laid out to the same metrics as
 * the real rows and cards so nothing jumps when the data lands.
 */

/** How long one highlight sweep takes to cross a placeholder. */
private const val SHIMMER_PERIOD_MS = 1400

private val BlockShape = RoundedCornerShape(6.dp)
private val LineShape = RoundedCornerShape(4.dp)

// Ragged widths, so a run of rows reads as text rather than as a barcode.
private val TitleWidths = listOf(0.68f, 0.46f, 0.58f, 0.74f, 0.52f)
private val SubtitleWidths = listOf(0.34f, 0.44f, 0.27f, 0.38f, 0.31f)

/**
 * One placeholder block, with a highlight sweeping across it.
 *
 * The sweep is read inside the draw block rather than the composable body: a
 * screenful of these would otherwise recompose on every animation frame, and
 * all any of them needs per frame is a fresh gradient.
 */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier, shape: Shape = BlockShape) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.onSurfaceVariant
        .copy(alpha = 0.16f)
        .compositeOver(base)
    val sweep = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_PERIOD_MS, easing = LinearEasing)),
        label = "sweep",
    )
    Box(
        modifier
            .clip(shape)
            .drawWithCache {
                // The band travels from fully off one edge to fully off the
                // other, which leaves a beat of flat grey between passes rather
                // than a highlight permanently parked somewhere on the block.
                val band = size.width * 0.5f
                val startX = -band + sweep.value * (size.width + band * 2)
                val brush = Brush.horizontalGradient(
                    colors = listOf(base, highlight, base),
                    startX = startX,
                    endX = startX + band,
                )
                onDrawBehind { drawRect(brush) }
            },
    )
}

/** A placeholder for one line of text, sized as a fraction of its parent. */
@Composable
private fun SkeletonLine(fraction: Float, height: Dp, modifier: Modifier = Modifier) {
    ShimmerBox(
        modifier = modifier.fillMaxWidth(fraction).height(height),
        shape = LineShape,
    )
}

/**
 * Stands in for a section heading. Only the title line is drawn — most shelves
 * come back without a subtitle, and guessing wrong shifts everything under it.
 */
@Composable
fun SectionHeaderSkeleton(index: Int = 0) {
    Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp)) {
        SkeletonLine(fraction = TitleWidths[index % TitleWidths.size] * 0.7f, height = 18.dp)
    }
}

/**
 * Stands in for one `SongRow`, down to the 52dp of artwork and the 20dp gutter.
 * [circular] matches the browse rows, where artists are drawn as circles.
 */
@Composable
fun SongRowSkeleton(
    index: Int = 0,
    circular: Boolean = false,
    withArtwork: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (withArtwork) {
            ShimmerBox(Modifier.size(52.dp), if (circular) CircleShape else RoundedCornerShape(8.dp))
        } else {
            // An album tracklist has no thumbnails — a number stands where
            // other rows draw artwork. A photo-shaped placeholder beside
            // every title reads as leftovers from another screen.
            ShimmerBox(Modifier.width(18.dp).height(14.dp), LineShape)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            SkeletonLine(fraction = TitleWidths[index % TitleWidths.size], height = 14.dp)
            if (withArtwork) {
                Spacer(Modifier.height(7.dp))
                SkeletonLine(fraction = SubtitleWidths[index % SubtitleWidths.size], height = 11.dp)
            }
        }
        if (!withArtwork) {
            Spacer(Modifier.width(14.dp))
            ShimmerBox(Modifier.width(34.dp).height(12.dp), LineShape)
        }
    }
}

/** A run of track-row placeholders, for search hits and release track lists. */
fun LazyListScope.songListSkeleton(
    count: Int = 8,
    keyPrefix: String = "skeleton:song",
    circular: Boolean = false,
    alpha: Float = 1f,
    withArtwork: Boolean = true,
) {
    items(count, key = { "$keyPrefix:$it" }) { index ->
        Box(Modifier.graphicsLayer { this.alpha = alpha }) {
            SongRowSkeleton(index = index, circular = circular, withArtwork = withArtwork)
        }
    }
}

/** Reserved at the top of Play while Recents loads. */
fun LazyListScope.recentlyPlayedSkeleton() {
    item(key = "skeleton:recently-played") {
        Column(Modifier.padding(bottom = 26.dp)) {
            RecentsHeaderSkeleton()
            BoxWithConstraints {
                val columnWidth = trackColumnWidth(maxWidth)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    userScrollEnabled = false,
                ) {
                    item {
                        Column(Modifier.width(columnWidth)) {
                            repeat(4) { index -> CompactSongRowSkeleton(index) }
                        }
                    }
                }
            }
        }
    }
}

/** Recents heading placeholder. */
@Composable
private fun RecentsHeaderSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            SkeletonLine(fraction = TitleWidths.first() * 0.7f, height = 18.dp)
        }
    }
}

/**
 * The compact carousel of square cards.
 *
 * Built on a [LazyRow] with scrolling off rather than a plain [Row], so a card
 * running past the right edge is measured and clipped exactly as the real
 * shelf's is — which is the whole point of a skeleton.
 */
@Composable
fun ShelfSkeleton(index: Int = 0, cardWidth: Dp = SHELF_CARD_WIDTH, cardCorner: Dp = 12.dp) {
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeaderSkeleton(index = index)
        LazyRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            userScrollEnabled = false,
        ) {
            items(3) { card ->
                Column(Modifier.width(cardWidth)) {
                    ShimmerBox(
                        modifier = Modifier.width(cardWidth).aspectRatio(1f),
                        shape = RoundedCornerShape(cardCorner),
                    )
                    Spacer(Modifier.height(12.dp))
                    SkeletonLine(fraction = TitleWidths[card % TitleWidths.size], height = 13.dp)
                    Spacer(Modifier.height(6.dp))
                    SkeletonLine(fraction = SubtitleWidths[card % SubtitleWidths.size], height = 11.dp)
                }
            }
        }
    }
}

/** Home and Explore while the first page of shelves is still loading. */
fun LazyListScope.feedSkeleton(shelves: Int = 3) {
    items(shelves, key = { "skeleton:shelf:$it" }) { index ->
        ShelfSkeleton(index = index)
    }
}

/** Appended to the feed while a further page of shelves is on its way. */
fun LazyListScope.feedMoreSkeleton() {
    item(key = "skeleton:more") { ShelfSkeleton() }
}

/**
 * The Library page's row of Replay cards while the listening history is still
 * being read — two cards at the real ones' 300dp width, credit-card ratio and
 * corner, so the row lands in place rather than pushing the shelves down.
 */
@Composable
fun ReplayCardRowSkeleton(modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier.padding(vertical = 6.dp),
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false,
    ) {
        items(2) {
            ShimmerBox(
                modifier = Modifier.width(300.dp).aspectRatio(1.586f),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}

/** The signed-in library: saved collections, then the run of liked tracks. */
fun LazyListScope.librarySkeleton() {
    item(key = "skeleton:library:shelf") { ShelfSkeleton() }
    item(key = "skeleton:library:header") { SectionHeaderSkeleton(index = 1) }
    songListSkeleton(count = 7, keyPrefix = "skeleton:library:song")
}

/** The Play / Shuffle pair, which only appears once there is something to play. */
@Composable
private fun DetailActionsSkeleton(isArtist: Boolean) {
    // Mirrors the real row's own geography — secondary actions grouped at
    // the left, the big play button alone at the right — so the placeholders
    // read as this page's buttons arriving, not as another page's buttons
    // bleeding through. Row height comes from the play button in both.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER + 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isArtist) {
            ShimmerBox(Modifier.width(130.dp).height(50.dp), CircleShape)
        } else {
            ShimmerBox(Modifier.size(48.dp), CircleShape)
            Spacer(Modifier.width(10.dp))
            ShimmerBox(Modifier.size(48.dp), CircleShape)
        }
        Spacer(Modifier.weight(1f))
        ShimmerBox(Modifier.size(72.dp), CircleShape)
    }
}

/**
 * An album, playlist or artist page below its header — the header itself is
 * drawn from what the row that was tapped already knew, so it never waits.
 */
fun LazyListScope.detailSkeleton(isArtist: Boolean, album: Boolean = false) {
    if (isArtist) {
        item(key = "skeleton:detail:actions") {
            Column(Modifier.graphicsLayer { alpha = 0.4f }) {
                DetailActionsSkeleton(isArtist = true)
                Spacer(Modifier.height(22.dp))
            }
        }
        item(key = "skeleton:detail:top") {
            Column(Modifier.graphicsLayer { alpha = 0.4f }) {
                SectionHeaderSkeleton()
                // Top songs page four at a time — see [trackColumnWidth] for how
                // wide a page lands.
                BoxWithConstraints {
                    val columnWidth = trackColumnWidth(maxWidth)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        userScrollEnabled = false,
                    ) {
                        item {
                            Column(Modifier.width(columnWidth)) {
                                repeat(4) { index -> CompactSongRowSkeleton(index) }
                            }
                        }
                    }
                }
            }
        }
        item(key = "skeleton:detail:sections") {
            Box(Modifier.graphicsLayer { alpha = 0.4f }) {
                ShelfSkeleton(index = 2, cardCorner = 10.dp)
            }
        }
        return
    }
    if (album) {
        // #163 (item 6): as linhas numeradas de 44dp, com o número reservado na
        // coluna dele. A fileira de ações não mora mais aqui: ela é desenhada
        // DENTRO do cabeçalho (DetailScreen), antes da descrição, para a
        // divisória cair depois dela - o mesmo lugar da página carregada.
        items(8, key = { "skeleton:detail:album-song:$it" }) { index ->
            Box(Modifier.graphicsLayer { alpha = 0.4f }) {
                AlbumTrackRowSkeleton(index, withDivider = index < 7)
            }
        }
        item(key = "skeleton:detail:album-end") {
            Column(Modifier.graphicsLayer { alpha = 0.4f }) {
                Spacer(Modifier.height(16.dp))
            }
        }
        return
    }
    item(key = "skeleton:detail:actions") {
        Column(Modifier.graphicsLayer { alpha = 0.4f }) {
            DetailActionsSkeleton(isArtist = false)
            Spacer(Modifier.height(20.dp))
        }
    }
    songListSkeleton(count = 8, keyPrefix = "skeleton:detail:song", alpha = 0.4f, withArtwork = false)
}

/** A fileira de ações do álbum no desenho real: 44dp à esquerda, play de 56dp à direita. */
@Composable
fun AlbumDetailActionsSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // A fileira real recua 22dp e desloca os círculos 7dp à esquerda: o
            // primeiro círculo começa em 15dp e o play termina a 22dp da borda.
            .padding(start = 15.dp, end = PAGE_GUTTER + 6.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBox(Modifier.size(44.dp), CircleShape)
        ShimmerBox(Modifier.size(44.dp), CircleShape)
        Spacer(Modifier.weight(1f))
        ShimmerBox(Modifier.size(56.dp), CircleShape)
    }
}

/**
 * Uma linha numerada da tracklist do álbum com as medidas de `SongRow`:
 * 44dp, número em coluna fixa de 20dp, 6dp até o título, a minutagem em 32dp e
 * a coluna do ⋮ (36dp depois de 12dp), fechada pela mesma divisória da página.
 */
@Composable
private fun AlbumTrackRowSkeleton(index: Int, withDivider: Boolean = true) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 3.dp)
                .heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                ShimmerBox(Modifier.width(10.dp).height(12.dp), LineShape)
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                SkeletonLine(fraction = TitleWidths[index % TitleWidths.size], height = 14.dp)
            }
            Spacer(Modifier.width(12.dp))
            ShimmerBox(Modifier.width(32.dp).height(11.dp), LineShape)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
                ShimmerBox(Modifier.size(4.dp), CircleShape)
            }
        }
        if (withDivider) {
            ShimmerBox(
                Modifier
                    .padding(
                        start = NUMBERED_ROW_DIVIDER_INSET,
                        end = PAGE_GUTTER + 6.dp,
                    )
                    .fillMaxWidth()
                    .height(1.dp),
            )
        }
    }
}

/** The tighter row used inside the artist page's top-songs pager. */
@Composable
private fun CompactSongRowSkeleton(index: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBox(Modifier.size(48.dp), RoundedCornerShape(7.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            SkeletonLine(fraction = TitleWidths[index % TitleWidths.size], height = 14.dp)
            Spacer(Modifier.height(6.dp))
            SkeletonLine(fraction = SubtitleWidths[index % SubtitleWidths.size], height = 11.dp)
        }
    }
}
