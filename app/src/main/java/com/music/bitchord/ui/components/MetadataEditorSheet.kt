package com.music.bitchord.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Stable
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.metadata.AlbumEdit
import com.music.bitchord.data.metadata.CoverStore
import com.music.bitchord.data.metadata.TrackEdit
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.artworkAt
import androidx.compose.foundation.border
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.music.bitchord.ui.screens.ABOUT_GUTTER
import com.music.bitchord.ui.screens.SLEEVE_SHAPE
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.LocalMediaRepository
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.metadata.LocalTrack
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.BrowseItem
import kotlinx.coroutines.delay
import java.util.UUID
import android.graphics.BitmapFactory
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Switch
import androidx.compose.ui.draw.rotate
import com.music.bitchord.data.lyrics.LyricsRepository
import com.music.bitchord.data.lyrics.toLrc
import com.music.bitchord.data.metadata.MetadataExtras
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.metadata.ReleaseTypes
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.theme.AccentRed
import com.music.bitchord.ui.theme.ArtworkPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// A TELA ---------------------------------------------------------------------

/**
 * Editar os metadados de um álbum: capa, título, artista, ano e o resto.
 *
 * Levantada pelo host numa folha própria, como o rename de playlist. A folha abre
 * cheia (skipPartiallyExpanded no host) e o miolo rola: com o teclado aberto, o topo
 * com o Salvar não pode sair da tela.
 *
 * [currentSubtitle] é o "Album • Artista • 2024" que a página trouxe: dele saem o ano
 * e o tipo de lançamento que abrem nos campos, e é ele que a edição do artista
 * substitui (ver remapDetail), por isso o ano é gravado junto.
 */
@Composable
fun AlbumMetadataEditor(
    browseId: String,
    initial: AlbumEdit?,
    currentTitle: String,
    currentArtist: String,
    currentCover: String?,
    currentSubtitle: String = "",
    onDismiss: () -> Unit,
    onSave: (AlbumEdit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val originalTitle = initial?.originalTitle ?: currentTitle.takeIf { it.isNotBlank() }
    val originalArtist = initial?.originalArtist ?: currentArtist.takeIf { it.isNotBlank() }
    val originalCover = initial?.originalCover ?: currentCover
    val originalYear = remember(currentSubtitle) { subtitleYear(currentSubtitle) }
    val originalType = remember(currentSubtitle) { subtitleReleaseType(currentSubtitle) }
    var title by remember { mutableStateOf(initial?.title ?: originalTitle.orEmpty()) }
    var artist by remember { mutableStateOf(initial?.artist ?: originalArtist.orEmpty()) }
    var year by remember {
        mutableStateOf((initial?.year ?: originalYear)?.toString().orEmpty())
    }
    var type by remember { mutableStateOf(initial?.releaseType ?: originalType) }
    var extras by remember { mutableStateOf(initial?.extras ?: MetadataExtras()) }
    var picked by remember { mutableStateOf<Uri?>(null) }
    var coverAll by remember { mutableStateOf(initial?.coverAllSongs ?: false) }
    var saving by remember { mutableStateOf(false) }
    val cover = picked?.toString() ?: initial?.cover ?: originalCover
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) picked = it
    }
    val maxSide = extras.coverMaxSide ?: 1000

    MetadataEditorScreen(
        onDismiss = onDismiss,
        onSave = {
            val newTitle = title.trim().takeIf { it.isNotEmpty() && it != originalTitle }
            val newArtist = artist.trim().takeIf { it.isNotEmpty() && it != originalArtist }
            val yearInt = year.trim().toIntOrNull()
            val extrasValue = extras.normalized().takeIf { !it.isEmpty }
            // O ano e o tipo só entram quando há edição: sozinhos, eles criariam uma
            // edição para um álbum intocado. Com qualquer outro campo editado, eles
            // vão junto, porque o subtítulo que os trazia foi substituído.
            val anything = newTitle != null || newArtist != null || picked != null ||
                initial?.cover != null || coverAll || extrasValue != null ||
                yearInt != originalYear || type != originalType
            val edit = AlbumEdit(
                title = newTitle,
                artist = newArtist,
                cover = initial?.cover,
                coverAllSongs = coverAll,
                originalTitle = originalTitle,
                originalArtist = originalArtist,
                originalCover = originalCover,
                year = if (anything) yearInt else null,
                releaseType = if (anything) type else null,
                extras = extrasValue,
            )
            val uri = picked
            if (uri == null) {
                onSave(edit)
            } else {
                saving = true
                scope.launch {
                    val file = CoverStore.import(context, browseId, uri, maxSide)
                    saving = false
                    onSave(if (file != null) edit.copy(cover = file) else edit)
                }
            }
        },
        saving = saving,
        onRestore = { onSave(AlbumEdit()) },
        showRestore = initial != null,
    ) {
        CoverSection(
            cover = cover,
            onPick = {
                picker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            maxSide = maxSide,
            onMaxSide = { extras = extras.copy(coverMaxSide = it) },
            coverAll = coverAll,
            onCoverAll = { coverAll = it },
        )
        FillOriginalRow(
            onFill = {
                title = originalTitle.orEmpty()
                artist = originalArtist.orEmpty()
                year = originalYear?.toString().orEmpty()
                type = originalType
                picked = null
            },
        )
        EditorSection(header = stringResource(R.string.metadata_section)) {
            EditorField(
                label = stringResource(R.string.metadata_title),
                value = title,
                onValueChange = { title = it },
            )
            EditorField(
                label = stringResource(R.string.metadata_artist),
                value = artist,
                onValueChange = { artist = it },
            )
            EditorField(
                label = stringResource(R.string.metadata_date),
                value = year,
                onValueChange = { year = it.filter(Char::isDigit).take(4) },
                keyboardType = KeyboardType.Number,
            )
            EditorField(
                label = stringResource(R.string.metadata_genre),
                value = extras.genre.orEmpty(),
                onValueChange = { extras = extras.copy(genre = it) },
            )
            EditorField(
                label = stringResource(R.string.metadata_isrc),
                value = extras.isrc.orEmpty(),
                onValueChange = { extras = extras.copy(isrc = it) },
                last = true,
            )
        }
        AdvancedSection {
            EditorField(
                label = stringResource(R.string.metadata_label),
                value = extras.label.orEmpty(),
                onValueChange = { extras = extras.copy(label = it) },
            )
            EditorField(
                label = stringResource(R.string.metadata_copyright),
                value = extras.copyright.orEmpty(),
                onValueChange = { extras = extras.copy(copyright = it) },
            )
            EditorField(
                label = stringResource(R.string.metadata_composer),
                value = extras.composer.orEmpty(),
                onValueChange = { extras = extras.copy(composer = it) },
            )
            PickerRow(
                label = stringResource(R.string.metadata_release_type),
                current = releaseTypeText(type),
                value = type,
                options = ReleaseTypes.all,
                optionLabel = { releaseTypeText(it) },
                onPick = { type = it },
            )
            EditorField(
                label = stringResource(R.string.metadata_upc),
                value = extras.upc.orEmpty(),
                onValueChange = { extras = extras.copy(upc = it) },
            )
            EditorField(
                label = stringResource(R.string.metadata_comment),
                value = extras.comment.orEmpty(),
                onValueChange = { extras = extras.copy(comment = it) },
                last = true,
            )
        }
    }
}

