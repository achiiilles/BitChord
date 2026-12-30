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
import com.music.bitchord.data.model.creditedArtistsOf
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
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
import coil3.compose.AsyncImagePainter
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.graphics.luminance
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
import com.music.bitchord.data.AppleArtistPhotos
import com.music.bitchord.data.LocalMediaRepository
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.metadata.LocalTrack
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.BrowseItem
import kotlinx.coroutines.delay
import java.util.UUID
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.rotate
import com.music.bitchord.data.metadata.MetadataExtras
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.metadata.ReleaseTypes
import com.music.bitchord.ui.theme.AccentRed
import com.music.bitchord.ui.theme.ArtworkPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import dev.chrisbanes.haze.HazeState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics

// A TELA ---------------------------------------------------------------------

/** A curva do app (ease-in-out do iOS) para as trocas desta tela. */
private val EDITOR_EASE = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

// ACABAMENTO COMPARTILHADO ----------------------------------------------------

/** "Reduzir animação" dos Ajustes, lido como na página de informações do álbum. */
@Composable
private fun rememberReduceMotion(): Boolean {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    return reduceMotion
}

/** A duração de uma animação desta tela: zero com "reduzir animação" ligado. */
private fun editorMs(reduceMotion: Boolean, ms: Int): Int = if (reduceMotion) 0 else ms

/**
 * A resposta de pressão dos botões e cápsulas: encolhe para [scale] (e/ou cai
 * para [pressedAlpha] nas linhas de largura toda) na mola 0,7/500, sem o
 * ripple do Material — o mesmo espírito do infoField da edição do álbum
 * (alfa 0,60 sem ripple) e da capa da página do álbum (escala sem ripple).
 * O papel de acessibilidade continua declarado no clique. Com "reduzir
 * animação", a resposta é imediata, sem mola.
 */
@Composable
private fun Modifier.editorPressable(
    scale: Float = 0.96f,
    pressedAlpha: Float = 1f,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotion()
    val pressSpec: AnimationSpec<Float> = if (reduceMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.7f, stiffness = 500f)
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) scale else 1f,
        animationSpec = pressSpec,
        label = "editorPressScale",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) pressedAlpha else 1f,
        animationSpec = pressSpec,
        label = "editorPressAlpha",
    )
    return this
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
            alpha = pressAlpha
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            role = role,
            onClick = onClick,
        )
}

/**
 * Rola até o campo quando ele ganha foco, para o teclado não cobrir os campos
 * de baixo: o mesmo par de olhadas (80/240ms, com o teclado subindo animado)
 * dos campos da edição do álbum. Vale também para o foco que o erro de
 * título vazio pede, porque ele passa pelo mesmo onFocusChanged.
 */
