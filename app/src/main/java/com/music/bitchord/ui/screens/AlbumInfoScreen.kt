package com.music.bitchord.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import coil3.SingletonImageLoader
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.music.bitchord.R
import com.music.bitchord.data.LikeState
import com.music.bitchord.data.MusicBrainzCredits
import com.music.bitchord.data.canvas.AlbumDescriptionRepository
import com.music.bitchord.data.canvas.CanvasRepository
import com.music.bitchord.download.Downloads
import com.music.bitchord.download.OfflineAlbums
import com.music.bitchord.data.metadata.AlbumEdit
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.metadata.HiddenTracksStore
import com.music.bitchord.data.metadata.LocalTrackRows
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.metadata.ReleaseTypes
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.model.playingRowMatcher
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.graphics.forPixelAccess
import com.music.bitchord.ui.graphics.toImageBitmap
import com.music.bitchord.ui.components.ALBUM_MENU_CAPTURE_WAIT_MS
import com.music.bitchord.ui.components.ArtworkTopBarSurface
import com.music.bitchord.ui.components.glassContentColor
import com.music.bitchord.ui.components.ALERT_DISCARD_SHAPE
import com.music.bitchord.ui.components.AlbumMenuBackdropSurface
import com.music.bitchord.ui.components.ALERT_WIDTH
import com.music.bitchord.ui.components.AlertAction
import com.music.bitchord.ui.components.AlertRule
import com.music.bitchord.ui.components.ArtistChipsField
import com.music.bitchord.ui.components.ArtistFieldColors
import com.music.bitchord.ui.components.DOWNLOAD_STATE_DOWNLOAD
import com.music.bitchord.ui.components.DOWNLOAD_STATE_DOWNLOADED
import com.music.bitchord.ui.components.IosMenuWidth
import com.music.bitchord.ui.components.IosMenuColors
import com.music.bitchord.ui.components.LocalIosMenuColors
import com.music.bitchord.ui.components.SCRIM_COLOR
import com.music.bitchord.ui.components.albumIosMenuColors
import com.music.bitchord.ui.components.albumAlertPanel
import com.music.bitchord.ui.components.alertDestructiveRed
import com.music.bitchord.ui.components.iosMenuPanel
import com.music.bitchord.ui.components.LocalLiquidGlassEnabled
import com.music.bitchord.ui.components.IosMenuShape
import com.music.bitchord.ui.components.isGlassSupported
import com.music.bitchord.ui.components.liquidGlass
import com.music.bitchord.ui.components.pageBarSurface
import com.music.bitchord.ui.components.rememberAlbumMenuBackdrop
import com.music.bitchord.ui.components.rememberPageBarColors
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.AccentRed
import com.music.bitchord.ui.theme.ArtworkPalette
import dev.chrisbanes.haze.HazeState
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * A página de informações do álbum é a página de álbum desenhada pelas mesmas
 * funções, com um parâmetro de só leitura: os mesmos dp, as mesmas fontes, a
 * mesma ordem. O que é campo responde ao toque; o que não é (os botões e a
 * tracklist) é o desenho da página a 38%, e não responde a nada.
 */

/** O mesmo alpha que a página usa num controle que não pode ser tocado. */
private const val INERT_ALPHA = 0.38f

/**
 * #284: os mesmos vãos da página do álbum: 19dp do cabeçalho aos botões,
 * 12dp deles à divisória quando não há descrição e 4dp quando há.
 */
private val INFO_META_ACTIONS_GAP = 19.dp
private val INFO_ACTIONS_DESCRIPTION_GAP = 4.dp
private val INFO_NO_DESCRIPTION_ACTIONS_GAP = 12.dp
/** #184: a linha da descrição vazia (o convite e o campo aberto), em dp. */
private val INFO_DESCRIPTION_ROW_MIN = 44.dp
/** #184: o convite vira o campo no mesmo lugar, em 180/160 ms (régua do ano, #163). */
private const val INFO_DESC_ENTER_MS = 220
private const val INFO_DESC_EXIT_MS = 180

/**
 * #155: o fio do campo aberto: 1dp na cor de destaque, a 30%. É a única marca
 * de que o texto virou campo: sem caixa, sem fundo e sem borda. Zero o desliga
 * e fica só o cursor.
 */
private val INFO_FIELD_LINE = 1.dp
private const val INFO_FIELD_LINE_ALPHA = 0.30f
private const val INFO_FIELD_LINE_MS = 160
/** O véu da seleção do texto no campo, na cor da página. */
private const val INFO_FIELD_SELECTION_ALPHA = 0.28f

// O RASCUNHO --------------------------------------------------------------------

/**
 * O que ele mudou desde que a página abriu.
 *
 * Vive fora do composable de propósito: o check mora na barra do topo, que é do
 * host, e os campos moram na página. Com o rascunho num lugar só, os dois leem
 * a mesma verdade, e o "tem alteração" nunca discorda do que está na tela.
 */
@Stable
class AlbumInfoDraft(
    val browseId: String,
    private val initial: AlbumEdit?,
    val originalTitle: String,
    val originalArtist: String,
    /**
     * Os artistas com que a folha abre: a lista salva, se houver, senão os que
     * a página diz. A folha do artista edita esta lista inteira.
     */
    private val startArtists: List<EditArtist>,
    /** Os artistas do cru: é para eles que o "Restaurar" volta. */
    private val originalArtists: List<EditArtist>,
    val originalCover: String?,
    startYear: Int?,
    startType: String,
    startCoverPortrait: Boolean = false,
    startBackgroundColor: Int? = null,
    startFontFamily: String? = null,
    val originalDescription: String,
    val originalExplicit: Boolean,
    val maxSide: Int,
) {
    /** O ano e o tipo crus; podem chegar depois (download/MusicBrainz). */
    var originalYear by mutableStateOf(startYear)
        private set
    var originalType by mutableStateOf(startType)
        private set

    var title by mutableStateOf(initial?.title ?: originalTitle)

    /** Os artistas do álbum, na ordem das cápsulas. A página mostra todos. */
    var artists by mutableStateOf(startArtists)

    /** O crédito como o resto do app lê: "A, B". */
    val artist: String
        get() = artists.map { it.name }
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { originalArtist }

    /** O id do primeiro nome: é ele que abre a página do crédito. */
    val artistId: String?
        get() = artists.firstOrNull()?.browseId

    var year by mutableStateOf(
        (initial?.year?.takeIf { it > 0 } ?: originalYear)?.toString().orEmpty(),
    )
    var type by mutableStateOf(initial?.releaseType ?: originalType)
    var explicit by mutableStateOf(initial?.explicit ?: originalExplicit)
    var description by mutableStateOf(initial?.description ?: originalDescription)

    /**
     * O retrato de abertura dos campos que não são estilo (título, artistas,
     * ano, tipo, explícito, descrição): é contra ele que o Cancel do editor
     * de estilo decide se pergunta antes de sair. O [dirty] compara com o cru
     * e já nasce true num álbum com edição salva, então ele não serve aqui:
     * sem mexer em nada nesta sessão, o Cancel sai direto; mexendo num campo
     * destes, sair sem gravar perde a edição, e aí ele pergunta. Cor, fonte e
     * capa ficam de fora de propósito: são o estilo, e o Cancel já os desfaz
     * (cor/fonte) ou os abandona (capa) sem precisar de confirmação.
     */
    private var sessionTitle = title
    private var sessionArtists = artists.map { it.name }
    private var sessionYear = year
    private var sessionType = type
    private var sessionExplicit = explicit
    private var sessionDescription = description

    /** Houve edição fora do estilo desde que a página abriu. */
    val nonStyleDirty: Boolean
        get() =
            title.trim() != sessionTitle.trim() ||
                artists.map { it.name } != sessionArtists ||
                year.trim() != sessionYear.trim() ||
                type != sessionType ||
                explicit != sessionExplicit ||
                description.trim() != sessionDescription.trim()

    /** A capa escolhida é retrato (3:4): o quadro do editor acompanha. */
    private val startPortrait = startCoverPortrait
    private val startFocusX = initial?.coverFocusX ?: 0.5f
    private val startFocusY = initial?.coverFocusY ?: 0.5f
    var coverPortrait by mutableStateOf(startCoverPortrait)

    /** O ponto focal da capa, 0..1; o centro é 0.5. */
    var coverFocusX by mutableStateOf(initial?.coverFocusX ?: 0.5f)
    var coverFocusY by mutableStateOf(initial?.coverFocusY ?: 0.5f)

    /**
     * A cor de fundo personalizada (ARGB) da aba COLORS: null é a automática
     * gerada da capa — o que a página abre tendo na primeira vez. Escolher por
     * conta-gotas ou swatch preenche; voltar à Automática limpa.
     */
    private val startBackgroundColor = startBackgroundColor
    var backgroundColor by mutableStateOf(startBackgroundColor)

    private val startFontFamily = startFontFamily
    var fontFamily by mutableStateOf(startFontFamily)

    /**
     * Há uma edição salva: o quadro dela (3:4 ou 1:1, inclusive o forçado pelo
     * duplo toque) vence a detecção na abertura. O que está salvo é o que a
     * página mostra, então os dois nunca divergem ao abrir.
     */
    val hasSavedPortrait: Boolean get() = initial != null

    /** A foto escolhida nesta sessão, ainda não importada. */
    var picked by mutableStateOf<Uri?>(null)

    /** O vídeo da capa animada escolhido nesta sessão, ainda não importado. */
    var pickedVideo by mutableStateOf<Uri?>(null)

    /** A capa que já estava salva (a do YouTube não conta como edição). */
    var savedCover by mutableStateOf(initial?.cover)
        private set

    /** O vídeo que já estava salvo junto da capa. */
    var savedVideo by mutableStateOf(initial?.animatedCover)
        private set
    private var extras = initial?.extras

    /** O pé mostra o "Restaurar" enquanto há edição salva; o Restaurar apaga. */
    var hasSavedEdit by mutableStateOf(initial != null)
        private set

    var saving by mutableStateOf(false)

    /** O ano que a linha mostra enquanto o campo está intocado. */
    val shownYear: String get() = year.ifBlank { originalYear?.toString().orEmpty() }

    val dirty: Boolean
        get() =
            picked != null ||
                pickedVideo != null ||
                backgroundColor != startBackgroundColor ||
                fontFamily != startFontFamily ||
                coverPortrait != startPortrait ||
                coverFocusX != startFocusX ||
                coverFocusY != startFocusY ||
                title.trim() != originalTitle.trim() ||
                artists.map { it.name } != originalArtists.map { it.name } ||
                year.trim() != (originalYear?.toString() ?: "") ||
                type != originalType ||
                explicit != originalExplicit ||
                description.trim() != originalDescription.trim()

    /**
     * O que vai para o disco no check.
     *
     * Trocar o artista troca o subtítulo inteiro na página (remapDetail), e o
     * subtítulo é quem carregava o ano e o tipo: por isso, com o artista mexido,
     * ano e tipo são gravados junto, mesmo sem ele ter tocado nos dois. Sem isso a
     * linha perderia "EP" e "2023" por causa de uma troca de nome.
     *
     * Os vários nomes entram no crédito junto ("A, B"), que é o que o resto do
     * app lê, com o id do primeiro: o segundo nome continua aparecendo, mas não
     * abre a página dele.
     */
    fun toEdit(importedCover: String?, importedVideo: String? = null): AlbumEdit {
        val credit = artist
        val artistChanged = credit != originalArtist
        // "0000" (o marcador do campo vazio) não é um ano: sem isto ele virava
        // 0 e a página ficava sem ano.
        val yearInt = year.trim().toIntOrNull()?.takeIf { it > 0 }
        return AlbumEdit(
            title = title.trim().takeIf { it.isNotEmpty() && it != originalTitle },
            artist = credit.takeIf { artistChanged },
            artistId = if (artistChanged) artistId else null,
            cover = importedCover ?: savedCover,
            animatedCover = importedVideo ?: savedVideo,
            coverPortrait = coverPortrait,
            coverFocusX = coverFocusX,
            coverFocusY = coverFocusY,
            backgroundColor = backgroundColor,
            fontFamily = fontFamily,
            originalTitle = originalTitle,
            originalArtist = originalArtist,
            originalCover = originalCover,
            // Com o artista reescrito o subtítulo inteiro muda e o ano que
            // estava nele se perderia: grava o do campo ou, vazio, o original.
            year = if (artistChanged || yearInt != originalYear) {
                yearInt ?: originalYear
            } else {
                null
            },
            releaseType = if (artistChanged || type != originalType) type else null,
            explicit = explicit.takeIf { it != originalExplicit },
            description = description.trim()
                .takeIf { it.isNotEmpty() && it != originalDescription.trim() },
            extras = extras,
        )
    }

    /**
     * O "Restaurar" já apagou a edição no disco e remapeou a página: o
     * rascunho volta ao cru de uma vez. O cabeçalho cruza a troca porque o
     * valor que ele desenha muda de uma vez (AlbumInfoScreen,
     * InfoHeaderCrossfade).
     */
    /** #280: o ano/tipo originais que chegam depois entram sem apagar o que ele editou. */
    fun syncOriginals(year: Int?, type: String) {
        if (year == originalYear && type == originalType) return
        val yearTouched = this.year.trim() != (originalYear?.toString() ?: "")
        val typeTouched = this.type != originalType
        originalYear = year
        originalType = type
        // O que chega depois sem ele ter tocado não é edição dele: o retrato
        // de abertura acompanha, senão o Cancel perguntaria à toa.
        if (!yearTouched) {
            this.year = year?.toString().orEmpty()
            sessionYear = this.year
        }
        if (!typeTouched) {
            this.type = type
            sessionType = type
        }
    }

    /** O menu da capa: volta a ESTÁTICA para a capa padrão da página. */
    fun useDefaultCover() {
        picked = null
        savedCover = null
        coverPortrait = false
        coverFocusX = 0.5f
        coverFocusY = 0.5f
    }

    /** O menu da capa: remove só o vídeo da capa animada. */
    fun removeAnimatedCover() {
        pickedVideo = null
        savedVideo = null
    }

    fun restoreOriginal() {
        title = originalTitle
        artists = originalArtists
        year = originalYear?.toString().orEmpty()
        type = originalType
        explicit = originalExplicit
        description = originalDescription
        picked = null
        savedCover = null
        pickedVideo = null
        savedVideo = null
        coverPortrait = false
        coverFocusX = 0.5f
        coverFocusY = 0.5f
        backgroundColor = null
        fontFamily = null
        extras = null
        hasSavedEdit = false
        // O Restaurar já apagou a edição: o retrato de abertura volta ao cru
        // junto, para o Cancel não perguntar por edição que não existe mais.
        sessionTitle = title
        sessionArtists = artists.map { it.name }
        sessionYear = year
        sessionType = type
        sessionExplicit = explicit
        sessionDescription = description
    }
}