// A PÁGINA DO EDITOR DA FAIXA ---------------------------------------------------

/**
 * O que ele mudou desde que o editor abriu.
 *
 * Vive fora do composable, como o rascunho da página de informações do álbum: o
 * check mora na barra do topo, que é do host, e os campos moram na página. Com o
 * rascunho num lugar só, os dois leem a mesma verdade e o "tem alteração" nunca
 * discorda do que está na tela.
 */
@Stable
class TrackEditDraft(
    val videoId: String,
    private val initial: TrackEdit?,
    val originalTitle: String,
    val originalArtist: String,
    val originalArtists: List<EditArtist>,
    val originalNumber: Int?,
    val originalCover: String?,
    val originalExplicit: Boolean?,
    val currentAlbum: String?,
    val currentAlbumId: String?,
    val durationMs: Long,
) {
    val originalNames: List<String> = originalArtists.map { it.name }

    var title by mutableStateOf(initial?.title ?: originalTitle)
    var artists by mutableStateOf(initial?.artists ?: originalArtists)
    var number by mutableStateOf(
        initial?.number?.toString() ?: originalNumber?.toString().orEmpty(),
    )
    var explicit by mutableStateOf(initial?.explicit ?: originalExplicit ?: false)
    var lyrics by mutableStateOf(initial?.lyrics.orEmpty())
    var extras by mutableStateOf(initial?.extras ?: MetadataExtras())

    /** A foto escolhida nesta sessão, ainda não importada. */
    var picked by mutableStateOf<Uri?>(null)
    var saving by mutableStateOf(false)

    /** Um check já foi tocado com o formulário incompleto: a página mostra o erro. */
    var saveAttempted by mutableStateOf(false)

    val maxSide: Int get() = extras.coverMaxSide ?: 1000

    /** Há uma edição salva para o "Restaurar" apagar. */
    val hasSavedEdit: Boolean = initial != null

    /** A capa que a página desenha agora. */
    val cover: String? get() = picked?.toString() ?: initial?.cover ?: originalCover

    /** O Título é o único campo obrigatório desta tela. */
    val titleMissing: Boolean get() = title.isBlank()

    /**
     * O Nº só é inválido quando foi escrito: vazio quer dizer "a posição da
     * tracklist vale", como o campo avisa embaixo dele.
     */
    val numberInvalid: Boolean
        get() = number.trim().isNotEmpty() &&
            (number.trim().toIntOrNull() ?: 0) !in 1..999

    /**
     * O ISRC avisa e não trava: catálogo com formato antigo continua salvando,
     * porque o app não é quem decide o que é um ISRC válido.
     */
    val isrcOff: Boolean
        get() = extras.isrc?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { !ISRC_SHAPE.matches(it.uppercase()) } == true

    /** O que o check precisa: nada de Título nem de Nº errado. */
    val canSave: Boolean get() = !titleMissing && !numberInvalid

    val dirty: Boolean
        get() =
            picked != null ||
                title.trim() != originalTitle.trim() ||
                artists.map { it.name } != originalNames ||
                number.trim() != (originalNumber?.toString() ?: "") ||
                explicit != (originalExplicit ?: false) ||
                lyrics.trim() != initial?.lyrics.orEmpty().trim() ||
                extras.normalized() != (initial?.extras?.normalized() ?: MetadataExtras())

    /**
     * O que o check grava. É a mesma conta que a folha fazia: o número vazio
     * não é zero, é "não editei", e a posição na tracklist volta a valer.
     */
    fun toEdit(importedCover: String?): TrackEdit {
        val newTitle = title.trim().takeIf { it.isNotEmpty() && it != originalTitle }
        val newArtists = artists.takeIf {
            it.isNotEmpty() && it.map { a -> a.name } != originalNames
        }
        val extrasValue = extras.normalized().takeIf { !it.isEmpty }
        return TrackEdit(
            title = newTitle,
            artists = newArtists,
            number = number.toIntOrNull()?.takeIf { it in 1..999 && it != originalNumber },
            cover = importedCover ?: initial?.cover,
            originalTitle = originalTitle,
            originalArtist = initial?.originalArtist ?: originalArtist,
            originalArtists = originalArtists,
            originalNumber = originalNumber,
            // Só quando a capa foi trocada: sem isto, um Salvar de título
            // prenderia a faixa à capa do álbum de hoje.
            originalCover = if (picked != null || initial?.cover != null) {
                initial?.originalCover ?: originalCover
            } else {
                null
            },
            explicit = explicit.takeIf { it != originalExplicit },
            lyrics = lyrics.trim().takeIf { it.isNotEmpty() },
            extras = extrasValue,
        )
    }

    /**
     * O "Preencher com o original": volta TODOS os campos ao que o YouTube
     * entregou e não salva nada. Depois dele o rascunho está limpo — é o mesmo
     * estado de quando a página abriu, e o check da barra apaga.
     */
    fun fillOriginal() {
        title = originalTitle
        artists = originalArtists
        number = originalNumber?.toString().orEmpty()
        explicit = originalExplicit ?: false
        lyrics = ""
        extras = MetadataExtras()
        picked = null
        saveAttempted = false
    }
}

