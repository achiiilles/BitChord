package com.music.bitchord.ui.components

import androidx.compose.ui.layout.ContentScale
import com.music.bitchord.ui.LocalPullToRefreshEnabled
import com.music.bitchord.ui.AppUiHost
import com.music.bitchord.ui.AppUi
import com.music.bitchord.sharedui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import com.music.bitchord.ui.player.MESH_CYCLE_MILLIS
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.WelcomeMeshPalettes
import com.music.bitchord.ui.player.cyclingMeshPalette
import com.music.bitchord.ui.player.additiveChrome
import com.music.bitchord.ui.player.chromeWhite
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.isMatchPending
import com.music.bitchord.data.model.isMatchMissing
import androidx.compose.ui.draw.alpha
import androidx.compose.material3.CircularProgressIndicator
import com.music.bitchord.data.model.artworkAt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.border

/**
 * The left and right inset every page's content sits at — the artist page's
 * edge, which every other page now shares, so a track row, a card or a
 * heading starts at the same place whichever page it is on.
 */
val PAGE_GUTTER = 16.dp

/**
 * The inset the floating chrome sits at: the mini player, the tab bar and the
 * top bar's controls. The same as [PAGE_GUTTER], so the bars' edges line up
 * with the content scrolling beneath them rather than sitting just outside it.
 */
val BAR_GUTTER = PAGE_GUTTER

/** Where a divider under a track row starts: clear of the 52dp of artwork. */
val ROW_DIVIDER_INSET = PAGE_GUTTER + 68.dp

/**
 * A numbered row's track-number column, the number centred in it: room for
 * three digits. It sits between two page gutters — the row's own on the left,
 * a matching gap before the title on the right — so the number has the same
 * space either side of it, counted from the screen edge.
 */
val TRACK_NUMBER_WIDTH = 24.dp

/**
 * The album track's number column at the page gutter: fixed width on every
 * row, with or without a star beside it, and wide enough for two digits. A
 * release runs past nine tracks, and a column sized for one digit pushes the
 * second one into the title.
 */
private val ALBUM_TRACK_NUMBER_WIDTH = 20.dp

/**
 * Diâmetro do círculo da seleção, vazio ou marcado: um só para os dois, para
 * o anel virar disco sem mudar de tamanho no meio do morph. 18dp na coluna de
 * 20dp do número — o respiro de 1dp de cada lado é o que separa o círculo do
 * título e da estrela, e o disco lê no peso dos outros glifos da página.
 */
private val ALBUM_SELECTION_CIRCLE_SIZE = 18.dp

/**
 * A caixa do check dentro do disco. O glifo que o app passa é o checkmark do
 * pacote SF (SfIcons.Check, o mesmo dos menus), desenhado no canvas de 31
 * unidades da família: em 16dp a tinta fica em torno de 10dp de largura, a
 * proporção do check dentro do círculo cheio da Apple, centrada no disco.
 */
private val ALBUM_SELECTION_CHECK_SIZE = 16.dp

/**
 * The star column, to the left of the number: on a favourite row the mini
 * star sits in it, in the page gutter the way the album header's library
 * star does. Fixed width, and drawn outside the row's flow, so neither the
 * number nor the title ever moves for it.
 */
private val ALBUM_TRACK_STAR_COLUMN_WIDTH = 12.dp

/** Space between an album track's number column and its title. */
private val ALBUM_NUMBER_TO_TITLE_GAP = 6.dp
private const val ALBUM_HIDDEN_MS = 200
private val ALBUM_HIDDEN_EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private const val ALBUM_SELECTION_FADE_MS = 200
private val ALBUM_SELECTION_EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private const val ALBUM_SELECTION_SPRING_DAMPING = 0.85f
private const val ALBUM_SELECTION_SPRING_STIFFNESS = 380f

/** Curva das trocas do app: o fade curto do selo de baixada/erro. */
private val DOWNLOAD_MARK_FADE_EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * A coluna da minutagem na tracklist de álbum: largura mínima fixa, medida
 * para "12:03" em labelMedium (12sp, semibold, letterSpacing 0,25) — o mais
 * largo que uma faixa comum mostra. Toda faixa gasta o mesmo espaço, então a
 * hora se alinha de uma para outra, encostada à direita.
 */
private val ALBUM_DURATION_MIN_WIDTH = 32.dp

/** Where a divider under a numbered row starts: at its title, past the number. */
val NUMBERED_ROW_DIVIDER_INSET =
    PAGE_GUTTER + ALBUM_TRACK_NUMBER_WIDTH + ALBUM_NUMBER_TO_TITLE_GAP

/**
 * How wide the floating bars at the foot of the page — the tab bar and the mini
 * player above it — are ever allowed to get.
 *
 * Both are fixed rows of controls with a fixed amount to say, not content that
 * benefits from room, and a phone is the width they were spaced for. Run right
 * across a tablet the four tabs end up a hand apart with their labels marooned
 * in the middle of nothing, and the mini player puts its artwork and its buttons
 * at opposite ends of the screen with a lake of frosted glass between. Past this
 * they stop growing and centre themselves over the page instead.
 *
 * Set clear of the widest phone (448dp less the two [PAGE_GUTTER]s is 428dp), so
 * on a phone it does nothing and the bars still line up with the page's content.
 */
val FLOATING_BAR_MAX_WIDTH = 440.dp

/**
 * Width of a card in the compact carousels — home shelves, library shelves and
 * the artist page's releases alike.
 *
 * Sized so a phone-width row shows two cards whole with the edge of a third
 * showing: enough to say the row scrolls without a card being half a card.
 */
val SHELF_CARD_WIDTH = 150.dp

/**
 * A track's thumbnail box at [height]: square for a song, 16:9 at the same
 * height for a music video — its picture's own shape, as YouTube Music lists
 * one, rather than a still cropped into a square — unless the listener asked
 * for square, see [VideoThumbnails].
 */
fun Modifier.trackArtSize(height: Dp, isVideo: Boolean): Modifier =
    if (isVideo && !VideoThumbnails.square) size(width = height * (16f / 9f), height = height) else size(height)

/**
 * The "Square video thumbnails" setting, as every surface that sizes a music
 * video reads it. Compose state rather than a flow so a plain read anywhere in
 * composition follows it, [trackArtSize] and [VIDEO_CARD_WIDTH][com.music.bitchord.ui.screens.VIDEO_CARD_WIDTH]
 * included, without each caller collecting it.
 */
object VideoThumbnails {
    var square by mutableStateOf(false)
}

/** Share of the row a page of tracks takes, so the next page peeks in past it. */
private const val TRACK_COLUMN_FRACTION = 0.88f

/**
 * How wide a sideways-paging column of track rows is ever allowed to get.
 *
 * A fraction alone is a phone measurement wearing a percent sign, and a track row is
 * artwork, a title and a subtitle, none of which have any use for more room. At
 * 88% of a tablet the row's contents stay their own size and the space all lands
 * between the title and the overflow button, so four songs eat the width of the
 * screen and read as a page half-filled rather than a shelf.
 *
 * 400dp clears what the widest phone asks for (0.88 of 448dp is 394dp), so every
 * phone keeps the width the fraction gives it and only a tablet is held back —
 * to a column near a phone's own width, which is the size these rows were drawn
 * at, with the next page showing beside it.
 */
private val TRACK_COLUMN_MAX_WIDTH = 400.dp

/**
 * How wide a column of track rows should be in a row [available] wide — shared
 * by Home's Recents, an artist's Top songs, and the skeletons that stand in for
 * them, which have to agree to the pixel or the page jumps when the data lands.
 */
fun trackColumnWidth(available: Dp): Dp =
    minOf(available * TRACK_COLUMN_FRACTION, TRACK_COLUMN_MAX_WIDTH)

/** How many cards sit across a library grid row, and how wide each lands. */
data class LibraryGridSpec(val columns: Int, val cardWidth: Dp)

/**
 * The narrowest a library grid card is let get before another column gives way.
 *
 * Deliberately the same 140.dp minimum the Local Music and Downloads grids pass
 * to `GridCells.Adaptive`, so a cover on a "Show all" page is the same size as
 * the same cover on those pages rather than noticeably smaller.
 */
private val LIBRARY_GRID_MIN_CARD_WIDTH = 140.dp

/** Gap between cards in a library grid, in both directions. */
val LIBRARY_GRID_SPACING = 12.dp

private const val LIBRARY_GRID_MIN_COLUMNS = 2

/** Library shelves never grow past this many across, however wide the screen. */
private const val LIBRARY_GRID_MAX_COLUMNS = 5

/**
 * How a Library shelf's full "Show all" page lays out as a grid, in
 * [available] dp of row — see `LibraryGridPage`.
 *
 * Columns follow from [LIBRARY_GRID_MIN_CARD_WIDTH] — as many as fit — rather
 * than from a fixed count, so a phone settles on 2 and a tablet fills out
 * towards the 5-column ceiling. This is the same arithmetic `GridCells.Adaptive`
 * runs, at the same minimum, gutter and spacing the Local Music and Downloads
 * grids use, which is what keeps a card here the size of a card there. Every
 * width is already in dp, which is what
 * makes this "based on device width and dpi" rather than a raw pixel count: a
 * dp reads the same physical size on a 420ppi phone as on a 160ppi tablet, so
 * the column count tracks how much room there actually is rather than how
 * many pixels the panel happens to report.
 *
 * The shelf's own preview row on the Library page itself is unrelated — it
 * keeps the fixed [SHELF_CARD_WIDTH] every other shelf uses and a flat
 * five-card cap rather than a width-derived one, so a card is the same size
 * whether the row it's in scrolls or not. See `LibraryGridShelf`.
 */
