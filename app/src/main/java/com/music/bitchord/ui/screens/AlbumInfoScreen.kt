package com.music.bitchord.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.BorderStroke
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import coil3.SingletonImageLoader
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
private const val INFO_DESC_ENTER_MS = 180
private const val INFO_DESC_EXIT_MS = 160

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
    val startFontFamily: String? = null,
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
        if (!yearTouched) this.year = year?.toString().orEmpty()
        if (!typeTouched) this.type = type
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
        extras = null
        hasSavedEdit = false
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
    /** O toque na capa: o app abre o menu da capa, no rodapé da tela. */
    onCoverMenu: () -> Unit,
    onTypeClick: (Rect) -> Unit,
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
    }
    // Com a tela de borda a borda o teclado cobre a página em vez de encolhê-la:
    // a altura dele entra no pé da lista, e o campo aberto pode subir até ficar
    // inteiro à vista.
    val density = LocalDensity.current
    val imeBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val cover = draft.picked?.toString() ?: draft.savedCover ?: draft.originalCover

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
    val context = LocalContext.current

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
                        onDone = { editingYear = false },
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
                        fontFamily = draft.fontFamily,
                        onTitle = {
                            titleOpenTap = lastTapWindow
                            field = InfoField.TITLE
                        },
                        onArtist = { field = InfoField.ARTIST },
                        onCover = onCoverMenu,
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
                        onType = onTypeClick,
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
            // A automática (null) é a cor gerada da capa; ao escolhê-la, a
            // paleta deriva fundo, textos e botões exatamente como faria a
            // automática, a partir desta semente. #290: o "Restaurar" apaga
            // backgroundColor, retomando a automática.
            item(key = "colors") {
                // A seção de cores: o usuário pode escolher um fundo personalizado.
                // A automática é o padrão (null); ao escolhê-la, a paleta deriva
                // fundo, textos e botões exatamente como faria a automática. #290: o
                // "Restaurar" apaga backgroundColor, retomando a automática.
                ColorsSection(
                    backgroundColor = draft.backgroundColor,
                    onAutomatic = { draft.backgroundColor = null },
                    onColorPicked = { draft.backgroundColor = it },
                    palette = palette,
                )

                // As fontes do título do álbum utilizam as fontes embutidas do SF
                // Pro Display (5 pesos: bold, regular, medium, semibold, heavy).
                // A fonte escolhida é salva e aplicada ao título do álbum;
                // o resto do app (player, mini player, notificações) mantém a fonte
                // do sistema. O "Restaurar" restaura a fonte padrão.
                item(key = "fonts") {
                    FontsSection(
                        fontFamily = draft.fontFamily,
                        onFontSelected = { draft.fontFamily = it },
                        palette = palette,
                    )
                }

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
                if (draft.description.isNotBlank() && !editingDescription) {
                    AlbumDescriptionBlock(
                        text = draft.description,
                        palette = palette,
                        onEdit = { field = InfoField.DESCRIPTION },
                        actionsGap = INFO_ACTIONS_DESCRIPTION_GAP,
                        // O mesmo respiro da página do álbum: o texto começa
                        // colado ao vão dos botões.
                        descriptionTopPadding = 0.dp,
                        // #170: o "Adicionar descrição" na cor do texto do mini
                        // player/botões; a página do álbum continua no palette.accent.
                        highlightColor = palette.onBackground,
                    )
                } else {
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(
                            Modifier.height(
                                if (draft.description.isBlank()) {
                                    INFO_NO_DESCRIPTION_ACTIONS_GAP
                                } else {
                                    INFO_ACTIONS_DESCRIPTION_GAP
                                },
                            ),
                        )
                        AnimatedContent(
                            targetState = editingDescription,
                            transitionSpec = {
                                val enter = if (reduceMotion) 0 else INFO_DESC_ENTER_MS
                                val exit = if (reduceMotion) 0 else INFO_DESC_EXIT_MS
                                // O campo cresce no lugar do texto com a mola
                                // do app (não a do SizeTransform padrão), e
                                // entra ancorado no topo-esquerda, de onde o
                                // texto estava: nada de troca seca.
                                val pop = if (reduceMotion) {
                                    tween<Float>(0)
                                } else {
                                    spring(dampingRatio = 0.85f, stiffness = 380f)
                                }
                                (
                                    fadeIn(tween(enter, easing = INFO_SWAP_EASING)) +
                                        scaleIn(
                                            initialScale = 0.97f,
                                            transformOrigin = TransformOrigin(0f, 0f),
                                            animationSpec = pop,
                                        )
                                    ) togetherWith (
                                    fadeOut(tween(exit, easing = INFO_SWAP_EASING)) +
                                        scaleOut(
                                            targetScale = 1.03f,
                                            transformOrigin = TransformOrigin(0f, 0f),
                                            animationSpec = pop,
                                        )
                                    ) using SizeTransform(clip = false) { _, _ ->
                                    if (reduceMotion) {
                                        tween(0)
                                    } else {
                                        spring(dampingRatio = 0.85f, stiffness = 380f)
                                    }
                                }
                            },
                            label = "infoDescription",
                        ) { open ->
                            if (open) {
                                InfoDescriptionField(
                                    draft = draft,
                                    palette = palette,
                                    focus = descriptionFocus,
                                    bring = descriptionBring,
                                )
                            } else {
                                InfoDescriptionInvite(
                                    palette = palette,
                                    onClick = { field = InfoField.DESCRIPTION },
                                )
                            }
                        }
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
        enter.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 380f))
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
                            val scale = 0.96f + 0.04f * p
                            scaleX = scale
                            scaleY = scale
                            translationY = (1f - p) * 24.dp.toPx()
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
            onCoverPick = editing.onCoverPick,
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
        line.animateTo(1f, tween(if (reduceMotion) 0 else INFO_FIELD_LINE_MS))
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
 * Seção "Cores" da aba COLORS no editor de álbum.
 * Mostra a cor atual (automática ou personalizada) e permite mudá-la.
 * A cor escolhida entra como semente em rememberArtworkPalette; a paleta
 * deriva fundo, textos e botões exatamente como faria a automática.
 * Contém: rótulo Automática/Personalizada, hex input, e preview da cor.
 */