/** O formato padrão de um ISRC: dois de país, três do registro, sete dígitos. */
private val ISRC_SHAPE = Regex("[A-Z]{2}[A-Z0-9]{3}\\d{7}")

/** A marca de tempo do LRC, no começo de cada verso. */
private val LRC_TAG = Regex("^\\s*\\[\\d{1,2}:\\d{2}(\\.\\d{1,3})?]\\s*")

/** A primeira linha sem marca de tempo: o resumo da linha "Letras". */
private fun lyricsSummary(text: String): String = text.lineSequence()
    .map { it.replace(LRC_TAG, "").trim() }
    .firstOrNull { it.isNotEmpty() }
    .orEmpty()

/** O texto sem as marcas de tempo, para "Texto simples". */
private fun plainLyrics(text: String): String =
    text.lines().joinToString("\n") { it.replace(LRC_TAG, "") }.trim()

/** Se o texto já vem em LRC, a folha abre no lado "LRC". */
private fun looksLrc(text: String): Boolean =
    text.lineSequence().any { LRC_TAG.containsMatchIn(it) }

/**
 * O rascunho de uma abertura do editor. Um por entrada na pilha: a chave é o
 * videoId, então o rascunho é lido uma vez, quando a página abre, e não é
 * recriado a cada composição.
 */
@Composable
fun trackEditDraftOf(song: Song): TrackEditDraft = remember(song.videoId) {
    val initial = MetadataOverrides.trackEdit(song.videoId)
    TrackEditDraft(
        videoId = song.videoId,
        initial = initial,
        originalTitle = initial?.originalTitle ?: song.title,
        originalArtist = initial?.originalArtist ?: song.artist,
        originalArtists = initial?.originalArtists
            ?: song.artists
                .map { EditArtist(it.name, it.browseId) }
                .takeIf { it.isNotEmpty() }
            ?: song.artist
                .split(",")
                .map { EditArtist(it.trim()) }
                .filter { it.name.isNotEmpty() },
        originalNumber = initial?.originalNumber ?: song.trackNumber,
        originalCover = initial?.originalCover ?: song.thumbnailUrl,
        originalExplicit = song.isExplicit,
        currentAlbum = song.albumName,
        currentAlbumId = song.albumId,
        durationMs = song.durationMillis(),
    )
}

// OS TOKENS DESTA PÁGINA -------------------------------------------------------
//
// Nenhum número novo: o que já existe no app vem por nome, e o que é desta tela
// é medido uma vez aqui. A margem é a ABOUT_GUTTER (22dp), a mesma da capa e do
// texto na página de álbum; a do esboço (24dp) é a folga dele, não a do app.

/** A margem lateral: a da página de álbum, para as duas colunas baterem. */
private val EDITOR_GUTTER = ABOUT_GUTTER

/** A capa do topo e o raio dos cards, os mesmos da página de álbum. */
private val COVER_THUMB = 120.dp
private const val COVER_THUMB_PX = 320

/** A folga entre a capa e a coluna de texto ao lado dela. */
private val COVER_GAP = 16.dp

/** O respiro entre uma seção e a próxima. */
private val SECTION_GAP = 24.dp

/** O alvo de toque de uma linha inteira. */
private val ROW_TOUCH = 48.dp

/** A altura do campo de letras dentro da folha. */
private val LYRICS_FIELD = 220.dp

/** O que uma folha do editor pode ser. */
private enum class TrackSheet { COVER, GENRE, LYRICS }