@Composable
private fun Modifier.editorBringIntoViewOnFocus(): Modifier {
    val bring = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(bring)
        .onFocusChanged { state ->
            if (state.isFocused) {
                scope.launch {
                    delay(80)
                    bring.bringIntoView()
                    delay(240)
                    bring.bringIntoView()
                }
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
    /**
     * #229: a herança do álbum em ordem: capa editada do álbum -> miniatura
     * da faixa -> capa do cabeçalho da página. Sem vazio e sem repetir.
     */
    private val albumCoverChain: List<String> = emptyList(),
) {
    val originalNames: List<String> = originalArtists.map { it.name }

    var title by mutableStateOf(initial?.title ?: originalTitle)
    var artists by mutableStateOf(initial?.artists ?: originalArtists)
    var number by mutableStateOf(
        initial?.number?.toString() ?: originalNumber?.toString().orEmpty(),
    )
    var explicit by mutableStateOf(initial?.explicit ?: originalExplicit ?: false)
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

    /**
     * #229: todas as fontes da capa em ordem de prioridade, para o
     * TrackCoverRow tentar uma depois da outra: a foto escolhida nesta sessão,
     * a capa salva da faixa e a herança do álbum (capa editada do álbum ->
     * miniatura da faixa -> capa do cabeçalho da página). Fonte em branco não
     * entra e URL repetida só aparece uma vez.
     */
    val coverSources: List<String>
        get() = (
            listOfNotNull(
                picked?.toString()?.takeIf { it.isNotBlank() },
                initial?.cover?.takeIf { it.isNotBlank() },
            ) + albumCoverChain
        ).distinct()

    /** O Título é o único campo obrigatório desta tela. */
    val titleMissing: Boolean get() = title.isBlank()

    /**
     * O Nº só é inválido quando foi escrito: vazio quer dizer "a posição da
     * tracklist vale", como o campo avisa embaixo dele.
     */
    val numberInvalid: Boolean
        get() = number.trim().isNotEmpty() &&
            (number.trim().toIntOrNull() ?: 0) !in 1..999

    /** O que o check precisa: nada de Título nem de Nº errado. */
    val canSave: Boolean get() = !titleMissing && !numberInvalid

    val dirty: Boolean
        get() =
            picked != null ||
                title.trim() != originalTitle.trim() ||
                artists.map { it.name } != originalNames ||
                number.trim() != (originalNumber?.toString() ?: "") ||
                explicit != (originalExplicit ?: false) ||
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
            lyrics = initial?.lyrics,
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
        picked = null
        saveAttempted = false
    }
}

/**
 * O rascunho de uma abertura do editor. Um por entrada na pilha: a chave é o
 * videoId, então o rascunho é lido uma vez, quando a página abre, e não é
 * recriado a cada composição.
 */
@Composable
fun trackEditDraftOf(
    song: Song,
    albumId: String? = null,
    albumCover: String? = null,
): TrackEditDraft = remember(song.videoId) {
    val initial = MetadataOverrides.trackEdit(song.videoId)
    // A capa efetiva da faixa, a mesma que a página mostra: a edição do
    // álbum vence; sem ela, a miniatura da linha; sem ela, a capa do
    // cabeçalho da página do álbum (a linha de álbum costuma vir sem uma).
    // #213: fonte em branco não conta, e a capa do cabeçalho fica guardada
    // como reserva para quando a escolhida não carregar.
    val album = MetadataOverrides.albumEdit(song.albumId ?: albumId)
    val effectiveAlbumCover = albumCover?.takeIf { it.isNotBlank() }
    val inheritedCover = album?.cover?.takeIf { it.isNotBlank() }
        ?: song.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: effectiveAlbumCover
    TrackEditDraft(
        videoId = song.videoId,
        initial = initial,
        originalTitle = initial?.originalTitle ?: song.title,
        originalArtist = initial?.originalArtist ?: song.artist,
        originalArtists = initial?.originalArtists
            ?: creditedArtistsOf(song).map { EditArtist(it.name, it.browseId) },
        originalNumber = initial?.originalNumber ?: song.trackNumber,
        originalCover = initial?.originalCover?.takeIf { it.isNotBlank() } ?: inheritedCover,
        originalExplicit = song.isExplicit,
        currentAlbum = song.albumName,
        currentAlbumId = song.albumId,
        durationMs = song.durationMillis(),
        // #229: a herança do álbum em ordem, sem vazio e sem repetir:
        // capa editada do álbum -> miniatura da faixa -> capa do cabeçalho.
        albumCoverChain = listOfNotNull(
            album?.cover?.takeIf { it.isNotBlank() },
            song.thumbnailUrl?.takeIf { it.isNotBlank() },
            effectiveAlbumCover,
        ).distinct(),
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

/** A folga entre a capa e a coluna de texto ao lado dela. */
private val COVER_GAP = 16.dp

/** O respiro entre uma seção e a próxima. */
private val SECTION_GAP = 24.dp

/** O alvo de toque de uma linha inteira. */
private val ROW_TOUCH = 48.dp

/**
 * O editor da faixa como página, no desenho de 16/12.
 *
 * De cima para baixo: a capa de 120dp com "Toque para trocar" ao lado (e todas
 * as opções dela numa folha), "Informações" com Título, Artistas, Álbum, Nº e
 * Explícito, o "Preencher com o original", o "Restaurar" e o rodapé. Não existe
 * cabeçalho de prévia: título, artista, álbum e número aparecem uma vez, nos
 * campos.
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
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) draft.picked = it
    }
    var coverSheet by remember(draft.videoId) { mutableStateOf(false) }
    var confirmFill by remember(draft.videoId) { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(draft.saveAttempted, draft.titleMissing) {
        if (draft.saveAttempted && draft.titleMissing) titleFocus.requestFocus()
    }

    val barColors = rememberPageBarColors(palette = palette, active = true)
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
            // acusa nada de quem ainda não terminou de escrever. A folga de
            // cima agora é a da barra (16dp no artworkListPadding); o 4dp
            // antigo saiu para a capa começar na mesma linha das outras telas.
            AnimatedVisibility(
                visible = draft.saveAttempted && !draft.canSave,
                enter = expandVertically(
                    animationSpec = tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE),
                    expandFrom = Alignment.Top,
                ) + fadeIn(tween(editorMs(reduceMotion, 160))),
                exit = shrinkVertically(
                    animationSpec = tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(tween(editorMs(reduceMotion, 160))),
            ) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    TrackSaveError(draft)
                    Spacer(Modifier.height(10.dp))
                }
            }
            TrackCoverRow(
                sources = draft.coverSources,
                onOpen = { coverSheet = true },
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
                focusRequester = titleFocus,
            )
            ArtistsField(colors = barColors, artists = draft.artists, onChange = { draft.artists = it })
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
            TrackToggleRow(
                label = stringResource(R.string.metadata_explicit),
                checked = draft.explicit,
                onCheckedChange = { draft.explicit = it },
                last = true,
            )
            Spacer(Modifier.height(8.dp))
            TrackFillOriginalButton(
                colors = barColors,
                onClick = {
                    if (draft.dirty) confirmFill = true else draft.fillOriginal()
                },
            )
            Spacer(Modifier.height(10.dp))
            TrackFooterNote(stringResource(R.string.metadata_priority_note))
            if (draft.hasSavedEdit) {
                Spacer(Modifier.height(20.dp))
                TextButton(
                    onClick = {
                        haptics.play(Haptic.Tap)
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
            Spacer(Modifier.height(30.dp))
        }

        // ---- a folha da capa ----
        if (coverSheet) {
            TrackSheet(
                title = stringResource(R.string.metadata_cover),
                colors = barColors,
                onDone = { coverSheet = false },
                onDismiss = { coverSheet = false },
            ) {
                TrackSheetAction(stringResource(R.string.metadata_choose_cover)) {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.metadata_cover_resolution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // 2000 para a capa em 3:4 de largura toda: 1000 era ampliada.
                listOf(2000, 1000, 600, 300).forEach { side ->
                    TrackSheetCheck(
                        label = stringResource(R.string.metadata_cover_resolution_value, side),
                        selected = draft.maxSide == side,
                        onClick = { draft.extras = draft.extras.copy(coverMaxSide = side) },
                    )
                }
                EditorNote(stringResource(R.string.metadata_cover_resolution_hint))
            }
        }
    }

    // ---- "Trocar pelo original?" antes de preencher com o original ----
    AnimatedVisibility(
        visible = confirmFill,
        enter = fadeIn(tween(editorMs(reduceMotion, 180))),
        exit = fadeOut(tween(editorMs(reduceMotion, 160))),
    ) {
        TrackFillOriginalAlert(
            palette = palette,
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
private fun TrackCoverRow(
    sources: List<String>,
    onOpen: () -> Unit,
) {
    // #229: as fontes chegam em ordem (foto escolhida / capa da faixa / capa
    // editada do álbum / miniatura da faixa / capa do cabeçalho), sem vazio
    // nem repetida. A que falha sai da frente e a próxima entra; se todas
    // falharem, fica o ícone de reserva, nunca o quadrado liso.
    var failed by remember(sources) { mutableStateOf(emptySet<String>()) }
    val shown = sources.firstOrNull { it !in failed }
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .editorPressable(scale = 0.96f) {
                haptics.play(Haptic.Tap)
                onOpen()
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(COVER_THUMB)
                .clip(SLEEVE_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            // #229: o mesmo ícone de reserva das outras páginas, por baixo:
            // enquanto a capa carrega, ou se nenhuma fonte carregar, o
            // quadrado mostra o símbolo da música em vez de ficar liso.
            CoverPlaceholder(
                icon = SfIcons.MusicNote,
                base = MaterialTheme.colorScheme.surfaceVariant,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.matchParentSize(),
            )
            // #163 (item 15): a miniatura cruza em 200ms quando a capa troca.
            Crossfade(
                targetState = shown,
                animationSpec = tween(editorMs(reduceMotion, 200)),
                label = "trackCoverCrossfade",
                modifier = Modifier.fillMaxSize(),
            ) { url ->
                if (url != null) {
                    val source = url
                    AsyncImage(
                        // #229: a mesma URL (720px) que o cabeçalho da página
                        // do álbum pede, pelo mesmo loader do app; file:// de
                        // capa editada passa igual.
                        model = source.artworkAt(HEADER_ART_PX),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onState = { state ->
                            if (state is AsyncImagePainter.State.Error) {
                                failed = failed + source
                            }
                        },
                        // #229: fillMaxSize, NUNCA matchParentSize. Dentro do
                        // Crossfade o conteúdo mora num Box que ele mesmo mede;
                        // um filho matchParentSize deixa esse Box em 0x0 — era
                        // isso que fazia a capa não aparecer em nenhuma faixa.
                        modifier = Modifier.fillMaxSize(),
                    )
                }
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

/** O cabeçalho de uma seção: o mesmo peso dos Ajustes, em Title Case. */
@Composable
private fun TrackSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        // O cinza da página: neste esquema, onSurfaceVariant é o
        // palette.onBackgroundVariant (mapeado no TrackEditorPage).
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val reduceMotion = rememberReduceMotion()
    val focusLine by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(editorMs(reduceMotion, 160)),
        label = "trackFieldFocus",
    )
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 10.dp),
        )
        val primaryColor = MaterialTheme.colorScheme.primary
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
                .padding(top = 2.dp)
                .then(
                    if (focusRequester != null) {
                        Modifier.focusRequester(focusRequester)
                    } else {
                        Modifier
                    },
                )
                .editorBringIntoViewOnFocus()
                .onFocusChanged { focused = it.isFocused }
                .drawBehind {
                    // #163 (item 13): o mesmo fio de foco do título da página
                    // de informações, 1dp, 160ms, na cor da página.
                    val stroke = 1.dp.toPx()
                    val alpha = focusLine * 0.30f
                    if (alpha > 0.001f) {
                        val y = size.height - stroke / 2f
                        drawLine(
                            color = primaryColor.copy(alpha = alpha),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = stroke,
                        )
                    }
                }
                // O respiro entre o texto e a linha, como no título do álbum:
                // o padding fica DEPOIS do fio (por dentro dele), então a
                // linha desce junto com o fim do campo.
                .padding(bottom = 6.dp),
            decorationBox = { inner ->
                if (value.isEmpty() && hint != null) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            },
        )
        AnimatedVisibility(
            visible = error != null,
            enter = expandVertically(
                animationSpec = tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(editorMs(reduceMotion, 160))),
            exit = shrinkVertically(
                animationSpec = tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(editorMs(reduceMotion, 160))),
        ) {
            val message = error
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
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
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = value.ifBlank { stringResource(R.string.metadata_optional) },
            style = MaterialTheme.typography.bodyLarge,
            color = if (value.isBlank()) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
        )
    }
    EditorDivider()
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
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        // O azul é o padrão do app inteiro e fica. O toque já vibra dentro
        // do IosSwitch (ToggleOn/ToggleOff ao trocar): nada a somar aqui,
        // senão o interruptor vibraria duas vezes.
        IosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            checkedColor = SELECTED_TAB_BLUE,
        )
    }
    if (!last) EditorDivider()
}