@Composable
private fun ColorsSection(
    backgroundColor: Int?,
    onAutomatic: () -> Unit,
    onColorPicked: (Int) -> Unit,
    palette: ArtworkPalette,
) {
    val isAuto = backgroundColor == null

    // --- Cores fixas do gráfico (16 cores bem distribuídas) ---
    val fixedColors = intArrayOf(
        0xFFFFFFFF, 0xFFFF0000, 0xFF00FF00, 0xFF0000FF,
        0xFFFFFF00, 0xFFFFC0CB, 0xFF800080, 0xFF008080,
        0xFF808000, 0xFF000080, 0xFF800000, 0xFF008000,
        0xFF000000, 0xFFC0C0C0, 0xFF808080, 0xFFA52A2A
    ).map { it to android.graphics.Color(it) }

    // --- Linha superior: automática / personalizada ---
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (isAuto) "Automática" else "Personalizada",
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedButton(
            onClick = onAutomatic,
            enabled = !isAuto,
            style = WidgetStyle.OutlinedButton,
        ) {
            Text(if (isAuto) "Personalizada" else "Automática")
        }
        OutlinedButton(
            onClick = { eyedropperActive = !eyedropperActive },
            enabled = isAuto,
            style = WidgetStyle.OutlinedButton,
        ) {
            Text(if (eyedropperActive) "Cancelar DG" : "Conta-gotas")
        }
    }

    // --- Grid de cores fixas ---
    if (fixedColors.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            fixedColors.forEach { color ->
                OutlinedButton(
                    onClick = { onColorPicked(it.toArgb()) },
                    style = WidgetStyle.OutlinedButton,
                ) {
                    Box(
                        Modifier.size(24.dp)
                            .background(color, BorderStroke(1.dp, android.graphics.Color.White)),
                    )
                }
            }
        }
    }

    // --- Input hex simplificado ---
    var hexInput by remember { mutableStateOf("") }
    OutlinedTextField(
        value = hexInput,
        onValueChange = { hexInput = it.filterValidHex() },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(48.dp),
        colors = TextFieldColors(
            focusedBorderColor = palette.onBackground,
            unfocusedBorderColor = palette.onBackgroundVariant,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = {
            OutlinedButton(
                onClick = { /* limpar */ },
                style = WidgetStyle.OutlinedButton,
            ) {
                Text("Limpar")
            }
        },
)

    // --- Seção de fontes do título do álbum ---
    @Composable
    private fun FontsSection(
        fontFamily: String?,
        onFontSelected: (String) -> Unit,
        palette: ArtworkPalette,
    ) {
        val fontWeights = mutableListOf(
            "bold",
            "regular",
            "medium",
            "semibold",
            "heavy",
        )

        var selectedWeight by remember { mutableStateOf(fontFamily?.take { it -> fontWeights.indexOf(it) } ?: 0) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Fontes do título",
                style = MaterialTheme.typography.title3,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedButton(
                onClick = { onFontSelected("bold") },
                style = WidgetStyle.OutlinedButton,
                enabled = selectedWeight != 0,
            ) {
                Text("Bold", style = MaterialTheme.typography.body1)
            }
            OutlinedButton(
                onClick = { onFontSelected("regular") },
                style = WidgetStyle.OutlinedButton,
                enabled = selectedWeight != 1,
            ) {
                Text("Regular", style = MaterialTheme.typography.body1)
            }
            OutlinedButton(
                onClick = { onFontSelected("medium") },
                style = WidgetStyle.OutlinedButton,
                enabled = selectedWeight != 2,
            ) {
                Text("Medium", style = MaterialTheme.typography.body1)
            }
            OutlinedButton(
                onClick = { onFontSelected("semibold") },
                style = WidgetStyle.OutlinedButton,
                enabled = selectedWeight != 3,
            ) {
                Text("Semibold", style = MaterialTheme.typography.body1)
            }
            OutlinedButton(
                onClick = { onFontSelected("heavy") },
                style = WidgetStyle.OutlinedButton,
                enabled = selectedWeight != 4,
            ) {
                Text("Heavy", style = MaterialTheme.typography.body1)
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    draft.fontFamily = null
                },
                style = WidgetStyle.OutlinedButton,
            ) {
                Text("Restaurar padrão")
            }
        }
}

    // --- Conta-gotas: estado e bitmap decodificado ---

    // --- Conta-gotas ativo: o toque na capa escolhe a cor; null é o gesto normal. */
    var pickBitmap by remember(coverUrl) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(coverUrl) {
        pickBitmap = if (coverUrl != null) {
            val request = ImageRequest.Builder(LocalContext.current)
                .data(coverUrl.artworkAt(480))
                .size(480, 480)
                .forPixelAccess()
                .build()
            val result = com.music.bitchord.SingletonImageLoader.get(LocalContext.current).execute(request)
            (result as? com.music.bitchord.SuccessResult)?.image?.toImageBitmap()?.asAndroidBitmap()
        } else null
    }
    val pickCoverColor: (Float, Float) -> Unit = { x, y ->
        val bitmap = pickBitmap
        if (bitmap != null) {
            val pixel = bitmap.getPixel(
                kotlin.math.clamp(x.roundToInt(), 0, bitmap.width - 1),
                kotlin.math.clamp(y.roundToInt(), 0, bitmap.height - 1),
            )
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            onColorPicked(android.graphics.Color.rgb(r, g, b))
        }
    }

    // --- Área de toque informativa ---
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(top = 8.dp)
            .background(
                if (eyedropperActive) {
                    android.graphics.Color.Transparent
                } else android.graphics.Color.None,
                BorderStroke(2.dp, eyedropperActive ? android.graphics.Color.Green : android.graphics.Color.White),
            ),
    )

    // --- Preview da cor escolhida ---
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(top = 8.dp)
            .background(
                if (!isAuto) android.graphics.Color(backgroundColor)
                else android.graphics.Color.Transparent,
                BorderStroke(2.dp, android.graphics.Color.White),
            ),
    )
}