fun libraryGrid(available: Dp): LibraryGridSpec {
    val raw = ((available + LIBRARY_GRID_SPACING) / (LIBRARY_GRID_MIN_CARD_WIDTH + LIBRARY_GRID_SPACING))
        .toInt()
    val columns = raw.coerceIn(LIBRARY_GRID_MIN_COLUMNS, LIBRARY_GRID_MAX_COLUMNS)
    val cardWidth = (available - LIBRARY_GRID_SPACING * (columns - 1)) / columns
    return LibraryGridSpec(columns, cardWidth)
}

/**
 * One track row, used by search, library and detail pages.
 *
 * Swiping it either way queues the track or plays it next, per
 * [AppSettings.swipeToPlayNext] — the row springs back rather than
 * dismissing, since nothing is being removed. Long-press opens the actions
 * menu.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: Song,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    /**
     * What the trailing ⋮ does, when it should differ from [onLongPress].
     *
     * Defaults to the long-press, since on most pages the two are the same
     * menu. Downloads is the exception: holding a row there starts a
     * multi-selection, and the ⋮ has to stay the actions sheet rather than
     * silently tick a checkbox.
     */
    onMore: (() -> Unit)? = null,
    onSwipeToQueue: (() -> Unit)? = null,
    /**
     * Desliga o arrasto sem desmontar o [SwipeToQueueBox]: a linha continua
     * composta no mesmo lugar, com o mesmo estado, e só o gesto morre. É o
     * que o modo seleção da tracklist do álbum usa — trocar o wrapper por
     * null remontava a linha e o morph número/círculo nascia já no valor
     * final, num quadro só. Sem [onSwipeToQueue] não há wrapper nenhum,
     * como sempre.
     */
    queueSwipeEnabled: Boolean = true,
    /**
     * A faixa de fila cresce com o arrasto: o "+" sai pequeno e chega ao
     * tamanho padrão, em vez de aparecer no tamanho final. Ligado só na
     * tracklist da página de álbum; nas outras listas fica o desenho de hoje.
     */
    queueSwipeGrows: Boolean = false,
    /**
     * A cor do "+" da faixa de fila. Padrão: a de hoje. A tracklist de álbum
     * passa o azul da aba (SELECTED_TAB_BLUE).
     */
    queueSwipePlusTint: Color = MaterialTheme.colorScheme.primary,
    /**
     * What the row paints over the swipe reveal as it slides back.
     *
     * It has to be the colour of the page the row is *on*, not the theme's
     * background — an album page tinted from its sleeve would otherwise drag a
     * black band across itself on every swipe.
     */
    rowBackground: Color = MaterialTheme.colorScheme.background,
    /**
     * Drawn in place of the artwork, for lists where every row would otherwise
     * repeat the same cover — an album's own track listing.
     */
    trackNumber: Int? = null,
    /**
     * The artist line, and the track number when there is one.
     *
     * A page tinted from its artwork wants this brighter than the flat feeds
     * do: the usual dim grey is pitched against black, and against a mid-toned
     * wash it stops being legible as a second line and starts disappearing.
     */
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    /**
     * What the badge on an already-downloaded row is tinted, or null to leave
     * those rows unmarked.
     *
     * Null is for the Downloads page itself, where every row qualifies and the
     * badge would say nothing. The colour is a parameter for the same reason
     * [subtitleColor] is: a page tinted from its artwork draws its accent from
     * the sleeve, and the theme's primary against that wash is exactly the
     * kind of thing that reads as pasted on.
     */
    downloadedTint: Color? = MaterialTheme.colorScheme.primary,
    /** Shows a small downloaded mark after the title when a page opts in. */
    showDownloadedMarkAfterTitle: Boolean = false,
    /** O desenho do selo. O app passa SfIcons.DownloadFill; o desktop fica com o daqui. */
    downloadedMarkIcon: ImageVector = ArrowDownCircleFillVector,
    /** Null deixa cada selo no tamanho que já tinha: 16dp na ponta, 14dp depois do título. */
    downloadedMarkSize: Dp? = null,
    /**
     * O selo de arquivo do aparelho: mora na coluna do baixado, à direita
     * antes do ⋮ — nunca depois do título. O app passa a pasta do pacote
     * SF, que lê "arquivo" de imediato e difere da setinha de download.
     */
    trailingMarkIcon: ImageVector? = null,
    /** O que o TalkBack chama o selo acima. */
    trailingMarkDescription: String? = null,
    /**
     * O download desta faixa falhou: o selo depois do título vira o glifo de
     * erro no mesmo tamanho e lugar. Só a tracklist do álbum passa isto; falso
     * em todo o resto.
     */
    downloadFailed: Boolean = false,
    /** O desenho do erro (o app passa SfIcons.ErrorOutline); null não marca. */
    downloadFailedIcon: ImageVector? = null,
    /** Toque no selo de erro: tenta de novo só esta faixa. */
    onRetryDownload: (() -> Unit)? = null,
    /**
     * Ocupa o lugar da minutagem na tracklist de álbum, "Sem arquivo", para a
     * linha cujo arquivo sumiu. Null mantém a duração de hoje.
     */
    trailingNote: String? = null,
    /** Whether this row is the current item in the player's queue. */
    isCurrent: Boolean = false,
    /** Distinguishes active playback from the same current item while paused. */
    isPlaying: Boolean = false,
    /** Accent supplied by artwork-tinted pages. */
    activeTint: Color = MaterialTheme.colorScheme.primary,
    /** Search results use artwork bars instead of the usual current-song icon. */
    searchPlayingStyle: Boolean = false,
    /** True while a Downloads row belongs to the current multi-selection. */
    selected: Boolean = false,
    /**
     * Leads the artist line with the tier the row's source offered — Lossless,
     * Hi-Res Lossless, Dolby Atmos, High quality — for lists where rows from
     * different catalogues sit side by side: the Addons search.
     */
    showSourceQuality: Boolean = false,
    /**
     * Moves the album row's duration and trailing menu into alignment with its divider.
     */
    alignAlbumTrackTrailing: Boolean = false,
    /** Glifo do ⋮ da tracklist do álbum; null mantém o MoreVert do Material. */
    moreIcon: ImageVector? = null,
    compactAlbumTracklist: Boolean = false,
    artistMetadataChrome: Boolean = false,
    /** #185: superfície do E no modo chrome (a do mini player); null mantém o E de hoje. */
    artistBadgeSurface: Color? = null,
    /**
     * #206: cor da telha do E fora do modo chrome (o claro de tinta escura);
     * null mantém o E na cor do título. Só a tracklist do álbum passa.
     */
    artistBadgeColor: Color? = null,
    trackTitleFontWeight: FontWeight? = null,
    trackSubtitleFontWeight: FontWeight? = null,
    trackNumberFontWeight: FontWeight? = null,
    reserveAlbumTrackStarSpace: Boolean = false,
    /** This track is a favourite — the mini star by its number on album rows. */
    trackLiked: Boolean = false,
    trackTitleColor: Color? = null,
    /**
     * Toque no nome do artista dentro do subtítulo. Só a tracklist do álbum
     * passa isto; nas outras listas é null e o subtítulo é o texto de hoje.
     */
    onArtistClick: ((browseId: String, name: String) -> Unit)? = null,
    /**
     * A control of the page's own, drawn just ahead of the ⋮ — the Cached
     * songs folder's per-track download button. Null on every other list.
     */
    trailing: (@Composable () -> Unit)? = null,
    /**
     * Linha de só leitura: desenha a linha inteira, inclusive o ⋮, e não
     * responde a toque nenhum. É o que a página de informações do álbum usa
     * para mostrar a tracklist sem que ela seja uma lista de verdade.
     */
    inert: Boolean = false,
    /**
     * Só a tracklist da página de álbum: o toque longo na linha entra no modo
     * de seleção, sem capturar a linha nem levantar o card do menu. Falso em
     * todo o resto: o toque longo é o de hoje.
     */
    longPressSelects: Boolean = false,
    /**
     * Estado da linha no modo seleção (null fora dele): false desenha o círculo
     * vazio no lugar do número; true desenha o check, o fundo leve e o
     * indicador de tocando discreto ao lado do título.
     */
    selectionChecked: Boolean? = null,
    /**
     * O check da faixa marcada, desenhado dentro do disco da cor de
     * destaque. A página de álbum passa o checkmark do pacote SF do app
     * (SfIcons.Check); null mantém o CheckCircle do Material de antes, para
     * quem não tem o pacote (o desktop) não mudar.
     */
    selectionCheckIcon: ImageVector? = null,
    /**
     * A cor do check dentro do disco. O padrão é o branco de antes; a página
     * de álbum passa palette.onAccent (preto ou branco pela luminância do
     * accent), porque no tema escuro o accent é claro e o check branco
     * sumia nele.
     */
    selectionCheckTint: Color = Color.White,
    /** "Reduzir animação" do app: a seleção troca de estado sem morph. */
    selectionReduceMotion: Boolean = false,
    /**
     * Primeira linha da tracklist: o lavado da seleção sobe 1dp sobre a faixa
     * da divisória do cabeçalho, para o bloco marcado não nascer com entalhe
     * nas bordas. Falso em todo o resto.
     */
    selectionWashExtendsTop: Boolean = false,
    /**
     * Cor cheia do lavado do item marcado. Null mantém o lavado de sempre
     * (accent a 10%); a página de álbum passa a cor percebida da barra de
     * navegação, para o item marcado ler como a mesma superfície dela.
     */
    selectionWashColor: Color? = null,
    /**
     * Cor cheia do disco do check. Null mantém o accent; a página de álbum
     * passa a mesma cor do lavado, com [selectionDiscEdgeColor] de fio para
     * o disco não sumir sobre o fundo igual.
     */
    selectionDiscColor: Color? = null,
    /** Fio em volta do disco do check; transparente = sem fio, como antes. */
    selectionDiscEdgeColor: Color = Color.Transparent,
    /** Espessura do fio do disco; a página passa a da barra de navegação. */
    selectionDiscEdgeWidth: Dp = 1.dp,
    /**
     * Faixa oculta neste álbum: linha cinza, ⊖ no lugar do número, sem
     * indicador de tocando. Falso em todo o resto: nenhuma outra lista muda.
     */
    albumHidden: Boolean = false,
    /** O ⊖ desenhado na coluna do número (o SfIcons do app); null não desenha. */
    hiddenIcon: ImageVector? = null,
    /**
     * Cor do indicador de tocando (▶ e as barrinhas) na coluna do número.
     * Null mantém a de hoje. A tracklist do álbum passa o subtitleColor
     * (palette.onBackgroundVariant), a cor do artista, do ano e das faixas.
     */
    playingIndicatorColor: Color? = null,
    /**
     * #191: cor do número da faixa; null mantém [subtitleColor]. Só a
     * tracklist do álbum passa palette.onBackgroundTint.
     */
    trackNumberColor: Color? = null,
    /**
     * #200: cor da linha do artista (a segunda linha da tracklist do álbum).
     * Null mantém a de hoje (o chrome aditivo de [artistMetadataChrome]); com
     * um valor, os artistas são pintados nessa cor e a linha perde o blend
     * aditivo — o E continua gateado por [artistMetadataChrome], como está.
     * Só a tracklist do álbum passa palette.onBackgroundVariant.
     */
    artistLineColor: Color? = null,
) {
    SwipeToQueueBox(
        onSwipeToQueue = onSwipeToQueue,
        modifier = modifier,
        enabled = queueSwipeEnabled,
        growsWithDrag = queueSwipeGrows,
        plusTint = queueSwipePlusTint,
    ) {
        SongRowContent(
            song = song,
            onClick = onClick,
            onLongPress = onLongPress,
            onMore = onMore ?: onLongPress,
            modifier = if (onSwipeToQueue != null) Modifier.background(rowBackground) else modifier,
            trackNumber = trackNumber,
            subtitleColor = subtitleColor,
            trackNumberColor = trackNumberColor,
            downloadedTint = downloadedTint,
            showDownloadedMarkAfterTitle = showDownloadedMarkAfterTitle,
            downloadedMarkIcon = downloadedMarkIcon,
            downloadedMarkSize = downloadedMarkSize,
            trailingMarkIcon = trailingMarkIcon,
            trailingMarkDescription = trailingMarkDescription,
            downloadFailed = downloadFailed,
            downloadFailedIcon = downloadFailedIcon,
            onRetryDownload = onRetryDownload,
            trailingNote = trailingNote,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            activeTint = activeTint,
            searchPlayingStyle = searchPlayingStyle,
            selected = selected,
            showSourceQuality = showSourceQuality,
            alignAlbumTrackTrailing = alignAlbumTrackTrailing,
            moreIcon = moreIcon,
            compactAlbumTracklist = compactAlbumTracklist,
            artistMetadataChrome = artistMetadataChrome,
            artistBadgeSurface = artistBadgeSurface,
            artistBadgeColor = artistBadgeColor,
            artistLineColor = artistLineColor,
            trackTitleFontWeight = trackTitleFontWeight,
            trackSubtitleFontWeight = trackSubtitleFontWeight,
            trackNumberFontWeight = trackNumberFontWeight,
            reserveAlbumTrackStarSpace = reserveAlbumTrackStarSpace,
            trackLiked = trackLiked,
            trackTitleColor = trackTitleColor,
            onArtistClick = onArtistClick,
            trailing = trailing,
            inert = inert,
            longPressSelects = longPressSelects,
            selectionChecked = selectionChecked,
            selectionCheckIcon = selectionCheckIcon,
            selectionCheckTint = selectionCheckTint,
            selectionReduceMotion = selectionReduceMotion,
            selectionWashExtendsTop = selectionWashExtendsTop,
            selectionWashColor = selectionWashColor,
            selectionDiscColor = selectionDiscColor,
            selectionDiscEdgeColor = selectionDiscEdgeColor,
            selectionDiscEdgeWidth = selectionDiscEdgeWidth,
            albumHidden = albumHidden,
            hiddenIcon = hiddenIcon,
            playingIndicatorColor = playingIndicatorColor,
        )
    }
}