// #214: O MATERIAL DO CHROME NOS CONTROLES DO EDITOR --------------------------

/**
 * #214: o material do chrome da página nos controles do editor que ficam
 * sobre o fundo liso: a cápsula do artista, o "Preencher com o original" e o
 * check da folha da capa. Atrás deles só há a cor chapada da página (a folha
 * é janela opaca), sem conteúdo para desfocar: por isso o BlurTint entra como
 * o contêiner a 0,32 + o fio, sem Haze, e o LiquidGlass como o vidro + o véu
 * de 15%, sobre o próprio controle - a receita do alerta (albumAlertPanel).
 */
@Composable
private fun Modifier.editorChromeSurface(
    shape: CornerBasedShape,
    colors: PageBarColors,
    inSolid: Boolean = true,
): Modifier {
    val paint = rememberPageBarPaint()
    return when {
        paint == PageBarPaint.LiquidGlass -> this
            .liquidGlass(shape = shape)
            .background(colors.container.copy(alpha = ALERT_LIQUID_GLASS_VEIL_ALPHA), shape)
            .clip(shape)
        paint == PageBarPaint.BlurTint -> this
            .clip(shape)
            .background(colors.container.copy(alpha = PAGE_BAR_BLUR_TINT_ALPHA), shape)
            .border(colors.edgeWidth, colors.edge, shape)
        inSolid -> this
            .clip(shape)
            .background(colors.container, shape)
            .border(colors.edgeWidth, colors.edge, shape)
        else -> this
    }
}