/** Helper: deixa apenas dígitos e o caractere # opcional. */
private fun String.filterValidHex(): String {
    val clean = replace("#", "").replace(" ", "").replace(".", "").take(6)
    return if (clean.length == 6) "#$clean" else ""
}
}

/** Helper: deixa apenas dígitos e o caractere # opcional. */
private fun String.filterValidHex(): String {
    val clean = replace("#", "").replace(" ", "").replace(".", "").take(6)
    return if (clean.length == 6) "#$clean" else ""
}

/** #163 (item 13): texto do ano e campo no mesmo slot, cruzando em 180ms. */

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
                .using(SizeTransform(clip = false))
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
                        spring(dampingRatio = 0.85f, stiffness = 380f),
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
private fun typefaceFromFontFamily(context: android.content.Context, fontFamily: String?): android.graphics.Typeface? {
    // Mapa de fontes embutidas no app (SF Pro Display).
    val fontMap = mapOf(
        "spro_bold" to android.R.font.sf_pro_display_bold,
        "spro_regular" to android.R.font.sf_pro_display_regular,
        "spro_medium" to android.R.font.sf_pro_display_medium,
        "spro_semibold" to android.R.font.sf_pro_display_semibold,
        "spro_heavy" to android.R.font.sf_pro_display_heavy,
    )
    return fontMap[fontFamily]?.let { android.graphics.Typeface.create(it, android.graphics.Typeface.NORMAL) }
}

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
        line.animateTo(1f, tween(if (reduceMotion) 0 else INFO_FIELD_LINE_MS))
    }
    LaunchedEffect(Unit) {
        focus.requestFocus()
        // O teclado sobe animando: a segunda olhada acha o lugar já com ele.
        delay(80)
        bring.bringIntoView()
        delay(240)
        bring.bringIntoView()
    }
    val customTypeface = remember { typefaceFromFontFamily(LocalContext.current, draft.fontFamily) }
    InfoFieldTheme(palette) {
        BasicTextField(
            value = value,
            onValueChange = { next ->
                value = next
                draft.title = next.text
            },
            textStyle = style.copy(
                color = color,
                typeface = customTypeface,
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
    val style = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 15.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
        color = palette.onBackground,
    )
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
    LaunchedEffect(Unit) {
        focus.requestFocus()
        delay(80)
        bring.bringIntoView()
        delay(240)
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
        cardScale.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 380f))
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
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.60f else 1f,
        animationSpec = tween(120),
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