/**
 * A mesma linha, desenhada para dentro do card de um toque longo: sem gutter,
 * sem toque e sem o ⋮. Vive aqui, ao lado de [SongRowContent], para nao virar
 * uma segunda copia do desenho da linha que envelhece sozinha.
 */
@Composable
fun SongRowPreview(
    song: Song,
    modifier: Modifier = Modifier,
    trackNumber: Int? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    downloadedTint: Color? = null,
    showDownloadedMarkAfterTitle: Boolean = false,
    downloadedMarkIcon: ImageVector = ArrowDownCircleFillVector,
    downloadedMarkSize: Dp? = null,
    trailingMarkIcon: ImageVector? = null,
    trailingMarkDescription: String? = null,
    trailingNote: String? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    activeTint: Color = MaterialTheme.colorScheme.primary,
    searchPlayingStyle: Boolean = false,
    showSourceQuality: Boolean = false,
    alignAlbumTrackTrailing: Boolean = false,
    compactAlbumTracklist: Boolean = false,
    artistMetadataChrome: Boolean = false,
    trackTitleFontWeight: FontWeight? = null,
    trackSubtitleFontWeight: FontWeight? = null,
    trackNumberFontWeight: FontWeight? = null,
    reserveAlbumTrackStarSpace: Boolean = false,
    trackLiked: Boolean = false,
    trackTitleColor: Color? = null,
    playingIndicatorColor: Color? = null,
) {
    SongRowContent(
        song = song,
        // Sem gesto nenhum no card: o toque tem de chegar na placa, que abre o
        // album, e nao na linha. Ver P4.
        onClick = {},
        onLongPress = null,
        onMore = null,
        // Ocupa a caixa inteira da placa, para a linha assentar no mesmo centro
        // em que ela estava na lista.
        modifier = modifier.fillMaxSize(),
        trackNumber = trackNumber,
        subtitleColor = subtitleColor,
        downloadedTint = downloadedTint,
        showDownloadedMarkAfterTitle = showDownloadedMarkAfterTitle,
        downloadedMarkIcon = downloadedMarkIcon,
        downloadedMarkSize = downloadedMarkSize,
        trailingMarkIcon = trailingMarkIcon,
        trailingMarkDescription = trailingMarkDescription,
        trailingNote = trailingNote,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        activeTint = activeTint,
        searchPlayingStyle = searchPlayingStyle,
        selected = false,
        showSourceQuality = showSourceQuality,
        alignAlbumTrackTrailing = alignAlbumTrackTrailing,
        compactAlbumTracklist = compactAlbumTracklist,
        artistMetadataChrome = artistMetadataChrome,
        trackTitleFontWeight = trackTitleFontWeight,
        trackSubtitleFontWeight = trackSubtitleFontWeight,
        trackNumberFontWeight = trackNumberFontWeight,
        reserveAlbumTrackStarSpace = reserveAlbumTrackStarSpace,
        trackLiked = trackLiked,
        trackTitleColor = trackTitleColor,
        playingIndicatorColor = playingIndicatorColor,
        trailing = null,
        preview = true,
    )
}

/**
 * Wraps content with a swipe gesture revealing [QueueSwipeBackground] that
 * triggers [onSwipeToQueue] when swiped past 45% of width and snaps back.
 * If [onSwipeToQueue] is null, renders [content] directly.
 *
 * [enabled] falso mantém o wrapper composto e só desliga o arrasto: quem
 * entra e sai de um modo em que o swipe não vale (a seleção da tracklist
 * do álbum) não remonta o conteúdo, então o estado dele — as animações da
 * linha — atravessa a troca em vez de nascer no valor final.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToQueueBox(
    onSwipeToQueue: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Falso desliga o arrasto mantendo o wrapper; o padrão é o de hoje. */
    enabled: Boolean = true,
    /** O "+" cresce com o arrasto. Desligado, tudo igual a hoje. */
    growsWithDrag: Boolean = false,
    /** A cor do "+". O padrão é a de hoje. */
    plusTint: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit,
) {
    if (onSwipeToQueue == null) {
        content()
        return
    }

    val haptics = rememberHaptics()
    val swipeStateHolder = remember { mutableStateOf<SwipeToDismissBoxState?>(null) }
    var boxWidth by remember { mutableFloatStateOf(0f) }

    val currentOnSwipeToQueue by rememberUpdatedState(onSwipeToQueue)
    val currentEnabled by rememberUpdatedState(enabled)

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled && currentEnabled &&
                currentOnSwipeToQueue != null
            ) {
                val offset = try { swipeStateHolder.value?.requireOffset() ?: 0f } catch (e: Exception) { 0f }
                // Only queue if the physical drag reached half the box width, ignoring short accidental flings.
                // Só o arrasto para a esquerda (offset negativo) enfileira.
                if (offset <= -boxWidth * 0.45f) {
                    haptics.play(Haptic.Select)
                    currentOnSwipeToQueue?.invoke()
                }
            }
            false // never actually dismiss; snap back
        },
        positionalThreshold = { distance -> distance * 0.5f },
    )
    swipeStateHolder.value = swipeState

    // The row reveals "Queue" from the first pixel of the drag, but it only
    // *commits* past 45% of the width — so without this the label is a promise
    // the finger can't check. One light tick at the crossing is the whole point:
    // let go now and it queues.
    LaunchedEffect(swipeState, boxWidth) {
        if (boxWidth <= 0f) return@LaunchedEffect
        val armAt = boxWidth * 0.45f
        var armed = false
        snapshotFlow { try { swipeState.requireOffset() } catch (e: Exception) { 0f } }
            .collect { offset ->
                // Arrasto desligado no meio do gesto (entrou na seleção):
                // desarma em silêncio, sem tique pelo caminho de volta.
                if (!currentEnabled) {
                    armed = false
                    return@collect
                }
                // Só o sentido que vale (para a esquerda) arma o tique.
                val travelled = -offset
                when {
                    !armed && travelled >= armAt -> {
                        armed = true
                        haptics.play(Haptic.Tick)
                    }
                    // Silent, and with hysteresis: dragging back under the line
                    // re-arms, but so does the spring-back after a successful
                    // queue, and that must not buzz the same gesture twice.
                    armed && travelled < armAt * 0.8f -> armed = false
                }
            }
    }

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier.onSizeChanged { boxWidth = it.width.toFloat() },
        // Um lado só, como no Apple Music: a linha corre para a esquerda e o
        // mais aparece à direita. O outro sentido fica morto, e com ele some
        // o enfileiramento por escorregão quando a página é passada. Com
        // enabled falso os dois lados morrem e a caixa vira só o lugar onde
        // a linha mora: sem gesto, sem fundo revelado (o offset fica em 0).
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = enabled,
        backgroundContent = { QueueSwipeBackground(swipeState, growsWithDrag = growsWithDrag, plusTint = plusTint) },
    ) {
        // O lado desativado ainda recebe o resto do rubber-band (offset
        // positivo). Cancela esse resto para a linha não andar um pixel.
        Box(
            modifier = Modifier.offset {
                val dx = try { swipeState.requireOffset() } catch (e: Exception) { 0f }
                IntOffset(if (dx > 0f) -dx.roundToInt() else 0, 0)
            },
        ) {
            content()
        }
    }
}