/**
 * O editor da faixa como página, no desenho de 16/12.
 *
 * De cima para baixo: a capa de 120dp com "Toque para trocar" ao lado (e todas
 * as opções dela numa folha), "Informações" com Título, Artistas, Álbum, Nº,
 * Gênero, Explícito e o "Preencher com o original", "Letras" numa linha só, e
 * "Avançado" recolhido. Não existe cabeçalho de prévia: título, artista, álbum e
 * número aparecem uma vez, nos campos.
 *
 * O fundo é o da página de álbum, e vem da paleta da capa: o host já passa
 * [palette] por esta rota (MainActivity, albumPage, com TrackEditor na lista) e
 * a página a pinta de ponta a ponta. A barra do app (voltar à esquerda, check à
 * direita) é do host; o check chama saveTrackEdit.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TrackEditorPage(
    draft: TrackEditDraft,
    contentPadding: PaddingValues,
    palette: ArtworkPalette,
    onRestore: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
) {
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) draft.picked = it
    }
    var sheet by remember(draft.videoId) { mutableStateOf<TrackSheet?>(null) }
    var finding by remember(draft.videoId) { mutableStateOf(false) }
    var findMissed by remember(draft.videoId) { mutableStateOf(false) }
    var confirmFill by remember(draft.videoId) { mutableStateOf(false) }

    val esquema = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = esquema.copy(
            background = palette.background,
            onBackground = palette.onBackground,
            onSurface = palette.onBackground,
            onSurfaceVariant = palette.onBackgroundVariant,
            surfaceVariant = palette.elevated,
            outline = palette.divider,
            outlineVariant = palette.divider,
            primary = palette.accent,
            error = AccentRed,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                )
                .padding(horizontal = EDITOR_GUTTER),
        ) {
            // O erro no topo, só depois de um check: antes disso a tela não
            // acusa nada de quem ainda não terminou de escrever.
            if (draft.saveAttempted && !draft.canSave) {
                Spacer(Modifier.height(10.dp))
                TrackSaveError(draft)
            }
            Spacer(Modifier.height(if (draft.saveAttempted && !draft.canSave) 10.dp else 4.dp))
            TrackCoverRow(
                cover = draft.cover,
                onOpen = { sheet = TrackSheet.COVER },
            )
            Spacer(Modifier.height(SECTION_GAP))
            TrackSectionHeader(stringResource(R.string.metadata_info_section))
            TrackField(
                label = stringResource(R.string.metadata_title),
                value = draft.title,
                onValueChange = { draft.title = it },
                error = if (draft.saveAttempted && draft.titleMissing) {
                    stringResource(R.string.metadata_error_title)
                } else {
                    null
                },
            )
            ArtistsField(artists = draft.artists, onChange = { draft.artists = it })
            TrackStoredRow(
                label = stringResource(R.string.metadata_album_name),
                value = draft.currentAlbum.orEmpty(),
            )
            TrackField(
                label = stringResource(R.string.metadata_number),
                value = draft.number,
                onValueChange = { draft.number = it.filter(Char::isDigit).take(3) },
                hint = stringResource(R.string.metadata_number_hint),
                error = if (draft.saveAttempted && draft.numberInvalid) {
                    stringResource(R.string.metadata_error_number)
                } else {
                    null
                },
                keyboardType = KeyboardType.Number,
            )
            TrackValueRow(
                label = stringResource(R.string.metadata_genre),
                value = draft.extras.genre.orEmpty(),
                onOpen = { sheet = TrackSheet.GENRE },
            )
            TrackToggleRow(
                label = stringResource(R.string.metadata_explicit),
                checked = draft.explicit,
                onCheckedChange = { draft.explicit = it },
                last = true,
            )
            Spacer(Modifier.height(16.dp))
            TrackFillOriginalButton(
                onClick = {
                    if (draft.dirty) confirmFill = true else draft.fillOriginal()
                },
            )
            Spacer(Modifier.height(SECTION_GAP))
            TrackSectionHeader(stringResource(R.string.metadata_lyrics_section))
            TrackValueRow(
                value = lyricsSummary(draft.lyrics),
                placeholder = stringResource(R.string.metadata_lyrics_empty),
                onOpen = { sheet = TrackSheet.LYRICS },
                last = true,
            )
            Spacer(Modifier.height(SECTION_GAP))
            TrackAdvancedSection {
                TrackField(
                    label = stringResource(R.string.metadata_isrc),
                    value = draft.extras.isrc.orEmpty(),
                    onValueChange = {
                        draft.extras = draft.extras.copy(isrc = it.uppercase().take(12))
                    },
                    // Avisa e não trava: o campo aceita o que o catálogo tem.
                    error = if (draft.isrcOff) {
                        stringResource(R.string.metadata_error_isrc)
                    } else {
                        null
                    },
                )
                TrackField(
                    label = stringResource(R.string.metadata_label),
                    value = draft.extras.label.orEmpty(),
                    onValueChange = { draft.extras = draft.extras.copy(label = it) },
                )
                TrackField(
                    label = stringResource(R.string.metadata_copyright),
                    value = draft.extras.copyright.orEmpty(),
                    onValueChange = { draft.extras = draft.extras.copy(copyright = it) },
                )
                TrackField(
                    label = stringResource(R.string.metadata_composer),
                    value = draft.extras.composer.orEmpty(),
                    onValueChange = { draft.extras = draft.extras.copy(composer = it) },
                )
                TrackField(
                    label = stringResource(R.string.metadata_upc),
                    value = draft.extras.upc.orEmpty(),
                    onValueChange = {
                        draft.extras = draft.extras.copy(upc = it.filter(Char::isDigit))
                    },
                    keyboardType = KeyboardType.Number,
                )
                TrackField(
                    label = stringResource(R.string.metadata_comment),
                    value = draft.extras.comment.orEmpty(),
                    onValueChange = { draft.extras = draft.extras.copy(comment = it) },
                    last = true,
                )
            }
            if (draft.hasSavedEdit) {
                Spacer(Modifier.height(26.dp))
                TextButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.metadata_restore),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            TrackFooterNote(stringResource(R.string.metadata_priority_note))
            Spacer(Modifier.height(30.dp))
        }
    }

    // ---- a folha da capa ----
    if (sheet == TrackSheet.COVER) {
        TrackSheet(
            title = stringResource(R.string.metadata_cover),
            onDone = { sheet = null },
            onDismiss = { sheet = null },
        ) {
            val measure = rememberCoverMeasure(draft.cover)
            Text(
                text = coverSourceLine(cover = draft.cover, measure = measure),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            TrackSheetAction(stringResource(R.string.metadata_choose_cover)) {
                picker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.metadata_cover_resolution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(1000, 600, 300).forEach { side ->
                TrackSheetCheck(
                    label = stringResource(R.string.metadata_cover_resolution_value, side),
                    selected = draft.maxSide == side,
                    onClick = { draft.extras = draft.extras.copy(coverMaxSide = side) },
                )
            }
            Spacer(Modifier.height(10.dp))
            EditorNote(stringResource(R.string.metadata_cover_resolution_hint))
        }
    }

    // ---- a folha do gênero ----
    if (sheet == TrackSheet.GENRE) {
        TrackSheet(
            title = stringResource(R.string.metadata_genre),
            onDone = { sheet = null },
            onDismiss = { sheet = null },
        ) {
            TrackField(
                label = stringResource(R.string.metadata_genre),
                value = draft.extras.genre.orEmpty(),
                onValueChange = { draft.extras = draft.extras.copy(genre = it) },
                hint = null,
                last = true,
            )
            EditorNote(stringResource(R.string.metadata_genre_note))
        }
    }

    // ---- a folha das letras ----
    if (sheet == TrackSheet.LYRICS) {
        var lrc by remember(draft.videoId) { mutableStateOf(looksLrc(draft.lyrics)) }
        TrackSheet(
            title = stringResource(R.string.metadata_lyrics_section),
            onDone = { sheet = null },
            onDismiss = { sheet = null },
        ) {
            TrackSegment(
                left = stringResource(R.string.metadata_lyrics_plain),
                right = "LRC",
                leftSelected = !lrc,
                onLeft = {
                    draft.lyrics = plainLyrics(draft.lyrics)
                    lrc = false
                },
                onRight = { lrc = true },
            )
            Spacer(Modifier.height(6.dp))
            val focus = LocalFocusManager.current
            BasicTextField(
                value = draft.lyrics,
                onValueChange = { draft.lyrics = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LYRICS_FIELD)
                    .padding(top = 12.dp, bottom = 12.dp),
                decorationBox = { inner ->
                    if (draft.lyrics.isEmpty()) {
                        Text(
                            text = stringResource(R.string.metadata_lyrics_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
            EditorDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        focus.clearFocus()
                        finding = true
                        findMissed = false
                        scope.launch {
                            val found = runCatching {
                                LyricsRepository.lyrics(
                                    videoId = draft.videoId,
                                    title = draft.originalTitle,
                                    artist = draft.originalNames.joinToString(", "),
                                    durationMs = draft.durationMs,
                                    album = draft.currentAlbum,
                                    sources = AppSettings.lyricsSources.value,
                                    order = AppSettings.lyricsSourceOrder.value,
                                    prioritizeSyllableSync = AppSettings.prioritizeSyllableSync.value,
                                    isrc = draft.extras.isrc?.trim()?.takeIf { it.isNotEmpty() },
                                )
                            }.getOrNull()
                            finding = false
                            if (found != null) {
                                draft.lyrics = found.lines.toLrc()
                                lrc = true
                            } else {
                                findMissed = true
                            }
                        }
                    },
                    enabled = !finding,
                ) {
                    Text(
                        stringResource(
                            if (finding) R.string.metadata_lyrics_finding
                            else R.string.metadata_lyrics_find,
                        ),
                    )
                }
            }
            EditorNote(
                when {
                    findMissed -> stringResource(R.string.metadata_lyrics_none)
                    lrc -> stringResource(R.string.metadata_lyrics_hint)
                    else -> stringResource(R.string.metadata_lyrics_kept)
                },
            )
        }
    }

    // ---- "Descartar alterações?" antes de preencher com o original ----
    if (confirmFill) {
        TrackFillOriginalAlert(
            onFill = {
                draft.fillOriginal()
                confirmFill = false
            },
            onKeep = { confirmFill = false },
        )
    }
}

/** A capa do topo: miniatura tocável e o texto ao lado. */
@Composable
private fun TrackCoverRow(cover: String?, onOpen: () -> Unit) {
    val measure = rememberCoverMeasure(cover)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(COVER_THUMB)
                .clip(SLEEVE_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover.artworkAt(COVER_THUMB_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Spacer(Modifier.width(COVER_GAP))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.metadata_cover),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = coverSourceLine(cover = cover, measure = measure),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.metadata_cover_tap),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

/**
 * De onde vem a capa de hoje: o YouTube, ou o arquivo do app com a medida dele.
 *
 * A medida só existe para uma capa que é arquivo (file://): de uma capa do
 * YouTube não se sabe o tamanho sem baixar, e escrever "1000 px" ali seria a
 * nossa resolução de importação passando por tamanho da imagem.
 */
@Composable
private fun coverSourceLine(cover: String?, measure: String?): String = when {
    measure != null -> measure
    cover?.startsWith("http") == true -> stringResource(R.string.metadata_cover_from_youtube)
    cover != null -> stringResource(R.string.metadata_cover_source_file)
    else -> stringResource(R.string.metadata_cover_source_none)
}

/** O cabeçalho de uma seção: o mesmo peso dos Ajustes, em Title Case. */
@Composable
private fun TrackSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 2.dp),
    )
}