/** "Preencher com o original" em contorno, no fim do grupo. */
@Composable
private fun TrackFillOriginalButton(colors: PageBarColors, onClick: () -> Unit) {
    val shape = RoundedCornerShape(percent = 50)
    val haptics = rememberHaptics()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .editorChromeSurface(shape = shape, colors = colors)
            .editorPressable(scale = 0.96f) {
                haptics.play(Haptic.Tap)
                onClick()
            },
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
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        )
    }
}

// AS FOLHAS DO EDITOR ----------------------------------------------------------

/** A faixa da barrinha: 12dp, a mesma da InfoSheet. */
private val TRACK_SHEET_DRAG_BAND = 12.dp
private val TRACK_SHEET_DRAG_BAR_WIDTH = 36.dp
private val TRACK_SHEET_DRAG_BAR_HEIGHT = 3.dp
private const val TRACK_SHEET_DRAG_BAR_ALPHA = 0.26f

/** O check do canto: alvo de 44dp; glifo proporcional ao título da folha (#232). */
private val TRACK_SHEET_CHECK_TARGET = 44.dp
private val TRACK_SHEET_CHECK_SIZE = 22.dp

/** O fio da folha: o mesmo do mini player na página de álbum (PageBarColors.kt). */
private val TRACK_SHEET_EDGE_WIDTH = 1.dp
private const val TRACK_SHEET_EDGE_ALPHA_DARK = 0.14f
private const val TRACK_SHEET_EDGE_ALPHA_LIGHT = 0.10f