/** O "+" da faixa de fila nas outras listas: playlists, busca, biblioteca. */
private val QUEUE_PLUS_SIZE = 22.dp

/** O "+" da tracklist de álbum, onde ele cresce: um passo acima dos 22dp. */
private val QUEUE_PLUS_GROWN_SIZE = 32.dp

/** De onde ele sai no primeiro pixel do arrasto: pequeno, não invisível. */
private val QUEUE_PLUS_MIN_SIZE = 6.dp

/** O recuo da ponta em que ele desenha hoje (PAGE_GUTTER + 24dp = 40dp). */
private val QUEUE_PLUS_INSET = PAGE_GUTTER + 24.dp

/**
 * O arrasto em que ele chega ao tamanho e ao lugar no mesmo quadro: a faixa
 * revelada com o dobro do centro do mais (2 x 53dp = 106dp), que é a largura
 * em que ele, centrado nela, cai exatamente onde sempre caiu.
 */
private val QUEUE_PLUS_REACH = (QUEUE_PLUS_INSET + QUEUE_PLUS_GROWN_SIZE / 2) * 2

/**
 * A resistência do puxe do app (IosOverscroll.kt, rubberBandConstant = 0,55),
 * aplicada ao crescimento: a mesma curva, normalizada para chegar a 1 no
 * alcance. Cresce depressa no começo e achega no fim, em vez de subir reto.
 */
private const val QUEUE_PLUS_RESISTANCE = 0.55f