/**
 * Um campo: rótulo pequeno em cima, valor grande embaixo, fio de 1dp no fim.
 * É o padrão único da tela, e o mesmo para Título, Nº e todo o Avançado.
 */
@Composable
private fun TrackField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    last: Boolean = false,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(top = 4.dp, bottom = 10.dp),
        )
        val note = error ?: hint
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
    if (!last) EditorDivider()
}

/** Um valor que a faixa só mostra, porque ele é do álbum: Álbum. */
@Composable
private fun TrackStoredRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = value.ifBlank { stringResource(R.string.metadata_optional) },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
    }
    EditorDivider()
}

/** Uma linha que mostra o valor e abre uma folha: Gênero e Letras. */
@Composable
private fun TrackValueRow(
    value: String,
    onOpen: () -> Unit,
    label: String? = null,
    placeholder: String = "",
    last: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_TOUCH),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value.ifBlank { placeholder },
                style = MaterialTheme.typography.bodyLarge,
                color = if (value.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            DisclosureChevron(open = false)
        }
    }
    if (!last) EditorDivider()
}

/** Explícito: o rótulo à esquerda e o interruptor à direita, na mesma linha. */
@Composable
private fun TrackToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    last: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
    if (!last) EditorDivider()
}

/** "Preencher com o original" em contorno, no fim do grupo. */
@Composable
private fun TrackFillOriginalButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.metadata_fill_original),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** "Avançado": recolhido por padrão, com o chevron à direita. */
@Composable
private fun TrackAdvancedSection(content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_TOUCH)
                .clickable { open = !open },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.metadata_advanced),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            DisclosureChevron(open = open)
        }
        if (open) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

/** O erro do topo: a primeira coisa que impede o check de gravar. */
@Composable
private fun TrackSaveError(draft: TrackEditDraft) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            SfIcons.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (draft.titleMissing) {
                stringResource(R.string.metadata_error_title)
            } else {
                stringResource(R.string.metadata_error_number)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** O pé: o (i) e a frase que diz de quem é a prioridade. */
@Composable
private fun TrackFooterNote(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            SfIcons.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        )
    }
}

// AS FOLHAS DO EDITOR ----------------------------------------------------------