/** O canto da folha (BottomSheetDefaults.ExpandedShape): 28dp em cima. */
private val TRACK_SHEET_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** A casca de uma folha do editor: barrinha, título, check e o conteúdo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackSheet(
    title: String,
    colors: PageBarColors,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val edge = if (dark) {
        Color.White.copy(alpha = TRACK_SHEET_EDGE_ALPHA_DARK)
    } else {
        MaterialTheme.colorScheme.onBackground.copy(alpha = TRACK_SHEET_EDGE_ALPHA_LIGHT)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = TRACK_SHEET_SHAPE,
        containerColor = MaterialTheme.colorScheme.background,
        // O inset de baixo entra no Column. O fio fica só na volta de cima.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        // Sem a barrinha do Material: ela desce para dentro do Column, e o
        // fio passa a começar no topo da folha. Quem arrasta é a folha.
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetTopEdge(TRACK_SHEET_EDGE_WIDTH, edge, TRACK_SHEET_SHAPE)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .imePadding()
                .padding(start = EDITOR_GUTTER, end = EDITOR_GUTTER, bottom = 22.dp),
        ) {
            // A barrinha: 12dp de faixa, como na InfoSheet.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TRACK_SHEET_DRAG_BAND),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(
                            width = TRACK_SHEET_DRAG_BAR_WIDTH,
                            height = TRACK_SHEET_DRAG_BAR_HEIGHT,
                        )
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.onBackground.copy(
                                alpha = TRACK_SHEET_DRAG_BAR_ALPHA,
                            ),
                        ),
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
                // #232: alvo de 44dp, glifo de 22dp na linha do título.
                IconButton(
                    // #163 (item 15): a folha desce antes de fechar, como o resto do app.
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            runCatching { sheetState.hide() }
                            onDone()
                        }
                    },
                    modifier = Modifier
                        .size(TRACK_SHEET_CHECK_TARGET)
                        .editorChromeSurface(shape = CircleShape, colors = colors, inSolid = false),
                ) {
                    Icon(
                        SfIcons.Check,
                        contentDescription = stringResource(R.string.metadata_save),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(TRACK_SHEET_CHECK_SIZE),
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
    val haptics = rememberHaptics()
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .clip(RoundedCornerShape(8.dp))
            .editorPressable(scale = 1f, pressedAlpha = 0.60f) {
                haptics.play(Haptic.Tap)
                onClick()
            }
            .padding(vertical = 12.dp),
    )
}

