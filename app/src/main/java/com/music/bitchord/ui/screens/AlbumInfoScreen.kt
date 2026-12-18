package com.music.bitchord.ui.screens

import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.music.bitchord.R
import com.music.bitchord.data.LikeState
import com.music.bitchord.data.canvas.AlbumDescriptionRepository
import com.music.bitchord.download.Downloads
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
import com.music.bitchord.ui.components.ALERT_CORNER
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
import com.music.bitchord.ui.components.iosMenuPanel
import com.music.bitchord.ui.components.sheetTopEdge
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.ArtworkPalette
import dev.chrisbanes.haze.HazeState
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

private val INFO_META_ACTIONS_GAP = 8.dp
private val INFO_ACTIONS_DESCRIPTION_GAP = 8.dp

private val INFO_TEXT_FIELD_HEIGHT = 160.dp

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
    val originalYear: Int?,
    val originalType: String,
    val originalDescription: String,
    val originalExplicit: Boolean,
    val maxSide: Int,
) {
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

    var year by mutableStateOf((initial?.year ?: originalYear)?.toString().orEmpty())
    var type by mutableStateOf(initial?.releaseType ?: originalType)
    var explicit by mutableStateOf(initial?.explicit ?: originalExplicit)
    var description by mutableStateOf(initial?.description ?: originalDescription)

    /** A foto escolhida nesta sessão, ainda não importada. */
    var picked by mutableStateOf<Uri?>(null)

    /** A capa que já estava salva (a do YouTube não conta como edição). */
    var savedCover by mutableStateOf(initial?.cover)
        private set
    private var coverAllSongs: Boolean = initial?.coverAllSongs == true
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
    fun toEdit(importedCover: String?): AlbumEdit {
        val credit = artist
        val artistChanged = credit != originalArtist
        val yearInt = year.trim().toIntOrNull()
        return AlbumEdit(
            title = title.trim().takeIf { it.isNotEmpty() && it != originalTitle },
            artist = credit.takeIf { artistChanged },
            artistId = if (artistChanged) artistId else null,
            cover = importedCover ?: savedCover,
            coverAllSongs = coverAllSongs,
            originalTitle = originalTitle,
            originalArtist = originalArtist,
            originalCover = originalCover,
            year = if (artistChanged || yearInt != originalYear) yearInt else null,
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
    fun restoreOriginal() {
        title = originalTitle
        artists = originalArtists
        year = originalYear?.toString().orEmpty()
        type = originalType
        explicit = originalExplicit
        description = originalDescription
        picked = null
        savedCover = null
        coverAllSongs = false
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
    val rawSubtitle = base?.subtitle ?: page.subtitle
    val rawArtists = (base?.artists ?: page.artists)
        .map { EditArtist(it.name, it.browseId) }
    // Fora do remember: headerLines é @Composable.
    val credit = page.headerLines(songs.size).first
        .ifBlank { songs.firstOrNull()?.artist.orEmpty() }
    val described = AlbumDescriptionRepository.cached("${page.browseId}|$language")?.text
        ?: page.description.orEmpty()
    return remember(page.browseId) {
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
            originalYear = infoSubtitleYear(rawSubtitle),
            originalType = infoSubtitleType(rawSubtitle),
            originalDescription = described,
            originalExplicit = songs.any { it.isExplicit == true },
            maxSide = initial?.extras?.coverMaxSide ?: 1000,
        )
    }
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
private fun infoSubtitleYear(subtitle: String): Int? =
    subtitle.split("•", "·")
        .map { it.trim() }
        .lastOrNull { it.length == 4 && it.all(Char::isDigit) }
        ?.toIntOrNull()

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

private enum class InfoSheetKind { TITLE, ARTIST, DESCRIPTION }

@Composable
fun AlbumInfoScreen(
    page: DetailPage,
    songs: List<Song>,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onRestore: () -> Unit,
    onTypeClick: (Rect) -> Unit,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) draft.picked = it
    }
    var sheet by remember { mutableStateOf<InfoSheetKind?>(null) }
    var editingYear by remember { mutableStateOf(false) }
    val cover = draft.picked?.toString() ?: draft.savedCover ?: draft.originalCover

    // As linhas do celular deste álbum e as que perderam o arquivo: a página
    // marca essas com "Sem arquivo", e a cópia marca igual.
    val context = LocalContext.current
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

    Box(Modifier.fillMaxSize().background(palette.background)) {

        LazyColumn(
            state = listState,
            // O topo é o da camada do título: quem reserva a barra é o
            // cabeçalho, como na página.
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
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
                val yearField: (@Composable () -> Unit)? = if (editingYear) {
                    {
                        InfoYearField(
                            draft = draft,
                            palette = palette,
                            onDone = { editingYear = false },
                        )
                    }
                } else {
                    null
                }
                val draw: @Composable (InfoHeaderFace) -> Unit = { f ->
                    InfoHeaderBlock(
                        face = f,
                        type = draft.type,
                        year = draft.shownYear,
                        page = page,
                        artist = songs.firstOrNull(),
                        palette = palette,
                        playtime = playtime,
                        yearField = yearField,
                        onTitle = { sheet = InfoSheetKind.TITLE },
                        onArtist = { sheet = InfoSheetKind.ARTIST },
                        onCover = {
                            picker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        },
                        onExplicit = { draft.explicit = !draft.explicit },
                        onType = onTypeClick,
                        onYear = { editingYear = true },
                    )
                }
                if (editingYear) {
                    // O campo do ano é ao vivo: aberto, a linha não cruza, senão
                    // cada tecla reiniciaria o crossfade.
                    draw(face)
                } else {
                    InfoHeaderCrossfade(face = face, content = draw)
                }
            }

            // Os botões da página, na ordem da página: 8dp depois do cabeçalho,
            // como na página (#119).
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

            // A descrição DEPOIS dos botões, como na página.
            item(key = "info-description") {
                AlbumDescriptionBlock(
                    text = draft.description,
                    palette = palette,
                    onEdit = { sheet = InfoSheetKind.DESCRIPTION },
                    actionsGap = INFO_ACTIONS_DESCRIPTION_GAP,
                )
            }

            itemsIndexed(songs, key = { _, song -> "info-row-${song.videoId}" }) { index, song ->
                AlbumTrackRow(
                    song = song,
                    numbered = true,
                    credit = draft.originalArtist,
                    releaseCover = page.thumbnailUrl,
                    palette = palette,
                    trackNumber = song.trackNumber ?: (index + 1),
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
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    when (sheet) {
        InfoSheetKind.TITLE -> {
            var text by remember { mutableStateOf(draft.title) }
            InfoSheet(
                title = stringResource(R.string.metadata_title),
                onDone = {
                    draft.title = text.trim().ifEmpty { draft.originalTitle }
                    sheet = null
                },
                onDismiss = { sheet = null },
                palette = palette,
            ) {
                InfoTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = false,
                    keyboardType = KeyboardType.Text,
                )
            }
        }
        InfoSheetKind.ARTIST -> {
            InfoSheet(
                title = stringResource(R.string.metadata_artist),
                onDone = { sheet = null },
                onDismiss = { sheet = null },
                palette = palette,
            ) {
                ArtistChipsField(
                    artists = draft.artists,
                    // O álbum não fica sem artista: o crédito é o nome que a
                    // página mostra, então tirar a última cápsula não faz nada.
                    onChange = { next -> if (next.isNotEmpty()) draft.artists = next },
                    colors = ArtistFieldColors(
                        ink = palette.onBackground,
                        secondary = palette.onBackgroundVariant,
                        chip = palette.elevated,
                        accent = palette.accent,
                    ),
                )
            }
        }
        InfoSheetKind.DESCRIPTION -> {
            var text by remember { mutableStateOf(draft.description) }
            InfoSheet(
                title = stringResource(R.string.album_info_description),
                onDone = {
                    draft.description = text
                    sheet = null
                },
                onDismiss = { sheet = null },
                palette = palette,
            ) {
                InfoTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = false,
                    keyboardType = KeyboardType.Text,
                    minHeight = INFO_TEXT_FIELD_HEIGHT,
                )
            }
        }
        null -> Unit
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
 * O cabeçalho da página desenhado a partir de [face] (o rascunho de agora, ou o
 * de antes do Restaurar). Os toques vêm ao vivo; as medidas são as de sempre.
 */
@Composable
private fun InfoHeaderBlock(
    face: InfoHeaderFace,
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
    onExplicit: () -> Unit,
    onType: (Rect) -> Unit,
    onYear: () -> Unit,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glowUrl = if (page.type == BrowseType.ALBUM && !reduceDynamicBlur) {
        face.cover.artworkAt(HEADER_ART_PX)
    } else {
        null
    }
    val albumGlow = rememberAlbumCoverGlow(glowUrl)

    AlbumHeaderBlock(
        page = page,
        credit = face.credit,
        artist = artist,
        // Todos os artistas do rascunho: o cabeçalho desenha cada nome com a
        // vírgula entre eles, e o toque em qualquer um abre a folha do artista.
        artistChoices = face.artists,
        metaSegments = infoMetaSegments(
            type = type,
            year = year,
            palette = palette,
            playtime = playtime,
            onType = onType,
            onYear = onYear,
            yearField = yearField,
        ),
        isExplicit = face.explicit,
        textColor = palette.onBackground,
        secondaryTextColor = palette.onBackgroundVariant,
        artistColor = palette.onBackground,
        metaSeparatorColor = palette.onBackground.copy(alpha = INERT_ALPHA),
        onArtistClick = null,
        coverUrl = face.cover,
        coverBackground = palette.elevated,
        editing = AlbumHeaderEditing(
            title = face.title,
            onTitle = onTitle,
            onArtist = onArtist,
            onCover = onCover,
            onExplicit = onExplicit,
        ),
        albumScale = true,
        coverGlow = { glowModifier ->
            AlbumCoverGlow(
                glow = albumGlow,
                palette = palette,
                modifier = glowModifier,
            )
        },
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
 */
@Composable
private fun InfoHeaderCrossfade(
    face: InfoHeaderFace,
    content: @Composable (InfoHeaderFace) -> Unit,
) {
    var shown by remember { mutableStateOf(face) }
    var outgoing by remember { mutableStateOf<InfoHeaderFace?>(null) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(face) {
        if (face != shown) {
            alpha.snapTo(0f)
            outgoing = shown
            shown = face
            alpha.animateTo(1f, tween(INFO_SWAP_MS, easing = INFO_SWAP_EASING))
            outgoing = null
        }
    }
    Box(Modifier.fillMaxWidth()) {
        outgoing?.let { old ->
            Box(Modifier.graphicsLayer { this.alpha = 1f - alpha.value }) { content(old) }
        }
        Box(
            Modifier.graphicsLayer {
                this.alpha = if (outgoing != null) alpha.value else 1f
            },
        ) {
            content(shown)
        }
    }
}

/**
 * "Tipo · ano · 12 min", na ordem e nos textos da página (sem o número de
 * faixas, como no #134), com o toque de quem se edita. A duração é o que as
 * faixas dizem, e não se toca.
 */
@Composable
private fun infoMetaSegments(
    type: String,
    year: String,
    palette: ArtworkPalette,
    playtime: String?,
    onType: (Rect) -> Unit,
    onYear: () -> Unit,
    yearField: (@Composable () -> Unit)?,
): List<AlbumMetaSegment> {
    val segments = mutableListOf<AlbumMetaSegment>()
    // O que se edita (tipo, ano, E) vai na cor principal; o que não se edita
    // (o tempo) vai no apagado dos botões da página, 38%.
    val metaApagada = palette.onBackground.copy(alpha = INERT_ALPHA)
    // O tipo e o ano vão como conteúdo próprio: a caixa anima a largura e o
    // texto cruza; a linha usa o Row de pedaços do AlbumMetaLine e os vizinhos
    // refluem a cada quadro. Os toques são os mesmos (onType(bounds) e onYear).
    val typeLabel = releaseTypeLabel(type) ?: stringResource(R.string.release_type_album)
    val typeContent: @Composable () -> Unit = {
        AnimatedMetaLabel(
            text = typeLabel,
            color = palette.onBackground,
            onTapAt = onType,
        )
    }
    segments += AlbumMetaSegment(
        text = typeLabel,
        content = typeContent,
        color = palette.onBackground,
    )
    if (year.isNotEmpty()) {
        val yearContent: @Composable () -> Unit = if (yearField != null) {
            yearField
        } else {
            {
                AnimatedMetaLabel(
                    text = year,
                    color = palette.onBackground,
                    onTap = onYear,
                )
            }
        }
        segments += AlbumMetaSegment(
            text = year,
            content = yearContent,
            color = palette.onBackground,
        )
    }
    if (!playtime.isNullOrEmpty()) {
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
    LaunchedEffect(Unit) { yearFocus.requestFocus() }
    BasicTextField(
        value = draft.year,
        onValueChange = { raw -> draft.year = raw.filter(Char::isDigit).take(4) },
        singleLine = true,
        textStyle = lineStyle.copy(color = palette.onBackground),
        cursorBrush = SolidColor(palette.accent),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .width(slotWidth)
            .focusRequester(yearFocus),
    )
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
) {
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
    LaunchedEffect(text) {
        if (text != shown) {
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
    Box(
        modifier = Modifier
            .width(width.value.dp)
            .clipToBounds()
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

// AS FOLHAS ---------------------------------------------------------------------

/** A faixa da barrinha de arrastar: 12dp no lugar dos 48dp do Material. */
private val SHEET_DRAG_BAND = 12.dp
private val SHEET_DRAG_BAR_WIDTH = 36.dp
private val SHEET_DRAG_BAR_HEIGHT = 3.dp
private const val SHEET_DRAG_BAR_ALPHA = 0.26f

/** O check do canto: o mesmo tamanho e o mesmo alvo do check da barra do topo. */
private val SHEET_CHECK_TARGET = 44.dp
private val SHEET_CHECK_SIZE = 30.dp

/** O fio da folha: o mesmo do mini player na página de álbum (PageBarColors.kt). */
private val SHEET_EDGE_WIDTH = 1.dp
private const val SHEET_EDGE_ALPHA_DARK = 0.14f
private const val SHEET_EDGE_ALPHA_LIGHT = 0.10f
/** O canto de hoje da folha (BottomSheetDefaults.ExpandedShape): 28dp em cima. */
private val SHEET_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfoSheet(
    title: String,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
    palette: ArtworkPalette,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val edge = if (dark) {
        Color.White.copy(alpha = SHEET_EDGE_ALPHA_DARK)
    } else {
        palette.onBackground.copy(alpha = SHEET_EDGE_ALPHA_LIGHT)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SHEET_SHAPE,
        containerColor = palette.background,
        // O inset de baixo entra no Column. O fio fica só na volta de cima.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        // Sem a barrinha do Material: ela desce para dentro do Column, e o
        // fio passa a começar no topo da folha. Quem arrasta é a folha.
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetTopEdge(SHEET_EDGE_WIDTH, edge, SHEET_SHAPE)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .imePadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 22.dp),
        ) {
            // A barrinha: 12dp de faixa, como antes.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SHEET_DRAG_BAND),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(width = SHEET_DRAG_BAR_WIDTH, height = SHEET_DRAG_BAR_HEIGHT)
                        .clip(CircleShape)
                        .background(palette.onBackground.copy(alpha = SHEET_DRAG_BAR_ALPHA)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                // O check da barra do topo, no mesmo tamanho e no mesmo alvo.
                IconButton(
                    onClick = onDone,
                    modifier = Modifier.size(SHEET_CHECK_TARGET),
                ) {
                    Icon(
                        SfIcons.Check,
                        contentDescription = stringResource(R.string.metadata_save),
                        tint = palette.onBackground,
                        modifier = Modifier.size(SHEET_CHECK_SIZE),
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun InfoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean,
    keyboardType: KeyboardType,
    minHeight: Dp = 0.dp,
) {
    val focus = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onBackground,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(top = 8.dp, bottom = 8.dp),
    )
}

// O ALERTA DE DESCARTAR ---------------------------------------------------------

/**
 * "Tem certeza que quer descartar a edição?" — o alerta do app, não o do Android.
 * Fica no MainActivity, no Box de sobreposição, para o véu cobrir a tela toda.
 */
@Composable
fun DiscardEditsAlert(onDiscard: () -> Unit, onKeep: () -> Unit) {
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
        Column(
            modifier = Modifier
                .width(ALERT_WIDTH)
                .clip(RoundedCornerShape(ALERT_CORNER))
                .background(MaterialTheme.colorScheme.surface)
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
    return this
        .clip(RoundedCornerShape(6.dp))
        .clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
        .alpha(if (pressed) 0.60f else 1f)
}