/** A casca de uma folha do editor: título, "Pronto" e o conteúdo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackSheet(
    title: String,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = EDITOR_GUTTER, end = EDITOR_GUTTER, bottom = 22.dp),
        ) {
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
                TextButton(onClick = onDone) {
                    Text(
                        text = stringResource(R.string.album_info_done),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            content()
        }
    }
}

/** Uma ação de texto dentro da folha, com alvo de toque cheio. */
@Composable
private fun TrackSheetAction(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

/** Uma escolha da folha, com o check no que está valendo. */
@Composable
private fun TrackSheetCheck(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                SfIcons.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** "Texto simples | LRC": dois lados num só controle, no fundo do chip. */
@Composable
private fun TrackSegment(
    left: String,
    right: String,
    leftSelected: Boolean,
    onLeft: () -> Unit,
    onRight: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackSegmentSide(left, !leftSelected, onLeft)
        TrackSegmentSide(right, leftSelected, onRight)
    }
}

@Composable
private fun TrackSegmentSide(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** "Descartar alterações?" do editor da faixa: Descartar ou Salvar. */
@Composable
fun TrackDiscardAlert(onDiscard: () -> Unit, onSave: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SCRIM_COLOR)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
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
                text = stringResource(R.string.metadata_discard_title),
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
                label = stringResource(R.string.metadata_discard_action),
                emphasised = false,
                destructive = true,
                onClick = onDiscard,
            )
            AlertRule()
            AlertAction(
                label = stringResource(R.string.metadata_save),
                emphasised = true,
                onClick = onSave,
            )
        }
    }
}

/** "Preencher com o original?" — só aparece quando há edição para perder. */
@Composable
private fun TrackFillOriginalAlert(onFill: () -> Unit, onKeep: () -> Unit) {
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
                text = stringResource(R.string.metadata_fill_original_confirm),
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
                label = stringResource(R.string.metadata_fill_original_do),
                emphasised = true,
                onClick = onFill,
            )
            AlertRule()
            AlertAction(
                label = stringResource(R.string.cancel),
                emphasised = false,
                onClick = onKeep,
            )
        }
    }
}


/**
 * A casca das duas telas: topo com voltar, título e Salvar, o miolo que rola e o
 * Restaurar no fim, quando há uma edição para apagar.
 */
@Composable
private fun MetadataEditorScreen(
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onRestore: () -> Unit,
    saving: Boolean,
    showRestore: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val focus = LocalFocusManager.current
    Column(
        Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    SfIcons.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.edit_metadata),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    focus.clearFocus()
                    onSave()
                },
                enabled = !saving,
            ) {
                Text(
                    text = stringResource(R.string.metadata_save),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
        ) {
            content()
            if (showRestore) {
                Spacer(Modifier.height(30.dp))
                TextButton(
                    onClick = {
                        focus.clearFocus()
                        onRestore()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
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

/**
 * A capa grande, o botão, a medida do que está salvo e a resolução.
 *
 * A medida só existe para uma capa que é arquivo do app (file://): de uma capa do
 * YouTube não se sabe o tamanho sem baixar, e inventar "1000 px" ali seria mentira.
 */
@Composable
private fun CoverSection(
    cover: String?,
    onPick: () -> Unit,
    maxSide: Int,
    onMaxSide: (Int) -> Unit,
    coverAll: Boolean? = null,
    onCoverAll: ((Boolean) -> Unit)? = null,
) {
    val measure = rememberCoverMeasure(cover)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onPick),
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover?.artworkAt(HEADER_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        val line = when {
            measure != null -> stringResource(R.string.metadata_cover_current) + " · " + measure
            cover?.startsWith("http") == true -> stringResource(R.string.metadata_cover_from_youtube)
            else -> null
        }
        val texto = listOfNotNull(
            stringResource(R.string.metadata_pick_cover),
            line,
        ).joinToString("  ·  ")
        Text(
            text = texto,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    Spacer(Modifier.height(14.dp))
    PickerRow(
        label = stringResource(R.string.metadata_cover_resolution),
        current = stringResource(R.string.metadata_cover_resolution_value, maxSide),
        value = maxSide.toString(),
        options = listOf("1000", "600", "300"),
        optionLabel = {
            stringResource(R.string.metadata_cover_resolution_value, it.toIntOrNull() ?: 1000)
        },
        onPick = { onMaxSide(it.toIntOrNull() ?: 1000) },
        last = true,
    )
    EditorNote(stringResource(R.string.metadata_cover_resolution_hint))
    if (coverAll != null && onCoverAll != null) {
        ToggleRow(
            label = stringResource(R.string.metadata_cover_all),
            subtitle = stringResource(R.string.metadata_cover_all_hint),
            checked = coverAll,
            onCheckedChange = onCoverAll,
            last = true,
        )
    }
}

/** A linha recolhível do "Preencher com o original". Não salva nada. */
@Composable
private fun FillOriginalRow(onFill: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.metadata_fill_original),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            DisclosureChevron(open)
        }
        if (open) {
            Text(
                text = stringResource(R.string.metadata_fill_original_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = {
                    onFill()
                    open = false
                },
            ) {
                Text(stringResource(R.string.metadata_fill_original_do))
            }
        }
        EditorDivider()
    }
}

/** O "Avançado": recolhido por padrão, e o pé diz o que ele é. */
@Composable
private fun AdvancedSection(content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(top = 26.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.metadata_advanced).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            DisclosureChevron(open)
        }
        if (open) {
            Column(Modifier.fillMaxWidth(), content = content)
            EditorNote(stringResource(R.string.metadata_advanced_hint))
        }
        EditorDivider()
    }
}

/** O cabeçalho de uma seção, em maiúsculas pequenas, como nos Ajustes do app. */
@Composable
private fun EditorSection(
    header: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Text(
        text = header.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 26.dp, bottom = 8.dp),
    )
    Column(Modifier.fillMaxWidth(), content = content)
}

/** Um campo: rótulo pequeno em cima, valor grande embaixo, fio embaixo. */
@Composable
private fun EditorField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    last: Boolean = false,
    hint: String? = null,
    singleLine: Boolean = true,
    minHeight: Dp = 0.dp,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .heightIn(min = minHeight),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
                imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp, bottom = 12.dp),
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
    }
    if (!last) EditorDivider()
}