/** Uma escolha da folha, com o check no que está valendo. */
@Composable
private fun TrackSheetCheck(label: String, selected: Boolean, onClick: () -> Unit) {
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val checkAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(editorMs(reduceMotion, 160), easing = EDITOR_EASE),
        label = "sheetCheckAlpha",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.8f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.85f, stiffness = 380f)
        },
        label = "sheetCheckScale",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .editorPressable(scale = 1f, pressedAlpha = 0.60f) {
                // Só quando a escolha muda: tocar no que já vale não vibra.
                if (!selected) haptics.play(Haptic.Select)
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        // #163 (item 15): o check ocupa o mesmo lugar sempre e acende por
        // fade + escala; a linha não pula.
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            Icon(
                SfIcons.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        alpha = checkAlpha
                        scaleX = checkScale
                        scaleY = checkScale
                    },
            )
        }
    }
}

// #172: O ALERTA DE DESCARTAR COM O MATERIAL DA PÁGINA ------------------------

/**
 * O raio do alerta de descartar: 22dp contínuos. Proporcional à folha (28dp
 * numa tela de 360dp: 22/270 ≈ 28/360), acima dos 14dp de antes e abaixo dos
 * 28dp da folha e dos 30dp dos menus (IosMenuShape); contínuo como os menus,
 * para o canto ter a mesma curva. Não vira pílula.
 */
internal val ALERT_DISCARD_SHAPE: CornerBasedShape = RoundedCornerShape(22.dp).continuous()

/** O vermelho fixo da ação destrutiva (o do iOS): #FF453A no escuro, #FF3B30 no claro. */
private val ALERT_DESTRUCTIVE_RED_DARK = Color(0xFFFF453A)
private val ALERT_DESTRUCTIVE_RED_LIGHT = Color(0xFFFF3B30)

/** O véu do vidro líquido no alerta: o mesmo 15% do painel dos menus (#137). */
private const val ALERT_LIQUID_GLASS_VEIL_ALPHA = 0.15f

/** O vermelho da ação destrutiva, pelo tema em vigor. */
@Composable
internal fun alertDestructiveRed(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        ALERT_DESTRUCTIVE_RED_DARK
    } else {
        ALERT_DESTRUCTIVE_RED_LIGHT
    }

/**
 * O material do alerta de descartar, o mesmo do mini player, da barra, dos
 * botões do topo e dos menus, conforme o aparelho e o modo ligado:
 * - Solid (Android 11 ou desfoque reduzido): o contêiner da página, sólido,
 *   e o fio de 1dp.
 * - BlurTint (Android 12+ com o desfoque): o frost da página (pageGlassFrost),
 *   o contêiner a 0,32 por cima (PAGE_BAR_BLUR_TINT_ALPHA) e o mesmo fio.
 * - LiquidGlass (Android 12+ com o vidro líquido): o vidro puro, sem contêiner
 *   nem fio da página, com o véu de 15% do contêiner para o texto legível.
 */
@Composable
internal fun Modifier.albumAlertPanel(
    shape: CornerBasedShape,
    colors: PageBarColors,
    hazeState: HazeState?,
): Modifier {
    val paint = rememberPageBarPaint()
    val haze = hazeState
    return when {
        paint == PageBarPaint.LiquidGlass -> this
            .liquidGlass(shape = shape)
            .background(colors.container.copy(alpha = ALERT_LIQUID_GLASS_VEIL_ALPHA), shape)
            .clip(shape)
        paint == PageBarPaint.BlurTint && haze != null -> this
            .clip(shape)
            .optimizedHazeEffect(state = haze, style = pageGlassFrost(colors.container))
            .background(colors.container.copy(alpha = PAGE_BAR_BLUR_TINT_ALPHA), shape)
            .border(colors.edgeWidth, colors.edge, shape)
        else -> this
            .clip(shape)
            .background(colors.container, shape)
            .border(colors.edgeWidth, colors.edge, shape)
    }
}

