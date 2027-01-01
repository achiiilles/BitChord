package com.music.bitchord.ui.screens

import com.music.bitchord.ui.components.PullToRefresh
import com.music.bitchord.ui.LocalPullToRefreshEnabled
import com.music.bitchord.ui.components.trackArtSize
import com.music.bitchord.ui.utils.appliedOffsetYOrZero
import com.music.bitchord.data.AppleArtistPhotos
import com.music.bitchord.data.LikeState
import com.music.bitchord.data.MusicBrainzCredits
import com.music.bitchord.data.metadata.HiddenTracksStore
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.metadata.ReleaseTypes
import com.music.bitchord.data.metadata.LocalTrackRows
import com.music.bitchord.data.metadata.LocalTrackStore
import com.music.bitchord.data.metadata.AlbumDiscs
import com.music.bitchord.data.model.LikeStatus
import android.os.Build
import android.text.format.DateFormat
import com.music.bitchord.R

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberOverscrollEffect
import com.music.bitchord.ui.components.liquidGlassRim
import com.music.bitchord.ui.components.continuous
import com.music.bitchord.ui.components.FadingText
import com.music.bitchord.ui.components.ExplicitBadge
import com.music.bitchord.ui.components.longPressMenuClickable
import com.music.bitchord.ui.components.menuAnchor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import com.music.bitchord.data.model.LibraryState
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Velocity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.crossfade
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.AsyncImagePainter
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.transformations
import android.graphics.Bitmap
import android.content.Context
import coil3.size.Size
import coil3.transform.Transformation
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import com.music.bitchord.data.LocalGroups
import com.music.bitchord.data.OfflinePlaylists
import com.music.bitchord.download.Downloads
import com.music.bitchord.download.OfflineAlbums
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.ui.components.QueueActionNotice
import com.music.bitchord.ui.components.QueueActionNoticeHost
import com.music.bitchord.data.matchesSearch
import com.music.bitchord.data.sortedForLibrary
import com.music.bitchord.data.useTrackTags
import com.music.bitchord.ui.components.CoverPlaceholder
import com.music.bitchord.ui.components.SELECTED_TAB_BLUE
import com.music.bitchord.data.canvas.AppleArtistArt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.music.bitchord.data.canvas.AlbumDescription
import com.music.bitchord.data.canvas.AlbumDescriptionLookup
import com.music.bitchord.data.canvas.AlbumDescriptionRepository
import com.music.bitchord.data.DebugLog as Log
import com.music.bitchord.data.canvas.AppleArtistArtRepository
import com.music.bitchord.data.canvas.appleCatalogue
import com.music.bitchord.data.canvas.ArtistSignature
import com.music.bitchord.data.canvas.ArtistSignatureRepository
import com.music.bitchord.data.canvas.SignatureInkTransformation
import com.music.bitchord.data.canvas.keyColors
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import com.music.bitchord.data.canvas.CanvasArtwork
import com.music.bitchord.data.canvas.CanvasSource
import com.music.bitchord.data.canvas.CanvasRepository
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.HERO_ART_PX
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.settings.SongSort
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SubscriptionState
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.data.model.playingRowMatcher
import com.music.bitchord.data.model.albumArtistsOf
import com.music.bitchord.data.model.creditedArtistsOf
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.DOWNLOAD_STATE_DOWNLOAD
import com.music.bitchord.ui.components.DOWNLOAD_STATE_DOWNLOADED
import com.music.bitchord.ui.components.DOWNLOAD_STATE_ERROR
import com.music.bitchord.ui.components.DOWNLOAD_STATE_LOADING
import com.music.bitchord.ui.components.DOWNLOAD_STATE_PROGRESS
import com.music.bitchord.ui.components.DownloadGlyph
import com.music.bitchord.ui.components.DownloadedBadge
import com.music.bitchord.ui.components.rememberDownloadAction
import com.music.bitchord.ui.components.PageBarColors
import com.music.bitchord.ui.components.PageBarPaint
import com.music.bitchord.ui.components.glassContentColor
import com.music.bitchord.ui.components.perceivedSurface
import com.music.bitchord.ui.components.rememberPageBarColors
import com.music.bitchord.ui.components.ExplicitSongTitle
import com.music.bitchord.ui.components.LIBRARY_GRID_SPACING
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.NUMBERED_ROW_DIVIDER_INSET
import com.music.bitchord.ui.components.RowMoreButton
import com.music.bitchord.ui.components.RenderScriptBlur
import com.music.bitchord.ui.components.ROW_DIVIDER_INSET
import com.music.bitchord.ui.components.SHELF_CARD_WIDTH
import com.music.bitchord.ui.components.SongRow
import com.music.bitchord.ui.components.SearchPlayingBars
import com.music.bitchord.ui.components.libraryGrid
import com.music.bitchord.ui.components.lightweightLiquidGlass
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.components.AlbumDetailActionsSkeleton
import com.music.bitchord.ui.components.AnimatedCover
import com.music.bitchord.ui.components.detailSkeleton
import com.music.bitchord.ui.components.topBarContentPadding
import com.music.bitchord.ui.components.artworkTopBarContentPadding
import com.music.bitchord.ui.components.ArtworkTopBarContentGap
import com.music.bitchord.ui.components.trackColumnWidth
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.graphics.FADE_CURVE_STOPS
import com.music.bitchord.ui.graphics.smootherStep
import com.music.bitchord.ui.graphics.toImageBitmap
import com.music.bitchord.ui.player.CanvasArtworkPlayer
import com.music.bitchord.ui.player.PlayPauseMorphContours
import com.music.bitchord.ui.player.drawPlayPauseMorph
import com.music.bitchord.ui.player.playPauseMorphContours
import com.music.bitchord.ui.player.rememberPlayerPlayPauseMotion
import com.music.bitchord.ui.player.additiveChrome
import com.music.bitchord.ui.player.vibrantChrome
import com.music.bitchord.ui.theme.ArtworkPalette
import com.music.bitchord.ui.theme.stableStatusBarInsets
import com.music.bitchord.ui.theme.rememberArtworkPalette
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt
import java.io.File
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale


private const val MAX_ARTIST_SONGS = 20
private const val SONGS_PER_COLUMN = 4
private const val ARTIST_ROW_MAX_ITEMS = 5

/** The artist photo, very slightly taller than it is wide. */
private const val ARTIST_PHOTO_RATIO = 0.95f

/** The framed sleeve on a release page, as a fraction of the page width. */
private const val SLEEVE_FRACTION = 0.76f

/** ...and of its height, so a landscape window still shows the title under it. */
private const val SLEEVE_MAX_HEIGHT = 0.5f

/**
 * O mesmo raio dos cards das fileiras abaixo: a capa grande e a fileira de
 * "Mais de" e "Lançamentos" passam a ter o mesmo canto.
 */
internal val SLEEVE_SHAPE = RoundedCornerShape(10.dp)
private val ALBUM_SLEEVE_SHAPE = RoundedCornerShape(8.dp)
/**
 * Sombra da capa: curta e densa junto da borda. Os dezoito dp de antes abriam
 * um halo largo que some no fundo escuro e embaça o claro; dez com alfa
 * explícito cola a sombra na capa, que é o que dá o degrau de profundidade.
 */
private val SLEEVE_SHADOW = 10.dp
private val SLEEVE_SHADOW_AMBIENT = Color.Black.copy(alpha = 0.16f)
private val SLEEVE_SHADOW_SPOT = Color.Black.copy(alpha = 0.30f)

private const val ALBUM_BACKDROP_FADE_FRACTION = 0.22f

/**
 * The tallest a full-bleed sleeve may be, as a fraction of the page's height.
 * A square the page's width that would stand taller than this — a landscape
 * window, a wide tablet — keeps the framed sleeve, so the title is never
 * pushed off the bottom of the screen.
 */
private const val FULL_BLEED_MAX_HEIGHT = 0.62f

/** How much of a full-bleed sleeve's foot dissolves into the page — the player's banner's share. */
private const val FULL_BLEED_FADE_FRACTION = 0.42f

/** #253: quanto da capa em tela cheia do ALBUM se dissolve no pe. A playlist
 *  continua com FULL_BLEED_FADE_FRACTION (0.42). */
private const val ALBUM_BLEED_FOOT_FADE = 0.30f

/**
 * A mola da capa 1:1 <-> 3:4 (largura, altura, topo, canto e pe da capa sangrada).
 * Mais lenta que a mola do app (380) de proposito: e um elemento so crescendo
 * para a tela cheia e voltando, nos dois sentidos com a mesma duracao, como o
 * toque na arte do Apple Music no iOS 26. O amortecimento e o do app (0,85):
 * so o stiffness muda, para a morph ser legivel em vez de um pulo de ~200ms.
 * Quem chama pode interromper no meio: o proximo alvo parte do valor atual.
 */
private const val ALBUM_COVER_SPRING_DAMPING = 0.85f
private const val ALBUM_COVER_SPRING_STIFFNESS = 200f

/**
 * O teto do decode da capa do álbum: a rendition pedida é a maior que o
 * servidor tiver ([HERO_ART_PX]), mas o bitmap decodificado para só até
 * 1600px — cobre o 3:4 em tela QHD (1440 de altura) sem carregar um
 * original de 3000px (36MB) para a memória por uma tela de 720px.
 * Catálogos comuns param em 1400px na fonte, então isto quase nunca corta.
 */
private const val ALBUM_HERO_DECODE_PX = 1600

/**
 * #253: alfa de palette.background no pe da capa em tela cheia. t=0 no topo do
 * esfumado, t=1 no pe da capa. t*t antes do smootherStep mantem a capa limpa
 * ate perto do titulo e concentra o forte nos ultimos ~20% acima do pe.
 */
private fun albumBleedFootAlpha(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return smootherStep(c * c)
}

/**
 * A emenda do pé da capa sangrada: o degradê antigo terminava exatamente na
 * borda inferior da caixa da capa, com alfa 1 só no último pixel. Na escala
 * do cartão do editor (e sobre a superfície do vídeo) a fileira da borda
 * escapava do retângulo do degradê e aparecia uma linha da capa crua entre
 * o esfumado e o fundo da página. Agora o alfa chega a 100% da cor do fundo
 * [ALBUM_BLEED_FOOT_SOLID_BEFORE] antes da borda e a camada continua sólida
 * [ALBUM_BLEED_FOOT_OVERLAP] abaixo dela, por cima de estática, canvas e
 * animada manual: não sobra fileira para vazar, nem degrau de cor — a curva
 * já chega com derivada zero no trecho sólido.
 */
private val ALBUM_BLEED_FOOT_SOLID_BEFORE = 16.dp
private val ALBUM_BLEED_FOOT_OVERLAP = 28.dp

/**
 * O esfumado do pé da capa sangrada como camada própria, desenhada depois da
 * caixa da capa (página e cartão do editor usam esta mesma). [fadeHeight] é
 * a altura do esfumado dentro da capa (a fração de sempre da altura dela);
 * a camada mede isso mais a sobreposição sólida abaixo da borda. Quem chama
 * posiciona o topo dela em `pé da capa - fadeHeight`. [alphaScale] é o
 * progresso da sangria: na capa emoldurada o esfumado some junto com ela.
 */
@Composable
private fun AlbumBleedFootFade(
    color: Color,
    alphaScale: Float,
    fadeHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val solidBefore = ALBUM_BLEED_FOOT_SOLID_BEFORE.coerceAtMost(fadeHeight / 2)
    val totalHeight = fadeHeight + ALBUM_BLEED_FOOT_OVERLAP
    Box(
        modifier
            .height(totalHeight)
            .background(
                Brush.verticalGradient(
                    colorStops = Array(FADE_CURVE_STOPS + 1) { i ->
                        val t = i / FADE_CURVE_STOPS.toFloat()
                        // A curva fecha (alfa 1) solidBefore acima da borda
                        // da capa e fica sólida até o fim da sobreposição.
                        val u = t * totalHeight.value /
                            (fadeHeight - solidBefore).value
                        t to color.copy(
                            alpha = albumBleedFootAlpha(u) * alphaScale,
                        )
                    },
                ),
            ),
    )
}

/** How far the title rides up into that dissolve, where the sleeve has all but gone. */
private val FULL_BLEED_TITLE_OVERLAP = 44.dp



/**
 * #236: altura do degradê que apaga o brilho abaixo do pé da capa até a cor
 * exata da página. Antes o halo do AlbumCoverGlow terminava (raio 1,05 do
 * lado da capa) em cima da fileira de botões, com a borda visível; 120dp em
 * smootherStep levam a cor do fundo pura para bem antes dos botões.
 */
private val ALBUM_GLOW_FOOT_FADE = 120.dp

/** Shuffle and the library/download action either side of the release page's Play pill. */
private val RELEASE_SIDE_BUTTON = 50.dp
private val RELEASE_ACTION_GAP = 14.dp

/** Past this the Play pill stops growing, so a tablet doesn't get a bar. */
private val RELEASE_ACTIONS_MAX_WIDTH = 420.dp
private val PILL_SHAPE = RoundedCornerShape(12.dp)

/**
 * Where the search field sits once it is open — directly under the header,
 * which is item zero. The one place that has to know, so that opening the
 * search can carry the page up to it.
 */
private const val SEARCH_ITEM_INDEX = 1

/** The inset the header text and the action pills share. */
private val HEADER_GUTTER = PAGE_GUTTER + 8.dp

/** Extra breathing room for the editorial copy on album and artist pages. */
internal val ABOUT_GUTTER = PAGE_GUTTER + 6.dp

/**
 * #206/#238/#255: a telha do E no claro da página do álbum. No claro colorido
 * (tinta escura) é a tintura única da página (palette.onBackgroundDetail);
 * a letra continua sendo o FURO do ExplicitBadge (letterColor = null), então
 * mostra a cor da página atrás e o contraste E x telha é o da paleta contra a
 * página (>= 4,5:1). No escuro e na capa neutra devolve null: o E segue o
 * caminho de antes (#194: branco a 55% somado no escuro; tinta do tema na
 * neutra clara). [tint] permite à página de informações manter o tom que ela
 * já tinha (#219).
 */
internal fun albumExplicitBadgeSurface(
    palette: ArtworkPalette,
    tint: Color = palette.onBackgroundDetail,
): Color? =
    if (palette.onBackground == Color.White || palette.onBackground == Color.Black) {
        null
    } else {
        tint
    }

/**
 * #191: o pé da tracklist (data, contagem e ℗) em 15sp SemiBold, as três
 * linhas em palette.onBackground; o ℗ entra no corpo do texto, 1×, sem
 * BaselineShift.
 */
private const val ALBUM_FOOTER_LINE_SIZE = 15f

/** #181: respiro entre as linhas do pé da tracklist (data, contagem, ℗). */
private val ALBUM_FOOTER_LINE_GAP = 2.dp

/** #258: os dois lados do degrau das prateleiras, 32dp cada: do fim do
 *  rodapé (℗) até o começo do degrau, e do degrau até o primeiro título. */
private val ALBUM_SHELF_STEP_GAP = 32.dp

/** #279: respiro antes das prateleiras seguintes (era 6dp, colado). A primeira
 *  continua com ALBUM_SHELF_STEP_GAP do degrau. */
private val ALBUM_SHELF_HEADING_GAP = 16.dp

/**
 * #181: a data de lançamento do álbum por extenso, no idioma do app. O
 * MusicBrainz guarda a data em ISO e ela pode vir parcial: "2016-05-20" vira
 * "20 de maio de 2016" em pt-BR e "May 20, 2016" em inglês; "2016-05" vira
 * "maio de 2016" / "May 2016"; "2016" fica "2016". O padrão de cada caso vem
 * do próprio Android (getBestDateTimePattern), que já sabe escrever mês e
 * ordem da data em cada idioma, sem tabela de meses feita à mão. Null quando
 * não há ano de quatro dígitos; um dia que não existe naquele mês (2016-02-31)
 * faz a linha descer para mês e ano.
 */
private fun albumReleaseDateText(iso: String, locale: Locale): String? {
    val parts = iso.trim().split('-')
    val year = parts.getOrNull(0)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
        ?: return null
    val month = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 }
    var day = parts.getOrNull(2)?.toIntOrNull()?.takeIf { it in 1..31 }
    val yearInt = year.toInt()
    val monthIndex = (month ?: 1) - 1
    val calendar = Calendar.getInstance(Locale.ROOT).apply {
        clear()
        set(yearInt, monthIndex, day ?: 1)
    }
    val rolled = day != null && (
        calendar.get(Calendar.DAY_OF_MONTH) != day ||
            calendar.get(Calendar.MONTH) != monthIndex
        )
    if (rolled) {
        day = null
        calendar.set(yearInt, monthIndex, 1)
    }
    val skeleton = when {
        month != null && day != null -> "dMMMMy"
        month != null -> "MMMMy"
        else -> "y"
    }
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return runCatching { SimpleDateFormat(pattern, locale).format(calendar.time) }.getOrNull()
}

/** A folga entre o pé da capa e o título, a mesma para um, dois ou três versos do título. */
internal val GAP_CAPA_TITULO = 12.dp


/**
 * O experimento do #116: a escala da página de álbum, só onde AlbumHeaderBlock
 * recebe albumScale = true e no AlbumArtworkBackground da página de álbum.
 * A página de informações do álbum continua com os valores de sempre.
 */
private const val ALBUM_SLEEVE_FRACTION = 0.66f
private val ALBUM_GAP_CAPA_TITULO = 18.dp
private val ALBUM_TITLE_ARTIST_GAP = 10.dp
private val ALBUM_ARTIST_META_GAP = 7.dp
private val ALBUM_META_ACTIONS_GAP = 4.dp
private val ALBUM_ACTIONS_DESCRIPTION_GAP = 4.dp

/** #256: nos álbuns SEM descrição, o offset de 10dp do cabeçalho come ~7dp do vão
 *  de cima; com 19dp a fileira (56dp) fica centrada: 12dp da linha de metadados
 *  até o topo do play e 12dp do pé do play até a divisória da tracklist. */
private val ALBUM_NO_DESCRIPTION_META_ACTIONS_GAP = 19.dp
private val ALBUM_NO_DESCRIPTION_ACTIONS_GAP = 12.dp

/** #257: nos álbuns COM descrição, o offset de 10dp do cabeçalho come ~7dp do vão
 *  de cima; com 15dp o play fica a ~8dp ópticos da linha de metadados, igual aos
 *  ~8dp (4dp do spacer + ~4dp da caixa da 1ª linha) até a descrição. */
private val ALBUM_META_ACTIONS_DESCRIPTION_GAP = 15.dp

/**
 * O #118: o respiro entre a barra e a capa da página do álbum desce de 16dp
 * (ArtworkTopBarContentGap) para 8dp; capa, título, artista, linha e botões
 * sobem os mesmos 8dp, porque tudo vive no mesmo Column.
 */
private val ALBUM_ARTWORK_TOP_GAP = 8.dp

/**
 * #130/#154/#157/#169, o brilho atrás da capa da página de álbum.
 *
 * São duas camadas de luz, na mesma Canvas, e nesta ordem:
 *
 * 1) A luz da cor: um gradiente radial na cor de destaque da página, do centro
 *    da capa até GLOW_FALLBACK_RADIUS vezes o lado dela. É a luz que aparece
 *    enquanto a capa carrega e continua acesa depois também, com a mesma força:
 *    é ela que dá presença ao halo e é o que impede o brilho de sumir quando a
 *    capa chega.
 * 2) A própria capa: um bitmap de GLOW_PX px, desfocado com o gaussiano do
 *    Android (RenderScriptBlur), desenhado com GLOW_SCALE vezes o lado dela e
 *    somado por cima (BlendMode.Plus) com GLOW_ART_WEIGHT. Ela põe as cores
 *    dela dentro da luz e nunca escurece o que já estava aceso.
 *
 * A máscara da capa é a do #157: um círculo centrado na capa, com o raio (em
 * fração do lado da capa) caindo de 1 a 0 por smootherStep de GLOW_START a
 * GLOW_END. Na borda da capa a luz da capa entra em ~55% e nas quinas em ~17%,
 * então não há aro na borda nem contorno quadrado.
 *
 * GLOW_ALPHA_DARK e GLOW_ALPHA_LIGHT são a força da camada da capa no tema
 * escuro e no claro; a luz da cor usa GLOW_FALLBACK_ALPHA nos dois.
 */
private const val GLOW_PX = 96
private const val GLOW_BLUR_RADIUS = 25f

/**
 * O bitmap cobre GLOW_SCALE vezes o lado da capa, centrado: com 2,4 o círculo
 * do halo (raio até GLOW_END = 1 lado de capa) cabe inteiro, com folga de
 * alpha zero antes da borda do bitmap, e o mesmo desfoque fica mais espalhado.
 */
private const val GLOW_SCALE = 2.4f

/** Onde a luz da capa começa a cair e onde zera, em raio = fração do lado da capa. */
private const val GLOW_START = 0.05f
private const val GLOW_END = 1.0f
private const val GLOW_ALPHA_DARK = 0.18f
private const val GLOW_ALPHA_LIGHT = 0.10f

/** A capa entra em crossfade, não de estalo; a luz da cor não pisca. */
private const val GLOW_FADE_IN_MS = 320

/**
 * A luz da cor: sempre acesa, com a força e o alcance do carregamento. O raio
 * 1,05 deixa ela apagar no mesmo lugar em que a máscara da capa zera (1,0), de
 * modo que o halo tem uma borda só, sem degrau entre as duas camadas.
 */
private const val GLOW_FALLBACK_ALPHA = 0.18f
private const val GLOW_FALLBACK_RADIUS = 1.05f

/**
 * Quanto da própria capa entra somando por cima da luz da cor, de 0 a 1. Em
 * 0,35 ela colore a luz sem estourar; 0,50 deixa a capa bem mais presente e
 * 0,20 deixa quase só a luz da cor.
 */
private const val GLOW_ART_WEIGHT = 0.35f

/**
 * #175: a capa afundando atrás do título ao rolar, como no Apple Music.
 *
 * Tudo é função só do rolar, em "lados de capa" rolados (1,0 = rolou uma
 * capa inteira): o primeiro pixel de rolagem já encolhe a capa, e nada de
 * animação de tempo. A capa fica para trás da lista (anda 78% do que ela
 * rola), o título e o artista sobem e passam por cima dela, e ela vai
 * encolhendo 10% e ficando translúcida até sumir.
 */
private const val COVER_SINK_LAG = 0.22f          // a capa anda 78% do que a lista rola
private const val COVER_SINK_SHRINK = 0.10f       // 1 -> 0,90
private const val COVER_SINK_SHRINK_END = 1.20f   // lados de capa até o encolhimento terminar
private const val COVER_SINK_FADE_START = 0.60f   // onde começa a ficar translúcida
private const val COVER_SINK_FADE_END = 1.25f     // onde ela some de vez

/**
 * O mesmo afundar na capa sangrada (3:4 animada/estática, foto/vídeo manual,
 * 1:1 sangrada): o texto sobe por cima da foto como na emoldurada. Encolher
 * abriria faixas da cor da página nas laterais, então aqui a capa fica para
 * trás no mesmo atraso, amplia um tiquinho ancorada no pé (profundidade sem
 * faixa) e quem dissolve é um véu na cor da página por cima dela — é ele que
 * garante o título, o artista e a tracklist legíveis sobre qualquer foto,
 * clara ou escura, enquanto sobem. O véu assenta em meio lado de capa
 * rolado: o título alcança a foto crua bem antes disso, então a rampa é
 * curta de propósito. Na emoldurada o véu entra mais fraco (a capa já some
 * pelo alfa) só para o texto não brigar com a foto no caminho.
 */
private const val COVER_BLEED_ZOOM = 0.05f        // 1 -> 1,05 ancorado no pé
private const val COVER_BLEED_ZOOM_END = 1.0f     // lados de capa até o zoom terminar
private const val COVER_VEIL_END = 0.50f          // lados de capa até o véu assentar
private const val COVER_VEIL_FRAMED = 0.40f       // força do véu na emoldurada

/** Topo do conteúdo da página do álbum: barra de status + 56dp da barra + 8dp. */
@Composable
private fun albumArtworkTopBarContentPadding(): Dp =
    artworkTopBarContentPadding() - ArtworkTopBarContentGap + ALBUM_ARTWORK_TOP_GAP

/** The artist bio and everything below it: the page edge every page shares. */
private val ARTIST_CONTENT_GUTTER = PAGE_GUTTER

/**
 * How far past the foot of the artist photo the name is allowed to hang.
 *
 * Sat flush to the bottom of the picture it lands wherever the picture happens
 * to be busy, and on a photo with anything going on down there the name reads
 * as part of it rather than as a caption to it. Dropped clear, it sits on the
 * blurred colour instead, which has nothing in it to compete.
 */
private val HEADER_DROP = 44.dp

/** How far the artist name/logo and everything under it sit above the usual [HEADER_DROP]. */
private val ARTIST_HEADER_LIFT = 64.dp

/** The artist action row: a large Play flanked by two smaller glass circles. */
private val ARTIST_PLAY_BUTTON = 70.dp

/** A larger share of a smaller circle than the release headers' 0.44. */
private const val ARTIST_PLAY_ICON_SCALE = 0.56f
private val ARTIST_SIDE_BUTTON = 52.dp
private val ARTIST_ACTION_GAP = 24.dp

/** The title logo's widest share of the page, and tallest share of the photo. */
private const val ARTIST_LOGO_WIDTH = 0.82f

/** The signature closing the About section. */
private val ABOUT_LOGO_HEIGHT = 56.dp

/** A signature is drawn at this share of a title logo's size. */
private const val SIGNATURE_SCALE = 0.7f
private const val ARTIST_LOGO_MAX_HEIGHT = 0.30f

private const val LOGO_RETRIES = 2
private const val LOGO_RETRY_DELAY_MS = 800L

/** Vector signatures decode at this width so small files stay crisp laid out large. */
private const val SVG_DECODE_WIDTH = 1600

private val CREDIT_SEPARATOR = Regex(""",\s|\s&\s|\s(?:x|and|feat\.?|ft\.?|with)\s""", RegexOption.IGNORE_CASE)

/** Whether this reads as several artists credited together rather than one name. */
private fun String.looksLikeCredit() = CREDIT_SEPARATOR.containsMatchIn(this)

private val WIKIPEDIA_CREDIT_FOOTER = Regex(
    """(?is)\n+\s*De Wikipedia\b.*?Creative Commons Attribution CC-BY-SA 3\.0\b.*$""",
)

private fun String.withWikipediaSourceOnly(): String =
    WIKIPEDIA_CREDIT_FOOTER.replace(this, "\n\nFonte: Wikipedia")

private fun String.albumEditorialParagraphs(): List<String> =
    split(Regex("""\r?\n+"""))
        .map { it.trim() }
        .filter { it.isNotEmpty() }

// Quanto o dedo precisa descer, com a lista no topo, para a pagina recarregar.
private val PULL_REFRESH_THRESHOLD = 80.dp

/**
 * O recarregar da pagina de album, lido do gesto da propria mola.
 *
 * A pagina de album nao monta a caixa do PullToRefresh (ver o `enabled` na
 * chamada): a caixa e a mola disputam o mesmo arrasto e nao cabem nele.
 * Aqui a conta e so de leitura - este conector nao consome nada, entao a
 * curva de borracha (IosOverscroll) continua dona do movimento, e a
 * atualizacao dispara quando o dedo solta depois de passar do limite. Sem
 * indicador: o recarregar e silencioso.
 */
@Composable
private fun rememberAlbumPullRefresh(
    listState: LazyListState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
): NestedScrollConnection {
    val threshold = with(LocalDensity.current) { PULL_REFRESH_THRESHOLD.toPx() }
    // Fora do remember: o puxao em andamento nao pode zerar quando a pagina
    // recompoe no meio do gesto.
    val pulled = remember { mutableStateOf(0f) }
    val latestOnRefresh = rememberUpdatedState(onRefresh)
    val latestRefreshing = rememberUpdatedState(refreshing)
    return remember(listState, threshold) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // So conta no topo: no meio da lista o dedo esta rolando, nao
                // puxando. Depois do topo, tudo o que a lista nao rola e puxao.
                val atTop = listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                when {
                    available.y > 0f && atTop -> pulled.value += available.y
                    // Voltando o dedo para cima, o limite desce junto.
                    available.y < 0f -> pulled.value =
                        (pulled.value + available.y).coerceAtLeast(0f)
                }
                // Nada consumido: o gesto segue inteiro para a lista e para a
                // mola. Este conector observa, nao disputa.
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val reached = pulled.value >= threshold
                pulled.value = 0f
                if (reached && !latestRefreshing.value) latestOnRefresh.value()
                return Velocity.Zero
            }
        }
    }
}

/**
 * Album / artist / playlist page. Rendered inside the main content area
 * rather than as a sheet, so the tab bar and mini player stay visible.
 *
 * The page paints itself in the artwork's own colours — one solid tint behind
 * everything, secondary text in a lighter shade of the same hue, and an accent
 * taken off the sleeve for whatever is playing. See [rememberArtworkPalette]
 * for how those are derived and kept legible.
 *
 * A release is one layer: the list, sleeve and all, on a flat colour. An
 * artist page adds [PageBackground] under it — the photograph, dissolving into
 * the tint — since that picture runs edge to edge up under the bar. Nothing in
 * either is re-blurred while the page scrolls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    page: DetailPage,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    /**
     * A ação que TOCA esta linha, entregue no toque longo para o card levantado
     * chamar a mesma: a tela é a única que sabe a fila visível (ordenação e
     * filtro da busca) e a posição da faixa nela. Null em quem não a usa.
     */
    onSongPlayReady: ((() -> Unit) -> Unit)? = null,
    /**
     * Seleção múltipla da tracklist (toque longo) na página de álbum. Null em
     * todas as outras páginas e em quem não usa: a tracklist fica como hoje.
     */
    albumSelection: AlbumTrackSelection? = null,
    onSongSwipe: (Song) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    /** The Play button: the songs from the top, in order. */
    onPlay: (List<Song>) -> Unit,
    onSectionItemClick: (ShelfItem) -> Unit,
    onArtistClick: (String, String) -> Unit,
    onAddSuggested: (Song) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    activeShelf: HomeShelf? = null,
    onActiveShelfChange: (HomeShelf?) -> Unit = {},
    /**
     * Holding one of the album cards on an artist page — the same menu the
     * shelves on every other tab open, so a release can be queued from
     * wherever it is seen rather than only from its own page.
     */
    onSectionItemLongPress: ((ShelfItem) -> Unit)? = null,
    /**
     * Whether the filter box is open under the header. Owned by the caller
     * because the control that opens it sits in the top bar, beside the sort
     * and overflow buttons, not on this page.
     */
    searching: Boolean = false,
    onSearchingChange: (Boolean) -> Unit = {},
    /**
     * Saves this release to the account's library, or takes it out —
     * [DetailPage.library] says which way round. Null hides the control
     * entirely, which is the answer for a guest and for the pages YouTube never
     * offers to save; there is nothing to show a signed-out user here that
     * wouldn't just be refused.
     */
    onToggleLibrary: (() -> Unit)? = null,
    /** Downloads this whole album after the user explicitly taps its button. */
    onDownloadAlbum: (() -> Unit)? = null,
    /** Tapping the album button mid-download calls the whole download off. */
    onCancelAlbumDownload: (() -> Unit)? = null,
    /** True while the full album list is being fetched or any of its tracks is active. */
    albumDownloadInProgress: Boolean = false,
    /** Aggregate fraction from 0f to 1f when the active downloads report bytes. */
    albumDownloadProgress: Float? = null,
    /** True only when every track in the complete album listing is present on disk. */
    albumDownloaded: Boolean = false,
    /**
     * A fila do álbum terminou com ao menos uma faixa que falhou, e nada mais
     * está baixando. Só o botão do cabeçalho e o selo das linhas usam.
     */
    albumDownloadFailed: Boolean = false,
    /** Ids das faixas deste álbum que falharam (o selo de erro na linha). */
    albumFailedTrackIds: Set<String> = emptySet(),
    /** Toque no botão com erro: re-tenta só as faixas que falharam. */
    onRetryAlbumDownload: (() -> Unit)? = null,
    /** Toque no selo de erro da linha: re-tenta só aquela faixa. */
    onRetryTrackDownload: ((Song) -> Unit)? = null,
    /**
     * Apaga o que este álbum foi baixado como, quando ele está no aparelho
     * inteiro. É o que o botão cheio do cabeçalho chama. Null esconde a ação.
     */
    onRemoveAlbumDownload: (() -> Unit)? = null,
    /**
     * Subscribes to this artist's channel, or unsubscribes —
     * [DetailPage.subscription] says which way round. The artist page's answer
     * to [onToggleLibrary], and null in the same circumstances: a guest, or a
     * page whose header never offered the button.
     */
    onToggleSubscription: (() -> Unit)? = null,
    /** Library state of releases shown as cards on this page, by browse id. */
    releaseLibrary: Map<String, LibraryState> = emptyMap(),
    onLoadReleaseLibrary: ((String) -> Unit)? = null,
    /** Null where saving isn't offered — a guest. */
    onToggleReleaseLibrary: ((String) -> Unit)? = null,
    /**
     * How the track list is ordered — the release's own running order by
     * default, or alphabetical. Owned by the caller rather than this page
     * because the control for it lives in the top bar, alongside the account
     * photo, not in this header.
     */
    songSort: SongSort = SongSort.DEFAULT,
    /**
     * Set when this page is a device folder — Downloads, Local Music and the
     * like. The header is the same as any playlist's; under it, instead of one
     * running order, come the folder's Songs / Artists / Albums tabs. See
     * [LocalFolder].
     */
    folder: LocalFolder? = null,
    /**
     * Set while this playlist's songs are being rearranged: drawn in place of
     * the track list, over the same page colour, and handed the page's
     * [ArtworkPalette] so it reads as this page rather than a sheet over it.
     */
    reorder: (@Composable (ArtworkPalette) -> Unit)? = null,
    /** Usa o controle do player sem substituir a fila atual. */
    onTogglePlayPause: () -> Unit = {},
    /** True while the current queue is in shuffled order. */
    shuffleEnabled: Boolean = false,
    /**
     * Pull-to-refresh, hoisted by the caller whose top bar draws the puck
     * (the feeds' own arrangement). Null keeps a local state, for pages
     * opened without a bar over them.
     */
    pullState: PullToRefreshState? = null,
    refreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    /**
     * Dois toques na capa do álbum alternam o quadro (3:4 animada/retrato
     * <-> 1:1 estática): a página diz o formato novo e o host grava na
     * edição do álbum, como as outras preferências de capa. Null desliga
     * o gesto e a página fica como era.
     */
    onCoverFormatChange: ((portrait: Boolean, square: Boolean) -> Unit)? = null,
    /**
     * O editor do álbum está aberto sobre esta página: as animadas pausam
     * montadas atrás dele, sem gastar decoder escondidas.
     */
    coverMotionPaused: Boolean = false,
) {
    val localPull = rememberPullToRefreshState()
    // Puxar para atualizar sem rede não recarrega nada: a página continua
    // sendo o dado guardado, e a pílula diz isso em vez de o gesto morrer
    // em silêncio (ou numa falha crua). O mesmo aviso cobre o toque no
    // artista sem rede, que não tem página guardada para abrir.
    var offlineNotice by remember(page.browseId) { mutableStateOf<QueueActionNotice?>(null) }
    var offlineNoticeId by remember(page.browseId) { mutableStateOf(0) }
    val offlineNoticeText = stringResource(R.string.offline_showing_saved_data)
    val showOfflineNotice = {
        offlineNoticeId += 1
        offlineNotice = QueueActionNotice(offlineNoticeId, offlineNoticeText)
    }
    LaunchedEffect(offlineNotice) {
        if (offlineNotice != null) {
            delay(2_600L)
            offlineNotice = null
        }
    }
    val guardedRefresh = {
        if (AudioCache.isOffline()) showOfflineNotice() else onRefresh()
    }
    val guardedArtistClick: (String, String) -> Unit = { id, name ->
        if (AudioCache.isOffline()) showOfflineNotice() else onArtistClick(id, name)
    }
    // O recarregar da pagina de album, lido do proprio gesto da mola: a caixa
    // do PullToRefresh sai do caminho dela (ver o `enabled` abaixo).
    val albumPullRefresh = rememberAlbumPullRefresh(
        listState = listState,
        refreshing = refreshing,
        onRefresh = guardedRefresh,
    )
    val rawSongs = (page.songs as? UiState.Success)?.data.orEmpty()
    // O registro do download, lido cedo: discos, canvas, descrição e as
    // faixas que faltam num álbum parcial decidem a partir dele o que já
    // está guardado — e o que não se rebusca sem rede.
    val offlineVersion by OfflineAlbums.updates.collectAsStateWithLifecycle()
    val offlineRecord = remember(page.browseId, offlineVersion) {
        OfflineAlbums.recordFor(page.browseId)
    }
    val savedDownloads by Downloads.saved.collectAsStateWithLifecycle()
    // Os discos automáticos do iTunes: a resposta chega em segundo plano e
    // esta versão reagrupa a lista quando ela pousa. A busca usa a
    // identidade de catálogo, como gênero e capa animada — editar título ou
    // artista não muda a consulta nem a chave do cache.
    val discsVersion by AlbumDiscs.version.collectAsStateWithLifecycle()
    LaunchedEffect(page.browseId, page.type, rawSongs, offlineRecord?.discsDone) {
        // Pacote completo (ou sem rede): os discos guardados no registro
        // já agrupam a lista; rebuscar no iTunes era rede à toa a cada
        // abertura da página baixada.
        if (page.type == BrowseType.ALBUM && folder == null && rawSongs.size >= 2 &&
            offlineRecord?.discsDone != true && !AudioCache.isOffline()
        ) {
            AlbumDiscs.ensure(
                albumId = page.browseId,
                albumTitle = page.catalogueAlbumTitle().ifBlank { page.title },
                artist = page.catalogueAlbumArtist()
                    .ifBlank { albumArtistsOf(rawSongs).firstOrNull()?.name.orEmpty() },
                songs = rawSongs,
            )
        }
    }
    // A folder keeps its own sort — the one its top bar menu sets — rather
    // than the per-page one a release takes.
    val folderSort = folder?.sort
    val songs = remember(
        rawSongs,
        songSort,
        folderSort,
        page.browseId,
        page.type,
        MetadataOverrides.version,
        LocalTrackStore.version,
        discsVersion,
    ) {
        val ordered = if (folderSort != null) rawSongs.sortedForLibrary(folderSort) else rawSongs.sortedForDetail(songSort)
        val edited = MetadataOverrides.songs(ordered, page.browseId)
        // Álbum de vários discos, na ordem de lançamento: as faixas se
        // agrupam por disco, estáveis — dentro de cada disco fica a ordem
        // que a lista já tinha (a do catálogo, com as locais encaixadas
        // pela posição global delas). É esta lista que a tela desenha e
        // que o toque enfileira, então fila, seleção e play seguem os
        // discos sem saber que eles existem. Ordenação escolhida à mão
        // (título, data) continua sendo uma lista só, sem seções.
        if (page.type == BrowseType.ALBUM && folder == null &&
            songSort == SongSort.DEFAULT && edited.isMultiDisc(page.browseId)
        ) {
            edited.sortedBy { it.effectiveDisc(page.browseId) }
        } else {
            edited
        }
    }
    // Álbum parcial sem rede: a página só traz o que pousou no disco, e o
    // registro do download guarda a lista inteira pedida. O que falta
    // volta para a tracklist como linha marcada (não tocável), na posição
    // dela — sem isso o álbum parecia menor e a numeração renumerava por
    // cima do buraco. Com rede a página já traz todas; aí quem marca a
    // que não baixou é a própria linha (ver notDownloaded na tracklist).
    val missingOfflineSongs = remember(
        page.browseId, page.type, folder, songs, offlineRecord, savedDownloads,
    ) {
        val record = offlineRecord
        if (page.type != BrowseType.ALBUM || folder != null || record == null ||
            record.songs.isEmpty() || !AudioCache.isOffline()
        ) {
            emptyList()
        } else {
            val present = songs.mapTo(HashSet()) { it.videoId }
            record.songs.withIndex()
                .filter { (_, ref) -> ref.videoId !in present && ref.videoId !in savedDownloads }
                .map { (index, ref) ->
                    IndexedValue(
                        index,
                        Song(
                            videoId = ref.videoId,
                            title = ref.title,
                            artist = ref.artist,
                            thumbnailUrl = record.coverLocal ?: record.coverUrl,
                            durationText = ref.durationText.takeIf { it.isNotBlank() },
                            isExplicit = ref.isExplicit,
                            albumId = page.browseId,
                            albumName = record.title.takeIf { it.isNotBlank() },
                            trackNumber = ref.trackNumber,
                            discNumber = ref.discNumber ?: record.discs[ref.videoId],
                        ),
                    )
                }
        }
    }
    val missingOfflineIds = remember(missingOfflineSongs) {
        missingOfflineSongs.mapTo(HashSet()) { it.value.videoId }
    }
    // What a numbered row shows regardless of [songSort] — an album's track
    // numbers are the sleeve's own and must not relabel themselves to match
    // wherever a sort put the row. An album grouped off a device's files
    // numbers from its tags where they say, since a release with a track
    // missing must not renumber the rest.
    val originalTrackNumbers = remember(rawSongs, MetadataOverrides.version, offlineRecord, missingOfflineSongs) {
        val byTag = rawSongs.useTrackTags()
        // Álbum parcial: o número é a posição na lista inteira do
        // registro, não a posição entre as que pousaram — 1, 3, 4 com a
        // 2 marcada como faltante, em vez de renumerar 1, 2, 3.
        val recordPositions = if (missingOfflineSongs.isEmpty()) {
            emptyMap()
        } else {
            offlineRecord?.songs.orEmpty().withIndex()
                .associate { (i, ref) -> ref.videoId to (ref.trackNumber ?: (i + 1)) }
        }
        rawSongs.withIndex().associate { (i, s) ->
            s.videoId to (MetadataOverrides.numberFor(s.videoId)
                ?: (if (byTag) s.trackNumber else null)
                ?: recordPositions[s.videoId]
                ?: (i + 1))
        }
    }
    // As seções de disco só existem onde a lista foi agrupada por disco
    // (álbum, ordem padrão, sem pasta): é o mesmo teste da ordenação
    // acima, para cabeçalho e ordem nunca discordarem. Um disco só não
    // ganha cabeçalho nenhum e a página fica exatamente como era.
    val discSections = page.type == BrowseType.ALBUM && folder == null &&
        songSort == SongSort.DEFAULT &&
        (songs.isMultiDisc(page.browseId) ||
            missingOfflineSongs.any { it.value.effectiveDisc(page.browseId) > 1 })
    // A chegada tardia dos discos (busca em segundo plano) anima: os
    // cabeçalhos abrem espaço com mola em vez de aparecer do nada. Álbum
    // conhecido, do cache, nasce agrupado e o reveal já é 1.
    val discReduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val discReveal = rememberDiscReveal(
        sections = discSections,
        ready = songs.isNotEmpty(),
        reduceMotion = discReduceMotion,
    )
    // A numeração dentro de cada disco, na ordem exibida e antes do
    // filtro de busca (filtrar não renumera, como sempre): número
    // explícito — o editado, ou o da tag num álbum local — vence; sem
    // ele, o contador do disco, que reinicia a cada seção.
    val discNumbers = remember(
        songs,
        rawSongs,
        discSections,
        MetadataOverrides.version,
        LocalTrackStore.version,
        discsVersion,
    ) {
        if (!discSections) {
            emptyMap()
        } else {
            val byTag = rawSongs.useTrackTags()
            val explicit = rawSongs.associate { s ->
                s.videoId to (MetadataOverrides.numberFor(s.videoId)
                    ?: (if (byTag) s.trackNumber else null)
                    ?: AlbumDiscs.trackFor(s.videoId, page.browseId))
            }
            songs.discDisplayNumbers(explicit, page.browseId)
        }
    }
    // As linhas do celular deste álbum, e quais perderam o arquivo. A
    // checagem mora aqui porque é aqui que a linha é desenhada; o player lê
    // o mesmo resultado ao tocar (bloco 10).
    val localContext = LocalContext.current
    val localRowsHere = remember(page.browseId, page.songs, LocalTrackStore.version) {
        LocalTrackRows.inAlbum(page.browseId)
    }
    var missingLocal by remember(page.browseId) { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(localRowsHere) {
        missingLocal = if (localRowsHere.isEmpty()) {
            emptySet()
        } else {
            LocalTrackRows.missing(localContext, page.browseId)
        }
        LocalTrackRows.publishMissing(page.browseId, missingLocal)
    }
    val isArtist = page.type == BrowseType.ARTIST
    val isCurrentAlbum = page.type == BrowseType.ALBUM &&
        currentSong?.playbackSourceId == page.browseId
    // Whether the top release card's album is already saved isn't on the shelf
    // item; it is read off the album once, as soon as the card is known.
    val topReleaseId = if (isArtist) page.sections.topRelease()?.browseId else null
    LaunchedEffect(topReleaseId) { topReleaseId?.let { onLoadReleaseLibrary?.invoke(it) } }
    // Apple Music's hero photo and title logo for this artist, found by name and
    // confirmed by a shared title in both catalogues — so it waits for the
    // page's songs. Null until (and unless) it arrives; the YouTube header
    // stands in meanwhile.
    var appleArt by remember(page.browseId) {
        mutableStateOf(if (isArtist) AppleArtistArtRepository.cached(page.browseId) else null)
    }
    val songsLoading = page.songs is UiState.Loading
    LaunchedEffect(page.browseId, page.title, songsLoading) {
        if (isArtist && !songsLoading && !AudioCache.isOffline()) {
            appleArt = AppleArtistArtRepository.artFor(page.browseId, page.title) { page.appleCatalogue() } ?: appleArt
        }
    }
    // Secondary provider: handwritten signature from the user's own
    // artist-signature API. Drawn only when Apple has no title logo.
    val signatureEnabled by AppSettings.signatureApiEnabled.collectAsStateWithLifecycle()
    val signatureBaseUrl by AppSettings.signatureApiUrl.collectAsStateWithLifecycle()
    val signatureUpdates by ArtistSignatureRepository.updates.collectAsStateWithLifecycle()
    val likeOverrides by LikeState.overrides.collectAsStateWithLifecycle()
    val offlineLiked by OfflinePlaylists.liked.collectAsStateWithLifecycle()
    val hiddenByAlbum by HiddenTracksStore.hidden.collectAsStateWithLifecycle()
    val hiddenHere = hiddenByAlbum[page.browseId].orEmpty()
    var signature by remember(page.browseId) { mutableStateOf<ArtistSignature?>(null) }
    // Opened from a track, the title is the whole credit ("A, B & C") until the
    // page loads and swaps in the one artist's name. Searching a credit finds
    // nobody, so a title that reads as several artists waits for that swap; any
    // other name starts the moment the page opens.
    val nameSettled = !page.title.looksLikeCredit() || page.songs !is UiState.Loading
    LaunchedEffect(page.browseId, page.title, nameSettled, signatureEnabled, signatureBaseUrl, signatureUpdates) {
        if (!isArtist || !nameSettled) return@LaunchedEffect
        val base = ArtistSignatureRepository.effectiveBaseUrl(signatureEnabled, signatureBaseUrl)
        if (base == null) {
            signature = null
            return@LaunchedEffect
        }
        // Bounded retries with backoff: a sleeping self-hosted API needs
        // ~30-60s to wake (Render free tier), and a single miss here would
        // otherwise stand until the page is reopened. Genuine misses aren't
        // cached, so retrying is cheap. Covers roughly a full wake cycle.
        val backoff = listOf(0L, 5_000L, 15_000L, 30_000L)
        for (wait in backoff) {
            if (wait > 0) delay(wait)
            // Sem rede, só o cache: as tentativas com espera não acordam
            // API nenhuma e seguravam a página buscando o que não vem.
            signature = ArtistSignatureRepository.cached(page.title, base)
                ?: if (AudioCache.isOffline()) {
                    signature
                } else {
                    ArtistSignatureRepository.signatureFor(page.title, base) ?: signature
                }
            if (signature != null) return@LaunchedEffect
        }
    }
    val pageCover = offlineAlbumCover(page)
    val palette = rememberArtworkPalette(
        imageUrl = appleArt?.heroUrl ?: albumPaletteCover(page, pageCover),
        keyColors = appleArt?.keyColors(),
        albumPage = page.type == BrowseType.ALBUM,
        // A cor personalizada do editor entra como semente; sem ela, a
        // automática gerada da capa, como sempre foi.
        seedColor = page.backgroundColor,
    )
    // #185: a superfície do chrome da página (mini player e barra), a mesma do
    // #170/#177; o E da página do álbum usa essa cor.
    val pageBar = rememberPageBarColors(
        palette = palette,
        active = page.type == BrowseType.ALBUM,
    )
    // O item marcado da seleção veste a cor percebida da barra de navegação
    // (a mesma superfície, nos três materiais), não mais o lavado do accent.
    val selectionSurface = pageBar.perceivedSurface(
        pageBackground = palette.background,
        themeSurface = MaterialTheme.colorScheme.surface,
    )

    // Narrowing the running order in place — the release equivalent of the
    // filter box on the Local Music tab, and the one thing a long track list
    // needs that scrolling can't give it. [searching] says whether it is open;
    // the text itself is the page's, and goes when the box does: a filter left
    // on an album that was closed and reopened would be a page that appears to
    // have lost most of its tracks.
    var query by rememberSaveable(page.browseId) { mutableStateOf("") }
    // Whether the field still owes the keyboard an appearance. Held here rather
    // than in the field, which is a row in a lazy list: scrolled out of sight it
    // is disposed, and a field that asks for focus every time it is composed
    // would throw the keyboard back up each time it scrolled into view.
    var focusSearch by remember(page.browseId) { mutableStateOf(false) }
    val closeSearch = { onSearchingChange(false) }
    // Back closes the search first — this handler is registered after the one
    // that pops the page, so it is the one that answers while it's enabled.
    BackHandler(enabled = searching) { closeSearch() }

    // Each surviving row still knows where it sat in the full running order, so
    // an album's track numbers stay the album's rather than becoming positions
    // in the filtered list.
    val matches = remember(songs, query) { songs.matching(query) }
    // What a tap plays: the filtered set of tracks currently standing in the
    // list. When no filter is active, matches contains the full running order
    // and plays the complete release/playlist from the tapped position.
    val queue = remember(matches) { matches.map { it.value } }
    // A lista desenhada: as presentes mais as faltantes do álbum parcial,
    // cada uma na posição do registro. A fila continua sendo só as
    // presentes ([queue]) — faltante não entra no play nem na seleção.
    val displayMatches = remember(
        page.browseId, matches, missingOfflineSongs, missingOfflineIds,
        query, songSort, originalTrackNumbers,
    ) {
        if (missingOfflineSongs.isEmpty() || songSort != SongSort.DEFAULT) {
            matches
        } else {
            val missingShown = if (query.isBlank()) {
                missingOfflineSongs
            } else {
                missingOfflineSongs.filter { it.value.matchesSearch(query) }
            }
            if (missingShown.isEmpty()) {
                matches
            } else {
                (matches + missingShown).sortedWith(
                    compareBy<IndexedValue<Song>>(
                        { it.value.effectiveDisc(page.browseId) },
                        { entry ->
                            if (entry.value.videoId in missingOfflineIds) {
                                entry.value.trackNumber ?: (entry.index + 1)
                            } else {
                                originalTrackNumbers[entry.value.videoId] ?: (entry.index + 1)
                            }
                        },
                    ),
                )
            }
        }
    }
    val suggested = remember(page.suggestedSongs, query) {
        page.suggestedSongs.matching(query).map { it.value }
    }

    // A device folder's tab and Downloads selection. The selection answers
    // Back before the search does: it is registered after it, so it is asked
    // first while it is on.
    val folderState = folder?.state
    val folderGroups = if (folder != null && folderState != null) {
        rememberLocalFolderGroups(page.browseId, folder, folderState.tab, rawSongs, query)
    } else {
        emptyList()
    }
    BackHandler(enabled = folderState?.selecting == true) { folderState?.clear() }
    // Registrado depois dos de busca e pasta: o voltar do sistema sai da
    // seleção antes de sair da página.
    val albumSelectionHaptics = rememberHaptics()
    BackHandler(enabled = albumSelection?.active == true) { albumSelection?.clear() }
    // O morph da seleção (número ↔ círculo, lavado, divisórias) respeita o
    // "reduzir animação" como o resto da página.
    val selectionReduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    // What marks a row as already downloaded, tinted from the sleeve like the
    // rest of the page. Null on any page that is itself a reading of this
    // device — the Downloads folder, one downloaded playlist — where every row
    // qualifies and the badge would be decoration rather than information.
    val downloadedTint = palette.onBackground.takeUnless { page.browseId.startsWith("local:") }

    // Animated cover art on the header, the same feature the player has.
    // Albums only: a playlist's artwork is a collage and an artist page's is a
    // photograph, and neither is something a label publishes a canvas for.
    val canvasEnabled by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val fullBleedArtwork by AppSettings.fullBleedDetailArtwork.collectAsStateWithLifecycle()
    val prioritizeSpotifyCanvas by AppSettings.effectivePrioritizeSpotifyCanvas.collectAsStateWithLifecycle()
    val disableSpotifyCanvas by AppSettings.disableSpotifyCanvas.collectAsStateWithLifecycle()
    // #240: a janela de qualidade do 3:4 vem da tela (CanvasRepository). O piso
    // fixo 1080 com teto em 4/3 da largura deixava 1080..960 numa tela de
    // 720 px, faixa vazia que derrubava a capa animada em todo o catálogo.
    val displayWidthPx = LocalContext.current.resources.displayMetrics.widthPixels
    val albumPortraitQuality = remember(displayWidthPx) {
        CanvasRepository.albumPortraitQuality(displayWidthPx)
    }
    val albumPortraitHeightRange = albumPortraitQuality.heightRange
    // The credit line the header shows is the artist as far as the catalogue
    // services are concerned. A browse card's subtitle sometimes omits it, in
    // which case the tracks themselves know who it is.
    val credit = page.headerLines(songs.size).first.ifBlank {
        albumArtistsOf(songs).joinToString(", ") { it.name }
    }
    // #163 (item 22): a linha de selo do pé ("℗ 2024 Selo"), lida do mesmo
    // pedido do álbum que já traz o selo para Fontes. Só quando existe.
    val mbVersion by MusicBrainzCredits.updates.collectAsStateWithLifecycle()
    val labelAlbumTitle = if (page.type == BrowseType.ALBUM) {
        page.catalogueAlbumTitle().ifBlank { offlineRecord?.title.orEmpty() }
    } else {
        ""
    }
    val recordedAlbumArtist = if (page.type == BrowseType.ALBUM) {
        offlineRecord?.artist?.takeIf { it.isNotBlank() }
    } else {
        null
    }
    val labelAlbumArtist = page.catalogueAlbumArtist().takeIf { it.isNotBlank() }
        ?: recordedAlbumArtist
        ?: page.originals?.subtitle?.takeIf { it.isNotBlank() }
        ?: page.subtitle
        ?: credit
    // #275: le a identidade de catalogo e, se nao houver nada, a atual (a
    // editada): o que ja foi guardado sob o titulo editado continua a vista
    // sem precisar apagar a edicao. Nada e gravado na chave editada.
    val altAlbumArtist = page.subtitle.ifBlank { labelAlbumArtist }
    val albumCopyright = remember(
        mbVersion, labelAlbumTitle, labelAlbumArtist, page.title, altAlbumArtist,
        offlineRecord?.copyright, offlineRecord?.label,
    ) {
        // O registro do download manda: selo/℗ guardados no clique em baixar
        // abrem sem rede e sem depender da chave do cache do MusicBrainz.
        offlineRecord?.copyright?.takeIf { it.isNotBlank() }
            ?: offlineRecord?.let { record ->
                record.label.takeIf { it.isNotBlank() }?.let { label ->
                    val year = record.date.take(4)
                        .takeIf { it.length == 4 && it.all(Char::isDigit) }
                        ?: record.year.takeIf { it.length == 4 }
                    if (year != null) "℗ $year $label" else "℗ $label"
                }
            }
            ?: if (labelAlbumTitle.isBlank()) {
            null
        } else {
            MusicBrainzCredits.albumCopyright(labelAlbumTitle, labelAlbumArtist)
                ?: if (page.title.isNotBlank() && page.title != labelAlbumTitle) {
                    MusicBrainzCredits.albumCopyright(page.title, altAlbumArtist)
                } else {
                    null
                }
        }
    }
    // #181: a data do álbum (do mesmo pedido que traz o selo) e a soma das
    // durações para o pé da tracklist; o playtime() do cabeçalho faz a mesma
    // conta sobre a mesma lista, então os dois nunca discordam.
    val albumReleaseDate = remember(
        mbVersion, labelAlbumTitle, labelAlbumArtist, page.title, altAlbumArtist,
        offlineRecord?.date,
    ) {
        offlineRecord?.date?.takeIf { it.isNotBlank() }
            ?: if (labelAlbumTitle.isBlank()) {
            null
        } else {
            MusicBrainzCredits.albumReleaseDate(labelAlbumTitle, labelAlbumArtist)
                ?: if (page.title.isNotBlank() && page.title != labelAlbumTitle) {
                    MusicBrainzCredits.albumReleaseDate(page.title, altAlbumArtist)
                } else {
                    null
                }
        }
    }
    val albumTotalMillis = remember(songs) { songs.sumOf { it.durationMillis() } }
    // #259: a capa animada é procurada pela identidade de catálogo (título e
    // artista ORIGINAIS), não pelo que a tela mostra: editar o título/artista
    // não muda mais a chave do cache nem a consulta ao Apple/Tidal/comunidade.
    val catalogueTitle = page.catalogueAlbumTitle()
    val catalogueArtist = page.catalogueAlbumArtist()
    var canvas by remember(page.browseId) {
        mutableStateOf<CanvasArtwork?>(
            if (canvasEnabled && page.type == BrowseType.ALBUM) {
                CanvasRepository.cachedAlbum(
                    album = catalogueTitle,
                    artist = catalogueArtist,
                    requirePortrait = true,
                    portraitHeightRange = albumPortraitHeightRange,
                ) ?: offlineRecord?.let { record ->
                    // A animada automática guardada no download: a URL volta
                    // mesmo sem rede e toca dos segmentos já em cache.
                    val url = record.animatedCoverUrl.ifBlank {
                        record.animatedCoverPortraitUrl
                    }
                    url.takeIf { it.isNotBlank() }?.let {
                        CanvasArtwork(
                            url = CanvasRepository.localAnimatedCover(localContext, it) ?: it,
                            portraitUrl = record.animatedCoverPortraitUrl
                                .takeIf { portrait -> portrait.isNotBlank() }
                                ?.let { portrait ->
                                    CanvasRepository.localAnimatedCover(localContext, portrait)
                                        ?: portrait
                                },
                            source = runCatching {
                                CanvasSource.valueOf(record.animatedCoverSource)
                            }.getOrDefault(CanvasSource.OTHER),
                        )
                    }
                }
            } else {
                null
            },
        )
    }
    var canvasLookupFinished by remember(page.browseId) {
        mutableStateOf(!canvasEnabled || page.type != BrowseType.ALBUM)
    }
    var failedPortraitCanvasUrl by remember(page.browseId) {
        mutableStateOf<String?>(null)
    }
    // A animada guardada pode pousar no registro depois de a página abrir
    // (pacote ainda andando): entra daí, sem busca nova.
    LaunchedEffect(offlineRecord?.animatedCoverUrl, offlineRecord?.animatedCoverPortraitUrl) {
        val record = offlineRecord ?: return@LaunchedEffect
        if (canvas != null || !canvasEnabled || page.type != BrowseType.ALBUM) {
            return@LaunchedEffect
        }
        val url = record.animatedCoverUrl.ifBlank { record.animatedCoverPortraitUrl }
        if (url.isNotBlank()) {
            canvas = CanvasArtwork(
                url = CanvasRepository.localAnimatedCover(localContext, url) ?: url,
                portraitUrl = record.animatedCoverPortraitUrl.takeIf { it.isNotBlank() }
                    ?.let { CanvasRepository.localAnimatedCover(localContext, it) ?: it },
                source = runCatching {
                    CanvasSource.valueOf(record.animatedCoverSource)
                }.getOrDefault(CanvasSource.OTHER),
            )
            canvasLookupFinished = true
        }
    }
    LaunchedEffect(
        page.browseId, catalogueTitle, catalogueArtist, canvasEnabled,
        prioritizeSpotifyCanvas, disableSpotifyCanvas, albumPortraitHeightRange,
    ) {
        // An artist's clip is set below, by the lookup that finds it.
        if (isArtist) return@LaunchedEffect
        if (!canvasEnabled || page.type != BrowseType.ALBUM) {
            canvas = null
            canvasLookupFinished = true
            failedPortraitCanvasUrl = null
            return@LaunchedEffect
        }
        // Pacote completo (ou sem rede): a animada guardada no registro já
        // é a canvas da página — inclusive a ausência confirmada. Rebuscar
        // a cada abertura era a rebusca residual do álbum baixado.
        if (offlineRecord?.animatedDone == true || AudioCache.isOffline()) {
            canvasLookupFinished = true
            return@LaunchedEffect
        }
        canvasLookupFinished = false
        failedPortraitCanvasUrl = null
        // As on the player: the credit fills in once the tracks load, so this
        // can run twice. Keep a clip that is already playing if the second
        // pass comes back empty.
        if (disableSpotifyCanvas && canvas?.source == CanvasSource.SPOTIFY) canvas = null
        val foundCanvas = CanvasRepository.canvasForAlbum(
            catalogueTitle,
            catalogueArtist,
            requirePortrait = true,
            portraitHeightRange = albumPortraitHeightRange,
        )
        if (foundCanvas != null) {
            canvas = foundCanvas
            // Álbum baixado guarda a identidade da animada no registro.
            OfflineAlbums.rememberAnimatedCover(
                page.browseId,
                foundCanvas.url,
                foundCanvas.portraitUrl,
                foundCanvas.source.name,
            )
        }
        canvasLookupFinished = true
    }
    // An artist's clip comes with the same Apple lookup as its photograph.
    val artistVideo = appleArt?.videoUrl
    LaunchedEffect(artistVideo, canvasEnabled) {
        if (isArtist) canvas = artistVideo?.takeIf { canvasEnabled }?.let { CanvasArtwork(url = it) }
    }
    // A animada desligada no editor vale para a automática e para a manual:
    // a canvas nem entra no desenho (a busca continua, para o editor saber
    // que ela existe e oferecer o religar), e quem manda é a estática.
    // Página de artista não tem essa escolha e segue como sempre.
    val animatedCoverDisabled = page.type == BrowseType.ALBUM && page.animatedCoverDisabled
    val visibleCanvas = canvas?.takeIf {
        (!disableSpotifyCanvas || it.source != CanvasSource.SPOTIFY) &&
            !animatedCoverDisabled
    }

    // Opening the search carries the page up to it, so the field lands just
    // clear of the frosted bar with the tracks under it rather than at the foot
    // of a screen still filled with artwork. Done as an effect rather than in
    // the tap, so the row it scrolls to is already in the list by the time it
    // runs.
    val searchStop = with(LocalDensity.current) { topBarContentPadding().roundToPx() }
    LaunchedEffect(searching) {
        if (searching) {
            focusSearch = true
            listState.animateScrollToItem(SEARCH_ITEM_INDEX, -searchStop)
        } else {
            query = ""
        }
    }

    AnimatedContent(
        targetState = activeShelf,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "artist_shelf_transition",
        modifier = modifier.fillMaxSize(),
    ) { targetShelf ->
        if (targetShelf == null) {
            // An artist's photograph dissolves into [ArtworkPalette.wash]; a
            // release's sleeve sits framed on one flat colour with nothing to
            // dissolve, so it takes the same [ArtworkPalette.background] the
            // bars at either end of the screen are already fading into.
            val pageColor = if (isArtist) palette.wash else palette.background
            // #192: o degrau do fundo depois do rodapé, na cor da página. A
            // mesma chave de tema que rememberArtworkPalette usa (o fundo do
            // esquema claro é claro; o do escuro é escuro).
            val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val shelfShadeColor = albumShelfShadeColor(palette.background, darkTheme)
            // A mola desta lista, guardada para a capa ler o mesmo número que o
            // conteúdo dela. Ver AlbumArtworkBackground.
            val pageOverscroll = rememberOverscrollEffect()
            PullToRefresh(
                refreshing = refreshing,
                onRefresh = guardedRefresh,
                state = pullState ?: localPull,
                // O album nao monta a caixa: quem pega o dedo ali e a mola da
                // lista, e o recarregar e lido dela (rememberAlbumPullRefresh).
                // As outras paginas de detalhe seguem com a caixa, o disco e o
                // comportamento de hoje.
                enabled = page.type != BrowseType.ALBUM,
            ) {
            BoxWithConstraints(Modifier.fillMaxSize().background(pageColor)) {
                // Measured rather than read off the window. The player runs
                // full-screen at every window size, so this page's own width in
                // landscape is the *whole* window. Straight off that width, the ratio hands back
                // a picture taller than the window itself — the artwork and track list
                // end up scrolled out of sight beneath what reads as a blank page.
                // Capping against the window's own height is what keeps the ratio's
                // math honest once the width it's fed is no longer guaranteed to be
                // the narrow one it was written for.
                val artHeight = (maxWidth / ARTIST_PHOTO_RATIO).coerceAtMost(maxHeight * 0.6f)
                val sleeveSize = (maxWidth * SLEEVE_FRACTION).coerceAtMost(maxHeight * SLEEVE_MAX_HEIGHT)
                // A playlist não tem cabeçalho próprio: segue sangrada, como o álbum já é por
                // construção. A preferência continua valendo para as outras páginas.
                val fullBleedSleeve = (fullBleedArtwork || page.type == BrowseType.PLAYLIST) &&
                    maxWidth <= maxHeight * FULL_BLEED_MAX_HEIGHT
                // #188: a página do álbum com "Capa de álbum/playlist em tela
                // cheia" ligada. Sem capa (álbum local sem imagem) continua a
                // capa emoldurada de hoje.
                val albumBleedByKey = page.type == BrowseType.ALBUM &&
                    fullBleedSleeve && pageCover != null
                val albumPortraitCanvas = visibleCanvas?.let { artwork ->
                    artwork.portraitUrl?.let { portraitUrl ->
                        artwork.copy(url = portraitUrl, fallbackUrl = null)
                    }
                }
                // #211: a capa 3:4 só entra no layout quando o clipe tem o
                // primeiro quadro na tela (o player avisa por
                // onPortraitFrameReady). A resposta da busca não mexe mais em
                // nada: até haver imagem 3:4, a página fica no quadrado
                // estático de sempre, sem vão e sem mudança de lugar.
                var albumPortraitFrameReady by remember(
                    page.browseId,
                    albumPortraitCanvas?.url,
                ) {
                    mutableStateOf(false)
                }
                val albumPortraitReady = albumPortraitCanvas != null &&
                    albumPortraitCanvas.url != failedPortraitCanvasUrl &&
                    albumPortraitFrameReady
                // A capa animada personalizada só abre a geometria 3:4 quando
                // o vídeo dela tem o primeiro quadro na tela: até lá a página
                // fica na capa estática quadrada, como a canvas do YouTube.
                var animatedCoverFrameReady by remember(
                    page.browseId,
                    page.animatedCover,
                ) {
                    mutableStateOf(false)
                }
                val albumAnimatedCoverReady = !animatedCoverDisabled &&
                    page.animatedCover != null && animatedCoverFrameReady
                // #260/#261: a capa ANIMADA 3:4 usa sempre a geometria da capa
                // cheia; com a chave desligada a passagem da capa pequena
                // (66%) para a sangrada (100%) é animada pela mola
                // (portraitBleedFromSmall em AlbumHeaderBlock e
                // AlbumArtworkBackground).
                // A capa animada do usuário é retrato como a canvas: ela também
                // abre a geometria sangrada 3:4, mesmo sem canvas do YouTube.
                // A escolha 1:1 do usuário vence a animada (automática ou
                // manual): em quadrado quem aparece é a estática, e a
                // animada só volta quando o quadro volta ao retrato 3:4.
                val albumHasPortrait = !page.coverSquare && (
                    albumPortraitReady ||
                        albumAnimatedCoverReady ||
                        page.coverPortrait
                    )
                // Dois toques na capa: o mesmo alternar do editor, gravado
                // na hora. Voltar ao 3:4 só desliga a escolha quadrada (a
                // animada ou o retrato da estática assumem); sem animada
                // nem retrato, o 3:4 é o recorte retrato da estática.
                val coverHaptics = rememberHaptics()
                val onCoverDoubleTap: (() -> Unit)? =
                    if (page.type == BrowseType.ALBUM && onCoverFormatChange != null) {
                        {
                            // A intenção conta antes do primeiro quadro:
                            // dois toques com a animada ainda carregando
                            // já escolhem o 1:1, e ela não entra depois.
                            // Canvas que já falhou não conta como animada:
                            // sem isto o duplo toque alternava contra um
                            // 3:4 que nunca entra.
                            // Com a animada desligada o duplo toque alterna
                            // só o quadro da estática (1:1 ↔ 3:4 dela): ele
                            // nunca religa a animada, quem religa é o botão
                            // do editor.
                            val hasAnimated = !animatedCoverDisabled &&
                                ((albumPortraitCanvas != null &&
                                    albumPortraitCanvas.url != failedPortraitCanvasUrl) ||
                                    page.animatedCover != null)
                            val portraitIntended = !page.coverSquare &&
                                (page.coverPortrait || hasAnimated)
                            if (portraitIntended) {
                                coverHaptics.play(Haptic.ToggleOff)
                                onCoverFormatChange(page.coverPortrait, true)
                            } else {
                                coverHaptics.play(Haptic.ToggleOn)
                                onCoverFormatChange(
                                    page.coverPortrait || !hasAnimated,
                                    false,
                                )
                            }
                        }
                    } else {
                        null
                    }
                val albumPortraitBleedReady = page.type == BrowseType.ALBUM &&
                    pageCover != null &&
                    albumHasPortrait &&
                    maxWidth <= maxHeight * FULL_BLEED_MAX_HEIGHT
                val albumBleed = albumBleedByKey || albumPortraitBleedReady
                val albumPortraitBleed = albumBleed && albumHasPortrait
                val portraitBleedFromSmall = albumPortraitBleedReady && !albumBleedByKey
                // A folder's grid view: the same column count the Library's
                // "Show all" grids reach at this width.
                val gridColumns = libraryGrid(maxWidth - PAGE_GUTTER * 2).columns

                // The artist photo is drawn behind the list rather than in it, so
                // both need to agree on its height without being able to ask each
                // other — see [artHeight]. A release has no such layer: its sleeve
                // is an ordinary item at the top of the list.
                if (isArtist) {
                    PageBackground(
                        page = page,
                        palette = palette,
                        canvas = visibleCanvas,
                        artHeight = artHeight,
                        listState = listState,
                        heroUrl = appleArt?.heroUrl,
                        modifier = Modifier.matchParentSize(),
                    )
                } else if (page.type == BrowseType.ALBUM) {
                    AlbumArtworkBackground(
                        page = page,
                        coverUrl = pageCover?.takeIf { it != page.thumbnailUrl },
                        animatedCover = page.animatedCover.takeUnless { animatedCoverDisabled },
                        animatedCoverReady = albumAnimatedCoverReady,
                        onAnimatedCoverFirstFrame = { animatedCoverFrameReady = true },
                        coverFocusX = page.coverFocusX,
                        coverFocusY = page.coverFocusY,
                        palette = palette,
                        canvas = visibleCanvas,
                        canvasLookupFinished = canvasLookupFinished,
                        failedPortraitCanvasUrl = failedPortraitCanvasUrl,
                        onCanvasPlaybackFailed = { failedPortraitCanvasUrl = it },
                        artHeight = maxWidth * (4f / 3f),
                        listState = listState,
                        fullBleed = albumBleed,
                        portraitBleedFromSmall = portraitBleedFromSmall,
                        portraitFrameReady = albumPortraitFrameReady,
                        onPortraitFrameReady = { albumPortraitFrameReady = true },
                        squareCover = page.coverSquare,
                        motionPaused = coverMotionPaused,
                        pullOffset = { pageOverscroll.appliedOffsetYOrZero() },
                        modifier = Modifier.matchParentSize(),
                    )
                }

                // #192: o fundo mais escuro das prateleiras, logo abaixo do
                // rodapé da tracklist. Só a página do álbum; as outras páginas
                // ficam com o fundo liso de hoje.
                if (page.type == BrowseType.ALBUM && page.sections.isNotEmpty()) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .albumShelfBackdrop(
                                listState = listState,
                                color = shelfShadeColor,
                                pullOffset = { pageOverscroll.appliedOffsetYOrZero() },
                            ),
                    )
                }

                if (reorder != null) {
                    reorder(palette)
                } else LazyColumn(
                    state = listState,
                    // So a pagina de album le o puxao por aqui: e dela o
                    // recarregar que nao tem caixa nem disco (ver
                    // rememberAlbumPullRefresh). As outras paginas ficam com o
                    // modificador vazio, identicas a hoje.
                    modifier = Modifier.fillMaxSize().then(
                        if (page.type == BrowseType.ALBUM && LocalPullToRefreshEnabled.current) {
                            Modifier.nestedScroll(albumPullRefresh)
                        } else {
                            Modifier
                        },
                    ),
                    // A mola do app, a mesma de todas as paginas (IosOverscroll,
                    // instalada na raiz em MainActivity). Era esta a linha que a
                    // pagina de album desligava.
                    overscrollEffect = pageOverscroll,
                    // The artist photo runs edge-to-edge up under the glass bar;
                    // a release header clears the bar itself, see [ReleaseHeader].
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                ) {
            item(key = "header") {
                if (isArtist) {
                    ArtistHeader(page = page, palette = palette, artHeight = artHeight, appleArt = appleArt, signature = signature)
                } else {
                    ReleaseHeader(
                        page = page,
                        palette = palette,
                        sleeveSize = sleeveSize,
                        fullBleed = if (page.type == BrowseType.ALBUM) albumBleed else fullBleedSleeve,
                        portraitCover = albumPortraitBleed,
                        portraitBleedFromSmall = portraitBleedFromSmall,
                        onCoverDoubleTap = onCoverDoubleTap,
                        canvas = visibleCanvas,
                        songs = songs,
                        isPlaying = isCurrentAlbum && isPlaying,
                        isShuffleActive = shuffleEnabled && isCurrentAlbum,
                        onPlay = {
                            if (isCurrentAlbum) onTogglePlayPause() else onPlay(songs)
                        },
                        onShuffle = { onShuffle(songs) },
                        // A folder's credit says where its tracks live, not who made them.
                        onArtistClick = guardedArtistClick.takeIf { folder == null },
                        onToggleLibrary = onToggleLibrary,
                        onDownloadAlbum = onDownloadAlbum,
                        onCancelAlbumDownload = onCancelAlbumDownload,
                        albumDownloadInProgress = albumDownloadInProgress,
                        albumDownloadProgress = albumDownloadProgress,
                        albumDownloaded = albumDownloaded,
                        albumDownloadFailed = albumDownloadFailed,
                        onRemoveAlbumDownload = onRemoveAlbumDownload,
                        onRetryAlbumDownload = onRetryAlbumDownload,
                        onDownloadAll = folder?.onDownload?.let { download -> { download(songs) } },
                    )
                }
            }

            if (searching) {
                item(key = "search") {
                    DetailSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        onClose = closeSearch,
                        autoFocus = focusSearch,
                        onFocused = { focusSearch = false },
                        palette = palette,
                        type = page.type,
                    )
                }
            }

            val description = page.description

            if (songs.isNotEmpty() && isArtist) {
                item(key = "actions") {
                    ActionRow(
                        onPlay = { onPlay(songs) },
                        onShuffle = { onShuffle(songs) },
                        subscription = page.subscription?.takeIf { onToggleSubscription != null },
                        onToggleSubscription = onToggleSubscription,
                        bottomSpace = 22.dp,
                        playColor = appleArt?.keyColor?.let { Color(it) },
                    )
                }
            }

            // The first release on the shelves below, pulled out as a card of its own.
            val topRelease = if (isArtist) page.sections.topRelease() else null
            if (topRelease != null) {
                item(key = "top-release") {
                    TopReleaseCard(
                        item = topRelease,
                        palette = palette,
                        onClick = { onSectionItemClick(topRelease) },
                        onLongPress = onSectionItemLongPress?.let { { it(topRelease) } },
                        saved = topRelease.browseId?.let { releaseLibrary[it]?.saved },
                        onToggleSaved = onToggleReleaseLibrary?.let { toggle ->
                            topRelease.browseId?.let { id -> { toggle(id) } }
                        },
                    )
                }
            }

            // YouTube's own editorial blurb — an album or an artist only, per
            // [DetailPage.description]. A playlist never carries one, and the
            // section is skipped for it even on the rare response that does.
            //
            // On an artist page it closes the page, after the shelves, rather
            // than sitting between the action row and the songs.
            // The artist's counts close it, under the text, so a page whose blurb is
            // empty still gets the section for them.
            val hasStats = isArtist &&
                (page.subscriberCountText != null || page.monthlyListenerCount != null)
            // The header holds Apple's logo here, so the ink goes at the foot of the page instead.
            val aboutSignature = if (isArtist && appleArt?.logoUrl != null) signature else null
            val showAbout = (!description.isNullOrBlank() &&
                (page.type == BrowseType.ALBUM || isArtist)) || hasStats || aboutSignature != null
            fun LazyListScope.aboutItem() {
                if (!showAbout) return
                item(key = "about") {
                    // Clear of the last shelf above it.
                    Box(Modifier.padding(top = if (isArtist) 28.dp else 0.dp)) {
                    AboutSection(
                        title = stringResource(
                            if (isArtist) R.string.about_artist else R.string.about_album,
                        ),
                        text = description?.takeIf { it.isNotBlank() },
                        palette = palette,
                        horizontalPadding = if (isArtist) ARTIST_CONTENT_GUTTER else ABOUT_GUTTER,
                        stats = if (hasStats) {
                            {
                                ArtistStatsRow(
                                    subscriberCountText = page.subscriberCountText,
                                    monthlyListenerCount = page.monthlyListenerCount,
                                    palette = palette,
                                )
                            }
                        } else {
                            null
                        },
                        footer = aboutSignature?.let { sig ->
                            {
                                AboutSignature(
                                    signature = sig,
                                    name = page.title,
                                    palette = palette,
                                    horizontalPadding = ARTIST_CONTENT_GUTTER,
                                )
                            }
                        },
                    )
                    }
                }
            }
            if (!isArtist && page.type != BrowseType.ALBUM) aboutItem()

            when (val state = page.songs) {
                is UiState.Loading -> detailSkeleton(
                    isArtist = isArtist,
                    album = page.type == BrowseType.ALBUM,
                )
                is UiState.Error -> item {
                    MessageState(
                        message = state.message,
                        actionLabel = stringResource(R.string.retry),
                        onAction = guardedRefresh,
                    )
                }
                is UiState.Success -> if (folder != null && folderState != null) {
                    localFolderItems(
                        folder = folder,
                        state = folderState,
                        songs = queue,
                        groups = folderGroups,
                        query = query,
                        columns = gridColumns,
                        palette = palette,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onSongClick = onSongClick,
                        onSongLongPress = onSongLongPress,
                        onSongSwipe = onSongSwipe,
                    )
                } else if (isArtist) {
                    // An artist's full song list would bury the album shelves, so
                    // it pages sideways four at a time and stops at twenty.
                    item {
                        val top = state.data.take(MAX_ARTIST_SONGS)
                        val isCurrentRow = playingRowMatcher(top, currentSong)
                        SectionHeading(
                            title = stringResource(R.string.top_songs),
                            palette = palette,
                            horizontalPadding = ARTIST_CONTENT_GUTTER,
                        )
                        BoxWithConstraints {
                            val columnWidth = trackColumnWidth(maxWidth)
                            val topSongsState = rememberLazyListState()
                            LazyRow(
                                state = topSongsState,
                                contentPadding = PaddingValues(horizontal = ARTIST_CONTENT_GUTTER),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                flingBehavior = rememberSnapFlingBehavior(lazyListState = topSongsState),
                            ) {
                                items(top.chunked(SONGS_PER_COLUMN)) { column ->
                                    Column(Modifier.width(columnWidth)) {
                                        column.forEach { song ->
                                            CompactSongRow(
                                                song = song,
                                                palette = palette,
                                                onClick = { onSongClick(top, top.indexOf(song)) },
                                                onLongPress = { onSongLongPress(song) },
                                                downloadedTint = downloadedTint,
                                                isCurrent = isCurrentRow(song),
                                                isPlaying = isCurrentRow(song) && isPlaying,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Every row on an album carries the same sleeve, which is
                    // already the largest thing on the page — Apple Music
                    // numbers those rows instead, and so does this.
                    val numbered = page.type == BrowseType.ALBUM
                    val isCurrentRow = playingRowMatcher(matches.map { it.value }, currentSong)
                    val selectionEnabled = numbered && albumSelection != null
                    if (numbered && state.data.isEmpty()) {
                        item(key = "album-empty") {
                            MessageState(stringResource(R.string.album_empty))
                        }
                    }
                    if (displayMatches.isEmpty() && state.data.isNotEmpty()) {
                        item(key = "no-matches") {
                            MessageState(stringResource(R.string.nothing_matches, query))
                        }
                    }
                    // Álbum baixado pela metade: quem não pousou se marca
                    // na linha, com rede ou sem — a ausência da setinha de
                    // baixado sozinha não dizia o que falta.
                    val partialDownload = numbered && offlineRecord?.let { record ->
                        record.songs.any { it.videoId in savedDownloads } &&
                            record.songs.any { it.videoId !in savedDownloads }
                    } == true
                    itemsIndexed(
                        items = displayMatches,
                        key = { _, entry -> "${entry.index}_${entry.value.videoId}" },
                    ) { position, entry ->
                        val song = entry.value
                        val isCurrent = isCurrentRow(song)
                        val localRow = LocalTrackRows.row(song.videoId)
                        val missing = localRow != null && song.videoId in missingLocal
                        val missingOffline = song.videoId in missingOfflineIds
                        val notDownloaded = missingOffline ||
                            (partialDownload && localRow == null && song.localUri == null &&
                                song.videoId !in savedDownloads)
                        // A posição na fila das presentes; faltante não tem.
                        val queuePosition = matches.indexOfFirst { it.index == entry.index }
                        val hidden = numbered && song.videoId in hiddenHere
                        // Numa linha do celular o destaque é só identidade: o
                        // mesmo nome e o mesmo artista do YouTube acenderiam a
                        // linha errada.
                        val current = if (localRow != null) {
                            currentSong?.videoId == song.videoId
                        } else {
                            isCurrent
                        }
                        val inSelection = selectionEnabled && albumSelection?.active == true
                        // O cabeçalho do disco, na primeira faixa visível
                        // de cada um: com a busca filtrando, ele acompanha
                        // quem sobrou em vez de sumir com a faixa que o
                        // carregava.
                        if (discSections && (position == 0 ||
                                displayMatches[position - 1].value.effectiveDisc(page.browseId) != song.effectiveDisc(page.browseId))
                        ) {
                            AlbumDiscHeader(
                                disc = song.effectiveDisc(page.browseId),
                                palette = palette,
                                first = position == 0,
                                reveal = discReveal,
                            )
                        }
                        AlbumTrackRow(
                            song = song,
                            numbered = numbered,
                            releaseCover = page.thumbnailUrl,
                            palette = palette,
                            artistBadgeSurface = if (numbered) albumExplicitBadgeSurface(palette) else null,
                            detailTint = if (numbered) palette.onBackgroundDetail else null,
                            // Na chegada tardia o número antigo fica até a
                            // metade da mola e troca no mergulho de alfa,
                            // junto com o cabeçalho abrindo espaço.
                            trackNumber = if (missingOffline) {
                                song.trackNumber ?: (entry.index + 1)
                            } else if (discSections && discReveal >= 0.5f) {
                                discNumbers[song.videoId] ?: (queuePosition + 1)
                            } else {
                                originalTrackNumbers[song.videoId] ?: (queuePosition + 1)
                            },
                            trackNumberAlpha = discNumberAlpha(discReveal),
                            downloadedTint = if (notDownloaded) null else downloadedTint,
                            notDownloaded = notDownloaded,
                            downloadFailed = numbered && song.videoId in albumFailedTrackIds,
                            downloadFailedIcon = SfIcons.ErrorOutline,
                            onRetryDownload = onRetryTrackDownload?.let { retry ->
                                if (numbered && song.videoId in albumFailedTrackIds) {
                                    { retry(song) }
                                } else {
                                    null
                                }
                            },
                            // A estrela da linha local é a Curtidas do
                            // aparelho, não a avaliação da conta.
                            liked = likeOverrides[song.videoId] == LikeStatus.LIKE ||
                                (localRow != null && song.localUri in offlineLiked),
                            isCurrent = current,
                            isPlaying = current && isPlaying,
                            localRow = localRow != null,
                            missing = missing,
                            hidden = hidden,
                            onClick = {
                                if (missingOffline) {
                                    showOfflineNotice()
                                } else if (inSelection) {
                                    albumSelection?.toggle(song.videoId)
                                } else if (!hidden && queuePosition >= 0) {
                                    onSongClick(queue, queuePosition)
                                }
                            },
                            onLongPress = if (missingOffline) {
                                { showOfflineNotice() }
                            } else if (selectionEnabled) {
                                {
                                    // Toque longo na tracklist do álbum entra em
                                    // seleção, sem levantar a linha nem abrir o
                                    // menu; o ⋮ é a única porta do menu.
                                    albumSelection?.start(song.videoId)
                                    albumSelectionHaptics.play(Haptic.Select)
                                }
                            } else {
                                {
                                    // Só a tracklist de álbum entrega a ação de tocar:
                                    // o card levantado toca a faixa pelo caminho da linha.
                                    if (numbered && !hidden && queuePosition >= 0) {
                                        onSongPlayReady?.invoke { onSongClick(queue, queuePosition) }
                                    }
                                    onSongLongPress(song)
                                }
                            },
                            onMore = if (selectionEnabled && !missingOffline) {
                                { onSongLongPress(song) }
                            } else {
                                null
                            },
                            // O swipe continua presente na seleção e na
                            // faixa oculta, só desligado: tirar o wrapper
                            // remontava a linha e o morph número/círculo
                            // (e o lavado) trocava num quadro só, enquanto
                            // as divisórias desvaneciam. Com o wrapper no
                            // lugar, o estado da linha atravessa a entrada
                            // e a saída e tudo anima junto.
                            onSwipe = { onSongSwipe(song) },
                            swipeEnabled = !inSelection && !hidden && !missingOffline,
                            longPressSelects = selectionEnabled && !missingOffline,
                            selectionChecked = if (inSelection && !missingOffline) {
                                albumSelection?.isSelected(song.videoId) == true
                            } else {
                                null
                            },
                            selectionReduceMotion = selectionReduceMotion,
                            // Com a busca aberta não há divisória encostada
                            // na primeira linha: o lavado não sobe para o
                            // respiro acima dela.
                            selectionWashExtendsTop = position == 0 && !searching,
                            pageBar = pageBar.takeIf { numbered },
                        )
                        // Entre discos não há divisória: quem separa é o
                        // cabeçalho da seção seguinte, com o respiro dele.
                        if (position < displayMatches.lastIndex &&
                            !(discSections &&
                                displayMatches[position + 1].value.effectiveDisc(page.browseId) != song.effectiveDisc(page.browseId))
                        ) {
                            val nextSong = displayMatches[position + 1].value
                            // A faixa de 1dp da divisória faz parte do bloco
                            // marcado: ela recebe o lavado quando qualquer
                            // uma das vizinhas está marcada, para a cor não
                            // afinar no nada onde a linha recuada termina.
                            AlbumRowDivider(
                                palette = if (numbered) albumDividerPalette(palette) else palette,
                                numbered = numbered,
                                selectionAbove = inSelection &&
                                    albumSelection?.isSelected(song.videoId) == true,
                                selectionBelow = inSelection &&
                                    albumSelection?.isSelected(nextSong.videoId) == true,
                                selectionReduceMotion = selectionReduceMotion,
                                selectionWashColor = selectionSurface
                                    .takeIf { numbered },
                            )

                        }
                    }
                    if (numbered && displayMatches.isNotEmpty()) {
                        item(key = "album-tracklist-end") {
                            val lastSong = displayMatches.last().value
                            AlbumTracklistEnd(
                                palette = albumDividerPalette(palette),
                                selectionAbove = albumSelection?.active == true &&
                                    albumSelection?.isSelected(lastSong.videoId) == true,
                                selectionReduceMotion = selectionReduceMotion,
                                selectionWashColor = selectionSurface,
                            )
                        }
                    }
                    // #164/#181: o pé da tracklist fecha a lista como no Apple
                    // Music: data de lançamento, contagem e duração, e a linha
                    // "℗ ano Selo". Vem antes das sugestões e das prateleiras; o
                    // respiro depois dele é o de cada seção, que já o traz.
                    if (numbered && displayMatches.isNotEmpty()) {
                        item(key = "album-footer") {
                            AlbumTracklistFooter(
                                releaseDate = albumReleaseDate,
                                // Álbum parcial conta o álbum inteiro, não
                                // só o que pousou no disco.
                                trackCount = songs.size + missingOfflineSongs.size,
                                totalMillis = albumTotalMillis +
                                    missingOfflineSongs.sumOf { it.value.durationMillis() },
                                copyrightLine = albumCopyright,
                                palette = palette,
                            )
                        }
                    }
                }
            }

            // Tracks YouTube offers to round the playlist out, never folded
            // into the list above — see [DetailPage.suggestedSongs].
            val albumPageRows = page.type == BrowseType.ALBUM
            if (suggested.isNotEmpty()) {
                item(key = "suggested-heading") {
                    SectionHeading(
                        title = stringResource(R.string.suggested),
                        palette = palette,
                        horizontalPadding = if (albumPageRows) ABOUT_GUTTER else ARTIST_CONTENT_GUTTER,
                        // #258: no álbum o primeiro título depois do degrau
                        // ganha o respiro de 32dp; fora dele continua 10dp.
                        topPadding = if (albumPageRows) ALBUM_SHELF_STEP_GAP else 10.dp,
                    )
                }
                val isSuggestedCurrent = playingRowMatcher(suggested, currentSong)
                itemsIndexed(
                    suggested,
                    key = { _, song -> "suggested-${song.videoId}" },
                ) { index, song ->
                    SuggestedSongRow(
                        song = song,
                        palette = palette,
                        artistMetadataChrome = page.type == BrowseType.ALBUM && palette.onBackground == Color.White,
                        artistNameTint = if (page.type == BrowseType.ALBUM) palette.onBackgroundDetail else null,
                        badgeSurface = if (page.type == BrowseType.ALBUM) albumExplicitBadgeSurface(palette) else null,
                        albumPage = page.type == BrowseType.ALBUM,
                        onClick = { onSongClick(suggested, index) },
                        onLongPress = { onSongLongPress(song) },
                        onAdd = { onAddSuggested(song) },
                        downloadedTint = downloadedTint,
                        isCurrent = isSuggestedCurrent(song),
                        isPlaying = isSuggestedCurrent(song) && isPlaying,
                    )
                    if (index < suggested.lastIndex) {
                        // #163 (item 24): na página do álbum o mesmo fio de 1dp
                        // da tracklist, começando no texto e terminando a 22dp.
                        HorizontalDivider(
                            modifier = Modifier.padding(
                                start = if (albumPageRows) {
                                    ABOUT_GUTTER + 52.dp + 14.dp
                                } else {
                                    ROW_DIVIDER_INSET
                                },
                                end = if (albumPageRows) ABOUT_GUTTER else 0.dp,
                            ),
                            thickness = if (albumPageRows) 1.dp else 0.5.dp,
                            color = if (albumPageRows) {
                                albumDividerPalette(palette).divider
                            } else {
                                palette.divider
                            },
                        )
                    }
                }
            }

            // Album pages show every card delivered in the response.
            // Other pages keep their existing preview and "Show all" action.
            // #192: no álbum cada prateleira leva chave própria ("album-shelf-0",
            // "album-shelf-1"...), para o fundo escuro saber onde a primeira
            // começa quando o rodapé sai da tela. Fora do álbum a chave é o
            // índice, a mesma identidade posicional de antes.
            val albumShelfKeys = page.type == BrowseType.ALBUM
            itemsIndexed(
                items = page.sections,
                key = { index, _ ->
                    if (albumShelfKeys) "$ALBUM_SHELF_KEY_PREFIX$index" else index
                },
            ) { index, shelf ->
                val isAlbumPage = albumShelfKeys
                val canShowAll = !isAlbumPage &&
                    shelf.items.size > ARTIST_ROW_MAX_ITEMS
                val displayItems = remember(shelf.items, isAlbumPage) {
                    if (isAlbumPage) shelf.items
                    else shelf.items.take(ARTIST_ROW_MAX_ITEMS)
                }
                // #258: no álbum o respiro de cima já está no rodapé (32dp
                // abaixo do ℗, onde o degrau começa); a primeira prateleira
                // (quando não há "Sugestões" antes dela) põe 32dp de respiro
                // entre o degrau e o título. As seguintes ficam com 6dp, como
                // antes. Fora do álbum segue 22 + 10 = 32dp, como antes.
                Column(Modifier.padding(top = if (isAlbumPage) 0.dp else 22.dp)) {
                    SectionHeading(
                        title = shelf.title,
                        palette = palette,
                        onShowAll = if (canShowAll) {
                            { onActiveShelfChange(shelf) }
                        } else {
                            null
                        },
                        horizontalPadding = if (isAlbumPage) ABOUT_GUTTER else ARTIST_CONTENT_GUTTER,
                        titleFontWeight = if (isAlbumPage) FontWeight.Bold else null,
                        topPadding = if (isAlbumPage) {
                            if (index == 0 && suggested.isEmpty()) {
                                ALBUM_SHELF_STEP_GAP
                            } else {
                                ALBUM_SHELF_HEADING_GAP
                            }
                        } else {
                            10.dp
                        },
                    )
                    key(isAlbumPage) {
                        val carouselState = rememberLazyListState()
                        UniformShelfRow(
                            uniform = isAlbumPage,
                            probe = { AlbumShelfCardProbe() },
                        ) {
                        LazyRow(
                            state = carouselState,
                            contentPadding = PaddingValues(
                                horizontal = if (isAlbumPage) ABOUT_GUTTER else ARTIST_CONTENT_GUTTER,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            flingBehavior = rememberSnapFlingBehavior(
                                lazyListState = carouselState,
                                snapPosition = if (isAlbumPage) {
                                    SnapPosition.Start
                                } else {
                                    SnapPosition.Center
                                },
                            ),
                        ) {
                            items(displayItems) { item ->
                                // Página de álbum: o card mostra só o artista.
                                // O item em si não muda — o toque segue
                                // recebendo o original; o toque longo leva a
                                // cópia, para a legenda do card levantado
                                // mostrar o mesmo texto da fileira.
                                val cardItem = if (isAlbumPage) {
                                    item.copy(subtitle = albumCardSubtitle(item.subtitle, shelf.title))
                                } else {
                                    item
                                }
                                SectionCard(
                                    item = cardItem,
                                    palette = palette,
                                    onClick = { onSectionItemClick(item) },
                                    onLongPress = onSectionItemLongPress?.let { { it(cardItem) } },
                                    modifier = Modifier.width(
                                        if (item.isVideo) VIDEO_CARD_WIDTH else SHELF_CARD_WIDTH
                                    ),
                                    titleFontWeight = if (isAlbumPage) FontWeight.SemiBold else null,
                                    subtitleFontWeight = if (isAlbumPage) FontWeight.Medium else null,
                                    subtitleColor = if (isAlbumPage) {
                                        palette.onBackgroundDetail
                                    } else {
                                        palette.onBackgroundVariant
                                    },
                                    reserveSecondTitleLine = !isAlbumPage,
                                    cardShape = if (isAlbumPage) ALBUM_SLEEVE_SHAPE else null,
                                    edgeColor = if (isAlbumPage) pageBar.edge else null,
                                    edgeWidth = if (isAlbumPage) pageBar.edgeWidth else 1.dp,
                                )
                            }
                        }
                        }
                    }
                }
            }
            if (isArtist) aboutItem()
        }

                if (folder != null && folderState != null && folderState.selecting) {
                    LocalFolderSelectionBar(
                        folder = folder,
                        state = folderState,
                        songs = songs,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = topBarContentPadding(), start = PAGE_GUTTER, end = PAGE_GUTTER),
                    )
                }

                // A pílula do "sem rede, dado guardado": sobre a lista,
                // acima das barras de baixo, na cor da página.
                QueueActionNoticeHost(
                    notice = offlineNotice,
                    pageBar = pageBar.takeIf { page.type == BrowseType.ALBUM },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                )

    }
    }
} else {
    ArtistShelfGridPage(
        shelf = targetShelf,
        palette = palette,
        onItemClick = onSectionItemClick,
        onItemLongPress = onSectionItemLongPress,
        contentPadding = contentPadding,
    )
}
}
}
/**
 * O cabeçalho da página de álbum: o espaço da capa, o título, o crédito e a
 * linha de informações.
 *
 * A página de informações chama esta mesma função com [editing] preenchido: os
 * mesmos dp, os mesmos estilos, os mesmos textos; cada campo ganha um toque e
 * nada mais muda. Sem [editing] (a página), o desenho é exatamente o de antes.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun AlbumHeaderBlock(
    page: DetailPage,
    credit: String,
    artist: Song?,
    artistChoices: List<ArtistRef>,
    metaSegments: List<AlbumMetaSegment>,
    isExplicit: Boolean,
    /**
     * A fonte do título escolhida no editor pelo id guardado em
     * AlbumEdit.fontFamily. Null é a fonte do app. A página passa o salvo e o
     * cartão do editor passa o do rascunho. Os dois desenham pelo mesmo
     * [albumTitleFont] e nunca divergem.
     */
    titleFontKey: String? = null,
    /** O peso do título guardado ao lado da fonte; null é o padrão dela. */
    titleFontWeight: Int? = null,
    /**
     * O tamanho do título em porcentagem (70..160), do arrastador
     * "Tamanho" da aba FONTES: multiplica teto e mínimo da medida, por
     * cima da escala óptica da família. 100 é o tamanho de sempre. A
     * página passa o salvo e o cartão do editor passa o do rascunho.
     */
    titleFontScale: Int = 100,
    textColor: Color = Color.White,
    secondaryTextColor: Color = Color.White,
    metaSeparatorColor: Color? = null,
    /** Cor do nome do artista; padrão secondaryTextColor (a página de informações não passa). */
    artistColor: Color = secondaryTextColor,
    onArtistClick: ((String, String) -> Unit)? = null,
    editing: AlbumHeaderEditing? = null,
    /** A foto da capa dentro do próprio cabeçalho, no quadrado do editing.
     *  Null na página do álbum: lá a capa é a camada de trás (AlbumArtworkBackground). */
    coverUrl: String? = null,
    /** O ponto focal da capa estática, 0..1 (0.5 = centro): o recorte do Crop. */
    coverFocusX: Float = 0.5f,
    coverFocusY: Float = 0.5f,
    /** O vídeo da capa animada, tocando em loop por cima da estática no mesmo
     *  quadro. Só o editor o desenha aqui; a página tem a camada dela. */
    animatedCover: String? = null,
    /**
     * A animada está ligada (editor): desligada, ela pausa e cruza para a
     * estática em vez de sumir num corte. Reduzir animação é troca seca.
     */
    animatedCoverEnabled: Boolean = true,
    /**
     * A régua de qualidade do 3:4 da página, para a animada automática do
     * cartão escolher a mesma variante HLS que a página escolheu e acertar
     * o cache em disco dela. Null fora do editor.
     */
    animatedCoverQuality: CanvasRepository.AlbumPortraitQuality? = null,
    /** O fundo do quadrado da capa enquanto a foto não chega. */
    coverBackground: Color = Color.Transparent,
    /**
     * A cor em que o pé da capa sangrada se dissolve. A página do álbum pinta
     * esse degradê em AlbumArtworkBackground; a cópia recebe aqui a mesma cor
     * (palette.background) para a capa 3:4 do editor terminar igual à da
     * página. Só desenha com [editing], [albumScale] e [fullBleed]; null
     * mantém a capa inteira.
     */
    coverFootFadeColor: Color? = null,
    /**
     * A página de álbum passa true: capa 66% centrada, título até 28sp,
     * artista 15sp, linha de informações 13sp e vãos mais curtos. Desde o #142
     * a página de informações também passa true (com [editing]); false mantém
     * o cabeçalho antigo.
     */
    albumScale: Boolean = false,
    /**
     * #142: desenho atrás da capa da cópia (a página de informações passa o
     * AlbumCoverGlow do #130/#140). Só entra com [editing] e [albumScale]; a
     * página do álbum continua com o brilho de AlbumArtworkBackground.
     * Padrão null: nada muda para quem não passa.
     */
    coverGlow: (@Composable (Modifier) -> Unit)? = null,
    /**
     * #155: a edição do título escrita na própria página. Quando não é null, o
     * lugar do título desenha este campo no lugar do Text, com o mesmo estilo
     * medido para este nome (tamanho, quebra e cor), nada anda de lugar. A
     * página do álbum não passa: null, e o desenho é o de sempre.
     */
    titleField: (@Composable (TextStyle, Color, Modifier) -> Unit)? = null,
    /**
     * #155: a edição do artista sem folha. Quando não é null, a linha do crédito
     * continua com a foto e o nome do artista principal (o primeiro de
     * artistChoices) e este bloco entra logo abaixo: as cápsulas dos artistas
     * adicionais e a busca do ArtistChipsField (#170). Null na página do álbum.
     */
    artistEditor: (@Composable (Modifier, String?) -> Unit)? = null,
    /** #178: o editor do artista está aberto; false mantém os nomes em repouso. */
    artistEditing: Boolean = artistEditor != null,
    /** #163 (item 1): a linha de informações cruza o texto que chega depois. */
    animateMetaLine: Boolean = false,
    /** #185: superfície do E na linha de informações; null mantém o E de hoje. */
    metaBadgeSurface: Color? = null,
    /**
     * #188: a página do álbum com "Capa de álbum/playlist em tela cheia"
     * ligada. A capa (desenhada em AlbumArtworkBackground) vai da borda
     * esquerda à direita, quadrada, desde o topo do ecrã; aqui o cabeçalho só
     * reserva esse espaço — quadrado da largura inteira começando em 0, sem o
     * respiro da barra — e o título sobe FULL_BLEED_TITLE_OVERLAP sobre o
     * degradê do pé da capa. A cópia (Informações do álbum) e albumScale
     * false nunca passam true: padrão false mantém o desenho de hoje.
     */
    fullBleed: Boolean = false,
    /**
     * #210/#240: a capa desenhada está em 3:4 animado (tela cheia OU capa
     * pequena). No modo tela cheia o espaço e a sobreposição/vão escalam por
     * 4/3; no modo capa pequena o quadrado de 66% da largura cresce para
     * 66% × 4/3 pela mesma mola. Padrão false mantém o quadrado.
     */
    portraitCover: Boolean = false,
    /**
     * #261: idem ReleaseHeader; padrão false mantém o desenho de hoje.
     */
    portraitBleedFromSmall: Boolean = false,
    /**
     * Dois toques na capa da PÁGINA (sem [editing]) alternam o quadro
     * 3:4 <-> 1:1. No editor quem alterna é o editing.onCoverAspect.
     */
    onCoverDoubleTap: (() -> Unit)? = null,
) {
    // #178: o editor do artista entra e sai com a mola do app; com Reduzir
    // movimento ligado, nada anima (tween 0).
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // Known from the tap, before any row lands: the subtitle's credit names
    // the lead artist, and the album's own title already proves the Apple
    // namesake shares this catalogue (the proof reads release names as
    // well as track names — see AppleCatalogue.sharesTitles). The lookup
    // is a few small requests; starting it only once the rows were up put
    // the photo seconds behind the page it belongs to. So it starts here,
    // in a scope the tracklist landing cannot cancel, and the rows' titles
    // get their own pass if the album title proved nothing.
    // A foto é do artista do álbum (o primeiro das escolhas/do crédito),
    // nunca do crédito inteiro da primeira faixa: buscar "A, B" não acha
    // ninguém e a inicial ficava para sempre.
    val photoArtistName = artistChoices.firstOrNull()?.name
        ?: credit.substringBefore(',').trim()
    // #228: os artistas do álbum, na ordem, até 4. Artista único segue o
    // caminho de sempre; 2+ viram o agrupamento compacto de fotos.
    val offlinePhotoVersion by AppleArtistPhotos.updates.collectAsStateWithLifecycle()
    val offlineRecord = remember(page.browseId, offlinePhotoVersion) {
        OfflineAlbums.recordFor(page.browseId)
    }
    val artistPhotoNames = remember(page.browseId, artistChoices, photoArtistName, offlineRecord?.artists) {
        val fromChoices = artistChoices
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        // Só quem o crédito do álbum sustenta: registros antigos guardaram
        // também o elenco das faixas (mergeArtists somava as músicas), e isso
        // voltava a cada abertura, como se fosse cache do álbum.
        val fromOffline = offlineRecord?.artists.orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { name -> offlineRecord?.artist?.contains(name, ignoreCase = true) == true }
        val source = when {
            fromChoices.isNotEmpty() -> fromChoices
            // Sem distinct, um registro com artista repetido derrubava a
            // composição pela chave duplicada do agrupamento.
            fromOffline.isNotEmpty() -> fromOffline.distinct()
            else -> listOf(photoArtistName)
        }
        source.filter { it.isNotBlank() }.take(ARTIST_CLUSTER_MAX)
    }
    val singleArtistPhoto = artistPhotoNames.size == 1
    var artistPhotoUrls by remember(page.browseId, artistPhotoNames) {
        // #183/#247: o que já está no cache (memória ou disco) entra no primeiro
        // quadro; a cópia local guardada com o download vence a URL remota.
        mutableStateOf(
            artistPhotoNames.mapNotNull { name ->
                AppleArtistPhotos.displayPhoto(name)?.let { url -> name to url }
            }.toMap(),
        )
    }
    // #246: foto que falhou (rede fraca/offline) não deixa buraco no
    // cabeçalho: o URL vem do cache em disco, o bitmap não chega, e o vão
    // de 24dp (ou o do aglomerado) ficava vazio antes do nome.
    var artistPhotoErrors by remember(page.browseId, artistPhotoNames) {
        mutableStateOf(emptySet<String>())
    }
    LaunchedEffect(offlinePhotoVersion, artistPhotoNames) {
        if (offlinePhotoVersion == 0L) return@LaunchedEffect
        val fresh = artistPhotoNames.mapNotNull { name ->
            AppleArtistPhotos.localPhoto(name)?.let { local -> name to local }
        }.toMap()
        if (fresh.isNotEmpty()) artistPhotoUrls = artistPhotoUrls + fresh
    }
    val shownPhotoUrls = remember(artistPhotoUrls, offlinePhotoVersion) {
        artistPhotoUrls.mapValues { (name, url) ->
            AppleArtistPhotos.localPhoto(name) ?: url
        }
    }
    val artistPhotoUrl = if (singleArtistPhoto) {
        artistPhotoNames.firstOrNull()?.let { shownPhotoUrls[it] }
    } else {
        null
    }
    val photoScope = rememberCoroutineScope()
    var photoStartedFor by remember(page.browseId) { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(page.browseId, artistPhotoNames) {
        if (artistPhotoNames.isNotEmpty() && photoStartedFor != artistPhotoNames) {
            photoStartedFor = artistPhotoNames
            artistPhotoNames.forEach { name ->
                // Sem rede, ou ausência já confirmada no pacote: a foto
                // local/cache é o que há; buscar era rebusca residual.
                if (artistPhotoUrls[name] == null && !AudioCache.isOffline() &&
                    name !in offlineRecord?.photoNone.orEmpty()
                ) {
                    photoScope.launch {
                        AppleArtistPhotos.photoFor(name, catalogue = { listOf(page.title) })
                            ?.let { url ->
                                artistPhotoUrls = artistPhotoUrls +
                                    (name to (AppleArtistPhotos.localPhoto(name) ?: url))
                            }
                    }
                }
            }
        }
    }
    var photoRetriedFor by remember(page.browseId) { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(page.songs) {
        val titles = (page.songs as? UiState.Success)?.data.orEmpty().map { it.title }
        if (
            titles.isNotEmpty() &&
            artistPhotoNames.isNotEmpty() &&
            artistPhotoNames.any { artistPhotoUrls[it] == null } &&
            photoRetriedFor != artistPhotoNames
        ) {
            photoRetriedFor = artistPhotoNames
            artistPhotoNames.forEach { name ->
                if (artistPhotoUrls[name] == null && !AudioCache.isOffline() &&
                    name !in offlineRecord?.photoNone.orEmpty()
                ) {
                    photoScope.launch {
                        AppleArtistPhotos.photoFor(name, { titles }, forceRefresh = true)
                            ?.let { url ->
                                artistPhotoUrls = artistPhotoUrls +
                                    (name to (AppleArtistPhotos.localPhoto(name) ?: url))
                            }
                    }
                }
            }
        }
    }
    // Na cópia o toque no nome é o campo do artista, não abrir o artista.
    val artistClick = if (editing != null) null else onArtistClick
    val coverRequestContext = LocalPlatformContext.current
    val title = editing?.title ?: page.title
    val artistFontSize = if (albumScale) 15.sp else 16.sp
    val artistLineHeight = if (albumScale) 19.sp else TextUnit.Unspecified
    val artistFontWeight = if (albumScale) FontWeight.SemiBold else FontWeight.Bold
    // #210/#240: com a capa 3:4 (tela cheia ou capa pequena) o espaço da capa
    // cresce por 4/3; em tela cheia a sobreposição e o vão acompanham o mesmo
    // fator; na capa pequena o vão fixo basta e o título desce com o pé.
    val coverPortraitScale by animateFloatAsState(
        targetValue = if (portraitCover) 4f / 3f else 1f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = ALBUM_COVER_SPRING_DAMPING,
            stiffness = ALBUM_COVER_SPRING_STIFFNESS,
        ),
        label = "album cover portrait scale",
    )
    // #261: 0 = capa pequena (66%, quadrada); 1 = capa sangrada (100%, 3:4).
    // O alvo e o ESTADO FINAL (sangrar ou nao), nao o ramo de agora: antes o
    // bleedT era forcado a 0 quando [fullBleed] desligava, entao ir para a 3:4
    // animava pela mola e voltar para a 1:1 era um corte seco no duplo toque.
    // Agora o mesmo Animatable vai e volta, e [bleedGeometry] mantem os ramos
    // da sangria vivos durante a volta ate o progresso assentar em 0, onde as
    // duas formulas coincidem (sem salto na troca de ramo).
    val bleedGrow by animateFloatAsState(
        targetValue = if (fullBleed || portraitBleedFromSmall) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = ALBUM_COVER_SPRING_DAMPING,
            stiffness = ALBUM_COVER_SPRING_STIFFNESS,
        ),
        label = "album portrait bleed",
    )
    val bleedT = bleedGrow.coerceIn(0f, 1f)
    val bleedGeometry = fullBleed || bleedT > 0f
    Column {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // Posição usada pelo cabeçalho antigo com um título de uma linha.
            val alturaAntiga = maxWidth * (4f / 3f)
            // #265: em tela cheia a capa começa em y=0 (sem statusTop).

            // A capa quadrada começa abaixo da barra. Na página de álbum tem
            // 66% da largura da tela, centrada (o mesmo quadrado desenhado em
            // AlbumArtworkBackground). Na cópia (informações) é o mesmo quadrado
            // desde o #142. Com [fullBleed] (#188) a capa é um quadrado da
            // largura toda começando no topo do ecrã, e o título entra
            // FULL_BLEED_TITLE_OVERLAP no degradê do pé dela. Com
            // [fullBleedPortrait] (#210) a capa animada é 3:4 e a caixa fica com
            // 4/3 da largura, escalando sobreposição e vão pelo mesmo fator.
            // #261: [portraitBleedFromSmall] leva largura, topo, sobreposição
            // e vão de 66% a 100% pela mola.
            val sleeveFraction = ALBUM_SLEEVE_FRACTION +
                (1f - ALBUM_SLEEVE_FRACTION) * bleedT
            val capaAltura = when {
                bleedGeometry || albumScale -> maxWidth * sleeveFraction * coverPortraitScale
                else -> (maxWidth - ABOUT_GUTTER * 2).coerceAtLeast(0.dp)
            }
            val topoDaCapa = when {
                // #265: em tela cheia a capa começa em y=0; na mola da capa
                // pequena (bleedT 0→1, e 1→0 na volta) desce de
                // albumArtworkTopBarContentPadding() até 0 e volta ao mesmo lugar.
                bleedGeometry -> albumArtworkTopBarContentPadding() * (1f - bleedT)
                albumScale -> albumArtworkTopBarContentPadding()
                else -> artworkTopBarContentPadding()
            }
            val fimDaCapa = if (bleedGeometry) {
                (topoDaCapa + capaAltura -
                    FULL_BLEED_TITLE_OVERLAP * bleedT * coverPortraitScale)
                    .coerceAtLeast(0.dp)
            } else {
                minOf(topoDaCapa + capaAltura, alturaAntiga)
            }
            val gapCapaTitulo = when {
                bleedGeometry -> ALBUM_GAP_CAPA_TITULO * coverPortraitScale
                albumScale -> ALBUM_GAP_CAPA_TITULO
                else -> GAP_CAPA_TITULO
            }
            // O título começa a uma folga fixa do pé da capa: a mesma para um,
            // dois ou três versos, e sem depender da posição do cabeçalho antigo.
            val inicioDoTitulo = fimDaCapa + gapCapaTitulo

            Column(modifier = Modifier.fillMaxWidth()) {
                // O espaço da capa. Na página é só espaço: a capa é a camada
                // desenhada atrás da lista. Na cópia, o toque cai exatamente
                // sobre o quadrado dela, para trocar a foto.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(inicioDoTitulo),
                ) {
                    // Na página a capa é a camada de trás: o gesto mora
                    // neste retângulo invisível, exatamente sobre ela
                    // (mesma largura, topo e altura da caixa desenhada).
                    // Só dois toques: um toque e o arrasto de rolar seguem
                    // sendo da lista.
                    if (editing == null && onCoverDoubleTap != null) {
                        val coverDoubleTap by rememberUpdatedState(onCoverDoubleTap)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(sleeveFraction)
                                .padding(top = topoDaCapa)
                                .requiredHeight(capaAltura)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { coverDoubleTap?.invoke() },
                                    )
                                },
                        )
                    }
                    if (editing != null) {
                        // #142: o brilho atrás da capa, na mesma caixa e no
                        // mesmo lugar da capa da página do álbum (o Canvas
                        // desenha GLOW_SCALE vezes o lado, centrado, então
                        // passa das bordas da caixa sem clip).
                        // Na sangria o brilho sai, como na página do álbum.
                        if (coverGlow != null && albumScale && bleedT < 1f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(sleeveFraction)
                                    .padding(top = topoDaCapa)
                                    .requiredHeight(capaAltura),
                            ) {
                                coverGlow(Modifier.matchParentSize())
                            }
                        }
                        // Feedback de toque da capa: 0,97 na mola do app, sem
                        // ripple (o app não usa ripple nos campos do cabeçalho).
                        val coverInteraction = remember { MutableInteractionSource() }
                        val coverPressed by coverInteraction.collectIsPressedAsState()
                        val coverPressScale by animateFloatAsState(
                            targetValue = if (coverPressed) 0.97f else 1f,
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                            label = "album info cover press",
                        )
                        // O editing é recriado a cada recomposição: o detector de
                        // arrasto lê o callback por estado atualizado para não
                        // reiniciar (e matar o gesto) a cada quadro.
                        val coverDrag by rememberUpdatedState(editing.onCoverDrag)
                        val coverPick by rememberUpdatedState(editing.onCoverPick)
                        // As coordenadas da capa: a lupa do conta-gotas mora
                        // fora do cartão e recebe o dedo já em coordenadas
                        // da janela, convertidas pelo nó do próprio gesto
                        // (localToWindow) — exato com escala do cartão e
                        // do toque, sem reconstruir por razão de retângulo.
                        var coverCoordinates by remember {
                            mutableStateOf<LayoutCoordinates?>(null)
                        }
                        Box(
                            modifier = Modifier
                                .align(
                                    if (albumScale) Alignment.TopCenter else Alignment.BottomStart,
                                )
                                .then(
                                    if (albumScale) {
                                        Modifier
                                            .fillMaxWidth(sleeveFraction)
                                            .padding(top = topoDaCapa)
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = ABOUT_GUTTER)
                                            .padding(bottom = gapCapaTitulo)
                                    },
                                )
                                // A caixa desenhada usa a MESMA conta do espaço
                                // reservado (largura da moldura × 4/3 quando é
                                // retrato): antes ficava 1:1 e a foto 3:4 era
                                // recortada dentro de um quadro quase quadrado.
                                .onGloballyPositioned { coverCoordinates = it }
                                .then(
                                    if (albumScale) {
                                        // requiredHeight: o quadro reservado
                                        // termina antes do pé (o título entra
                                        // na sobreposição), mas a capa desenhada
                                        // continua sendo 3:4 inteira.
                                        Modifier.requiredHeight(capaAltura)
                                    } else {
                                        Modifier.aspectRatio(1f)
                                    },
                                )
                                .graphicsLayer {
                                    scaleX = coverPressScale
                                    scaleY = coverPressScale
                                }
                                .clip(
                                    if (albumScale) {
                                        // Como na página: o canto de 8dp some
                                        // quando a capa sangra até as bordas.
                                        RoundedCornerShape(8.dp * (1f - bleedT))
                                    } else {
                                        SLEEVE_SHAPE
                                    },
                                )
                                // Como na página: na sangria o fundo do card some
                                // e só a foto fica.
                                .background(coverBackground.copy(alpha = 1f - bleedT))
                                // O pé se dissolve na cor da página na camada
                                // AlbumBleedFootFade logo abaixo, depois desta
                                // caixa: dentro dela o degradê terminava na
                                // borda e a fileira do pé vazava na escala do
                                // cartão.
                                // Com o conta-gotas ligado, toque e arrasto
                                // escolhem a cor na foto; sem ele, um toque abre
                                // o menu da capa, dois toques alternam o quadro
                                // (1:1 ↔ 3:4), com a mola que o cabeçalho já tem.
                                .then(
                                    if (coverPick != null) {
                                        // Um gesto so para o conta-gotas. O dedo
                                        // descendo ja amostra e levanta a lupa
                                        // sem esperar o arrasto passar do limiar
                                        // e o toque simples confirma ao soltar.
                                        // Sair do quadro e soltar fora cancela
                                        // no editor que recebe as fases.
                                        Modifier.pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val down = awaitFirstDown(
                                                        requireUnconsumed = false,
                                                    )
                                                    down.consume()
                                                    coverPick?.invoke(
                                                        CoverPickPhase.START,
                                                        down.position,
                                                        size,
                                                        coverCoordinates
                                                            ?.localToWindow(down.position)
                                                            ?: down.position,
                                                    )
                                                    var finished = false
                                                    while (!finished) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes
                                                            .firstOrNull { it.id == down.id }
                                                        if (change == null) {
                                                            coverPick?.invoke(
                                                                CoverPickPhase.CANCEL,
                                                                down.position,
                                                                size,
                                                                coverCoordinates
                                                                    ?.localToWindow(down.position)
                                                                    ?: down.position,
                                                            )
                                                            finished = true
                                                        } else if (change.changedToUp()) {
                                                            change.consume()
                                                            coverPick?.invoke(
                                                                CoverPickPhase.END,
                                                                change.position,
                                                                size,
                                                                coverCoordinates?.localToWindow(change.position) ?: change.position,
                                                            )
                                                            finished = true
                                                        } else if (!change.pressed) {
                                                            coverPick?.invoke(
                                                                CoverPickPhase.CANCEL,
                                                                change.position,
                                                                size,
                                                                coverCoordinates?.localToWindow(change.position) ?: change.position,
                                                            )
                                                            finished = true
                                                        } else {
                                                            change.consume()
                                                            coverPick?.invoke(
                                                                CoverPickPhase.MOVE,
                                                                change.position,
                                                                size,
                                                                coverCoordinates?.localToWindow(change.position) ?: change.position,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Modifier
                                            .combinedClickable(
                                                interactionSource = coverInteraction,
                                                indication = null,
                                                onDoubleClick = editing.onCoverAspect,
                                                onClick = editing.onCover,
                                            )
                                            // O arrasto move o ponto focal da foto; ele
                                            // consome o gesto, então a lista não rola
                                            // quando o dedo começa na capa.
                                            .pointerInput(Unit) {
                                                detectDragGestures { change, drag ->
                                                    change.consume()
                                                    if (size.width > 0 && size.height > 0) {
                                                        coverDrag(
                                                            drag.x / size.width,
                                                            drag.y / size.height,
                                                        )
                                                    }
                                                }
                                            }
                                    },
                                ),
                        ) {
                            if (coverUrl != null) {
                                AsyncImage(
                                    // A maior rendition que o servidor tiver
                                    // (HERO_ART_PX), decodificada até o teto da
                                    // página: sem o size explícito o decode pode
                                    // travar no primeiro layout menor.
                                    model = ImageRequest.Builder(coverRequestContext)
                                        .data(coverUrl.artworkAt(HERO_ART_PX))
                                        .size(ALBUM_HERO_DECODE_PX, ALBUM_HERO_DECODE_PX)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = BiasAlignment(
                                        coverFocusX * 2f - 1f,
                                        coverFocusY * 2f - 1f,
                                    ),
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                            // A capa animada por cima da estática: o mesmo
                            // quadro, recortada igual, e some sozinha se não
                            // puder ser tocada.
                            if (animatedCover != null) {
                                // No 1:1 a animada sai no mesmo progresso
                                // em que o quadro encolhe (e volta com ele
                                // no 3:4): sem corte seco nem fantasma. O
                                // liga/desliga do editor cruza no mesmo
                                // espírito: pausada, ela dissolve na
                                // estática; religada, volta por cima dela.
                                val animatedCoverFade by animateFloatAsState(
                                    targetValue = if (animatedCoverEnabled) 1f else 0f,
                                    animationSpec = tween(
                                        durationMillis = if (reduceMotion) 0 else 220,
                                    ),
                                    label = "animated cover enabled fade",
                                )
                                AnimatedCover(
                                    uri = animatedCover,
                                    cornerRadius = 8.dp * (1f - bleedT),
                                    playing = portraitCover && animatedCoverEnabled,
                                    maxVideoWidthPx = animatedCoverQuality?.maxWidthPx,
                                    maxVideoHeightPx = animatedCoverQuality?.heightRange?.last,
                                    minPortraitHeightPx = animatedCoverQuality
                                        ?.heightRange?.first ?: 1080,
                                    requirePortrait3x4 = animatedCoverQuality != null,
                                    revealInstantly = reduceMotion,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .graphicsLayer {
                                            alpha = ((coverPortraitScale - 1f) * 3f)
                                                .coerceIn(0f, 1f) * animatedCoverFade
                                        },
                                )
                            }
                        }
                        // O esfumado do pé, por cima da estática e da
                        // animada e continuando sólido abaixo da borda da
                        // capa: é o que apaga a emenda no cartão encolhido.
                        // Sem gesto próprio, o toque e o conta-gotas da
                        // capa seguem valendo através dele.
                        if (albumScale && bleedGeometry) {
                            coverFootFadeColor?.let { footFade ->
                                AlbumBleedFootFade(
                                    color = footFade,
                                    alphaScale = bleedT,
                                    fadeHeight = capaAltura * ALBUM_BLEED_FOOT_FADE,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth(sleeveFraction)
                                        .offset(
                                            y = topoDaCapa + capaAltura *
                                                (1f - ALBUM_BLEED_FOOT_FADE),
                                        )
                                        // Encolhe junto com a capa no toque,
                                        // com o pivô no centro dela (que fica
                                        // acima desta camada).
                                        .graphicsLayer {
                                            scaleX = coverPressScale
                                            scaleY = coverPressScale
                                            transformOrigin =
                                                androidx.compose.ui.graphics
                                                    .TransformOrigin(
                                                        0.5f,
                                                        (capaAltura *
                                                            ALBUM_BLEED_FOOT_FADE -
                                                            capaAltura / 2) /
                                                            (capaAltura *
                                                                ALBUM_BLEED_FOOT_FADE +
                                                                ALBUM_BLEED_FOOT_OVERLAP),
                                                    )
                                        },
                                )
                            }
                        }
                    }
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ABOUT_GUTTER),
                    contentAlignment = Alignment.BottomStart,
                ) {
                val textMeasurer = rememberTextMeasurer()
                val density = LocalDensity.current
                val titleContext = LocalContext.current
                val availableWidthPx = with(density) { maxWidth.roundToPx() }
                // O corte escolhido no editor manda no título, família e
                // peso juntos; sem escolha, o ExtraBold de sempre na fonte
                // do app.
                val titleFont = albumTitleFont(titleFontKey, titleFontWeight)
                val titleStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = titleFont?.weight ?: FontWeight.ExtraBold,
                    fontFamily = titleFont?.family
                        ?: MaterialTheme.typography.headlineMedium.fontFamily,
                    lineBreak = LineBreak.Simple,
                )
                // O tamanho é medido no peso vivo, o mesmo que desenha:
                // afinar deixa caber mais texto na linha e a quebra
                // recalcula para preencher a largura, engrossar devolve
                // a palavra para baixo. Medir no peso padrão congelava
                // a quebra e sobrava vazio à direita da primeira linha
                // mesmo cabendo mais. O que tornava o reflow feio não
                // era ele existir, era a mola perseguindo o dedo e o
                // bloco abaixo saltando atrás: aqui o tamanho anda em
                // passos finos colado no arrasto (sem mola enquanto o
                // peso muda, ver titleWeightChanged) e a altura
                // reservada continua sendo a maior do eixo, então
                // artista/metadados não pulam quando a linha vira.
                val measureStyle = titleStyle
                // A altura de linha é a que a fonte pede (ascendente +
                // descendente dela), não os 36 fixos herdados: em
                // manuscrita o rabinho do g/y saía da caixa de linha e
                // o cartão do editor cortava, a página não. Trim.None
                // mantém a linha inteira na caixa, primeira e última.
                val titleLineHeightFactor = remember(titleFontKey, albumScale) {
                    if (albumScale) {
                        albumTitleFontLineHeightFactor(titleContext, titleFontKey)
                    } else {
                        36f / 28f
                    }
                }
                // Trim.None sempre na escala do álbum: o Trim.Both
                // aparava a caixa da última linha e cortava o rabinho
                // do g/y de manuscrita cuja métrica declarada cabe no
                // piso (a tinta desce além do descendente declarado).
                // Medida, reserva e desenho usam o mesmo, senão divergem.
                val titleLineTrim = if (albumScale) {
                    LineHeightStyle.Trim.None
                } else {
                    LineHeightStyle.Trim.Both
                }

                // A escala óptica da família: fonte de glifo pequeno
                // no corpo (manuscrita importada, slab de x baixo)
                // lia menor que as outras no mesmo tamanho nominal,
                // no cartão e na página. O teto e o mínimo andam
                // juntos por ela; a cópia de Informações fica como
                // sempre foi.
                val titleOpticalScale = remember(titleFontKey, albumScale) {
                    if (albumScale) {
                        albumTitleFontOpticalScale(titleContext, titleFontKey)
                    } else {
                        1f
                    }
                }
                // #163 (item 17): o teto acompanha a escala de fonte do
                // sistema e o mínimo é uma fração do teto; quando nada
                // fecha em duas linhas, o texto corta com reticências.
                // O tamanho do usuário multiplica o teto (e o mínimo,
                // que é fração dele): título curto cresce até 160% de
                // verdade, título longo continua descendo até quebrar
                // bem — o auto-ajuste manda no teto e a página nunca
                // quebra por causa do arrastador.
                val titleMaximumSp = if (albumScale) {
                    28f * density.fontScale * titleOpticalScale *
                        (titleFontScale.coerceIn(70, 160) / 100f)
                } else {
                    36f
                }
                val titleMinimumSp =
                    if (albumScale) titleMaximumSp * (16f / 28f) else 16f
                // O piso de presença da regra abaixo: 85% do teto
                // na escala do álbum (na grade de 0,5sp da busca);
                // fora dela não há piso, a busca desce ao mínimo.
                val titlePresenceFloorSp = if (albumScale) {
                    maxOf(titleMinimumSp, titleMaximumSp * 0.85f)
                } else {
                    titleMinimumSp
                }

                // A regra do título, uma só, previsível como no
                // SwiftUI (fonte de presença + minimumScaleFactor):
                //
                // 1. O título mora perto do teto: entre 100% e 85%
                //    dele. Encolher mais que isso só para caber numa
                //    linha, ou para fugir de uma última linha curta,
                //    não acontece — duas linhas grandes vencem uma
                //    linha pequenininha, sempre.
                // 2. Nessa faixa, vale o maior tamanho que quebra
                //    bem: uma linha, ou duas com a última ocupando
                //    ao menos 35% da largura. Se nenhum quebra bem
                //    mas algum cabe em duas linhas, vale o maior
                //    que cabe em duas — a órfã fica, o tamanho não
                //    desaba atrás dela.
                // 3. Só título gigante desce do piso de 85%: o que
                //    ainda quebra em três linhas no piso encolhe o
                //    mínimo para fechar em duas, e para aí. Se nem
                //    no mínimo fecha, o mínimo desenha com
                //    reticências, como sempre.
                // 4. Buraco à direita da primeira linha: se encolher
                //    dentro da faixa de presença puxa a palavra
                //    seguinte e enche a linha, encolhe — tem espaço,
                //    entra. Nunca abaixo do piso.
                //
                // A quebra é gulosa (LineBreak.Simple, enche a
                // primeira linha até onde cabe); equilibrar as
                // linhas deixava vazio à direita mesmo cabendo a
                // palavra seguinte. Passos de 0,5: o tamanho
                // acompanha o peso quase contínuo, sem o degrau de
                // 1sp que fazia a quebra oscilar no limiar.
                fun chooseTitleSizeSp(style: TextStyle): Float {
                    fun measureAt(sizeSp: Float) = textMeasurer.measure(
                        text = title,
                        style = style.copy(
                            fontSize = sizeSp.sp,
                            lineHeight = (sizeSp * titleLineHeightFactor).sp,
                            lineHeightStyle = LineHeightStyle(
                                LineHeightStyle.Alignment.Proportional,
                                titleLineTrim,
                            ),
                        ),
                        overflow = TextOverflow.Clip,
                        softWrap = true,
                        constraints = Constraints(maxWidth = availableWidthPx),
                    )
                    val presenceFloorSp = titlePresenceFloorSp
                    var size = titleMaximumSp
                    var largestTwoLinesSp: Float? = null
                    var baseSize: Float? = null
                    while (size >= titleMinimumSp) {
                        val result = measureAt(size)
                        // Largura, não coordenada: em RTL a linha
                        // encosta na direita e getLineRight leria
                        // cheia mesmo curta.
                        val breaksWell = result.lineCount == 1 ||
                            (
                                result.lineCount == 2 &&
                                    result.lineWidth(1) >=
                                    availableWidthPx * 0.35f
                                )
                        if (size >= presenceFloorSp) {
                            if (
                                result.lineCount <= 2 &&
                                largestTwoLinesSp == null
                            ) {
                                largestTwoLinesSp = size
                            }
                            if (breaksWell) {
                                baseSize = size
                                break
                            }
                        } else {
                            // Abaixo do piso só entra título gigante:
                            // se já cabia em duas linhas na faixa de
                            // presença, é lá que ele fica, no maior
                            // tamanho que cabia — não desce atrás de
                            // uma linha só. Se não cabia, para no
                            // primeiro tamanho que fecha em duas.
                            baseSize = largestTwoLinesSp
                                ?: size.takeIf { result.lineCount <= 2 }
                            if (baseSize != null) break
                        }
                        size -= 0.5f
                    }
                    // O fallback órfão é da regra de presença; fora
                    // da escala do álbum, nada quebrando bem até o
                    // mínimo volta o mínimo, como sempre foi.
                    val chosenSize = baseSize
                        ?: largestTwoLinesSp.takeIf { albumScale }
                        ?: titleMinimumSp
                    if (!albumScale) return chosenSize
                    // Regra 4, o buraco: parar no primeiro tamanho
                    // que quebra bem deixava vazio gritante à
                    // direita quando a palavra seguinte quase cabia
                    // — em manuscrita fina o avanço dos glifos é
                    // maior que a tinta, então "brighter" não
                    // entrava no teto mesmo sobrando espaço visível.
                    // Encolher dentro da faixa de presença para
                    // puxar a palavra e encher a primeira linha vale
                    // mais que o teto com buraco. A guarda de órfã
                    // afrouxa só aqui: última linha a partir de 28%
                    // não é órfã ridícula quando a primeira ficou
                    // cheia.
                    val base = measureAt(chosenSize)
                    if (base.lineCount != 2) return chosenSize
                    val baseFill = base.lineWidth(0) / availableWidthPx
                    if (baseFill >= 0.90f) return chosenSize
                    var candidate = chosenSize - 0.5f
                    val floor = maxOf(presenceFloorSp, chosenSize * 0.85f)
                    while (candidate >= floor) {
                        val result = measureAt(candidate)
                        if (result.lineCount == 1) return candidate
                        if (result.lineCount == 2) {
                            val fill = result.lineWidth(0) /
                                availableWidthPx
                            val lastFill = result.lineWidth(1) /
                                availableWidthPx
                            if (
                                fill >= 0.88f &&
                                fill >= baseFill + 0.12f &&
                                lastFill >= 0.28f
                            ) {
                                return candidate
                            }
                        }
                        candidate -= 0.5f
                    }
                    return chosenSize
                }

                // O tamanho vivo, no peso que desenha: a quebra
                // recalcula conforme a grossura e preenche a largura.
                val titleTargetSp = remember(
                    title,
                    availableWidthPx,
                    density,
                    measureStyle,
                    titleFontKey,
                    titleFontWeight,
                    albumScale,
                    titleOpticalScale,
                    titleLineHeightFactor,
                    titleFontScale,
                ) {
                    chooseTitleSizeSp(measureStyle)
                }

                // A altura reservada é FIXA no eixo do peso: a maior
                // ocupação do título entre os extremos (e o padrão),
                // cada um no tamanho que ele mesmo pediria. Título
                // que quebra em duas linhas no peso grosso reserva as
                // duas mesmo desenhado fino numa só — artista,
                // metadados e descrição não sobem nem descem quando a
                // quebra vira entre uma e duas linhas, que era o
                // incômodo de verdade. Título curto, uma linha em
                // qualquer peso, reserva uma só: sem buraco na página
                // salva nem salto na entrega do editor, porque cartão
                // e página reservam o mesmo. Fora da escala do álbum,
                // nada reserva. Sem o peso vivo nas chaves: arrastar
                // o peso não remede nem move a reserva.
                val titleHeadlineStyle = MaterialTheme.typography.headlineMedium
                val titleReservedHeightPx = remember(
                    title,
                    titleHeadlineStyle,
                    availableWidthPx,
                    density,
                    titleFontKey,
                    albumScale,
                    titleOpticalScale,
                    titleLineHeightFactor,
                    titleFontScale,
                ) {
                    if (!albumScale) {
                        0
                    } else {
                        // Base determinística, nunca o estilo vivo: a
                        // reserva não pode depender do peso em que a
                        // composição nasceu, senão cartão e página
                        // reservam alturas diferentes e o artista salta
                        // na entrega do Pronto.
                        val baseStyle = titleHeadlineStyle.copy(
                            lineBreak = LineBreak.Simple,
                        )
                        val extremes = listOf(100, null, 1000)
                            .map { extreme ->
                                val extremeFont = if (extreme == null) {
                                    albumTitleFont(titleFontKey, null)
                                        ?: albumTitleFont(titleFontKey, 800)
                                } else {
                                    albumTitleFont(titleFontKey, extreme)
                                }
                                baseStyle.copy(
                                    fontWeight = extremeFont?.weight
                                        ?: FontWeight.ExtraBold,
                                    fontFamily = extremeFont?.family
                                        ?: baseStyle.fontFamily,
                                )
                            }
                            // Peso único resolve os três extremos para
                            // a mesma fonte: medir uma vez só.
                            .distinctBy { it.fontFamily to it.fontWeight }
                        val sampled = extremes.map { extremeStyle ->
                            val extremeSp = chooseTitleSizeSp(extremeStyle)
                            val measured = textMeasurer.measure(
                                text = title,
                                style = extremeStyle.copy(
                                    fontSize = extremeSp.sp,
                                    lineHeight = (
                                        extremeSp * titleLineHeightFactor
                                        ).sp,
                                    lineHeightStyle = LineHeightStyle(
                                        LineHeightStyle.Alignment.Proportional,
                                        titleLineTrim,
                                    ),
                                ),
                                overflow = TextOverflow.Ellipsis,
                                softWrap = true,
                                maxLines = 2,
                                constraints = Constraints(
                                    maxWidth = availableWidthPx,
                                ),
                            )
                            measured.lineCount to measured.size.height
                        }
                        val sampledMax = sampled.maxOf { it.second }
                        // O pico desenhado mora na virada de peso:
                        // fino numa linha (ou quebrando bem menor),
                        // um pouco mais grosso pode desenhar duas
                        // linhas bem maiores — a órfã aceita na faixa
                        // de presença faz o tamanho escolhido subir
                        // quando o peso engrossa e a quebra boa some.
                        // Amostrar só os extremos deixava a reserva
                        // menor que esse desenho e o artista descia
                        // ao entrar na faixa. O limite de qualquer
                        // peso intermediário é o maior tamanho em que
                        // o peso fino cabe em duas linhas: mais
                        // grosso nunca cabe em duas num tamanho maior
                        // que o fino. A reserva cobre duas linhas
                        // nesse tamanho; o respiro sobe para o
                        // degradê da capa, ancorado embaixo. Peso
                        // único não tem virada: reserva o desenhado.
                        val anyTwoLines = sampled.any { it.first >= 2 }
                        val lightestLargestTwoLinesSp =
                            if (extremes.size > 1) {
                                var probe = titleMaximumSp
                                var found: Float? = null
                                while (probe >= titlePresenceFloorSp) {
                                    val lines = textMeasurer.measure(
                                        text = title,
                                        style = extremes.first().copy(
                                            fontSize = probe.sp,
                                            lineHeight = (
                                                probe *
                                                    titleLineHeightFactor
                                                ).sp,
                                            lineHeightStyle =
                                                LineHeightStyle(
                                                    LineHeightStyle
                                                        .Alignment
                                                        .Proportional,
                                                    titleLineTrim,
                                                ),
                                        ),
                                        overflow = TextOverflow.Clip,
                                        softWrap = true,
                                        constraints = Constraints(
                                            maxWidth = availableWidthPx,
                                        ),
                                    ).lineCount
                                    if (lines <= 2) {
                                        found = probe
                                        break
                                    }
                                    probe -= 0.5f
                                }
                                found
                            } else {
                                null
                            }
                        val peakHeight = lightestLargestTwoLinesSp?.let {
                            with(density) {
                                (2f * it * titleLineHeightFactor)
                                    .sp.roundToPx()
                            }
                        }
                        if (
                            anyTwoLines && peakHeight != null &&
                            peakHeight > sampledMax
                        ) {
                            peakHeight
                        } else if (anyTwoLines) {
                            // Sem pico acima do amostrado: um fio de
                            // folga cobre a não-monotonicidade do
                            // limiar de órfã entre os extremos.
                            sampledMax + with(density) {
                                titleLineHeightFactor.sp.roundToPx()
                            }
                        } else {
                            sampledMax
                        }
                    }
                }
                // Arrastando o tamanho na aba FONTES, título e reserva
                // acompanham o dedo 1:1, sem mola perseguindo: a mola
                // atrás do arrasto era o fantasma do peso. Ela fica
                // para título novo e giro de tela, com a escala parada.
                val lastTitleFontScale = remember {
                    mutableStateOf(titleFontScale)
                }
                val titleScaleChanged =
                    lastTitleFontScale.value != titleFontScale
                SideEffect { lastTitleFontScale.value = titleFontScale }
                // Idem para o peso: enquanto ele anda, tamanho, quebra
                // e reserva acompanham o dedo 1:1. A mola atrás do
                // arrasto remedía a cada quadro, a quebra oscilava e
                // o bloco abaixo perseguia — o fantasma antigo. Parou
                // o dedo, já está no lugar; a mola fica para título
                // novo e giro de tela.
                val lastTitleFontWeight = remember {
                    mutableStateOf(titleFontWeight)
                }
                val titleWeightChanged =
                    lastTitleFontWeight.value != titleFontWeight
                SideEffect { lastTitleFontWeight.value = titleFontWeight }
                // Digitar no painel muda o título a cada tecla: tamanho
                // e reserva colados no texto, sem mola perseguindo a
                // digitação e refluindo as palavras atrás do dedo.
                val lastTitleText = remember { mutableStateOf(title) }
                val titleTextChanged = lastTitleText.value != title
                SideEffect { lastTitleText.value = title }
                // A reserva não muda com o peso, então animá-la não
                // traz o fantasma de volta: ela só anda quando o texto
                // ou a família mudam, e aí artista/metadados deslizam
                // uma vez em vez de saltar atrás da digitação.
                val titleReservedHeight by animateDpAsState(
                    targetValue = with(density) {
                        titleReservedHeightPx.toDp()
                    },
                    animationSpec = if (
                        reduceMotion || titleScaleChanged ||
                        titleWeightChanged || titleTextChanged
                    ) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.85f, stiffness = 380f)
                    },
                    label = "album title reserved height",
                )
                // A troca de tamanho do título (título novo, giro da tela)
                // anda na mola do app, a mesma do #105 (damping 0,85,
                // stiffness 380). A cópia (albumScale false) continua no pulo
                // de antes. O texto mede a cada quadro e o bloco embaixo
                // acompanha, sem "pá".
                // Com o campo aberto o tamanho congela no que estava: sem
                // isso cada tecla recalculava o alvo e a fonte "respirava"
                // atrás do texto, empurrando artista/meta com atraso. Ao
                // fechar, a mola roda uma vez até o tamanho novo.
                val frozenTitleSp = remember(titleField != null) {
                    if (titleField != null) titleTargetSp else null
                }
                // Trocar de família troca o tamanho de uma vez, sem
                // mola: animando o tamanho, o texto remede a cada
                // quadro, a quebra oscila entre uma e duas linhas e o
                // bloco abaixo persegue — o desenho duplicado/fantasma
                // do arrasto de peso era essa perseguição. A mola fica
                // para título novo e giro de tela, na mesma família.
                val lastTitleFontKey = remember { mutableStateOf(titleFontKey) }
                val titleFontSwitched = lastTitleFontKey.value != titleFontKey
                SideEffect { lastTitleFontKey.value = titleFontKey }
                val titleSizeSp = if (albumScale) {
                    animateFloatAsState(
                        targetValue = frozenTitleSp ?: titleTargetSp,
                        animationSpec = if (
                            reduceMotion || titleFontSwitched ||
                            titleScaleChanged || titleWeightChanged ||
                            titleTextChanged
                        ) {
                            tween(0)
                        } else {
                            spring(dampingRatio = 0.85f, stiffness = 380f)
                        },
                        label = "album title size",
                    ).value
                } else {
                    frozenTitleSp ?: titleTargetSp
                }

                val tituloDesenhado = titleStyle.copy(
                    fontSize = titleSizeSp.sp,
                    // Fora da escala do álbum (Informações), a linha
                    // de sempre; dentro, a que a fonte pede.
                    lineHeight = if (albumScale) {
                        (titleSizeSp * titleLineHeightFactor).sp
                    } else {
                        36.sp
                    },
                    lineHeightStyle = LineHeightStyle(
                        LineHeightStyle.Alignment.Proportional,
                        titleLineTrim,
                    ),
                )
                // Um desenho só, ancorado embaixo da altura reservada:
                // fino numa linha, o respiro sobe para o degradê da
                // capa; grosso em duas, ocupa a reserva inteira. O
                // artista abaixo nunca se move com o peso.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = titleReservedHeight),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    if (titleField != null) {
                        // #155: o mesmo lugar e o mesmo estilo; só o desenho vira campo.
                        titleField(tituloDesenhado, textColor, Modifier.fillMaxWidth())
                    } else {
                        Text(
                            text = title,
                            style = tituloDesenhado,
                            color = textColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (editing != null) {
                                        Modifier.infoField(editing.onTitle)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                }
            }
}
}
Column(
    modifier = Modifier
        .fillMaxWidth()
        .offset(y = if (albumScale) ALBUM_TITLE_ARTIST_GAP else 8.dp)
        .padding(horizontal = ABOUT_GUTTER),
) {
Spacer(Modifier.height(0.dp))

Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = if (artistEditor != null) {
                        Alignment.Top
                    } else {
                        Alignment.CenterVertically
                    },
                ) {
                    val matchingPhotoArtist = artist?.let { selectedArtist ->
                        // O principal da faixa, não a linha inteira: com feat
                        // na abertura, a linha é "A, B" e a escolha é só "A".
                        val lead = creditedArtistsOf(selectedArtist)
                            .firstOrNull()?.name ?: selectedArtist.artist
                        artistChoices
                            .filter { it.name == lead }
                            .singleOrNull()
                    }
                    val photoArtistId = matchingPhotoArtist?.browseId
                        ?.takeIf { it.isNotBlank() }
                        ?: artist
                            ?.takeIf {
                                matchingPhotoArtist != null &&
                                    artistChoices.count {
                                        it.name == matchingPhotoArtist.name
                                    } == 1
                            }
                            ?.artistId
                            ?.takeIf { it.isNotBlank() }
                    val photoArtistName = matchingPhotoArtist?.name
                    val photoOnClick: (() -> Unit)? =
                        if (
                            photoArtistId != null &&
                            photoArtistName != null &&
                            artistClick != null
                        ) {
                            { artistClick(photoArtistId, photoArtistName) }
                        } else {
                            null
                        }

                    // O lugar da foto existe desde o primeiro quadro: um
                    // círculo no tom da página com a inicial do artista, e a
                    // foto dissolve por cima quando chega. Antes o círculo
                    // expandia ao chegar e empurrava o nome — a página
                    // nascia sem foto e se remontava em estágios. Sem foto
                    // (ou com erro), a inicial fica: é o retrato de reserva,
                    // não um buraco.
                    val hidePhotoForEditing = artistEditor != null && artistEditing
                    AnimatedVisibility(
                        visible = singleArtistPhoto &&
                            artistPhotoNames.isNotEmpty() &&
                            !hidePhotoForEditing,
                        enter = if (reduceMotion) {
                            fadeIn(tween(0))
                        } else {
                            expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = 300f),
                                expandFrom = Alignment.Start,
                            ) + fadeIn(tween(150))
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(0))
                        } else {
                            shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = 300f),
                                shrinkTowards = Alignment.Start,
                            ) + fadeOut(tween(120))
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(secondaryTextColor.copy(alpha = 0.18f))
                                    .let { base ->
                                        if (photoOnClick != null) {
                                            base.clickable(onClick = photoOnClick)
                                        } else {
                                            base
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = artistPhotoNames.firstOrNull()
                                        ?.trim()
                                        ?.firstOrNull()
                                        ?.uppercase()
                                        .orEmpty(),
                                    color = textColor.copy(alpha = 0.65f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val photoUrl = artistPhotoUrl
                                    ?.takeIf { it !in artistPhotoErrors }
                                if (photoUrl != null) {
                                    var photoLoaded by remember(photoUrl) {
                                        mutableStateOf(false)
                                    }
                                    val photoAlpha by animateFloatAsState(
                                        targetValue = if (photoLoaded) 1f else 0f,
                                        animationSpec = tween(
                                            if (reduceMotion) 0 else 180,
                                        ),
                                        label = "artistPhotoFade",
                                    )
                                    AsyncImage(
                                        model = AppleArtistPhotos.portraitUrl(photoUrl),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        onState = { state ->
                                            when (state) {
                                                is AsyncImagePainter.State.Success ->
                                                    photoLoaded = true
                                                is AsyncImagePainter.State.Error ->
                                                    artistPhotoErrors =
                                                        artistPhotoErrors + photoUrl
                                                else -> Unit
                                            }
                                        },
                                        modifier = Modifier
                                            .matchParentSize()
                                            .graphicsLayer { alpha = photoAlpha },
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                    // #228: 2+ artistas: agrupamento compacto no lugar do
                    // avatar único, com o lugar de cada círculo reservado
                    // desde o primeiro quadro (inicial até a foto chegar).
                    val clusterPhotos = if (singleArtistPhoto) {
                        emptyList()
                    } else {
                        artistPhotoNames.map { name ->
                            ArtistClusterPhoto(
                                name = name,
                                url = shownPhotoUrls[name]
                                    ?.takeIf { it !in artistPhotoErrors },
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = clusterPhotos.isNotEmpty() && !hidePhotoForEditing,
                        enter = if (reduceMotion) {
                            fadeIn(tween(0))
                        } else {
                            expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = 300f),
                                expandFrom = Alignment.Start,
                                clip = false,
                            ) + fadeIn(tween(150))
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(0))
                        } else {
                            shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = 300f),
                                shrinkTowards = Alignment.Start,
                                clip = false,
                            ) + fadeOut(tween(120))
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtistPhotoCluster(
                                photos = clusterPhotos,
                                placeholderColor = secondaryTextColor.copy(alpha = 0.18f),
                                placeholderInk = textColor.copy(alpha = 0.65f),
                                onPhotoError = { url ->
                                    artistPhotoErrors = artistPhotoErrors + url
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                    }

                    val artistEditorBlock = artistEditor
                    if (artistEditorBlock != null) {
                        // #178: numa página que edita (a de informações), em
                        // repouso são os nomes na FlowRow e, com o editor aberto,
                        // as cápsulas (o primeiro artista também é uma cápsula, na
                        // mesma FlowRow, então a nova entra na mesma linha e só
                        // desce quando não cabe) mais a busca. Um entra com a mola
                        // e o fade do app enquanto o outro sai.
                        // Um slot só nomes<->editor: crossfade curto com o
                        // easing da casa e a altura na mola da casa, recortada
                        // durante a troca. Dois AnimatedVisibility empilhados
                        // somavam as alturas e o meta abaixo balançava.
                        AnimatedContent(
                            targetState = artistEditing,
                            transitionSpec = {
                                val easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
                                (fadeIn(
                                    tween(if (reduceMotion) 0 else 180, easing = easing),
                                ) togetherWith fadeOut(
                                    tween(if (reduceMotion) 0 else 160, easing = easing),
                                )).using(
                                    SizeTransform(clip = true) { _, _ ->
                                        if (reduceMotion) {
                                            tween(0)
                                        } else {
                                            spring(dampingRatio = 0.92f, stiffness = 300f)
                                        }
                                    },
                                )
                            },
                            modifier = Modifier.weight(1f),
                            label = "artist names editor",
                        ) { editingNow ->
                            if (editingNow) {
                                artistEditorBlock(Modifier.fillMaxWidth(), artistPhotoUrl)
                            } else {
                                ArtistNamesFlow(
                                    credit = credit,
                                    artistChoices = artistChoices,
                                    artist = artist,
                                    editing = editing,
                                    artistClick = artistClick,
                                    artistFontSize = artistFontSize,
                                    artistLineHeight = artistLineHeight,
                                    artistFontWeight = artistFontWeight,
                                    artistColor = artistColor,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        ArtistNamesFlow(
                            credit = credit,
                            artistChoices = artistChoices,
                            artist = artist,
                            editing = editing,
                            artistClick = artistClick,
                            artistFontSize = artistFontSize,
                            artistLineHeight = artistLineHeight,
                            artistFontWeight = artistFontWeight,
                            artistColor = artistColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(if (albumScale) ALBUM_ARTIST_META_GAP else 6.dp))

                AlbumMetaLine(
                    segments = metaSegments,
                    explicit = isExplicit,
                    textColor = textColor,
                    secondaryTextColor = secondaryTextColor,
                    onExplicit = editing?.onExplicit,
                    separatorColor = metaSeparatorColor,
                    animateLine = animateMetaLine,
                    explicitBadgeSurface = metaBadgeSurface,
                    style = if (albumScale) {
                        albumMetaLineStyle().copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        null
                    },
                )
            }
        }
    }
}

/** #228/#233: o círculo de cada foto do agrupamento tem o mesmo tamanho do
 *  avatar do artista único (24dp); só encostam um no outro (~40% de
 *  sobreposição), sem anel nem borda. */
private val ARTIST_CLUSTER_PHOTO = 24.dp
private val ARTIST_CLUSTER_STEP = 14.5.dp
private const val ARTIST_CLUSTER_MAX = 4

/** #228/#233: uma foto do agrupamento, sem toque. */
private data class ArtistClusterPhoto(
    val name: String,
    /** Null enquanto a foto não chegou (ou se ela falhou): fica a inicial. */
    val url: String?,
)

/**
 * #228/#233: as fotos dos artistas do álbum agrupadas no lugar do avatar único:
 * 2 encavaladas lado a lado (~40%), 3 em triângulo (1 em cima, 2 embaixo) e
 * 4 num bloco 2x2 apertado. Tudo cabe em 1,6x o diâmetro do avatar único
 * (38,5dp); a linha continua com 24dp de altura, então o cabeçalho não cresce
 * nem desce. O primeiro artista fica por cima; os círculos são limpos e o
 * agrupamento não responde ao toque.
 */
@Composable
private fun ArtistPhotoCluster(
    photos: List<ArtistClusterPhoto>,
    placeholderColor: Color,
    placeholderInk: Color,
    onPhotoError: (String) -> Unit = {},
) {
    // #278: com a lista vazia não desenha nada (era o crash ao abrir o
    // álbum quando uma foto falhava e a lista esvaziava na saída).
    if (photos.isEmpty()) return
    val reduceMotionCluster by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val shown = photos.take(ARTIST_CLUSTER_MAX)
    val count = shown.size
    val width = if (count == 1) ARTIST_CLUSTER_PHOTO else ARTIST_CLUSTER_PHOTO + ARTIST_CLUSTER_STEP
    val height = if (count >= 3) ARTIST_CLUSTER_PHOTO + ARTIST_CLUSTER_STEP else ARTIST_CLUSTER_PHOTO
    Box(
        modifier = Modifier.layout { measurable, constraints ->
            val clusterWidth = width.roundToPx()
            val clusterHeight = height.roundToPx()
            val rowHeight = ARTIST_CLUSTER_PHOTO.roundToPx()
            val placeable = measurable.measure(Constraints.fixed(clusterWidth, clusterHeight))
            layout(clusterWidth, rowHeight) {
                // 1,5dp acima do centro para os vãos de 10dp (título) e 7dp
                // (linha de informações) continuarem iguais dos dois lados.
                val shift = if (clusterHeight > rowHeight) {
                    (clusterHeight - rowHeight) / 2 + 1.5.dp.roundToPx()
                } else {
                    0
                }
                placeable.place(0, -shift)
            }
        },
    ) {
        // De trás para a frente: o primeiro artista fica por cima. Cada
        // círculo já nasce no lugar final, com a inicial no tom da página;
        // a foto dissolve por cima quando chega, sem a pilha se remontar.
        for (index in (count - 1) downTo 0) {
            val photo = shown[index]
            val (x, y) = when {
                count == 1 -> 0.dp to 0.dp
                count == 2 -> (if (index == 0) 0.dp else ARTIST_CLUSTER_STEP) to 0.dp
                count == 3 -> when (index) {
                    0 -> ARTIST_CLUSTER_STEP / 2 to 0.dp
                    1 -> 0.dp to ARTIST_CLUSTER_STEP
                    else -> ARTIST_CLUSTER_STEP to ARTIST_CLUSTER_STEP
                }
                else -> (if (index % 2 == 0) 0.dp else ARTIST_CLUSTER_STEP) to
                    (if (index >= 2) ARTIST_CLUSTER_STEP else 0.dp)
            }
            key(photo.name) {
                Box(
                    modifier = Modifier
                        .offset(x = x, y = y)
                        .size(ARTIST_CLUSTER_PHOTO)
                        .clip(CircleShape)
                        .background(placeholderColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = photo.name.trim().firstOrNull()?.uppercase().orEmpty(),
                        color = placeholderInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val photoUrl = photo.url
                    if (photoUrl != null) {
                        var photoLoaded by remember(photoUrl) { mutableStateOf(false) }
                        val photoAlpha by animateFloatAsState(
                            targetValue = if (photoLoaded) 1f else 0f,
                            animationSpec = tween(if (reduceMotionCluster) 0 else 180),
                            label = "artistClusterPhotoFade",
                        )
                        AsyncImage(
                            model = AppleArtistPhotos.portraitUrl(photoUrl),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onState = { state ->
                                when (state) {
                                    is AsyncImagePainter.State.Success -> photoLoaded = true
                                    is AsyncImagePainter.State.Error -> onPhotoError(photoUrl)
                                    else -> Unit
                                }
                            },
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = photoAlpha },
                        )
                    }
                }
            }
        }
    }
}
/**
 * #178: os nomes dos artistas em repouso ("A, B") numa FlowRow que quebra só
 * quando não cabe; com o crédito vazio, cai no texto do crédito. Serve à página
 * do álbum, à página de informações em repouso e ao fundo do editor do artista.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistNamesFlow(
    credit: String,
    artistChoices: List<ArtistRef>,
    artist: Song?,
    editing: AlbumHeaderEditing?,
    artistClick: ((String, String) -> Unit)?,
    artistFontSize: TextUnit,
    artistLineHeight: TextUnit,
    artistFontWeight: FontWeight,
    artistColor: Color,
    modifier: Modifier = Modifier,
) {
    if (artistChoices.isEmpty()) {
        Text(
            text = credit,
            fontSize = artistFontSize,
            lineHeight = artistLineHeight,
            fontWeight = artistFontWeight,
            color = artistColor,
            modifier = modifier.then(
                if (editing != null) {
                    Modifier
                        .infoField(editing.onArtist)
                        .infoFieldMark(artistColor)
                } else {
                    Modifier
                },
            ),
        )
        return
    }
    FlowRow(modifier = modifier) {
        artistChoices.forEachIndexed { index, choice ->
            val matchingLeadId = artist?.takeIf { selectedArtist ->
                (creditedArtistsOf(selectedArtist).firstOrNull()?.name
                    ?: selectedArtist.artist) == choice.name &&
                    artistChoices.count {
                        it.name == choice.name
                    } == 1
            }?.artistId?.takeIf { it.isNotBlank() }
            val browseId = choice.browseId
                ?.takeIf { it.isNotBlank() }
                ?: matchingLeadId

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = choice.name,
                    fontSize = artistFontSize,
                    lineHeight = artistLineHeight,
                    fontWeight = artistFontWeight,
                    color = artistColor,
                    modifier = when {
                        editing != null ->
                            Modifier
                                .infoField(editing.onArtist)
                                .infoFieldMark(artistColor)
                        browseId != null && artistClick != null ->
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    artistClick(browseId, choice.name)
                                }
                        else -> Modifier
                    },
                )

                if (index < artistChoices.lastIndex) {
                    Text(
                        text = ", ",
                        fontSize = artistFontSize,
                        lineHeight = artistLineHeight,
                        fontWeight = artistFontWeight,
                        color = artistColor,
                    )
                }
            }
        }
    }
}

/**
 * An album or playlist, laid out as Apple Music does: the sleeve framed in the
 * middle of the page, the title, credit and meta under it, then Shuffle, a
 * labelled Play pill and Add to Library across one row.
 *
 * One flat page colour behind all of it — the sleeve is a picture *on* the
 * page, not the page's top edge, so there is nothing to blend into and no
 * layer drawn behind the list. Search, sort and the overflow menu are the top
 * bar's, not this header's.
 */
@Composable
private fun ReleaseHeader(
    page: DetailPage,
    palette: ArtworkPalette,
    sleeveSize: Dp,
    /**
     * Runs the sleeve the page's width off the top of the screen, dissolving
     * into the page colour like the player's banner, in place of the framed
     * one. Everything under it is unchanged.
     */
    fullBleed: Boolean,
    /** #210: em tela cheia a capa animada 3:4 está no lugar da quadrada. */
    portraitCover: Boolean = false,
    /**
     * #261: a capa animada 3:4 está entrando com a chave de tela cheia
     * desligada; o cabeçalho cresce da capa pequena (66%) à sangrada (100%)
     * pela mesma mola. Padrão false mantém tudo como está.
     */
    portraitBleedFromSmall: Boolean = false,
    /** Dois toques na capa alternam 3:4 <-> 1:1; null sem o gesto. */
    onCoverDoubleTap: (() -> Unit)? = null,
    canvas: CanvasArtwork?,
    songs: List<Song>,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onArtistClick: ((String, String) -> Unit)?,
    onToggleLibrary: (() -> Unit)?,
    onDownloadAlbum: (() -> Unit)?,
    onCancelAlbumDownload: (() -> Unit)?,
    albumDownloadInProgress: Boolean,
    albumDownloadProgress: Float?,
    albumDownloaded: Boolean,
    albumDownloadFailed: Boolean = false,
    onRemoveAlbumDownload: (() -> Unit)? = null,
    onRetryAlbumDownload: (() -> Unit)? = null,
    /** The Cached songs folder's: saves every track on it to Downloads. Null hides it. */
    onDownloadAll: (() -> Unit)? = null,
    isShuffleActive: Boolean = false,
) {
        // #151/#247: genero do album; o registro do download guarda os mesmos
        // campos e e a reserva sem rede.
        val mbUpdates by MusicBrainzCredits.updates.collectAsStateWithLifecycle()
        val offlineVersion by OfflineAlbums.updates.collectAsStateWithLifecycle()
        val offlineRecord = remember(page.browseId, offlineVersion) {
            OfflineAlbums.recordFor(page.browseId)
        }
        val recordedTitle = if (page.type == BrowseType.ALBUM) {
            offlineRecord?.title?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val recordedArtist = if (page.type == BrowseType.ALBUM) {
            offlineRecord?.artist?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val genreAlbumTitle = if (page.type == BrowseType.ALBUM) {
            page.catalogueAlbumTitle().ifBlank { recordedTitle.orEmpty() }
        } else {
            ""
        }
        val genreAlbumArtist = page.catalogueAlbumArtist().takeIf { it.isNotBlank() }
            ?: recordedArtist
            ?: page.originals?.subtitle?.takeIf { it.isNotBlank() }
            ?: page.subtitle
        // #275: mesma leitura dupla do rodape: catalogo primeiro, a identidade
        // editada como reserva (sem gravar nada nela).
        val altGenreArtist = page.subtitle.ifBlank { genreAlbumArtist }
        val albumGenre = remember(mbUpdates, genreAlbumTitle, genreAlbumArtist, page.title, altGenreArtist) {
            if (genreAlbumTitle.isBlank()) {
                null
            } else {
                MusicBrainzCredits.albumGenre(genreAlbumTitle, genreAlbumArtist)
                    ?: if (page.title.isNotBlank() && page.title != genreAlbumTitle) {
                        MusicBrainzCredits.albumGenre(page.title, altGenreArtist)
                    } else {
                        null
                    }
            }
        }
        // #251: a identidade que a tela exibe muda quando a página carrega
        // (originals chegam) ou quando um metadado é editado, e o pedido feito
        // ao abrir usou a do card. Sem este pedido para a chave certa, o gênero
        // (e o ano/selo do rodapé) apareciam com a primeira chave e sumiam ao
        // trocar para a segunda. Pedir a exata faz a informação voltar e ficar.
        LaunchedEffect(page.browseId, genreAlbumTitle, genreAlbumArtist, offlineRecord?.metadataDone) {
            // Gênero/selo/data já guardados no pacote (ou sem rede): o
            // prefetch era rebusca residual a cada abertura do baixado.
            val stored = offlineRecord?.let {
                it.metadataDone && (it.genre.isNotBlank() || it.metadataJson.isNotBlank())
            } == true
            if (page.type == BrowseType.ALBUM && genreAlbumTitle.isNotBlank() &&
                !stored && !AudioCache.isOffline()
            ) {
                MusicBrainzCredits.prefetchAlbum(genreAlbumTitle, genreAlbumArtist)
            }
        }
        val (credit, meta) = page.headerLines(
            songs.size,
            songs.playtime(),
            showTrackCount = page.type != BrowseType.ALBUM,
            genre = albumGenreName(
                offlineRecord?.genre?.takeIf { it.isNotBlank() } ?: albumGenre,
            ),
            storedYear = offlineRecord?.year?.takeIf { it.isNotBlank() }
                ?: offlineRecord?.date?.take(4),
        )
    // Every row on a release carries the same credit — see [pageCredit] — so
    // the first one speaks for the whole page, the same source the rows'
    // own long-press "Open artist" already reads from.
    val artist = songs.firstOrNull()
    val configuration = LocalConfiguration.current
    val language = (
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.locales[0].language
        } else {
            configuration.locale.language
        }
    ).lowercase(Locale.ROOT)
    val descriptionKey = "${page.browseId}|$language"
    val descriptionOffline = remember(page.browseId) { AudioCache.isOffline() }
    var albumDescription by remember(descriptionKey) {
        mutableStateOf(AlbumDescriptionRepository.cached(descriptionKey))
    }
    // A descrição já assentou? Enquanto a busca não responde, o bloco dela
    // reserva o espaço final (duas linhas) e os vãos são os de álbum COM
    // descrição: quando o texto chega, nada empurra a tracklist; se não há
    // descrição, o espaço recolhe uma vez, ao assentar.
    var descriptionSettled by remember(descriptionKey) {
        mutableStateOf(
            albumDescription != null ||
                // A descrição do registro não guarda o idioma dela: com
                // rede, ela não assenta a página como se fosse a atual —
                // a busca pelo idioma de agora roda e só então ela volta
                // como reserva. Sem rede, é o que há e assenta na hora.
                (descriptionOffline && offlineRecord?.description?.isNotBlank() == true) ||
                (descriptionOffline && offlineRecord?.descriptionDone == true) ||
                !page.description.isNullOrBlank() ||
                MetadataOverrides.albumEdit(page.browseId)?.description != null ||
                page.type != BrowseType.ALBUM ||
                page.browseId.startsWith("local:"),
        )
    }
    val originalSongs = (page.songs as? UiState.Success)?.data.orEmpty()
    val lookupArtist = credit.ifBlank {
        albumArtistsOf(originalSongs).firstOrNull()?.name.orEmpty()
    }

    LaunchedEffect(descriptionKey, page.title, lookupArtist) {
        // Sem rede não há busca: assenta com o guardado (ou com a
        // ausência dele) em vez de esperar o teto de 8s por nada.
        if (descriptionOffline) {
            descriptionSettled = true
            return@LaunchedEffect
        }
        if (
            page.type == BrowseType.ALBUM &&
            !page.browseId.startsWith("local:") &&
            albumDescription == null &&
            // Sem artista ainda não há busca que valha: assentar aqui
            // recolheria a reserva e o texto chegaria empurrando depois.
            lookupArtist.isNotBlank()
        ) {
            // Teto de espera: rede travada não pode segurar a reserva
            // para sempre; no estouro, assenta como indisponível.
            when (
                val result = withTimeoutOrNull(8_000L) {
                    AlbumDescriptionRepository.resolve(
                        key = descriptionKey,
                        album = page.title,
                        artist = lookupArtist,
                        tracks = emptyList(),
                        language = language,
                    )
                } ?: AlbumDescriptionLookup.Unavailable
            ) {
                is AlbumDescriptionLookup.Found -> {
                    albumDescription = result.description
                    descriptionSettled = true
                    OfflineAlbums.rememberDescription(
                        page.browseId,
                        result.description.text,
                        result.description.source,
                    )
                }
                AlbumDescriptionLookup.Missing -> {
                    albumDescription = null
                    descriptionSettled = true
                }
                // Não limpar a descrição existente se a rede ou o formato
                // falhar; o espaço reservado recolhe do mesmo jeito.
                AlbumDescriptionLookup.Unavailable -> descriptionSettled = true
            }
        }
    }
    // Faixas assentadas sem artista para buscar: a reserva recolhe em vez
    // de ficar eterna esperando um crédito que não vem.
    LaunchedEffect(page.songs, lookupArtist) {
        val songsSettled = page.songs is UiState.Error ||
            (page.songs as? UiState.Success)?.data.isNullOrEmpty()
        if (songsSettled && lookupArtist.isBlank()) descriptionSettled = true
    }
    val headerCover = offlineAlbumCover(page)
    var artFailed by remember(headerCover) { mutableStateOf(false) }
    // A placeholder is a sleeve or it is nothing, as on the player: blown out
    // to the page's width it would only tint the top of the screen.
    val bleed = fullBleed && headerCover != null && !artFailed

    // A descrição editada na página de informações vence as duas fontes.
    val visibleDescription = MetadataOverrides.albumEdit(page.browseId)?.description
        ?: albumDescription?.let { description ->
        val body = description.text.trimEnd()
        if (description.source == "Wikipedia") {
            "$body\n\nFonte: Wikipedia"
        } else {
            body
        }
    } ?: offlineRecord?.takeIf { descriptionOffline || descriptionSettled }?.let { record ->
        // Só depois de a busca pelo idioma atual assentar (ou sem rede):
        // antes disso, o texto guardado podia ser de outro idioma se
        // apresentando como o de agora.
        record.description.takeIf { it.isNotBlank() }?.let { text ->
        // A descrição guardada no download (Wikipedia/YouTube), com a fonte.
        if (record.descriptionSource == "Wikipedia" &&
            !text.contains("Fonte: Wikipedia")
        ) {
            "${text.trimEnd()}\n\nFonte: Wikipedia"
        } else {
            text
        }
        }
    } ?: if (page.type == BrowseType.ALBUM) {
        page.description?.withWikipediaSourceOnly()
    } else {
        page.description
    }
    // #256: só o álbum sem descrição muda os vãos; com descrição fica como
    // no #241. Enquanto a busca não assenta, vale o desenho COM descrição.
    val albumWithoutDescription =
        page.type == BrowseType.ALBUM &&
            descriptionSettled &&
            visibleDescription.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Clear of the floating bar, which only a full-bleed sleeve runs under.
            .padding(
                top = if (page.type == BrowseType.ALBUM || bleed) 0.dp else topBarContentPadding(),
                bottom = if (page.type == BrowseType.ALBUM) 0.dp else 18.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (page.type == BrowseType.ALBUM) {
            AlbumHeaderBlock(
                page = page,
                credit = credit,
                artist = artist,
                // Sem artistas da página, quem sustenta o álbum é o consenso
                // da tracklist (albumArtistsOf): o crédito da primeira faixa
                // traz o feat dela junto e ele não é coautor do álbum.
                artistChoices = page.artists.ifEmpty { albumArtistsOf(songs) },
                metaSegments = albumMetaSegments(meta),
                // O campo do álbum, quando ele mexeu, vence o que as faixas dizem.
                isExplicit = MetadataOverrides.albumEdit(page.browseId)?.explicit
                    ?: songs.any { it.isExplicit == true },
                // O corte do título salvo no editor: sem ler o salvo aqui, a
                // escolha só existia no disco e a página desenhava sempre o
                // padrão, mesmo depois do Pronto e ao reabrir o álbum.
                titleFontKey = MetadataOverrides.albumEdit(page.browseId)?.fontFamily,
                titleFontWeight = MetadataOverrides.albumEdit(page.browseId)?.fontWeight,
                titleFontScale = MetadataOverrides.albumEdit(page.browseId)
                    ?.fontScale ?: 100,
                textColor = palette.onBackground,
                secondaryTextColor = palette.onBackgroundDetail,
                artistColor = palette.onBackground,
                onArtistClick = onArtistClick,
                albumScale = true,
                animateMetaLine = true,
                metaBadgeSurface = albumExplicitBadgeSurface(palette),
                fullBleed = bleed,
                portraitCover = portraitCover,
                // A guarda da capa sangrada vale para os dois: sem foto (ou com
                // a foto falhada) o alvo da mola continua 0, como o [bleed] acima.
                portraitBleedFromSmall = portraitBleedFromSmall && bleed,
                onCoverDoubleTap = onCoverDoubleTap,
            )
} else {
        if (bleed) {
            Box(
                Modifier
                    .fillMaxWidth()
                    // Laid out shorter than it draws, so the title rides up into
                    // the dissolve rather than starting under a band of page
                    // colour where the sleeve has already gone.
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val height = (placeable.height - FULL_BLEED_TITLE_OVERLAP.roundToPx()).coerceAtLeast(0)
                        layout(placeable.width, height) { placeable.place(0, 0) }
                    }
                    .aspectRatio(1f),
            ) {
                var canvasCover by remember(canvas) { mutableStateOf(0f) }
                AsyncImage(
                    model = headerCover.artworkAt(HEADER_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onState = { artFailed = it is AsyncImagePainter.State.Error },
                    modifier = Modifier
                        .matchParentSize()
                        // The mask below erases part of what this layer drew,
                        // which it can only do in a buffer of its own.
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            // Hand off to the clip so its dissolve reveals the
                            // page colour, not the still sleeve underneath.
                            alpha = 1f - canvasCover
                        }
                        .drawWithContent {
                            drawContent()
                            // The player banner's dissolve, along smootherstep so
                            // neither end of it shows as a line.
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = Array(FADE_CURVE_STOPS + 1) { i ->
                                        val t = i / FADE_CURVE_STOPS.toFloat()
                                        t to Color.Black.copy(alpha = 1f - smootherStep(t))
                                    },
                                    startY = size.height * (1f - FULL_BLEED_FADE_FRACTION),
                                    endY = size.height,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        .background(palette.elevated),
                )
                // Beside the still rather than inside its layer: a clip's
                // TextureView takes no Compose mask, so it dissolves itself.
                canvas?.let { clip ->
                    CanvasArtworkPlayer(
                        canvas = clip,
                        isPlaying = true,
                        bottomFade = FULL_BLEED_FADE_FRACTION,
                        onCoverChanged = { canvasCover = it },
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
        } else Box(
            Modifier
                .size(sleeveSize)
                .shadow(
                    elevation = SLEEVE_SHADOW,
                    shape = SLEEVE_SHAPE,
                    clip = false,
                    ambientColor = SLEEVE_SHADOW_AMBIENT,
                    spotColor = SLEEVE_SHADOW_SPOT,
                )
                .background(palette.elevated)
                .thumbnailBorder(SLEEVE_SHAPE),
        ) {
            // A cover that isn't there, or wouldn't load — a device folder, a
            // playlist with nothing on it yet, files with no picture — gets a
            // placeholder sleeve rather than an empty square. Not shown while a
            // real one is still on its way, so a loading cover doesn't flash
            // a glyph first.
            if (headerCover == null || artFailed) {
                CoverPlaceholder(
                    icon = page.placeholderIcon(),
                    base = palette.elevated,
                    tint = palette.onBackgroundVariant,
                    modifier = Modifier.matchParentSize(),
                )
            }
            // Instant underlay from the tapped card's copy, as on the album sleeve.
            headerCover.artworkAt(CARD_ART_PX)
                ?.takeIf { it != headerCover.artworkAt(HEADER_ART_PX) }
                ?.let { instant ->
                    AsyncImage(
                        model = instant,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            AsyncImage(
                model = headerCover.artworkAt(HEADER_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = { artFailed = it is AsyncImagePainter.State.Error },
                modifier = Modifier.matchParentSize(),
            )
            // Animated cover art, inside the same frame. Always running:
            // unlike the player's sleeve there is no transport here to follow,
            // and the page is only up while it's being read.
            canvas?.let { clip ->
                CanvasArtworkPlayer(
                    canvas = clip,
                    isPlaying = true,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = HEADER_GUTTER),
        )
        if (credit.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = credit,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 19.sp,
                ),
                color = palette.onBackgroundVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = HEADER_GUTTER)
                    .let { m ->
                        val id = artist?.artistId
                        if (id == null || onArtistClick == null) {
                            m
                        } else {
                            m.clip(RoundedCornerShape(6.dp))
                                .clickable { onArtistClick(id, artist.artist) }
                        }
                    },
            )
        }
        }
        if (page.type != BrowseType.ALBUM && meta.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = palette.onBackgroundVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = HEADER_GUTTER),
            )
        }

        // Enquanto a tracklist não chega, o lugar da fileira de ações é do
        // esqueleto: dentro do cabeçalho, antes da descrição, para a divisória
        // cair depois dele - o mesmo desenho da página já carregada.
        val albumActionsLoading = page.type == BrowseType.ALBUM &&
            !page.browseId.startsWith("local:") &&
            page.songs is UiState.Loading
        if (songs.isNotEmpty() || albumActionsLoading) {
            // Only where YouTube said the release can be saved and the caller
            // is willing to take the write — see [onToggleLibrary].
            val library = page.library?.takeIf { onToggleLibrary != null }
            Spacer(
                Modifier.height(
                    when {
                        albumWithoutDescription -> ALBUM_NO_DESCRIPTION_META_ACTIONS_GAP
                        page.type == BrowseType.ALBUM -> ALBUM_META_ACTIONS_DESCRIPTION_GAP
                        else -> 18.dp
                    },
                ),
            )
            // A fileira do álbum, na função que a página de informações também
            // chama. As outras páginas seguem com a fileira de sempre.
            if (albumActionsLoading) {
                Box(Modifier.graphicsLayer { alpha = 0.4f }) {
                    AlbumDetailActionsSkeleton()
                }
            } else if (page.type == BrowseType.ALBUM && !page.browseId.startsWith("local:")) {
                AlbumActionRow(
                    palette = palette,
                    title = page.title,
                    resetKey = page.browseId,
                    savedToLibrary = library?.saved == true,
                    libraryEnabled = library != null,
                    downloadState = when {
                        albumDownloadInProgress -> DOWNLOAD_STATE_PROGRESS
                        // O baixado responde antes do carregando: o registro
                        // local já sabe o que a lista ainda vai confirmar.
                        albumDownloaded -> DOWNLOAD_STATE_DOWNLOADED
                        albumDownloadFailed -> DOWNLOAD_STATE_ERROR
                        // Sem lista e sem registro local o estado é
                        // desconhecido: glifo vazio até saber.
                        page.songs is UiState.Loading -> DOWNLOAD_STATE_LOADING
                        else -> DOWNLOAD_STATE_DOWNLOAD
                    },
                    downloadProgress = albumDownloadProgress,
                    shuffleActive = isShuffleActive,
                    isPlaying = isPlaying,
                    onToggleLibrary = onToggleLibrary,
                    onDownload = onDownloadAlbum,
                    onRetryDownload = onRetryAlbumDownload,
                    onCancelDownload = onCancelAlbumDownload,
                    onRemoveDownload = onRemoveAlbumDownload,
                    onShuffle = onShuffle,
                    onPlay = onPlay,
                    animateDownloadExit = true,
                )
            } else Row(
                modifier = Modifier
                    .then(
                        if (
                            page.type == BrowseType.ALBUM &&
                            !page.browseId.startsWith("local:")
                        ) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .widthIn(max = RELEASE_ACTIONS_MAX_WIDTH)
                                .fillMaxWidth()
                        }
                    )
                    .padding(
                        horizontal = if (
                            page.type == BrowseType.ALBUM &&
                            !page.browseId.startsWith("local:")
                        ) ABOUT_GUTTER else HEADER_GUTTER
                    ),
                horizontalArrangement = if (
                    page.type == BrowseType.ALBUM &&
                    !page.browseId.startsWith("local:")
                ) {
                    Arrangement.Start
                } else {
                    Arrangement.spacedBy(RELEASE_ACTION_GAP)
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
    if (page.browseId.startsWith("local:")) {
        val localAlbumAccent = palette.accent.takeIf { page.type == BrowseType.ALBUM }
        val localAlbumOnAccent = palette.onAccent.takeIf { page.type == BrowseType.ALBUM }
        val localAlbumPlayFill = palette.onBackground.takeIf { page.type == BrowseType.ALBUM }
        val localAlbumPlayContent = localAlbumPlayFill?.let { fill ->
            if (fill == Color.Black) Color.White else Color.Black
        }
        ActionPill(
            icon = BitChordIcons. Play,
            label = stringResource(R.string.play),
            onClick = onPlay,
            filled = true,
            size = RELEASE_SIDE_BUTTON,
            modifier = Modifier.weight(1f),
            actionContainerColor = localAlbumPlayFill,
            actionContentColor = localAlbumPlayContent,
        )
        ActionPill(
            icon = BitChordIcons. Shuffle,
            label = stringResource(R.string.shuffle),
            onClick = onShuffle,
            filled = false,
            size = RELEASE_SIDE_BUTTON,
            modifier = Modifier.weight(1f),
            actionContainerColor = localAlbumAccent?.copy(alpha = 0.16f),
            actionContentColor = if (page.type == BrowseType.ALBUM) palette.onBackground else localAlbumAccent,
        )
        onDownloadAll?.let {
            CircleIconButton(
                icon = Icons. Rounded. Download,
                contentDescription = stringResource(R.string.download_all),
                onClick = it,
                size = RELEASE_SIDE_BUTTON,
                containerColor = localAlbumAccent?.copy(alpha = 0.16f),
                contentColor = if (page.type == BrowseType.ALBUM) palette.onBackground else localAlbumAccent,
            )
        }
        return@Row
    }
    CircleIconButton(
        icon = BitChordIcons. Shuffle,
        contentDescription = stringResource(R.string.shuffle),
        onClick = onShuffle,
        haptic = Haptic. Resume,
        size = RELEASE_SIDE_BUTTON,
    )
    if (page.type == BrowseType.ALBUM) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment. Center,
        ) {
            PlayCircle(
                onClick = onPlay,
                size = 70.dp,
                iconScale = ARTIST_PLAY_ICON_SCALE,
                containerColor = Color. White,
            )
        }
    } else {
        ActionPill(
            icon = BitChordIcons. Play,
            label = stringResource(R.string.play),
            onClick = onPlay,
            filled = true,
            size = RELEASE_SIDE_BUTTON,
            modifier = Modifier.weight(1f),
        )
    }
    if (library != null) {
        CircleIconButton(
            icon = if (library.saved) BitChordIcons. Check else BitChordIcons. Plus,
            contentDescription = if (library.saved) {
                stringResource(R.string.remove_from_library)
            } else {
                stringResource(R.string.add_to_library)
            },
            onClick = { onToggleLibrary?.invoke() },
            haptic = if (library.saved) Haptic. ToggleOff else Haptic. ToggleOn,
            size = RELEASE_SIDE_BUTTON,
        )
    } else {
        CircleIconButton(
            icon = BitChordIcons. Plus,
            contentDescription = stringResource(R.string.add_to_library),
            onClick = {},
            size = RELEASE_SIDE_BUTTON,
            enabled = false,
        )
    }
}

        }
            if (page.type == BrowseType.ALBUM) {
                AlbumDescriptionBlock(
                    text = visibleDescription,
                    reserveSpace = !descriptionSettled,
                    palette = albumDividerPalette(palette),
                    actionsGap = if (albumWithoutDescription) {
                        ALBUM_NO_DESCRIPTION_ACTIONS_GAP
                    } else {
                        ALBUM_ACTIONS_DESCRIPTION_GAP
                    },
                    descriptionTopPadding = 0.dp,
                    descriptionColor = palette.onBackgroundDetail,
                )
            }
    }
}

/**
 * The filter box, shown under the header while the top bar's search button is on.
 *
 * Live rather than submit-on-enter, and for the same reason the Local Music
 * one is (see `LocalSearchField`): the list it narrows is already in memory, so
 * there is nothing for a submit action to wait for.
 *
 * Glass rather than a filled field — it is one of the header's controls that
 * happens to be typed into, and it sits close enough to the circles that a
 * Material text field beside them would read as a different app's furniture.
 */
@Composable
private fun DetailSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    autoFocus: Boolean,
    onFocused: () -> Unit,
    palette: ArtworkPalette,
    type: BrowseType,
) {
    // Opened by a tap on a button, which is as clear a statement of intent as
    // the keyboard is going to get — so it comes up with the field rather than
    // making the tap land twice. Once only: see [autoFocus]'s owner.
    val focus = remember { FocusRequester() }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focus.requestFocus()
            onFocused()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HEADER_GUTTER)
            .padding(bottom = 10.dp)
            .height(46.dp)
            .clip(PILL_SHAPE)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), PILL_SHAPE)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = BitChordIcons.Search,
            contentDescription = null,
            tint = palette.onBackgroundVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_this_list),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.onBackgroundVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.onBackground),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                // Clearing and closing are the same gesture: an empty filter
                // showing an unfiltered list is a row of furniture with nothing
                // left to do.
                .clickable { if (query.isEmpty()) onClose() else onQueryChange("") },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(
                    if (query.isEmpty()) R.string.close_search else R.string.clear_search,
                ),
                tint = palette.onBackgroundVariant,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/**
 * O disco que a página desenha para esta faixa: o editado nas tags vence,
 * depois o automático do iTunes ([AlbumDiscs]), depois o que a linha
 * carrega (tag do arquivo local), depois o registro da linha local — e sem
 * nada disso, disco 1, que é onde toda faixa de catálogo mora até alguém
 * dizer o contrário.
 */
internal fun Song.effectiveDisc(albumId: String? = null): Int =
    (MetadataOverrides.discFor(videoId) ?: AlbumDiscs.discFor(videoId, albumId)
        ?: albumId?.let { OfflineAlbums.recordFor(it)?.discs?.get(videoId) }
        ?: discNumber ?: LocalTrackRows.row(videoId)?.disc ?: 1).coerceAtLeast(1)

/**
 * Vários discos de verdade: algum disco além do primeiro, ou discos
 * distintos na mesma lista. Álbum de um disco só — inclusive o que diz
 * "disco 1" em toda faixa — não ganha seção nenhuma.
 */
internal fun List<Song>.isMultiDisc(albumId: String? = null): Boolean {
    val discs = map { it.effectiveDisc(albumId) }
    return discs.any { it > 1 } || discs.distinct().size > 1
}

/**
 * O número que cada linha mostra dentro do disco dela, na ordem desta
 * lista: o explícito de [explicit] quando existe, senão o contador do
 * disco — que conta toda faixa da seção, numerada ou não, e reinicia no
 * disco seguinte.
 */
internal fun List<Song>.discDisplayNumbers(
    explicit: Map<String, Int?>,
    albumId: String? = null,
): Map<String, Int> {
    val counters = mutableMapOf<Int, Int>()
    return associate { song ->
        val disc = song.effectiveDisc(albumId)
        val count = (counters[disc] ?: 0) + 1
        counters[disc] = count
        song.videoId to (explicit[song.videoId] ?: count)
    }
}

internal fun List<Song>.sortedForDetail(sort: SongSort): List<Song> = when (sort) {
    SongSort.DEFAULT -> this
    // Untagged rows go after the tagged ones, in the order they already had,
    // rather than interleaving at the head; a page with no tags at all is
    // left exactly as it came.
    SongSort.TRACK_NUMBER -> if (none { it.trackNumber != null }) {
        this
    } else {
        withIndex()
            .sortedWith(
                compareBy<IndexedValue<Song>> { (_, song) -> song.trackNumber ?: Int.MAX_VALUE }
                    .thenBy { (position, _) -> position },
            )
            .map { it.value }
    }
    SongSort.TITLE_ASC -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    SongSort.TITLE_DESC -> sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
    // A catalogue row carries no added date, so its place in the running
    // order stands in for one: a playlist is appended to as songs are added,
    // and reversed that puts the most recent addition on top. Rows that do
    // carry a MediaStore timestamp — device tracks, downloads — are dated
    // properly, with the position order left to break the ties.
    SongSort.DATE_ADDED_ASC -> withIndex()
        .sortedWith(
            compareBy<IndexedValue<Song>> { (_, song) ->
                song.localDateAddedSeconds ?: Long.MAX_VALUE
            }.thenBy { (position, _) -> position },
        )
        .map { it.value }
    SongSort.DATE_ADDED_DESC -> withIndex()
        .sortedWith(
            compareByDescending<IndexedValue<Song>> { (_, song) ->
                song.localDateAddedSeconds ?: Long.MIN_VALUE
            }.thenByDescending { (position, _) -> position },
        )
        .map { it.value }
}

/**
 * The rows a typed query leaves standing, each still carrying its place in the
 * full list — see the track numbers on an album, which are the release's own
 * and not positions in whatever the filter left.
 */
internal fun List<Song>.matching(query: String): List<IndexedValue<Song>> {
    val all = withIndex().toList()
    if (query.isBlank()) return all
    return all.filter { (_, song) -> song.matchesSearch(query) }
}

/**
 * An artist: their name across the foot of the photo [PageBackground] is
 * drawing behind this.
 *
 * The photograph itself is not here — it is pinned behind the list while this
 * scrolls over it. What this item holds in its place is a spacer of exactly
 * the picture's height, which is what keeps the two in step: the list
 * reserves the room, the background fills it.
 */
@Composable
private fun ArtistHeader(
    page: DetailPage,
    palette: ArtworkPalette,
    artHeight: Dp,
    appleArt: AppleArtistArt?,
    signature: ArtistSignature?,
) {
    Box(Modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().height(artHeight + HEADER_DROP - ARTIST_HEADER_LIFT))
        val logoUrl = appleArt?.logoUrl
        // Secondary provider: drawn only when Apple has no title logo.
        val signatureUrl = signature?.imageUrl.takeIf { logoUrl == null }
        val imageUrl = logoUrl ?: signatureUrl
        // Signature vectors are dark ink on transparency — over a dark artist
        // photo they vanish, so they are tinted white like the web UI's
        // inverted plate. Scanned photos (jpeg/png) keep their own pixels:
        // tinting an opaque light scan would flatten it into a white blob.
        val tint = if (logoUrl == null && signature?.format == "svg") {
            ColorFilter.tint(Color.White)
        } else {
            null
        }
        // Whether the logo has actually been drawn. Until it has — a first fetch
        // of an Apple logo is a few hundred KB the CDN may still be resizing — the
        // name stands in for it, so the header is never left with nothing in it.
        var logoShown by remember(imageUrl) { mutableStateOf(false) }
        if (imageUrl != null) {
            val context = LocalPlatformContext.current
            var attempt by remember(imageUrl) { mutableIntStateOf(0) }
            var failed by remember(imageUrl) { mutableStateOf(false) }
            val isSignatureSvg = logoUrl == null && signature?.format == "svg"
            // Scanned paper (jpeg/png) goes through the ink transformation
            // (white paper to transparency, strokes to white); vectors are
            // tinted at draw time instead.
            val isSignatureScan = logoUrl == null && signature != null && !isSignatureSvg
            val aspect = (if (logoUrl != null) appleArt?.logoAspect else signature?.aspect)
                ?.coerceIn(0.4f, 6f) ?: 1f
            // Remembered, and at the size the URL already names: nothing about the
            // load waits on layout to decide how big to decode, and a recomposition
            // can't hand Coil a new request that cancels the one in flight.
            // Vectors decode small (Charlie Puth's is 213px) and would upscale
            // ~3x into a blur, so SVGs render large; rasters keep ORIGINAL
            // since decoding past their pixels only spends memory.
            val request = remember(imageUrl, attempt) {
                ImageRequest.Builder(context).data(imageUrl).apply {
                    if (isSignatureSvg) {
                        size(SVG_DECODE_WIDTH, (SVG_DECODE_WIDTH / aspect).roundToInt())
                    } else {
                        size(coil3.size.Size.ORIGINAL)
                    }
                    if (isSignatureScan) transformations(SignatureInkTransformation)
                }.build()
            }
            // A dropped fetch gets two more tries before the name is left in place.
            LaunchedEffect(failed) {
                if (failed && attempt < LOGO_RETRIES) {
                    delay(LOGO_RETRY_DELAY_MS)
                    failed = false
                    attempt++
                }
            }
            // Apple's own title logo stands in for the name, laid over its photo.
            // Capped in height as well as width: a logo set on two or three
            // lines is nearly square, and by width alone it would swallow the
            // photograph it is meant to sit on. A signature is a panoramic ink
            // strip and reads best smaller than a title logo.
            val isSignature = logoUrl == null && signature != null
            val sizeFactor = if (isSignature) SIGNATURE_SCALE else 1f
            val maxLogoHeight = artHeight * ARTIST_LOGO_MAX_HEIGHT * sizeFactor
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            AsyncImage(
                model = request,
                contentDescription = page.title,
                contentScale = ContentScale.Fit,
                colorFilter = tint,
                onState = { state ->
                    when (state) {
                        is AsyncImagePainter.State.Success -> logoShown = true
                        is AsyncImagePainter.State.Error -> {
                            val cause = (state as? AsyncImagePainter.State.Error)
                                ?.result?.throwable?.let { "${it.javaClass.simpleName}: ${it.message}" }
                            Log.d("ArtistHeader", "image load failed: $imageUrl attempt $attempt cause=$cause")
                            failed = true
                        }
                        else -> Unit
                    }
                },
                modifier = Modifier
                    .padding(top = 14.dp, bottom = if (isSignature) 6.dp else 20.dp)
                    // Sized from the incoming width in layout rather than through a
                    // BoxWithConstraints, which would subcompose the image.
                    .layout { measurable, constraints ->
                        val widest = constraints.maxWidth * ARTIST_LOGO_WIDTH * sizeFactor
                        val height = minOf(widest / aspect, maxLogoHeight.toPx()).roundToInt()
                        val width = (height * aspect).roundToInt()
                        val placeable = measurable.measure(Constraints.fixed(width, height))
                        layout(width, height) { placeable.place(0, 0) }
                    },
            )
            if (isSignature && logoShown) {
                SignedByCaption(
                    name = page.title,
                    palette = palette,
                    modifier = Modifier.padding(horizontal = HEADER_GUTTER).padding(bottom = 20.dp),
                )
            }
            }
        }
        if (!logoShown) Text(
            text = page.title,
            style = MaterialTheme.typography.displayLarge,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Bottom is half the top inset — the stats pills (or, absent
                // those, the action row) sit closer under the name than the
                // name sits under the artwork.
                .padding(start = HEADER_GUTTER, end = HEADER_GUTTER, top = 14.dp, bottom = 7.dp),
        )
    }
}

/**
 * Everything on an artist page that is colour rather than words: the photo,
 * with its foot dissolved into the solid [ArtworkPalette.wash] the page is
 * painted in. A release page has no such layer — its sleeve is framed.
 *
 * A layer of its own so the list can be scrolled over it rather than carry it.
 * It follows the scroll instead of being scrolled: the list owns the gesture
 * and reserves the room, and the picture is offset to follow whatever the list
 * did with item zero. Read in a placement block, so a scroll moves it without
 * recomposing anything.
 *
 * The join used to be hidden by a live blur laid across it, re-run on every
 * frame of every scroll. A blurred copy of the sleeve does the same job here
 * drawn once: nothing about it changes as the page moves, so it is rasterised
 * on the first frame and only composited after that.
 */
@Composable
private fun PageBackground(
    page: DetailPage,
    palette: ArtworkPalette,
    canvas: CanvasArtwork?,
    artHeight: Dp,
    listState: LazyListState,
    heroUrl: String? = null,
    modifier: Modifier = Modifier,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // Not under a canvas: a still blurred over the foot of a moving clip would
    // freeze the bottom of the video into the wrong picture.
    val softenFoot = canvas == null && !reduceDynamicBlur &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val art = heroUrl ?: page.thumbnailUrl.artworkAt(HEADER_ART_PX)
    // Same instant underlay as the sleeve: the copy the tapped card already
    // decoded, under the header-sized one still in flight.
    val instantArt = if (heroUrl == null) {
        page.thumbnailUrl.artworkAt(CARD_ART_PX)?.takeIf { it != art }
    } else {
        null
    }

    Box(modifier.clipToBounds()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(artHeight)
                .offset { IntOffset(0, listState.headerTop(artHeight.toPx()).roundToInt()) },
        ) {
            instantArt?.let { instant ->
                AsyncImage(
                    model = instant,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            AsyncImage(
                model = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.elevated),
            )

            // Above the still art but below the scrim, so the scrim that
            // settles the header into the page still sits over it. Always
            // running: unlike the player's sleeve there is no transport here
            // to follow, and the page is only up while it's being read.
            canvas?.let { clip ->
                CanvasArtworkPlayer(
                    canvas = clip,
                    isPlaying = true,
                    modifier = Modifier.matchParentSize(),
                )
            }

            // The same sleeve, blurred and faded in over the lower half, so the
            // picture loses its detail before it loses its colour — a merge
            // rather than a fade to a flat tint. The same request as the sharp
            // copy, so it is a memory-cache hit and lands on the same frame.
            if (softenFoot) {
                AsyncImage(
                    model = art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        // Offscreen so the mask cuts the blurred result rather
                        // than each draw beneath it.
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(SOFT_FOOT_MASK, blendMode = BlendMode.DstIn)
                        }
                        // Rectangle keeps the edges clamped to the picture's own
                        // colour rather than fading to transparent at the foot.
                        .blur(SOFT_FOOT_BLUR, BlurredEdgeTreatment.Rectangle),
                )
            }

            // Ends on the page colour at full strength, so there is no edge
            // left where the artwork stops. Eased rather than run straight: a
            // gradient that changes slope at a stop shows a line at that stop,
            // however close the colours either side of it are.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            0.65f to palette.wash.copy(alpha = 0.30f),
                            0.82f to palette.wash.copy(alpha = 0.72f),
                            0.94f to palette.wash.copy(alpha = 0.95f),
                            1.00f to palette.wash,
                        ),
                    ),
            )
        }
    }
}

/**
 * #192: o degrau do fundo depois do rodapé da tracklist, como no Apple Music.
 *
 * A página do álbum continua com a cor dela até o fim do rodapé (data,
 * contagem, © e ℗); dali para baixo, onde começam as prateleiras ("Outras
 * versões", "Videoclipes", "Lançamentos para você"), o fundo desce um degrau
 * reto — o mesmo matiz da página com uma porcentagem de preto — e segue até o
 * fim da tela, inclusive atrás do mini player e da barra, sem mudar nada do
 * desenho deles (#190).
 *
 * A proporção pedida é ×0,80 da luz no escuro e ×0,93 no claro. Em Oklab (a
 * mesma mistura com preto do chrome do #190, matiz preservado) isso é 20% de
 * preto no escuro e 7% no claro. A base é a palette.background já animada:
 * quando a capa troca, o degrau acompanha a cor junto com o resto da página.
 */
private const val ALBUM_SHELF_SHADE_DARK = 0.20f
private const val ALBUM_SHELF_SHADE_LIGHT = 0.07f

/** #192: prefixo da chave de cada prateleira na lista da página do álbum. */
private const val ALBUM_SHELF_KEY_PREFIX = "album-shelf-"

/**
 * #196: o fio das divisórias da página do álbum no contraste do Apple Music.
 *
 * Sai de palette.onBackground com alfa próprio: 20% no escuro e 31% no claro,
 * o peso de ~1,8:1 contra a página (na Apple, #2C5B79 sobre #02314F = 1,85:1;
 * no app, branco a 20% sobre o #002A41 do #190 dá #335567 = 1,86:1).
 * Só a página do álbum usa esta palette: linhas da tracklist, as duas linhas
 * da descrição, a que fecha a tracklist e as das "Sugestões" do álbum.
 * Fora daí (outras telas, menus, folhas, playlist, artista, informações do
 * álbum) nada muda: palette.divider continua o de antes.
 */
private const val ALBUM_DIVIDER_ALPHA_DARK = 0.20f
private const val ALBUM_DIVIDER_ALPHA_LIGHT = 0.15f
private const val ALBUM_DIVIDER_ALPHA_LIGHT_NEUTRAL = 0.31f

/** #196/#206: cópia da palette só com o fio do álbum trocado; o resto fica igual. */
@Composable
private fun albumDividerPalette(palette: ArtworkPalette): ArtworkPalette {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return palette.copy(
        divider = palette.onBackground.copy(
            alpha = when {
                dark -> ALBUM_DIVIDER_ALPHA_DARK
                palette.onBackground == Color.Black -> ALBUM_DIVIDER_ALPHA_LIGHT_NEUTRAL
                else -> ALBUM_DIVIDER_ALPHA_LIGHT
            },
        ),
    )
}

private fun albumShelfShadeColor(background: Color, dark: Boolean): Color =
    lerp(
        background,
        Color.Black,
        if (dark) ALBUM_SHELF_SHADE_DARK else ALBUM_SHELF_SHADE_LIGHT,
    )

/**
 * #192: pinta o degrau das prateleiras atrás da lista, do fim do rodapé até a
 * base da tela. Lê o layout dentro do próprio desenho: rolar invalida só o
 * desenho, a página não recompõe por quadro.
 *
 * Onde começa:
 * - com o rodapé na tela, no fim dele (offset + size): o começo exato do que
 *   vem depois, inclusive as "Sugestões" quando existem;
 * - sem rodapé (álbum sem data/contagem/©/℗ ou lista vazia), no topo da
 *   primeira prateleira ("album-shelf-0");
 * - depois de o começo passar do topo da tela, cobre a tela toda (0).
 * Antes de chegar lá não desenha nada. Só a página do álbum chama.
 */
private fun Modifier.albumShelfBackdrop(
    listState: LazyListState,
    color: Color,
    pullOffset: () -> Float = { 0f },
): Modifier = drawBehind {
    val visible = listState.layoutInfo.visibleItemsInfo
    val footer = visible.firstOrNull { it.key == "album-footer" }
    val firstShelf = visible.firstOrNull { it.key == ALBUM_SHELF_KEY_PREFIX + "0" }
    val pastFooterVisible = visible.any { item ->
        val key = item.key as? String ?: return@any false
        key.startsWith(ALBUM_SHELF_KEY_PREFIX) ||
            key == "suggested-heading" ||
            key.startsWith("suggested-")
    }
    val start = when {
        footer != null -> (footer.offset + footer.size).toFloat()
        firstShelf != null -> firstShelf.offset.toFloat()
        pastFooterVisible -> 0f
        else -> return@drawBehind
    }
    // #224: o degrau anda junto com o conteúdo no puxão da mola
    // (IosOverscroll translada a lista sem mudar o layout; a capa já
    // soma o mesmo appliedOffsetY na linha 3624).
    val top = (start + pullOffset()).coerceAtLeast(0f)
    if (top < size.height) {
        drawRect(
            color = color,
            topLeft = Offset(0f, top),
            size = androidx.compose.ui.geometry.Size(size.width, size.height - top),
        )
    }
}

@Composable
internal fun AlbumArtworkBackground(
    page: DetailPage,
    palette: ArtworkPalette,
    canvas: CanvasArtwork?,
    canvasLookupFinished: Boolean,
    failedPortraitCanvasUrl: String?,
    onCanvasPlaybackFailed: (String) -> Unit,
    artHeight: Dp,
    listState: LazyListState,
    /**
     * A foto a desenhar, quando ela não é a do YouTube: a capa escolhida na
     * página de informações. Null usa page.thumbnailUrl, como hoje.
     */
    coverUrl: String? = null,
    /**
     * A capa animada editada (vídeo local): toca em loop por cima da estática,
     * na mesma caixa e com o mesmo pé dissolvido. Null é a página de sempre.
     */
    animatedCover: String? = null,
    /** O vídeo da capa animada do usuário já pintou o primeiro quadro. */
    animatedCoverReady: Boolean = false,
    onAnimatedCoverFirstFrame: () -> Unit = {},
    /** O ponto focal da capa estática, 0..1 (0.5 = centro): o recorte do Crop. */
    coverFocusX: Float = 0.5f,
    coverFocusY: Float = 0.5f,
    /** O puxão da mola, em px, para a capa descer junto com o texto. */
    pullOffset: () -> Float = { 0f },
    /**
     * #188: capa sangrada na página de álbum — largura toda da borda esquerda
     * à direita, desde o topo do ecrã (atrás da barra), quadrada, sem canto,
     * sem margem e sem painel atrás; o pé dissolve na cor da página. Só a
     * página do álbum passa true (ver [albumBleed]); padrão false mantém a
     * capa emoldurada de hoje.
     */
    fullBleed: Boolean = false,
    /**
     * #261: a capa animada 3:4 entrou com a chave de tela cheia desligada;
     * capa e topo vão da capa pequena (66%) à sangrada (100%) pela mesma mola.
     */
    portraitBleedFromSmall: Boolean = false,
    /**
     * #211: o clipe retrato 3:4 já tem o primeiro quadro na tela. Até lá o
     * layout fica no quadrado estático (o player já está montado, invisível,
     * esperando o quadro). O estado mora em DetailScreen porque o cabeçalho,
     * que é outro composable, lê o mesmo disparo.
     */
    portraitFrameReady: Boolean = false,
    /** #211: chamado quando o clipe retrato mostra o primeiro quadro. */
    onPortraitFrameReady: () -> Unit = {},
    /**
     * O usuário escolheu 1:1: a estática manda no quadro e as animadas
     * (canvas automática e capa manual) pausam e somem no progresso da
     * mola, prontas para voltar no 3:4 sem recarregar.
     */
    squareCover: Boolean = false,
    /** Editor aberto por cima: animadas pausadas montadas. */
    motionPaused: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // #188: o modo sangrado vale só para a página de álbum.
    val albumFullBleed = fullBleed && page.type == BrowseType.ALBUM
    // #261: 0 = capa pequena (66%, quadrada); 1 = sangrada (100%, 3:4).
    // Mesmo acerto do cabeçalho: o alvo e o estado final, e [bleedGeometry]
    // mantem fundo, pe dissolvido e video na sangria durante a volta ate o
    // progresso assentar em 0 — antes desligar a sangria forcava o 0 de uma
    // vez e a capa voltava a 1:1 num corte seco.
    val bleedGrow by animateFloatAsState(
        targetValue = if (albumFullBleed || portraitBleedFromSmall) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = ALBUM_COVER_SPRING_DAMPING,
            stiffness = ALBUM_COVER_SPRING_STIFFNESS,
        ),
        label = "album portrait bleed",
    )
    val albumBleedT = bleedGrow.coerceIn(0f, 1f)
    val bleedGeometry = albumFullBleed || albumBleedT > 0f
    // #265: a capa começa em y=0; nada de bloco/offset no topo.
    // #210: o teto do 3:4 é o que a tela pede (largura do display × 4/3); o
    // piso de 1080p está no filtro do player e na checagem do master (C1).
    val displayWidthPx = LocalContext.current.resources.displayMetrics.widthPixels
    val portraitQuality = remember(displayWidthPx) {
        CanvasRepository.albumPortraitQuality(displayWidthPx)
    }

    val portraitCanvas = canvas?.let { artwork ->
        artwork.portraitUrl?.let { portraitUrl ->
            artwork.copy(url = portraitUrl, fallbackUrl = null)
        }
    }
    // #211/#240: capa animada 3:4 nos DOIS modos do álbum (capa pequena e tela
    // cheia). showSquareArtwork continua true para álbum (a capa é desenhada
    // neste ramo e é a caixa dela que cresce para 3:4). O player é montado
    // assim que o clipe existe, escondido atrás da estática; a mola só começa
    // quando portraitFrameReady (primeiro quadro), não quando a busca responde.
    val albumPortraitClip = if (page.type == BrowseType.ALBUM) {
        portraitCanvas?.takeUnless { it.url == failedPortraitCanvasUrl }
    } else {
        null
    }
    val albumPortraitAnimated = albumPortraitClip != null && portraitFrameReady &&
        !squareCover
    val showSquareArtwork = page.type == BrowseType.ALBUM ||
        (canvasLookupFinished &&
            (portraitCanvas == null || portraitCanvas.url == failedPortraitCanvasUrl))
    // Se a página perdeu a capa, o cru ainda tem a original: o editor já a lê
    // (face.cover), e a página não deve ficar no marcador vazio por isso.
    val remoteCover = page.thumbnailUrl ?: page.originals?.thumbnailUrl
    // #283: se a cópia local do baixado não carregar, a capa remota do
    // cabeçalho assume no mesmo lugar em vez de cair no placeholder.
    var coverTryRemote by remember(coverUrl, remoteCover) { mutableStateOf(false) }
    val cover = if (coverTryRemote && remoteCover != null) {
        remoteCover
    } else {
        coverUrl ?: remoteCover
    }
    // #130: o brilho atrás da capa, só na página de álbum. É a própria capa
    // desfocada (RenderScriptBlur), gerada uma vez por capa; com "reduzir
    // desfoque" ligado, fica só o gradiente da paleta.
    val glowUrl = if (page.type == BrowseType.ALBUM && !reduceDynamicBlur && albumBleedT < 1f) {
        cover.artworkAt(HEADER_ART_PX)
    } else {
        null
    }
    val albumGlow = rememberAlbumCoverGlow(glowUrl)
    // A página de álbum usa a barra de 56dp + 16dp; as outras páginas de
    // release continuam com a barra de 52dp + 12dp.
    val coverTopPadding = if (page.type == BrowseType.ALBUM) {
        albumArtworkTopBarContentPadding()
    } else {
        topBarContentPadding()
    }

    // A capa do card que foi tocado, tirada do cache de memória do Coil no
    // próprio quadro em que a página entra: nada é pedido e nada é decodificado,
    // e não há crossfade nenhum no meio, então a capa já está aqui no primeiro
    // quadro em que esta página existe. Ver o arquivo #56.
    val coverContext = LocalPlatformContext.current
    // #283: a cópia do card vale também com a capa local do baixado; é ela
    // que pinta a caixa no primeiro quadro, sem esperar decode.
    val cardCopy = cover.artworkAt(CARD_ART_PX)
    val instantCover = remember(cardCopy) {
        cardCopy?.let { url ->
            SingletonImageLoader.get(coverContext)
                .memoryCache
                ?.get(MemoryCache.Key(url))
                ?.image
                ?.toImageBitmap()
        }
    }
    // A cópia nítida ainda vem; quando ela chega, a de baixo sai de cena.
    var sharpArrived by remember(cardCopy) { mutableStateOf(false) }
    var coverFailed by remember(cover) { mutableStateOf(false) }
    // #210: quanto o vídeo já cobre a capa (0..1). A estática sai de baixo
    // conforme ele entra; no pé dissolvido sobra só a cor da página.
    var canvasCover by remember(canvas) { mutableStateOf(0f) }

    BoxWithConstraints(modifier.clipToBounds()) {
        // #175: a capa afundando atrás do título ao rolar. O lado da capa em px
        // é a régua de tudo (as medidas são em "lados de capa" rolados), e o
        // brilho acompanha a capa no mesmo atraso, encolhimento e fade. Com
        // "Reduzir animação" ligado nada disso vale: a capa rola como hoje.
        // Guardado aqui: mais adiante, dentro dos lambdas de Modifier, o
        // receiver do BoxWithConstraints não está mais implícito (#211).
        val pageWidth = maxWidth
        val sleeveFraction = ALBUM_SLEEVE_FRACTION +
            (1f - ALBUM_SLEEVE_FRACTION) * albumBleedT
        val coverSidePx = with(LocalDensity.current) {
            (maxWidth * sleeveFraction).toPx()
        }
        // #175: o afundar vale nos dois quadros. Na emoldurada é atraso +
        // encolher + fade; na sangrada é o mesmo atraso + zoom leve no pé +
        // véu na cor da página (encolher a capa de largura toda abriria
        // faixas nas laterais). Quem reparte os dois é o albumBleedT dentro
        // da camada da capa, então a morph 1:1 <-> 3:4 não troca o
        // comportamento de rolar no meio da mola.
        val sinkEnabled = page.type == BrowseType.ALBUM && !reduceMotion
        // #211: a altura da capa como fração da largura (1 = quadrada, 4/3 =
        // 3:4), com a MESMA mola e o MESMO alvo do espaço da capa no
        // cabeçalho (coverPortraitScale, em AlbumHeaderBlock). O #210 animava a
        // proporção aqui (1 → 3/4) e a altura lá (1 → 4/3): nas pontas batem,
        // no meio não — 1/(1 − 0,25p) ≠ 1 + p/3, até 2,3% da largura (~25px
        // no A15), e o título escorregava contra o pé da capa na mola. Agora
        // é a mesma grandeza: os dois são iguais em todo quadro.
        val albumCoverScale by animateFloatAsState(
            targetValue = if (
                !squareCover &&
                (albumPortraitAnimated || animatedCoverReady || page.coverPortrait)
            ) {
                4f / 3f
            } else {
                1f
            },
            animationSpec = if (reduceMotion) tween(0) else spring(
                dampingRatio = ALBUM_COVER_SPRING_DAMPING,
                stiffness = ALBUM_COVER_SPRING_STIFFNESS,
            ),
            label = "album cover scale",
        )
        // Quanto do retrato já entrou (0 = 1:1, 1 = 3:4), lido da mesma
        // mola da caixa: é ele que cruza animada e estática nos dois
        // sentidos do duplo toque, sem salto nem fantasma.
        val portraitT = ((albumCoverScale - 1f) * 3f).coerceIn(0f, 1f)
        Box(
            Modifier
                .fillMaxWidth()
                // #265: camada começa em y=0, altura artHeight, sem padding de topo.
                .height(artHeight)
                .offset {
                    // Capa sangrada não desce com o puxão: o topo fica colado
                    // no topo da tela e ela estica a partir dele (stretchy
                    // header, ver o graphicsLayer da caixa da capa) — descer
                    // inteira abria uma faixa do fundo acima dela, com a
                    // borda superior reta e dura. A emoldurada (1:1 com
                    // margens) desce junto com o conteúdo, como um cartão.
                    // Na morph entre os dois, o puxão reparte entre descer e
                    // esticar pelo mesmo progresso. Puxão negativo
                    // (overscroll do fim da lista) desce inteiro: para
                    // cima não abre buraco.
                    val pull = pullOffset()
                    val descend = if (pull > 0f) pull * (1f - albumBleedT) else pull
                    IntOffset(
                        0,
                        (listState.headerTop(artHeight.toPx()) + descend).roundToInt(),
                    )
                },
        ) {
            if (showSquareArtwork) {
                // #130: o brilho entra antes da capa na mesma Box (mesmo
                // alinhamento, mesma largura e mesmo topo), então fica atrás
                // dela e anda junto no rolar e na mola do puxão.
                // #175: ele também fica para trás e some junto com a capa. O
                // atraso é posição (offset); a escala e o fade são lidos dentro
                // do Canvas, sem camada nova — o brilho desenha para fora da
                // caixa e um layer com alfa cortaria o halo em quadrado.
                if (page.type == BrowseType.ALBUM && albumBleedT < 1f) {
                    AlbumCoverGlow(
                        glow = albumGlow,
                        palette = palette,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(sleeveFraction)
                            .padding(top = coverTopPadding * (1f - albumBleedT))
                            .offset {
                                IntOffset(
                                    0,
                                    if (sinkEnabled) {
                                        albumCoverLagPx(
                                            albumCoverSides(listState, coverSidePx),
                                            coverSidePx,
                                        ).roundToInt()
                                    } else {
                                        0
                                    },
                                )
                            }
                            // #240: o brilho acompanha a caixa da capa (mesma
                            // mola) para o halo não ficar parado no quadrado.
                            .height(pageWidth * sleeveFraction * albumCoverScale),
                        sinkAlpha = {
                            (if (sinkEnabled) {
                                1f - albumCoverFade(albumCoverSides(listState, coverSidePx))
                            } else {
                                1f
                            }) * (1f - albumBleedT)
                        },
                        sinkScale = {
                            if (sinkEnabled) {
                                albumCoverSinkScale(albumCoverSides(listState, coverSidePx))
                            } else {
                                1f
                            }
                        },
                    )
                    // #236: o brilho aprovado em volta da capa não muda; abaixo
                    // do pé dela, um véu na cor EXATA da página, em
                    // smootherStep, o dissolve ao longo de ALBUM_GLOW_FOOT_FADE
                    // (120dp) e segue opaco até o fim da camada: o halo não
                    // termina mais em arco sobre os botões, nem deixa faixa de
                    // outro tom.
                    val glowFoot = coverTopPadding * (1f - albumBleedT) +
                        pageWidth * sleeveFraction * albumCoverScale
                    val glowFadePx = with(LocalDensity.current) {
                        ALBUM_GLOW_FOOT_FADE.toPx()
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height((artHeight - glowFoot).coerceAtLeast(0.dp))
                            .offset(y = glowFoot)
                            .background(
                                Brush.verticalGradient(
                                    colorStops = Array(FADE_CURVE_STOPS + 1) { i ->
                                        val t = i / FADE_CURVE_STOPS.toFloat()
                                        t to palette.background.copy(
                                            alpha = smootherStep(t) * (1f - albumBleedT),
                                        )
                                    },
                                    startY = 0f,
                                    endY = glowFadePx,
                                ),
                            ),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .then(
                            when {
                                page.type == BrowseType.ALBUM -> Modifier
                                    .fillMaxWidth(sleeveFraction)
                                    .padding(top = coverTopPadding * (1f - albumBleedT))
                                else -> Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ABOUT_GUTTER)
                                    .padding(top = coverTopPadding)
                            },
                        )
                        .then(
                            // #211/#240: a capa cresce pela altura (largura ×
                            // escala) nos dois modos do álbum, a mesma conta do
                            // espaço reservado no cabeçalho, para o pé da capa e
                            // o título andarem idênticos em cada quadro da mola.
                            when {
                                page.type == BrowseType.ALBUM -> Modifier.height(
                                    pageWidth * sleeveFraction * albumCoverScale,
                                )
                                else -> Modifier.aspectRatio(1f)
                            },
                        )
                        .then(
                            if (page.type == BrowseType.ALBUM) {
                                // Uma camada só para os dois movimentos da
                                // capa, lidos aqui dentro: só a camada muda
                                // por quadro, nada recompõe.
                                Modifier.graphicsLayer {
                                    // Stretchy header: puxando para baixo, a
                                    // capa sangrada cresce a partir do topo
                                    // colado (a camada de fora não desce
                                    // essa parte do puxão). Escala uniforme
                                    // ancorada no topo-centro é o mesmo que
                                    // a caixa ficar mais alta com Crop: a
                                    // arte amplia, as laterais cortam mais,
                                    // o pé desce exatamente o puxão — junto
                                    // com o título, que a lista translada
                                    // pelos mesmos pixels — e não sobra
                                    // faixa de fundo nem borda reta no topo.
                                    // Vale para estática, canvas e animada
                                    // manual: todas moram nesta caixa. Na
                                    // emoldurada albumBleedT é 0 e nada
                                    // estica; ela desce como cartão.
                                    val pull = pullOffset().coerceAtLeast(0f)
                                    val stretch = if (size.height > 0f) {
                                        1f + pull * albumBleedT / size.height
                                    } else {
                                        1f
                                    }
                                    // #175: afundar ao rolar nos dois
                                    // quadros, repartido pelo albumBleedT:
                                    // emoldurada encolhe e some pelo alfa;
                                    // sangrada amplia um tiquinho e quem
                                    // dissolve é o véu por cima dela (o
                                    // alfa fica cheio). O atraso é o mesmo
                                    // nos dois — é ele que faz o texto
                                    // subir por cima da foto. No topo
                                    // (sides 0) tudo é neutro, então o
                                    // stretch do puxão nunca disputa com
                                    // o afundar.
                                    // Escritas sempre, mesmo desligado: o
                                    // layer é permanente e propriedade não
                                    // escrita guarda o valor do quadro
                                    // anterior — desligar o sink com a capa
                                    // afundada congelaria alfa e atraso.
                                    var sinkScale = 1f
                                    var sinkLag = 0f
                                    var sinkAlpha = 1f
                                    if (sinkEnabled && size.width > 0f) {
                                        val sides = albumCoverSides(
                                            listState,
                                            size.width,
                                        )
                                        sinkLag =
                                            albumCoverLagPx(sides, size.width)
                                        val framedScale =
                                            albumCoverSinkScale(sides)
                                        val bleedScale = 1f + COVER_BLEED_ZOOM *
                                            smootherStep(
                                                (sides / COVER_BLEED_ZOOM_END)
                                                    .coerceIn(0f, 1f),
                                            )
                                        sinkScale = framedScale +
                                            (bleedScale - framedScale) *
                                            albumBleedT
                                        val framedAlpha =
                                            1f - albumCoverFade(sides)
                                        sinkAlpha = framedAlpha +
                                            (1f - framedAlpha) * albumBleedT
                                    }
                                    translationY = sinkLag
                                    alpha = sinkAlpha
                                    scaleX = stretch * sinkScale
                                    scaleY = stretch * sinkScale
                                    // O zoom da sangrada ancora no pé (o
                                    // pé e o título não se separam); o
                                    // encolher da emoldurada ancora no
                                    // centro. A origem anda com a morph,
                                    // sem salto. Puxando, a âncora é o
                                    // topo colado, como sempre.
                                    transformOrigin = if (stretch > 1f) {
                                        TransformOrigin(0.5f, 0f)
                                    } else {
                                        TransformOrigin(
                                            0.5f,
                                            0.5f + 0.5f * albumBleedT,
                                        )
                                    }
                                }
                            } else {
                                Modifier
                            },
                        )
                        .then(
                            when {
                                // #188: sem canto — a capa vai até as bordas.
                                page.type == BrowseType.ALBUM -> Modifier.clip(
                                    RoundedCornerShape(8.dp * (1f - albumBleedT)),
                                )
                                else -> Modifier.clip(SLEEVE_SHAPE)
                            },
                        )
                        // #188: no modo sangrado nada de painel atrás da capa;
                        // enquanto a foto não chega, aparece a cor da página.
                        // O painel some com o progresso (e volta com ele na
                        // capa pequena): albumBleedT 0 = painel cheio, como antes.
                        .background(palette.elevated.copy(alpha = 1f - albumBleedT)),
                ) {
                    // #188: no modo sangrado o pé da capa dissolve na cor da
                    // página (o mesmo degradê do banner do player e da playlist),
                    // pondo o título sobre a parte já dissolvida.
                    Box(
                        modifier = Modifier
                            // #211: a estática ocupa a MESMA caixa da capa o tempo
                            // todo (1:1 antes de o vídeo ter quadro, 3:4 depois),
                            // com o ContentScale.Crop das imagens abaixo: quando a
                            // caixa cresce, é a arte que cresce junto (corte
                            // central das laterais), sem quadrado parado no topo e
                            // sem vão embaixo. O degradê do pé é lido do tamanho
                            // atual da caixa (size.height), então acompanha o
                            // bottomFade do vídeo em cada quadro da mola.
                            .matchParentSize()
                        .then(
                            if (page.type == BrowseType.ALBUM) {
                                Modifier
                                    .graphicsLayer {
                                        if (bleedGeometry) {
                                            compositingStrategy = CompositingStrategy.Offscreen
                                        }
                                        // #210/#211/#240: com o vídeo cobrindo a
                                        // capa, nos dois modos, a estática sai de
                                        // baixo; o pé dissolvido (tela cheia)
                                        // revela a cor da página, não a foto.
                                        // No 1:1 a estática volta inteira
                                        // conforme o quadro encolhe, mesmo
                                        // com o vídeo ainda montado atrás.
                                        alpha = 1f - canvasCover * portraitT
                                    }
                                // O esfumado do pé mora na camada
                                // AlbumBleedFootFade depois desta caixa,
                                // por cima de estática, canvas e animada:
                                // dentro da caixa ele terminava na borda e
                                // a fileira do pé vazava como emenda.
                            } else {
                                Modifier
                            },
                        ),
                    ) {
                        // A estática ocupa o quadro inteiro o tempo todo,
                        // recortada pelo Crop: no 3:4 ela some sob o vídeo
                        // (alpha acima) e no caminho de volta ao 1:1 o
                        // recorte acompanha a mola, sem faixa vazia embaixo
                        // do quadrado parado no topo.
                        Box(modifier = Modifier.matchParentSize()) {
                        // #163 (item 17): sem capa ou com a capa que não carrega,
                        // o mesmo ícone de reserva das outras páginas.
                        if (cover == null || coverFailed) {
                            CoverPlaceholder(
                                icon = page.placeholderIcon(),
                                base = palette.elevated,
                                tint = palette.onBackgroundVariant,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        // A capa do card, desenhada do cache de memória: é isto
                        // que faz o primeiro quadro da página já ter imagem.
                        if (!sharpArrived && instantCover != null) {
                            Image(
                                bitmap = instantCover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = BiasAlignment(
                                    coverFocusX * 2f - 1f,
                                    coverFocusY * 2f - 1f,
                                ),
                                modifier = Modifier.matchParentSize(),
                            )
                        } else if (instantCover == null) {
                            // Sem nada na memória (aberto por link, ou o cache já
                            // despejou): a mesma cópia do card, mas vinda do disco,
                            // e cortando em vez de aparecer em 200 ms.
                            cardCopy
                                ?.takeIf { it != cover.artworkAt(HERO_ART_PX) }
                                ?.let { fallback ->
                                    AsyncImage(
                                        model = ImageRequest.Builder(coverContext)
                                            .data(fallback)
                                            .crossfade(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alignment = BiasAlignment(
                                            coverFocusX * 2f - 1f,
                                            coverFocusY * 2f - 1f,
                                        ),
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                        }
                        // A cópia nítida entra cortando, por cima de uma imagem
                        // igual no mesmo lugar: a troca não muda nada na tela.
                        // Ela pede a maior rendition que o servidor tiver
                        // (HERO_ART_PX, 3000px: ele devolve o menor entre o
                        // pedido e o original do lançamento) com o tamanho
                        // explícito no pedido: em 3:4 a caixa tem mais altura
                        // do que a fonte de 720px, e sem o size o Coil pode
                        // decodificar no tamanho do primeiro layout e a capa
                        // fica mole para sempre. O decode para em
                        // ALBUM_HERO_DECODE_PX, então pedir grande não estoura
                        // a memória.
                        AsyncImage(
                            model = ImageRequest.Builder(coverContext)
                                .data(cover.artworkAt(HERO_ART_PX))
                                .size(ALBUM_HERO_DECODE_PX, ALBUM_HERO_DECODE_PX)
                                .crossfade(false)
                                .build(),
                            contentDescription = page.title,
                            contentScale = ContentScale.Crop,
                            alignment = BiasAlignment(
                                coverFocusX * 2f - 1f,
                                coverFocusY * 2f - 1f,
                            ),
                            onState = { state ->
                                when (state) {
                                    is AsyncImagePainter.State.Success -> {
                                        sharpArrived = true
                                        coverFailed = false
                                    }
                                    is AsyncImagePainter.State.Error -> {
                                        if (!coverTryRemote && remoteCover != null && remoteCover != cover) {
                                            coverTryRemote = true
                                        } else {
                                            coverFailed = true
                                        }
                                    }
                                    else -> Unit
                                }
                            },
                            modifier = Modifier.matchParentSize(),
                        )
                        }
                    }
                    // #211/#240: o player do 3:4 é montado assim que o clipe
                    // existe, nos DOIS modos do álbum, escondido atrás da
                    // estática até o primeiro quadro; é o primeiro quadro
                    // (onRenderedChanged) que dispara a mola do 3:4, não a
                    // resposta da busca. As outras páginas seguem como estavam.
                    if (page.type == BrowseType.ALBUM) {
                        albumPortraitClip?.let { clip ->
                            CanvasArtworkPlayer(
                                canvas = clip,
                                // No 1:1 e atrás do editor pausa montado:
                                // voltar ao 3:4 (ou fechar o editor) retoma
                                // do quadro parado, sem recarregar. Quem
                                // pausa o decoder é pausedForTransition —
                                // isPlaying sozinho só regula a captura de
                                // quadro, e a canvas seguia decodificando
                                // invisível. O timeout do primeiro quadro
                                // fica suspenso enquanto pausado e recomeça
                                // ao retomar, sem falso erro.
                                isPlaying = !squareCover && !motionPaused,
                                pausedForTransition = squareCover || motionPaused,
                                // Sem máscara própria: quem dissolve o pé é
                                // a camada AlbumBleedFootFade por cima, a
                                // mesma da estática e da animada manual.
                                // Com as duas curvas o pé da canvas lavava
                                // bem mais alto que o das outras capas.
                                bottomFade = 0f,
                                onCoverChanged = { canvasCover = it },
                                onRenderedChanged = { rendered ->
                                    if (rendered) onPortraitFrameReady()
                                },
                                onPlaybackFailed = { onCanvasPlaybackFailed(clip.url) },
                                revealInstantly = reduceMotion,
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer { alpha = portraitT },
                                maxVideoWidthPx = portraitQuality.maxWidthPx,
                                maxVideoHeightPx = portraitQuality.heightRange.last,
                                minPortraitHeightPx = portraitQuality.heightRange.first,
                                requirePortrait3x4 = true,
                            )
                        }
                    } else {
                        canvas?.let { clip ->
                            CanvasArtworkPlayer(
                                canvas = clip,
                                isPlaying = true,
                                bottomFade = if (albumFullBleed) FULL_BLEED_FADE_FRACTION else 0f,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                    }
                    // A capa animada escolhida pelo usuário por cima de tudo
                    // (inclusive da canvas do YouTube): o pé dissolvido é a
                    // camada AlbumBleedFootFade depois desta caixa, para o
                    // título nunca ficar sobre o vídeo cru.
                    if (animatedCover != null) {
                        AnimatedCover(
                            uri = animatedCover,
                            cornerRadius = 8.dp * (1f - albumBleedT),
                            onFirstFrame = onAnimatedCoverFirstFrame,
                            playing = !squareCover && !motionPaused,
                            revealInstantly = reduceMotion,
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = portraitT },
                        )
                    }
                    // O véu do afundar: cor da página sobre a capa, mais
                    // forte embaixo, assentando conforme o texto sobe por
                    // cima da foto. Mora dentro da caixa da capa, então
                    // herda atraso, zoom e stretch sem conta própria; só o
                    // alfa lê o rolar, na camada, sem recompor. Em repouso
                    // é zero — quem dissolve o pé em repouso continua sendo
                    // o AlbumBleedFootFade. Sem desfoque: é só um degradê,
                    // barato no Android 11.
                    if (page.type == BrowseType.ALBUM) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    // Incondicional, como na camada da
                                    // capa: desligar no meio guardaria o
                                    // alfa do quadro anterior.
                                    alpha = if (sinkEnabled && size.width > 0f) {
                                        val sides = albumCoverSides(
                                            listState,
                                            size.width,
                                        )
                                        smootherStep(
                                            (sides / COVER_VEIL_END)
                                                .coerceIn(0f, 1f),
                                        ) * (COVER_VEIL_FRAMED +
                                            (1f - COVER_VEIL_FRAMED) *
                                            albumBleedT)
                                    } else {
                                        0f
                                    }
                                }
                                .background(
                                    Brush.verticalGradient(
                                        0f to palette.background
                                            .copy(alpha = 0.28f),
                                        0.40f to palette.background
                                            .copy(alpha = 0.62f),
                                        0.72f to palette.background
                                            .copy(alpha = 0.90f),
                                        1f to palette.background
                                            .copy(alpha = 0.97f),
                                    ),
                                ),
                        )
                    }
                }
                // O esfumado do pé da capa sangrada, por cima de estática,
                // canvas e animada manual e continuando sólido abaixo da
                // borda da capa: sem fileira vazando como emenda entre o
                // degradê e o fundo da página. A geometria é a mesma da
                // caixa da capa (largura, topo e altura pela mesma mola).
                if (page.type == BrowseType.ALBUM && bleedGeometry) {
                    val coverHeight = pageWidth * sleeveFraction * albumCoverScale
                    AlbumBleedFootFade(
                        color = palette.background,
                        alphaScale = albumBleedT,
                        fadeHeight = coverHeight * ALBUM_BLEED_FOOT_FADE,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(sleeveFraction)
                            .offset(
                                y = coverTopPadding * (1f - albumBleedT) +
                                    coverHeight * (1f - ALBUM_BLEED_FOOT_FADE),
                            )
                            // O pé acompanha o esticão da capa: o topo do
                            // degradê desce a fração não dissolvida do
                            // puxão e a altura dele cresce a fração
                            // dissolvida, então ele continua terminando
                            // sólido abaixo do pé esticado, sem emenda.
                            .graphicsLayer {
                                // Incondicional: com pull = 0 as fórmulas
                                // dão escala 1 e deslocamento 0; escrever
                                // só com pull > 0 deixaria o resíduo do
                                // último quadro quando o dedo volta de
                                // uma vez e o puxão zera num evento só.
                                val pull = pullOffset().coerceAtLeast(0f) *
                                    albumBleedT
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                scaleY = if (size.height > 0f) {
                                    1f + ALBUM_BLEED_FOOT_FADE * pull /
                                        size.height
                                } else {
                                    1f
                                }
                                // O pé acompanha o atraso do afundar
                                // junto com a caixa da capa: sem isto o
                                // degradê ficaria para cima do pé real
                                // e a foto crua vazaria embaixo dele
                                // enquanto o texto sobe. A largura
                                // desta camada é a largura da capa, a
                                // mesma régua de lados do afundar.
                                var sinkLag = 0f
                                // A largura acompanha a escala da caixa
                                // da capa (zoom da sangrada, encolher da
                                // morph): sem isto sobravam tirinhas da
                                // foto nos cantos inferiores, fora do
                                // degradê, terminando de repente no pé.
                                var sinkScaleX = 1f
                                if (sinkEnabled && size.width > 0f) {
                                    val sides = albumCoverSides(
                                        listState,
                                        size.width,
                                    )
                                    sinkLag = albumCoverLagPx(
                                        sides,
                                        size.width,
                                    )
                                    val framedScale =
                                        albumCoverSinkScale(sides)
                                    val bleedScale = 1f + COVER_BLEED_ZOOM *
                                        smootherStep(
                                            (sides / COVER_BLEED_ZOOM_END)
                                                .coerceIn(0f, 1f),
                                        )
                                    sinkScaleX = framedScale +
                                        (bleedScale - framedScale) *
                                        albumBleedT
                                }
                                scaleX = sinkScaleX
                                translationY =
                                    (1f - ALBUM_BLEED_FOOT_FADE) * pull +
                                    sinkLag
                            },
                    )
                }
            } else {
                AsyncImage(
                    model = cover.artworkAt(HEADER_ART_PX),
                    contentDescription = page.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .background(palette.elevated)
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = Array(FADE_CURVE_STOPS + 1) { i ->
                                        val progress = i / FADE_CURVE_STOPS.toFloat()
                                        val position = 0.78f + (0.96f - 0.78f) * progress
                                        position to Color.Black.copy(
                                            alpha = 1f - smootherStep(progress),
                                        )
                                    },
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                )

                portraitCanvas
                    ?.takeUnless { it.url == failedPortraitCanvasUrl }
                    ?.let { clip ->
                        CanvasArtworkPlayer(
                            canvas = clip,
                            isPlaying = true,
                            bottomFade = ALBUM_BACKDROP_FADE_FRACTION,
                            modifier = Modifier.matchParentSize(),
                            maxVideoWidthPx = 810,
                            maxVideoHeightPx = 1080,
                            requirePortrait3x4 = true,
                            albumMotionBlur = !reduceDynamicBlur,
                            onPlaybackFailed = { onCanvasPlaybackFailed(clip.url) },
                        )
                    }
            }
        }
    }
}

/**
 * #130, o brilho atrás da capa da página de álbum (e, desde o #142, da capa
 * do cabeçalho da página de informações).
 *
 * Duas camadas, nesta ordem: a luz da cor (o gradiente radial da paleta) fica
 * acesa sempre, com a mesma força no carregamento e depois dele; a capa chega
 * pronta de rememberAlbumCoverGlow e entra somando as cores dela por cima
 * (BlendMode.Plus), sem escurecer o que já estava aceso. A palette decide a
 * força da capa (escuro ou claro).
 * Desenhar fora dos limites do próprio Canvas é de propósito: a capa continua
 * do tamanho de sempre e o brilho se estende GLOW_SCALE vezes o lado dela,
 * centrado, para além da borda.
 */
@Composable
internal fun AlbumCoverGlow(
    glow: ImageBitmap?,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
    /**
     * #175: quanto o brilho ainda aparece (1 = cheio, 0 = sumiu) e quanto a
     * capa encolheu (1 = cheia), para o brilho acompanhar a capa afundando.
     * Lidos no desenho: rolar não recompõe. O padrão 1 nos dois mantém a
     * página de informações e o editor idênticos ao de hoje.
     */
    sinkAlpha: () -> Float = { 1f },
    sinkScale: () -> Float = { 1f },
) {
    val fade by animateFloatAsState(
        targetValue = if (glow != null) 1f else 0f,
        animationSpec = tween(GLOW_FADE_IN_MS),
        label = "album cover glow",
    )
    val baseAlpha = if (palette.onBackground == Color.White) GLOW_ALPHA_DARK else GLOW_ALPHA_LIGHT
    Canvas(modifier = modifier) {
        val visible = sinkAlpha().coerceIn(0f, 1f)
        if (visible <= 0.001f) return@Canvas
        val glowScale = sinkScale()
        // #169: a luz da cor fica acesa sempre, igualzinha ao carregamento. É ela
        // que segura a presença do brilho depois que a capa chega; antes ela saía de
        // cena no crossfade e sobrava só a luz da própria capa, que nesta capa é
        // mais escura que a página.
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.width * GLOW_FALLBACK_RADIUS
        // #175: o brilho encolhe e apaga no mesmo passo da capa; fora do
        // graphicsLayer para não cortar o halo que passa da caixa.
        withTransform({ scale(glowScale, glowScale, pivot = center) }) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = GLOW_FALLBACK_ALPHA * visible),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            // A capa entra somando luz (Plus): põe as cores dela dentro da luz sem
            // escurecer nada do que já estava aceso, e por isso o halo nunca apaga.
            if (glow != null && fade > 0.001f) {
                val side = size.width * GLOW_SCALE
                val inset = (side - size.width) / 2f
                drawImage(
                    image = glow,
                    srcSize = IntSize(glow.width, glow.height),
                    dstOffset = IntOffset(-inset.roundToInt(), -inset.roundToInt()),
                    dstSize = IntSize(side.roundToInt(), side.roundToInt()),
                    alpha = baseAlpha * GLOW_ART_WEIGHT * fade * visible,
                    filterQuality = FilterQuality.Low,
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }
}

/**
 * Gera o brilho da capa uma vez por URL, fora do quadro da interface: pede a
 * capa já pequena ao Coil, encolhe para GLOW_PX, desfoca com o RenderScript e
 * desvanece o alfa. Devolve null enquanto carrega ou se algo falhar, e aí o
 * AlbumCoverGlow cai no gradiente da paleta.
 */
@Composable
internal fun rememberAlbumCoverGlow(url: String?): ImageBitmap? {
    val context = LocalPlatformContext.current
    var glow by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        glow = null
        if (url != null) glow = loadAlbumCoverGlow(context, url)
    }
    return glow
}

private suspend fun loadAlbumCoverGlow(context: Context, url: String): ImageBitmap? {
    return try {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(GLOW_PX)
            .allowHardware(false)
            .build()
        val source = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)
            ?.image
            ?.toBitmap()
            ?: return null
        withContext(Dispatchers.Default) { featherCoverGlow(context, source) }
    } catch (_: Throwable) {
        null
    }
}

/**
 * Do bitmap baixado ao halo: recorta o quadrado, reduz a GLOW_PX, desfoca e
 * multiplica o alfa pela máscara. A máscara é um círculo centrado na capa: a
 * distância radial do centro, em fração do lado da capa (r / lado), cai de 1
 * a 0 por smootherStep de GLOW_START a GLOW_END, com inclinação zero nas
 * duas pontas. A luz sai redonda, já difusa na borda da capa e mais fraca
 * nas quinas, e zera antes da borda do bitmap, sem aro nem canto quadrado.
 */
private fun featherCoverGlow(context: Context, source: Bitmap): ImageBitmap? {
    try {
        val side = minOf(source.width, source.height)
        if (side <= 0) return null
        val square = if (source.width == side && source.height == side) {
            source
        } else {
            Bitmap.createBitmap(
                source,
                (source.width - side) / 2,
                (source.height - side) / 2,
                side,
                side,
            )
        }
        val small = Bitmap.createScaledBitmap(square, GLOW_PX, GLOW_PX, true)
        val blurred = RenderScriptBlur.blur(context, small, GLOW_BLUR_RADIUS) ?: return null
        val w = blurred.width
        val h = blurred.height
        if (w <= 0 || h <= 0) return null

        val pixels = IntArray(w * h)
        blurred.getPixels(pixels, 0, w, 0, 0, w, h)
        val halfW = w / 2f
        val halfH = h / 2f
        val coverSide = minOf(w, h) / GLOW_SCALE
        val span = (GLOW_END - GLOW_START).coerceAtLeast(0.01f)
        for (y in 0 until h) {
            val dy = y + 0.5f - halfH
            for (x in 0 until w) {
                val dx = x + 0.5f - halfW
                val r = sqrt(dx * dx + dy * dy) / coverSide
                val keep = 1f - smootherStep(((r - GLOW_START) / span).coerceIn(0f, 1f))
                val i = y * w + x
                if (keep <= 0f) {
                    pixels[i] = 0
                } else {
                    val p = pixels[i]
                    val a = (((p ushr 24) and 0xFF) * keep).roundToInt().coerceIn(0, 255)
                    val r = (((p shr 16) and 0xFF) * keep).roundToInt().coerceIn(0, 255)
                    val g = (((p shr 8) and 0xFF) * keep).roundToInt().coerceIn(0, 255)
                    val b = ((p and 0xFF) * keep).roundToInt().coerceIn(0, 255)
                    // Alfa premultiplicado: o bitmap desenha assim, então as
                    // beiradas saem limpas, sem franja clara.
                    pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out.asImageBitmap()
    } catch (_: Throwable) {
        return null
    }
}

/**
 * Where the top of the artwork currently is.
 *
 * The list is the one being scrolled; the background only has to agree with it.
 * While the header is item zero and on screen, how far it has been scrolled off
 * the top is exactly the offset the picture behind it needs. Once it isn't,
 * there is nothing to agree with, and the picture parks two artwork-heights up
 * — far enough that no part of it comes back down.
 */
private fun LazyListState.headerTop(artHeightPx: Float): Float =
    if (firstVisibleItemIndex == 0) -firstVisibleItemScrollOffset.toFloat() else -artHeightPx * 2f

/** #175: quantos lados de capa a lista já rolou; 0 no topo. */
private fun albumCoverSides(listState: LazyListState, sidePx: Float): Float {
    if (sidePx <= 0f) return 0f
    return if (listState.firstVisibleItemIndex == 0) {
        listState.firstVisibleItemScrollOffset / sidePx
    } else {
        COVER_SINK_FADE_END
    }
}

/** #175: a escala da capa encolhendo com o rolar (1 em repouso, 0,90 no fim). */
private fun albumCoverSinkScale(sides: Float): Float =
    1f - COVER_SINK_SHRINK * smootherStep((sides / COVER_SINK_SHRINK_END).coerceIn(0f, 1f))

/** #175: o quanto a capa já sumiu atrás do título, de 0 (cheia) a 1 (invisível). */
private fun albumCoverFade(sides: Float): Float = smootherStep(
    ((sides - COVER_SINK_FADE_START) / (COVER_SINK_FADE_END - COVER_SINK_FADE_START))
        .coerceIn(0f, 1f),
)

/** #175: o quanto a capa fica para trás da lista, em px; o texto alcança e passa por cima. */
private fun albumCoverLagPx(sides: Float, sidePx: Float): Float =
    sides * sidePx * COVER_SINK_LAG

/** Where the blurred copy starts to show and where it has fully taken over. */
private val SOFT_FOOT_MASK = Brush.verticalGradient(
    0.55f to Color.Transparent,
    0.85f to Color.Black,
)

/**
 * Wide enough that no shapes survive where the blurred copy is at full
 * strength — a blur that leaves them reads as a blurred photograph, and a
 * blurred photograph next to a flat colour is still two surfaces.
 */
private val SOFT_FOOT_BLUR = 48.dp

/**
 * Shuffle • Play • Star — the artist page's action row, as Apple Music lays
 * it out: a large Play circle with a small glass circle either side.
 *
 * The star is the page's existing subscribe toggle. Where the page offers none
 * (a guest) it stays, greyed out and untappable, so Play keeps the middle.
 */
@Composable
private fun ActionRow(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    bottomSpace: Dp = 22.dp,
    /** The artist header's subscribe state, or null where it isn't offered. */
    subscription: SubscriptionState? = null,
    onToggleSubscription: (() -> Unit)? = null,
    /** Apple's fill for the Play circle; null leaves it white. */
    playColor: Color? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HEADER_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(ARTIST_ACTION_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(
            icon = BitChordIcons.Shuffle,
            contentDescription = stringResource(R.string.shuffle),
            onClick = onShuffle,
            haptic = Haptic.Resume,
            size = ARTIST_SIDE_BUTTON,
        )

        PlayCircle(
            onClick = onPlay,
            size = ARTIST_PLAY_BUTTON,
            iconScale = ARTIST_PLAY_ICON_SCALE,
            containerColor = playColor ?: Color.White,
        )

        if (subscription != null) {
            CircleIconButton(
                icon = if (subscription.subscribed) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = stringResource(
                    if (subscription.subscribed) R.string.unsubscribe else R.string.subscribe,
                ),
                onClick = { onToggleSubscription?.invoke() },
                haptic = if (subscription.subscribed) Haptic.ToggleOff else Haptic.ToggleOn,
                size = ARTIST_SIDE_BUTTON,
            )
        } else {
            CircleIconButton(
                icon = Icons.Rounded.StarBorder,
                contentDescription = stringResource(R.string.subscribe),
                onClick = {},
                size = ARTIST_SIDE_BUTTON,
                enabled = false,
            )
        }
    }
    Spacer(Modifier.height(bottomSpace))
}

/**
 * A labelled pill in the release page's action row. [filled] is Play: white
 * with black content, so the primary action survives every palette, filling
 * whatever width the row leaves it. Otherwise it wears the light veil and glass
 * rim of the circles beside it — Shuffle, on a page with no Add to sit opposite.
 */
@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    filled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    actionContainerColor: Color? = null,
    actionContentColor: Color? = null,
) {
    // Resume rather than a flat tap: both start a queue, and the rising pair
    // says so.
    val haptics = rememberHaptics()
    val content = actionContentColor ?: if (filled) Color.Black else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .height(size)
            .clip(CircleShape)
            .then(
                when {
                    filled -> Modifier.background(actionContainerColor ?: Color.White)
                    actionContainerColor != null -> Modifier
                        .background(actionContainerColor, CircleShape)
                        .border(1.dp, content.copy(alpha = 0.30f), CircleShape)
                    else -> Modifier
                        .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), CircleShape)
                        .liquidGlassRim(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), CircleShape)
                },
            )
            .clickable {
                haptics.play(Haptic.Resume)
                onClick()
            }
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = content,
            maxLines = 1,
        )
    }
}

// O toque do play do cabeçalho: um disco de tinta que nasce onde o dedo
// encostou, cresce até cobrir o botão e se desfaz. Uma curva só, a mesma na
// entrada e na saída; sem mola e sem ornamento. O botão não cresce, não encolhe
// e não muda de forma por causa dela; no play do álbum a tinta está desligada.
private const val PRESS_INK_SPREAD_MS = 200
private const val PRESS_INK_DRAIN_MS = 180
private val PRESS_INK_EASING = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)
/** Preto sobre o círculo branco do tema escuro. */
private const val PRESS_INK_OVER_WHITE_ALPHA = 0.14f
/** Branco sobre o círculo preto do tema claro. */
private const val PRESS_INK_OVER_BLACK_ALPHA = 0.22f

// A gelatina do toque, do protótipo: duas molas e três medidas.
private const val PRESS_JELLY_DAMPING = 0.25f
private const val PRESS_JELLY_STIFFNESS = 500f
/** 1f é o do protótipo; multiplica inchaço, inclinação e deslize. */
private const val PRESS_JELLY_INTENSITY = 1f
private const val PRESS_PULSE_DAMPING = 0.38f
private const val PRESS_PULSE_STIFFNESS = 420f
/** Velocidade inicial do pulso, em escala por segundo. */
private const val PRESS_PULSE_LAUNCH = -2.2f
/** O dedo anda 40dp para a inclinação chegar ao máximo. */
private val PRESS_JELLY_DRAG_SPAN = 40.dp
/** Quanto o círculo desliza atrás do dedo, com o arrasto no máximo. */
private val PRESS_JELLY_SLIDE = 3.dp

/** Até este tempo desde o encoste do dedo, o solto ainda é toque rápido. */
private const val PRESS_TAP_MAX_MS = 180L
/** No toque rápido, quanto a gelatina cresce depois do solto antes de voltar. */
private const val PRESS_TAP_HOLD_MS = 160L

/**
 * Os contornos do morph play↔pause deste botão, amostrados uma vez por par de
 * escalas e reaproveitados entre instâncias: são só leitura depois de
 * prontos, e o rascunho do desenho é de cada botão (ver PlayCircle). A
 * geometria é a dos desenhos assentados, no espaço de 24 unidades:
 * o triângulo assentado (base em x=13−6,2·playScale, ponta em x=13+6,2·playScale) com o traço de
 * 2·playScale vira a silhueta dilatada de playScale, e cada barra de traço
 * 3,6·pauseScale e ponta redonda vira a cápsula correspondente. Assim o meio
 * do morph encosta nos extremos sem salto de tamanho, centro ou tinta: a
 * caixa do glifo só desliza do centro óptico do triângulo (x=13) para o das
 * barras (x=12), como os próprios extremos já diferem.
 */
private val playCircleMorphCache =
    java.util.concurrent.ConcurrentHashMap<Pair<Float, Float>, PlayPauseMorphContours>()

private fun playCircleMorphContours(playScale: Float, pauseScale: Float): PlayPauseMorphContours =
    playCircleMorphCache.computeIfAbsent(Pair(playScale, pauseScale)) {
        playPauseMorphContours(
            play = playCirclePlayOutline(playScale),
            pauseLeft = playCirclePauseBarOutline(12f - 3.5f * pauseScale, pauseScale),
            pauseRight = playCirclePauseBarOutline(12f + 3.5f * pauseScale, pauseScale),
            // As pontas da aresta interna reta de cada cápsula: é para elas
            // que o corte do triângulo abre.
            faceTop = 12f - 5.4f * pauseScale,
            faceBottom = 12f + 5.4f * pauseScale,
        )
    }

/** A silhueta do triângulo assentado: preenchimento mais o traço redondo. */
private fun playCirclePlayOutline(playScale: Float): Path {
    val vertices = listOf(
        Offset(13f - 6.2f * playScale, 12f - 7.2f * playScale),
        Offset(13f + 6.2f * playScale, 12f),
        Offset(13f - 6.2f * playScale, 12f + 7.2f * playScale),
    )
    // Metade do traço: dilatar o triângulo disso, com arcos nos vértices, é
    // exatamente a união do preenchimento com o traço de junção redonda.
    val radius = playScale
    fun outwardNormal(from: Offset, to: Offset): Offset {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val length = sqrt(dx * dx + dy * dy)
        return Offset(dy / length, -dx / length)
    }
    val path = Path()
    for (index in vertices.indices) {
        val vertex = vertices[index]
        val previous = vertices[(index + vertices.size - 1) % vertices.size]
        val next = vertices[(index + 1) % vertices.size]
        val incoming = outwardNormal(previous, vertex)
        val outgoing = outwardNormal(vertex, next)
        val arcStart = vertex + incoming * radius
        if (index == 0) path.moveTo(arcStart.x, arcStart.y)
        val startAngle = atan2(incoming.y, incoming.x) * 180f / Math.PI.toFloat()
        var sweep = atan2(outgoing.y, outgoing.x) * 180f / Math.PI.toFloat() - startAngle
        while (sweep <= 0f) sweep += 360f
        path.arcTo(
            rect = Rect(
                vertex.x - radius,
                vertex.y - radius,
                vertex.x + radius,
                vertex.y + radius,
            ),
            startAngleDegrees = startAngle,
            sweepAngleDegrees = sweep,
            forceMoveTo = false,
        )
        val nextArcStart = next + outgoing * radius
        path.lineTo(nextArcStart.x, nextArcStart.y)
    }
    path.close()
    return path
}

/** A silhueta de uma barra assentada: o traço de ponta redonda é uma cápsula. */
private fun playCirclePauseBarOutline(centerX: Float, pauseScale: Float): Path {
    val halfWidth = 1.8f * pauseScale
    return Path().apply {
        addRoundRect(
            RoundRect(
                left = centerX - halfWidth,
                top = 12f - 7.2f * pauseScale,
                right = centerX + halfWidth,
                bottom = 12f + 7.2f * pauseScale,
                cornerRadius = CornerRadius(halfWidth, halfWidth),
            ),
        )
    }
}

/**
 * The artist page's Play: a filled circle with the triangle punched out of it,
 * so the page shows through, as Apple's does.
 */
@Composable
private fun PlayCircle(
    onClick: () -> Unit,
    size: Dp,
    iconScale: Float,
    containerColor: Color,
    pauseScale: Float = 1f,
    playScale: Float = 1f,
    isPlaying: Boolean = false,
    /**
     * O morph play↔pause do glifo: só o play de 56dp do álbum o liga — e,
     * pela mesma fileira, o espelho inerte dele na página de informações.
     * Desligado (artista e ramo de 70dp, que nunca trocam de estado), não
     * se amostram contornos nem se registra o motion: o desenho é o
     * extremo assentado de sempre.
     */
    morphGlyph: Boolean = false,
    iconColor: Color? = null,
    /**
     * A tinta do toque do #52: nasce no ponto em que o dedo encostou e cresce
     * até cobrir o círculo. Desligada no play do álbum, onde quem responde ao
     * toque é a gelatina; nenhuma outra tela a usa.
     */
    pressInk: Boolean = false,
    /**
     * A gelatina do toque: com true o círculo incha, estica na direção do dedo
     * e dá o pulso na troca, sem o aperto que encolhe (base = 1, como no
     * protótipo). Só o play de 56dp do cabeçalho do álbum recebe true.
     */
    pressJelly: Boolean = false,
    /**
     * O toque rápido também faz o aperto: com true, um toque mais curto que
     * PRESS_TAP_MAX_MS completa a sequência do aperto — a gelatina cresce na
     * mola do #58 (0,25/500) e só então volta para zero — em vez de o solto
     * cortar o crescimento. Só o play de 56dp do álbum recebe true; o padrão
     * false mantém idênticos o artista e o ramo de 70dp.
     */
    tapJelly: Boolean = false,
    /** O aperto do botão, lido só com pressJelly = false. 1f desliga. */
    pressSqueeze: Float = 0.92f,
    /** Desligado, o círculo é desenho: sem tinta, sem gelatina, sem toque. */
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val description = stringResource(if (isPlaying) R.string.pause else R.string.play)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // A troca play↔pause é o morph do iOS 26, o mesmo componente do
    // miniplayer: o triângulo abre nas duas barras (e fecha de volta) sem
    // encolher, piscar ou trocar de desenho no meio. Quem mexe no tamanho do
    // botão continua sendo só a gelatina/aperto do círculo, por fora daqui.
    // Sem animação na primeira composição nem com reduzir animação ligado:
    // nesses casos o progresso já nasce assentado no estado real. Motion e
    // contornos só existem com morphGlyph: os demais botões nunca trocam de
    // estado e não pagam a amostragem nem registram animação nenhuma. O
    // ramo é fixo por chamador (56dp sempre ligado, os outros nunca), então
    // os hooks daqui nunca entram e saem no meio da vida do botão.
    val morph = if (morphGlyph) {
        val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
        // active sempre: mesmo inerte na página de informações o botão é o
        // espelho visível da página do álbum e acompanha o estado real;
        // quem segura a animação fora de cena é o primeiro plano, dentro
        // do motion.
        val motion = rememberPlayerPlayPauseMotion(
            isPlaying = isPlaying,
            active = true,
            reduceMotion = reduceMotion,
        )
        // Os contornos do morph no espaço de 24 unidades do glifo, com as
        // escalas ópticas deste botão: os extremos são exatamente o
        // triângulo e as barras assentados de sempre, sem herdar o tamanho
        // do miniplayer.
        val contours = remember(playScale, pauseScale) {
            playCircleMorphContours(playScale, pauseScale)
        }
        motion to contours
    } else {
        null
    }
    // O rascunho do desenho do morph é desta instância: os contornos vêm de
    // um cache compartilhado entre botões, e um Path compartilhado com eles
    // seria reescrito por outro desenho no meio deste.
    val morphScratch = remember { Path() }
    // A tinta do toque: um número só manda no raio e na opacidade, então o
    // disco nasce no dedo, cobre o botão e se desfaz numa curva só.
    val ink = remember { Animatable(0f) }
    var inkTouch by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(interaction, pressInk) {
        if (!pressInk) return@LaunchedEffect
        interaction.interactions.collect { event ->
            // Só um dedo novo com a tinta já fora da tela muda o ponto de
            // nascimento: trocar o ponto com o disco na tela daria um pulo.
            if (event is PressInteraction.Press && ink.value == 0f) {
                inkTouch = event.pressPosition
            }
        }
    }
    LaunchedEffect(pressed, pressInk) {
        if (!pressInk) return@LaunchedEffect
        if (pressed) {
            ink.animateTo(1f, tween(PRESS_INK_SPREAD_MS, easing = PRESS_INK_EASING))
        } else if (ink.value > 0f) {
            ink.animateTo(0f, tween(PRESS_INK_DRAIN_MS, easing = PRESS_INK_EASING))
        }
    }
    // O aperto do botão: o círculo encolhe um fio enquanto o dedo está nele.
    // Entra rápido numa mola firme e volta na mola mais lenta e macia, como no
    // Mornye — o toque gruda e relaxa, em vez de ir e voltar iguais.
    // pressSqueeze = 1f desliga; com pressJelly = true ele nem é lido, porque a
    // base vira 1 e quem responde ao toque é a gelatina.
    val pressScale = remember { Animatable(1f) }
    LaunchedEffect(pressed, pressSqueeze) {
        if (pressed) {
            pressScale.animateTo(pressSqueeze, spring(dampingRatio = 0.6f, stiffness = 900f))
        } else {
            pressScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f))
        }
    }
    // A gelatina do toque: o círculo incha sob o dedo, estica na direção do
    // arrasto, afina no eixo cruzado e desliza até 3dp atrás do dedo. Mola
    // 0,25/500, elástica de propósito: é o wobble que faz parecer gelatina.
    // Com pressJelly = false nada disto roda e o botão fica como era.
    val jelly = remember { Animatable(0f) }
    var jellyOrigin by remember { mutableStateOf(Offset.Zero) }
    var jellyDrag by remember { mutableStateOf(Offset.Zero) }
    // O toque rápido assume a gelatina no solto: enquanto tapJellyRun for
    // true, os efeitos ligados ao pressed não devolvem a gelatina nem
    // disparam o pulso da troca. O token invalida o finally de uma
    // sequência antiga quando um toque novo começa antes de ela terminar.
    // A sequência roda num LaunchedEffect: dentro do awaitPointerEventScope
    // do pointerInput só se pode chamar suspensas do escopo restrito dele.
    var tapJellyRequest by remember { mutableStateOf(0) }
    var tapJellyRun by remember { mutableStateOf(false) }
    var tapJellyToken by remember { mutableStateOf(0) }
    LaunchedEffect(pressed, pressJelly) {
        if (!pressJelly) return@LaunchedEffect
        if (tapJellyRun) return@LaunchedEffect
        jelly.animateTo(
            targetValue = if (pressed) 1f else 0f,
            animationSpec = spring(
                dampingRatio = PRESS_JELLY_DAMPING,
                stiffness = PRESS_JELLY_STIFFNESS,
            ),
        )
    }
    // A sequência do toque rápido: cresce na mola do aperto, segura no pico por
    // no máximo PRESS_TAP_HOLD_MS e volta. Cada toque novo reinicia o efeito e
    // cancela o anterior; o token evita que o finally do cancelado zere o run
    // do toque que acabou de começar.
    LaunchedEffect(tapJellyRequest) {
        if (tapJellyRequest == 0) return@LaunchedEffect
        val token = tapJellyToken
        try {
            withTimeoutOrNull(PRESS_TAP_HOLD_MS) {
                jelly.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = PRESS_JELLY_DAMPING,
                        stiffness = PRESS_JELLY_STIFFNESS,
                    ),
                )
            }
            jelly.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = PRESS_JELLY_DAMPING,
                    stiffness = PRESS_JELLY_STIFFNESS,
                ),
            )
        } finally {
            if (tapJellyToken == token) tapJellyRun = false
        }
    }
    // O pulso da troca: no quadro em que o glifo troca, a mola sai do zero com
    // velocidade -2,2, então o círculo afunda uns 6,6% e volta passando uns
    // 1,8% acima, parado em meio segundo. O wasPressed existe para o pulso não
    // disparar na primeira composição da tela, antes de qualquer toque.
    val pulse = remember { Animatable(0f) }
    var wasPressed by remember { mutableStateOf(false) }
    LaunchedEffect(pressed, pressJelly) {
        if (!pressJelly) return@LaunchedEffect
        if (pressed) {
            // Um toque novo zera o pulso do anterior em vez de somar dois.
            wasPressed = true
            pulse.snapTo(0f)
        } else if (wasPressed) {
            wasPressed = false
            // No toque rápido o pulso da troca não entra: quem mexe o
            // círculo é a sequência da gelatina.
            if (!tapJellyRun) {
                pulse.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = PRESS_PULSE_DAMPING,
                        stiffness = PRESS_PULSE_STIFFNESS,
                    ),
                    initialVelocity = PRESS_PULSE_LAUNCH,
                )
            }
        }
    }
    // O diâmetro com outro nome: dentro do graphicsLayer o `size` do escopo não
    // existe e o parâmetro do composable ficaria na sombra.
    val buttonSize = size
    Box(
        modifier = modifier
            .size(size)
            // Só olha o dedo para a gelatina: o toque segue inteiro para o clickable.
            .pointerInput(pressJelly, tapJelly, enabled) {
                if (!enabled || (!pressJelly && !tapJelly)) return@pointerInput
                var downAt = 0L
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        if (change.pressed && !change.previousPressed) {
                            jellyOrigin = change.position
                            jellyDrag = Offset.Zero
                            downAt = change.uptimeMillis
                            tapJellyToken += 1
                            tapJellyRun = false
                        } else if (change.pressed) {
                            jellyDrag = change.position - jellyOrigin
                        } else if (change.previousPressed) {
                            // Dedo levantou, ou o gesto foi cancelado: o up e
                            // o cancel chegam com pressed=false e
                            // previousPressed=true.
                            val heldMs = change.uptimeMillis - downAt
                            if (tapJelly && pressJelly && heldMs < PRESS_TAP_MAX_MS) {
                                // Toque rápido: o aperto mal começou. Completa
                                // a sequência do aperto na mola do #58 — cresce
                                // até passar do pico e só então volta — em vez
                                // de o solto cortar o crescimento.
                                jellyDrag = Offset.Zero
                                tapJellyToken += 1
                                tapJellyRun = true
                                tapJellyRequest += 1
                            }
                        }
                    }
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
            ) {
                haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                onClick()
            }
            // Offscreen para que o desenho abaixo recorte o círculo, não a página atrás dele.
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                // A base: com a gelatina ligada é 1 — no protótipo o aperto que
                // encolhe não se aplica quando a gelatina está ligada. Sem ela,
                // é o aperto de sempre, e a página de artista não muda.
                val base = if (pressJelly) 1f else pressScale.value
                val diameter = buttonSize.toPx()
                // O inchaço: 10% do diâmetro, entre 2dp e 5dp. No botão de 56dp
                // dá 5dp, uns 8,9% — no protótipo, com o círculo de 156px, os
                // mesmos 5px eram 3,2%, então aqui a proporção é maior.
                val gel = if (pressJelly) jelly.value.coerceAtLeast(0f) else 0f
                val swell =
                    (diameter * 0.10f).coerceIn(2.dp.toPx(), 5.dp.toPx()) *
                        gel * PRESS_JELLY_INTENSITY
                // O arrasto do dedo: 40dp para chegar ao máximo, preso em -1..1.
                val leanX = if (pressJelly) {
                    (jellyDrag.x / PRESS_JELLY_DRAG_SPAN.toPx()).coerceIn(-1f, 1f)
                } else {
                    0f
                }
                val leanY = if (pressJelly) {
                    (jellyDrag.y / PRESS_JELLY_DRAG_SPAN.toPx()).coerceIn(-1f, 1f)
                } else {
                    0f
                }
                // O pulso da troca, em cima de tudo: 1 + o valor da mola.
                val beat = 1f + pulse.value
                scaleX = base * beat * (1f + swell / diameter +
                    (abs(leanX) * 0.05f - abs(leanY) * 0.025f) * gel * PRESS_JELLY_INTENSITY)
                scaleY = base * beat * (1f + swell / diameter +
                    (abs(leanY) * 0.05f - abs(leanX) * 0.025f) * gel * PRESS_JELLY_INTENSITY)
                translationX = leanX * PRESS_JELLY_SLIDE.toPx() * gel * PRESS_JELLY_INTENSITY
                translationY = leanY * PRESS_JELLY_SLIDE.toPx() * gel * PRESS_JELLY_INTENSITY
            }
            // O recorte vem DEPOIS da camada, não antes: assim ele cresce e
            // encolhe junto com o botão. Antes dela, o clip de 56dp cortava
            // exatamente o que a gelatina cresce, e o inchaço não aparecia.
            .clip(CircleShape)
            .drawWithContent {
                drawCircle(containerColor)
                // A tinta do toque: nasce onde o dedo encostou e cresce até a
                // borda mais distante do círculo, então no centro ela chega ao
                // raio (28dp) e encostada na borda chega ao diâmetro (56dp) —
                // nos dois casos cobrindo o botão inteiro. Desenhada aqui, antes
                // do glifo, para o BlendMode.Clear do símbolo furar a tinta
                // também e o recorte do ícone continuar intacto.
                if (pressInk) {
                    val spread = ink.value
                    if (spread > 0f) {
                        val circleCenter = Offset(this.size.width / 2f, this.size.height / 2f)
                        val touch = if (inkTouch == Offset.Unspecified) circleCenter else inkTouch
                        val reach = this.size.minDimension / 2f + (touch - circleCenter).getDistance()
                        val overWhite = containerColor.luminance() >= 0.5f
                        drawCircle(
                            color = (if (overWhite) Color.Black else Color.White).copy(
                                alpha = (if (overWhite) {
                                    PRESS_INK_OVER_WHITE_ALPHA
                                } else {
                                    PRESS_INK_OVER_BLACK_ALPHA
                                }) * spread,
                            ),
                            radius = (reach + 1f) * spread,
                            center = touch,
                        )
                    }
                }
                val box = this.size.minDimension * iconScale
                val unit = box / 24f
                val origin = Offset((this.size.width - box) / 2f, (this.size.height - box) / 2f)
                val centerX = origin.x + 12f * unit
                val centerY = origin.y + 12f * unit
                val glyphColor = iconColor ?: Color.Black
                val glyphBlendMode = if (iconColor == null) BlendMode.Clear else BlendMode.SrcOver
                // Nos extremos o desenho é o de sempre, bit a bit: triângulo
                // com traço arredondado de um lado, barras de ponta redonda
                // do outro. Entre eles, o morph interpola as silhuetas
                // desses mesmos desenhos (ver playCircleMorphContours), na
                // mesma camada offscreen, então o recorte vazado segue
                // recorte durante a transformação inteira.
                // Sem morph, o progresso é o extremo assentado do estado:
                // os ramos de baixo desenham o mesmo de sempre.
                val progress = morph?.first?.shownProgress()
                    ?: if (isPlaying) 1f else 0f
                when {
                    progress <= 0f -> {
                        val playLeftX = 13f + (6.8f - 13f) * playScale
                        val playTipX = 13f + (19.2f - 13f) * playScale
                        val playTopY = 12f + (4.8f - 12f) * playScale
                        val playBottomY = 12f + (19.2f - 12f) * playScale
                        val triangle = Path().apply {
                            moveTo(origin.x + playLeftX * unit, origin.y + playTopY * unit)
                            lineTo(origin.x + playTipX * unit, origin.y + 12f * unit)
                            lineTo(origin.x + playLeftX * unit, origin.y + playBottomY * unit)
                            close()
                        }
                        drawPath(triangle, glyphColor, blendMode = glyphBlendMode)
                        // Mantém o mesmo traço arredondado do triângulo original.
                        drawPath(
                            triangle,
                            glyphColor,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 2f * unit * playScale,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round,
                            ),
                            blendMode = glyphBlendMode,
                        )
                    }
                    progress >= 1f -> {
                        val pauseStroke = 3.6f * unit * pauseScale
                        val pauseTop = centerY - 5.4f * unit * pauseScale
                        val pauseBottom = centerY + 5.4f * unit * pauseScale
                        val pauseLeftX = centerX - 3.5f * unit * pauseScale
                        val pauseRightX = centerX + 3.5f * unit * pauseScale
                        drawLine(
                            color = glyphColor,
                            start = Offset(pauseLeftX, pauseTop),
                            end = Offset(pauseLeftX, pauseBottom),
                            strokeWidth = pauseStroke,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            blendMode = glyphBlendMode,
                        )
                        drawLine(
                            color = glyphColor,
                            start = Offset(pauseRightX, pauseTop),
                            end = Offset(pauseRightX, pauseBottom),
                            strokeWidth = pauseStroke,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            blendMode = glyphBlendMode,
                        )
                    }
                    else -> {
                        // Progresso entre os extremos só existe com morph
                        // registrado; sem ele este ramo não é alcançado.
                        morph?.second?.let { contours ->
                            withTransform({
                                translate(origin.x, origin.y)
                                scale(unit, unit, Offset.Zero)
                            }) {
                                drawPlayPauseMorph(
                                    contours = contours,
                                    scratch = morphScratch,
                                    progress = progress,
                                    color = glyphColor,
                                    blendMode = glyphBlendMode,
                                )
                            }
                        }
                    }
                }
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {}
}

/**
 * Small circular icon-only button — Shuffle and its partner either side of
 * Play, on both the release and the artist page. A light veil with a hairline
 * edge, Apple's look for these, rather than the dark glass.
 */
@Composable
private fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    haptic: Haptic = Haptic.Tap,
    size: Dp = 50.dp,
    /**
     * False greys the button out and stops it taking taps, for an action the
     * page offers but this user can't take — a guest's Add or Subscribe.
     * Dimmed rather than dropped, so the row keeps its shape.
     */
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val buttonTint = contentColor ?: MaterialTheme.colorScheme.onSurface
    val buttonFill = containerColor ?: Color.White.copy(alpha = LIGHT_FILL_ALPHA)
    val buttonEdge = if (containerColor == null) {
        Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA)
    } else {
        buttonTint.copy(alpha = 0.30f)
    }
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else DISABLED_ACTION_ALPHA)
            .clip(CircleShape)
            .background(buttonFill, CircleShape)
            // The glass rim the floating bars wear, with Liquid Glass on. Rim
            // only: over the page's flat tint a blurred fill would look the same.
            .liquidGlassRim(CircleShape)
            .border(1.dp, buttonEdge, CircleShape)
            .clickable(enabled = enabled) {
                haptics.play(haptic)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = buttonTint,
            modifier = Modifier.size(size * 0.44f),
        )
    }
}

/** "1.2M subscribers" and "3.4M monthly listeners", off the artist header. */
@Composable
private fun ArtistStatsRow(
    subscriberCountText: String?,
    monthlyListenerCount: String?,
    palette: ArtworkPalette,
) {
    // Stacked and left-aligned with the text under it, since this now sits in
    // the About section rather than across the header.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ARTIST_CONTENT_GUTTER, end = ARTIST_CONTENT_GUTTER, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        // YouTube's own count text already reads "1.2M subscribers" in full,
        // so only the number is kept and the label re-said in the app's own
        // words — the one way to fit both stats on one line on a narrow
        // screen without either wrapping into two.
        subscriberCountText?.let {
            StatChip(
                icon = Icons.Rounded.Person,
                text = stringResource(R.string.subscribers, it.substringBefore(' ')),
                palette = palette,
            )
        }
        monthlyListenerCount?.let {
            StatChip(
                icon = Icons.Rounded.GraphicEq,
                text = stringResource(R.string.monthly_listeners, it.substringBefore(' ')),
                palette = palette,
            )
        }
    }
}

@Composable
private fun StatChip(icon: ImageVector, text: String, palette: ArtworkPalette) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .lightweightLiquidGlass(
                shape = CircleShape,
                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onBackgroundVariant,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = palette.onBackgroundVariant,
        )
    }
}

/**
 * YouTube's own editorial note for a release or an artist, collapsed to a
 * few lines with a tap to read the rest — the same "About" block Apple
 * Music and YouTube Music itself show under the header.
 *
 * Whether there's anything to expand is only knowable once the text has
 * been laid out at the collapsed line count, so the "More" toggle is held
 * back until that measurement says the clipped text actually lost
 * something — otherwise a two-line bio would show a toggle with nothing
 * behind it to reveal.
 */
/** "Signed by **Name**" — the artist's name in bold, whatever order the language puts it in. */
@Composable
private fun SignedByCaption(
    name: String,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    val signed = stringResource(R.string.signed_by, name)
    val nameAt = signed.indexOf(name)
    Text(
        text = buildAnnotatedString {
            append(signed)
            if (nameAt >= 0) {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), nameAt, nameAt + name.length)
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        color = palette.onBackground.copy(alpha = 0.8f),
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * The handwritten signature with its signed-by line, closing the About section of an artist whose
 * header already carries Apple's title logo.
 */
@Composable
private fun AboutSignature(
    signature: ArtistSignature,
    name: String,
    palette: ArtworkPalette,
    horizontalPadding: Dp,
) {
    val context = LocalPlatformContext.current
    val isSvg = signature.format == "svg"
    val aspect = signature.aspect.coerceIn(0.4f, 6f)
    val request = remember(signature.imageUrl) {
        ImageRequest.Builder(context).data(signature.imageUrl).apply {
            if (isSvg) {
                size(SVG_DECODE_WIDTH, (SVG_DECODE_WIDTH / aspect).roundToInt())
            } else {
                size(coil3.size.Size.ORIGINAL)
                transformations(SignatureInkTransformation)
            }
        }.build()
    }
    var loaded by remember(signature.imageUrl) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
        horizontalAlignment = Alignment.Start,
    ) {
        AsyncImage(
            model = request,
            contentDescription = name,
            contentScale = ContentScale.Fit,
            colorFilter = if (isSvg) ColorFilter.tint(Color.White) else null,
            onState = { if (it is AsyncImagePainter.State.Success) loaded = true },
            modifier = Modifier
                .padding(top = 20.dp, bottom = 6.dp)
                .height(ABOUT_LOGO_HEIGHT)
                .aspectRatio(aspect),
        )
        if (loaded) SignedByCaption(name = name, palette = palette, textAlign = TextAlign.Start)
    }
}

/**
 * #245: a descrição abre e recolhe numa mola só, como água no vidro.
 *
 * Um conteúdo só (o #179 já tinha tirado a troca de dois textos): o texto
 * inteiro com os parágrafos e o rodapé, medido sempre sem teto de altura.
 * Quem viaja é uma fração 0→1 animada pela mola do layout do app (0,85/380)
 * e ela manda em tudo ao mesmo tempo:
 *  - a altura da janela (colapsada = exatamente as duas primeiras linhas,
 *    aberta = o texto todo), sem animateContentSize por baixo;
 *  - o degradê da ponta da segunda linha: a largura é a de sempre (#208,
 *    28dp, morrendo 10dp antes do MAIS) e o que anda é o alfa da cauda
 *    (1 − fração), sem multiplicar a linha inteira — era esse alfa global
 *    do DstIn no #208 que apagava a segunda linha por um instante e dava a
 *    piscada preta ao fechar;
 *  - o MAIS (alfa = 1 − fração, desliza 8dp) e o MENOS (entra com o mesmo
 *    fade no pé), com o mesmo TextStyle;
 *  - o fade do texto revelado: o trecho abaixo das duas linhas entra com
 *    alfa = fração, a borda de baixo da caixa que cresce tem 18dp de
 *    degradê vertical (DstIn) em vez de cortar a linha a seco, e os
 *    parágrafos depois do primeiro (e o rodapé) deslizam 6dp.
 * Com "Reduzir animação" tudo salta para o estado final no mesmo quadro.
 *
 * Segurar o texto não faz nada: o toque é um detectTapGestures com
 * onLongPress vazio e sem indicação (o preto ao segurar era o indication
 * padrão do Modifier.clickable, não seleção), e o Text continua um Text
 * comum, sem SelectionContainer — sem sombra, sem seleção e sem alça.
 *
 * Recolhida, o MAIS fica na segunda linha e a ponta dela se apaga antes do
 * rótulo (#208). MAIS e MENOS usam o mesmo TextStyle (#245: 13sp SemiBold).
 */
private val DESCRIPTION_PARAGRAPH_GAP = 16.dp
/** #208: largura do degradê que apaga a ponta da última linha visível. */
private val DESCRIPTION_MORE_FADE = 28.dp
/** #208: folga entre o fim do degradê e o MAIS (que é alinhado à direita). */
private val DESCRIPTION_MORE_GAP = 10.dp
/** #245: degradê vertical na borda de baixo enquanto a altura viaja. */
private val DESCRIPTION_BOTTOM_FADE = 18.dp
/** #245: deslize sutil dos parágrafos revelados. */
private val DESCRIPTION_REVEAL_SLIDE = 6.dp

@Composable
internal fun AlbumEditorialDescription(
    text: String,
    palette: ArtworkPalette,
    horizontalPadding: Dp,
    descriptionFontWeight: FontWeight?,
    moreFontWeight: FontWeight?,
    /** Estilo do corpo; null mantém bodyLarge (16sp). O álbum passa 15,5sp SemiBold. */
    descriptionStyle: TextStyle? = null,
    /** #208: estilo do MAIS e do MENOS; null mantém o corpo. O álbum passa 13sp SemiBold. */
    moreStyle: TextStyle? = null,
    /** Com toque, o texto abre a edição em vez de abrir e recolher. */
    editable: (() -> Unit)? = null,
    /** #241: respiro de cima; 8dp mantém todo o resto igual. O álbum passa 0dp. */
    topPadding: Dp = 8.dp,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    // O mesmo gesto de sempre, só que entregue a quem edita quando há edição.
    fun toggle() {
        if (editable != null) editable.invoke() else expanded = !expanded
    }
    // #245: o toque da descrição é só toque. Sem indicação (o realce preto
    // ao segurar era o indication padrão do Modifier.clickable, não seleção)
    // e com o toque longo consumido por detectTapGestures, que não dispara o
    // onTap ao soltar: segurar não faz nada — nem sombra, nem seleção, nem
    // alça. O Text continua um Text comum, sem SelectionContainer.
    fun Modifier.descriptionTap(enabled: Boolean, onTap: () -> Unit): Modifier {
        if (!enabled) return this
        return this
            .semantics {
                onClick {
                    onTap()
                    true
                }
            }
            .pointerInput(enabled, editable) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = {},
                )
            }
    }
    // The credit rides at the end of the last paragraph in the raw text;
    // lift it out so the expanded footer can set it on the same line as
    // the collapse control instead of leaving two half-empty rows.
    val sourceSuffix = "\n\nFonte: Wikipedia"
    val hasSource = text.endsWith(sourceSuffix)
    val paragraphs = remember(text) {
        (if (hasSource) text.removeSuffix(sourceSuffix) else text).albumEditorialParagraphs()
    }
    val collapsedText = remember(paragraphs) { paragraphs.joinToString("\n\n") }
    val bodyStyle = descriptionStyle ?: MaterialTheme.typography.bodyLarge
    val bodyColor = descriptionStyle?.color?.takeIf { it != Color.Unspecified }
        ?: palette.onBackgroundVariant
    val bodyWeight = descriptionFontWeight ?: FontWeight.SemiBold
    // #245: um TextStyle só para MAIS e MENOS — mesmo tamanho e mesmo peso,
    // sem cor nem peso passados em separado em cada rótulo. O 13sp SemiBold
    // do #208 vive aqui e vale para os dois (a reserva da segunda linha mede
    // com este mesmo estilo).
    val toggleStyle = (moreStyle ?: bodyStyle).copy(
        fontWeight = moreFontWeight ?: FontWeight.SemiBold,
        color = palette.onBackground,
    )
    val moreLabel = stringResource(R.string.more).uppercase()
    val lessLabel = stringResource(R.string.less).uppercase()
    // #174/#179: com "Reduzir animação" (o interruptor do app, o mesmo que o #73 e
    // a Sobre a música leem) tudo é seco: o bloco muda de tamanho no mesmo quadro.
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // #245: 0 = recolhida; 1 = aberta. Uma mola só (a do layout do app,
    // 0,85/380) é a única fonte do movimento: altura, degradê da segunda
    // linha, MAIS, MENOS e o fade/deslize do texto revelado andam juntos.
    val expand = remember(text) { Animatable(0f) }
    LaunchedEffect(expanded, reduceMotion) {
        val target = if (expanded) 1f else 0f
        if (reduceMotion) {
            expand.snapTo(target)
        } else {
            // #283: um toque mais Apple - mola um pouco mais macia e com
            // leve assentamento, em vez da rigidez da mola de layout.
            expand.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f),
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(top = topPadding, bottom = 8.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val maxWidthPx = with(density) { maxWidth.roundToPx() }
            // #208: a faixa reservada à direita da última linha: a largura do
            // MAIS mais a folga, para o degradê terminar antes de o rótulo começar.
            val moreReservePx = remember(moreLabel, toggleStyle, maxWidth) {
                with(density) {
                    measurer.measure(
                        text = moreLabel,
                        style = toggleStyle,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        constraints = Constraints(maxWidth = maxWidthPx),
                    ).size.width + DESCRIPTION_MORE_GAP.roundToPx()
                }
            }
            // #163 (item 2), #179: a medida do recolhido decide, no primeiro
            // quadro, se há mais texto do que as duas primeiras linhas.
            val collapsedLayout = remember(
                collapsedText,
                maxWidth,
                bodyStyle,
                descriptionFontWeight,
            ) {
                with(density) {
                    measurer.measure(
                        text = collapsedText,
                        style = bodyStyle.copy(fontWeight = bodyWeight),
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        constraints = Constraints(maxWidth = maxWidthPx),
                    )
                }
            }
            val clipped = collapsedLayout.hasVisualOverflow
            // #179: a janela recolhida tem a altura exata das duas primeiras
            // linhas do texto aberto: as do primeiro parágrafo; se ele cabe
            // numa linha só, a segunda linha é a primeira do parágrafo
            // seguinte, depois do vão de 16dp entre parágrafos.
            // #208: além da altura recolhida, guarda onde a segunda linha começa
            // (o degradê só apaga essa linha, nunca a primeira).
            val collapsedMetrics = remember(
                paragraphs,
                maxWidth,
                bodyStyle,
                descriptionFontWeight,
            ) {
                with(density) {
                    val style = bodyStyle.copy(fontWeight = bodyWeight)
                    val first = measurer.measure(
                        text = paragraphs.firstOrNull().orEmpty(),
                        style = style,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Clip,
                        constraints = Constraints(maxWidth = maxWidthPx),
                    )
                    if (first.lineCount < 2 && paragraphs.size > 1) {
                        val next = measurer.measure(
                            text = paragraphs[1],
                            style = style,
                            maxLines = 1,
                            softWrap = true,
                            overflow = TextOverflow.Clip,
                            constraints = Constraints(maxWidth = maxWidthPx),
                        )
                        val topPx = first.size.height +
                            DESCRIPTION_PARAGRAPH_GAP.roundToPx()
                        (topPx + next.size.height) to topPx.toFloat()
                    } else {
                        val top = if (first.lineCount >= 2) first.getLineTop(1) else 0f
                        first.size.height to top
                    }
                }
            }
            val collapsedPx = collapsedMetrics.first
            val collapsedPxF = collapsedPx.toFloat()
            val secondLineTopPx = collapsedMetrics.second
            val secondLineHeightPx = (collapsedPxF - secondLineTopPx).coerceAtLeast(0f)
            val collapsedHeight = with(density) { collapsedPx.toDp() }
            Box(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // #208/#245: a máscara de alfa continua sendo um DstIn
                        // de verdade (camada Offscreen), para qualquer fundo
                        // atrás do texto continuar aparecendo.
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (!clipped) return@drawWithContent
                            val fraction = expand.value.coerceIn(0f, 1f)
                            // 1) #208/#245/#269: ponta da segunda linha, antes
                            // do MAIS. O DstIn só começa em fadeStart; a parte
                            // esquerda da linha nunca é multiplicada por alfa
                            // (era isso que a apagava por um instante e dava a
                            // piscada preta ao fechar no #208). A rampa vai de
                            // 1 (mantém) até `fraction` em fadeEnd e fica nesse
                            // valor até a borda: recolhida (fraction 0) apaga a
                            // cauda toda 10dp antes do MAIS, aberta não toca em
                            // nada, e no meio o texto sob o MAIS e o MAIS
                            // (alfa 1 - fração) cruzam em fade.
                            if (secondLineHeightPx > 0f && fraction < 1f) {
                                val fade = DESCRIPTION_MORE_FADE.toPx()
                                val fadeEnd = (size.width - moreReservePx).coerceAtLeast(0f)
                                val fadeStart = (fadeEnd - fade).coerceAtLeast(0f)
                                if (fadeEnd > 0f && size.width > fadeStart) {
                                    val width = size.width - fadeStart
                                    val tailAlpha = fraction
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0f to Color.Black,
                                                ((fadeEnd - fadeStart) / width)
                                                    .coerceIn(0f, 1f) to
                                                    Color.Black.copy(alpha = tailAlpha),
                                                1f to Color.Black.copy(alpha = tailAlpha),
                                            ),
                                            startX = fadeStart,
                                            endX = size.width,
                                        ),
                                        topLeft = Offset(fadeStart, secondLineTopPx),
                                        size = size.copy(width = width, height = secondLineHeightPx),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                            }
                            // 2) #245: o texto que entra aparece em fade: o
                            // trecho abaixo das duas linhas é multiplicado por
                            // `fraction`; a primeira e a segunda linha ficam
                            // de fora (nada de piscada nelas).
                            val boxHeight = size.height
                            val extraPx = boxHeight - collapsedPxF
                            if (fraction < 1f && extraPx > 0.5f) {
                                drawRect(
                                    color = Color.Black,
                                    topLeft = Offset(0f, collapsedPxF),
                                    size = size.copy(height = extraPx),
                                    alpha = fraction,
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            // 3) #245: enquanto a caixa viaja, a borda de baixo
                            // é macia: 18dp de degradê vertical apaga a linha
                            // que está entrando em vez de cortá-la a seco.
                            // Parado (recolhida ou aberta) o degradê some.
                            if (fraction > 0f && fraction < 1f && extraPx > 0.5f) {
                                val fadeH = minOf(DESCRIPTION_BOTTOM_FADE.toPx(), extraPx)
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Black, Color.Transparent),
                                        startY = boxHeight - fadeH,
                                        endY = boxHeight,
                                    ),
                                    topLeft = Offset(0f, boxHeight - fadeH),
                                    size = size.copy(height = fadeH),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                        // #245: a janela que recorta. O conteúdo é medido
                        // sempre inteiro (sem teto de altura) e a altura
                        // reportada é a de agora: entre a recolhida (duas
                        // linhas exatas) e a completa, pela mesma mola que
                        // move o resto — uma animação só, nada de
                        // animateContentSize por baixo.
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(
                                constraints.copy(
                                    minHeight = 0,
                                    maxHeight = Constraints.Infinity,
                                ),
                            )
                            val fullPx = placeable.height
                            val target = if (!clipped) {
                                fullPx
                            } else {
                                val fraction = expand.value.coerceIn(0f, 1f)
                                collapsedPx +
                                    ((fullPx - collapsedPx).coerceAtLeast(0) * fraction)
                                        .roundToInt()
                            }
                            layout(
                                width = placeable.width,
                                height = target.coerceIn(
                                    constraints.minHeight,
                                    constraints.maxHeight,
                                ),
                            ) {
                                placeable.place(0, 0)
                            }
                        },
                ) {
                    paragraphs.forEachIndexed { index, paragraph ->
                        Text(
                            text = paragraph,
                            // A Wikipedia lead paragraph runs long; the wider
                            // paragraph gap is what keeps it from reading as one
                            // unbroken wall.
                            style = bodyStyle,
                            fontWeight = bodyWeight,
                            color = bodyColor,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                // #245: os parágrafos depois do primeiro
                                // entram com um deslize sutil de 6dp junto
                                // com o fade do trecho revelado.
                                .graphicsLayer {
                                    val p = if (clipped) {
                                        expand.value.coerceIn(0f, 1f)
                                    } else {
                                        1f
                                    }
                                    translationY = if (index > 0) {
                                        (1f - p) * DESCRIPTION_REVEAL_SLIDE.toPx()
                                    } else {
                                        0f
                                    }
                                }
                                .padding(
                                    bottom = if (index < paragraphs.lastIndex) {
                                        DESCRIPTION_PARAGRAPH_GAP
                                    } else {
                                        0.dp
                                    },
                                )
                                .descriptionTap(enabled = clipped || editable != null) {
                                    toggle()
                                },
                        )
                    }
                    if (hasSource) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .graphicsLayer {
                                    val p = if (clipped) {
                                        expand.value.coerceIn(0f, 1f)
                                    } else {
                                        1f
                                    }
                                    translationY = (1f - p) * DESCRIPTION_REVEAL_SLIDE.toPx()
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Fonte: Wikipedia",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = bodyColor.copy(alpha = 0.75f),
                            )
                            Text(
                                text = lessLabel,
                                style = toggleStyle,
                                modifier = Modifier
                                    .graphicsLayer {
                                        // O MENOS entra só no fim da abertura,
                                        // com um fade curto, sem deslizar.
                                        val p = if (clipped) {
                                            expand.value.coerceIn(0f, 1f)
                                        } else {
                                            1f
                                        }
                                        alpha = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
                                    }
                                    .descriptionTap(enabled = expanded) { expanded = false }
                                    .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .graphicsLayer {
                                    val p = if (clipped) {
                                        expand.value.coerceIn(0f, 1f)
                                    } else {
                                        1f
                                    }
                                    translationY = (1f - p) * DESCRIPTION_REVEAL_SLIDE.toPx()
                                },
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = lessLabel,
                                style = toggleStyle,
                                modifier = Modifier
                                    .graphicsLayer {
                                        val p = if (clipped) {
                                            expand.value.coerceIn(0f, 1f)
                                        } else {
                                            1f
                                        }
                                        alpha = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
                                    }
                                    .descriptionTap(enabled = expanded) { expanded = false }
                                    .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                            )
                        }
                    }
                }
                // #179: recolhido, o toque em qualquer ponto das duas linhas abre
                // (o mesmo gesto do MAIS); aberto, quem recolhe é o texto.
                if (clipped && !expanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(collapsedHeight)
                            .descriptionTap(enabled = true) { toggle() },
                    )
                }
                if (clipped) {
                    // O MAIS continua na segunda linha, no canto de baixo à
                    // direita, preso às duas linhas recolhidas mesmo enquanto o
                    // bloco abre: some com um fade curto ao abrir e volta ao
                    // recolher. #208: o texto atrás dele já foi
                    // apagado pela máscara da segunda linha. #245: alfa e
                    // deslize andam na mesma mola do bloco, e o rótulo usa o
                    // mesmo toggleStyle do MENOS.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .height(collapsedHeight),
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    // O rótulo some cedo e sem deslizar: preso à
                                    // mola do bloco, ele balançava enquanto o
                                    // texto abria.
                                    val p = expand.value.coerceIn(0f, 1f)
                                    alpha = (1f - p * 3f).coerceIn(0f, 1f)
                                }
                                .height(28.dp),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            Text(
                                text = moreLabel,
                                style = toggleStyle,
                                modifier = Modifier
                                    .padding(start = DESCRIPTION_MORE_GAP)
                                    .descriptionTap(enabled = !expanded) { toggle() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AboutSection(
    title: String,
    text: String?,
    palette: ArtworkPalette,
    horizontalPadding: Dp = ABOUT_GUTTER,
    showTitle: Boolean = true,
    /** #208: o fio de cima, entre os botões e a descrição; a Apple só tem o de baixo. */
    topDivider: Boolean = true,
    descriptionFontWeight: FontWeight? = null,
    moreFontWeight: FontWeight? = null,
    /** Estilo do corpo; null mantém bodyLarge (16sp). O álbum passa 15,5sp SemiBold. */
    descriptionStyle: TextStyle? = null,
    /** #208: estilo do MAIS e do MENOS; null mantém o corpo. */
    moreStyle: TextStyle? = null,
    /**
     * O toque que edita o texto, no lugar do abrir e recolher. Null na página;
     * a página de informações passa o dela.
     */
    editable: (() -> Unit)? = null,
    /** #241: repassado ao AlbumEditorialDescription; 8dp mantém todo o resto igual. */
    descriptionTopPadding: Dp = 8.dp,
    /** Drawn under the text. */
    stats: (@Composable () -> Unit)? = null,
    /** Drawn last, under the stats. */
    footer: (@Composable () -> Unit)? = null,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    var clipped by remember(text) { mutableStateOf(false) }
    Column {
        if (showTitle) Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 2.dp,
                bottom = 6.dp,
            ),
        )
        if (text != null) {
            if (!showTitle) {
                // #208: a descrição tem só o fio de baixo (o que a separa da
                // tracklist); o de cima, entre os botões e o texto, sai.
                if (topDivider) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        thickness = 1.dp,
                        color = palette.divider,
                    )
                }
                AlbumEditorialDescription(
                    text = text,
                    palette = palette,
                    horizontalPadding = horizontalPadding,
                    descriptionFontWeight = descriptionFontWeight,
                    moreFontWeight = moreFontWeight,
                    descriptionStyle = descriptionStyle,
                    moreStyle = moreStyle,
                    editable = editable,
                    topPadding = descriptionTopPadding,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    thickness = 1.dp,
                    color = palette.divider,
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight. Medium,
                    color = palette.onBackgroundVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow. Ellipsis,
                    onTextLayout = { result -> if (!expanded) clipped = result.hasVisualOverflow },
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .padding(horizontal = horizontalPadding)
                        .let { m -> if (clipped || expanded) m.clickable { expanded = !expanded } else m },
                )
                if (clipped || expanded) {
                    // #280: o MENOS/MAIS no mesmo estilo do MAIS da descrição
                    // editorial (13sp SemiBold na cor da página), não labelLarge
                    // no acento - os dois têm que ter o mesmo tamanho.
                    Text(
                        text = stringResource(if (expanded) R.string.less else R.string.more).uppercase(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.onBackground,
                        modifier = Modifier
                            .padding(horizontal = horizontalPadding, vertical = 4.dp)
                            .clickable { expanded = !expanded },
                    )
                }
            }
        }
        if (stats != null) {
            Spacer(Modifier.height(if (text != null) 12.dp else 4.dp))
            stats()
        }
        footer?.invoke()
    }
}

@Composable
private fun SectionHeading(
    title: String,
    palette: ArtworkPalette,
    onShowAll: (() -> Unit)? = null,
    horizontalPadding: Dp = PAGE_GUTTER,
    titleFontWeight: FontWeight? = null,
    /** #207: respiro de cima; padrão 10dp = o de antes em todas as telas. */
    topPadding: Dp = 10.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = topPadding,
                bottom = 8.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = titleFontWeight,
            color = palette.onBackground,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onShowAll != null) {
            Text(
                text = stringResource(R.string.show_all),
                style = MaterialTheme.typography.titleSmall,
                color = palette.accent,
                modifier = Modifier
                    .clickable(onClick = onShowAll)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

/** Compact row used inside the artist song grid; no swipe, to keep the
 *  horizontal pager's gestures unambiguous. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactSongRow(
    song: Song,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    downloadedTint: Color? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.trackArtSize(48.dp, song.isVideo)) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .thumbnailBorder(RoundedCornerShape(7.dp))
                    .background(palette.elevated),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) palette.accent else palette.onBackground,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (downloadedTint != null) {
            DownloadedBadge(
                song.videoId,
                downloadedTint,
                icon = SfIcons.DownloadFill,
            )
        }
        RowMoreButton(onClick = onLongPress, tint = palette.onBackgroundVariant)
    }
}

/**
 * A row under "Suggested" — a track YouTube offers to round the playlist
 * out but that was never added. [onAdd] is the point of the row, so it gets
 * the trailing spot a track already on the playlist spends on "more"; the
 * long-press sheet is still one gesture away for anything else.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SuggestedSongRow(
    song: Song,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onAdd: () -> Unit,
    downloadedTint: Color? = null,
    artistMetadataChrome: Boolean = false,
    /** #185: superfície do E no modo chrome; null mantém o E de hoje. */
    badgeSurface: Color? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    albumPage: Boolean = false,
    /** #255: nome do artista na tintura única da página do álbum; null mantém o de hoje. */
    artistNameTint: Color? = null,
) {
    val suggestionActionColor = if (albumPage) palette.onBackground else palette.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(
                onClick = onClick,
                onLongClick = onLongPress,
                liftPadding = PaddingValues(
                    horizontal = if (albumPage) ABOUT_GUTTER else PAGE_GUTTER,
                ),
            )
            .padding(
                horizontal = if (albumPage) ABOUT_GUTTER else PAGE_GUTTER,
                vertical = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.trackArtSize(52.dp, song.isVideo)) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .thumbnailBorder(RoundedCornerShape(8.dp))
                    .background(palette.elevated),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            val chromeArtistColor = Color.White.copy(alpha = 0.55f)
            val artistColor = when {
                artistNameTint != null -> artistNameTint
                artistMetadataChrome -> chromeArtistColor
                else -> palette.onBackgroundVariant
            }
            val chromeModifier = if (artistMetadataChrome) {
                Modifier.additiveChrome(enabled = true)
            } else {
                Modifier
            }
            val titleColor = if (isCurrent && !albumPage) palette.accent else palette.onBackground
            val badgeChromeSurface = if (artistMetadataChrome) badgeSurface else null
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                badgeColor = if (artistMetadataChrome) (badgeChromeSurface ?: chromeArtistColor) else (badgeSurface ?: titleColor),
                badgeModifier = if (badgeChromeSurface != null) Modifier else chromeModifier,
                badgeLetterColor = badgeChromeSurface?.let { titleColor },
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = artistColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (artistMetadataChrome && artistNameTint == null) chromeModifier else Modifier,
            )
        }
        if (downloadedTint != null) {
            DownloadedBadge(
                song.videoId,
                downloadedTint,
                icon = SfIcons.DownloadFill,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(suggestionActionColor.copy(alpha = 0.16f))
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = stringResource(R.string.add_to_playlist),
                tint = suggestionActionColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * The newest release on an artist's shelves — an album, or a single or EP that
 * came out after it. Playlists, videos and related artists share these shelves
 * and are skipped: only an `MPRE…` browse id is a release.
 *
 * Newest by the year in the card's subtitle, which is all a shelf item says
 * about when. Ties and releases with no year keep YouTube's own order, which
 * lists albums first.
 */
private fun List<HomeShelf>.topRelease(): ShelfItem? =
    asSequence()
        .flatMap { it.items.asSequence() }
        .filter { it.browseId?.startsWith("MPRE") == true }
        .withIndex()
        .maxWithOrNull(
            compareBy<IndexedValue<ShelfItem>> { it.value.releaseYear() ?: 0 }
                .thenByDescending { it.index },
        )?.value

private val RELEASE_YEAR = Regex("""\b(19|20)\d{2}\b""")

private fun ShelfItem.releaseYear(): Int? =
    RELEASE_YEAR.find(subtitle)?.value?.toIntOrNull()

/** "Recent Single" and "Recent EP" where the card says so, otherwise "Recent Album". */
@androidx.annotation.StringRes
private fun ShelfItem.recentLabel(): Int {
    val kind = subtitle.lowercase()
    return when {
        kind.contains("single") -> R.string.recent_single
        Regex("""\bep\b""").containsMatchIn(kind) -> R.string.recent_ep
        else -> R.string.recent_album
    }
}

/**
 * The artist page's top-release card: sleeve, what it is and when, and its
 * title, in a squircle panel the width of the page.
 *
 * Proportioned off Apple Music's: a 24pt continuous corner, a 96pt sleeve 12pt
 * in from the edge, the text 12pt after it, and a 32pt add button 19pt in
 * from the end. The panel and its button are a light veil with a light
 * hairline, as Apple's containers read slightly white against the page.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopReleaseCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    /** Whether the album is in the library; null while that is still being read. */
    saved: Boolean?,
    /** Null hides the button. */
    onToggleSaved: (() -> Unit)?,
) {
    val shape = remember { RoundedCornerShape(TOP_RELEASE_CORNER).continuous() }
    // Concentric with the panel: its corner less the inset the sleeve sits at.
    val coverShape = remember { RoundedCornerShape(TOP_RELEASE_CORNER - TOP_RELEASE_INSET).continuous() }
    val haptics = rememberHaptics()
    val hasButton = onToggleSaved != null && saved != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ARTIST_CONTENT_GUTTER)
            .padding(bottom = 22.dp)
            // A light veil rather than the dark glass: Apple's containers read
            // slightly white against the page, and a dark panel reads as a hole.
            .clip(shape)
            .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), shape)
            .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), shape)
            .clip(shape)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(
                start = TOP_RELEASE_INSET,
                top = TOP_RELEASE_INSET,
                bottom = TOP_RELEASE_INSET,
                end = if (hasButton) 19.dp else TOP_RELEASE_INSET,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .size(96.dp)
                .clip(coverShape)
                .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_COVER_EDGE_ALPHA), coverShape)
                .background(palette.elevated),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            // The lines either side of the title in the player's secondary
            // treatment, the artist line's: the page's own colour, partly
            // transparent.
            val secondary = palette.onBackground.copy(alpha = TOP_RELEASE_SECONDARY_ALPHA)
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Faded out at the end of its last line, as the player's title is,
            // and set a little tighter than the scale for when it takes two.
            FadingText(
                text = item.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    lineHeight = TOP_RELEASE_TITLE_LINE_HEIGHT,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                ),
                color = palette.onBackground,
                maxLines = 2,
            )
            Text(
                text = stringResource(item.recentLabel()),
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
                maxLines = 1,
            )
        }
        if (onToggleSaved != null && saved != null) {
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA), CircleShape)
                    .clickable {
                        haptics.play(if (saved) Haptic.ToggleOff else Haptic.ToggleOn)
                        onToggleSaved()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (saved) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = stringResource(
                        if (saved) R.string.remove_from_library else R.string.add_to_library,
                    ),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

/** The top-release panel's continuous corner, and the inset its sleeve sits at. */
private val TOP_RELEASE_CORNER = 24.dp
private val TOP_RELEASE_INSET = 12.dp

/** The panel's secondary lines, at the player's artist line's strength. */
private const val TOP_RELEASE_SECONDARY_ALPHA = 0.55f

/** The panel's title on two lines: a little under titleLarge's natural 24sp. */
private val TOP_RELEASE_TITLE_LINE_HEIGHT = 22.sp

/** The white veil under Apple-style containers and their buttons. */
private const val LIGHT_FILL_ALPHA = 0.07f
/** A side button this user can't use — a guest's Add or Subscribe. */
private const val DISABLED_ACTION_ALPHA = 0.38f

/** Brighter than the default 0.15 hairlines, as on Apple Music's own card. */
private const val TOP_RELEASE_EDGE_ALPHA = 0.10f
private const val TOP_RELEASE_COVER_EDGE_ALPHA = 0.215f

// ---------------------------------------------------------------------------
// Subtítulo dos cards de uma fileira da página de álbum: só o artista.
// ---------------------------------------------------------------------------

/** O separador do subtítulo do card: "Álbum · Ariana Grande". */
private val CARD_SUBTITLE_DIVIDER = Regex("""\s*[·•|]\s*""")

/** Um ano sozinho no subtítulo — o que uma fileira "Mais de X" manda no card. */
private val CARD_SUBTITLE_YEAR = Regex("""(19|20)\d{2}""")

/**
 * Os prefixos que abrem uma fileira "Mais de <artista>", já sem acento e em
 * minúsculas. Fora desta lista a fileira não é reconhecida e o card fica
 * exatamente como veio — nenhuma exceção, nenhum texto inventado.
 */
private val MORE_BY_PREFIXES = listOf(
    "more by",   // inglês
    "mais de",   // português
    "mas de",    // espanhol ("Más de")
    "plus de",   // francês
    "mehr von",  // alemão
    "altro di",  // italiano
    "altro da",  // italiano, variante
)

/** Minúsculas e sem acento, para comparar prefixo de título traduzido. */
private fun String.foldedTitle(): String = Normalizer
    .normalize(trim(), Normalizer.Form.NFD)
    .replace(Regex("""\p{Mn}+"""), "")
    .lowercase(Locale.ROOT)

/**
 * O artista de uma fileira cujo título é "Mais de <artista>", ou null quando o
 * título não é dessa forma — "Outras versões", "Lançamentos para você", ou
 * qualquer idioma fora de [MORE_BY_PREFIXES].
 */
private fun moreByArtist(shelfTitle: String): String? {
    val title = shelfTitle.trim()
    if (title.isEmpty()) return null
    val prefix = MORE_BY_PREFIXES.firstOrNull { title.foldedTitle().startsWith(it) } ?: return null
    // Tirar acento não muda a contagem de caracteres, então o prefixo
    // normalizado mede o mesmo tanto no título original.
    return title.substring(prefix.length).trim().takeIf { it.isNotEmpty() }
}

/**
 * O subtítulo que um card de fileira mostra na página de álbum: só o artista.
 *
 *   "Álbum · Ariana Grande"   → "Ariana Grande"
 *   "Single · Say Now"        → "Say Now"
 *   "2026"                    → o artista da fileira ("Mais de Ariana Grande"
 *                               → "Ariana Grande"); sem essa fonte, fica "2026"
 *   "Álbum · Ariana Grande · 2026" → "Ariana Grande"
 *   "Ariana Grande"           → "Ariana Grande"
 *
 * Devolve [subtitle] sem mexer sempre que não há de onde tirar o artista.
 */
internal fun albumCardSubtitle(subtitle: String, shelfTitle: String): String {
    val trimmed = subtitle.trim()
    if (trimmed.isEmpty()) return subtitle
    val segments = trimmed.split(CARD_SUBTITLE_DIVIDER)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val last = segments.lastOrNull() ?: return subtitle
    // "Álbum · Ariana Grande": o último segmento é o artista.
    if (!CARD_SUBTITLE_YEAR.matches(last)) {
        return if (segments.size > 1) last else subtitle
    }
    // "Álbum · Ariana Grande · 2026": o ano fecha a linha, o artista é o de antes.
    if (segments.size > 2) {
        segments[segments.lastIndex - 1].takeIf { !CARD_SUBTITLE_YEAR.matches(it) }
            ?.let { return it }
    }
    // "2026" sozinho: só a fileira pode dizer quem é o artista.
    return moreByArtist(shelfTitle) ?: subtitle
}

/**
 * A fileira da página de álbum com altura fixa.
 *
 * O card da página de álbum encolhe até o texto (o artista fica colado no
 * título), então um título de duas linhas deixa o card uma linha mais alto que
 * o vizinho de uma. A LazyRow mede só os cards que estão à vista e fica com a
 * altura do mais alto deles: arrastando a fileira, um card alto entra, a
 * fileira cresce, e a seção de baixo sobe e desce junto.
 *
 * Aqui a fileira tem sempre a altura do card mais alto que ela pode ter, medida
 * num card de mentira que nunca é desenhado. O card continua com o artista
 * colado no título, e as seções de baixo ficam paradas.
 *
 * Fora da página de álbum não faz nada: o conteúdo é composto como é hoje.
 */
@Composable
private fun UniformShelfRow(
    uniform: Boolean,
    probe: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!uniform) {
        content()
        return
    }
    SubcomposeLayout { constraints ->
        // A fileira de verdade, medida como sempre: largura da tela, altura
        // livre.
        val row = subcompose("row", content).first().measure(constraints)
        // O card mais alto possível, medido com a largura do card.
        val tallest = subcompose("probe", probe).first()
            .measure(Constraints())
            .height
        layout(row.width, maxOf(row.height, tallest)) { row.place(0, 0) }
    }
}

/**
 * O card mais alto que uma fileira da página de álbum pode ter: capa quadrada,
 * o respiro de 8dp, o título em duas linhas e o subtítulo em uma.
 *
 * Nunca é desenhado, só medido pela UniformShelfRow. Espelha as partes do
 * SectionCard (mesma largura, mesmo respiro, mesmos estilos); se o card mudar
 * de medida, este muda junto.
 */
@Composable
private fun AlbumShelfCardProbe() {
    Column(Modifier.width(SHELF_CARD_WIDTH)) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Aa",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            minLines = 2,
            maxLines = 2,
        )
        Text(
            text = "Aa",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(SHELF_CARD_WIDTH),
    onLongPress: (() -> Unit)? = null,
    titleFontWeight: FontWeight? = null,
    subtitleFontWeight: FontWeight? = null,
    /** #255: cor do artista/subtítulo; o padrão mantém todas as outras telas iguais. */
    subtitleColor: Color = palette.onBackgroundVariant,
    reserveSecondTitleLine: Boolean = true,
    /** #186: raio da capa do card; null mantém os 10dp de sempre. */
    cardShape: Shape? = null,
    /** #186: fio do chrome da página (mini player/barra); null mantém o thumbnailBorder. */
    edgeColor: Color? = null,
    edgeWidth: Dp = 1.dp,
) {
    // An artist's Videos shelf: widescreen, as on the web player.
    if (item.isVideo) {
        VideoShelfCard(
            item = item,
            onClick = onClick,
            onLongPress = onLongPress,
            modifier = modifier,
            titleColor = palette.onBackground,
            subtitleColor = subtitleColor,
            placeholderColor = palette.elevated,
        )
        return
    }
    val shape = cardShape ?: RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .then(
                    if (edgeColor != null) {
                        Modifier.border(edgeWidth, edgeColor, shape)
                    } else {
                        Modifier.thumbnailBorder(shape)
                    },
                )
                .background(palette.elevated),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = titleFontWeight,
            color = palette.onBackground,
            // Duas linhas reservadas só onde a fileira precisa; fora disso o
            // card encolhe até o texto.
            minLines = if (reserveSecondTitleLine) 2 else 1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = subtitleFontWeight,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtistShelfGridPage(
    shelf: HomeShelf,
    palette: ArtworkPalette,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    BoxWithConstraints(modifier.fillMaxSize().background(palette.background)) {
        val grid = libraryGrid(maxWidth - PAGE_GUTTER * 2)
        LazyVerticalGrid(
            columns = GridCells.Fixed(grid.columns),
            state = gridState,
            contentPadding = PaddingValues(
                top = topBarContentPadding(),
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PAGE_GUTTER),
        ) {
            items(shelf.items, key = { it.browseId ?: it.videoId ?: it.title }) { item ->
                SectionCard(
                    item = item,
                    palette = palette,
                    onClick = { onItemClick(item) },
                    onLongPress = onItemLongPress?.let { { it(item) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * #259: identidade de catálogo do álbum — título e artista ANTES das edições de
 * metadados. É o que o MusicBrainz e o Canvas conhecem; o valor editado vale
 * só para desenhar a tela.
 */
internal fun DetailPage.catalogueAlbumTitle(): String =
    originals?.title?.takeIf { it.isNotBlank() } ?: title

internal fun DetailPage.catalogueAlbumArtist(): String {
    val originals = originals
    originals?.artists?.firstOrNull()?.name?.takeIf { it.isNotBlank() }?.let { return it }
    val parts = (originals?.subtitle ?: subtitle).split('•', '·')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val credit = parts.firstOrNull { part ->
        part.lowercase(Locale.ROOT) !in KIND_WORDS &&
            !(part.length == 4 && part.all(Char::isDigit))
    }
    return credit
        ?: artists.firstOrNull()?.name?.takeIf { it.isNotBlank() }
        ?: subtitle
}

/**
 * Splits the one subtitle a browse row hands over — "Album • Travis Scott •
 * 2023", or sometimes just "Travis Scott" — into the credit line and the
 * metadata line the header shows separately.
 *
 * Everything is optional, because every caller supplies a different amount of
 * it: the player knows an album's artist but not its year, search knows both,
 * and a home card frequently knows neither.
 */
/** As linhas de crédito da página: a atual e a crua guardada, sem repetições. */
internal fun DetailPage.subtitleParts(): List<String> =
    listOf(subtitle, originals?.subtitle.orEmpty())
        .joinToString(" • ")
        .split("•", "·").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

private val YEAR_TOKEN = Regex("(?<!\\d)(19|20)\\d{2}(?!\\d)")

/**
 * O ano de lançamento que a página conhece: um pedaço que é só o ano, um ano
 * colado no texto, ou o que o registro do download guardou. Sem a edição - quem
 * soma a edição é [headerLines].
 */
internal fun DetailPage.releaseYear(storedYear: String? = null): String? {
    val parts = subtitleParts()
    return parts.lastOrNull { it.length == 4 && it.all(Char::isDigit) }
        ?: parts.firstNotNullOfOrNull { YEAR_TOKEN.find(it)?.value }
        ?: storedYear?.takeIf { it.length == 4 && it.all(Char::isDigit) }
}

@Composable
internal fun DetailPage.headerLines(
    trackCount: Int,
    playtime: String? = null,
    showTrackCount: Boolean = true,
    genre: String? = null,
    storedYear: String? = null,
): Pair<String, String> {
    val edit = MetadataOverrides.albumEdit(browseId)
    val rawParts = subtitleParts()
    // O ano da edição vence o do subtítulo, e o do registro baixado fecha a fila.
    // Ano 0 é o marcador de "apagado no editor": a linha fica sem ano, e o
    // original do subtítulo não ressuscita nem como crédito.
    val yearCleared = edit?.year == 0
    val rawYear = releaseYear(storedYear)
    val year = when {
        yearCleared -> null
        else -> edit?.year?.takeIf { it > 0 }?.toString() ?: rawYear
    }
    // O ano pode vir colado no texto ("Album1980", sem separador entre as runs):
    // sai do pedaço para não virar crédito. Apagado, sai o ano cru inteiro.
    val stripYear = if (yearCleared) rawYear else year
    val parts = rawParts.map { part ->
        if (stripYear != null && part != stripYear && part.contains(stripYear)) {
            part.replace(stripYear, "").trim(' ', ',', '•', '·')
        } else {
            part
        }
    }.filter { it.isNotEmpty() && !(yearCleared && it == rawYear) }
    val kind = edit?.releaseType?.let { releaseTypeLabel(it) }
        ?: parts.firstOrNull { it.lowercase(Locale.ROOT) in KIND_WORDS }
    val credit = parts.filter { it != year && it != kind }.joinToString(", ")
    // Title case, "Playlist · 2022 · 10 Tracks · 38 min" — except the
    // playtime, whose "min" and "1h 25m" are units, not words.
    // An artist grouped out of a device folder is a plain track list, not an
    // artist page, but it is still billed as the artist it is.
    // A device directory plays like a playlist, but it is billed as a folder.
    val localKind = when {
        LocalGroups.isArtist(browseId) -> stringResource(R.string.artist)
        LocalGroups.isDirectory(browseId) -> stringResource(R.string.folder)
        else -> null
    }
    val meta = listOfNotNull(
        (kind ?: localKind ?: type.localizedLabel())?.capitalizeWords(),
        genre?.takeIf { it.isNotBlank() },
        year,
        trackCount.takeIf { showTrackCount && it > 0 }?.let {
            pluralStringResource(R.plurals.track_count_plural, it, it).capitalizeWords()
        },
        playtime,
    ).joinToString(" · ")
    return credit to meta
}

/** O tipo de lançamento escolhido na tela de metadados, no idioma do app. */
@Composable
internal fun releaseTypeLabel(key: String): String? = when (key) {
    ReleaseTypes.ALBUM -> stringResource(R.string.release_type_album)
    ReleaseTypes.SINGLE -> stringResource(R.string.release_type_single)
    ReleaseTypes.EP -> stringResource(R.string.release_type_ep)
    ReleaseTypes.COMPILATION -> stringResource(R.string.release_type_compilation)
    else -> null
}

/** The glyph on a release page's placeholder sleeve: what kind of thing has no cover. */
private fun DetailPage.placeholderIcon(): ImageVector = deviceFolderIcon(browseId) ?: when {
    LocalGroups.isArtist(browseId) -> Icons.Rounded.Person
    OfflinePlaylists.isLikedPage(browseId) -> Icons.Rounded.Favorite
    LocalGroups.isDirectory(browseId) -> Icons.Rounded.Folder
    type == BrowseType.ALBUM -> Icons.Rounded.Album
    type == BrowseType.PLAYLIST -> Icons.AutoMirrored.Rounded.QueueMusic
    else -> BitChordIcons.MusicNote
}

/** "10 tracks" → "10 Tracks", "playlist" → "Playlist". */
private fun String.capitalizeWords(): String =
    split(' ').joinToString(" ") { word ->
        word.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }

/** Subtitle words that name what a page *is* rather than who made it. */
private val KIND_WORDS = setOf(
    "album", "single", "ep", "playlist", "artist", "podcast", "episode", "song", "video",
    "álbum", "artista", "episódio", "música", "vídeo",
)

@Composable
private fun BrowseType.localizedLabel(): String? = when (this) {
        BrowseType.ALBUM -> stringResource(R.string.album)
        BrowseType.PLAYLIST -> stringResource(R.string.playlist)
        BrowseType.ARTIST -> stringResource(R.string.artist)
        BrowseType.OTHER -> null
    }

/**
 * How long the page plays for — "41 min", "1h 25m" — summed over the rows
 * on it, or null when none of them carry a duration. A playlist still filling
 * in counts up with it, so the figure is never ahead of the list it sits over.
 */
@Composable
internal fun List<Song>.playtime(): String? {
    val minutes = sumOf { it.durationMillis() } / 60_000
    return when {
        minutes <= 0 -> null
        minutes < 60 -> stringResource(R.string.minutes_short, minutes.toInt())
        else -> stringResource(R.string.hours_minutes_short, (minutes / 60).toInt(), (minutes % 60).toInt())
    }
}

// AS PEÇAS DA PÁGINA DO ÁLBUM, COMPARTILHADAS COM A PÁGINA DE INFORMAÇÕES ---------

/** As fases do gesto do conta-gotas sobre a capa. */
internal enum class CoverPickPhase { START, MOVE, END, CANCEL }

/**
 * O que a página de informações acrescenta ao cabeçalho da página de álbum: o
 * título do rascunho e o toque de cada campo. A página passa null e não sabe
 * que isto existe.
 */
internal class AlbumHeaderEditing(
    /** O título como está no rascunho. */
    val title: String,
    val onTitle: () -> Unit,
    val onArtist: () -> Unit,
    val onCover: () -> Unit,
    /** O duplo toque na capa: alterna o quadro 1:1 ↔ 3:4. */
    val onCoverAspect: () -> Unit,
    /** O arrasto na capa, em fração do quadro: move o ponto focal. */
    val onCoverDrag: (Float, Float) -> Unit,
    /**
     * O conta-gotas: quando presente o toque e o arrasto na capa escolhem a
     * cor de fundo em vez dos gestos normais. Cada fase leva o ponto no
     * quadro e o tamanho do quadro para mapear ao pixel da foto e o dedo
     * já em coordenadas da janela para a lupa flutuar sobre ele.
     * Null é o comportamento de sempre.
     */
    val onCoverPick: ((CoverPickPhase, Offset, IntSize, Offset) -> Unit)? = null,
    val onExplicit: () -> Unit,
)

/**
 * Um pedaço da linha de informações. Sem toque e sem campo, é o texto de hoje;
 * com toque, é o campo; com campo, é o ano aberto no lugar do texto.
 */
internal class AlbumMetaSegment(
    val text: String = "",
    val onTap: (() -> Unit)? = null,
    /** Chamado com o retângulo do pedaço na janela, quando o menu abre ancorado nele. */
    val onTapAt: ((Rect) -> Unit)? = null,
    val content: (@Composable () -> Unit)? = null,
    /**
     * A cor deste pedaço. Null é a cor secundária da linha, que é a da página
     * de álbum; a página de informações pinta o número de faixas e a duração
     * com a cor do texto principal.
     */
    val color: Color? = null,
)

/** "Tipo · ano · faixas · duração" do headerLines, em pedaços. */
internal fun albumMetaSegments(meta: String): List<AlbumMetaSegment> =
    if (meta.isBlank()) {
        // Vazio é vazio: um pedaço de texto em branco faria o E aparecer
        // sozinho numa página que hoje o esconde quando não há linha.
        emptyList()
    } else {
        meta.split(" · ").map { AlbumMetaSegment(text = it) }
    }

@Composable
internal fun albumMetaLineStyle(): TextStyle =
    MaterialTheme.typography.bodyLarge.copy(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
    )

/**
 * A linha de informações da página: "E EP · 2023 · 6 Faixas · 12 min".
 *
 * É UM texto nos dois caminhos: o mesmo Text, o mesmo estilo, a mesma medida.
 * Na página de informações o toque (tipo e ano) é lido do layout desse mesmo
 * texto, por baixo, sem mover um glifo.
 *
 * O E só aparece quando o álbum é explícito, como na página. Na página de
 * informações ele aparece sempre, apagado quando desligado, senão não haveria
 * como ligar.
 */
@Composable
internal fun AlbumMetaLine(
    segments: List<AlbumMetaSegment>,
    explicit: Boolean,
    textColor: Color,
    secondaryTextColor: Color,
    onExplicit: (() -> Unit)? = null,
    separatorColor: Color? = null,
    /** Estilo dos textos da linha; null mantém albumMetaLineStyle() (14sp). */
    style: TextStyle? = null,
    /** #163 (item 1): a página do álbum cruza o texto quando o gênero chega. */
    animateLine: Boolean = false,
    /** #185: superfície do E no caminho B (a do chrome); null mantém o E de hoje. */
    explicitBadgeSurface: Color? = null,
) {
    val usaTextoBranco = textColor == Color.White
    // Só a página de informações passa onExplicit: lá o E ligado é campo e vai
    // na cor principal, como o tipo e o ano; desligado continua apagado. Na
    // página de álbum o E fica exatamente como era.
    val explicitEditavel = onExplicit != null && explicit
    val superfBadge = explicitBadgeSurface?.takeIf { onExplicit == null && usaTextoBranco }
    val badgeColor = when {
        explicitEditavel -> textColor
        onExplicit != null -> secondaryTextColor.copy(alpha = DISABLED_ACTION_ALPHA)
        superfBadge != null -> superfBadge
        explicitBadgeSurface != null && onExplicit == null -> explicitBadgeSurface
        usaTextoBranco -> Color.White.copy(alpha = 0.55f)
        else -> secondaryTextColor
    }
    val badgeModifier = if (usaTextoBranco && !explicitEditavel && superfBadge == null) {
        Modifier.additiveChrome(enabled = true)
    } else {
        Modifier
    }
    val badgeColorAnimated by animateColorAsState(
        targetValue = badgeColor,
        animationSpec = tween(200),
        label = "explicitBadge",
    )
    val segmentStyle = style ?: albumMetaLineStyle()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // #187: sem animateContentSize aqui. Ele embrulha o conteúdo com
    // clipToBounds() e é essa tesoura que cortava "36 min" em "36 n"
    // enquanto a largura animava. Quem anima a largura agora é só o
    // AnimatedContent, com SizeTransform(clip = false), desenhando o texto
    // inteiro por cima da caixa que cresce.
    // Altura de uma linha reservada desde o primeiro quadro: sem segmentos
    // ainda (gênero/ano a caminho), a linha não nasce depois empurrando a
    // fileira de ações e a tracklist.
    Row(
        modifier = Modifier.heightIn(min = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if ((explicit && segments.isNotEmpty()) || onExplicit != null) {
            val badge: @Composable () -> Unit = {
                ExplicitBadge(
                    color = badgeColorAnimated,
                    modifier = badgeModifier,
                    letterColor = superfBadge?.let { textColor },
                )
            }
            if (onExplicit != null) {
                // No editor o E alterna direto, com o mesmo feedback de
                // pressão dos outros campos e respiro invisível de toque.
                Box(
                    modifier = Modifier
                        .infoField(onExplicit)
                        .padding(horizontal = 2.dp, vertical = 5.dp),
                ) { badge() }
            } else {
                badge()
            }
            Spacer(Modifier.width(6.dp))
        }
        // A linha é UMA nos dois caminhos: o mesmo texto, o mesmo estilo, a mesma
        // medida. O toque da página de informações fala por baixo, lido do layout
        // deste mesmo texto, e não muda um glifo de lugar.
        if (segments.any { it.content != null }) {
            // O ano aberto no lugar do texto não cabe num Text: só enquanto o
            // campo está aberto a linha volta a ser pedaços.
            Row(verticalAlignment = Alignment.CenterVertically) {
                segments.forEachIndexed { index, part ->
                    if (index > 0) {
                        Text(
                            text = buildAnnotatedString {
                                append("  ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Black)) { append("·") }
                                append("  ")
                            },
                            style = segmentStyle,
                            color = separatorColor ?: secondaryTextColor,
                            maxLines = 1,
                        )
                    }
                    when {
                        part.content != null -> part.content.invoke()
                        part.onTapAt != null -> {
                            var bounds by remember { mutableStateOf(Rect.Zero) }
                            Text(
                                text = part.text,
                                style = segmentStyle,
                                color = part.color ?: secondaryTextColor,
                                maxLines = 1,
                                modifier = Modifier
                                    .onGloballyPositioned { bounds = it.boundsInWindow() }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { part.onTapAt?.invoke(bounds) },
                                    ),
                            )
                        }
                        part.onTap != null -> Text(
                            text = part.text,
                            style = segmentStyle,
                            color = part.color ?: secondaryTextColor,
                            maxLines = 1,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = part.onTap,
                            ),
                        )
                        else -> Text(
                            text = part.text,
                            style = segmentStyle,
                            color = part.color ?: secondaryTextColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
            val taps = rememberUpdatedState(albumMetaTaps(segments))
            var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
            var lineOrigin by remember { mutableStateOf(Offset.Zero) }
            val metaText = albumMetaText(segments, separatorColor)
            val metaModifier = if (onExplicit != null) {
                Modifier
                    .onGloballyPositioned { lineOrigin = it.positionInWindow() }
                    .pointerInput(Unit) {
                        detectTapGestures { at ->
                            val result = textLayout ?: return@detectTapGestures
                            taps.value.firstOrNull { (start, end, _) ->
                                start < end &&
                                    at.x >= result.getBoundingBox(start).left &&
                                    at.x <= result.getBoundingBox(end - 1).right
                            }?.let { (start, end, onTapAt) ->
                                val box = Rect(
                                    left = result.getBoundingBox(start).left,
                                    top = 0f,
                                    right = result.getBoundingBox(end - 1).right,
                                    bottom = result.size.height.toFloat(),
                                ).translate(lineOrigin)
                                onTapAt(box)
                            }
                        }
                    }
            } else {
                Modifier
            }
            if (animateLine && !reduceMotion) {
                AnimatedContent(
                    targetState = metaText,
                    transitionSpec = {
                        (fadeIn(tween(200)) togetherWith fadeOut(tween(160)))
                            .using(
                                SizeTransform(
                                    clip = false,
                                    sizeAnimationSpec = { _, _ ->
                                        spring<IntSize>(
                                            dampingRatio = 0.85f,
                                            stiffness = 380f,
                                        )
                                    },
                                ),
                            )
                    },
                    contentAlignment = Alignment.CenterStart,
                    label = "albumMetaLine",
                ) { textValue ->
                    Text(
                        text = textValue,
                        style = segmentStyle,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { textLayout = it },
                        modifier = metaModifier,
                    )
                }
            } else {
                Text(
                    text = metaText,
                    style = segmentStyle,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { textLayout = it },
                    modifier = metaModifier,
                )
            }
        }
    }
}

/** O texto da linha, como a página sempre desenhou - e agora o único jeito. */
private fun albumMetaText(segments: List<AlbumMetaSegment>, separatorColor: Color? = null): AnnotatedString =
    buildAnnotatedString {
        segments.forEachIndexed { index, part ->
            if (index > 0) {
                append("  ")
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Black,
                        color = separatorColor ?: Color.Unspecified,
                    ),
                ) {
                    append("·")
                }
                append("  ")
            }
            // A cor por pedaço vale também neste caminho: a página de
            // informações pinta faixas e duração sem deixar de ser um texto só.
            if (part.color != null) {
                withStyle(SpanStyle(color = part.color)) { append(part.text) }
            } else {
                append(part.text)
            }
        }
    }

/** Onde cada campo começa e termina nesse texto, e o que o toque nele faz. */
private fun albumMetaTaps(segments: List<AlbumMetaSegment>): List<Triple<Int, Int, (Rect) -> Unit>> {
    var cursor = 0
    val taps = mutableListOf<Triple<Int, Int, (Rect) -> Unit>>()
    segments.forEachIndexed { index, part ->
        if (index > 0) cursor += 5 // "  ·  "
        val start = cursor
        cursor += part.text.length
        val onTapAt = part.onTapAt
        val onTap = part.onTap
        if (onTapAt != null) {
            taps += Triple(start, cursor, onTapAt)
        } else if (onTap != null) {
            taps += Triple(start, cursor, { onTap() })
        }
    }
    return taps
}

// Token único de pressão dos ícones soltos da fileira do álbum (+/✓,
// download e aleatório): encolhe pouco e volta sem saltitar. O Play circular
// não usa isto — a gelatina dele é outra, de propósito.
private const val ALBUM_ACTION_PRESS_SCALE = 0.94f
private val ALBUM_ACTION_PRESS_SPRING =
    spring<Float>(dampingRatio = 0.7f, stiffness = 500f)

/**
 * A fileira de controles da página de álbum: estrela, download, aleatório e o
 * play, nas caixas e nos deslocamentos de sempre.
 *
 * A página de informações chama a mesma com inert = true: os mesmos alvos, os
 * mesmos glifos, os mesmos 18dp de respiro, e nenhum toque.
 */
@Composable
internal fun AlbumActionRow(
    palette: ArtworkPalette,
    title: String,
    resetKey: Any?,
    savedToLibrary: Boolean,
    libraryEnabled: Boolean,
    downloadState: String,
    downloadProgress: Float?,
    shuffleActive: Boolean,
    isPlaying: Boolean,
    inert: Boolean = false,
    /** #187: saída do baixar sem clip, espelhando a entrada. A página de
     *  informações não passa (false): lá o caminho fica exatamente o de hoje. */
    animateDownloadExit: Boolean = false,
    onToggleLibrary: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    /** Toque no botão quando ele está em erro: re-tenta só as que falharam. */
    onRetryDownload: (() -> Unit)? = null,
    onCancelDownload: (() -> Unit)? = null,
    onRemoveDownload: (() -> Unit)? = null,
    onShuffle: (() -> Unit)? = null,
    onPlay: (() -> Unit)? = null,
) {
    val libraryHaptics = rememberHaptics()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val libraryActionLabel = stringResource(
        if (savedToLibrary) R.string.remove_from_library else R.string.add_to_library,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ABOUT_GUTTER),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A mesma resposta de pressão dos vizinhos, no glifo: o alvo de 44dp
        // não encolhe, só o +/✓ dentro dele.
        val libraryPress = remember { MutableInteractionSource() }
        val libraryPressed by libraryPress.collectIsPressedAsState()
        val libraryScale = remember { Animatable(1f) }
        var libraryTapPulse by remember { mutableStateOf(0) }
        LaunchedEffect(libraryPressed, libraryTapPulse, reduceMotion) {
            if (reduceMotion) {
                libraryScale.snapTo(1f)
            } else if (libraryPressed) {
                libraryScale.animateTo(
                    targetValue = ALBUM_ACTION_PRESS_SCALE,
                    animationSpec = ALBUM_ACTION_PRESS_SPRING,
                )
            } else {
                if (libraryTapPulse > 0) {
                    libraryScale.animateTo(
                        targetValue = ALBUM_ACTION_PRESS_SCALE,
                        animationSpec = ALBUM_ACTION_PRESS_SPRING,
                    )
                }
                libraryScale.animateTo(
                    targetValue = 1f,
                    animationSpec = ALBUM_ACTION_PRESS_SPRING,
                )
            }
        }
        Box(
            modifier = Modifier
                .offset(x = (-7).dp)
                .size(44.dp)
                .alpha(if (libraryEnabled) 1f else DISABLED_ACTION_ALPHA)
                .clip(CircleShape)
                .clickable(
                    enabled = libraryEnabled && !inert,
                    onClickLabel = libraryActionLabel,
                    interactionSource = libraryPress,
                    indication = null,
                ) {
                    libraryTapPulse += 1
                    libraryHaptics.play(if (savedToLibrary) Haptic.ToggleOff else Haptic.ToggleOn)
                    onToggleLibrary?.invoke()
                }
                .semantics { contentDescription = libraryActionLabel },
            contentAlignment = Alignment.Center,
        ) {
            // O + vira ✓ com a mola do app: o glifo novo entra girando e
            // crescendo (o círculo preenche junto) e o antigo só some. O
            // tamanho é o dos vizinhos: 24dp no alvo de 44dp.
            // #287: o primeiro glifo (estado já conhecido) sai parado; só as
            // trocas de savedToLibrary animam a mola.
            var firstGlyph by remember { mutableStateOf(true) }
            AnimatedContent(
                targetState = savedToLibrary,
                transitionSpec = {
                    fadeIn(tween(90)) togetherWith fadeOut(tween(160))
                },
                label = "albumLibraryToggle",
            ) { saved ->
                // Um giro só, no mesmo sentido: o que sai vai a +90° enquanto
                // o que entra vem de -90° a 0°, e a troca acontece no meio. A
                // mola quase sem overshoot tira o balanço de volta.
                var entered by remember { mutableStateOf(firstGlyph) }
                LaunchedEffect(Unit) {
                    entered = true
                    firstGlyph = false
                }
                val shown by animateFloatAsState(
                    targetValue = if (entered) 1f else 0f,
                    animationSpec = if (reduceMotion) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.8f, stiffness = 500f)
                    },
                    label = "albumLibraryGlyph",
                )
                Icon(
                    imageVector = if (saved) SfIcons.CheckmarkCircleFill else SfIcons.PlusCircle,
                    contentDescription = null,
                    tint = palette.onBackground,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer {
                            if (reduceMotion) return@graphicsLayer
                            rotationZ = (1f - shown) * (if (saved) -90f else 90f)
                            // A entrada do glifo e a pressão do dedo multiplicam:
                            // trocar de + para ✓ apertando não perde nenhum dos dois.
                            val scale = (0.4f + 0.6f * shown) * libraryScale.value
                            scaleX = scale
                            scaleY = scale
                            alpha = shown
                        },
                )
            }
        }

        val downloadAction = rememberDownloadAction(
            state = downloadState,
            title = title,
            downloadLabel = stringResource(R.string.download_all),
            // Another album is another download: a trash armed on this one has
            // nothing to delete on the next.
            resetKey = resetKey,
            // Em erro o toque não baixa o álbum inteiro: re-tenta só as faixas
            // que falharam (o callback que o MainActivity passa como
            // onRetryAlbumDownload).
            onDownload = if (downloadState == DOWNLOAD_STATE_ERROR) onRetryDownload else onDownload,
            onCancel = onCancelDownload,
            onRemove = onRemoveDownload,
        )
        AnimatedVisibility(
            // The downloaded state is part of what makes the button exist: an
            // album off the library whose files are on disk has to be able to
            // take them off, and until now its button simply vanished. O erro
            // também: é ele que oferece o re-tentar.
            visible = savedToLibrary ||
                downloadState == DOWNLOAD_STATE_PROGRESS ||
                downloadState == DOWNLOAD_STATE_ERROR ||
                downloadAction.state == DOWNLOAD_STATE_DOWNLOADED,
            enter = if (animateDownloadExit) {
                expandHorizontally(
                    animationSpec = if (reduceMotion) {
                        tween<IntSize>(0)
                    } else {
                        spring<IntSize>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    },
                    expandFrom = Alignment.Start,
                ) + fadeIn(tween<Float>(if (reduceMotion) 0 else 180)) + scaleIn(
                    initialScale = 0.6f,
                    animationSpec = if (reduceMotion) {
                        tween<Float>(0)
                    } else {
                        spring<Float>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    },
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f),
                )
            } else {
                expandHorizontally(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                    expandFrom = Alignment.Start,
                ) + fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.6f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f),
                )
            },
            exit = if (animateDownloadExit) {
                shrinkHorizontally(
                    animationSpec = if (reduceMotion) {
                        tween<IntSize>(0)
                    } else {
                        spring<IntSize>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    },
                    shrinkTowards = Alignment.Start,
                    clip = false,
                ) + fadeOut(tween<Float>(if (reduceMotion) 0 else 140)) + scaleOut(
                    targetScale = 0.6f,
                    animationSpec = if (reduceMotion) {
                        tween<Float>(0)
                    } else {
                        spring<Float>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    },
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f),
                )
            } else {
                fadeOut() + shrinkOut()
            },
        ) {
            // O toque do botão: o token de pressão da fileira no glifo, sem
            // encolher o alvo de 44dp.
            val downloadPress = remember { MutableInteractionSource() }
            val downloadPressed by downloadPress.collectIsPressedAsState()
            val downloadScale = remember { Animatable(1f) }
            var downloadTapPulse by remember { mutableStateOf(0) }
            LaunchedEffect(downloadPressed, downloadTapPulse, reduceMotion) {
                if (reduceMotion) {
                    downloadScale.snapTo(1f)
                } else if (downloadPressed) {
                    downloadScale.animateTo(
                        targetValue = ALBUM_ACTION_PRESS_SCALE,
                        animationSpec = ALBUM_ACTION_PRESS_SPRING,
                    )
                } else {
                    // A mesma mola no clique: encolhe até o token e volta,
                    // mesmo quando o pressed não durou um quadro.
                    if (downloadTapPulse > 0) {
                        downloadScale.animateTo(
                            targetValue = ALBUM_ACTION_PRESS_SCALE,
                            animationSpec = ALBUM_ACTION_PRESS_SPRING,
                        )
                    }
                    downloadScale.animateTo(
                        targetValue = 1f,
                        animationSpec = ALBUM_ACTION_PRESS_SPRING,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .offset(x = (-7).dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = downloadAction.enabled && !inert,
                        onClickLabel = downloadAction.label,
                        interactionSource = downloadPress,
                        indication = null,
                        onClick = {
                            downloadTapPulse += 1
                            downloadAction.onClick()
                        },
                    )
                    .graphicsLayer {
                        scaleX = downloadScale.value
                        scaleY = downloadScale.value
                    }
                    .semantics { contentDescription = downloadAction.description },
                contentAlignment = Alignment.Center,
            ) {
                DownloadGlyph(
                    action = downloadAction,
                    tint = palette.onBackground,
                    activeTint = palette.onBackground,
                    size = 28.dp,
                    progressFraction = downloadProgress,
                )
            }
        }

        val haptics = rememberHaptics()
        val shuffleAlpha by animateFloatAsState(
            targetValue = if (shuffleActive) 1f else 0.55f,
            animationSpec = tween(180),
            label = "albumShuffleAlpha",
        )
        val shufflePress = remember { MutableInteractionSource() }
        val shufflePressed by shufflePress.collectIsPressedAsState()
        val shuffleScale = remember { Animatable(1f) }
        var shuffleTapPulse by remember { mutableStateOf(0) }
        LaunchedEffect(shufflePressed, shuffleTapPulse, reduceMotion) {
            if (reduceMotion) {
                shuffleScale.snapTo(1f)
            } else if (shufflePressed) {
                shuffleScale.animateTo(
                    targetValue = ALBUM_ACTION_PRESS_SCALE,
                    animationSpec = ALBUM_ACTION_PRESS_SPRING,
                )
            } else {
                if (shuffleTapPulse > 0) {
                    shuffleScale.animateTo(
                        targetValue = ALBUM_ACTION_PRESS_SCALE,
                        animationSpec = ALBUM_ACTION_PRESS_SPRING,
                    )
                }
                shuffleScale.animateTo(
                    targetValue = 1f,
                    animationSpec = ALBUM_ACTION_PRESS_SPRING,
                )
            }
        }
        Box(
            modifier = Modifier
                .offset(x = (-7).dp)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(
                    enabled = !inert,
                    interactionSource = shufflePress,
                    indication = null,
                ) {
                    shuffleTapPulse += 1
                    haptics.play(Haptic.Resume)
                    onShuffle?.invoke()
                }
                .graphicsLayer {
                    scaleX = shuffleScale.value
                    scaleY = shuffleScale.value
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = BitChordIcons.Shuffle,
                contentDescription = stringResource(R.string.shuffle),
                tint = palette.onBackground,
                modifier = Modifier
                    .size(28.dp)
                    .alpha(shuffleAlpha),
            )
        }
        Spacer(Modifier.weight(1f))
        PlayCircle(
            onClick = { onPlay?.invoke() },
            isPlaying = isPlaying,
            morphGlyph = true,
            size = 56.dp,
            iconScale = 0.60f,
            pauseScale = 1.20f,
            playScale = 1.10f,
            containerColor = palette.onBackground,
            pressJelly = true,
            tapJelly = true,
            enabled = !inert,
        )
    }
}

/**
 * A descrição da página: 16dp, a divisória, o texto com o MAIS, a divisória. Sem
 * descrição, os mesmos 16dp e a divisória sozinha — ou, com onEdit, a linha que
 * abre a folha no lugar do texto, entre as mesmas duas divisórias.
 *
 * Na página de informações o mesmo bloco leva onEdit: o desenho é este, e o
 * toque abre a folha da descrição.
 */
@Composable
internal fun AlbumDescriptionBlock(
    text: String?,
    palette: ArtworkPalette,
    /** Busca da descrição ainda a caminho: reserva as duas linhas finais. */
    reserveSpace: Boolean = false,
    onEdit: (() -> Unit)? = null,
    actionsGap: Dp = 16.dp,
    /** #241: respiro de cima da descrição; 8dp mantém a página de informações igual. */
    descriptionTopPadding: Dp = 8.dp,
    /** #170: a cor do "Adicionar descrição"; o padrao palette.accent mantem a pagina igual. */
    highlightColor: Color = palette.accent,
    /** #255: cor do corpo da descrição; o padrão mantém a página de informações igual. */
    descriptionColor: Color = palette.onBackgroundTint,
) {
    // #163 (itens 2, 7 e 11): o mesmo estilo nos dois lugares; #208: 15,5
    // SemiBold/21 no tom tintado da Apple, só o fio de baixo, e o MAIS/MENOS
    // pequeno (13sp SemiBold); #218: sem texto e sem edição fica o fio de baixo.
    // #174: a coluna deixa de animar a própria altura. Era esta mola (0,85 /
    // 380, ~0,6 s) que, somada à de dentro, fazia o bloco continuar crescendo
    // ou encolhendo depois de o texto já ter trocado — o vão vazio entre a
    // descrição e a tracklist. Quem anima agora é só o AlbumEditorialDescription
    // (a mola do layout, 0,85/380, #245); esta coluna acompanha no mesmo quadro.
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Spacer(Modifier.height(actionsGap))
        if (text.isNullOrBlank() && reserveSpace) {
            // Duas linhas de 21sp + o respiro de baixo do bloco recolhido:
            // o mesmo tamanho que a descrição ocupa ao chegar, com barras
            // no tom da página em vez de um vão.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ABOUT_GUTTER)
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                // Cada barra mora na caixa de uma linha (21dp), centrada:
                // a reserva tem a altura exata do texto que vai chegar.
                listOf(1f, 0.62f).forEach { fraction ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(21.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.onBackground.copy(alpha = 0.14f)),
                        )
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
                thickness = 1.dp,
                color = palette.divider,
            )
        } else if (!text.isNullOrBlank()) {
            AboutSection(
                title = stringResource(R.string.about_album),
                text = text,
                palette = palette,
                horizontalPadding = ABOUT_GUTTER,
                showTitle = false,
                topDivider = false,
                descriptionFontWeight = FontWeight.SemiBold,
                descriptionStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 21.sp,
                    color = descriptionColor,
                ),
                moreFontWeight = FontWeight.SemiBold,
                moreStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = palette.onBackground,
                ),
                editable = onEdit,
                descriptionTopPadding = descriptionTopPadding,
            )
        } else if (onEdit != null) {
            // #280: só o fio de baixo, como na página do álbum (#208) - o de
            // cima ficava colado no play e acima do texto.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(onClick = onEdit)
                    .padding(horizontal = ABOUT_GUTTER),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = stringResource(R.string.album_info_add_description),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = highlightColor,
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
                thickness = 1.dp,
                color = palette.divider,
            )
        } else {
            // #218: sem descrição e sem edição (página do álbum), o fio de baixo
            // continua — o mesmo das divisórias da tracklist.
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
                thickness = 1.dp,
                color = palette.divider,
            )
        }
    }
}

/**
 * O progresso de chegada das seções de disco. Álbum que já nasce agrupado
 * (cache) fica em 1, sem animação de entrada; se a página abriu corrida e
 * os discos pousaram depois, o progresso vai de 0 a 1 numa mola
 * subamortecida, e é ele que abre o espaço dos cabeçalhos. "Reduzir
 * animação" troca seco.
 */
@Composable
internal fun rememberDiscReveal(
    sections: Boolean,
    ready: Boolean,
    reduceMotion: Boolean,
): Float {
    val reveal = remember { Animatable(1f) }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(sections, ready, reduceMotion) {
        if (!ready) return@LaunchedEffect
        when {
            !sections -> {
                armed = true
                reveal.snapTo(0f)
            }
            armed && !reduceMotion -> {
                armed = false
                reveal.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
                )
            }
            else -> {
                armed = false
                reveal.snapTo(1f)
            }
        }
    }
    return reveal.value
}

/**
 * O alfa do número da faixa durante a chegada dos discos: cheio nas
 * pontas, mergulhando no meio — é no mergulho que o número antigo troca
 * pelo do disco, sem corte seco.
 */
internal fun discNumberAlpha(reveal: Float): Float {
    val t = reveal.coerceIn(0f, 1f)
    return 0.3f + 0.7f * kotlin.math.abs(t * 2f - 1f)
}

/**
 * O cabeçalho de uma seção de disco ("Disco 1", "Disco 2"), no jeito
 * discreto do Apple Music: texto só, sem caixa, na tinta secundária da
 * página e alinhado à margem editorial das linhas, colado na tracklist —
 * respiro curto em cima, só o bastante para o disco seguinte ler como
 * seção da mesma lista e não bloco separado, e curto embaixo, para o
 * cabeçalho pertencer às faixas dele e não flutuar entre seções.
 * O primeiro respira um fio menos, porque acima dele já está o cabeçalho
 * do álbum. TalkBack lê como cabeçalho,
 * para pular de disco em disco pela navegação de títulos.
 */
@Composable
internal fun AlbumDiscHeader(
    disc: Int,
    palette: ArtworkPalette,
    first: Boolean = false,
    modifier: Modifier = Modifier,
    /** 1 = assentado; abaixo disso, a chegada animada dos discos. */
    reveal: Float = 1f,
) {
    // A altura cresce com o reveal (a mola pode passar de 1 um fio, e o
    // cabeçalho respira junto): as faixas de baixo abrem espaço na mesma
    // mola em vez de pular. O texto entra com fade, leve subida e escala,
    // assentando junto.
    Box(
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val height = (placeable.height * reveal.coerceAtLeast(0f)).roundToInt()
            layout(placeable.width, height) {
                placeable.placeRelative(0, 0)
            }
        },
    ) {
        Text(
            text = stringResource(R.string.metadata_disc_number, disc),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = palette.onBackgroundVariant,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() }
                .graphicsLayer {
                    val t = reveal.coerceIn(0f, 1f)
                    alpha = t
                    translationY = (1f - t) * 8.dp.toPx()
                    val scale = 0.96f + 0.04f * t
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    clip = false
                }
                .padding(
                    start = ABOUT_GUTTER,
                    end = ABOUT_GUTTER,
                    top = if (first) 10.dp else 12.dp,
                    bottom = 2.dp,
                ),
        )
    }
}

/**
 * A duração e a curva do lavado da seleção, as mesmas da linha
 * (ALBUM_SELECTION_FADE_MS/EASING em Common.kt): a faixa da divisória e o
 * fundo da linha sobem e descem juntos, como uma peça só.
 */
private const val ALBUM_SELECTION_WASH_MS = 200
private val ALBUM_SELECTION_WASH_EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * A divisória entre duas linhas da tracklist, na medida da página.
 *
 * No modo seleção a faixa de 1dp da divisória pertence ao bloco marcado: se
 * qualquer uma das vizinhas está marcada ([selectionAbove]/[selectionBelow]),
 * a faixa inteira, de borda a borda, recebe o mesmo lavado do destaque das
 * linhas — a cor fica tão grossa quanto a linha, sem afinar no nada onde a
 * divisória recuada termina perto da borda. A linha recuada continua sobre o
 * lavado separando a marcada da não marcada, e só some quando as duas
 * vizinhas estão marcadas: aí o bloco é contínuo, sem fio no meio. Fora da
 * seleção os dois padrões são falsos e a divisória é a de sempre.
 */
@Composable
internal fun AlbumRowDivider(
    palette: ArtworkPalette,
    numbered: Boolean = true,
    selectionAbove: Boolean = false,
    selectionBelow: Boolean = false,
    selectionReduceMotion: Boolean = false,
    /** Cor cheia do lavado da seleção; null mantém o accent a 10% de antes. */
    selectionWashColor: Color? = null,
) {
    val washMs = if (selectionReduceMotion) 0 else ALBUM_SELECTION_WASH_MS
    val above by animateFloatAsState(
        targetValue = if (selectionAbove) 1f else 0f,
        animationSpec = tween(durationMillis = washMs, easing = ALBUM_SELECTION_WASH_EASING),
        label = "album selection divider above",
    )
    val below by animateFloatAsState(
        targetValue = if (selectionBelow) 1f else 0f,
        animationSpec = tween(durationMillis = washMs, easing = ALBUM_SELECTION_WASH_EASING),
        label = "album selection divider below",
    )
    // O lavado acompanha a vizinha mais marcada; a linha só some com as duas.
    val wash = maxOf(above, below)
    val join = minOf(above, below)
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    run {
                        val washBase = selectionWashColor
                            ?: palette.accent.copy(alpha = 0.10f)
                        washBase.copy(alpha = washBase.alpha * wash)
                    },
                ),
        )
        HorizontalDivider(
            modifier = Modifier
                .padding(
                    start = if (numbered) NUMBERED_ROW_DIVIDER_INSET else ROW_DIVIDER_INSET,
                    end = if (numbered) ABOUT_GUTTER else 0.dp,
                )
                .alpha(1f - join),
            thickness = if (numbered) 1.dp else 0.5.dp,
            color = palette.divider,
        )
    }
}

/**
 * A divisória que fecha a tracklist do álbum. Com a última faixa marcada, a
 * faixa de 1dp recebe o lavado de borda a borda como as divisórias do meio —
 * o bloco fecha grosso, sem entalhe nas pontas — e a linha de fecho continua
 * sobre ele, marcando o fim da lista.
 */
@Composable
internal fun AlbumTracklistEnd(
    palette: ArtworkPalette,
    selectionAbove: Boolean = false,
    selectionReduceMotion: Boolean = false,
    /** Cor cheia do lavado da seleção; null mantém o accent a 10% de antes. */
    selectionWashColor: Color? = null,
) {
    val wash by animateFloatAsState(
        targetValue = if (selectionAbove) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (selectionReduceMotion) 0 else ALBUM_SELECTION_WASH_MS,
            easing = ALBUM_SELECTION_WASH_EASING,
        ),
        label = "album selection tracklist end",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    run {
                        val washBase = selectionWashColor
                            ?: palette.accent.copy(alpha = 0.10f)
                        washBase.copy(alpha = washBase.alpha * wash)
                    },
                ),
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
            thickness = 1.dp,
            color = palette.divider,
        )
    }
}

/**
 * #181: o bloco que fecha a tracklist do álbum, como no Apple Music: a data
 * de lançamento, a contagem com a duração por extenso e a linha "℗ ano selo",
 * nessa ordem. Cada linha só existe quando há o que ela diz: sem data do
 * MusicBrainz o bloco começa na contagem; sem selo, termina nela. A altura
 * anima quando a data e o ℗ chegam do MusicBrainz, em vez de a página pular.
 *
 * Tipografia (#191/#219/#255): as três linhas em 15sp SemiBold, todas em
 * palette.onBackgroundDetail (a tintura única da página do álbum, >= 4,5:1);
 * o ℗ no corpo do texto.
 */
@Composable
private fun AlbumTracklistFooter(
    releaseDate: String?,
    trackCount: Int,
    totalMillis: Long,
    copyrightLine: String?,
    palette: ArtworkPalette,
) {
    val configuration = LocalConfiguration.current
    val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        configuration.locales[0]
    } else {
        configuration.locale
    }
    val dateText = remember(releaseDate, locale) {
        releaseDate?.let { albumReleaseDateText(it, locale) }
    }
    val countText = if (trackCount > 0) {
        pluralStringResource(R.plurals.album_footer_track_count, trackCount, trackCount)
    } else {
        null
    }
    // #225: o rodapé dá o tempo da soma das faixas por extenso, no máximo com
    // duas unidades: abaixo de 1 hora, minutos e segundos ("2 minutos e 42
    // segundos"); de 1 hora em diante, horas e minutos ("1 hora e 5 minutos"),
    // sem os segundos; com dias, dias e horas. O cabeçalho continua no minuto
    // cheio ("2 min"). A fração de segundo é truncada, a mesma truncagem do
    // cabeçalho, então nunca aparece unidade a mais. Unidade zerada some; sem
    // duração nenhuma, o rodapé só conta faixas.
    val totalSeconds = totalMillis / 1000L
    val totalMinutes = totalSeconds / 60L
    val totalHours = totalMinutes / 60L
    val days = (totalHours / 24L).toInt()
    val hours = (totalHours % 24L).toInt()
    val minutes = (totalMinutes % 60L).toInt()
    val seconds = (totalSeconds % 60L).toInt()
    val majorCount: Int
    val minorCount: Int
    val majorPlural: Int
    val minorPlural: Int
    when {
        days > 0 -> {
            majorCount = days
            majorPlural = R.plurals.album_footer_days
            minorCount = hours
            minorPlural = R.plurals.album_footer_hours
        }
        hours > 0 -> {
            majorCount = hours
            majorPlural = R.plurals.album_footer_hours
            minorCount = minutes
            minorPlural = R.plurals.album_footer_minutes
        }
        else -> {
            majorCount = minutes
            majorPlural = R.plurals.album_footer_minutes
            minorCount = seconds
            minorPlural = R.plurals.album_footer_seconds
        }
    }
    val majorText = if (majorCount > 0) {
        pluralStringResource(majorPlural, majorCount, majorCount)
    } else {
        null
    }
    val minorText = if (minorCount > 0) {
        pluralStringResource(minorPlural, minorCount, minorCount)
    } else {
        null
    }
    val durationText = when {
        majorText != null && minorText != null ->
            stringResource(R.string.album_footer_duration_last, majorText, minorText)
        majorText != null -> majorText
        minorText != null -> minorText
        else -> ""
    }
    val summaryText = listOfNotNull(countText, durationText.takeIf { it.isNotEmpty() })
        .joinToString(", ")
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    if (dateText == null && summaryText.isEmpty() && copyrightLine == null) return
    val lineStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = ALBUM_FOOTER_LINE_SIZE.sp,
        fontWeight = FontWeight.SemiBold,
    )
    // #255: data, contagem e ℗ na mesma tintura única da página.
    val footerTint = palette.onBackgroundDetail
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.85f, stiffness = 380f)
                },
            )
            .padding(
                start = ABOUT_GUTTER,
                end = ABOUT_GUTTER,
                // #258: topo 16dp (rodapé mais perto da divisória que fecha a
                // tracklist) e pé 32dp: o degrau do fundo começa no fim deste
                // item, então desce para 32dp abaixo do ℗.
                top = 16.dp,
                bottom = ALBUM_SHELF_STEP_GAP,
            ),
        verticalArrangement = Arrangement.spacedBy(ALBUM_FOOTER_LINE_GAP),
    ) {
        if (dateText != null) {
            Text(
                text = dateText,
                style = lineStyle,
                color = footerTint,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (summaryText.isNotEmpty()) {
            Text(
                text = summaryText,
                style = lineStyle,
                color = footerTint,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (copyrightLine != null) {
            Text(
                text = copyrightLine,
                style = lineStyle,
                color = footerTint,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * A linha da tracklist da página, em todas as medidas: a numerada do álbum e a
 * de capa das playlists. É esta função que a página de informações chama com
 * inert = true, e é por isso que as duas não podem mais divergir.
 */
@Composable
internal fun AlbumTrackRow(
    song: Song,
    numbered: Boolean,
    releaseCover: String?,
    palette: ArtworkPalette,
    trackNumber: Int,
    downloadedTint: Color?,
    liked: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    localRow: Boolean,
    missing: Boolean,
    /** Álbum baixado pela metade e esta não pousou: marcada na linha. */
    notDownloaded: Boolean = false,
    hidden: Boolean = false,
    onClick: () -> Unit = {},
    onLongPress: (() -> Unit)? = null,
    onSwipe: (() -> Unit)? = null,
    /**
     * Falso desliga o arrasto para a fila sem desmontar a linha (seleção,
     * faixa oculta): o morph da coluna anima em vez de trocar num quadro.
     */
    swipeEnabled: Boolean = true,
    inert: Boolean = false,
    modifier: Modifier = Modifier,
    longPressSelects: Boolean = false,
    selectionChecked: Boolean? = null,
    /** "Reduzir animação" para o morph da seleção; falso mantém o de hoje. */
    selectionReduceMotion: Boolean = false,
    /** Primeira linha: o lavado sobe sobre a faixa da divisória do cabeçalho. */
    selectionWashExtendsTop: Boolean = false,
    /**
     * As cores da barra de navegação nesta página: o lavado do item marcado
     * e o disco do check vestem a cor percebida dela. Null (Informações do
     * álbum, playlists) mantém o lavado e o disco do accent de antes.
     */
    pageBar: PageBarColors? = null,
    onMore: (() -> Unit)? = null,
    downloadFailed: Boolean = false,
    downloadFailedIcon: ImageVector? = null,
    onRetryDownload: (() -> Unit)? = null,
    /** #185: superfície do E no modo chrome; null mantém o E de hoje. */
    artistBadgeSurface: Color? = null,
    /**
     * #219: tom de detalhe da tracklist do álbum (número, ⋮, duração, baixado).
     * Null mantém os tons de hoje (a página Informações do álbum não passa).
     */
    detailTint: Color? = null,
    /** Alfa do número durante a chegada animada das seções de disco. */
    trackNumberAlpha: Float = 1f,
) {
    // #189: na tracklist do álbum a segunda linha (o artista) só aparece
    // quando a faixa credita mais de um artista — os feats, como o
    // "Gal Costa, Roupa Nova" de Baby. Artista único fica oculto.
    val rowSong = if (numbered) {
        val credited = creditedArtistsOf(song)
        song.copy(
            // Vazio = SongRowContent não desenha a segunda linha
            // (hasAlbumArtist) e a linha volta à altura de uma linha só.
            artist = if (credited.size > 1) {
                credited.joinToString(", ") { it.name }
            } else {
                ""
            },
            // #176: a linha desenha song.artists (os nomes tocáveis), e essa
            // lista só trazia os artistas que o YouTube ligou a um canal. A
            // lista completa vem da linha do crédito, com o canal de cada um
            // quando existe: "Ariana Grande, Ty Dolla $ign" volta inteira.
            artists = credited,
        )
    } else {
        song.copy(thumbnailUrl = song.thumbnailUrl ?: releaseCover)
    }
    // #219: na página do álbum o número, o ⋮, a duração e o baixado saem no
    // tom do selo E; null (Informações do álbum, playlists) mantém os de hoje.
    val detail = detailTint?.takeIf { numbered }
    val selectionSurface = pageBar?.takeIf { numbered }?.perceivedSurface(
        pageBackground = palette.background,
        themeSurface = MaterialTheme.colorScheme.surface,
    )
    SongRow(
        song = rowSong,
        compactAlbumTracklist = numbered,
        artistMetadataChrome = numbered && palette.onBackground == Color.White,
        artistBadgeSurface = artistBadgeSurface,
        // #255: na página do álbum a telha do E usa a tintura única; a página
        // de informações (detail == null) mantém o tom de antes.
        artistBadgeColor = if (numbered) {
            albumExplicitBadgeSurface(palette, tint = detail ?: palette.onBackgroundTint)
        } else {
            null
        },
        // #255: a linha do artista (o feat), o número, o ⋮, a duração e o
        // baixado usam a mesma tintura única da página (detail), sem o blend
        // aditivo do chrome; a página de informações fica no de antes.
        artistLineColor = if (numbered) (detail ?: palette.onBackgroundVariant) else null,
        trackTitleFontWeight = if (numbered) FontWeight.SemiBold else null,
        trackSubtitleFontWeight = if (numbered) FontWeight.Medium else null,
        trackNumberFontWeight = if (numbered) FontWeight.Medium else null,
        reserveAlbumTrackStarSpace = numbered,
        trackLiked = liked,
        // Os artistas abaixo do título da faixa são só leitura: a página do
        // artista se abre por outro caminho, não tocando nesse nome.
        onArtistClick = null,
        onClick = onClick,
        onLongPress = onLongPress,
        longPressSelects = longPressSelects,
        selectionChecked = selectionChecked,
        // O check da faixa marcada é o checkmark do pacote SF do app, o
        // mesmo dos menus — não o CheckCircle do Material que a linha
        // desenhava por conta própria.
        selectionCheckIcon = SfIcons.Check,
        // O check contrasta com o disco: com a cor da barra, a tinta é a
        // dos ícones dela (pageBar.title); sem ela, onAccent escolhe preto
        // ou branco pela luminância do accent.
        selectionCheckTint = when {
            // No vidro líquido os glifos da barra são preto/branco puros
            // (glassContentColor); o check usa a mesma tinta.
            pageBar?.paint == PageBarPaint.LiquidGlass && numbered ->
                glassContentColor()
            else -> pageBar?.takeIf { numbered }?.title ?: palette.onAccent
        },
        selectionReduceMotion = selectionReduceMotion,
        selectionWashExtendsTop = selectionWashExtendsTop,
        // Lavado e disco na cor percebida da barra de navegação; o fio é o
        // da própria barra, para o disco se separar do lavado igual.
        selectionWashColor = selectionSurface,
        selectionDiscColor = selectionSurface,
        selectionDiscEdgeColor = pageBar?.takeIf { numbered }?.edge
            ?: Color.Transparent,
        selectionDiscEdgeWidth = pageBar?.takeIf { numbered }?.edgeWidth
            ?: 1.dp,
        onMore = onMore,
        onSwipeToQueue = onSwipe,
        queueSwipeEnabled = swipeEnabled,
        queueSwipeGrows = numbered,
        queueSwipePlusTint = if (numbered) SELECTED_TAB_BLUE else MaterialTheme.colorScheme.primary,
        rowBackground = Color.Transparent,
        trackNumber = trackNumber.takeIf { numbered },
        subtitleColor = detail ?: palette.onBackgroundVariant,
        trackNumberColor = if (numbered) {
            (detail ?: palette.onBackgroundTint).let { it.copy(alpha = it.alpha * trackNumberAlpha) }
        } else {
            null
        },
        downloadedTint = downloadedTint,
        showDownloadedMarkAfterTitle = numbered,
        downloadedMarkIcon = SfIcons.DownloadFill,
        // Arquivo do aparelho: iphone.gen3.circle.fill na coluna do
        // baixado, à direita antes do ⋮, com o mesmo tamanho, tinta e
        // opacidade da setinha de download vizinha — só muda o desenho.
        trailingMarkIcon = if (localRow) SfIcons.DeviceFile else null,
        trailingMarkDescription = if (localRow) {
            stringResource(R.string.local_file_indicator)
        } else {
            null
        },
        downloadFailed = downloadFailed,
        downloadFailedIcon = downloadFailedIcon,
        onRetryDownload = onRetryDownload,
        trailingNote = when {
            missing -> stringResource(R.string.local_file_missing)
            notDownloaded -> stringResource(R.string.track_not_downloaded)
            else -> null
        },
        isCurrent = isCurrent && !hidden,
        isPlaying = isPlaying && !hidden,
        activeTint = palette.accent,
        playingIndicatorColor = (detail ?: palette.onBackgroundVariant).takeIf { numbered },
        trackTitleColor = palette.onBackground.takeIf { numbered },
        alignAlbumTrackTrailing = numbered,
        // #280: o mesmo ••• horizontal da página, mesmo sem toque (inert).
        moreIcon = if (numbered) SfIcons.AlbumMoreHoriz else null,
        albumHidden = hidden,
        hiddenIcon = if (hidden) SfIcons.AlbumMinusCircle else null,
        searchPlayingStyle = true,
        inert = inert,
        modifier = modifier,
    )
}

/**
 * A capa que a paleta da página lê: a mesma que a página exibe — editada,
 * senão a cópia local do download, senão a remota. Paleta lendo a URL
 * remota enquanto a capa exibida era o arquivo local fazia cor e capa
 * discordarem (e offline a paleta nem tinha de onde ler).
 */
private fun albumPaletteCover(page: DetailPage, displayCover: String?): String? {
    if (page.type != BrowseType.ALBUM) return displayCover
    return displayCover
        ?: MetadataOverrides.albumEdit(page.browseId)?.cover?.takeIf { it.isNotBlank() }
        ?: page.thumbnailUrl
}

@Composable
private fun offlineAlbumCover(page: DetailPage): String? {
    val collections by Downloads.collections.collectAsStateWithLifecycle()
    val offlineVersion by OfflineAlbums.updates.collectAsStateWithLifecycle()
    val record = remember(page.browseId, offlineVersion) {
        OfflineAlbums.recordFor(page.browseId)
    }
    val local = remember(page.browseId, collections, offlineVersion) {
        existingLocalCover(record?.coverLocal)
            ?: existingLocalCover(collections[page.browseId]?.localArtwork)
    }
    if (page.type != BrowseType.ALBUM) return page.thumbnailUrl
    // #278: a capa editada vence a cópia local do download. Antes, com o
    // arquivo baixado, a imagem local (a original) podia ser desenhada
    // enquanto a paleta do chrome vinha da capa editada - a capa "voltava" e
    // os botões/barra/mini player ficavam na cor da editada. Editada que
    // sumiu do disco não segura a página no placeholder: cai na local.
    val edited = MetadataOverrides.albumEdit(page.browseId)?.cover
        ?.takeIf { it.isNotBlank() }
        ?.let { cover -> if (cover.startsWith("http")) cover else existingLocalCover(cover) }
    if (edited != null) return edited
    // Local primeiro, sem exigir igualdade com a URL remota da página: a
    // cópia guardada no download é a capa deste álbum, e é ela que abre
    // sem rede. Capa nova no catálogo não descarta esta antes de a nova
    // pousar no disco: mesmo com a URL da página diferente da guardada,
    // quem desenha é a cópia local até o registro trocar o arquivo —
    // trocar para a remota no meio deixava a página sem capa offline e
    // com a cor de outra arte online.
    return local ?: page.thumbnailUrl
}

/**
 * #283: a cópia local só vale se ainda estiver no disco. O sidecar da capa
 * do álbum baixado não entra na lista de artes referenciadas da limpeza de
 * órfãos (Downloads.referencedArtworkNames), que o apaga no arranque; o
 * registro continua apontando para um file:// que já não existe, e a página
 * do álbum caía no placeholder.
 */
private fun existingLocalCover(uri: String?): String? {
    if (uri == null) return null
    return when {
        uri.startsWith("content:") -> uri
        uri.startsWith("file:") -> {
            val path = if (uri.startsWith("file://")) {
                uri.substringAfter("file://")
            } else {
                uri.removePrefix("file:")
            }
            uri.takeIf { File(path).isFile }
        }
        else -> null
    }
}

/**
 * Largura de uma linha do layout. O TextLayoutResult não tem
 * getLineWidth; a largura é a diferença entre as bordas — em RTL a
 * linha encosta na direita, então coordenada sozinha enganaria.
 */
private fun TextLayoutResult.lineWidth(line: Int): Float =
    getLineRight(line) - getLineLeft(line)