/** Um valor que a faixa só mostra: vem do álbum e não se edita aqui. */
@Composable
private fun ReadOnlyRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp, bottom = 12.dp),
        )
    }
    EditorDivider()
}

/**
 * Uma escolha entre poucas: a linha mostra o valor e abre a lista ali mesmo, com o
 * check no que está valendo. Lista em linha, e não outra folha, porque a tela já é
 * uma folha.
 */
@Composable
private fun PickerRow(
    label: String,
    current: String,
    value: String,
    options: List<String>,
    optionLabel: @Composable (String) -> String,
    onPick: (String) -> Unit,
    last: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = current,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(6.dp))
            DisclosureChevron(open)
        }
        if (open) {
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onPick(option)
                            open = false
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = optionLabel(option),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    if (option == value) {
                        Icon(
                            SfIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
    if (!last) EditorDivider()
}

/** Um interruptor com o rótulo à esquerda e a explicação em cinza embaixo. */
@Composable
private fun ToggleRow(
    label: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    last: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
    if (!last) EditorDivider()
}

/** Os artistas da faixa: as cápsulas e a busca, no molde do editor de antes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistsField(
    artists: List<EditArtist>,
    onChange: (List<EditArtist>) -> Unit,
    last: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<BrowseItem>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var answered by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    // A foto de quem está na lista: a do resultado escolhido veio junto; a de uma
    // edição antiga (só com o nome) é buscada uma vez, só para desenhar.
    LaunchedEffect(artists.map { it.name }) {
        artists.forEach { artist ->
            if (artist.photo != null || photos[artist.name] != null) return@forEach
            val url = YtMusicRepository.searchArtists(artist.name).getOrNull().orEmpty()
                .firstOrNull { it.title.equals(artist.name, ignoreCase = true) }
                ?.thumbnailUrl
            if (url != null) photos = photos + (artist.name to url)
        }
    }
    LaunchedEffect(query) {
        val text = query.trim()
        results = emptyList()
        answered = false
        if (text.isEmpty()) {
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(ARTIST_SEARCH_DEBOUNCE_MS)
        results = YtMusicRepository.searchArtists(text).getOrNull().orEmpty()
        searching = false
        answered = true
    }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(
            text = stringResource(R.string.metadata_artists),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (artists.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                artists.forEachIndexed { index, artist ->
                    ArtistChip(
                        artist = artist,
                        photo = artist.photo ?: photos[artist.name],
                        onRemove = { onChange(artists.filterIndexed { i, _ -> i != index }) },
                    )
                }
            }
        }
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.metadata_artist_search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            },
        )
        val options = results.filter { row -> artists.none { it.browseId == row.browseId } }
        if (searching) {
            ArtistSearchNote(stringResource(R.string.metadata_artist_searching))
        } else if (answered && options.isEmpty()) {
            ArtistSearchNote(stringResource(R.string.metadata_artist_none))
        }
        options.take(MAX_ARTIST_RESULTS).forEach { item ->
            ArtistResultRow(item = item) {
                onChange(artists + EditArtist(item.title, item.browseId, item.thumbnailUrl))
                query = ""
                results = emptyList()
                answered = false
            }
        }
        if (query.isNotBlank()) {
            TextButton(
                onClick = {
                    onChange(artists + EditArtist(query.trim()))
                    query = ""
                    results = emptyList()
                    answered = false
                },
            ) {
                Text(stringResource(R.string.metadata_artist_free, query.trim()))
            }
            ArtistSearchNote(stringResource(R.string.metadata_artist_plain_hint))
        }
    }
    if (!last) EditorDivider()
}

@Composable
private fun EditorNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun EditorDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** O "›" de uma linha que abre, virado para baixo quando está aberta. */
@Composable
private fun DisclosureChevron(open: Boolean) {
    Icon(
        SfIcons.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .size(16.dp)
            .rotate(if (open) 90f else 0f),
    )
}

/** "1000 × 1000 px · 214 KB" de uma capa que é arquivo do app; null para o resto. */
@Composable
private fun rememberCoverMeasure(cover: String?): String? {
    var measure by remember(cover) { mutableStateOf<String?>(null) }
    LaunchedEffect(cover) {
        measure = if (cover != null && cover.startsWith("file://")) {
            withContext(Dispatchers.IO) { coverMeasure(cover) }
        } else {
            null
        }
    }
    return measure
}

private fun coverMeasure(url: String): String? = runCatching {
    val file = File(Uri.parse(url).path ?: return null)
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0) return null
    val kb = (file.length() / 1024).coerceAtLeast(1)
    "${bounds.outWidth} × ${bounds.outHeight} px · $kb KB"
}.getOrNull()

/** O ano que fecha o subtítulo da página, quando ele está lá ("… · 2024"). */
private fun subtitleYear(subtitle: String): Int? =
    subtitle.split("•", "·")
        .map { it.trim() }
        .lastOrNull { it.length == 4 && it.all(Char::isDigit) }
        ?.toIntOrNull()

/** O tipo que o subtítulo diz ("Single", "EP"), ou "album" quando ele não diz. */
private fun subtitleReleaseType(subtitle: String): String {
    val parts = subtitle.split("•", "·").map { it.trim().lowercase() }
    return when {
        parts.any { it == "single" } -> ReleaseTypes.SINGLE
        parts.any { it == "ep" } -> ReleaseTypes.EP
        parts.any { it == "compilation" || it == "compilação" } -> ReleaseTypes.COMPILATION
        else -> ReleaseTypes.ALBUM
    }
}

/** O nome do tipo de lançamento no idioma do app. */
@Composable
private fun releaseTypeText(key: String): String = stringResource(
    when (key) {
        ReleaseTypes.SINGLE -> R.string.release_type_single
        ReleaseTypes.EP -> R.string.release_type_ep
        ReleaseTypes.COMPILATION -> R.string.release_type_compilation
        else -> R.string.release_type_album
    },
)

/**
 * A capa original de uma faixa que teve a capa trocada: a de hoje, que é o que a
 * faixa mostrava antes desta edição. Guardada só quando há capa escolhida, para um
 * Salvar de título não prender a faixa à capa do álbum de hoje.
 */
private fun editCoverOriginal(initial: TrackEdit?, currentCover: String?): String? =
    initial?.originalCover ?: currentCover

/**
 * O corpo comum das duas telas: cabeçalho com voltar e título, a divisória, os
 * campos e o rodapé com Restaurar e Salvar.
 */
@Composable
private fun MetadataEditorFrame(
    title: String,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean = true,
    /** "Restaurar" só existe quando há uma versão sua para apagar. */
    showRestore: Boolean = true,
    content: @Composable () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Column(
        Modifier
            .fillMaxWidth()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 22.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    SfIcons.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
        ) {
            content()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showRestore) {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onRestore()
                    },
                ) {
                    Text(stringResource(R.string.metadata_restore))
                }
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSave()
                },
                enabled = saveEnabled,
            ) {
                Text(stringResource(R.string.metadata_save))
            }
        }
    }
}