/** "Descartar alterações?" do editor da faixa: Descartar ou Salvar. */
@Composable
fun TrackDiscardAlert(
    palette: ArtworkPalette,
    hazeState: HazeState?,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
) {
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val cardScale = remember { Animatable(0.92f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            cardScale.snapTo(1f)
        } else {
            cardScale.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 380f))
        }
    }
    val colors = rememberPageBarColors(palette = palette, active = true)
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
        // #172: "Descartar" no vermelho fixo do tema (não puxa a capa) e
        // "Salvar" na cor de destaque da página, a do texto do mini player e
        // dos botões (#170). O esquema vale só para o conteúdo deste alerta.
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
                    onClick = {
                        haptics.play(Haptic.Tap)
                        onDiscard()
                    },
                )
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.metadata_save),
                    emphasised = true,
                    onClick = {
                        haptics.play(Haptic.Select)
                        onSave()
                    },
                )
            }
        }
    }
}

/** "Trocar pelo original?" — só aparece quando há edição para perder. */
@Composable
private fun TrackFillOriginalAlert(
    palette: ArtworkPalette,
    onFill: () -> Unit,
    onKeep: () -> Unit,
    hazeState: HazeState? = null,
) {
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val cardScale = remember { Animatable(0.92f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            cardScale.snapTo(1f)
        } else {
            cardScale.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 380f))
        }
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
                    onClick = {
                        haptics.play(Haptic.Select)
                        onFill()
                    },
                )
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.cancel),
                    emphasised = false,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        onKeep()
                    },
                )
            }
        }
    }
}


/** Os artistas da faixa: as cápsulas e a busca, no molde do editor de antes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistsField(
    colors: PageBarColors,
    artists: List<EditArtist>,
    onChange: (List<EditArtist>) -> Unit,
    last: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<BrowseItem>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var answered by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var adding by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val focus = remember { FocusRequester() }
    LaunchedEffect(adding) { if (adding) focus.requestFocus() }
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
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(
            text = stringResource(R.string.metadata_artists),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = if (artists.isNotEmpty() || !adding) 6.dp else 0.dp,
                    bottom = if (!adding) 10.dp else 0.dp,
                )
                .animateContentSize(
                    animationSpec = if (reduceMotion) {
                        snap()
                    } else {
                        spring(dampingRatio = 0.85f, stiffness = 380f)
                    },
                ),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            artists.forEachIndexed { index, artist ->
                key(artist.name) {
                    AnimatedVisibility(
                        visibleState = remember {
                            MutableTransitionState(false).apply { targetState = true }
                        },
                        enter = fadeIn(tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE)) +
                            scaleIn(
                                initialScale = if (reduceMotion) 1f else 0.9f,
                                animationSpec = if (reduceMotion) {
                                    snap()
                                } else {
                                    spring(dampingRatio = 0.85f, stiffness = 380f)
                                },
                            ),
                    ) {
                        ArtistChip(
                            colors = colors,
                            artist = artist,
                            photo = artist.photo ?: photos[artist.name],
                            onRemove = { onChange(artists.filterIndexed { i, _ -> i != index }) },
                        )
                    }
                }
            }
            key("add_artist") {
                AnimatedVisibility(
                    visible = !adding,
                    enter = fadeIn(tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE)) +
                        scaleIn(
                            initialScale = if (reduceMotion) 1f else 0.9f,
                            animationSpec = if (reduceMotion) {
                                snap()
                            } else {
                                spring(dampingRatio = 0.85f, stiffness = 380f)
                            },
                        ),
                    exit = fadeOut(tween(editorMs(reduceMotion, 140), easing = EDITOR_EASE)),
                ) {
                    AddArtistChip(colors = colors, onClick = { adding = true })
                }
            }
        }
        if (adding) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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
                        .weight(1f)
                        .focusRequester(focus)
                        .editorBringIntoViewOnFocus()
                        .padding(vertical = 4.dp),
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
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .editorPressable(scale = 1f, pressedAlpha = 0.60f) {
                            haptics.play(Haptic.Tap)
                            query = ""
                            results = emptyList()
                            answered = false
                            adding = false
                        }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                )
            }
            val options = results.filter { row -> artists.none { it.browseId == row.browseId } }
            AnimatedVisibility(
                visible = searching || (answered && options.isEmpty()),
                enter = fadeIn(tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE)),
                exit = fadeOut(tween(editorMs(reduceMotion, 140), easing = EDITOR_EASE)),
            ) {
                if (searching) {
                    ArtistSearchNote(stringResource(R.string.metadata_artist_searching))
                } else if (answered && options.isEmpty()) {
                    ArtistSearchNote(stringResource(R.string.metadata_artist_none))
                }
            }
            val shownOptions = options.take(MAX_ARTIST_RESULTS)
            AnimatedVisibility(
                visible = shownOptions.isNotEmpty(),
                enter = fadeIn(tween(editorMs(reduceMotion, 180), easing = EDITOR_EASE)),
                exit = fadeOut(tween(editorMs(reduceMotion, 140), easing = EDITOR_EASE)),
            ) {
                Column {
                    shownOptions.forEach { item ->
                        ArtistResultRow(item = item) {
                            onChange(artists + EditArtist(item.title, item.browseId, item.thumbnailUrl))
                            query = ""
                            results = emptyList()
                            answered = false
                            adding = false
                        }
                    }
                }
            }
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
    val haptics = rememberHaptics()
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
            IconButton(
                onClick = {
                    haptics.play(Haptic.Tap)
                    onDismiss()
                },
            ) {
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
                        haptics.play(Haptic.Tap)
                        focusManager.clearFocus()
                        onRestore()
                    },
                ) {
                    Text(stringResource(R.string.metadata_restore))
                }
            }
            Button(
                onClick = {
                    haptics.play(Haptic.Select)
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
            modifier = Modifier
                .fillMaxWidth()
                .editorBringIntoViewOnFocus(),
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

/** #232: a altura das duas cápsulas de artista (24dp do avatar + 3+3 do fio). */
// A altura da cápsula do artista: o botão de remover (28dp) mais o
// padding de 3+3. O "Adicionar artista" acompanha para as duas terem a
// mesma espessura.
private val ARTIST_CHIP_HEIGHT = 34.dp