/** O rascunho de uma abertura da página. Um por entrada na pilha. */
@Composable
fun albumInfoDraftOf(page: DetailPage, songs: List<Song>): AlbumInfoDraft {
    val configuration = LocalConfiguration.current
    val language = (
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.locales[0].language
        } else {
            configuration.locale.language
        }
    ).lowercase(Locale.ROOT)
    // O cru do cabeçalho, guardado na página quando ela carregou: é dele que
    // saem o ano e o tipo originais, mesmo depois de uma edição de artista
    // ter trocado o subtítulo inteiro pelo crédito (MainViewModel.remapDetail).
    val base = page.originals
    // #280: a MESMA leitura da página (DetailPage.releaseYear): os dois
    // subtítulos juntos e, se nenhum trouxer o ano, o ano guardado do download
    // ou o que o MusicBrainz já respondeu.
    val mbVersion by MusicBrainzCredits.updates.collectAsStateWithLifecycle()
    val offlineVersion by OfflineAlbums.updates.collectAsStateWithLifecycle()
    val offlineRecord = remember(page.browseId, offlineVersion) {
        OfflineAlbums.recordFor(page.browseId)
    }
    val storedYear = remember(
        offlineRecord?.year, offlineRecord?.title, offlineRecord?.artist, mbVersion,
    ) {
        offlineRecord?.year?.takeIf { it.length == 4 && it.all(Char::isDigit) }
            ?: offlineRecord?.let { rec ->
                MusicBrainzCredits.albumReleaseDate(rec.title, rec.artist)?.take(4)
            }?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    }
    val resolvedYear = page.releaseYear(storedYear)?.toIntOrNull()
    val resolvedType = infoSubtitleType(listOf(page.subtitle, base?.subtitle.orEmpty()).joinToString(" • "))
    val rawArtists = (base?.artists ?: page.artists)
        .map { EditArtist(it.name, it.browseId) }
    // Fora do remember: headerLines é @Composable.
    val credit = page.headerLines(songs.size).first
        .ifBlank { songs.firstOrNull()?.artist.orEmpty() }
    val described = AlbumDescriptionRepository.cached("${page.browseId}|$language")?.text
        ?: page.description.orEmpty()
    val draft = remember(page.browseId) {
        val initial = MetadataOverrides.albumEdit(page.browseId)
        val originalArtist = initial?.originalArtist ?: credit
        AlbumInfoDraft(
            browseId = page.browseId,
            initial = initial,
            originalTitle = initial?.originalTitle ?: base?.title ?: page.title,
            originalArtist = originalArtist,
            startArtists = initialArtistsOf(initial, rawArtists, originalArtist),
            originalArtists = rawArtists,
            originalCover = initial?.originalCover ?: base?.thumbnailUrl
                ?: page.thumbnailUrl,
            startYear = resolvedYear,
            startType = resolvedType,
            startCoverPortrait = initial?.coverPortrait == true,
            startBackgroundColor = initial?.backgroundColor,
            startFontFamily = initial?.fontFamily,
            originalDescription = described,
            originalExplicit = songs.any { it.isExplicit == true },
            maxSide = initial?.extras?.coverMaxSide ?: 2000,
        )
    }
    // #280: quando o registro baixado/MusicBrainz chegam, o ano e o tipo
    // originais entram no rascunho (sem apagar o que ele já editou).
    LaunchedEffect(resolvedYear, resolvedType) {
        draft.syncOriginals(resolvedYear, resolvedType)
    }
    return draft
}

/**
 * Os artistas com que a folha abre.
 *
 * A lista salva vence; sem ela, vale o que a página diz. O crédito guardado é
 * um texto só ("A, B") com o id do primeiro, então um crédito de dois nomes
 * volta como duas cápsulas, sem os ids do segundo em diante.
 */
private fun initialArtistsOf(
    edit: AlbumEdit?,
    pageArtists: List<EditArtist>,
    credit: String,
): List<EditArtist> {
    val fromPage = pageArtists
        .ifEmpty {
            credit.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { EditArtist(it) }
        }
    val saved = edit?.artist
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
    if (saved.isNullOrEmpty()) return fromPage
    return saved.mapIndexed { index, name ->
        val known = fromPage.firstOrNull { it.name.equals(name, ignoreCase = true) }
        EditArtist(
            name = name,
            browseId = known?.browseId ?: edit?.artistId?.takeIf { index == 0 },
        )
    }
}

/** O ano que fecha o subtítulo da página, quando ele está lá ("… · 2024"). */
/** O tipo que o subtítulo diz ("Single", "EP"), ou "album" quando ele não diz. */
private fun infoSubtitleType(subtitle: String): String {
    val parts = subtitle.split("•", "·").map { it.trim().lowercase() }
    return when {
        parts.any { it == "single" } -> ReleaseTypes.SINGLE
        parts.any { it == "ep" } -> ReleaseTypes.EP
        parts.any { it == "compilation" || it == "compilação" } -> ReleaseTypes.COMPILATION
        else -> ReleaseTypes.ALBUM
    }
}

// A TELA ------------------------------------------------------------------------

/** #155: qual dos três campos da página está aberto, escrevendo no lugar. */
private enum class InfoField { TITLE, DESCRIPTION, ARTIST }