/** Um campo de texto com rótulo em cima, no molde do rename de playlist. */
@Composable
private fun MetadataField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(11.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = keyboardType),
            keyboardActions = KeyboardActions(onDone = { }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (hint != null) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** O tempo entre a última tecla e a busca no catálogo. */
private const val ARTIST_SEARCH_DEBOUNCE_MS = 350L

/** Quantos resultados da busca cabem na folha; a função devolve até 8. */
private const val MAX_ARTIST_RESULTS = 4

/** A cápsula de um artista já na faixa: foto, nome e o x que o tira. */
@Composable
private fun ArtistChip(artist: EditArtist, photo: String?, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(start = 5.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ArtistAvatar(name = artist.name, photo = photo, side = 24.dp)
        Text(
            text = artist.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp),
        )
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SfIcons.Close,
                contentDescription = stringResource(R.string.metadata_artist_remove, artist.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/** Uma linha da busca: a foto do artista e o nome; o toque escolhe. */
@Composable
internal fun ArtistResultRow(item: BrowseItem, onPick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onPick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArtistAvatar(name = item.title, photo = item.thumbnailUrl, side = 36.dp)
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A foto do artista, ou a inicial do nome quando não há foto nenhuma. */
@Composable
private fun ArtistAvatar(name: String, photo: String?, side: Dp) {
    Box(
        Modifier
            .size(side)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** As linhas cinzas da busca: buscando, nenhum resultado, nome sem página. */
@Composable
internal fun ArtistSearchNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** Posição em que a linha entra; é o número que ele digita. */
private fun Int.clampPosition(): Int = coerceIn(1, 999)

/**
 * Encaixar um arquivo do celular num álbum do YouTube.
 *
 * As tags vêm do próprio arquivo na abertura, o mesmo leitor que a Música
 * local usa -, então o que ele vê no formulário é o que o arquivo diz de
 * si, e não um palpite. O álbum de destino não está aqui: é o álbum de
 * onde a folha foi aberta.
 */
@Composable
fun LocalTrackEditor(
    albumId: String,
    albumTitle: String? = null,
    position: Int,
    uri: Uri,
    onDismiss: () -> Unit,
    onSave: (LocalTrack) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // A chave nasce aqui e não muda mais, nem quando ele troca o arquivo:
    // é o id do registro e o videoId da linha.
    val id = remember(uri) { "lt_" + UUID.randomUUID() }
    var title by remember(uri) { mutableStateOf("") }
    var artists by remember(uri) { mutableStateOf("") }
    var number by remember(uri) { mutableStateOf(position.toString()) }
    var duration by remember(uri) { mutableStateOf<String?>(null) }
    var cover by remember(uri) { mutableStateOf<String?>(null) }
    var pickedCover by remember(uri) { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(uri) {
        val song = LocalMediaRepository.songFromUri(context, uri)
        title = song.title
        artists = song.artist
            .takeUnless { it.isBlank() || it.equals("Unknown Artist", true) }
            .orEmpty()
        duration = song.durationText
        cover = song.thumbnailUrl
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) pickedCover = it
    }

    MetadataEditorFrame(
        title = stringResource(R.string.add_local_file),
        onDismiss = onDismiss,
        // Não há versão sua para restaurar: é a primeira vez desta linha.
        onRestore = {},
        showRestore = false,
        saveEnabled = !saving,
        onSave = {
            val names = artists.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (title.isBlank()) return@MetadataEditorFrame
            saving = true
            scope.launch {
                // A capa escolhida (ou a embutida) vira arquivo do app,
                // no mesmo canto e no mesmo tamanho da capa de álbum.
                val source = pickedCover ?: cover?.let(Uri::parse)
                val saved = source?.let { CoverStore.import(context, "local:$id", it) }
                saving = false
                onSave(
                    LocalTrack(
                        id = id,
                        albumId = albumId,
                        albumTitle = albumTitle,
                        uri = uri.toString(),
                        path = null,
                        title = title.trim(),
                        artists = names.map { ArtistRef(it) },
                        number = number.toIntOrNull()?.clampPosition() ?: position,
                        durationText = duration,
                        cover = saved ?: cover,
                        addedAt = System.currentTimeMillis(),
                    ),
                )
            }
        },
    ) {
        MetadataField(stringResource(R.string.metadata_title), title, { title = it })
        MetadataField(
            label = stringResource(R.string.metadata_artists),
            value = artists,
            onValueChange = { artists = it },
        )
        MetadataField(
            label = stringResource(R.string.local_track_position),
            value = number,
            onValueChange = { number = it.filter(Char::isDigit).take(3) },
            hint = stringResource(R.string.metadata_number_hint),
            keyboardType = KeyboardType.Number,
        )
        Text(
            text = stringResource(R.string.metadata_cover),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val shown = pickedCover?.toString() ?: cover
                if (shown != null) {
                    AsyncImage(
                        model = shown,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
            TextButton(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            ) {
                Text(stringResource(R.string.metadata_choose_cover))
            }
        }
    }
}