/** A cápsula de um artista já na faixa: foto, nome e o x que o tira. */
@Composable
private fun ArtistChip(
    colors: PageBarColors,
    artist: EditArtist,
    photo: String?,
    onRemove: () -> Unit,
) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .heightIn(min = ARTIST_CHIP_HEIGHT)
            .widthIn(max = 220.dp)
            .editorChromeSurface(shape = RoundedCornerShape(percent = 50), colors = colors)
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
                .size(28.dp)
                .clip(CircleShape)
                .editorPressable(scale = 0.94f) {
                    haptics.play(Haptic.Tap)
                    onRemove()
                },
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

/** #217: o "＋ Adicionar artista" como uma cápsula na mesma linha dos artistas. */
@Composable
private fun AddArtistChip(colors: PageBarColors, onClick: () -> Unit) {
    val shape = RoundedCornerShape(percent = 50)
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .heightIn(min = ARTIST_CHIP_HEIGHT)
            .editorChromeSurface(shape = shape, colors = colors)
            .clip(shape)
            .editorPressable(scale = 0.95f) {
                haptics.play(Haptic.Tap)
                onClick()
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.metadata_add_artist),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

/** Uma linha da busca: a foto do artista e o nome; o toque escolhe. */
@Composable
internal fun ArtistResultRow(item: BrowseItem, onPick: () -> Unit) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .editorPressable(scale = 1f, pressedAlpha = 0.60f) {
                haptics.play(Haptic.Select)
                onPick()
            }
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ArtistAvatar(name = item.title, photo = item.thumbnailUrl, side = 26.dp)
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                lineHeight = 20.sp,
            ),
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
                model = AppleArtistPhotos.portraitUrl(photo),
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
        modifier = Modifier.padding(top = 2.dp),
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
    val haptics = rememberHaptics()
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
                    haptics.play(Haptic.Tap)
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