private fun queuePlusGrowth(t: Float): Float {
    val c = QUEUE_PLUS_RESISTANCE
    val x = t.coerceIn(0f, 1f)
    val full = 1f - 1f / (1f + c)
    return ((1f - 1f / (1f + c * x)) / full).coerceIn(0f, 1f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSwipeBackground(
    swipeState: SwipeToDismissBoxState,
    /** O "+" cresce com o arrasto. Desligado, esta função desenha o de hoje. */
    growsWithDrag: Boolean = false,
    /** A cor do "+" desenhado aqui. */
    plusTint: Color = MaterialTheme.colorScheme.primary,
) {
    val bandColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                val offset = try { swipeState.requireOffset() } catch (e: Exception) { 0f }
                if (offset < 0f) {
                    clipRect(left = size.width + offset, top = 0f, right = size.width, bottom = size.height) {
                        this@drawWithContent.drawContent()
                    }
                }
            }
            .drawBehind {
                // 1dp além em cima e embaixo: a divisória (1dp, recuada nas
                // pontas) encosta na faixa, e onde ela acaba a faixa não fica
                // mais fina.
                val bleed = 1.dp.toPx()
                drawRect(
                    color = bandColor,
                    topLeft = Offset(0f, -bleed),
                    size = Size(size.width, size.height + bleed * 2f),
                )
            },
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (!growsWithDrag) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = plusTint,
                modifier = Modifier
                    .padding(end = QUEUE_PLUS_INSET)
                    .size(QUEUE_PLUS_SIZE),
            )
        } else {
            val restCenterPx = with(LocalDensity.current) {
                (QUEUE_PLUS_INSET + QUEUE_PLUS_GROWN_SIZE / 2).toPx()
            }
            val reachPx = with(LocalDensity.current) { QUEUE_PLUS_REACH.toPx() }
            val minScale = QUEUE_PLUS_MIN_SIZE / QUEUE_PLUS_GROWN_SIZE
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = plusTint,
                modifier = Modifier
                    .padding(end = QUEUE_PLUS_INSET)
                    .size(QUEUE_PLUS_GROWN_SIZE)
                    .graphicsLayer {
                        // O mesmo deslocamento que a linha já usa para sair de
                        // baixo do dedo: sem animação nova e sem recompor.
                        val travel = try {
                            (-swipeState.requireOffset()).coerceAtLeast(0f)
                        } catch (e: Exception) {
                            0f
                        }
                        val growth = queuePlusGrowth(travel / reachPx)
                        val scale = minScale + (1f - minScale) * growth
                        scaleX = scale
                        scaleY = scale
                        // Centrado na faixa revelada: sai da ponta e pousa no
                        // lugar de hoje quando a faixa tem os 106dp; daí em
                        // diante acompanha o dedo no tamanho final.
                        translationX = restCenterPx - travel / 2f
                    },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongRowContent(
    song: Song,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    onMore: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trackNumber: Int? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trackNumberColor: Color? = null,
    /** #200: cor fixa da linha do artista; null mantém o chrome aditivo de hoje. */
    artistLineColor: Color? = null,
    downloadedTint: Color? = MaterialTheme.colorScheme.primary,
    showDownloadedMarkAfterTitle: Boolean = false,
    downloadedMarkIcon: ImageVector = ArrowDownCircleFillVector,
    downloadedMarkSize: Dp? = null,
    trailingMarkIcon: ImageVector? = null,
    trailingMarkDescription: String? = null,
    downloadFailed: Boolean = false,
    downloadFailedIcon: ImageVector? = null,
    onRetryDownload: (() -> Unit)? = null,
    trailingNote: String? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    activeTint: Color = MaterialTheme.colorScheme.primary,
    searchPlayingStyle: Boolean = false,
    selected: Boolean = false,
    showSourceQuality: Boolean = false,
    alignAlbumTrackTrailing: Boolean = false,
    moreIcon: ImageVector? = null,
    compactAlbumTracklist: Boolean = false,
    artistMetadataChrome: Boolean = false,
    /** #185: superfície do E no modo chrome (a do mini player); null mantém o E de hoje. */
    artistBadgeSurface: Color? = null,
    artistBadgeColor: Color? = null,
    trackTitleFontWeight: FontWeight? = null,
    trackSubtitleFontWeight: FontWeight? = null,
    trackNumberFontWeight: FontWeight? = null,
    reserveAlbumTrackStarSpace: Boolean = false,
    trackLiked: Boolean = false,
    trackTitleColor: Color? = null,
    playingIndicatorColor: Color? = null,
    /** Toque no nome do artista dentro do subtítulo; null nas outras listas. */
    onArtistClick: ((browseId: String, name: String) -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /**
     * Desenha a linha como a placa de um card levantado: sem o gutter da
     * pagina, sem os toques e sem o ⋮. E o que o card do toque longo usa no
     * lugar da foto capturada, para o equalizador continuar andando.
     */
    preview: Boolean = false,
    inert: Boolean = false,
    longPressSelects: Boolean = false,
    selectionChecked: Boolean? = null,
    selectionCheckIcon: ImageVector? = null,
    selectionCheckTint: Color = Color.White,
    selectionReduceMotion: Boolean = false,
    selectionWashExtendsTop: Boolean = false,
    /**
     * Cor cheia do lavado do item marcado. Null mantém o lavado de sempre
     * (accent a 10%); a página de álbum passa a cor percebida da barra de
     * navegação, para o item marcado ler como a mesma superfície dela.
     */
    selectionWashColor: Color? = null,
    /**
     * Cor cheia do disco do check. Null mantém o accent; a página de álbum
     * passa a mesma cor do lavado, com [selectionDiscEdgeColor] de fio para
     * o disco não sumir sobre o fundo igual.
     */
    selectionDiscColor: Color? = null,
    /** Fio em volta do disco do check; transparente = sem fio, como antes. */
    selectionDiscEdgeColor: Color = Color.Transparent,
    /** Espessura do fio do disco; a página passa a da barra de navegação. */
    selectionDiscEdgeWidth: Dp = 1.dp,
    albumHidden: Boolean = false,
    hiddenIcon: ImageVector? = null,
) {
    val hiddenAlpha by animateFloatAsState(
        targetValue = if (albumHidden) 1f else 0f,
        animationSpec = tween(durationMillis = ALBUM_HIDDEN_MS, easing = ALBUM_HIDDEN_EASING),
        label = "album hidden",
    )
    val baseTitleColor by animateColorAsState(
        targetValue = if (isCurrent && !searchPlayingStyle) activeTint
            else trackTitleColor ?: MaterialTheme.colorScheme.onBackground,
        label = "song row title",
    )
    val titleColor = lerp(baseTitleColor, subtitleColor, hiddenAlpha)
    // Modo seleção da tracklist do álbum (selectionChecked != null): o número,
    // a estrela e o indicador saem por fade e escala; o anel vazio e o check
    // entram por cima, no mesmo lugar. selectionAmount e checkedAmount animam
    // os dois sentidos, e selectionWash é o fundo lavado só das marcadas.
    // O lavado e a coluna andam no mesmo tween, e a faixa da divisória (na
    // página) usa a mesma duração e curva: o bloco marcado entra e sai como
    // uma peça só, sem fio de fundo aparecendo entre a linha e a divisória.
    // Com "reduzir animação" os três trocam no mesmo quadro.
    val selectionFadeMs = if (selectionReduceMotion) 0 else ALBUM_SELECTION_FADE_MS
    val selectionAmount by animateFloatAsState(
        targetValue = if (selectionChecked != null) 1f else 0f,
        animationSpec = tween(
            durationMillis = selectionFadeMs,
            easing = ALBUM_SELECTION_EASING,
        ),
        label = "album selection column",
    )
    val checkedAmount by animateFloatAsState(
        targetValue = if (selectionChecked == true) 1f else 0f,
        animationSpec = if (selectionReduceMotion) {
            tween(durationMillis = 0)
        } else {
            spring(
                dampingRatio = ALBUM_SELECTION_SPRING_DAMPING,
                stiffness = ALBUM_SELECTION_SPRING_STIFFNESS,
            )
        },
        label = "album selection check",
    )
    val selectionWash by animateFloatAsState(
        targetValue = if (selectionChecked == true) 1f else 0f,
        animationSpec = tween(
            durationMillis = selectionFadeMs,
            easing = ALBUM_SELECTION_EASING,
        ),
        label = "album selection wash",
    )
    val activeBackground by animateColorAsState(
        targetValue = when {
            (isCurrent && !searchPlayingStyle) || selected -> activeTint.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        label = "song row background",
    )
    // A Spotify track still being matched to a YouTube Music song, or one that
    // has no match: shown, but not something a tap or a menu can act on.
    val matching = song.isMatchPending
    val unavailable = song.isMatchMissing
    val hasAlbumArtist = song.artist.isNotBlank()
    val subtitle = if (!compactAlbumTracklist || hasAlbumArtist) {
        listOfNotNull(
            song.artist.takeIf { it.isNotBlank() },
            song.downloadFormat,
        ).joinToString(" · ")
    } else {
        ""
    }
    val quality = if (!compactAlbumTracklist || hasAlbumArtist) {
        if (showSourceQuality) song.sourceQualityBadge() else null
    } else {
        null
    }
    val hasSubtitle = if (compactAlbumTracklist) {
        hasAlbumArtist
    } else {
        subtitle.isNotBlank() || quality != null
    }
    // #200: com cor fixa para a linha do artista, ela perde o blend aditivo
    // do chrome (que somava a tinta clara ao fundo colorido da página e
    // virava salmão) e é pintada direto na cor pedida. O E e o resto do
    // chrome continuam gateados por artistMetadataChrome, iguais.
    val artistLineChrome = artistLineColor == null &&
        artistMetadataChrome &&
        song.artist.isNotBlank() &&
        subtitle.startsWith(song.artist)
    val artistChromeColor = if (artistMetadataChrome) chromeWhite(0.55f) else subtitleColor
    val artistLineText = artistLineColor ?: subtitleColor
    val artistChromeModifier = if (artistMetadataChrome) {
        Modifier.additiveChrome(enabled = true)
    } else {
        Modifier
    }
    // #185: com a superfície do chrome o E ganha a telha do mini player e a
    // letra pintada na cor do título; sem ela o E continua como era (a linha do
    // artista não muda).
    val badgeChromeSurface = if (artistMetadataChrome) artistBadgeSurface else null
    // #234: na tracklist do álbum, a linha com artista (o feat) fica mais
    // justa: entrelinha menor no título e no artista e 0dp entre os dois
    // (vão visual ~2,5dp). Só com subtítulo; o resto igual.
    val tightAlbumSubtitle = compactAlbumTracklist && hasSubtitle
    // Na tracklist do álbum o selo de baixada deixa o título e ocupa a coluna
    // da minutagem, encostado no ⋮: a duração por faixa sai da linha (o total
    // do projeto continua no cabeçalho). A coluna fica reservada nas faixas
    // não baixadas para o ⋮ não andar de uma para outra.
    val markInTrailing = alignAlbumTrackTrailing &&
        compactAlbumTracklist &&
        showDownloadedMarkAfterTitle
    val isDownloaded = downloadedTint != null &&
        song.videoId in AppUi.host.downloadedIds()
    // A faixa que falhou troca o selo de baixada pelo mesmo desenho de erro,
    // no mesmo tamanho e no mesmo lugar (só a tracklist do álbum passa
    // downloadFailed; todo o resto fica com o de sempre).
    val failedMark = showDownloadedMarkAfterTitle &&
        downloadedTint != null &&
        downloadFailed &&
        downloadFailedIcon != null
    val trackTitleStyle = (trackTitleFontWeight?.let {
        MaterialTheme.typography.titleMedium.copy(fontWeight = it)
    } ?: MaterialTheme.typography.titleMedium).let {
        if (tightAlbumSubtitle) it.copy(lineHeight = 19.sp) else it
    }
    val trackSubtitleStyle = if (tightAlbumSubtitle) {
        MaterialTheme.typography.bodyMedium.copy(lineHeight = 16.sp)
    } else {
        MaterialTheme.typography.bodyMedium
    }
    Row(
        modifier = modifier
            .then(
                if (compactAlbumTracklist) {
                    // O padding vertical virou altura mínima (o mínimo de
                    // antes já o incluía): a linha sem artista segue baixa,
                    // a com artista segue alta, e o fundo do arrasto (e o
                    // realce) vão de divisória a divisória.
                    Modifier.heightIn(min = if (hasSubtitle) 50.dp else 44.dp)
                } else {
                    Modifier
                },
            )
            .fillMaxWidth()
            .alpha(if (unavailable) 0.45f else 1f - 0.5f * hiddenAlpha)
            // No card levantado o realce e a propria placa, e a linha nao leva
            // gesto nenhum: o card e amostra, nao alvo.
            .background(if (preview) Color.Transparent else activeBackground)
            // O lavado da seleção sangra a linha inteira, de borda a borda e
            // de divisória a divisória (o fundo vem antes do padding): quem
            // fecha o bloco nas faixas de 1dp das divisórias é a página, com
            // o mesmo alfa animado — sem entalhe fino onde a linha recuada
            // da divisória termina perto da borda.
            .background(
                if (preview) {
                    Color.Transparent
                } else {
                    // Cor cheia pedida (a da barra) entra com o alfa do
                    // morph; sem pedido, o lavado de sempre: accent a 10%.
                    val washBase = selectionWashColor
                        ?: activeTint.copy(alpha = 0.10f)
                    washBase.copy(alpha = washBase.alpha * selectionWash)
                },
            )
            .then(
                if (selectionWashExtendsTop && !preview) {
                    Modifier.drawBehind {
                        if (selectionWash > 0f) {
                            val strip = 1.dp.toPx()
                            val washBase = selectionWashColor
                                ?: activeTint.copy(alpha = 0.10f)
                            drawRect(
                                color = washBase.copy(
                                    alpha = washBase.alpha * selectionWash,
                                ),
                                topLeft = Offset(0f, -strip),
                                size = Size(size.width, strip),
                            )
                        }
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (preview || inert) {
                    Modifier
                } else if (selectionChecked != null) {
                    // Modo seleção: o toque alterna; sem captura e sem toque longo.
                    Modifier.clickable(onClick = onClick)
                } else if (longPressSelects) {
                    // Tracklist do álbum: toque longo entra em seleção, sem
                    // registrar HeldItem nem capturar a linha (nada levanta).
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongPress,
                    )
                } else {
                    Modifier
                        .longPressMenuClickable(
                            onClick = onClick,
                            onLongClick = onLongPress,
                            liftPadding = PaddingValues(horizontal = PAGE_GUTTER),
                        )
                        .contextClick(onMore ?: onLongPress)
                },
            )
            .padding(
                horizontal = if (preview) 0.dp else PAGE_GUTTER,
                vertical = if (compactAlbumTracklist) 0.dp else 3.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (trackNumber != null) {
            if (reserveAlbumTrackStarSpace) {
                // Two fixed columns, star then number: on a favourite row the
                // mini star sits in a column of its own, in the page gutter to
                // the left of the number, and the number keeps the gutter edge
                // and its width on every row, so the titles all begin on the
                // same line whether or not a star is there. The star is drawn
                // outside the row's flow (an offset inside the number's box),
                // which is what lets it take a column of its own without
                // moving the number or the title.
                Box(
                    Modifier
                        .width(ALBUM_TRACK_NUMBER_WIDTH)
                        .then(
                            if (compactAlbumTracklist) Modifier else Modifier.height(52.dp),
                        ),
                ) {
                    // Modo seleção: o anel vazio e o disco marcado ficam
                    // sempre compostos na coluna e aparecem por alfa e
                    // escala; o número, a estrela e o indicador de tocando
                    // saem pelo caminho inverso. Assim a saída também anima
                    // depois que selectionChecked volta a null.
                    //
                    // Um movimento só, sem dois desenhos legíveis ao mesmo
                    // tempo: o número some na primeira metade do caminho
                    // (encolhendo) e o círculo só entra depois que ele já
                    // foi, crescendo até o tamanho final. Na volta é o
                    // espelho: o círculo sai primeiro, o número encaixa por
                    // último. As curvas abaixo são esse desencontro de
                    // propósito entre a saída e a entrada.
                    val numberOut = (1f - selectionAmount * 1.7f).coerceIn(0f, 1f)
                    val ringIn = ((selectionAmount - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    val checkIn = ((checkedAmount - 0.1f) / 0.9f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(ALBUM_SELECTION_CIRCLE_SIZE)
                            .graphicsLayer {
                                alpha = ringIn * (1f - checkIn) * (1f - hiddenAlpha)
                                val ringScale = 0.82f + 0.18f * ringIn
                                scaleX = ringScale
                                scaleY = ringScale
                            }
                            .border(
                                // O mesmo peso de traço dos círculos da
                                // página (o ⊖ da faixa oculta lê assim neste
                                // tamanho), na tinta de detalhe da linha.
                                width = 1.5.dp,
                                color = subtitleColor.copy(alpha = 0.55f),
                                shape = CircleShape,
                            ),
                    )
                    if (selectionCheckIcon != null) {
                        // O disco marcado: o círculo cheio na cor de destaque
                        // (ou na cor pedida, a da barra de navegação, na
                        // página de álbum) com o checkmark do pacote SF por
                        // cima, na cor de contraste dela
                        // (selectionCheckTint), no mesmo diâmetro do anel
                        // vazio. Quando disco e lavado têm a mesma cor, o
                        // fio da barra e a sombra macia são o que separa o
                        // disco do fundo. O disco nasce menor e a
                        // mola passa um fio do tamanho final antes de
                        // assentar — o "pop" da marcação da Apple. O alfa
                        // também espera o ringIn: entrando na seleção com a
                        // faixa já marcada, o disco só aparece depois que o
                        // número saiu, igual ao anel; dentro da seleção o
                        // ringIn é 1 e marcar/desmarcar não muda.
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(ALBUM_SELECTION_CIRCLE_SIZE)
                                .graphicsLayer {
                                    alpha = checkIn * ringIn * (1f - hiddenAlpha)
                                    val discScale = 0.7f + 0.3f * checkedAmount
                                    scaleX = discScale
                                    scaleY = discScale
                                    if (selectionDiscColor != null) {
                                        shadowElevation = 2.dp.toPx()
                                        shape = CircleShape
                                    }
                                }
                                .clip(CircleShape)
                                .background(selectionDiscColor ?: activeTint)
                                .border(
                                    width = selectionDiscEdgeWidth,
                                    color = selectionDiscEdgeColor,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = selectionCheckIcon,
                                contentDescription = if (selectionChecked == true) {
                                    stringResource(Res.string.selected)
                                } else {
                                    null
                                },
                                tint = selectionCheckTint,
                                modifier = Modifier.size(ALBUM_SELECTION_CHECK_SIZE),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = if (selectionChecked == true) {
                                stringResource(Res.string.selected)
                            } else {
                                null
                            },
                            tint = activeTint,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(ALBUM_TRACK_NUMBER_WIDTH)
                                .graphicsLayer {
                                    // Mesmo gate do disco: espera o ringIn
                                    // para não nascer sobre o número na
                                    // entrada da seleção.
                                    alpha = checkIn * ringIn * (1f - hiddenAlpha)
                                    val checkScale = 0.7f + 0.3f * checkedAmount
                                    scaleX = checkScale
                                    scaleY = checkScale
                                },
                        )
                    }
                    val normalScale = 1f - 0.18f * selectionAmount
                    val normalFade = numberOut
                    // O número e o indicador de tocando se cruzam em vez de
                    // trocar de um quadro para o outro: ao sair do destaque a
                    // linha parecia travar antes de o número encaixar de volta.
                    val playingFade by animateFloatAsState(
                        targetValue = if (isCurrent) 1f else 0f,
                        label = "track number playing",
                    )
                    if (trackLiked) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = subtitleColor,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = -ALBUM_TRACK_STAR_COLUMN_WIDTH)
                                .size(12.dp)
                                .graphicsLayer {
                                    alpha = (1f - hiddenAlpha) * normalFade
                                    scaleX = normalScale
                                    scaleY = normalScale
                                },
                        )
                    }
                    // Centrado na coluna, como na referência: um e dois
                    // dígitos dividem o mesmo centro, então a coluna de
                    // números lê como uma coluna só. A largura da coluna
                    // não muda, e o título não se move daqui.
                    Text(
                        text = "$trackNumber",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = trackNumberFontWeight,
                        color = trackNumberColor ?: subtitleColor,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                alpha = (1f - playingFade) * (1f - hiddenAlpha) * normalFade
                                scaleX = normalScale
                                scaleY = normalScale
                            },
                    )
                    if (isCurrent || playingFade > 0f) {
                        if (searchPlayingStyle && isPlaying) {
                            // Na tracklist do álbum as barrinhas usam a cor do
                            // subtítulo (playingIndicatorColor); nas outras
                            // listas, a cor do título, como antes.
                            SearchPlayingBars(
                                Modifier
                                    .align(Alignment.Center)
                                    .graphicsLayer {
                                        alpha = playingFade * (1f - hiddenAlpha) * normalFade
                                        scaleX = normalScale
                                        scaleY = normalScale
                                    },
                                showBackground = false,
                                barColor = playingIndicatorColor ?: titleColor,
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(Res.string.now_playing),
                                tint = playingIndicatorColor ?: activeTint,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(22.dp)
                                    .graphicsLayer {
                                        alpha = playingFade * (1f - hiddenAlpha) * normalFade
                                        scaleX = normalScale
                                        scaleY = normalScale
                                    },
                            )
                        }
                    }

                    if (hiddenAlpha > 0f) {
                        hiddenIcon?.let { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = subtitleColor,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(ALBUM_TRACK_NUMBER_WIDTH)
                                    .graphicsLayer {
                                        alpha = hiddenAlpha
                                        val hiddenScale = 0.85f + 0.15f * hiddenAlpha
                                        scaleX = hiddenScale
                                        scaleY = hiddenScale
                                    },
                            )
                        }
                    }
                }
            } else {
                // Centred between the screen edge and the title (see
                // [TRACK_NUMBER_WIDTH]). Same height as the artwork, so rows stay
                // level.
                Box(
                    Modifier
                        .width(TRACK_NUMBER_WIDTH)
                        .then(
                            if (compactAlbumTracklist) Modifier else Modifier.height(52.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (searchPlayingStyle && isCurrent && isPlaying) {
                        SearchPlayingBars(showBackground = false)
                    } else if (isCurrent) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(Res.string.now_playing),
                            tint = activeTint,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Text(
                            text = "$trackNumber",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = trackNumberFontWeight,
                            color = trackNumberColor ?: subtitleColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
            Box(Modifier.trackArtSize(52.dp, song.isVideo)) {
                AsyncImage(
                    model = com.music.bitchord.ui.player.rememberRemoteArtworkUrl(song)?.artworkAt(ROW_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .thumbnailBorder(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                if (searchPlayingStyle && isCurrent && isPlaying) {
                    SearchPlayingBars(Modifier.align(Alignment.Center))
                }
            }
        }
        // A number is followed by the page gutter again, so the gap from the
        // screen edge to the number and from the number to the title match,
        // whatever its digit count — on album rows that gap is the short
        // [ALBUM_NUMBER_TO_TITLE_GAP], the number sitting closer to its title.
        Spacer(
            Modifier.width(
                when {
                    trackNumber == null -> 14.dp
                    reserveAlbumTrackStarSpace -> ALBUM_NUMBER_TO_TITLE_GAP
                    else -> PAGE_GUTTER
                },
            ),
        )
        Column(Modifier.weight(1f)) {
            val downloadedMark = showDownloadedMarkAfterTitle &&
                !markInTrailing &&
                isDownloaded
            val titleMark = when {
                // Na tracklist do álbum o selo de erro também mora na coluna da
                // direita, junto do ⋮: o título não carrega mais status ali.
                // O de arquivo do aparelho também: coluna do baixado.
                failedMark && !markInTrailing -> downloadFailedIcon
                downloadedMark -> downloadedMarkIcon
                else -> null
            }

            if (downloadedMark || (failedMark && !markInTrailing) || titleMark != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExplicitSongTitle(
                        song = song,
                        style = trackTitleStyle,
                        color = titleColor,
                        badgeColor = artistBadgeColor
                            ?: if (artistMetadataChrome) (badgeChromeSurface ?: artistChromeColor) else titleColor,
                        badgeModifier = if (badgeChromeSurface != null || artistBadgeColor != null) Modifier else artistChromeModifier,
                        badgeLetterColor = badgeChromeSurface?.let { titleColor },
                        badgeAfterTitle = compactAlbumTracklist,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // No erro o selo ganha uma caixa de 24dp para o toque, com
                    // os mesmos 14dp de desenho centrados: os 5dp de vão
                    // continuam iguais, então o glifo não sai do lugar.
                    Spacer(Modifier.width(if (failedMark) 0.dp else 5.dp))
                    DownloadedTrackMark(
                        color = subtitleColor,
                        icon = titleMark ?: downloadedMarkIcon,
                        size = downloadedMarkSize ?: 14.dp,
                        failed = failedMark,
                        failedIcon = downloadFailedIcon,
                        onRetry = if (failedMark) onRetryDownload else null,
                    )
                }
            } else {
                ExplicitSongTitle(
                    song = song,
                    style = trackTitleStyle,
                    color = titleColor,
                    badgeColor = artistBadgeColor
                        ?: if (artistMetadataChrome) (badgeChromeSurface ?: artistChromeColor) else titleColor,
                    badgeModifier = if (badgeChromeSurface != null || artistBadgeColor != null) Modifier else artistChromeModifier,
                    badgeLetterColor = badgeChromeSurface?.let { titleColor },
                    badgeAfterTitle = compactAlbumTracklist,
                )
            }
            if (!compactAlbumTracklist || hasSubtitle) {
                Spacer(Modifier.height(if (tightAlbumSubtitle) 0.dp else 2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (quality != null) {
                        SourceQualityBadge(
                            quality = quality,
                            color = subtitleColor,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    val subtitlePrefix =
                        if (quality != null && subtitle.isNotEmpty()) " · " else ""
                    val subtitleText = if (artistLineChrome || artistLineColor != null) {
                        buildAnnotatedString {
                            append(subtitlePrefix)
                            withStyle(SpanStyle(color = artistLineColor ?: artistChromeColor)) {
                                append(song.artist)
                            }
                            append(subtitle.removePrefix(song.artist))
                        }
                    } else {
                        buildAnnotatedString {
                            append(subtitlePrefix)
                            append(subtitle)
                        }
                    }
                    val clickableArtists = onArtistClick != null &&
                        song.artists.any { !it.browseId.isNullOrBlank() }
                    if (clickableArtists) {
                        // O nome do artista vira alvo de toque, um a um: o
                        // toque de dentro ganha do de fora, então tocar no
                        // nome abre o artista em vez de tocar a faixa. Nome
                        // sem id fica texto puro, como no menu.
                        val suffix = if (subtitle.startsWith(song.artist)) {
                            subtitle.removePrefix(song.artist)
                        } else {
                            ""
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = if (artistLineChrome) artistChromeModifier else Modifier,
                        ) {
                            if (subtitlePrefix.isNotEmpty()) {
                                Text(
                                    text = subtitlePrefix,
                                    style = trackSubtitleStyle,
                                    fontWeight = trackSubtitleFontWeight,
                                    color = subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            song.artists.forEachIndexed { index, artist ->
                                if (index > 0) {
                                    Text(
                                        text = ", ",
                                        style = trackSubtitleStyle,
                                        fontWeight = trackSubtitleFontWeight,
                                        color = artistLineText,
                                        maxLines = 1,
                                    )
                                }
                                val id = artist.browseId
                                Text(
                                    text = artist.name,
                                    style = trackSubtitleStyle,
                                    fontWeight = trackSubtitleFontWeight,
                                    color = artistLineText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (id != null) {
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onArtistClick?.invoke(id, artist.name) }
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                            if (suffix.isNotEmpty()) {
                                Text(
                                    text = suffix,
                                    style = trackSubtitleStyle,
                                    fontWeight = trackSubtitleFontWeight,
                                    color = subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = subtitleText,
                            style = trackSubtitleStyle,
                            fontWeight = trackSubtitleFontWeight,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (artistLineChrome) artistChromeModifier else Modifier,
                        )
                    }
                }
            }
        }
        if (downloadedTint != null && !showDownloadedMarkAfterTitle) {
            DownloadedBadge(
                song.videoId,
                downloadedTint,
                icon = downloadedMarkIcon,
                size = downloadedMarkSize ?: 16.dp,
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = stringResource(Res.string.selected),
                tint = activeTint,
                modifier = Modifier.size(20.dp),
            )
        }
        if (isCurrent && trackNumber == null && !searchPlayingStyle) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(Res.string.now_playing),
                tint = activeTint,
                modifier = Modifier.size(20.dp),
            )
        }
        if (matching) {
            Spacer(Modifier.width(8.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = subtitleColor,
            )
        } else if (alignAlbumTrackTrailing) {
            // A minutagem da tracklist: coluna de largura mínima fixa, alinhada
            // à direita, para "3:44" e "12:03" ocuparem o mesmo espaço e a
            // coluna do ⋮ não andar de uma faixa para outra. widthIn e não
            // width: uma faixa de mais de uma hora ("1:02:03") cresce para a
            // esquerda em vez de ser cortada.
            // A nota ocupa o lugar da minutagem: a mesma coluna, o mesmo estilo.
            val slot = trailingNote ?: song.durationText
            if (markInTrailing) {
                // O selo de baixada herda a borda direita da minutagem: a
                // distância até os pontinhos do ⋮ é a mesma que o "3:44"
                // tinha, e a coluna existe mesmo sem o selo.
                if (trailingNote != null) {
                    Text(
                        text = trailingNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = subtitleColor,
                        maxLines = 1,
                    )
                } else {
                    Box(
                        modifier = Modifier.width(ALBUM_DURATION_MIN_WIDTH),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        when {
                            // O erro no mesmo lugar do selo, com o toque de
                            // re-tentar que ele tinha ao lado do título.
                            failedMark -> DownloadedTrackMark(
                                color = subtitleColor,
                                icon = downloadedMarkIcon,
                                size = downloadedMarkSize ?: 14.dp,
                                failed = true,
                                failedIcon = downloadFailedIcon,
                                onRetry = onRetryDownload,
                                // A caixa de toque do erro tem 24dp contra os
                                // 14dp do selo: alinhada à direita, o centro do
                                // glifo andava 5dp para a esquerda do baixado.
                                // O deslocamento devolve o centro ao mesmo lugar
                                // (o respiro até o ⋮ encolhe os mesmos 5dp).
                                modifier = Modifier.offset(x = 5.dp),
                            )
                            trailingMarkIcon != null -> DownloadedTrackMark(
                                color = subtitleColor,
                                icon = trailingMarkIcon,
                                size = downloadedMarkSize ?: 14.dp,
                                description = trailingMarkDescription,
                            )
                            isDownloaded -> DownloadedTrackMark(
                                color = subtitleColor,
                                icon = downloadedMarkIcon,
                                size = downloadedMarkSize ?: 14.dp,
                            )
                        }
                    }
                }
            } else if (slot != null) {
                Box(
                    modifier = if (trailingNote != null) {
                        Modifier
                    } else {
                        Modifier.widthIn(min = ALBUM_DURATION_MIN_WIDTH)
                    },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = slot,
                        style = MaterialTheme.typography.labelMedium,
                        color = subtitleColor,
                        maxLines = 1,
                    )
                }
            }
        } else {
            song.durationText?.let {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = subtitleColor,
                )
            }
        }
        if (trailing != null && !matching && !unavailable) {
            Spacer(Modifier.width(4.dp))
            trailing()
        }
        // Same sheet the long-press opens, for anyone who doesn't think to hold.
        if (preview) {
            // A foto dá largura zero ao ⋮ mas guarda o respiro que ele tinha à
            // direita; a linha viva guarda o mesmo, para a minutagem cair no
            // mesmo pixel.
            if (alignAlbumTrackTrailing) Spacer(Modifier.width(12.dp))
        } else if ((onMore != null || inert) && !matching && !unavailable) {
            RowMoreButton(
                onClick = { onMore?.invoke() },
                // Numa linha de só leitura o ⋮ é desenho: mesma caixa, mesmo
                // glifo, mesmo lugar, sem toque e sem semântica.
                enabled = !inert,
                modifier = if (alignAlbumTrackTrailing) {
                    Modifier.padding(end = 12.dp)
                } else {
                    Modifier
                },
                icon = moreIcon ?: Icons.Rounded.MoreVert,
                iconSize = if (moreIcon != null) 24.dp else 20.dp,
                outset = if (moreIcon != null) 15.dp else ROW_MORE_OUTSET,
                tint = subtitleColor,
            )
        }
    }
}

/**
 * The ⋮ at the end of a row. Its circle is a touch target nobody sees, so it
 * hangs [ROW_MORE_OUTSET] into the page gutter: the dots end at the row's
 * content edge, mirroring the artwork on the left, rather than a whole
 * button's width short of it — and the row's text gets that width back.
 */
@Composable
fun RowMoreButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    icon: ImageVector = Icons.Rounded.MoreVert,
    iconSize: Dp = 20.dp,
    /** Quanto o botão alcança para fora da borda da linha; acima do padrão só
     *  onde o glifo deixa muita caixa vazia à direita. */
    outset: Dp = ROW_MORE_OUTSET,
    /** Desligado, o botão é desenho: mesma caixa, mesmo glifo, sem toque. */
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .leftOutOfHeldPicture()
            .hangIntoGutter(outset)
            .size(36.dp)
            .then(if (enabled) Modifier.menuAnchor() else Modifier)
            .clip(CircleShape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = stringResource(Res.string.more),
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** How far a row's [RowMoreButton] reaches past the content edge into the gutter. */
val ROW_MORE_OUTSET = 14.dp

/**
 * Lays a trailing control out [outset] narrower than it draws, so it overhangs
 * its row's end edge by that much: for buttons whose glyph is far smaller than
 * their touch target, which would otherwise sit visibly inset from the edge.
 */
fun Modifier.hangIntoGutter(outset: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val width = (placeable.width - outset.roundToPx()).coerceAtLeast(0)
    layout(width, placeable.height) { placeable.place(0, 0) }
}


/**
 * The gap a decorative loop leaves after each of its frames before asking for
 * the next: 25ms lands the next frame on the vsync a thirtieth of a second on,
 * at 60, 90 and 120Hz alike.
 *
 * Every frame of anything inside the page is a frame of the whole page — the
 * glass bars sample it live, so they record it again and re-run their blur —
 * and asked for on every vsync, a 14dp glyph alone kept a 120Hz phone
 * redrawing the screen without pause until it ran hot and throttled. Nothing
 * that only decorates needs more than thirty.
 */
const val MOTION_FRAME_GAP_MS = 25L

/**
 * Whether the playing bars may move. Off while the row they sit in isn't
 * really being looked at — Now Playing pulled up over the page, the app in
 * the background, or the page on its way out — when they would go on
 * redrawing a page nobody can see. They hold where they are and carry on
 * from there when the page is back.
 */
val LocalPlayingBarsMotion = compositionLocalOf { true }

/** Each bar's lowest point; all three peak at full height. */
private val PLAYING_BAR_MINIMUMS = floatArrayOf(0.38f, 0.78f, 0.52f)

/**
 * Bar [index]'s height at [ms]: up from [minimum] to full and back down over
 * its own period, then the same again in reverse, so the three drift in and
 * out of step rather than marching.
 */
private fun playingBarHeight(index: Int, minimum: Float, ms: Long): Float {
    val duration = 520 + index * 130
    val peak = 260 + index * 50
    var t = (ms % (2L * duration)).toInt()
    if (t > duration) t = 2 * duration - t
    return if (t <= peak) {
        minimum + (1f - minimum) * t / peak
    } else {
        1f - (1f - minimum) * (t - peak) / (duration - peak)
    }
}

@Composable
fun SearchPlayingBars(
    modifier: Modifier = Modifier,
    showBackground: Boolean = true,
    /**
     * A cor das três barrinhas. Branca por padrão porque a placa preta atrás
     * delas existe para isso: busca, listas e cards desenham as ondas sobre
     * uma capa. A tracklist do álbum esconde a placa e passa a cor do título
     * da linha, então no tema claro as ondas ficam pretas.
     */
    barColor: Color = Color.White,
) {
    // Time in motion rather than an animation per bar: read only in the draw
    // below, so a frame of it redraws this canvas and never recomposes or
    // re-lays out the row it sits in.
    val elapsedNanos = remember { mutableLongStateOf(0L) }
    val running = LocalPlayingBarsMotion.current
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = Long.MIN_VALUE
        while (true) {
            withFrameNanos { now ->
                if (last != Long.MIN_VALUE) elapsedNanos.longValue += now - last
                last = now
            }
            delay(MOTION_FRAME_GAP_MS)
        }
    }
    // Keep the same 24dp slot; the album's numbered track row can hide only its plate.
    Box(
        modifier = modifier
            .size(24.dp)
            .then(
                if (showBackground) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(width = 13.dp, height = 14.dp)) {
            val barWidth = 3.dp.toPx()
            val step = barWidth + 2.dp.toPx()
            val corner = CornerRadius(minOf(2.dp.toPx(), barWidth / 2f))
            val ms = elapsedNanos.longValue / 1_000_000L
            PLAYING_BAR_MINIMUMS.forEachIndexed { index, minimum ->
                val height = size.height * playingBarHeight(index, minimum, ms)
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(index * step, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = corner,
                )
            }
        }
    }
}

/**
 * The mark on a row whose track is already on disk.
 *
 * Sized under the row's "more" glyph on purpose: this is a statement about the
 * track, not something to press, and a status mark that matches an affordance
 * in weight invites a tap that does nothing.
 *
 * Reads the downloads the app keeps in memory ([AppUiHost.downloadedIds]) rather than touching the filesystem — a list cannot
 * afford a file check per row, and the map is kept honest by the disk check
 * every real read of a download goes through. The cost of that trade is a row
 * that can claim a file a file manager has since deleted, until something asks
 * for it and the record is pruned.
 */
/**
 * SF Symbols' arrow.down.circle.fill, drawn here because this module also
 * builds for the desktop, whose target has no port of the symbol library:
 * a filled circle with the arrow knocked out of it (even-odd fill), tinted
 * by the caller.
 */
private val ArrowDownCircleFillVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "ArrowDownCircleFill",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
        ) {
            moveTo(12f, 2f)
            arcToRelative(10f, 10f, 0f, true, true, 0f, 20f)
            arcToRelative(10f, 10f, 0f, true, true, 0f, -20f)
            close()
            moveTo(11f, 7f)
            lineTo(13f, 7f)
            lineTo(13f, 13.5f)
            lineTo(16.8f, 13.5f)
            lineTo(12f, 18.6f)
            lineTo(7.2f, 13.5f)
            lineTo(11f, 13.5f)
            close()
        }
    }.build()
}

/** O mesmo glifo do selo de faixa baixada, para quem quiser o desenho em outro tamanho. */
val DownloadedCircleIcon: ImageVector get() = ArrowDownCircleFillVector

@Composable
fun DownloadedBadge(
    videoId: String,
    tint: Color,
    modifier: Modifier = Modifier,
    // O desenho vem de quem chama: o app passa o símbolo do SfIcons, e este
    // módulo fica com o vetor de casa, que é o único que o desktop tem.
    icon: ImageVector = ArrowDownCircleFillVector,
    size: Dp = 16.dp,
) {
    if (videoId !in AppUi.host.downloadedIds()) return
    Spacer(Modifier.width(8.dp))
    Icon(
        icon,
        contentDescription = stringResource(Res.string.downloaded),
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
private fun DownloadedTrackMark(
    color: Color,
    icon: ImageVector = ArrowDownCircleFillVector,
    size: Dp = 14.dp,
    failed: Boolean = false,
    failedIcon: ImageVector? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Nome do selo para o TalkBack, quando não é o de baixada. */
    description: String? = null,
) {
    // O selo de baixada continua com a caixa do tamanho do desenho (14dp na
    // linha do álbum). Só o de erro cresce para 24dp de alvo de toque, com o
    // glifo de 14dp centrado — o mesmo tamanho do selo de baixada, sem escala.
    Box(
        modifier = modifier
            .size(if (failed) size + 10.dp else size)
            .clip(CircleShape)
            .then(
                if (failed && onRetry != null) {
                    Modifier.clickable(onClick = onRetry)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = failed,
            transitionSpec = {
                // Só troca de glifo, com um fade curto na curva do app: sem
                // escala, sem mola, nada mudando de tamanho.
                fadeIn(tween(160, easing = DOWNLOAD_MARK_FADE_EASING)) togetherWith
                    fadeOut(tween(120, easing = DOWNLOAD_MARK_FADE_EASING))
            },
            label = "downloadedMark",
        ) { isFailed ->
            Icon(
                imageVector = if (isFailed) (failedIcon ?: icon) else icon,
                contentDescription = if (isFailed) {
                    stringResource(Res.string.retry)
                } else {
                    description ?: stringResource(Res.string.downloaded)
                },
                tint = color,
                modifier = Modifier.size(size),
            )
        }
    }
}

/**
 * Pull-to-refresh for the tab feeds, with the usual circular puck suppressed.
 *
 * The feeds sit under a frosted bar that already occupies the top 96dp, so a
 * puck drawn here would be blurred out by the glass it lands behind. The bar
 * draws its own puck instead, sliding out from under its bottom edge — which
 * is why [state] is hoisted: the bar lives beside this content, not inside it,
 * and has to follow the same drag.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    state: PullToRefreshState,
    modifier: Modifier = Modifier,
    /**
     * Se a página inteira acompanha o dedo. Ligado, o gesto se explica por si:
     * a capa e a lista descem junto, e a atualização acontece sem indicador.
     */
    slideContent: Boolean = false,
    /**
     * Desligado, esta função não monta a caixa que consome o gesto: só desenha
     * o conteúdo, e o puxão fica para quem está dentro (a mola da lista).
     * O padrão é ligado - nenhuma outra tela muda.
     */
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!LocalPullToRefreshEnabled.current || !enabled) {
        Box(modifier.fillMaxSize()) { content() }
        return
    }
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        state = state,
        modifier = modifier.fillMaxSize(),
        indicator = {},
    ) {
        val slide = if (slideContent) with(LocalDensity.current) {
            (PULL_SLIDE_MAX * state.distanceFraction).toPx()
        } else {
            0f
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = slide },
        ) {
            content()
        }
    }
}

/** Quanto a página desce quando o gesto chega ao ponto de atualizar. */
private val PULL_SLIDE_MAX = 96.dp

/**
 * The prompt atop Home while signed out: a card in the welcome pages' living
 * mesh, so the one thing Home asks of a signed-out listener looks like an
 * invitation from the app rather than a settings row that wandered in.
 *
 * Drawn white-on-colour in either theme, like Replay and the welcome — the
 * mesh is the card, and white type is what sits on colour.
 */
@Composable
fun SignInBanner(
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether the mesh may move. Off, it finishes the fade it is in and rests:
     * a blurred layer re-drawn every frame is not something to leave running
     * under a scroll, or under the player where nobody sees it.
     */
    motion: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, spring(stiffness = 900f), label = "signInScale")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onSignIn),
    ) {
        // A card is a few hundred dp the reader is looking straight at, which
        // is the case the mesh lets keep moving — see its `continuous` note.
        MeshGradientBackground(
            palette = cyclingMeshPalette(WelcomeMeshPalettes, running = motion),
            modifier = Modifier.matchParentSize(),
            continuous = true,
            paused = !motion,
            driftMillis = 6_000,
            blurRadius = 36.dp,
            colorFadeMillis = MESH_CYCLE_MILLIS,
        )
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp)) {
            Text(
                text = stringResource(Res.string.sign_in_youtube_music),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.W800,
                color = Color.White,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(start = 16.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_google_g),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.sign_in_with_google),
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.W700,
                    color = Color.Black,
                )
            }
        }
    }
}

@Composable
fun MessageState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER + 6.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/**
 * The narrow, pill-shaped text field this app uses instead of Material's
 * `OutlinedTextField` — the same box the alerts and the search bar are built
 * from.
 *
 * Flat `surfaceVariant`, an 11dp radius, no outline and no floating label. A
 * stock `OutlinedTextField` dropped onto one of these pages reads as a widget
 * borrowed from another app: it is the only thing on the screen wearing a
 * border, and its label reserves a band of empty space above every row it sits
 * in whether or not there is a label to put there.
 */
@Composable
fun PillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    /**
     * What the box is filled with.
     *
     * The default is the fill the alerts want, since their frosted card is
     * `surface` and this sits on top of it. A field dropped into a settings
     * card has to be told otherwise: those cards are *already* `surfaceVariant`
     * (see `SettingsGroup`), and a field the colour of the card it is in is a
     * field nobody can see.
     */
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(container, RoundedCornerShape(11.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