@Composable
fun AlbumInfoScreen(
    page: DetailPage,
    songs: List<Song>,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onRestore: () -> Unit,
    /** O Done do editor de estilo: grava o rascunho inteiro e sai, sem passar pela página antiga. */
    onSave: () -> Unit,
    /** O Cancel do editor de estilo: sai sem gravar, também sem passar pela página antiga. */
    onExitWithoutSaving: () -> Unit,
    /** Escolher foto/vídeo da capa: os launchers moram no host. */
    onPickCoverPhoto: () -> Unit,
    onPickCoverVideo: () -> Unit,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    hazeState: HazeState? = null,
) {
    var field by remember { mutableStateOf<InfoField?>(null) }
    var editingYear by remember { mutableStateOf(false) }
    // O duplo toque na capa: o mesmo par ligar/desligar dos toggles do app.
    val coverHaptics = rememberHaptics()

    // #155: os três campos se escrevem no próprio lugar. Cada um tem o seu foco
    // e o seu pedido de "venha para a vista" quando o teclado sobe.
    val focusManager = LocalFocusManager.current
    val titleFocus = remember { FocusRequester() }
    val titleBring = remember { BringIntoViewRequester() }
    val descriptionFocus = remember { FocusRequester() }
    val descriptionBring = remember { BringIntoViewRequester() }
    // Fecha o campo aberto e o teclado: é o que o toque fora dos campos faz.
    val closeFields: () -> Unit = {
        focusManager.clearFocus()
        field = null
        editingYear = false
    }
    // Com a tela de borda a borda o teclado cobre a página em vez de encolhê-la:
    // a altura dele entra no pé da lista, e o campo aberto pode subir até ficar
    // inteiro à vista.
    val density = LocalDensity.current
    val imeBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val cover = draft.picked?.toString() ?: draft.savedCover ?: draft.originalCover
    val context = LocalContext.current

    // O conta-gotas da aba COLORS: ligado, o toque/arrasto na capa escolhe a
    // cor de fundo em vez de abrir o menu ou mover o foco. A foto decodificada
    // é a mesma leitura da paleta (480px, fora do hardware bitmap), e o ponto
    // do toque é mapeado pelo mesmo Crop+foco com que a capa é desenhada.
    var pickBitmap by remember(cover) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(cover) {
        pickBitmap = if (cover == null) {
            null
        } else {
            val request = ImageRequest.Builder(context)
                .data(cover.artworkAt(480))
                .size(480, 480)
                .forPixelAccess()
                .build()
            val result = SingletonImageLoader.get(context).execute(request)
            (result as? SuccessResult)?.image?.toImageBitmap()?.asAndroidBitmap()
        }
    }
    // O conta-gotas liga o toque na capa à escolha da cor; desligado, a capa
    // volta aos gestos de sempre (menu, duplo toque, ponto focal).
    var eyedropperActive by remember { mutableStateOf(false) }
    // O editor de estilo em tela cheia (a referência): a página encolhe no
    // cartão e os seletores circulares mexem no rascunho. O snapshot é o
    // par cor/fonte ao abrir, para o Cancel desfazer só o estilo.
    var editorTab by remember { mutableStateOf(AlbumEditorTab.COLORS) }
    // Menu da capa e menu do tipo moram DENTRO do editor (o Dialog é uma
    // janela própria: folha desenhada no host ficaria atrás dele).
    var coverMenuOpen by remember { mutableStateOf(false) }
    var typeMenuOpen by remember { mutableStateOf(false) }
    var typeMenuAnchor by remember { mutableStateOf<Rect?>(null) }
    var styleSnapshot by remember { mutableStateOf(draft.backgroundColor to draft.fontFamily) }
    val pickCoverColor: (Offset, IntSize) -> Unit = { offset, boxSize ->
        val bitmap = pickBitmap
        if (bitmap != null && boxSize.width > 0 && boxSize.height > 0) {
            val scale = kotlin.math.max(
                boxSize.width.toFloat() / bitmap.width,
                boxSize.height.toFloat() / bitmap.height,
            )
            val originX = (boxSize.width - bitmap.width * scale) * draft.coverFocusX
            val originY = (boxSize.height - bitmap.height * scale) * draft.coverFocusY
            val bx = (((offset.x - originX) / scale).roundToInt())
                .coerceIn(0, bitmap.width - 1)
            val by = (((offset.y - originY) / scale).roundToInt())
                .coerceIn(0, bitmap.height - 1)
            // Média de uma vizinhança de 5x5: um pixel só carrega o ruído do JPEG.
            var r = 0L
            var g = 0L
            var b = 0L
            var n = 0
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val x = bx + dx
                    val y = by + dy
                    if (x in 0 until bitmap.width && y in 0 until bitmap.height) {
                        val pixel = bitmap.getPixel(x, y)
                        r += (pixel shr 16) and 0xFF
                        g += (pixel shr 8) and 0xFF
                        b += pixel and 0xFF
                        n++
                    }
                }
            }
            if (n > 0) {
                draft.backgroundColor = android.graphics.Color.rgb(
                    (r / n).toInt(),
                    (g / n).toInt(),
                    (b / n).toInt(),
                )
            }
        }
    }

    // As linhas do celular deste álbum e as que perderam o arquivo: a página
    // marca essas com "Sem arquivo", e a cópia marca igual.

    // A página espelhada: o editor abre com o mesmo quadro que a página do
    // álbum está mostrando — a opção de tela cheia ligada sangra a capa aqui
    // também, e o retrato que a página já detectou (canvas retrato em cache,
    // capa animada salva) abre em 3:4 mesmo sem retrato salvo no rascunho.
    // Antes só o salvo/quadrado do rascunho mandava, e com a tela cheia ligada
    // o editor abria emoldurado enquanto a página estava sangrada.
    val fullBleedSetting by AppSettings.fullBleedDetailArtwork.collectAsStateWithLifecycle()
    val canvasEnabled by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val pagePortraitCanvas = remember(page.browseId, canvasEnabled) {
        if (canvasEnabled && page.type == BrowseType.ALBUM) {
            CanvasRepository.cachedAlbum(
                album = page.catalogueAlbumTitle(),
                artist = page.catalogueAlbumArtist(),
                requirePortrait = true,
                portraitHeightRange = CanvasRepository.albumPortraitQuality(
                    context.resources.displayMetrics.widthPixels,
                ).heightRange,
            )
        } else {
            null
        }
    }

    // A proporção da capa escolhida vem da própria imagem: retrato (até 3:4)
    // ganha o quadro alto, como a capa animada na página. Remota conta como
    // quadrada - o formato é personalização da imagem que ele escolheu.
    var firstCoverPass by remember { mutableStateOf(true) }
    LaunchedEffect(cover) {
        // Na abertura, uma escolha salva (o duplo toque) vence a detecção; a
        // partir daí, toda troca de foto dita o quadro.
        val skip = firstCoverPass && draft.picked == null && draft.hasSavedPortrait
        firstCoverPass = false
        if (skip) return@LaunchedEffect
        val local = cover?.takeIf {
            it.startsWith("file:") || it.startsWith("content:") || it.startsWith("/")
        }
        draft.coverPortrait = local != null && withContext(Dispatchers.IO) {
            runCatching {
                val uri = if (local.startsWith("/")) Uri.fromFile(File(local)) else Uri.parse(local)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)
                    ?.use { BitmapFactory.decodeStream(it, null, bounds) }
                bounds.outHeight > bounds.outWidth
            }.getOrDefault(false)
        }
    }
    val localRowsHere = remember(page.browseId) { LocalTrackRows.inAlbum(page.browseId) }
    var missingLocal by remember(page.browseId) { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(localRowsHere) {
        missingLocal = if (localRowsHere.isEmpty()) {
            emptySet()
        } else {
            LocalTrackRows.missing(context, page.browseId)
        }
    }
    val likeOverrides by LikeState.overrides.collectAsStateWithLifecycle()
    val hiddenByAlbum by HiddenTracksStore.hidden.collectAsStateWithLifecycle()
    val hiddenHere = hiddenByAlbum[page.browseId].orEmpty()
    val downloadedIds by Downloads.saved.collectAsStateWithLifecycle()
    val downloaded = songs.isNotEmpty() && songs.all { it.videoId in downloadedIds }
    // A linha que está tocando é a mesma linha destacada na página.
    val isCurrentRow = playingRowMatcher(songs, currentSong)
    // #167: onde o dedo tocou, em coordenadas da janela, para o cursor
    // nascer no caractere tocado quando o título abre.
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var lastTapWindow by remember { mutableStateOf<Offset?>(null) }
    var titleOpenTap by remember { mutableStateOf<Offset?>(null) }
    // #170: a mesma cor que o MainActivity carrega para o mini player, a barra de
    // baixo e os botoes redondos do topo (PageBarColors, active = true): o
    // preenchimento e o fio de 1dp das capsulas e do campo de busca saem daqui.
    // O texto dos destaques usa palette.onBackground, que na pagina e o
    // pageBar.title (branco no escuro, preto no claro).
    val pageBar = rememberPageBarColors(palette = palette, active = true)

    val pageContent: @Composable () -> Unit = {
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .onGloballyPositioned { rootCoords = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    rootCoords?.let { lastTapWindow = it.localToWindow(down.position) }
                }
            }
            // #155: tocar no que não é campo fecha o campo e o teclado. Os
            // campos consomem o toque deles, então isto pega só o resto.
            .pointerInput(Unit) { detectTapGestures(onTap = { closeFields() }) },
    ) {

        LazyColumn(
            state = listState,
            // O topo é o da camada do título: quem reserva a barra é o
            // cabeçalho, como na página. O pé leva a altura do teclado.
            contentPadding = PaddingValues(
                bottom = contentPadding.calculateBottomPadding() + imeBottom,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "info-header") {
                val face = InfoHeaderFace(
                    title = draft.title.ifBlank { draft.originalTitle },
                    credit = draft.artist.ifBlank { draft.originalArtist },
                    artists = draft.artists.map { ArtistRef(it.name, it.browseId) },
                    explicit = draft.explicit,
                    cover = cover,
                )
                val playtime = songs.playtime()
                // #163 (item 13): o texto do ano e o campo cruzam no mesmo
                // slot, em 180ms, sem o texto sumir e o campo nascer num quadro.
                val yearField: (@Composable () -> Unit) = {
                    InfoYearSlot(
                        editing = editingYear,
                        year = draft.shownYear,
                        draft = draft,
                        palette = palette,
                        onYear = { editingYear = true },
                        onDone = closeFields,
                    )
                }
                val draw: @Composable (InfoHeaderFace) -> Unit = { f ->
                    InfoHeaderBlock(
                        face = f,
                        // O vídeo da capa animada também é retrato: o quadro
                        // acompanha mesmo com a estática quadrada. E o retrato
                        // que a página já mostra (canvas/capa animada dela)
                        // abre aqui junto: é o mesmo quadro, 100%.
                        portraitCover = draft.coverPortrait ||
                            draft.pickedVideo != null ||
                            draft.savedVideo != null ||
                            page.animatedCover != null ||
                            pagePortraitCanvas != null,
                        // A sangria é a da página: a opção de tela cheia ligada
                        // sangra mesmo sem retrato, e qualquer retrato (do
                        // rascunho ou da página) sangra junto.
                        fullBleed = fullBleedSetting ||
                            draft.coverPortrait ||
                            draft.pickedVideo != null ||
                            draft.savedVideo != null ||
                            page.animatedCover != null ||
                            pagePortraitCanvas != null,
                        // Sem a opção, o retrato cresce da emoldurada para a
                        // sangrada com a mola, como na página; com ela, já
                        // nasce sangrado.
                        portraitBleedFromSmall = !fullBleedSetting && (
                            draft.coverPortrait ||
                                draft.pickedVideo != null ||
                                draft.savedVideo != null ||
                                page.animatedCover != null ||
                                pagePortraitCanvas != null
                            ),
                        animatedCover = draft.pickedVideo?.toString() ?: draft.savedVideo,
                        coverFocusX = draft.coverFocusX,
                        coverFocusY = draft.coverFocusY,
                        type = draft.type,
                        year = draft.shownYear,
                        page = page,
                        artist = songs.firstOrNull(),
                        palette = palette,
                        playtime = playtime,
                        yearField = yearField,
                        onCoverPick = if (eyedropperActive) pickCoverColor else null,
                        onTitle = {
                            titleOpenTap = lastTapWindow
                            field = InfoField.TITLE
                        },
                        onArtist = { field = InfoField.ARTIST },
                        onCover = { coverMenuOpen = true },
                        onCoverAspect = {
                            val expands = !draft.coverPortrait
                            draft.coverPortrait = expands
                            // Com capa animada o quadro visual nao muda (o video
                            // ja e retrato): sem o toque, que mentiria o gesto.
                            if (draft.pickedVideo == null && draft.savedVideo == null) {
                                coverHaptics.play(
                                    if (expands) Haptic.ToggleOn else Haptic.ToggleOff,
                                )
                            }
                        },
                        onCoverDrag = { dx, dy ->
                            // Arrastar a foto para a direita mostra o lado esquerdo.
                            draft.coverFocusX = (draft.coverFocusX - dx).coerceIn(0f, 1f)
                            draft.coverFocusY = (draft.coverFocusY - dy).coerceIn(0f, 1f)
                        },
                        onExplicit = { draft.explicit = !draft.explicit },
                        onType = { rect ->
                            typeMenuAnchor = rect
                            typeMenuOpen = true
                        },
                        onYear = { editingYear = true },
                        titleField = if (field == InfoField.TITLE) {
                            { style, color, modifier ->
                                InfoTitleField(
                                    draft = draft,
                                    palette = palette,
                                    style = style,
                                    color = color,
                                    openTap = titleOpenTap,
                                    focus = titleFocus,
                                    bring = titleBring,
                                    onDone = closeFields,
                                    modifier = modifier,
                                )
                            }
                        } else {
                            null
                        },
                        // #178: o editor fica sempre passado (quem o mostra e o
                        // esconde é o AlbumHeaderBlock, com a animação), para o
                        // "Buscar artista" entrar e sair expandindo, não num quadro.
                        artistEditor = { modifier, leadPhoto ->
                            ArtistChipsField(
                                artists = draft.artists,
                                // O álbum não fica sem artista: o crédito é o
                                // nome que a página mostra, então tirar a
                                // última cápsula não faz nada.
                                onChange = { next ->
                                    if (next.isNotEmpty()) draft.artists = next
                                },
                                colors = ArtistFieldColors(
                                    ink = palette.onBackground,
                                    secondary = palette.onBackgroundVariant,
                                    // #170: o preenchimento e o fio de 1dp do mini
                                    // player e dos botões redondos do topo.
                                    chip = pageBar.container,
                                    // #170: cursor e fio de foco na cor do texto do
                                    // mini player/botões (branco no escuro, preto no claro).
                                    accent = palette.onBackground,
                                    chipEdge = pageBar.edge,
                                    chipEdgeWidth = pageBar.edgeWidth,
                                ),
                                // #178: todos são cápsulas; a primeira fica na mesma
                                // FlowRow das outras e usa a foto que já está na página.
                                pinnedCount = 0,
                                modifier = modifier,
                                leadPhoto = leadPhoto,
                                minArtists = 1,
                            )
                        },
                        artistEditing = field == InfoField.ARTIST,
                    )
                }
                // #178: o mesmo caminho nos dois estados — fora da edição, o
                // crossfade do Restaurar; com um campo aberto, o desenho ao vivo
                // (cada tecla muda o rosto, e cruzar recomeçaria a cada letra).
                // Antes eram dois ramos, e trocar de ramo descartava o
                // InfoHeaderBlock inteiro: a capa e o brilho eram recriados e
                // piscavam ao tocar no título.
                InfoHeaderCrossfade(
                    face = face,
                    live = editingYear || field == InfoField.TITLE || field == InfoField.ARTIST,
                    content = draw,
                )
            }

            // Os botões da página, na ordem da página e no vão dela (#119,
            // #284): 19dp depois do cabeçalho, fixo - com ou sem descrição.
            if (songs.isNotEmpty()) {
                item(key = "info-controls") {
                    Spacer(Modifier.height(INFO_META_ACTIONS_GAP))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .alpha(INERT_ALPHA)
                            .clearAndSetSemantics { },
                    ) {
                        AlbumActionRow(
                            palette = palette,
                            title = page.title,
                            resetKey = page.browseId,
                            savedToLibrary = page.library?.saved == true,
                            libraryEnabled = page.library != null,
                            downloadState = if (downloaded) {
                                DOWNLOAD_STATE_DOWNLOADED
                            } else {
                                DOWNLOAD_STATE_DOWNLOAD
                            },
                            downloadProgress = null,
                            shuffleActive = false,
                            isPlaying = false,
                            inert = true,
                        )
                    }
                }
            }

            // A seção de cores: o usuário pode escolher um fundo personalizado.

            // A descrição DEPOIS dos botões, como na página. #155: aberta, ela
            // é escrita no lugar dela mesma.
            // #184: o convite e o campo vazio são o mesmo quadro e trocam em
            // crossfade (180/160 ms).
            // #284: os vãos da página - 19dp até os botões, 12dp deles à
            // divisória sem descrição e 4dp com - e o texto, o convite ou o
            // campo sempre ACIMA da divisória, como na página.
            item(key = "info-description") {
                val editingDescription = field == InfoField.DESCRIPTION
                val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
                // Um slot só para os três estados (bloco fechado, convite e
                // campo): crossfade curto e altura na mola da casa, sem
                // escala em texto. Antes, com descrição existente, abrir era
                // troca de ramo sem animação nenhuma.
                val descState = when {
                    editingDescription -> 2
                    draft.description.isNotBlank() -> 0
                    else -> 1
                }
                Column(Modifier.fillMaxWidth()) {
                    // O vão anima junto com a troca de estado: trocar
                    // 12dp<->4dp num quadro era um salto seco de 8dp.
                    val descGap by animateDpAsState(
                        targetValue = if (
                            draft.description.isBlank() && !editingDescription
                        ) {
                            INFO_NO_DESCRIPTION_ACTIONS_GAP
                        } else {
                            INFO_ACTIONS_DESCRIPTION_GAP
                        },
                        animationSpec = if (reduceMotion) {
                            tween(0)
                        } else {
                            spring(dampingRatio = 0.92f, stiffness = 300f)
                        },
                        label = "infoDescriptionGap",
                    )
                    Spacer(Modifier.height(descGap))
                    AnimatedContent(
                        targetState = descState,
                        transitionSpec = {
                            val enter = if (reduceMotion) 0 else INFO_DESC_ENTER_MS
                            val exit = if (reduceMotion) 0 else INFO_DESC_EXIT_MS
                            (
                                fadeIn(tween(enter, easing = INFO_SWAP_EASING))
                                ) togetherWith (
                                fadeOut(tween(exit, easing = INFO_SWAP_EASING))
                                ) using SizeTransform(clip = true) { _, _ ->
                                if (reduceMotion) {
                                    tween(0)
                                } else {
                                    spring(dampingRatio = 0.92f, stiffness = 300f)
                                }
                            }
                        },
                        label = "infoDescription",
                    ) { state ->
                        when (state) {
                            0 -> AlbumDescriptionBlock(
                                text = draft.description,
                                palette = palette,
                                onEdit = { field = InfoField.DESCRIPTION },
                                actionsGap = 0.dp,
                                descriptionTopPadding = 0.dp,
                                highlightColor = palette.onBackground,
                            )
                            2 -> InfoDescriptionField(
                                draft = draft,
                                palette = palette,
                                focus = descriptionFocus,
                                bring = descriptionBring,
                            )
                            else -> InfoDescriptionInvite(
                                palette = palette,
                                onClick = { field = InfoField.DESCRIPTION },
                            )
                        }
                    }
                    if (descState != 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
                            thickness = 1.dp,
                            color = palette.divider,
                        )
                    }
                }
            }

            itemsIndexed(songs, key = { _, song -> "info-row-${song.videoId}" }) { index, song ->
                AlbumTrackRow(
                    song = song,
                    numbered = true,
                    releaseCover = page.thumbnailUrl,
                    palette = palette,
                    trackNumber = song.trackNumber ?: (index + 1),
                    artistBadgeSurface = albumExplicitBadgeSurface(palette),
                    detailTint = palette.onBackgroundDetail,
                    downloadedTint = palette.onBackground,
                    liked = likeOverrides[song.videoId] == LikeStatus.LIKE,
                    isCurrent = isCurrentRow(song),
                    isPlaying = isCurrentRow(song) && isPlaying,
                    localRow = LocalTrackRows.row(song.videoId) != null,
                    missing = song.videoId in missingLocal,
                    hidden = song.videoId in hiddenHere,
                    modifier = Modifier
                        .alpha(INERT_ALPHA)
                        .clearAndSetSemantics { },
                    inert = true,
                )
                if (index < songs.lastIndex) AlbumRowDivider(palette)
            }

            if (songs.isNotEmpty()) {
                item(key = "album-tracklist-end") {
                    AlbumTracklistEnd(palette)
                }
            }

            item(key = "info-foot") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (draft.hasSavedEdit) {
                        TextButton(onClick = onRestore) {
                            Text(
                                text = stringResource(R.string.metadata_restore),
                                style = MaterialTheme.typography.bodyLarge,
                                // O mesmo vermelho do menu de edição da faixa;
                                // numa página vermelha ele sumiria, então ali
                                // fica a cor do texto.
                                color = if (palette.background.clashesWithRed()) {
                                    palette.onBackground
                                } else {
                                    AccentRed
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    }

    // O editor em zoom out é o ÚNICO editor do álbum: a página espelhada
    // (pageContent) só existe como conteúdo do cartão. Campo de texto aberto
    // não sai dele — o cartão dá zoom de volta (zoomed) mantendo
    // Cancelar/Pronto no topo, e fechar o campo volta ao preview.
    AlbumStyleEditorOverlay(
        draft = draft,
        palette = palette,
        hazeState = hazeState,
        tab = editorTab,
        onTab = { editorTab = it },
        eyedropperActive = eyedropperActive,
        onEyedropper = { eyedropperActive = it },
        pageContent = pageContent,
        zoomed = field != null || editingYear,
        onCloseField = closeFields,
        onCoverMenu = { coverMenuOpen = true },
        coverMenuOpen = coverMenuOpen,
        onCoverMenuDismiss = { coverMenuOpen = false },
        onPickCoverPhoto = {
            coverMenuOpen = false
            onPickCoverPhoto()
        },
        onPickCoverVideo = {
            coverMenuOpen = false
            onPickCoverVideo()
        },
        typeMenuOpen = typeMenuOpen,
        typeMenuAnchor = typeMenuAnchor,
        onTypeMenuDismiss = { typeMenuOpen = false },
        onTypePick = { picked ->
            draft.type = picked
            typeMenuOpen = false
        },
        onFocusTitle = { field = InfoField.TITLE },
        onFocusArtist = { field = InfoField.ARTIST },
        onFocusYear = { editingYear = true },
        onFocusDescription = { field = InfoField.DESCRIPTION },
        onTypeCircle = { rect ->
            typeMenuAnchor = rect
            typeMenuOpen = true
        },
        onCancel = {
            // Gravando, nem Cancel nem o gesto de voltar entram: o Done já
            // está saindo, e um segundo pop levaria a página do álbum junto.
            if (!draft.saving) {
                draft.backgroundColor = styleSnapshot.first
                draft.fontFamily = styleSnapshot.second
                eyedropperActive = false
                onExitWithoutSaving()
            }
        },
        onDone = {
            if (!draft.saving) {
                eyedropperActive = false
                // O Pronto É o salvar: grava o rascunho inteiro e sai direto
                // para a página do álbum.
                onSave()
            }
        },
    )
}

/**
 * O menu da capa, aberto pelo toque nela: uma folha no rodapé com o mesmo
 * material, a mesma mola e as mesmas linhas dos alertas do app. Só aparece o
 * que faz sentido no estado - "Usar a capa padrão" só quando há uma escolhida.
 */
@Composable
internal fun CoverActionsSheet(
    palette: ArtworkPalette,
    hasCover: Boolean,
    hasVideo: Boolean,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onRemoveVideo: () -> Unit,
    onUseDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = rememberPageBarColors(palette = palette, active = true)
    // A MESMA base da barra de navegação: pageBarSurface com o fundo que ela
    // escolhe (vidro ou cor sólida) e o mesmo fio. O canto é o do menu da
    // faixa (30dp contínuo).
    val shape = IosMenuShape
    val container = MaterialTheme.colorScheme.surface
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val glassEnabled = LocalLiquidGlassEnabled.current && isGlassSupported()

    // #290: o mesmo fundo dos menus do ⋮ da página do álbum (AlbumMenuBackdrop):
    // foto da janela pelo PixelCopy, reduzida, borrada pelo RenderScript e com
    // véu de 50% por cima. Desfoca em qualquer versão, inclusive Android 11,
    // onde o Haze não desfoca. Sem foto, fica só o véu.
    val view = LocalView.current
    val backdrop = rememberAlbumMenuBackdrop()
    var captureToken by remember { mutableStateOf<Int?>(null) }
    var ready by remember { mutableStateOf(false) }
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!reduceDynamicBlur) {
            // Dois quadros com a folha ainda invisível para ela não entrar na foto.
            withFrameNanos { }
            withFrameNanos { }
            captureToken = backdrop.begin(view)
            withTimeoutOrNull(ALBUM_MENU_CAPTURE_WAIT_MS) {
                while (!backdrop.settled) {
                    withFrameNanos { }
                }
            }
        }
        ready = true
        enter.animateTo(
            1f,
            if (reduceMotion) {
                tween(0)
            } else {
                spring(dampingRatio = 0.92f, stiffness = 300f)
            },
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            captureToken?.let { token -> backdrop.end(token) }
            captureToken = null
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (reduceDynamicBlur) Modifier.background(SCRIM_COLOR) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (!reduceDynamicBlur) {
            AlbumMenuBackdropSurface(state = backdrop, fade = { enter.value })
        }
        if (ready) {
            MaterialTheme(
                colorScheme = MaterialTheme.colorScheme.copy(
                    primary = colors.title,
                    error = alertDestructiveRed(),
                    onSurface = colors.title,
                ),
            ) {
                Column(
                    modifier = Modifier
                        // A mesma largura das barras de baixo (mini player e
                        // navegação), para a folha ler como o mesmo objeto.
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = enter.value
                            val scale = 0.98f + 0.02f * p
                            scaleX = scale
                            scaleY = scale
                            translationY = (1f - p) * 16.dp.toPx()
                            alpha = p
                        }
                        .pageBarSurface(
                            shape = shape,
                            colors = colors,
                            paint = colors.paint,
                            behind = when {
                                glassEnabled -> Modifier.liquidGlass(shape = shape)
                                else -> Modifier.background(container)
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    AlertAction(
                        label = stringResource(R.string.cover_choose_photo),
                        emphasised = false,
                        onClick = onPickPhoto,
                    )
                    AlertRule()
                    AlertAction(
                        label = stringResource(R.string.cover_choose_video),
                        emphasised = false,
                        onClick = onPickVideo,
                    )
                    if (hasVideo) {
                        AlertRule()
                        AlertAction(
                            label = stringResource(R.string.cover_remove_video),
                            emphasised = false,
                            destructive = true,
                            onClick = onRemoveVideo,
                        )
                    }
                    if (hasCover) {
                        AlertRule()
                        AlertAction(
                            label = stringResource(R.string.cover_use_default),
                            emphasised = false,
                            destructive = true,
                            onClick = onUseDefault,
                        )
                    }
                    AlertRule()
                    AlertAction(
                        label = stringResource(R.string.cancel),
                        emphasised = true,
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}

/** O que o cabeçalho da página desenha, como dado: é o que o crossfade do Restaurar cruza. */
/** O que o crossfade do Restaurar cruza. Tipo e ano ficam de fora: a linha os anima sozinha (AnimatedMetaLabel). */
private data class InfoHeaderFace(
    val title: String,
    val credit: String,
    val artists: List<ArtistRef>,
    val explicit: Boolean,
    val cover: String?,
)

/**
 * #184: o que o crossfade do Restaurar cruza — título, crédito, artistas e
 * capa. O E fica de fora: ele é um campo que troca ao vivo e a cor do selo já
 * anima sozinha no AlbumMetaLine (200 ms).
 */
private data class InfoHeaderRest(
    val title: String,
    val credit: String,
    val artists: List<ArtistRef>,
    val cover: String?,
)

private fun InfoHeaderFace.rest() = InfoHeaderRest(title, credit, artists, cover)

private fun InfoHeaderRest.toFace(explicit: Boolean) =
    InfoHeaderFace(title, credit, artists, explicit, cover)

/**
 * O cabeçalho da página desenhado a partir de [face] (o rascunho de agora, ou o
 * de antes do Restaurar). Os toques vêm ao vivo; as medidas são as de sempre.
 */
@Composable
private fun InfoHeaderBlock(
    face: InfoHeaderFace,
    portraitCover: Boolean,
    /** A sangria como a página do álbum está: opção de tela cheia ou retrato. */
    fullBleed: Boolean,
    /** O retrato cresce da emoldurada (sem a opção) em vez de nascer sangrado. */
    portraitBleedFromSmall: Boolean,
    /** Conta-gotas ativo: o toque na capa escolhe a cor; null é o gesto normal. */
    onCoverPick: ((Offset, IntSize) -> Unit)? = null,
    /** O ponto focal da capa estática, 0..1 (0.5 = centro). */
    coverFocusX: Float = 0.5f,
    coverFocusY: Float = 0.5f,
    /** O vídeo da capa animada em edição (escolhido ou já salvo); null sem vídeo. */
    animatedCover: String? = null,
    type: String,
    year: String,
    page: DetailPage,
    artist: Song?,
    palette: ArtworkPalette,
    playtime: String?,
    yearField: (@Composable () -> Unit)?,
    onTitle: () -> Unit,
    onArtist: () -> Unit,
    onCover: () -> Unit,
    /** O duplo toque na capa: alterna o quadro 1:1 ↔ 3:4. */
    onCoverAspect: () -> Unit,
    /** O arrasto na capa, em fração do quadro: move o ponto focal. */
    onCoverDrag: (Float, Float) -> Unit,
    onExplicit: () -> Unit,
    onType: (Rect) -> Unit,
    onYear: () -> Unit,
    /** #155: o título aberto para edição, no lugar do Text; null fora da edição. */
    titleField: (@Composable (TextStyle, Color, Modifier) -> Unit)?,
    /** #178: o editor do artista (cápsulas + busca); sempre passado pela página de informações. */
    artistEditor: (@Composable (Modifier, String?) -> Unit)?,
    /** #178: o editor do artista está aberto agora; false desenha os nomes em repouso. */
    artistEditing: Boolean,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glowUrl = if (page.type == BrowseType.ALBUM && !reduceDynamicBlur) {
        face.cover.artworkAt(HEADER_ART_PX)
    } else {
        null
    }
    val albumGlow = rememberAlbumCoverGlow(glowUrl)
    val mbVersion by MusicBrainzCredits.updates.collectAsStateWithLifecycle()
    val infoGenre = remember(mbVersion, page.browseId, face.credit) {
        val title = page.catalogueAlbumTitle()
        val artist = page.catalogueAlbumArtist().ifBlank { face.credit }
        MusicBrainzCredits.albumGenre(title, artist)
    }

    AlbumHeaderBlock(
        page = page,
        credit = face.credit,
        artist = artist,
        // Todos os artistas do rascunho: o cabeçalho desenha cada nome com a
        // vírgula entre eles, e o toque em qualquer um abre a edição do artista.
        artistChoices = face.artists,
        metaSegments = infoMetaSegments(
            type = type,
            year = year,
            palette = palette,
            playtime = playtime,
            onType = onType,
            onYear = onYear,
            yearField = yearField,
            genre = albumGenreName(infoGenre),
        ),
        isExplicit = face.explicit,
        textColor = palette.onBackground,
        secondaryTextColor = palette.onBackgroundVariant,
        artistColor = palette.onBackground,
        onArtistClick = null,
        coverUrl = face.cover,
        // O 3:4 cresce da capa emoldurada para a sangrada com a mola, em vez de
        // a largura saltar - e vale também no duplo toque.
        portraitBleedFromSmall = portraitBleedFromSmall,
        coverFocusX = coverFocusX,
        coverFocusY = coverFocusY,
        animatedCover = animatedCover,
        coverBackground = palette.elevated,
        // O pé da capa 3:4 se dissolve no fundo da página, igual à tela do álbum.
        coverFootFadeColor = palette.background,
        editing = AlbumHeaderEditing(
            title = face.title,
            onTitle = onTitle,
            onArtist = onArtist,
            onCover = onCover,
            onCoverAspect = onCoverAspect,
            onCoverDrag = onCoverDrag,
            onCoverPick = onCoverPick,
            onExplicit = onExplicit,
        ),
        albumScale = true,
        portraitCover = portraitCover,
        // A sangria do editor é a da página (opção de tela cheia e retrato
        // dela, mais o que o rascunho indicar): abre exatamente como ela está.
        fullBleed = fullBleed,
        coverGlow = { glowModifier ->
            AlbumCoverGlow(
                glow = albumGlow,
                palette = palette,
                modifier = glowModifier,
            )
        },
        // #155: os campos abertos desenham no próprio lugar do texto.
        titleField = titleField,
        artistEditor = artistEditor,
        artistEditing = artistEditing,
    )
}

/** O crossfade do Restaurar: 200 ms, uma curva só (ease-in-out do iOS), só alpha. */
private const val INFO_SWAP_MS = 200
private val INFO_SWAP_EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * A troca do cabeçalho não é seca: o de antes continua desenhado na mesma
 * caixa com o alpha caindo (1 → 0) enquanto o de agora sobe (0 → 1), no mesmo
 * tempo e na mesma curva. Nada se move, nada muda de tamanho; com a troca
 * terminada fica um cabeçalho só, o de agora, idêntico ao da página.
 *
 * #184: o cruzamento olha só o que o Restaurar muda (título, crédito,
 * artistas, capa). Antes comparava o face inteiro, com o E dentro: tocar no E
 * mudava `face != shown` e cruzava o cabeçalho todo — a capa era recriada na
 * camada de saída e voltava a carregar, o resto do cabeçalho caía para o alfa
 * e o selo aparecia duas vezes, uma sobre a outra.
 */
@Composable
private fun InfoHeaderCrossfade(
    face: InfoHeaderFace,
    /** #178: com um campo aberto, desenha o rosto de agora sem cruzar. */
    live: Boolean,
    content: @Composable (InfoHeaderFace) -> Unit,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val rest = face.rest()
    var shown by remember { mutableStateOf(rest) }
    var outgoing by remember { mutableStateOf<InfoHeaderRest?>(null) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(rest, live, reduceMotion) {
        if (live) {
            // #178: ao vivo, o rosto é o de agora e não há crossfade; o slot
            // continua o mesmo, então a capa e o brilho não são recriados.
            shown = rest
            outgoing = null
            alpha.snapTo(1f)
            return@LaunchedEffect
        }
        if (rest != shown) {
            if (reduceMotion) {
                shown = rest
                outgoing = null
                alpha.snapTo(1f)
            } else {
                alpha.snapTo(0f)
                outgoing = shown
                shown = rest
                alpha.animateTo(1f, tween(INFO_SWAP_MS, easing = INFO_SWAP_EASING))
                outgoing = null
            }
        }
    }
    Box(Modifier.fillMaxWidth()) {
        outgoing?.let { old ->
            Box(Modifier.graphicsLayer { this.alpha = 1f - alpha.value }) {
                content(old.toFace(face.explicit))
            }
        }
        Box(
            Modifier.graphicsLayer {
                this.alpha = if (outgoing != null) alpha.value else 1f
            },
        ) {
            content((if (live) rest else shown).toFace(face.explicit))
        }
    }
}

/**
 * "Tipo · ano · 12 min", na ordem e nos textos da página (sem o número de
 * faixas, como no #134), com o toque de quem se edita. A duração é o que as
 * faixas dizem, e não se toca.
 */
/** Página vermelha/rosa/laranja: o AccentRed se misturaria com o fundo. */
private fun Color.clashesWithRed(): Boolean {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[1] > 0.35f && (hsv[0] < 45f || hsv[0] > 330f)
}

@Composable
private fun infoMetaSegments(
    type: String,
    year: String,
    palette: ArtworkPalette,
    playtime: String?,
    onType: (Rect) -> Unit,
    onYear: () -> Unit,
    yearField: (@Composable () -> Unit)?,
    genre: String? = null,
): List<AlbumMetaSegment> {
    val segments = mutableListOf<AlbumMetaSegment>()
    // O que se edita (tipo, ano, E) vai na cor principal; o que não se edita
    // (o tempo) fica na cor secundária da paleta.
    // #160: era onBackground a 38%, o mesmo apagado dos botões inertes, e ficava
    // em 3,5:1 no escuro e 2,1:1 no claro, abaixo do piso de 4,5:1. A cor
    // secundária da paleta nasce com esse piso garantido nos dois temas (8,2:1
    // no escuro, 4,5:1 no claro) e continua bem mais apagada que o tipo e o ano,
    // que vão na cor principal.
    val metaApagada = palette.onBackgroundVariant
    // O tipo e o ano vão como conteúdo próprio: a caixa anima a largura e o
    // texto cruza; a linha usa o Row de pedaços do AlbumMetaLine e os vizinhos
    // refluem a cada quadro. Os toques são os mesmos (onType(bounds) e onYear).
    val typeLabel = releaseTypeLabel(type) ?: stringResource(R.string.release_type_album)
    val typeContent: @Composable () -> Unit = {
        AnimatedMetaLabel(
            text = typeLabel,
            color = palette.onBackground,
            onTapAt = onType,
            restingMarkColor = palette.onBackground,
        )
    }
    segments += AlbumMetaSegment(
        text = typeLabel,
        content = typeContent,
        color = palette.onBackground,
    )
    if (!genre.isNullOrBlank()) {
        // #163 (item 22): o gênero entra apagado e sem toque, como na página.
        segments += AlbumMetaSegment(text = genre, color = metaApagada)
    }
    // Sem ano conhecido o campo ainda existe no editor: é onde ele é posto.
    if (year.isNotEmpty() || yearField != null) {
        val yearContent: @Composable () -> Unit = if (yearField != null) {
            yearField
        } else {
            {
                AnimatedMetaLabel(
                    text = year,
                    color = palette.onBackground,
                    onTap = onYear,
                    restingMarkColor = palette.onBackground,
                )
            }
        }
        segments += AlbumMetaSegment(
            text = year.ifEmpty { "0000" },
            content = yearContent,
            color = palette.onBackground,
        )
    }
    if (!playtime.isNullOrEmpty()) {
        // #284: a duração não se edita, então vai apagada como os botões
        // inertes - na secundária da paleta, a mesma do gênero, que #160
        // garante acima do piso de contraste (o 38% dos botões não passava).
        segments += AlbumMetaSegment(text = playtime, color = metaApagada)
    }
    return segments
}

/** O ano aberto no lugar do texto, com o mesmo tipo e a mesma cor da linha. */
@Composable
private fun InfoYearField(draft: AlbumInfoDraft, palette: ArtworkPalette, onDone: () -> Unit) {
    val yearFocus = remember { FocusRequester() }
    // A caixa tem a largura exata do texto do ano que ela substitui: ocupa o
    // mesmo espaço e não empurra o "·" seguinte nem o resto da linha.
    val slotText = remember { draft.shownYear.ifEmpty { "0000" } }
    val lineStyle = albumMetaLineStyle().copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val slotWidth = remember(slotText, lineStyle) {
        with(density) {
            measurer.measure(
                text = slotText,
                style = lineStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width.toDp()
        }
    }
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val line = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        yearFocus.requestFocus()
        line.animateTo(
            1f,
            tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING),
        )
    }
    BasicTextField(
        value = draft.year,
        onValueChange = { raw -> draft.year = raw.filter(Char::isDigit).take(4) },
        singleLine = true,
        textStyle = lineStyle.copy(color = palette.onBackground),
        cursorBrush = SolidColor(palette.onBackground),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .width(slotWidth)
            .focusRequester(yearFocus)
            .drawBehind {
                val stroke = INFO_FIELD_LINE.toPx()
                val veil = line.value * INFO_FIELD_LINE_ALPHA
                if (stroke > 0f && veil > 0.001f) {
                    val y = size.height - stroke / 2f
                    drawLine(
                        color = palette.onBackground.copy(alpha = veil),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = stroke,
                    )
                }
            },
                    )
}

/**
 * Seção "Cores" da aba COLORS do editor: a cor-semente da página.
 *
 * A automática (null) é a cor que o app gera da capa; ao escolher outra, a
 * paleta deriva fundo, textos e botões a partir desta semente, pela mesma
 * derivação de sempre (#290: o "Restaurar" apaga a cor e volta à automática).
 * O conta-gotas liga o toque na capa à escolha: com ele ligado, tocar (ou
 * arrastar) na foto do editor pinta o fundo com o pixel tocado; desligado, a
 * capa volta aos gestos de sempre.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorsSection(
    backgroundColor: Int?,
    onAutomatic: () -> Unit,
    onColorPicked: (Int) -> Unit,
    eyedropperActive: Boolean,
    onEyedropperToggle: (Boolean) -> Unit,
    palette: ArtworkPalette,
) {
    var hexDraft by remember(backgroundColor) {
        mutableStateOf(backgroundColor?.let { "%06X".format(it and 0xFFFFFF) }.orEmpty())
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.album_editor_background_color),
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onAutomatic) {
                Text(
                    text = stringResource(R.string.album_editor_automatic),
                    color = if (backgroundColor == null) {
                        palette.onBackground
                    } else {
                        palette.onBackgroundVariant
                    },
                )
            }
            TextButton(onClick = { onEyedropperToggle(!eyedropperActive) }) {
                Text(
                    text = if (eyedropperActive) {
                        stringResource(R.string.album_editor_eyedropper_on)
                    } else {
                        stringResource(R.string.album_editor_eyedropper)
                    },
                    color = if (eyedropperActive) {
                        palette.onBackground
                    } else {
                        palette.onBackgroundVariant
                    },
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            INFO_PRESET_COLORS.forEach { preset ->
                val selected = backgroundColor == preset.toArgb()
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(preset)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) {
                                palette.onBackground
                            } else {
                                palette.onBackgroundVariant.copy(alpha = 0.4f)
                            },
                            shape = CircleShape,
                        )
                        .clickable { onColorPicked(preset.toArgb()) },
                )
            }
        }
        BasicTextField(
            value = hexDraft,
            onValueChange = { next ->
                val clean = next.uppercase()
                    .filter { it in "0123456789ABCDEF" }
                    .take(6)
                hexDraft = clean
                if (clean.length == 6) {
                    clean.toIntOrNull(16)?.let { onColorPicked(0xFF000000.toInt() or it) }
                }
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = palette.onBackground,
                fontWeight = FontWeight.SemiBold,
            ),
            cursorBrush = SolidColor(palette.onBackground),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.onBackgroundVariant.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        Text(
            text = stringResource(R.string.album_editor_background_hex),
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundVariant,
        )
    }
}

/** As cores prontas da grade: do vermelho ao cinza-azulado, mais branco e preto. */
private val INFO_PRESET_COLORS = listOf(
    Color(0xFFE53935), Color(0xFFD81B60), Color(0xFF8E24AA), Color(0xFF5E35B1),
    Color(0xFF3949AB), Color(0xFF1E88E5), Color(0xFF00ACC1), Color(0xFF00897B),
    Color(0xFF43A047), Color(0xFF7CB342), Color(0xFFC0CA33), Color(0xFFFDD835),
    Color(0xFFFFB300), Color(0xFFFB8C00), Color(0xFFF4511E), Color(0xFF6D4C41),
    Color(0xFF757575), Color(0xFF455A64), Color(0xFFFFFFFF), Color(0xFF000000),
)

/** Um corte do título: o id que vai para o disco e a família que o desenha. */
private class InfoTitleFont(val key: String, val labelRes: Int, val family: FontFamily)

/**
 * Os cinco cortes embutidos do título (SF Pro Display, os mesmos de Theme).
 * O id é o que o rascunho guarda em [AlbumEdit.fontFamily]; sem escolha, vale
 * a fonte do app.
 */
private val INFO_TITLE_FONTS = listOf(
    InfoTitleFont("regular", R.string.album_editor_font_regular, FontFamily(Font(R.font.sf_pro_display_regular, FontWeight.W400))),
    InfoTitleFont("medium", R.string.album_editor_font_medium, FontFamily(Font(R.font.sf_pro_display_medium, FontWeight.W500))),
    InfoTitleFont("semibold", R.string.album_editor_font_semibold, FontFamily(Font(R.font.sf_pro_display_semibold, FontWeight.W600))),
    InfoTitleFont("bold", R.string.album_editor_font_bold, FontFamily(Font(R.font.sf_pro_display_bold, FontWeight.W700))),
    InfoTitleFont("heavy", R.string.album_editor_font_heavy, FontFamily(Font(R.font.sf_pro_display_heavy, FontWeight.W800))),
)

/**
 * Seção "FONTS" do editor: a fonte do título do álbum.
 *
 * Só o título usa a escolha — o campo aberto mostra o corte escolhido ao vivo
 * e o título fechado continua com a fonte da página; o resto do app (player,
 * mini player, notificação) mantém a fonte do sistema. "Padrão do app" volta
 * para a fonte sem escolha nenhuma.
 */
@Composable
private fun FontsSection(
    fontFamily: String?,
    onFontSelected: (String?) -> Unit,
    palette: ArtworkPalette,
) {
    val options = listOf<Pair<String?, String>>(
        null to stringResource(R.string.album_editor_app_default),
    ) + INFO_TITLE_FONTS.map { it.key to stringResource(it.labelRes) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.album_editor_title_font),
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        options.forEach { (key, label) ->
            val selected = fontFamily == key
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) {
                            palette.onBackground.copy(alpha = 0.1f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable { onFontSelected(key) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val family = INFO_TITLE_FONTS.firstOrNull { it.key == key }?.family
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = family ?: MaterialTheme.typography.bodyLarge.fontFamily,
                    ),
                    color = palette.onBackground,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(palette.onBackground),
                    )
                }
            }
        }
    }
}

/** As abas do editor de estilo, na barrinha de baixo. */
private enum class AlbumEditorTab(val labelRes: Int) {
    ARTWORK(R.string.album_editor_tab_artwork),
    TITLE(R.string.album_editor_tab_title),
    COLORS(R.string.album_editor_tab_colors),
    FONTS(R.string.album_editor_tab_fonts),
}

/**
 * O fio claro das cápsulas/círculos/abas cinza do editor: 1dp de branco a
 * 12%, o bastante para separar o cinza do fundo preto sem virar moldura.
 */
private val EDITOR_HAIRLINE = Color.White.copy(alpha = 0.12f)

/** Para onde a saída animada do editor vai quando ela termina. */
private enum class EditorExit { CANCEL, DONE }

/** A saída do editor (cartão crescendo de volta, fundo e controles sumindo). */
private const val EDITOR_EXIT_MS = 320

/**
 * A entrada de um grupo de controles do editor: fade com uma subida leve,
 * escalonada pelo [delayMs] de cada grupo. Na saída o atraso some e o fade
 * é mais curto, para tudo sumir junto com o cartão.
 */
@Composable
private fun Modifier.editorEnter(
    visible: Boolean,
    delayMs: Int,
    reduceMotion: Boolean,
): Modifier {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = when {
            reduceMotion -> tween(0)
            visible -> tween(220, delayMillis = delayMs, easing = INFO_SWAP_EASING)
            else -> tween(160, easing = INFO_SWAP_EASING)
        },
        label = "editorEnter",
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 10.dp.toPx()
    }
}

/**
 * O toque dos botões do editor: sem ripple do Material, encolhendo para
 * 0,94 com a mola curta enquanto o dedo está nele, e o toque leve do app
 * (Select nos seletores/abas, Tap no Cancel/Done). Vai primeiro na cadeia
 * de modificadores, para a escala pegar o fundo e o fio junto.
 */
@Composable
private fun Modifier.editorPress(
    enabled: Boolean,
    haptic: Haptic,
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
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
        ) {
            haptics.play(haptic)
            onClick()
        }
}

/**
 * O editor de estilo em tela cheia, como na referência: a página do álbum
 * de verdade (a mesma lista, com capa, título e campos ao vivo) encolhe
 * num cartão no meio, com Cancel/Done em cima e, embaixo, os seletores
 * circulares da aba escolhida sobre a barrinha de abas. Como é a página
 * mesma, cor e fonte mudam na tela na hora (a paleta usa a cor do rascunho
 * como semente). O Done grava o rascunho inteiro e sai direto para a
 * página do álbum; o Cancel desfaz cor e fonte e sai sem gravar. Nenhum
 * dos dois cai na página antiga de edição.
 *
 * Mora num Dialog de tela cheia de propósito: assim fica por cima do mini
 * player e da barra de navegação do app, que senão cobririam os seletores.
 *
 * A entrada é a página em tela cheia encolhendo até o cartão (o fundo preto
 * entra em fade e os controles sobem escalonados); a saída é o caminho
 * inverso, e só quando ela termina o Cancel/Done de verdade é chamado, uma
 * vez só. Gravando, nem Cancel nem voltar entram, como antes.
 */
@Composable
private fun AlbumStyleEditorOverlay(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    hazeState: HazeState?,
    tab: AlbumEditorTab,
    onTab: (AlbumEditorTab) -> Unit,
    eyedropperActive: Boolean,
    onEyedropper: (Boolean) -> Unit,
    pageContent: @Composable () -> Unit,
    /** Campo de texto aberto: o cartão dá zoom de volta, sem sair do editor. */
    zoomed: Boolean,
    onCloseField: () -> Unit,
    onCoverMenu: () -> Unit,
    coverMenuOpen: Boolean,
    onCoverMenuDismiss: () -> Unit,
    onPickCoverPhoto: () -> Unit,
    onPickCoverVideo: () -> Unit,
    typeMenuOpen: Boolean,
    typeMenuAnchor: Rect?,
    onTypeMenuDismiss: () -> Unit,
    onTypePick: (String) -> Unit,
    onFocusTitle: () -> Unit,
    onFocusArtist: () -> Unit,
    onFocusYear: () -> Unit,
    onFocusDescription: () -> Unit,
    onTypeCircle: (Rect) -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    var hexOpen by remember { mutableStateOf(false) }
    val hexFocus = remember { FocusRequester() }
    LaunchedEffect(hexOpen) {
        if (hexOpen) {
                runCatching { hexFocus.requestFocus() }
        }
    }
    var hexDraft by remember(draft.backgroundColor) {
        mutableStateOf(draft.backgroundColor?.let { "%06X".format(it and 0xFFFFFF) }.orEmpty())
    }

    // Entrada/saída: `entered` liga no primeiro quadro e dispara as
    // animações de entrada; `exitAction` guarda para onde a saída vai e
    // trava qualquer outro toque até ela chamar o fechamento/salvamento.
    var entered by remember { mutableStateOf(false) }
    var exitAction by remember { mutableStateOf<EditorExit?>(null) }
    var askDiscard by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    LaunchedEffect(exitAction) {
        val action = exitAction ?: return@LaunchedEffect
        delay(if (reduceMotion) 0L else EDITOR_EXIT_MS.toLong())
        if (action == EditorExit.CANCEL) onCancel() else onDone()
    }
    val shown = entered && exitAction == null
    // Gravando ou já saindo, nada responde: um segundo pop levaria a página
    // do álbum junto, e um segundo Done gravaria duas vezes.
    val controlsEnabled = !draft.saving && exitAction == null && !askDiscard

    val startExit: (EditorExit) -> Unit = { action ->
        // O latch vale também sem animação: sem ele, toque duplo em
        // Cancelar (ou Cancelar+Pronto) podia dar dois pops.
        if (exitAction == null && !draft.saving) {
            exitAction = action
        }
    }
    // Voltar (gesto/botão do sistema) fecha primeiro o que está aberto por
    // cima — menu, Hex, campo — e só depois cancela. A pílula Cancelar
    // cancela de verdade, mesmo com um campo aberto.
    val requestCancel: (Boolean) -> Unit = { fromBack ->
        when {
            draft.saving || exitAction != null -> Unit
            // Voltar com o alerta aberto só fecha o alerta, de volta ao editor.
            askDiscard -> askDiscard = false
            // Voltar com menu/Hex aberto fecha só ele, de volta ao editor.
            fromBack && coverMenuOpen -> onCoverMenuDismiss()
            fromBack && typeMenuOpen -> onTypeMenuDismiss()
            fromBack && hexOpen -> hexOpen = false
            // Voltar com um campo aberto fecha o campo e volta ao preview,
            // sem sair do editor.
            fromBack && zoomed -> onCloseField()
            // Edição fora do estilo (título/artista/ano/descrição...) feita
            // nesta sessão não some sem confirmar: o Cancel pergunta antes,
            // com o mesmo alerta da página. Só estilo sai direto, como antes.
            draft.nonStyleDirty -> askDiscard = true
            else -> startExit(EditorExit.CANCEL)
        }
    }
    val requestDone: () -> Unit = {
        if (!draft.saving && exitAction == null && !askDiscard) {
            startExit(EditorExit.DONE)
        }
    }

    val backgroundAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 200,
            easing = INFO_SWAP_EASING,
        ),
        label = "editorBackground",
    )
    val cardProgress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        // Entrada e saída na mesma mola: sair é o caminho inverso de
        // entrar, não um tween seco no fim.
        animationSpec = if (reduceMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.92f, stiffness = 300f)
        },
        label = "editorCard",
    )
    val tabSlidePx = with(LocalDensity.current) { 12.dp.roundToPx() }
    // O zoom do campo: 0 é o preview encolhido, 1 é o cartão crescido até
    // caber na área entre o topo e o teclado. Mesma mola da entrada.
    val zoomProgress by animateFloatAsState(
        targetValue = if (zoomed && shown) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.92f, stiffness = 300f)
        },
        label = "editorZoom",
    )

    // O ambiente do editor é a cor do álbum escurecida, não preto puro:
    // quem edita continua dentro do álbum, e trocar a cor na aba CORES
    // tinge a tela inteira junto com o cartão. A cor anima (não corta) e
    // respeita reduzir animação. Os controles usam o mesmo contêiner da
    // página (PageBarColors) que Cancelar/Pronto já usam — um material só.
    val pageBar = rememberPageBarColors(palette = palette, active = true)
    val editorBackground by animateColorAsState(
        targetValue = lerp(palette.background, Color.Black, 0.55f),
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 300,
            easing = INFO_SWAP_EASING,
        ),
        label = "editorBackdrop",
    )
    // Tinta sobre o fundo escurecido (rótulos dos seletores): branca quando
    // o fundo ficou escuro, a da página quando ele continua claro.
    val editorInk = if (editorBackground.luminance() < 0.35f) {
        Color.White
    } else {
        palette.onBackground
    }

    Dialog(
        onDismissRequest = { requestCancel(true) },
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            // Edge-to-edge: o fundo do editor desenha atrás das barras do
            // sistema, em vez de a janela parar antes delas e sobrar a
            // faixa preta/colorida em cima e embaixo.
            decorFitsSystemWindows = false,
        ),
    ) {
        // A janela do Dialog, por padrão, não desenha atrás das barras do
        // sistema: só pintar statusBarColor/navigationBarColor não pegava
        // no Android 11 — a barra de status ficava preta e a área dos
        // gestos mostrava outra cor contra o fundo tingido. Para as barras
        // serem o fundo do editor, a janela precisa ser edge-to-edge
        // (decorFitsSystemWindows = false, para o conteúdo desenhar atrás
        // das barras), sem as flags translúcidas, desenhando o fundo das
        // barras, e com o fundo da própria janela na mesma cor (é ele que
        // aparece em qualquer respiro). O conteúdo já reserva os insets
        // (statusBarsPadding/navigationBarsPadding), então nada fica
        // embaixo das barras. Ao fechar, o Dialog some e a Activity volta
        // a mandar nas barras dela.
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        val dialogView = LocalView.current
        SideEffect {
            dialogWindow?.let { window ->
                val barColor = editorBackground.toArgb()
                androidx.core.view.WindowCompat
                    .setDecorFitsSystemWindows(window, false)
                window.addFlags(
                    android.view.WindowManager.LayoutParams
                        .FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS,
                )
                window.clearFlags(
                    android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                        android.view.WindowManager.LayoutParams
                            .FLAG_TRANSLUCENT_NAVIGATION,
                )
                // Barras transparentes: quem pinta atrás delas é o fundo
                // do editor (edge-to-edge), como no host — assim as faixas
                // acompanham o fade de entrada/saída e a troca de cor sem
                // desencontro. A cor opaca da janela só aparece se algo
                // sobrar fora do conteúdo.
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                window.setBackgroundDrawable(
                    android.graphics.drawable.ColorDrawable(barColor),
                )
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    // Sem o véu de contraste que o sistema põe sobre a
                    // área de gestos: ele mudava a cor da faixa de baixo.
                    window.isNavigationBarContrastEnforced = false
                    window.isStatusBarContrastEnforced = false
                }
                // Sem o véu de escurecimento da plataforma atrás do Dialog:
                // ele tingia as faixas das barras de preto.
                window.setDimAmount(0f)
                val lightBars = editorBackground.luminance() > 0.35f
                androidx.core.view.WindowCompat
                    .getInsetsController(window, dialogView)
                    .apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(editorBackground.copy(alpha = backgroundAlpha)),
        ) {
            Column(Modifier.fillMaxSize().imePadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        // Cancelar/Pronto sempre por cima do cartão, mesmo
                        // durante a entrada/zoom: nunca somem atrás dele.
                        .zIndex(2f)
                        .editorEnter(shown, delayMs = 0, reduceMotion = reduceMotion)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    EditorTopButton(
                        text = stringResource(R.string.cancel),
                        palette = palette,
                        hazeState = hazeState,
                        emphasised = true,
                        enabled = controlsEnabled,
                        dimmed = draft.saving,
                        onClick = { requestCancel(false) },
                    )
                    EditorTopButton(
                        text = if (draft.saving) {
                            stringResource(R.string.album_editor_saving)
                        } else {
                            stringResource(R.string.album_info_done)
                        },
                        palette = palette,
                        hazeState = hazeState,
                        // Pronto acende com qualquer edição (não só estilo):
                        // ele salva o rascunho inteiro.
                        emphasised = draft.dirty || draft.saving,
                        enabled = controlsEnabled,
                        dimmed = false,
                        onClick = requestDone,
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    // A tela inteira do celular, encolhida por igual nos dois
                    // eixos — é o cartão redondo da referência. A escala é a
                    // menor entre a que cabe na largura e a que cabe na
                    // altura que sobrou entre o topo e os seletores, então o
                    // cartão nunca estoura nem sobra borda preta de um lado só.
                    BoxWithConstraints(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val configuration = LocalConfiguration.current
                        val screenWidth = configuration.screenWidthDp.dp
                        val screenHeight = configuration.screenHeightDp.dp
                        val previewScale = minOf(
                            maxWidth * 0.90f / screenWidth,
                            maxHeight * 0.98f / screenHeight,
                        )
                        // Campo aberto: o cartão cresce até caber inteiro na
                        // área livre, mas sempre com respiro lateral e
                        // vertical — nunca encosta nas bordas, então o canto
                        // arredondado sempre existe (nada de retângulo de
                        // canto quadrado ao editar). Fechar o campo encolhe
                        // de volta ao preview pelo mesmo caminho: é o mesmo
                        // objeto, sem trocar de tela nem de barra.
                        // Só a largura manda no zoom: a altura livre muda
                        // com o teclado e com os seletores recolhendo, e
                        // incluí-la fazia o cartão encolher de novo depois
                        // de crescer. O pé do cartão fica atrás do teclado,
                        // como numa sheet do iOS; o campo fica no topo.
                        val zoomScale = (maxWidth - 28.dp) / screenWidth
                        // A escala é animada por mola até o alvo, não uma
                        // função direta da altura livre: a altura muda
                        // durante o movimento (teclado subindo, seletores
                        // recolhendo) e, como função direta, cada mudança
                        // entrava de uma vez no tamanho do cartão — o
                        // salto que se via ao abrir/fechar campo. Com a
                        // mola, o alvo muda e o cartão persegue suave,
                        // interruptível e reversível no meio do caminho.
                        val scale by animateFloatAsState(
                            targetValue = if (zoomed && shown) {
                                zoomScale
                            } else {
                                previewScale
                            },
                            animationSpec = if (reduceMotion) {
                                tween(0)
                            } else {
                                spring(dampingRatio = 0.92f, stiffness = 300f)
                            },
                            label = "editorCardScale",
                        )
                        // O cartão nasce no tamanho da página em tela cheia
                        // (o inverso da escala alvo, com teto para não
                        // estourar) e encolhe até ela; o canto acompanha,
                        // nascendo reto como a tela e fechando nos 40dp. No
                        // zoom do campo o canto relaxa de 40 para 30dp —
                        // concêntrico com a margem que sobra — mas nunca
                        // chega a zero: o cartão continua um cartão.
                        val startMultiplier =
                            maxOf(1f, minOf(1f / previewScale, 1.5f))
                        val multiplier = 1f + (startMultiplier - 1f) * (1f - cardProgress)
                        val corner = ((40f - 10f * zoomProgress) * cardProgress)
                            .coerceIn(0f, 44f).dp
                        // Âncora: no preview o cartão é centrado; no zoom o
                        // topo fica fixo logo abaixo de Cancelar/Pronto. O
                        // deslocamento interpola com o próprio zoom, então
                        // o teclado não recentra nem empurra o cartão.
                        val cardTop = ((maxHeight - screenHeight * scale) / 2f)
                            .coerceAtLeast(0.dp) * (1f - zoomProgress) +
                            8.dp * zoomProgress
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = cardTop)
                                .size(screenWidth * scale, screenHeight * scale)
                                .graphicsLayer {
                                    scaleX = multiplier
                                    scaleY = multiplier
                                }
                                .clip(RoundedCornerShape(corner)),
                        ) {
                            // A página é medida no tamanho real da tela e
                            // posicionada escalada em (0,0) dentro do cartão,
                            // com o layout reportando exatamente o tamanho
                            // do cartão. A versão anterior (filho
                            // requiredWidth/Height maior que o pai +
                            // graphicsLayer) dependia de como o Box
                            // posiciona um filho maior que ele e de as
                            // constraints do pai não coagirem o tamanho do
                            // cartão: no aparelho o conteúdo saiu deslocado
                            // e cortado à esquerda, com o lado direito reto.
                            // Aqui a geometria é fechada por construção:
                            // cartão = tela * escala, página visual =
                            // tela * escala, origem no canto do cartão.
                            Layout(
                                modifier = Modifier.fillMaxSize(),
                                content = { pageContent() },
                            ) { measurables, constraints ->
                                val page = measurables.first().measure(
                                    Constraints.fixed(
                                        screenWidth.roundToPx(),
                                        screenHeight.roundToPx(),
                                    ),
                                )
                                layout(constraints.maxWidth, constraints.maxHeight) {
                                    page.placeWithLayer(0, 0) {
                                        scaleX = scale
                                        scaleY = scale
                                        transformOrigin = TransformOrigin(0f, 0f)
                                    }
                                }
                            }
                        }
                    }
                }
            // Campo aberto: seletores e abas recolhem (o cartão ganha a
            // altura e o teclado o resto); fechar o campo traz de volta.
            AnimatedVisibility(
                visible = !zoomed,
                enter = fadeIn(tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING)) +
                    expandVertically(
                        animationSpec = if (reduceMotion) {
                            tween(0)
                        } else {
                            spring(dampingRatio = 0.92f, stiffness = 300f)
                        },
                        expandFrom = Alignment.Bottom,
                        // clip: sem ele os seletores/abas desenham fora
                        // dos limites durante a animação e sobrepõem o
                        // cartão (fileira de abas duplicada no vídeo).
                        clip = true,
                    ),
                exit = fadeOut(tween(if (reduceMotion) 0 else 140, easing = INFO_SWAP_EASING)) +
                    shrinkVertically(
                        animationSpec = if (reduceMotion) {
                            tween(0)
                        } else {
                            spring(dampingRatio = 0.92f, stiffness = 300f)
                        },
                        shrinkTowards = Alignment.Bottom,
                        clip = true,
                    ),
            ) {
            CompositionLocalProvider(
                LocalEditorChrome provides EditorChrome(
                    container = pageBar.container,
                    ink = pageBar.title,
                    secondaryInk = pageBar.secondary,
                    edge = pageBar.edge,
                    backdropInk = editorInk,
                ),
            ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp),
            ) {
                // A troca de aba: os círculos cruzam em fade deslizando um
                // pouco na direção da aba nova, na curva da casa.
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val direction =
                            if (targetState.ordinal > initialState.ordinal) 1 else -1
                        val enterMs = if (reduceMotion) 0 else 180
                        val exitMs = if (reduceMotion) 0 else 140
                        (
                            fadeIn(tween(enterMs, easing = INFO_SWAP_EASING)) +
                                slideInHorizontally(
                                    tween(enterMs, easing = INFO_SWAP_EASING),
                                ) { direction * tabSlidePx }
                            ) togetherWith (
                            fadeOut(tween(exitMs, easing = INFO_SWAP_EASING)) +
                                slideOutHorizontally(
                                    tween(exitMs, easing = INFO_SWAP_EASING),
                                ) { -direction * tabSlidePx }
                            )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .editorEnter(shown, delayMs = 30, reduceMotion = reduceMotion),
                    label = "editorTabCircles",
                ) { currentTab ->
                    Row(
                        Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (currentTab) {
                            AlbumEditorTab.ARTWORK -> {
                                EditorCircle(
                                    stringResource(R.string.album_editor_photo),
                                    selected = false,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = onCoverMenu,
                                ) {
                                    Text(
                                        stringResource(R.string.album_editor_photo),
                                        color = pageBar.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.album_editor_portrait),
                                    selected = draft.coverPortrait,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = { draft.coverPortrait = !draft.coverPortrait },
                                ) {
                                    Text(
                                        if (draft.coverPortrait) "3:4" else "1:1",
                                        color = pageBar.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.metadata_restore),
                                    selected = false,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = {
                                        // Só o que foi escolhido nesta sessão: a capa salva
                                        // (savedCover/savedVideo) tem setter privado de propósito.
                                        draft.picked = null
                                        draft.pickedVideo = null
                                    },
                                ) {
                                    Icon(
                                        SfIcons.Cached,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            AlbumEditorTab.TITLE -> {
                                EditorCircle(
                                    stringResource(R.string.album_editor_text),
                                    selected = false,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = onFocusTitle,
                                ) {
                                    Text("Aa", color = pageBar.title, fontSize = 20.sp)
                                }
                                EditorCircle(
                                    stringResource(R.string.metadata_artist),
                                    selected = false,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = onFocusArtist,
                                ) {
                                    Text("Aa", color = pageBar.title, fontSize = 20.sp)
                                }
                                EditorCircle(
                                    stringResource(R.string.album_info_year),
                                    selected = false,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = onFocusYear,
                                ) {
                                    Text(
                                        stringResource(R.string.album_info_year),
                                        color = pageBar.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.metadata_explicit),
                                    selected = draft.explicit,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = { draft.explicit = !draft.explicit },
                                ) {
                                    Text(
                                        "E",
                                        color = pageBar.title,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                // Descrição e tipo: antes só existiam na
                                // página espelhada; agora abrem aqui dentro.
                                EditorCircle(
                                    stringResource(R.string.album_info_description),
                                    selected = false,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = onFocusDescription,
                                ) {
                                    Text(
                                        "¶",
                                        color = pageBar.title,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                var typeCircleBounds by remember {
                                    mutableStateOf(Rect.Zero)
                                }
                                EditorCircle(
                                    stringResource(R.string.album_info_type),
                                    selected = typeMenuOpen,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = { onTypeCircle(typeCircleBounds) },
                                    onPositioned = { typeCircleBounds = it },
                                ) {
                                    Text(
                                        releaseTypeLabel(draft.type)
                                            ?: stringResource(R.string.release_type_album),
                                        color = pageBar.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                            AlbumEditorTab.COLORS -> {
                                EditorCircle(
                                    stringResource(R.string.album_editor_automatic),
                                    selected = draft.backgroundColor == null,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = { draft.backgroundColor = null },
                                ) {
                                    Icon(
                                        SfIcons.AutoAwesome,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                INFO_PRESET_COLORS.forEach { preset ->
                                    val argb = preset.toArgb()
                                    EditorCircle(
                                        label = "#%06X".format(argb and 0xFFFFFF),
                                        selected = draft.backgroundColor == argb,
                                        enabled = controlsEnabled,
                                        dimmed = draft.saving,
                                        onClick = { draft.backgroundColor = argb },
                                        circleColor = preset,
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.album_editor_eyedropper),
                                    selected = eyedropperActive,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = { onEyedropper(!eyedropperActive) },
                                ) {
                                    Icon(
                                        SfIcons.BlurOn,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                EditorCircle(
                                    "Hex",
                                    selected = hexOpen,
                                    enabled = controlsEnabled,
                                    dimmed = draft.saving,
                                    onClick = { hexOpen = !hexOpen },
                                ) {
                                    Text(
                                        "#",
                                        color = pageBar.title,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            AlbumEditorTab.FONTS -> {
                                val fontOptions = listOf<Pair<String?, String>>(
                                    null to stringResource(R.string.font_default),
                                ) + INFO_TITLE_FONTS.map { it.key to stringResource(it.labelRes) }
                                fontOptions.forEach { (key, label) ->
                                    val family = INFO_TITLE_FONTS
                                        .firstOrNull { it.key == key }?.family
                                    EditorCircle(
                                        label = label,
                                        selected = draft.fontFamily == key,
                                        dot = draft.fontFamily == key,
                                        enabled = controlsEnabled,
                                        dimmed = draft.saving,
                                        onClick = { draft.fontFamily = key },
                                    ) {
                                        Text(
                                            "Aa",
                                            color = pageBar.title,
                                            fontSize = 20.sp,
                                            fontFamily = family ?: MaterialTheme.typography.bodyLarge.fontFamily,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = tab == AlbumEditorTab.COLORS && hexOpen,
                    enter = fadeIn(tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING)) +
                        expandVertically(
                            animationSpec = if (reduceMotion) {
                                tween(0)
                            } else {
                                spring(dampingRatio = 0.92f, stiffness = 300f)
                            },
                            expandFrom = Alignment.Top,
                            clip = false,
                        ),
                    exit = fadeOut(tween(if (reduceMotion) 0 else 140, easing = INFO_SWAP_EASING)) +
                        shrinkVertically(
                            animationSpec = if (reduceMotion) {
                                tween(0)
                            } else {
                                spring(dampingRatio = 0.92f, stiffness = 300f)
                            },
                            shrinkTowards = Alignment.Top,
                            clip = false,
                        ),
                ) {
                    BasicTextField(
                        value = hexDraft,
                        onValueChange = { next ->
                            val clean = next.uppercase()
                                .filter { it in "0123456789ABCDEF" }
                                .take(6)
                            hexDraft = clean
                            if (clean.length == 6) {
                                clean.toIntOrNull(16)?.let {
                                    draft.backgroundColor = 0xFF000000.toInt() or it
                                }
                            }
                        },
                        enabled = controlsEnabled,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = pageBar.title,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        cursorBrush = SolidColor(pageBar.title),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done,
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(hexFocus)
                            .alpha(if (draft.saving) INERT_ALPHA else 1f)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(pageBar.container)
                            .border(1.dp, pageBar.edge, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .editorEnter(shown, delayMs = 60, reduceMotion = reduceMotion)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AlbumEditorTab.values().forEach { t ->
                        EditorTabPill(
                            label = stringResource(t.labelRes),
                            selected = t == tab,
                            enabled = controlsEnabled,
                            dimmed = draft.saving,
                            onClick = { onTab(t) },
                        )
                    }
                }
            }
            }
            }
            }

            // O mesmo alerta de descartar da página, por cima do editor:
            // confirmar sai (com a saída animada), negar volta ao editor.
            AnimatedVisibility(
                visible = askDiscard,
                enter = fadeIn(tween(if (reduceMotion) 0 else 180)),
                exit = fadeOut(tween(if (reduceMotion) 0 else 160)),
            ) {
                DiscardEditsAlert(
                    palette = palette,
                    hazeState = hazeState,
                    onDiscard = {
                        askDiscard = false
                        startExit(EditorExit.CANCEL)
                    },
                    onKeep = { askDiscard = false },
                )
            }

            // Menu da capa e menu do tipo DENTRO do editor: o Dialog é uma
            // janela própria, folha desenhada no host ficaria atrás dele.
            AnimatedVisibility(
                visible = coverMenuOpen,
                enter = fadeIn(tween(if (reduceMotion) 0 else 180)),
                exit = fadeOut(tween(if (reduceMotion) 0 else 160)),
            ) {
                CoverActionsSheet(
                    palette = palette,
                    hasCover = draft.picked != null || draft.savedCover != null,
                    hasVideo = draft.pickedVideo != null || draft.savedVideo != null,
                    onPickPhoto = {
                        onCoverMenuDismiss()
                        onPickCoverPhoto()
                    },
                    onPickVideo = {
                        onCoverMenuDismiss()
                        onPickCoverVideo()
                    },
                    onRemoveVideo = {
                        onCoverMenuDismiss()
                        draft.removeAnimatedCover()
                    },
                    onUseDefault = {
                        onCoverMenuDismiss()
                        draft.useDefaultCover()
                    },
                    onDismiss = onCoverMenuDismiss,
                )
            }
            InfoTypeMenu(
                open = typeMenuOpen,
                anchor = typeMenuAnchor,
                current = draft.type,
                palette = palette,
                onDismiss = onTypeMenuDismiss,
                onPick = onTypePick,
                hazeState = hazeState,
            )
        }
    }
}

/**
 * Cancelar/Pronto do topo do editor: pílulas com o MESMO material dos
 * círculos do topo da página do álbum (voltar/check) — cor derivada do fundo
 * da página, desfoque por padrão e vidro líquido quando o efeito está
 * ligado, na régua por versão do Android do [ArtworkTopBarSurface]
 * (Solid no 11 e abaixo, BlurTint/LiquidGlass no 12+). Só a forma muda:
 * pílula com texto em vez de círculo com glifo. Sobre o preto do zoom out o
 * tom continua sendo o da página (container da paleta), não cinza novo.
 */
@Composable
private fun EditorTopButton(
    text: String,
    palette: ArtworkPalette,
    hazeState: HazeState?,
    emphasised: Boolean,
    enabled: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
) {
    val pageBar = rememberPageBarColors(palette = palette, active = true)
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val useLiquidGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val ink = when {
        useLiquidGlass && !reduceDynamicBlur -> glassContentColor()
        emphasised -> pageBar.title
        else -> pageBar.secondary
    }
    val shape = RoundedCornerShape(999.dp)
    Box(
        Modifier
            .alpha(if (dimmed) INERT_ALPHA else 1f)
            .editorPress(enabled = enabled, haptic = Haptic.Tap, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ArtworkTopBarSurface(
            color = palette.background,
            progress = { 1f },
            hazeState = hazeState,
            modifier = Modifier.matchParentSize(),
            shape = shape,
            solidColor = pageBar.container,
            edgeColor = pageBar.edge,
            edgeWidth = pageBar.edgeWidth,
        )
        Text(
            text,
            color = ink,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
        )
    }
}

/** O material dos controles do editor: o contêiner/tinta da página, um só. */
private data class EditorChrome(
    val container: Color,
    val ink: Color,
    val secondaryInk: Color,
    val edge: Color,
    val backdropInk: Color,
)

private val LocalEditorChrome = staticCompositionLocalOf {
    EditorChrome(Color(0xFF1C1C1E), Color.White, Color(0xFF9A9AA0), EDITOR_HAIRLINE, Color.White)
}

/** Um seletor circular do editor, com o rótulo embaixo e o ponto quando marcado. */
@Composable
private fun EditorCircle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    circleColor: Color? = null,
    dot: Boolean = false,
    enabled: Boolean = true,
    dimmed: Boolean = false,
    onPositioned: ((Rect) -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val chrome = LocalEditorChrome.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) chrome.ink else chrome.edge,
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleBorder",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            chrome.backdropInk
        } else {
            chrome.backdropInk.copy(alpha = 0.62f)
        },
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleLabel",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleWidth",
    )
    Column(
        modifier = Modifier
            .alpha(if (dimmed) INERT_ALPHA else 1f)
            .then(
                if (onPositioned != null) {
                    Modifier.onGloballyPositioned {
                        onPositioned(it.boundsInWindow())
                    }
                } else {
                    Modifier
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.editorPress(enabled = enabled, haptic = Haptic.Select, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    // Sem cor própria (presets têm a deles), o círculo é o
                    // contêiner da página, como Cancelar/Pronto.
                    .background(circleColor ?: chrome.container)
                    .border(
                        width = borderWidth,
                        color = borderColor,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
            if (dot) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(chrome.ink),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = labelColor,
            maxLines = 1,
        )
    }
}

/**
 * Uma aba da barrinha de baixo: cápsula fina no contêiner da página, texto
 * centrado. A seleção é o preenchimento mais forte + tinta cheia — sem a
 * bolinha de antes, cujo espaço reservado descentrava o texto de todas.
 */
@Composable
private fun EditorTabPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val chrome = LocalEditorChrome.current
    val container by animateColorAsState(
        targetValue = if (selected) {
            lerp(chrome.container, chrome.ink, 0.18f)
        } else {
            chrome.container.copy(alpha = 0.68f)
        },
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 160,
            easing = INFO_SWAP_EASING,
        ),
        label = "editorTabContainer",
    )
    val ink by animateColorAsState(
        targetValue = if (selected) chrome.ink else chrome.secondaryInk,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 160,
            easing = INFO_SWAP_EASING,
        ),
        label = "editorTabInk",
    )
    Box(
        Modifier
            .alpha(if (dimmed) INERT_ALPHA else 1f)
            .editorPress(enabled = enabled, haptic = Haptic.Select, onClick = onClick)
            .clip(RoundedCornerShape(999.dp))
            .background(container)
            .border(1.dp, chrome.edge, RoundedCornerShape(999.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = ink,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
    }
}

/** #163 (item 13): texto do ano e campo no mesmo slot, cruzando em 180ms. */
@Composable
private fun InfoYearSlot(
    editing: Boolean,
    year: String,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    onYear: () -> Unit,
    onDone: () -> Unit,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    AnimatedContent(
        targetState = editing,
        transitionSpec = {
            val enter = if (reduceMotion) 0 else 180
            val exit = if (reduceMotion) 0 else 160
            (fadeIn(tween(enter, easing = INFO_SWAP_EASING)) togetherWith
                fadeOut(tween(exit, easing = INFO_SWAP_EASING)))
                .using(
                    SizeTransform(clip = false) { _, _ ->
                        if (reduceMotion) {
                            tween(0)
                        } else {
                            spring(dampingRatio = 0.92f, stiffness = 300f)
                        }
                    },
                )
        },
        contentAlignment = Alignment.CenterStart,
        label = "infoYearSlot",
    ) { isEditing ->
        if (isEditing) {
            InfoYearField(draft = draft, palette = palette, onDone = onDone)
        } else {
            // Sem ano, o marcador: o campo fica visível e tocável.
            AnimatedMetaLabel(
                text = year.ifEmpty { "0000" },
                color = palette.onBackground,
                onTap = onYear,
                restingMarkColor = palette.onBackground,
            )
        }
    }
}

/**
 * Um pedaço da linha que muda de texto sem pular: a caixa anima a largura na
 * mola do app (damping 0,85, stiffness 380 ≈ 0,32 s de resposta) e o texto que
 * troca faz crossfade curto no mesmo lugar (200 ms, a curva do #73). No fim, a
 * medida é exatamente a do texto sozinho no estilo da linha.
 */
@Composable
private fun AnimatedMetaLabel(
    text: String,
    color: Color,
    onTapAt: ((Rect) -> Unit)? = null,
    onTap: (() -> Unit)? = null,
    /** #163 (item 11): a marquinha discreta de campo que se toca, em repouso. */
    restingMarkColor: Color? = null,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val style = albumMetaLineStyle().copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    fun widthDpOf(value: String): Float = with(density) {
        measurer.measure(
            text = value,
            style = style,
            maxLines = 1,
            softWrap = false,
        ).size.width.toDp().value
    }
    var shown by remember { mutableStateOf(text) }
    var outgoing by remember { mutableStateOf<String?>(null) }
    val alpha = remember { Animatable(1f) }
    val width = remember { Animatable(widthDpOf(text)) }
    val slotBounds = remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(text, reduceMotion) {
        if (text != shown) {
            if (reduceMotion) {
                shown = text
                outgoing = null
                alpha.snapTo(1f)
                width.snapTo(widthDpOf(text))
            } else {
                outgoing = shown
                shown = text
                alpha.snapTo(0f)
                val fade = launch {
                    alpha.animateTo(1f, tween(INFO_SWAP_MS, easing = INFO_SWAP_EASING))
                }
                val reflow = launch {
                    width.animateTo(
                        widthDpOf(text),
                        spring(dampingRatio = 0.92f, stiffness = 300f),
                    )
                }
                fade.join()
                reflow.join()
                outgoing = null
            }
        }
    }
    Box(
        modifier = Modifier
            .width(width.value.dp)
            .clipToBounds()
            .then(
                if (restingMarkColor != null) {
                    Modifier.drawBehind {
                        val stroke = 1.dp.toPx()
                        val y = size.height - stroke / 2f
                        drawLine(
                            color = restingMarkColor.copy(alpha = 0.22f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = stroke,
                        )
                    }
                } else {
                    Modifier
                },
            )
            .onGloballyPositioned { slotBounds.value = it.boundsInWindow() }
            .then(
                if (onTapAt != null || onTap != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (onTapAt != null) onTapAt(slotBounds.value) else onTap?.invoke()
                        },
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        outgoing?.let { old ->
            Text(
                text = old,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer { this.alpha = 1f - alpha.value },
            )
        }
        Text(
            text = shown,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer {
                this.alpha = if (outgoing != null) alpha.value else 1f
            },
        )
    }
}

// O MENU DO TIPO ----------------------------------------------------------------

/** Piso de largura do painel: só o bastante para "Compilação" com o check. */
private val TYPE_MENU_MIN_WIDTH = 148.dp
/** Folga entre o campo tocado e o painel: a do menu da capa. */
private val TYPE_MENU_GAP = 10.dp
/** Margem do painel às bordas da tela: a do menu da capa. */
private val TYPE_MENU_MARGIN = 12.dp

/**
 * O tipo de mídia aberto no menu pequeno da capa (HeldContextMenu): mesmo fio
 * de 1dp, mesma cor do fundo da página, mesmo canto, mesma abertura em mola,
 * ancorado logo abaixo do campo tocado sem empurrar a página.
 * #138: com [hazeState] e [glassTint] o painel vira o mesmo vidro dos menus
 * da página do álbum no BlurTint e no LiquidGlass; no Solid fica como era.
 * É internal porque o MainActivity o desenha fora do conteúdo da página.
 */
@Composable
internal fun InfoTypeMenu(
    open: Boolean,
    anchor: Rect?,
    current: String,
    palette: ArtworkPalette,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    hazeState: HazeState? = null,
    glassTint: Color? = null,
) {
    var lastAnchor by remember { mutableStateOf<Rect?>(null) }
    if (open && anchor != null) {
        SideEffect { lastAnchor = anchor }
    }
    val shownAnchor = if (open) anchor else lastAnchor
    if (!open && lastAnchor == null) return
    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) {
            progress.animateTo(
                1f,
                if (reduceMotion) {
                    tween(durationMillis = 140, easing = LinearEasing)
                } else {
                    spring(dampingRatio = 0.72f, stiffness = 420f)
                },
            )
        } else {
            progress.animateTo(
                0f,
                tween(
                    durationMillis = if (reduceMotion) 110 else 230,
                    easing = FastOutSlowInEasing,
                ),
            )
            lastAnchor = null
        }
    }
    BackHandler(enabled = open, onBack = onDismiss)
    val colors = remember(palette.background) { albumIosMenuColors(palette.background) }
    val insets = WindowInsets.safeDrawing
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }
    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInWindow() }
            .then(if (open) Modifier else Modifier.pointerInput(Unit) { swallowAllTaps() }),
        content = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = open,
                        onClick = onDismiss,
                    ),
            )
            Box(
                Modifier
                    .pointerInput(Unit) {}
                    .iosMenuPanel(colors = colors, hazeState = hazeState, glassTint = glassTint)
                    .padding(vertical = 6.dp),
            ) {
                CompositionLocalProvider(LocalIosMenuColors provides colors) {
                    Column {
                        ReleaseTypes.all.forEach { option ->
                            InfoTypeRow(
                                label = releaseTypeLabel(option) ?: option,
                                selected = option == current,
                                colors = colors,
                                onClick = { onPick(option) },
                            )
                        }
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = TYPE_MENU_MARGIN.roundToPx()
        val gap = TYPE_MENU_GAP.roundToPx()
        val top = insets.getTop(this) + 8.dp.roundToPx()
        val bottom = height - insets.getBottom(this) - 8.dp.roundToPx()
        val scrim = measurables[0].measure(Constraints.fixed(width, height))
        val menuCap = (width - margin * 2)
            .coerceAtMost(IosMenuWidth.roundToPx())
            .coerceAtLeast(0)
        val panelWidth = measurables[1]
            .maxIntrinsicWidth(Int.MAX_VALUE)
            .coerceAtLeast(TYPE_MENU_MIN_WIDTH.roundToPx().coerceAtMost(menuCap))
            .coerceAtMost(menuCap)
        val panel = measurables[1].measure(
            Constraints(
                minWidth = panelWidth,
                maxWidth = panelWidth,
                maxHeight = (bottom - top).coerceAtLeast(0),
            ),
        )
        val field = (shownAnchor ?: Rect.Zero).translate(-overlayOffset)
        val panelX = field.left.roundToInt()
            .coerceIn(margin, (width - margin - panel.width).coerceAtLeast(margin))
        val below = field.bottom.roundToInt() + gap
        val above = field.top.roundToInt() - gap - panel.height
        val hangsDown = below + panel.height <= bottom || above < top
        val panelY = if (hangsDown) {
            below.coerceIn(top, (bottom - panel.height).coerceAtLeast(top))
        } else {
            above.coerceAtLeast(top)
        }
        val origin = TransformOrigin(
            pivotFractionX = if (panel.width > 0) {
                ((field.left - panelX) / panel.width).coerceIn(0f, 1f)
            } else {
                0f
            },
            pivotFractionY = if (hangsDown) 0f else 1f,
        )
        layout(width, height) {
            scrim.place(0, 0)
            panel.placeWithLayer(panelX, panelY) {
                val p = progress.value
                alpha = ((p - 0.1f) / 0.9f).coerceIn(0f, 1f)
                if (!reduceMotion) {
                    transformOrigin = origin
                    val scale = 0.55f + 0.45f * p
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
    }
}

private suspend fun PointerInputScope.swallowAllTaps() {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

/** A linha do menu do tipo: nome à esquerda, check numa coluna fixa à direita. */
@Composable
private fun InfoTypeRow(
    label: String,
    selected: Boolean,
    colors: IosMenuColors,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .heightIn(min = 36.dp)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = colors.label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.3).sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.width(26.dp), contentAlignment = Alignment.CenterEnd) {
            if (selected) {
                Icon(
                    imageVector = SfIcons.Check,
                    contentDescription = null,
                    tint = colors.label,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

// OS CAMPOS NO LUGAR ------------------------------------------------------------

/** A seleção e as alças do texto, na cor da página em vez da do tema. */
@Composable
private fun InfoFieldTheme(palette: ArtworkPalette, content: @Composable () -> Unit) {
    val selection = remember(palette.onBackground) {
        TextSelectionColors(
            handleColor = palette.onBackground,
            backgroundColor = palette.onBackground.copy(alpha = INFO_FIELD_SELECTION_ALPHA),
        )
    }
    CompositionLocalProvider(LocalTextSelectionColors provides selection) { content() }
}

/**
 * #155: o título escrito no próprio título.
 *
 * A tipografia é a que o cabeçalho mediu para este nome (o mesmo tamanho, a
 * mesma quebra, a mesma cor), então o texto não anda um dp ao virar campo. Sem
 * caixa, sem fundo, sem borda: a marca de que ele está aberto é o cursor na cor
 * da página e o fio de 1dp dessa cor embaixo, que acende em 160 ms. Se o fio
 * incomodar, é só zerar INFO_FIELD_LINE.
 */
@Composable
private fun InfoTitleField(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    style: TextStyle,
    color: Color,
    openTap: Offset?,
    focus: FocusRequester,
    bring: BringIntoViewRequester,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // #167: o cursor nasce no fim e vai para o caractere tocado assim que o
    // primeiro layout diz onde cada letra caiu (o título fechado e o campo são
    // o mesmo lugar e a mesma medida, então o toque de lá vale aqui).
    var value by remember {
        mutableStateOf(
            TextFieldValue(
                text = draft.title,
                selection = TextRange(draft.title.length),
            ),
        )
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(layout, coords) {
        if (placed) return@LaunchedEffect
        val lr = layout ?: return@LaunchedEffect
        val c = coords ?: return@LaunchedEffect
        placed = true
        val tapped = openTap?.let { tap ->
            val local = c.windowToLocal(tap)
            if (local.x in 0f..c.size.width.toFloat() &&
                local.y in 0f..lr.size.height.toFloat()
            ) {
                lr.getOffsetForPosition(local).coerceIn(0, value.text.length)
            } else {
                null
            }
        }
        value = value.copy(selection = TextRange(tapped ?: value.text.length))
    }
    LaunchedEffect(draft.title) {
        if (draft.title != value.text) {
            value = TextFieldValue(draft.title, TextRange(draft.title.length))
        }
    }
    val line = remember { Animatable(0f) }
    LaunchedEffect(Unit, reduceMotion) {
        line.animateTo(
            1f,
            tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING),
        )
    }
    LaunchedEffect(Unit) {
        // Foco junto com o zoom: teclado e cartão sobem como um sistema só.
        // O título fica no topo: nada de bringIntoView brigando com a escala.
        focus.requestFocus()
    }
    val customFontFamily = remember(draft.fontFamily) {
        draft.fontFamily?.let { key -> INFO_TITLE_FONTS.firstOrNull { it.key == key }?.family }
    }
    InfoFieldTheme(palette) {
        BasicTextField(
            value = value,
            onValueChange = { next ->
                value = next
                draft.title = next.text
            },
            textStyle = style.copy(
                color = color,
                fontFamily = customFontFamily ?: style.fontFamily,
            ),
            cursorBrush = SolidColor(palette.onBackground),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            onTextLayout = { layout = it },
            modifier = modifier
                .focusRequester(focus)
                .bringIntoViewRequester(bring)
                .onGloballyPositioned { coords = it }
                .onFocusChanged { state ->
                    // A regra de hoje: em branco, o título volta ao original.
                    if (!state.isFocused && draft.title.isBlank()) {
                        draft.title = draft.originalTitle
                    }
                }
                .drawBehind {
                    val stroke = INFO_FIELD_LINE.toPx()
                    val veil = line.value * INFO_FIELD_LINE_ALPHA
                    if (stroke > 0f && veil > 0.001f) {
                        val y = size.height - stroke / 2f
                        drawLine(
                            color = palette.onBackground.copy(alpha = veil),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = stroke,
                        )
                    }
                },
        )
    }
}

/**
 * #184: o convite "Adicionar descrição" no mesmo quadro do campo aberto — o
 * mesmo vão de 8dp, as mesmas duas divisórias e a mesma linha de 44dp — para o
 * toque trocar só a frase pelo campo, no mesmo lugar. O texto é o de sempre
 * (bodyLarge SemiBold na cor do texto da página, como o #170 pediu); o toque
 * usa o infoField da página (alfa 0.60, sem ripple), como o título, o artista
 * e o ano.
 */
@Composable
private fun InfoDescriptionInvite(
    palette: ArtworkPalette,
    onClick: () -> Unit,
) {
    InfoFieldTheme(palette) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = INFO_DESCRIPTION_ROW_MIN)
                .infoField(onClick = onClick)
                .padding(horizontal = ABOUT_GUTTER),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = stringResource(R.string.album_info_add_description),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.onBackground,
            )
        }
    }
}

/**
 * #155: a descrição escrita dentro do bloco dela.
 *
 * As mesmas duas divisórias, a mesma margem e a mesma tipografia que o bloco
 * desenha nesta página; a altura acompanha o texto e quem rola é a página. A
 * caixa tem o mínimo da linha "Adicionar descrição" (44dp), então abrir a
 * descrição vazia não move nada. Aberta, mostra o texto inteiro do rascunho; o
 * MAIS/MENOS é coisa do estado fechado, como na folha.
 *
 * #184: o bloco começa com o mesmo vão de 8dp do AlbumDescriptionBlock
 * (actionsGap); antes a divisória de cima subia 8dp e encostava no botão de
 * play ao abrir o campo. E, aberto do convite (descrição vazia), o texto nasce
 * na altura em que o "Adicionar descrição" estava (o centro da linha de 44dp);
 * aberto de uma descrição que já existe, fica nos 8dp de sempre, como o texto
 * fechado.
 */
@Composable
private fun InfoDescriptionField(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    focus: FocusRequester,
    bring: BringIntoViewRequester,
) {
    // A mesma tipografia do bloco fechado (15,5 SemiBold/21 no tom da página):
    // abrir não troca peso, tamanho nem cor — só o MAIS some e o cursor entra.
    val fromInviteStyle = draft.description.isEmpty()
    val style = if (fromInviteStyle) {
        MaterialTheme.typography.bodyLarge.copy(
            fontWeight = FontWeight.SemiBold,
            color = palette.onBackground,
        )
    } else {
        MaterialTheme.typography.bodyLarge.copy(
            fontSize = 15.5.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onBackgroundTint,
        )
    }
    // #184: só o campo aberto do convite alinha pelo centro do convite.
    // #284: numa descrição que já existe, o texto fechado começa no vão de 4dp
    // sem respiro extra (como a página), então o campo abre com 0dp também.
    val fromInvite = remember { draft.description.isEmpty() }
    val density = LocalDensity.current
    val topPad = if (fromInvite) {
        val line = with(density) { style.lineHeight.toDp() }
        val half = (INFO_DESCRIPTION_ROW_MIN - line) / 2f
        if (half > 0.dp) half else 0.dp
    } else {
        0.dp
    }
    // #167: abre com o cursor no fim; o bloco fechado tem outra altura, então o
    // toque de onde ela abriu não serve de régua para o texto.
    var value by remember {
        mutableStateOf(
            TextFieldValue(
                text = draft.description,
                selection = TextRange(draft.description.length),
            ),
        )
    }
    LaunchedEffect(draft.description) {
        if (draft.description != value.text) {
            value = TextFieldValue(
                draft.description,
                TextRange(draft.description.length),
            )
        }
    }
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        // Foco, zoom e teclado sobem juntos, como um sistema só; o
        // bringIntoView entra no mesmo movimento, sem um segundo salto
        // tardio quando o teclado já assentou.
        focus.requestFocus()
        bring.bringIntoView()
    }
    InfoFieldTheme(palette) {
        BasicTextField(
            value = value,
            onValueChange = { next ->
                value = next
                draft.description = next.text
            },
            textStyle = style,
            cursorBrush = SolidColor(palette.onBackground),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = INFO_DESCRIPTION_ROW_MIN)
                .padding(horizontal = ABOUT_GUTTER)
                .padding(top = topPad, bottom = 8.dp)
                .focusRequester(focus)
                .bringIntoViewRequester(bring),
            decorationBox = { inner ->
                if (draft.description.isEmpty()) {
                    Text(
                        text = stringResource(R.string.album_info_add_description),
                        style = style,
                        color = palette.onBackground.copy(alpha = 0.60f),
                    )
                }
                inner()
            },
        )
    }
}

// O ALERTA DE DESCARTAR ---------------------------------------------------------

/**
 * "Tem certeza que quer descartar a edição?" — o alerta do app, não o do Android.
 * Fica no MainActivity, no Box de sobreposição, para o véu cobrir a tela toda.
 */
@Composable
fun DiscardEditsAlert(
    palette: ArtworkPalette,
    hazeState: HazeState?,
    onDiscard: () -> Unit,
    onKeep: () -> Unit,
) {
    val cardScale = remember { Animatable(0.92f) }
    LaunchedEffect(Unit) {
        cardScale.animateTo(1f, spring(dampingRatio = 0.92f, stiffness = 300f))
    }
    val colors = rememberPageBarColors(palette = palette, active = true)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SCRIM_COLOR)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onKeep,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // #172: mesmo canto, fio e material do alerta do editor de faixa.
        // "Descartar" no vermelho fixo; "Cancelar", o botão de destaque,
        // na cor de destaque da página.
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                primary = colors.title,
                error = alertDestructiveRed(),
                onSurface = colors.title,
            ),
        ) {
            Column(
                modifier = Modifier
                    .width(ALERT_WIDTH)
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                    }
                    .albumAlertPanel(ALERT_DISCARD_SHAPE, colors, hazeState)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.album_info_discard),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.W600,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 19.dp),
                )
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.album_info_discard_action),
                    emphasised = false,
                    destructive = true,
                    onClick = onDiscard,
                )
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.cancel),
                    emphasised = true,
                    onClick = onKeep,
                )
            }
        }
    }
}

// O CAMPO NO TOQUE ---------------------------------------------------------------

/**
 * O campo no toque: sem ripple, e caindo para 0.60 enquanto o dedo está nele.
 * É a única resposta de toque da página de informações, e é `internal` porque
 * o cabeçalho da página de álbum (outro arquivo) chama esta função.
 */
@Composable
internal fun Modifier.infoField(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.72f else 1f,
        animationSpec = tween(
            durationMillis = when {
                reduceMotion -> 0
                pressed -> 90
                else -> 140
            },
            easing = INFO_SWAP_EASING,
        ),
        label = "infoFieldPress",
    )
    return this
        .clip(RoundedCornerShape(6.dp))
        .clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
        .alpha(pressAlpha)
}

/**
 * #163 (item 11): a marquinha discreta, em repouso, de que aquele texto é um
 * campo que se toca — o mesmo fio de 1dp do campo aberto, bem mais leve.
 * Só a página de informações passa por aqui; a página do álbum não muda.
 */
internal fun Modifier.infoFieldMark(color: Color): Modifier = drawBehind {
    val stroke = 1.dp.toPx()
    val y = size.height - stroke / 2f
    drawLine(
        color = color.copy(alpha = 0.22f),
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = stroke,
    )
}
