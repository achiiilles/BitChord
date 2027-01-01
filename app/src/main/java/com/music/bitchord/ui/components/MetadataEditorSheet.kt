package com.music.bitchord.ui.components

import android.content.Context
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.music.bitchord.R
import com.music.bitchord.data.metadata.AlbumDiscs
import com.music.bitchord.data.metadata.CoverStore
import com.music.bitchord.download.Downloads
import com.music.bitchord.download.OfflineAlbums
import java.io.File
import com.music.bitchord.data.metadata.TrackEdit
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.artworkAt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.metadata.LocalTrack
import com.music.bitchord.data.model.ArtistRef
import kotlinx.coroutines.delay
import java.util.UUID
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import com.music.bitchord.data.metadata.MetadataExtras
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.ui.theme.AccentRed
import com.music.bitchord.ui.theme.ArtworkPalette
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState

// IMPORTAÇÃO SEGURA DA CAPA MANUAL -------------------------------------------
//
// Importar direto no destino apagava a capa anterior antes de a nova
// pousar: o CoverStore limpa os formatos antigos e só depois renomeia o
// temporário dele, então uma falha no meio (arquivo ilegível, disco
// cheio, rename recusado) deixava o álbum/faixa sem capa nenhuma e o
// salvar seguia como se nada tivesse acontecido. Aqui a foto/vídeo novo
// importa para uma chave temporária, é conferido no disco, e só então
// troca com o destino — a anterior fica intacta até a nova estar pronta,
// e falha devolve null para quem chamou avisar e manter o rascunho.

/** Importa a foto para uma chave temporária; null sem tocar na capa atual. */
internal suspend fun importCoverToTemp(
    context: Context,
    key: String,
    uri: Uri,
    maxSide: Int = 2000,
    preserveOriginal: Boolean = false,
): File? {
    val tempKey = "$key#pending-${System.nanoTime()}"
    val imported = CoverStore.import(
        context,
        tempKey,
        uri,
        maxSide = maxSide,
        preserveOriginal = preserveOriginal,
    ) ?: return null
    val file = Uri.parse(imported).path?.let { File(it) }
    return file?.takeIf { it.isFile && it.length() > 0L }
        ?: run {
            file?.delete()
            null
        }
}

/** Importa o vídeo para uma chave temporária; null sem tocar no atual. */
internal suspend fun importVideoToTemp(
    context: Context,
    albumId: String,
    uri: Uri,
): File? {
    val tempKey = "$albumId#pending-${System.nanoTime()}"
    val imported = CoverStore.importVideo(context, tempKey, uri) ?: return null
    val file = Uri.parse(imported).path?.let { File(it) }
    return file?.takeIf { it.isFile && it.length() > 0L }
        ?: run {
            file?.delete()
            null
        }
}

/**
 * Troca o arquivo temporário já importado com o destino da capa de
 * [key], no formato dele, e limpa os outros formatos antigos só depois
 * de a nova pousar. Devolve o `file://` final ou null (a anterior fica).
 */
internal suspend fun swapImportedCover(
    context: Context,
    key: String,
    temporary: File,
): String? = withContext(Dispatchers.IO) {
    val base = CoverStore.fileFor(context, key)
    val extension = temporary.extension.ifBlank { "jpg" }
    val dest = File(
        base.parentFile,
        base.nameWithoutExtension + "." + extension,
    )
    if (!swapIntoPlace(temporary, dest)) return@withContext null
    base.parentFile?.listFiles()?.forEach { file ->
        if (file.name.startsWith(base.nameWithoutExtension + ".") &&
            file != dest &&
            ".backup-" !in file.name &&
            ".part-" !in file.name &&
            ".old-" !in file.name
        ) {
            file.delete()
        }
    }
    "file://${dest.absolutePath}"
}

/** O mesmo para o vídeo da capa animada manual do álbum. */
internal suspend fun swapImportedVideo(
    context: Context,
    albumId: String,
    temporary: File,
): String? = withContext(Dispatchers.IO) {
    val dest = CoverStore.videoFileFor(context, albumId)
    if (!swapIntoPlace(temporary, dest)) return@withContext null
    "file://${dest.absolutePath}"
}

/** Temporário + troca numa chamada só, para quem só tem a foto. */
internal suspend fun importCoverSafely(
    context: Context,
    key: String,
    uri: Uri,
    maxSide: Int = 2000,
    preserveOriginal: Boolean = false,
): String? {
    val temporary = importCoverToTemp(
        context,
        key,
        uri,
        maxSide = maxSide,
        preserveOriginal = preserveOriginal,
    ) ?: return null
    val swapped = swapImportedCover(context, key, temporary)
    if (swapped == null) temporary.delete()
    return swapped
}

/**
 * Põe [temporary] em [dest] sem deixar o destino vazio no meio: copia
 * para um irmão temporário completo, guarda o anterior ao lado, renomeia
 * o novo para o lugar e só então apaga o anterior. Qualquer falha antes
 * da troca deixa [dest] como estava.
 */
private fun swapIntoPlace(temporary: File, dest: File): Boolean {
    val directory = dest.parentFile ?: return false
    directory.mkdirs()
    val part = File(directory, dest.name + ".part-" + System.nanoTime())
    val copied = runCatching {
        temporary.inputStream().use { input ->
            part.outputStream().use { output -> input.copyTo(output) }
        }
    }.getOrDefault(-1L)
    if (copied <= 0L || part.length() != temporary.length()) {
        part.delete()
        return false
    }
    val previous = if (dest.isFile) {
        File(directory, dest.name + ".old-" + System.nanoTime())
    } else {
        null
    }
    if (previous != null && !dest.renameTo(previous)) {
        part.delete()
        return false
    }
    val landed = part.renameTo(dest) || runCatching {
        part.copyTo(dest, overwrite = true)
        part.delete()
        dest.isFile && dest.length() == temporary.length()
    }.getOrDefault(false)
    if (!landed) {
        dest.delete()
        previous?.renameTo(dest)
        part.delete()
        return false
    }
    previous?.delete()
    temporary.delete()
    return true
}

/**
 * Retrato dos arquivos de capa/vídeo do álbum antes da troca, para o
 * salvar do editor desfazer a troca se a gravação da edição falhar
 * depois: sem isto, cancelar depois de um Pronto que falhou mostrava a
 * capa nova numa edição que nunca foi salva.
 */
internal class AlbumCoverBackup internal constructor(
    private val copies: List<Pair<File, File>>,
    private val directory: File?,
    private val coverPrefix: String,
    private val videoFile: File,
) {
    /** Volta cada arquivo ao que era, apagando o que a troca pôs no lugar. */
    suspend fun restore() = withContext(Dispatchers.IO) {
        val backups = copies.map { it.first }.toSet()
        // O que a troca criou (inclusive onde não havia nada) sai primeiro;
        // as cópias de segurança ficam para voltar ao lugar delas.
        directory?.listFiles()?.forEach { file ->
            val isCover = file.name.startsWith(coverPrefix) || file == videoFile
            if (isCover && file !in backups) file.delete()
        }
        copies.forEach { (backup, original) ->
            if (backup.isFile) {
                original.delete()
                if (!backup.renameTo(original)) {
                    runCatching { backup.copyTo(original, overwrite = true) }
                    backup.delete()
                }
            }
        }
    }

    /** Salvar deu certo: as cópias de segurança não ficam no aparelho. */
    suspend fun discard() = withContext(Dispatchers.IO) {
        copies.forEach { (backup, _) -> backup.delete() }
    }
}

/** Copia capa (todos os formatos) e vídeo atuais do álbum para o lado. */
internal suspend fun backupAlbumCoverFiles(
    context: Context,
    albumId: String,
): AlbumCoverBackup = withContext(Dispatchers.IO) {
    val base = CoverStore.fileFor(context, albumId)
    val video = CoverStore.videoFileFor(context, albumId)
    val directory = base.parentFile
    val current = buildList {
        directory?.listFiles()?.forEach { file ->
            if (file.name.startsWith(base.nameWithoutExtension + ".") &&
                ".part-" !in file.name && ".old-" !in file.name
            ) {
                add(file)
            }
        }
        if (video.isFile) add(video)
    }
    val stamp = System.nanoTime()
    AlbumCoverBackup(
        copies = current.mapNotNull { original ->
            val backup = File(
                original.parentFile,
                original.name + ".backup-" + stamp,
            )
            runCatching {
                original.copyTo(backup, overwrite = true)
                backup to original
            }.getOrNull()
        },
        directory = directory,
        coverPrefix = base.nameWithoutExtension + ".",
        videoFile = video,
    )
}

/**
 * A cópia local da capa do álbum baixado, conferida no disco: é ela que
 * as tags leem primeiro, sem rede nem cache de imagens. Null sem cópia.
 */
internal fun localAlbumCover(albumId: String?): String? {
    val id = albumId?.takeIf { it.isNotBlank() } ?: return null
    OfflineAlbums.localCoverFor(id)?.let { return it }
    val artwork = Downloads.collections.value[id]?.localArtwork ?: return null
    return when {
        artwork.startsWith("content:") -> artwork
        artwork.startsWith("file:") -> artwork.takeIf {
            File(
                it.removePrefix("file://").removePrefix("file:"),
            ).isFile
        }
        else -> null
    }
}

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
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.editorPressable(
    scale: Float = 0.96f,
    pressedAlpha: Float = 1f,
    role: Role = Role.Button,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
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
        .then(
            // Toque longo só onde ele existe (remover artista): o
            // combinedClickable segura o clique comum depois do
            // longo, então abrir o menu não alterna a linha junto.
            if (onLongClick != null) {
                Modifier.combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    role = role,
                    enabled = enabled,
                    onLongClick = onLongClick,
                    onClick = onClick,
                )
            } else {
                Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = role,
                    enabled = enabled,
                    onClick = onClick,
                )
            },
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
    val originalDisc: Int?,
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
    // O estado salvo com que a página abriu: é contra ele que o "sujo" se
    // mede. Abrir uma faixa já editada sem tocar em nada é abrir limpo — o
    // Pronto apaga e sair não pede confirmação. Comparar com o original do
    // catálogo (como antes) abria toda faixa editada já "suja".
    private val initialTitle: String = initial?.title ?: originalTitle
    // Lista salva vazia não é "sem artista": é edição antiga que não
    // guardou ninguém — o artista atual aparece ao abrir.
    private val initialArtists: List<EditArtist> =
        initial?.artists?.takeIf { it.isNotEmpty() } ?: originalArtists
    private val initialNumber: String =
        (initial?.number ?: originalNumber)?.toString().orEmpty()
    private val initialDisc: String =
        (initial?.disc ?: originalDisc)?.toString().orEmpty()
    private val initialExplicit: Boolean = initial?.explicit ?: originalExplicit ?: false
    private val initialExtras: MetadataExtras = initial?.extras ?: MetadataExtras()

    var title by mutableStateOf(initialTitle)
    var artists by mutableStateOf(initialArtists)
    var number by mutableStateOf(initialNumber)
    var disc by mutableStateOf(initialDisc)
    var explicit by mutableStateOf(initialExplicit)
    var extras by mutableStateOf(initialExtras)

    /** A foto escolhida nesta sessão, ainda não importada. */
    var picked by mutableStateOf<Uri?>(null)

    /**
     * A capa salva saiu do rascunho (o "Preencher com o original" a tira da
     * tela na hora): a página volta a mostrar a herança do álbum e, ao
     * salvar, a capa da faixa é apagada junto com a sobrescrita.
     */
    var savedCoverRemoved by mutableStateOf(false)

    /**
     * O "Preencher com o original" foi tocado havendo edição salva. Cobre o
     * que o formulário não mostra — letras e extras: mesmo com todos os
     * campos já no original, preencher é uma alteração pendente (apagar a
     * sobrescrita inteira) e o Pronto acende para gravá-la.
     */
    private var returnedToOriginal by mutableStateOf(false)

    /**
     * Uma linha de resolução da folha da capa foi tocada nesta sessão. A
     * preferência em si grava na hora (AppSettings.coverMaxSide), mas
     * encolher a capa JÁ SALVA desta faixa para o novo teto é trabalho do
     * salvar (CoverStore.shrinkTrackCover no host) — sem esta flag o
     * rascunho continuava limpo, o Pronto só saía e a capa existente
     * nunca encolhia. Com ela o rascunho fica sujo e o Pronto grava;
     * sem tocar na resolução, limpo continua só saindo, sem salvar à toa.
     */
    var resolutionChanged by mutableStateOf(false)

    var saving by mutableStateOf(false)

    /** Um check já foi tocado com o formulário incompleto: a página mostra o erro. */
    var saveAttempted by mutableStateOf(false)

    /**
     * Os extras como o salvar os lê. A resolução da capa NÃO mora mais
     * aqui: ela é a preferência global (AppSettings.coverMaxSide), lida e
     * escrita pela folha no toque, valendo para todas as faixas; só
     * encolher a capa já salva desta faixa espera o Pronto (ver
     * [resolutionChanged]). O campo continua no modelo só para backup
     * antigo continuar legível; no caminho das tags ele é apagado, para
     * nunca voltar a ser uma segunda fonte da verdade.
     */
    private fun MetadataExtras.trackNormalized(): MetadataExtras =
        normalized().copy(coverMaxSide = null)

    /** Há uma edição salva por baixo do rascunho. */
    val hasSavedEdit: Boolean = initial != null

    /** A capa salva da faixa (arquivo importado), se houver. */
    val savedCover: String? get() = initial?.cover

    /** A capa que a página desenha agora. */
    val cover: String?
        get() = picked?.toString()
            ?: if (savedCoverRemoved) originalCover else initial?.cover ?: originalCover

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
                // Capa salva removida pelo "Preencher": nem como reserva ela
                // volta — a tela mostra a herança do álbum/original.
                if (savedCoverRemoved) {
                    null
                } else {
                    initial?.cover?.takeIf { it.isNotBlank() }
                },
            ) + albumCoverChain + if (savedCoverRemoved) {
                // A capa salva saiu: a original da faixa é a última reserva,
                // depois da herança do álbum.
                listOfNotNull(originalCover?.takeIf { it.isNotBlank() })
            } else {
                emptyList()
            }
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

    /** O Disco, idem: vazio é sem disco, escrito é 1..99. */
    val discInvalid: Boolean
        get() = disc.trim().isNotEmpty() &&
            (disc.trim().toIntOrNull() ?: 0) !in 1..99

    /** O que o check precisa: nada de Título, Nº ou Disco errado. */
    val canSave: Boolean get() = !titleMissing && !numberInvalid && !discInvalid

    /**
     * O formulário está de volta ao original do catálogo, inteiro: campos,
     * capa (sem foto nova e sem a capa salva), extras vazios. Campo vazio
     * onde o original também valeria (artistas, número) conta como original,
     * porque é isso que o salvar grava. É neste estado que a sobrescrita
     * inteira — letras incluídas — deixa de existir ao salvar.
     */
    val isOriginal: Boolean
        get() =
            picked == null &&
                (initial?.cover == null || savedCoverRemoved) &&
                title.trim() == originalTitle.trim() &&
                (artists.isEmpty() ||
                    artists.map { it.name to it.browseId } ==
                    originalArtists.map { it.name to it.browseId }) &&
                (number.trim().isEmpty() ||
                    number.trim().toIntOrNull() == originalNumber) &&
                // Disco vazio e disco 1 são o mesmo "sem disco" que a
                // página lê; apagar um disco 2 da tag é que não é
                // original — ele grava 1 (ver toEdit).
                (disc.trim().toIntOrNull() ?: 1) == (originalDisc ?: 1) &&
                explicit == (originalExplicit ?: false) &&
                extras.trackNormalized().isEmpty

    /**
     * Mudou desde que abriu, medido contra o estado salvo inicial — capa
     * escolhida ou removida conta, e tocar na resolução também (é o salvar
     * que encolhe a capa existente para o novo teto). Preencher com o
     * original numa faixa já editada é sujo (e salvável); abrir sem tocar
     * é limpo.
     */
    val dirty: Boolean
        get() =
            picked != null ||
                resolutionChanged ||
                savedCoverRemoved ||
                title.trim() != initialTitle.trim() ||
                artists.map { it.name to it.browseId } !=
                    initialArtists.map { it.name to it.browseId } ||
                number.trim().toIntOrNull() != initialNumber.toIntOrNull() ||
                disc.trim().toIntOrNull() != initialDisc.toIntOrNull() ||
                explicit != initialExplicit ||
                extras.trackNormalized() != initialExtras.trackNormalized() ||
                (returnedToOriginal && hasSavedEdit && isOriginal)

    /**
     * O que o check grava. É a mesma conta que a folha fazia: o número vazio
     * não é zero, é "não editei", e a posição na tracklist volta a valer.
     */
    fun toEdit(importedCover: String?): TrackEdit {
        val newTitle = title.trim().takeIf { it.isNotEmpty() && it != originalTitle }
        val newArtists = artists.takeIf {
            it.isNotEmpty() &&
                it.map { a -> a.name to a.browseId } !=
                originalArtists.map { a -> a.name to a.browseId }
        }
        val extrasValue = extras.trackNormalized().takeIf { !it.isEmpty }
        // O disco gravado: o escrito, quando ele diz algo que o original
        // não dizia (1 sem original é o "sem disco" de sempre, não uma
        // edição); apagado, volta a sem disco — e se a tag dizia disco
        // 2, o sem-disco precisa ser gravado como 1, senão o original
        // guardado ressuscitava o 2 na leitura.
        val parsedDisc = disc.trim().toIntOrNull()?.takeIf { it in 1..99 }
        val newDisc = when {
            parsedDisc != null -> parsedDisc.takeIf {
                it != originalDisc && !(it == 1 && originalDisc == null)
            }
            originalDisc != null && originalDisc != 1 -> 1
            else -> null
        }
        val newCover = importedCover ?: if (savedCoverRemoved) null else initial?.cover
        return TrackEdit(
            title = newTitle,
            artists = newArtists,
            number = number.toIntOrNull()?.takeIf { it in 1..999 && it != originalNumber },
            disc = newDisc,
            cover = newCover,
            originalTitle = originalTitle,
            originalArtist = initial?.originalArtist ?: originalArtist,
            originalArtists = originalArtists,
            originalNumber = originalNumber,
            originalDisc = originalDisc,
            // Só quando a capa foi trocada: sem isto, um Salvar de título
            // prenderia a faixa à capa do álbum de hoje.
            originalCover = if (newCover != null) {
                initial?.originalCover ?: originalCover
            } else {
                null
            },
            // O originalExplicit vem da song já sobrescrita pela edição
            // salva, então ele não distingue catálogo de edição: intocado
            // (e sem "Preencher"), o explícito salvo fica como estava, em
            // vez de ser apagado por qualquer outro salvar. Mexido, vale a
            // regra de sempre: o catálogo sem selo (null) e o interruptor
            // desligado são o mesmo original, e gravar false prenderia uma
            // sobrescrita vazia.
            explicit = if (explicit == initialExplicit && !returnedToOriginal) {
                initial?.explicit
            } else {
                explicit.takeIf { it != (originalExplicit ?: false) }
            },
            // Tudo de volta ao original: as letras editadas vão junto, e a
            // edição vazia apaga a sobrescrita inteira no salvar. Depois do
            // "Preencher", uma edição nova também não ressuscita as letras
            // que ele apagou.
            lyrics = if (returnedToOriginal || (isOriginal && importedCover == null)) {
                null
            } else {
                initial?.lyrics
            },
            extras = extrasValue,
        )
    }

    /**
     * O "Preencher com o original": volta TODOS os campos ao que o YouTube
     * entregou, tira a capa salva da tela e limpa os extras (resolução
     * incluída) — é ele que faz o papel do antigo "Restaurar". Não salva
     * nada sozinho: numa faixa já editada o rascunho fica sujo e o Pronto
     * grava o retorno completo ao original, apagando a sobrescrita.
     */
    fun fillOriginal() {
        title = originalTitle
        artists = originalArtists
        number = originalNumber?.toString().orEmpty()
        disc = originalDisc?.toString().orEmpty()
        explicit = originalExplicit ?: false
        extras = MetadataExtras()
        picked = null
        savedCoverRemoved = initial?.cover != null
        returnedToOriginal = initial != null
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
    /** O título do álbum da página de onde a faixa veio, se houver. */
    albumTitle: String? = null,
    /**
     * A posição real da faixa na tracklist do álbum. Na página do álbum a
     * linha não carrega trackNumber (o número É a posição), então sem isto
     * o campo Número abria vazio numa faixa que está numerada na tela.
     */
    trackPosition: Int? = null,
): TrackEditDraft = remember(song.videoId) {
    val initial = MetadataOverrides.trackEdit(song.videoId)
    // A capa efetiva da faixa, a mesma que a página mostra: a edição do
    // álbum vence; sem ela, a miniatura da linha; sem ela, a capa do
    // cabeçalho da página do álbum (a linha de álbum costuma vir sem uma).
    // #213: fonte em branco não conta, e a capa do cabeçalho fica guardada
    // como reserva para quando a escolhida não carregar.
    val album = MetadataOverrides.albumEdit(song.albumId ?: albumId)
    val effectiveAlbumCover = albumCover?.takeIf { it.isNotBlank() }
    // A cópia local do álbum baixado antes da miniatura remota: as tags
    // abrem com capa sem rede e sem depender do cache de imagens. A capa
    // editada do álbum continua vencendo, como na página.
    val offlineCover = localAlbumCover(song.albumId ?: albumId)
    val inheritedCover = album?.cover?.takeIf { it.isNotBlank() }
        ?: offlineCover
        ?: song.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: effectiveAlbumCover
    TrackEditDraft(
        videoId = song.videoId,
        initial = initial,
        originalTitle = initial?.originalTitle ?: song.title,
        originalArtist = initial?.originalArtist ?: song.artist,
        originalArtists = initial?.originalArtists
            ?: creditedArtistsOf(song).map { EditArtist(it.name, it.browseId) },
        // Pré-preenchido com o valor exibido: número salvo/editado vence,
        // depois o dos metadados, depois a posição na tracklist. Igual ao
        // original não suja nem cria sobrescrita ao salvar (toEdit), e o
        // Preencher volta a ele. Apagar continua possível: vazio é
        // "a posição vale", como sempre.
        originalNumber = initial?.originalNumber ?: song.trackNumber ?: trackPosition,
        // O disco pré-preenche do mesmo jeito, sem posição de reserva: o
        // efetivo da página — o automático do iTunes quando ele casou,
        // senão a tag. Igual ao original não suja; apagar grava o sem-disco
        // por cima do automático, e o Preencher volta a ele.
        originalDisc = initial?.originalDisc
            ?: AlbumDiscs.discFor(song.videoId, song.albumId ?: albumId)
            ?: song.discNumber,
        originalCover = initial?.originalCover?.takeIf { it.isNotBlank() } ?: inheritedCover,
        originalExplicit = song.isExplicit,
        currentAlbum = song.albumName ?: albumTitle ?: album?.title,
        currentAlbumId = song.albumId ?: albumId,
        durationMs = song.durationMillis(),
        // #229: a herança do álbum em ordem, sem vazio e sem repetir:
        // capa editada do álbum -> cópia local do download -> miniatura
        // da faixa -> capa do cabeçalho.
        albumCoverChain = listOfNotNull(
            album?.cover?.takeIf { it.isNotBlank() },
            offlineCover,
            song.thumbnailUrl?.takeIf { it.isNotBlank() },
            effectiveAlbumCover,
        ).distinct(),
    )
}

// OS TOKENS DESTA PÁGINA -------------------------------------------------------
//
// Formulário Apple é lista agrupada recuada (Ajustes/Contatos), não uma
// pilha de cápsulas: cápsula é linguagem de controle flutuante (segmentado,
// Cancelar/Pronto, busca). Aqui um grupo só guarda as informações, com
// linhas e divisórias hairline; a identidade mora compacta no topo, sem
// caixa, e a ação secundária é uma linha de grupo próprio. A margem
// lateral é 20dp, a mesma das pílulas Cancelar/Pronto do topo.

/** A margem lateral: a das pílulas do topo (20dp). */
private val EDITOR_GUTTER = 20.dp

/** O raio do grupo, contínuo como os menus do app. */
private val GROUP_SHAPE: CornerBasedShape = RoundedCornerShape(20.dp).continuous()

/**
 * O padrão do elemento isolado: grupo de uma linha só é pílula 100%
 * arredondada, como Cancelar/Pronto e a busca — o raio de grupo é só
 * para grupo de várias linhas.
 */
private val SINGLE_ROW_SHAPE: CornerBasedShape = RoundedCornerShape(999.dp)

/** O respiro lateral das linhas dentro do grupo. */
private val GROUP_PAD_H = 16.dp

/** A coluna do rótulo: valor começa sempre na mesma linha vertical. */
private val LABEL_COLUMN = 108.dp

/** A capa do cabeçalho de identidade, compacta. */
private val COVER_THUMB = 52.dp

/** O raio da capa do cabeçalho. */
private val COVER_SHAPE: CornerBasedShape = RoundedCornerShape(10.dp).continuous()

/** A folga entre a capa e a coluna de texto ao lado dela. */
private val COVER_GAP = 12.dp

/** O respiro entre uma seção e a próxima. */
private val SECTION_GAP = 22.dp

/** A altura de uma linha do grupo: alvo de toque do HIG com respiro. */
private val ROW_TOUCH = 48.dp

/** A divisória hairline recuada das linhas do grupo. */
@Composable
private fun TrackGroupDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = GROUP_PAD_H)
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)),
    )
}

/** O rótulo de uma linha do grupo, na coluna fixa. */
@Composable
private fun TrackRowLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(LABEL_COLUMN),
    )
}

/** O contêiner do grupo: um só, no material tingido da página. */
@Composable
private fun TrackGroup(
    colors: PageBarColors,
    shape: CornerBasedShape = GROUP_SHAPE,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.container)
            .border(colors.edgeWidth, colors.edge, shape),
    ) {
        content()
    }
}

/**
 * O editor da faixa como página focada, na linguagem dos painéis do editor
 * do álbum, sobre o fundo tingido.
 *
 * De cima para baixo: o cabeçalho de identidade compacto (capa, título e
 * artista ao vivo ao lado, toque abre a folha da capa do host),
 * "Informações" como lista agrupada — Título, Artistas, Álbum, Nº, Disco e
 * Explícito em linhas de um grupo só — e "Preencher com o original" como
 * linha de grupo próprio, com a nota de rodapé. Miniplayer e barra de navegação somem enquanto ela está aberta
 * (o host cuida disso): tela de editar é tela de editar.
 *
 * O fundo é o da página de álbum, e vem da paleta da capa: o host já passa
 * [palette] por esta rota (MainActivity, albumPage, com TrackEditor na lista) e
 * a página a pinta de ponta a ponta. Cancelar/Pronto e o véu do topo são do
 * host, no mesmo chrome do editor do álbum; a folha da capa também mora no
 * host, para ficar por cima das barras de baixo como os menus do app.
 *
 * O corpo é o [TrackEditorForm], o mesmo que a faixa local desenha: um
 * editor só, com as diferenças de dados parametrizadas.
 */
@Composable
fun TrackEditorPage(
    draft: TrackEditDraft,
    contentPadding: PaddingValues,
    palette: ArtworkPalette,
    /** A fonte de borrão da página, para a confirmação no BlurTint. */
    hazeState: HazeState? = null,
    onCoverClick: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
) {
    var confirmFill by remember(draft.videoId) { mutableStateOf(false) }
    val reduceMotion = rememberReduceMotion()
    // Voltar com a confirmação aberta fecha só ela, não a página.
    BackHandler(enabled = confirmFill) { confirmFill = false }

    TrackEditorForm(
        palette = palette,
        contentPadding = contentPadding,
        scrollState = scrollState,
        coverSources = draft.coverSources,
        headerTitle = draft.title.ifBlank { draft.originalTitle },
        headerTitleIsPlaceholder = draft.title.isBlank(),
        headerArtist = draft.artists.joinToString(", ") { it.name }
            .ifBlank { draft.originalArtist },
        headerArtistIsPlaceholder = draft.artists.isEmpty(),
        saving = draft.saving,
        saveAttempted = draft.saveAttempted,
        canSave = draft.canSave,
        titleMissing = draft.titleMissing,
        title = draft.title,
        onTitleChange = { draft.title = it },
        artists = draft.artists,
        onArtistsChange = { draft.artists = it },
        albumName = draft.currentAlbum.orEmpty(),
        numberLabel = stringResource(R.string.metadata_number),
        number = draft.number,
        onNumberChange = { draft.number = it },
        numberInvalid = draft.numberInvalid,
        disc = draft.disc,
        onDiscChange = { draft.disc = it },
        discInvalid = draft.discInvalid,
        explicit = draft.explicit,
        onExplicitChange = { draft.explicit = it },
        footerNote = stringResource(R.string.metadata_priority_note),
        onCoverClick = onCoverClick,
        onFillOriginal = {
            // A confirmação é para não perder edição não salva;
            // sem nada sujo, preencher é direto (e fica sujo se
            // havia edição salva para apagar).
            if (draft.dirty) confirmFill = true else draft.fillOriginal()
        },
    )

    // ---- "Trocar pelo original?" antes de preencher com o original ----
    AnimatedVisibility(
        visible = confirmFill,
        enter = fadeIn(tween(0)),
        // A folha reverte a própria mola; o fade é só o teto
        // de segurança para ela desmontar depois de deslizar.
        exit = fadeOut(
            tween(
                editorMs(reduceMotion, 160),
                delayMillis = editorMs(reduceMotion, 260),
            ),
        ),
    ) {
        TrackFillOriginalAlert(
            visible = confirmFill,
            palette = palette,
            hazeState = hazeState,
            enabled = !draft.saving,
            onFill = {
                if (!draft.saving) {
                    draft.fillOriginal()
                    confirmFill = false
                }
            },
            onKeep = { confirmFill = false },
        )
    }
}

/**
 * O corpo do editor da faixa, um só para a faixa do catálogo e para a
 * local: cabeçalho de identidade, lista agrupada com Explícito azul,
 * "Preencher com o original" discreto e a nota de rodapé, sobre o fundo
 * tingido pela capa. Quem chama traz os dados e o que cada campo grava;
 * o desenho, os materiais e o movimento moram aqui.
 */
@Composable
private fun TrackEditorForm(
    palette: ArtworkPalette,
    contentPadding: PaddingValues,
    scrollState: ScrollState,
    coverSources: List<String>,
    headerTitle: String,
    headerTitleIsPlaceholder: Boolean,
    headerArtist: String,
    headerArtistIsPlaceholder: Boolean,
    saving: Boolean,
    saveAttempted: Boolean,
    canSave: Boolean,
    titleMissing: Boolean,
    title: String,
    onTitleChange: (String) -> Unit,
    artists: List<EditArtist>,
    onArtistsChange: (List<EditArtist>) -> Unit,
    albumName: String,
    numberLabel: String,
    number: String,
    onNumberChange: (String) -> Unit,
    numberInvalid: Boolean,
    disc: String,
    onDiscChange: (String) -> Unit,
    discInvalid: Boolean,
    explicit: Boolean,
    onExplicitChange: (Boolean) -> Unit,
    footerNote: String,
    onCoverClick: () -> Unit,
    onFillOriginal: () -> Unit,
) {
    val reduceMotion = rememberReduceMotion()
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(saveAttempted, titleMissing) {
        if (saveAttempted && titleMissing) titleFocus.requestFocus()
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
            // O erro no topo, só depois de um Pronto: antes disso a tela não
            // acusa nada de quem ainda não terminou de escrever.
            AnimatedVisibility(
                visible = saveAttempted && !canSave,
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
                    TrackSaveError(titleMissing, discInvalid && !numberInvalid)
                    Spacer(Modifier.height(12.dp))
                }
            }
            TrackCoverGroup(
                sources = coverSources,
                title = headerTitle,
                titleIsPlaceholder = headerTitleIsPlaceholder,
                artist = headerArtist,
                artistIsPlaceholder = headerArtistIsPlaceholder,
                enabled = !saving,
                onOpen = onCoverClick,
            )
            Spacer(Modifier.height(SECTION_GAP))
            TrackSectionHeader(stringResource(R.string.metadata_info_section))
            TrackGroup(barColors) {
                TrackField(
                    label = stringResource(R.string.metadata_title),
                    value = title,
                    onValueChange = onTitleChange,
                    enabled = !saving,
                    error = if (saveAttempted && titleMissing) {
                        stringResource(R.string.metadata_error_title)
                    } else {
                        null
                    },
                    focusRequester = titleFocus,
                )
                TrackGroupDivider()
                TrackArtistsRow(
                    palette = palette,
                    colors = barColors,
                    artists = artists,
                    onChange = onArtistsChange,
                    enabled = !saving,
                )
                TrackGroupDivider()
                TrackStoredRow(
                    label = stringResource(R.string.metadata_album_name),
                    value = albumName,
                )
                TrackGroupDivider()
                TrackField(
                    label = numberLabel,
                    value = number,
                    onValueChange = { onNumberChange(it.filter(Char::isDigit).take(3)) },
                    enabled = !saving,
                    hint = stringResource(R.string.metadata_number_hint),
                    error = if (saveAttempted && numberInvalid) {
                        stringResource(R.string.metadata_error_number)
                    } else {
                        null
                    },
                    keyboardType = KeyboardType.Number,
                )
                TrackGroupDivider()
                TrackField(
                    label = stringResource(R.string.metadata_disc),
                    value = disc,
                    onValueChange = { onDiscChange(it.filter(Char::isDigit).take(2)) },
                    enabled = !saving,
                    error = if (saveAttempted && discInvalid) {
                        stringResource(R.string.metadata_error_disc)
                    } else {
                        null
                    },
                    keyboardType = KeyboardType.Number,
                )
                TrackGroupDivider()
                TrackToggleRow(
                    label = stringResource(R.string.metadata_explicit),
                    checked = explicit,
                    onCheckedChange = onExplicitChange,
                    enabled = !saving,
                )
            }
            Spacer(Modifier.height(SECTION_GAP))
            // Elemento isolado: pílula 100%, não raio de grupo.
            TrackGroup(barColors, shape = SINGLE_ROW_SHAPE) {
                TrackFillOriginalRow(
                    enabled = !saving,
                    onClick = onFillOriginal,
                )
            }
            Spacer(Modifier.height(10.dp))
            TrackFooterNote(footerNote)
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** O cabeçalho de uma seção: discreto, alinhado aos rótulos dos campos. */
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
        modifier = Modifier.padding(start = GROUP_PAD_H, bottom = 8.dp),
    )
}

/**
 * O cabeçalho de identidade da faixa, compacto e sem caixa: capa, título e
 * artista ao vivo ao lado, "Toque para trocar" discreto embaixo. A fileira
 * inteira responde à pressão e abre a folha da capa do host (escolher
 * imagem, resolução).
 */
@Composable
private fun TrackCoverGroup(
    sources: List<String>,
    title: String,
    titleIsPlaceholder: Boolean = false,
    artist: String,
    artistIsPlaceholder: Boolean = false,
    enabled: Boolean = true,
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
    val coverLabel = stringResource(R.string.metadata_cover)
    val coverTapLabel = stringResource(R.string.metadata_cover_tap)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$coverLabel: $title, $artist. $coverTapLabel"
            }
            .editorPressable(scale = 0.98f, enabled = enabled) {
                haptics.play(Haptic.Tap)
                onOpen()
            }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(COVER_THUMB)
                .clip(COVER_SHAPE)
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
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                // Valor apagado no campo: o cabeçalho mostra o original
                // como placeholder, nunca como se fosse o valor atual.
                color = if (titleIsPlaceholder) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (artist.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = if (artistIsPlaceholder) 0.72f else 1f,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            // A affordance de trocar, discreta: símbolo de foto e o
            // rótulo em tinta secundária. O toque é da fileira inteira.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    SfIcons.Photo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = coverTapLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Uma linha editável do grupo: rótulo na coluna fixa e o valor inline na
 * mesma linha, sem cápsula própria — a superfície é a do grupo. A dica
 * mora no valor vazio, discreta, sem linha extra.
 */
@Composable
private fun TrackField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean = true,
    hint: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    focusRequester: FocusRequester? = null,
) {
    val reduceMotion = rememberReduceMotion()
    val accent = MaterialTheme.colorScheme.primary
    // O campo guarda a própria seleção: é ela que diz qual ponta esconde
    // texto (dissolve) e qual guarda o cursor (nunca dissolve). Valor
    // trocado por fora (Preencher com o original) recoloca o cursor no fim.
    // Cursor nasce no fim: abrir a edição continua de onde o texto
    // acaba, e texto longo já abre mostrando o fim.
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(value, TextRange(value.length)))
    }
    // Valor trocado por fora (Preencher com o original) ou recusado pelo
    // pai (letra no Número, que só aceita dígitos) volta para o campo:
    // sem isso a letra recusada ficava desenhada sem estar salva.
    LaunchedEffect(value, fieldValue.text) {
        if (value != fieldValue.text) {
            fieldValue = TextFieldValue(value, TextRange(value.length))
        }
    }
    val overflow = rememberCapsuleTextOverflow()
    val ownFocus = remember { FocusRequester() }
    val fieldFocus = focusRequester ?: ownFocus
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_TOUCH)
                // A linha inteira foca o campo (rótulo incluso), como a
                // cápsula de antes: alvo de 48dp, não só a faixa do texto.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = enabled,
                ) { runCatching { fieldFocus.requestFocus() } }
                .padding(horizontal = GROUP_PAD_H, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackRowLabel(label)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = fieldValue,
                onValueChange = { next ->
                    fieldValue = next
                    if (next.text != value) onValueChange(next.text)
                },
                onTextLayout = { overflow.textWidthPx = it.size.width },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                enabled = enabled,
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .focusRequester(fieldFocus)
                    .editorBringIntoViewOnFocus(),
                decorationBox = { inner ->
                    // Texto maior que a linha dissolve na ponta que
                    // esconde texto, em vez de cortar reto. A ponta do
                    // cursor nunca dissolve.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .capsuleTextInnerWidth(overflow)
                            .capsuleTextEdgeFade(
                                startFade = overflow.overflows &&
                                    fieldValue.selection.start > 0,
                                endFade = overflow.overflows &&
                                    fieldValue.selection.end < fieldValue.text.length,
                                overflowPx = overflow.textWidthPx -
                                    overflow.innerWidthPx,
                            ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (fieldValue.text.isEmpty() && hint != null) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 16.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
        }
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
                    modifier = Modifier.padding(
                        start = GROUP_PAD_H + LABEL_COLUMN + 12.dp,
                        end = GROUP_PAD_H,
                        bottom = 8.dp,
                    ),
                )
            }
        }
    }
}

/**
 * Os artistas como linha do grupo: recolhida, mostra os nomes e o chevron;
 * tocar expande dentro do grupo chips compactos nome + × para remover,
 * a pílula de busca com a lupa dentro e resultados como linhas — o
 * escolhido vive nesta linha, sem pilha repetindo o nome embaixo.
 * O mesmo campo do editor do álbum por baixo, em modo inline.
 */
@Composable
private fun TrackArtistsRow(
    palette: ArtworkPalette,
    colors: PageBarColors,
    artists: List<EditArtist>,
    onChange: (List<EditArtist>) -> Unit,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val reduceMotion = rememberReduceMotion()
    val haptics = rememberHaptics()
    val label = stringResource(R.string.metadata_artists)
    val names = artists.joinToString(", ") { it.name }
    val removeLabels = artists.map {
        stringResource(R.string.metadata_artist_remove, it.name)
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_TOUCH)
                .semantics(mergeDescendants = true) {
                    contentDescription = if (names.isBlank()) label else "$label: $names"
                    // Remover também é ação da própria linha no
                    // TalkBack, além do × do chip na expansão.
                    if (enabled && artists.isNotEmpty()) {
                        customActions = artists.indices.map { index ->
                            CustomAccessibilityAction(removeLabels[index]) {
                                onChange(
                                    artists.filterIndexed { i, _ -> i != index },
                                )
                                true
                            }
                        }
                    }
                }
                .editorPressable(
                    scale = 0.99f,
                    pressedAlpha = 0.85f,
                    enabled = enabled,
                ) {
                    haptics.play(Haptic.Tap)
                    expanded = !expanded
                }
                .padding(horizontal = GROUP_PAD_H, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackRowLabel(label)
            Spacer(Modifier.width(12.dp))
            Text(
                text = names.ifBlank {
                    stringResource(R.string.metadata_artist_search)
                },
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = if (names.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            val chevronTurn by animateFloatAsState(
                targetValue = if (expanded) 90f else 0f,
                // A mesma mola da altura: chevron e espaço assentam
                // juntos, num movimento só.
                animationSpec = if (reduceMotion) snap() else spring(
                    dampingRatio = 0.72f,
                    stiffness = 150f,
                ),
                label = "artistsChevron",
            )
            Icon(
                SfIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer { rotationZ = chevronTurn },
            )
        }
        // Abrir/fechar como elástico (0,72/150, overshoot leve): a de antes
        // (0,92/300) assentava rápido demais e lia como corte seco,
        // sem balanço nenhum. Sem fade junto: altura recortada
        // revelando o conteúdo é o movimento; o fade por cima
        // borrava as linhas e lia como fantasma. Clip explícito: o
        // conteúdo nunca desenha por cima das linhas de baixo
        // enquanto a altura anima.
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = if (reduceMotion) {
                    snap()
                } else {
                    spring(dampingRatio = 0.72f, stiffness = 150f)
                },
                expandFrom = Alignment.Top,
                clip = true,
            ),
            exit = shrinkVertically(
                animationSpec = if (reduceMotion) {
                    snap()
                } else {
                    spring(dampingRatio = 0.72f, stiffness = 150f)
                },
                shrinkTowards = Alignment.Top,
                clip = true,
            ),
        ) {
            Column {
                TrackGroupDivider()
                Column(
                    Modifier.padding(
                        start = GROUP_PAD_H,
                        end = GROUP_PAD_H,
                        top = 2.dp,
                        bottom = 10.dp,
                    ),
                ) {
                    ArtistChipsField(
                        artists = artists,
                        onChange = onChange,
                        colors = ArtistFieldColors(
                            ink = palette.onBackground,
                            secondary = palette.onBackgroundVariant,
                            chip = palette.onBackground.copy(alpha = 0.08f),
                            accent = palette.accent,
                            chipEdge = colors.edge,
                            chipEdgeWidth = colors.edgeWidth,
                        ),
                        minArtists = 0,
                        enabled = enabled,
                        // Foco segue a expansão: abre, foca depois que
                        // a mola assenta; fecha, solta o foco e o
                        // teclado desce junto, sem brigar com a altura.
                        autoFocus = expanded,
                        bringIntoViewOnFocus = true,
                        groupedResults = true,
                        inlineInGroup = true,
                    )
                }
            }
        }
    }
}

/** Um valor que a faixa só mostra, porque ele é do álbum: Álbum. */
@Composable
private fun TrackStoredRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $value"
            }
            .padding(horizontal = GROUP_PAD_H, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackRowLabel(label)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value.ifBlank { stringResource(R.string.metadata_optional) },
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            color = if (value.isBlank()) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Explícito: linha do grupo, inteira tocável, o interruptor é o desenho
 * (o azul é o padrão do app inteiro e fica). A vibração vem do próprio
 * IosSwitch, que vibra quando o valor vira, por qualquer caminho.
 */
@Composable
private fun TrackToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .semantics(mergeDescendants = true) {
                toggleableState = if (checked) {
                    ToggleableState.On
                } else {
                    ToggleableState.Off
                }
            }
            .editorPressable(
                scale = 0.99f,
                pressedAlpha = 0.85f,
                role = Role.Switch,
                enabled = enabled,
            ) {
                onCheckedChange(!checked)
            }
            .padding(horizontal = GROUP_PAD_H, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        IosSwitch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            checkedColor = SELECTED_TAB_BLUE,
        )
    }
}

/**
 * "Preencher com o original" como elemento isolado: pílula 100%
 * arredondada (o padrão do solitário), sem símbolo nem chevron, o texto
 * começa na mesma margem dos rótulos — ação secundária, sem gritar mais
 * que o Pronto. A nota de prioridade é o rodapé, embaixo da pílula.
 */
@Composable
private fun TrackFillOriginalRow(
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .semantics(mergeDescendants = true) {}
            .editorPressable(scale = 0.99f, pressedAlpha = 0.85f, enabled = enabled) {
                haptics.play(Haptic.Tap)
                onClick()
            }
            .padding(horizontal = GROUP_PAD_H, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.metadata_fill_original),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
    }
}

/** O erro do topo: a primeira coisa que impede o check de gravar. */
@Composable
private fun TrackSaveError(titleMissing: Boolean, discInvalid: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            SfIcons.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = when {
                titleMissing -> stringResource(R.string.metadata_error_title)
                discInvalid -> stringResource(R.string.metadata_error_disc)
                else -> stringResource(R.string.metadata_error_number)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** O pé: o (i) e a frase que diz de quem é a prioridade. */
@Composable
private fun TrackFooterNote(text: String) {
    Row(
        modifier = Modifier.padding(start = GROUP_PAD_H, end = GROUP_PAD_H),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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

// A FOLHA DA CAPA --------------------------------------------------------------
//
// No padrão dos menus do app (CoverActionsSheet do editor do álbum): fundo
// desfocado e tingido pela página — nunca preto puro —, painel IosMenuShape
// no painel do alerta (albumAlertPanel) e linhas AlertAction. Mora no host,
// por cima das barras de baixo, como os outros menus.

/**
 * As opções da capa da faixa: escolher imagem e a resolução com que ela é
 * gravada (2000/1000/600/300, com check na que vale). A resolução é a
 * preferência global (AppSettings.coverMaxSide): o toque grava na hora e
 * vale para a próxima capa de qualquer faixa; no rascunho ele só marca
 * [onResolutionChanged], para o Pronto encolher também a capa que esta
 * faixa já tem salva. A mesma folha serve à faixa do catálogo e à local.
 */
@Composable
fun TrackCoverSheet(
    /** Aberta ou saindo: a saída reverte a mesma mola da entrada. */
    visible: Boolean = true,
    palette: ArtworkPalette,
    /** A fonte de borrão do host, para o painel no BlurTint. */
    hazeState: HazeState?,
    saving: Boolean,
    onResolutionChanged: () -> Unit,
    onChooseImage: () -> Unit,
    onDismiss: () -> Unit,
    /**
     * A capa atual do álbum, só na faixa local: com ela a folha abre com
     * "Usar capa do álbum" (miniatura e check quando ativa). Null na faixa
     * do catálogo e quando o álbum não tem capa utilizável — sem linha
     * morta na folha.
     */
    albumCover: String? = null,
    useAlbumCover: Boolean = false,
    onUseAlbumCover: () -> Unit = {},
) {
    val colors = rememberPageBarColors(palette = palette, active = true)
    val shape = IosMenuShape
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceMotion = rememberReduceMotion()
    val coverMaxSide by AppSettings.coverMaxSide.collectAsStateWithLifecycle()

    // A mesma família das confirmações e da folha Trocar do editor do
    // álbum, e o mesmo fundo dos menus da página: 12+ desfoque de
    // verdade, 11- o desfoque simulado da foto capturada e borrada —
    // todos os menus desfocam, em qualquer Android. Só reduzir
    // desfoque nas opções fica no véu tingido, sem captura.
    val captureBackdrop = !reduceDynamicBlur
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val backdrop = rememberAlbumMenuBackdrop()
    var captureToken by remember { mutableStateOf<Int?>(null) }
    var ready by remember { mutableStateOf(!captureBackdrop) }
    val enter = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // Arrasto para fechar, como na folha Trocar: soma à entrada e
    // soltar longe fecha pela mesma mola, perto volta.
    val dragY = remember { Animatable(0f) }
    var panelHeightPx by remember { mutableStateOf(0) }
    LaunchedEffect(visible) {
        // A folha abre sobre a pagina: o campo que tinha o foco o perde e o
        // teclado desce, em vez de ficar cobrindo as opções da capa.
        // clearFocus sozinho nem sempre desce o IME (o campo pode
        // nem ser o dono do foco): esconder explicitamente também.
        if (visible) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    LaunchedEffect(Unit) {
        if (captureBackdrop) {
            // Captura já, em paralelo, como nos menus da página: emitir
            // o begin e segurar a folha invisível por UM quadro para a
            // foto sair da página limpa, sem véu nem painel nela. A
            // folha sobe logo em seguida, sem esperar a foto — ela
            // cruza em fade por cima do véu quando fica pronta.
            captureToken = backdrop.begin(view)
            withFrameNanos { }
        }
        ready = true
    }
    LaunchedEffect(visible, ready) {
        if (visible && ready) {
            enter.animateTo(
                1f,
                if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
            )
        } else if (!visible) {
            enter.animateTo(
                0f,
                if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
            )
        }
    }
    // Reabrir durante a saída não herda o arrasto da abertura anterior.
    LaunchedEffect(visible) {
        if (visible) dragY.snapTo(0f)
    }
    // O véu responde desde o toque; só espera o quadro da captura
    // para não entrar na foto e escurecer duas vezes.
    val veil = remember { Animatable(0f) }
    LaunchedEffect(visible, ready) {
        if (visible && !ready) return@LaunchedEffect
        veil.animateTo(
            if (visible) 1f else 0f,
            if (reduceMotion) tween(0) else tween(200, easing = EDITOR_EASE),
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            captureToken?.let { token -> backdrop.end(token) }
            captureToken = null
        }
    }
    // Sem foto (captura falhou), o chão é o fundo tingido da página com o véu
    // por cima — nunca preto puro. O véu tingido é o mesmo das
    // confirmações, desde o toque nos três modos.
    val pageTint = lerp(palette.background, Color.Black, 0.55f)
    val cancelLabel = stringResource(R.string.cancel)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (captureBackdrop && ready && backdrop.settled && backdrop.image == null) {
                    Modifier.background(pageTint)
                } else {
                    Modifier
                },
            )
            .background(pageTint.copy(alpha = 0.45f * veil.value))
            .semantics {
                contentDescription = cancelLabel
                role = Role.Button
            }
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                // Consome sempre (não atravessa para o formulário);
                // na saída o toque só não faz nada.
                onClick = { if (visible) onDismiss() },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (captureBackdrop) {
            AlbumMenuBackdropSurface(
                state = backdrop,
                fade = { enter.value },
                veilColor = pageTint,
            )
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
                        .onSizeChanged { panelHeightPx = it.height }
                        .graphicsLayer {
                            val p = enter.value
                            val scale = 0.98f + 0.02f * p
                            scaleX = scale
                            scaleY = scale
                            // Desliza a altura inteira, como as
                            // confirmações: entra de baixo e sai pelo
                            // mesmo caminho.
                            translationY = (1f - p) *
                                (panelHeightPx + 16.dp.toPx()) + dragY.value
                            alpha = p.coerceIn(0f, 1f)
                        }
                        // O painel do alerta, nos três modos.
                        .albumAlertPanel(shape, colors, hazeState)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { })
                        }
                        .pointerInput(visible) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    if (!visible) return@detectVerticalDragGestures
                                    change.consume()
                                    scope.launch {
                                        val next = dragY.value + dragAmount
                                        dragY.snapTo(
                                            if (next < 0f) {
                                                next.coerceAtLeast(
                                                    -24.dp.toPx(),
                                                )
                                            } else {
                                                next
                                            },
                                        )
                                    }
                                },
                                onDragEnd = {
                                    if (visible && dragY.value > 80.dp.toPx()) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            dragY.animateTo(
                                                0f,
                                                if (reduceMotion) {
                                                    tween(0)
                                                } else {
                                                    spring(
                                                        dampingRatio = 0.92f,
                                                        stiffness = 300f,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragY.animateTo(
                                            0f,
                                            if (reduceMotion) {
                                                tween(0)
                                            } else {
                                                spring(
                                                    dampingRatio = 0.92f,
                                                    stiffness = 300f,
                                                )
                                            },
                                        )
                                    }
                                },
                            )
                        },
                ) {
                    // Alça: diz que arrasta, sem virar nó no TalkBack.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clearAndSetSemantics { },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(width = 36.dp, height = 5.dp)
                                .background(
                                    colors.title.copy(alpha = 0.30f),
                                    RoundedCornerShape(999.dp),
                                ),
                        )
                    }
                    // Lista agrupada recuada, na linguagem das tags:
                    // ações num grupo, resolução em grupo próprio com
                    // cabeçalho, Cancelar separado — nada de texto
                    // centrado solto nem ação e ajuste no mesmo nível.
                    Column(
                        modifier = Modifier.padding(
                            start = 12.dp,
                            end = 12.dp,
                            bottom = 12.dp,
                        ),
                    ) {
                        var albumCoverFailed by remember(albumCover) {
                            mutableStateOf(false)
                        }
                        val albumCoverUrl = albumCover
                            ?.takeIf { it.isNotBlank() && !albumCoverFailed }
                        // Sem a linha da capa do álbum sobra uma linha
                        // só: elemento isolado vira pílula 100%.
                        TrackCoverSheetGroup(
                            shape = if (albumCoverUrl != null) {
                                GROUP_SHAPE
                            } else {
                                SINGLE_ROW_SHAPE
                            },
                        ) {
                            if (albumCoverUrl != null) {
                                TrackCoverAlbumRow(
                                    albumCover = albumCoverUrl,
                                    selected = useAlbumCover,
                                    enabled = !saving && visible,
                                    onClick = onUseAlbumCover,
                                    onArtError = { albumCoverFailed = true },
                                )
                                TrackCoverSheetDivider()
                            }
                            TrackCoverChooseRow(
                                enabled = !saving && visible,
                                onClick = onChooseImage,
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = stringResource(R.string.metadata_cover_resolution),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.secondary,
                            modifier = Modifier.padding(start = GROUP_PAD_H, bottom = 8.dp),
                        )
                        TrackCoverSheetGroup {
                            // 2000 para a capa em 3:4 de largura toda:
                            // 1000 era ampliada.
                            listOf(2000, 1000, 600, 300).forEachIndexed { index, side ->
                                if (index > 0) TrackCoverSheetDivider()
                                TrackCoverResolutionRow(
                                    label = stringResource(
                                        R.string.metadata_cover_resolution_value,
                                        side,
                                    ),
                                    selected = coverMaxSide == side,
                                    enabled = !saving && visible,
                                    onClick = {
                                        // A preferência grava já; a flag é
                                        // o que faz o Pronto rodar o
                                        // shrink na capa existente em vez
                                        // de só sair limpo.
                                        onResolutionChanged()
                                        AppSettings.setCoverMaxSide(side)
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        // Cancelar solitário: pílula 100%.
                        TrackCoverSheetGroup(shape = SINGLE_ROW_SHAPE) {
                            TrackCoverCancelRow(enabled = visible, onClick = onDismiss)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Um grupo da folha da capa: lavado discreto sobre o painel, raio do grupo
 * das tags e fio hairline — recuado, sem caixa dentro de caixa. Grupo de
 * uma linha só recebe a pílula 100% do elemento isolado.
 */
@Composable
private fun TrackCoverSheetGroup(
    shape: CornerBasedShape = GROUP_SHAPE,
    content: @Composable () -> Unit,
) {
    val ink = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ink.copy(alpha = 0.06f))
            .border(0.5.dp, ink.copy(alpha = 0.08f), shape),
    ) {
        content()
    }
}

/** A divisória hairline recuada das linhas da folha. */
@Composable
private fun TrackCoverSheetDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = GROUP_PAD_H)
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
    )
}

/** "Escolher imagem": símbolo SF no mesmo trilho da miniatura, rótulo à esquerda. */
@Composable
private fun TrackCoverChooseRow(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .background(
                if (pressed) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = GROUP_PAD_H),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SfIcons.Photo,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
                    .copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.metadata_choose_cover),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
            color = MaterialTheme.colorScheme.primary
                .copy(alpha = if (enabled) 1f else 0.4f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Cancelar: linha separada no próprio grupo, SemiBold centrado. */
@Composable
private fun TrackCoverCancelRow(enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .background(
                if (pressed) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.cancel),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Uma resolução da folha: rótulo à esquerda, check + tinta cheia na que vale. */
@Composable
private fun TrackCoverResolutionRow(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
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
            .background(
                if (pressed) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                } else {
                    Color.Transparent
                },
            )
            .semantics(mergeDescendants = true) {
                toggleableState = if (selected) {
                    ToggleableState.On
                } else {
                    ToggleableState.Off
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
            ) {
                // Liga e desliga vibram igual: os dois mudam a escolha.
                if (!selected) haptics.play(Haptic.Select)
                onClick()
            }
            .padding(horizontal = GROUP_PAD_H),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = MaterialTheme.colorScheme.primary.copy(
                alpha = when {
                    !enabled -> 0.4f
                    selected -> 1f
                    else -> 0.82f
                },
            ),
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier.size(16.dp),
            contentAlignment = Alignment.Center,
        ) {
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

/**
 * "Usar capa do álbum", a primeira linha da folha na faixa local: a
 * miniatura da capa atual do álbum à esquerda, o nome e o check SF quando
 * a referência está ativa — a mesma métrica e o mesmo check das linhas de
 * resolução. É referência viva, não cópia: quem grava é o Pronto, e trocar
 * a capa do álbum depois troca a da faixa junto.
 */
@Composable
private fun TrackCoverAlbumRow(
    albumCover: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onArtError: () -> Unit,
) {
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val checkAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(editorMs(reduceMotion, 160), easing = EDITOR_EASE),
        label = "albumCoverCheckAlpha",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.8f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.85f, stiffness = 380f)
        },
        label = "albumCoverCheckScale",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .background(
                if (pressed) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                } else {
                    Color.Transparent
                },
            )
            .semantics(mergeDescendants = true) {
                toggleableState = if (selected) {
                    ToggleableState.On
                } else {
                    ToggleableState.Off
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
            ) {
                // Só quando a escolha muda: tocar no que já vale não vibra.
                haptics.play(Haptic.Select)
                onClick()
            }
            .padding(horizontal = GROUP_PAD_H),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = albumCover.artworkAt(HEADER_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onError = { onArtError() },
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp).continuous())
                .alpha(if (enabled) 1f else 0.35f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.local_track_use_album_cover),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = MaterialTheme.colorScheme.primary
                .copy(alpha = if (enabled) 1f else 0.4f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier.size(16.dp),
            contentAlignment = Alignment.Center,
        ) {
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

/** Uma ação da folha de confirmação: linha do grupo, destrutiva em vermelho. */
internal data class ConfirmationAction(
    val label: String,
    val emphasised: Boolean = false,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * A família única de confirmação dos editores (o confirmationDialog do
 * iOS): folha embaixo da tela, não cartão no meio — grupo com a
 * pergunta e as ações em linhas com divisórias, Cancelar isolado em
 * pílula 100% separada do grupo (o padrão do elemento solitário). O
 * mesmo fundo desfocado dos menus (12+ de verdade, 11- a foto
 * borrada simulada) sobre o véu tingido, material nos três modos,
 * mola de entrada/saída, alça e arrasto para fechar da folha da
 * capa; véu, voltar (no host) e
 * arrastar são o Cancelar. Sem [cancelLabel], a ação única vira a
 * pílula isolada e o grupo guarda só a mensagem.
 */
@Composable
internal fun ConfirmationSheet(
    /** Aberta ou saindo: a saída reverte a mesma mola da entrada. */
    visible: Boolean = true,
    palette: ArtworkPalette,
    hazeState: HazeState?,
    message: String,
    actions: List<ConfirmationAction>,
    cancelLabel: String?,
    onCancel: () -> Unit,
    enabled: Boolean = true,
) {
    val reduceMotion = rememberReduceMotion()
    val colors = rememberPageBarColors(palette = palette, active = true)
    val enter = remember { Animatable(0f) }
    val veil = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    // O fundo dos menus da página: foto capturada e borrada no 11-,
    // desfoque de verdade no 12+; só reduzir desfoque fica no véu.
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val captureBackdrop = !reduceDynamicBlur
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val backdrop = rememberAlbumMenuBackdrop()
    var captureToken by remember { mutableStateOf<Int?>(null) }
    var ready by remember { mutableStateOf(!captureBackdrop) }
    LaunchedEffect(visible) {
        // Folha nunca atrás do teclado: abrir a confirmação encerra
        // a digitação — foco solto e IME descendo — e o imePadding
        // do véu segura a folha acima dele enquanto ele desce.
        // Era o Cancelar com teclado aberto abrindo o "Descartar
        // alterações?" invisível embaixo do IME.
        if (visible) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    LaunchedEffect(Unit) {
        if (captureBackdrop) {
            // Como nos menus: begin já e um quadro com a folha
            // invisível para a foto sair limpa; a folha sobe sem
            // esperar a foto, que cruza em fade quando chega.
            captureToken = backdrop.begin(view)
            withFrameNanos { }
        }
        ready = true
    }
    DisposableEffect(Unit) {
        onDispose {
            captureToken?.let { token -> backdrop.end(token) }
            captureToken = null
        }
    }
    LaunchedEffect(visible, ready) {
        if (visible && !ready) return@LaunchedEffect
        if (visible) dragY.snapTo(0f)
        launch {
            veil.animateTo(
                if (visible) 1f else 0f,
                if (reduceMotion) tween(0) else tween(200, easing = EDITOR_EASE),
            )
        }
        enter.animateTo(
            if (visible) 1f else 0f,
            if (reduceMotion) {
                tween(0)
            } else {
                spring(dampingRatio = 0.92f, stiffness = 300f)
            },
        )
    }
    val pageTint = lerp(palette.background, Color.Black, 0.55f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (captureBackdrop && ready && backdrop.settled &&
                    backdrop.image == null
                ) {
                    Modifier.background(pageTint)
                } else {
                    Modifier
                },
            )
            .background(pageTint.copy(alpha = 0.45f * veil.value))
            .semantics {
                contentDescription = cancelLabel ?: message
                role = Role.Button
            }
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                // Consome sempre: salvando ou saindo, o toque não
                // atravessa para o formulário atrás da folha.
                onClick = { if (visible && enabled) onCancel() },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (captureBackdrop) {
            AlbumMenuBackdropSurface(
                state = backdrop,
                fade = { veil.value },
                veilColor = pageTint,
            )
        }
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                primary = colors.title,
                error = alertDestructiveRed(),
                onSurface = colors.title,
            ),
        ) {
            // Ação única sem Cancelar: ela é o elemento isolado e
            // mora na pílula; o grupo fica só com a mensagem.
            val pillAction = if (cancelLabel == null) actions.singleOrNull() else null
            val groupActions = if (pillAction != null) emptyList() else actions
            Column(
                modifier = Modifier
                    // A mesma largura das folhas e barras de baixo.
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp)
                    .fillMaxWidth()
                    .onSizeChanged { sheetHeightPx = it.height }
                    .graphicsLayer {
                        val p = enter.value
                        val scale = 0.98f + 0.02f * p
                        scaleX = scale
                        scaleY = scale
                        translationY = (1f - p) *
                            (sheetHeightPx + 16.dp.toPx()) + dragY.value
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { })
                    }
                    .pointerInput(visible, enabled) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                if (!visible || !enabled) {
                                    return@detectVerticalDragGestures
                                }
                                change.consume()
                                scope.launch {
                                    val next = dragY.value + dragAmount
                                    dragY.snapTo(
                                        if (next < 0f) {
                                            next.coerceAtLeast(-24.dp.toPx())
                                        } else {
                                            next
                                        },
                                    )
                                }
                            },
                            onDragEnd = {
                                if (visible && enabled &&
                                    dragY.value > 80.dp.toPx()
                                ) {
                                    onCancel()
                                } else {
                                    scope.launch {
                                        dragY.animateTo(
                                            0f,
                                            if (reduceMotion) {
                                                tween(0)
                                            } else {
                                                spring(
                                                    dampingRatio = 0.92f,
                                                    stiffness = 300f,
                                                )
                                            },
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragY.animateTo(
                                        0f,
                                        if (reduceMotion) {
                                            tween(0)
                                        } else {
                                            spring(
                                                dampingRatio = 0.92f,
                                                stiffness = 300f,
                                            )
                                        },
                                    )
                                }
                            },
                        )
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .albumAlertPanel(GROUP_SHAPE, colors, hazeState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Alça: diz que arrasta, sem virar nó no TalkBack.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clearAndSetSemantics { },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(width = 36.dp, height = 5.dp)
                                .background(
                                    colors.title.copy(alpha = 0.30f),
                                    RoundedCornerShape(999.dp),
                                ),
                        )
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.W600,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 2.dp, bottom = 19.dp)
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                            },
                    )
                    groupActions.forEach { action ->
                        AlertRule()
                        AlertAction(
                            label = action.label,
                            emphasised = action.emphasised,
                            destructive = action.destructive,
                            enabled = enabled && visible,
                            onClick = action.onClick,
                        )
                    }
                }
                val pillLabel = cancelLabel ?: pillAction?.label
                if (pillLabel != null) {
                    Spacer(Modifier.height(10.dp))
                    // Cancelar solitário: pílula 100%, separada do grupo.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .albumAlertPanel(SINGLE_ROW_SHAPE, colors, hazeState),
                    ) {
                        AlertAction(
                            label = pillLabel,
                            emphasised = true,
                            destructive = pillAction?.destructive ?: false,
                            enabled = enabled && visible,
                            onClick = pillAction?.onClick ?: onCancel,
                        )
                    }
                }
            }
        }
    }
}

/**
 * "Descartar alterações?" do editor da faixa: Descartar, Salvar ou continuar
 * editando (Cancelar, o toque no véu, o arrasto e o voltar fecham só a folha).
 */
@Composable
fun TrackDiscardAlert(
    visible: Boolean = true,
    palette: ArtworkPalette,
    hazeState: HazeState?,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    onKeep: () -> Unit,
    /** Salvando, nenhuma ação responde: descartar aqui sairia duas vezes. */
    enabled: Boolean = true,
) {
    val haptics = rememberHaptics()
    ConfirmationSheet(
        visible = visible,
        palette = palette,
        hazeState = hazeState,
        message = stringResource(R.string.metadata_discard_title),
        actions = listOf(
            ConfirmationAction(
                label = stringResource(R.string.metadata_discard_action),
                destructive = true,
                onClick = {
                    haptics.play(Haptic.Tap)
                    onDiscard()
                },
            ),
            ConfirmationAction(
                label = stringResource(R.string.metadata_save),
                emphasised = true,
                onClick = {
                    haptics.play(Haptic.Select)
                    onSave()
                },
            ),
        ),
        cancelLabel = stringResource(R.string.cancel),
        onCancel = {
            haptics.play(Haptic.Tap)
            onKeep()
        },
        enabled = enabled,
    )
}

/** "Trocar pelo original?" — só aparece quando há edição para perder. */
@Composable
private fun TrackFillOriginalAlert(
    visible: Boolean = true,
    palette: ArtworkPalette,
    onFill: () -> Unit,
    onKeep: () -> Unit,
    hazeState: HazeState? = null,
    enabled: Boolean = true,
) {
    val haptics = rememberHaptics()
    ConfirmationSheet(
        visible = visible,
        palette = palette,
        hazeState = hazeState,
        message = stringResource(R.string.metadata_fill_original_confirm),
        actions = listOf(
            ConfirmationAction(
                label = stringResource(R.string.metadata_fill_original_do),
                emphasised = true,
                onClick = {
                    haptics.play(Haptic.Select)
                    onFill()
                },
            ),
        ),
        cancelLabel = stringResource(R.string.cancel),
        onCancel = {
            haptics.play(Haptic.Tap)
            onKeep()
        },
        enabled = enabled,
    )
}


// A FAIXA LOCAL, NO MESMO EDITOR ----------------------------------------------
//
// Adicionar um arquivo do celular (ou reapontar a linha para outro arquivo)
// abre o mesmo editor das tags das faixas normais: página focada sobre o
// fundo tingido pela capa, Cancelar/Pronto do chrome compartilhado, campos
// cápsula, artistas em cápsulas com busca, Explícito azul e a folha da capa
// com a resolução. O que muda é só o dado: o "original" são as tags do
// arquivo, o álbum é o de destino (fixo, como nas tags) e o Pronto nasce
// aceso, porque há uma faixa para gravar mesmo sem tocar em nada.

/**
 * O pedido de abrir o editor local, já com as tags do arquivo lidas: o host
 * lê o arquivo antes de compor a página, para o rascunho nascer com os
 * valores de verdade em vez de piscar vazio e preencher depois.
 */
class LocalTrackEditRequest(
    val uri: Uri,
    /** O arquivo como o leitor de tags o viu: título, artista, capa, duração. */
    val fileSong: Song,
    val albumId: String,
    val albumTitle: String?,
    /** A capa do álbum de destino: tinge a página se o arquivo não tiver capa. */
    val albumCover: String?,
    /** Onde a linha nasce: o fim da lista, ou o número que ela já tem. */
    val position: Int,
    /** A linha reapontada, quando não é uma faixa nova. */
    val replacing: LocalTrack?,
)

/**
 * O rascunho do editor local, no molde do [TrackEditDraft]: o estado inicial
 * é o que a página mostra ao abrir (as tags do arquivo, ou os valores já
 * salvos da linha reapontada) e o "sujo" se mede contra ele — é ele que
 * decide a confirmação do Cancelar. O "original" do Preencher são sempre
 * as tags do arquivo escolhido.
 */
@Stable
class LocalTrackEditDraft(private val request: LocalTrackEditRequest) {
    /** O id da linha: o da reapontada, ou um novo que não muda mais. */
    val id: String = request.replacing?.id ?: "lt_" + UUID.randomUUID()

    /** O álbum de destino, para o host conferir de quem é a cor da página. */
    val albumId: String get() = request.albumId

    // As tags do arquivo: o original do Preencher. "Unknown Artist" é o
    // leitor dizendo que não sabe, não um nome para virar cápsula.
    val originalTitle: String = request.fileSong.title
    private val originalArtists: List<EditArtist> =
        creditedArtistsOf(request.fileSong)
            .filterNot {
                it.name.equals("Unknown Artist", ignoreCase = true) ||
                    it.name == "<unknown>"
            }
            .map { EditArtist(it.name, it.browseId) }
    /** A linha de artista do arquivo, para o cabeçalho quando a cápsula esvazia. */
    val originalArtistLine: String
        get() = originalArtists.joinToString(", ") { it.name }

    private val originalCover: String? =
        request.fileSong.thumbnailUrl?.takeIf { it.isNotBlank() }

    private val initialTitle: String = request.replacing?.title ?: originalTitle
    private val initialArtists: List<EditArtist> =
        request.replacing?.artists
            ?.map { EditArtist(it.name, it.browseId) }
            ?.takeIf { it.isNotEmpty() }
            ?: originalArtists
    private val initialNumber: Int = request.replacing?.number ?: request.position
    // O disco da tag do arquivo é o original do Preencher; o que a página
    // mostra ao abrir é o da linha reapontada, ou esse mesmo da tag numa
    // faixa nova — arquivo de disco 2 já entra no disco 2.
    private val originalDisc: Int? = request.fileSong.discNumber
    private val initialDisc: Int? = request.replacing?.disc ?: originalDisc
    // Linha existente sem capa própria continua sem: herdar a capa crua
    // do arquivo aqui gravava a URI dela sem importar no Pronto. O
    // cabeçalho cai para a capa do álbum e o Preencher traz a do arquivo.
    private val initialCover: String? =
        if (request.replacing != null) request.replacing.cover else originalCover
    private val initialExplicit: Boolean = request.replacing?.explicit ?: false
    private val initialUseAlbumCover: Boolean =
        request.replacing?.useAlbumCover ?: false

    var title by mutableStateOf(initialTitle)
    var artists by mutableStateOf(initialArtists)
    var number by mutableStateOf(initialNumber.toString())
    var disc by mutableStateOf(initialDisc?.toString().orEmpty())
    var explicit by mutableStateOf(initialExplicit)

    /** A capa que a página mostra, antes da foto escolhida nesta sessão. */
    var cover by mutableStateOf(initialCover)

    /** A foto escolhida nesta sessão, ainda não importada. */
    var picked by mutableStateOf<Uri?>(null)

    /**
     * A capa é a do álbum, por referência viva (ver LocalTrack): o cabeçalho
     * e o fundo mostram a capa atual do álbum — a do rascunho do editor,
     * quando o fluxo veio dele — e o Pronto grava só a referência, sem
     * importar imagem nenhuma. Escolher imagem própria ou preencher com o
     * original desliga e volta à capa do arquivo/escolhida.
     */
    var useAlbumCover by mutableStateOf(initialUseAlbumCover)

    /**
     * A capa atual do álbum, para a folha oferecer a referência. Capa que
     * o host já traz local (escolhida/salva no editor) manda; remota cai
     * para a cópia local do download, que abre sem rede.
     */
    val albumCover: String?
        get() {
            val offered = request.albumCover?.takeIf { it.isNotBlank() }
            val offeredLocal = offered?.startsWith("file:") == true ||
                offered?.startsWith("content:") == true
            return if (offeredLocal) {
                offered
            } else {
                localAlbumCover(request.albumId) ?: offered
            }
        }

    /**
     * Uma linha de resolução da folha da capa foi tocada: a preferência já
     * gravou, e o Pronto encolhe a capa desta linha no novo teto, como nas
     * tags — por isso conta como sujeira do Cancelar.
     */
    var resolutionChanged by mutableStateOf(false)

    var saving by mutableStateOf(false)
    var saveAttempted by mutableStateOf(false)

    /**
     * As fontes da capa em ordem: foto escolhida; com a referência viva, a
     * capa do álbum primeiro e a própria de reserva; sem ela, capa da
     * linha/arquivo e o álbum de reserva, como sempre.
     */
    val coverSources: List<String>
        get() = if (useAlbumCover && picked == null) {
            listOfNotNull(
                albumCover,
                cover?.takeIf { it.isNotBlank() },
            ).distinct()
        } else {
            listOfNotNull(
                picked?.toString()?.takeIf { it.isNotBlank() },
                cover?.takeIf { it.isNotBlank() },
                albumCover,
            ).distinct()
        }


    val titleMissing: Boolean get() = title.isBlank()

    /** Vazio quer dizer "a posição vale", como nas tags. */
    val numberInvalid: Boolean
        get() = number.trim().isNotEmpty() &&
            (number.trim().toIntOrNull() ?: 0) !in 1..999

    /** Vazio é sem disco, como nas tags. */
    val discInvalid: Boolean
        get() = disc.trim().isNotEmpty() &&
            (disc.trim().toIntOrNull() ?: 0) !in 1..99

    val canSave: Boolean get() = !titleMissing && !numberInvalid && !discInvalid

    /** Mexeu desde que abriu: é o que pede confirmação para cancelar. */
    val dirty: Boolean
        get() =
            picked != null ||
                resolutionChanged ||
                useAlbumCover != initialUseAlbumCover ||
                cover != initialCover ||
                title.trim() != initialTitle.trim() ||
                artists.map { it.name to it.browseId } !=
                    initialArtists.map { it.name to it.browseId } ||
                // Número vazio grava a posição de abertura: não é sujeira.
                (number.trim().toIntOrNull() ?: initialNumber) != initialNumber ||
                disc.trim().toIntOrNull() != initialDisc ||
                explicit != initialExplicit

    /**
     * O "Preencher com o original": volta às tags do arquivo — título,
     * artistas, disco e capa. A posição não mexe (ela é o lugar da linha
     * neste álbum, não uma tag) e o Explícito também não (o arquivo não o
     * declara; apagar seria inventar um original). Não grava nada
     * sozinho; o Pronto grava.
     */
    fun fillOriginal() {
        title = originalTitle
        artists = originalArtists
        disc = originalDisc?.toString().orEmpty()
        cover = originalCover
        picked = null
        // O original é a capa do arquivo: a referência ao álbum sai junto.
        useAlbumCover = false
        saveAttempted = false
    }

    /** O número que o Pronto grava: o digitado, ou a posição de abertura. */
    fun savedNumber(): Int =
        number.trim().toIntOrNull()?.takeIf { it in 1..999 } ?: initialNumber

    /** A linha pronta para o registro, com a capa já importada. */
    fun toLocalTrack(savedCover: String?): LocalTrack = LocalTrack(
        id = id,
        albumId = request.albumId,
        albumTitle = request.albumTitle ?: request.replacing?.albumTitle,
        uri = request.uri.toString(),
        path = request.fileSong.localPath,
        title = title.trim(),
        artists = artists.map { ArtistRef(it.name, it.browseId) },
        number = savedNumber(),
        disc = disc.trim().toIntOrNull()?.takeIf { it in 1..99 },
        durationText = request.fileSong.durationText,
        cover = savedCover,
        addedAt = request.replacing?.addedAt ?: System.currentTimeMillis(),
        explicit = explicit,
        useAlbumCover = useAlbumCover,
    )

    /** A capa mudou de verdade nesta sessão (foto nova ou outra fonte). */
    val coverChanged: Boolean get() = picked != null || cover != initialCover

    /** Faixa nova (não reapontada): a capa embutida vira arquivo do app. */
    val isNew: Boolean get() = request.replacing == null
}

/**
 * A página do editor local: o mesmo corpo das tags ([TrackEditorForm]), com
 * Cancelar/Pronto flutuando no chrome compartilhado sobre o véu do topo, a
 * folha da capa e os alertas de descartar/preencher — tudo no material da
 * página tingida. O Pronto nasce aceso (há faixa para gravar); o Cancelar
 * descarta sem adicionar, pedindo confirmação só se mexeu.
 */
@Composable
fun LocalTrackEditorPage(
    draft: LocalTrackEditDraft,
    albumTitle: String?,
    contentPadding: PaddingValues,
    palette: ArtworkPalette,
    onCancel: () -> Unit,
    onSave: (LocalTrack) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    var confirmDiscard by remember(draft.id) { mutableStateOf(false) }
    var confirmFill by remember(draft.id) { mutableStateOf(false) }
    var coverSheetOpen by remember(draft.id) { mutableStateOf(false) }
    // Saindo: a página continua composta durante a animação, mas inerte —
    // voltar ou tocar de novo não reabre alerta nem regrava.
    var closing by remember(draft.id) { mutableStateOf(false) }
    // O desfoque/vidro desta página amostra o formulário, não a página do
    // álbum atrás dela: fonte própria, como o cartão do editor do álbum.
    val pageHaze = remember(draft.id) { HazeState() }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && !draft.saving) {
            draft.picked = uri
            // Imagem própria escolhida: a referência ao álbum desliga.
            // Cancelar o seletor não mexe em nada.
            draft.useAlbumCover = false
        }
    }

    fun requestCancel() {
        if (draft.saving || closing) return
        if (draft.dirty) {
            confirmDiscard = true
        } else {
            closing = true
            onCancel()
        }
    }

    fun save() {
        if (draft.saving || closing) return
        if (!draft.canSave) {
            draft.saveAttempted = true
            return
        }
        draft.saving = true
        scope.launch {
            try {
                // A capa escolhida (ou a embutida no arquivo) vira arquivo
                // do app, no mesmo canto e no mesmo teto de resolução das
                // outras faixas. Linha reapontada sem capa mexida mantém a
                // capa salva como está, sem reimportar.
                val maxSide = AppSettings.coverMaxSide.value
                val picked = draft.picked
                // Temporário primeiro, troca só no sucesso: falha não
                // apaga a capa que a linha já tinha.
                suspend fun importCover(source: String): String? =
                    importCoverSafely(
                        context,
                        "local:" + draft.id,
                        Uri.parse(source),
                        maxSide = maxSide,
                    )
                // Resolução nova só encolhe capa que passa do teto, como o
                // shrink das tags: reimportar sempre recomprimia sem ganho
                // (e subir o teto não recupera detalhe da capa salva).
                suspend fun coverExceeds(source: String): Boolean =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val bounds = android.graphics.BitmapFactory.Options()
                                .apply { inJustDecodeBounds = true }
                            context.contentResolver
                                .openInputStream(Uri.parse(source))
                                ?.use { stream ->
                                    android.graphics.BitmapFactory
                                        .decodeStream(stream, null, bounds)
                                }
                            maxOf(bounds.outWidth, bounds.outHeight) > maxSide
                        }.getOrDefault(false)
                    }
                var importAttempted = picked != null ||
                    (
                        !(draft.useAlbumCover && !draft.resolutionChanged) &&
                            draft.cover != null &&
                            (draft.coverChanged || draft.isNew)
                        )
                val imported = when {
                    picked != null -> importCover(picked.toString())
                    // Referência viva à capa do álbum: nada importa, nada
                    // duplica — o Pronto grava só a referência.
                    draft.useAlbumCover && !draft.resolutionChanged -> null
                    draft.coverChanged || draft.isNew ->
                        draft.cover?.let { importCover(it) }
                    draft.resolutionChanged ->
                        draft.cover
                            ?.takeIf { coverExceeds(it) }
                            ?.also { importAttempted = true }
                            ?.let { importCover(it) }
                    else -> null
                }
                if (importAttempted && imported == null &&
                    (picked != null || (draft.coverChanged && !draft.isNew))
                ) {
                    // A foto escolhida (ou a capa que o Preencher trouxe)
                    // não importou: erro avisado, não um salvar sem capa
                    // nem com a anterior apagada. O editor continua
                    // aberto com o rascunho para tentar de novo.
                    android.widget.Toast.makeText(
                        context,
                        R.string.album_editor_cover_import_failed,
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                    draft.saving = false
                    return@launch
                }
                if (importAttempted && imported == null) {
                    // Faixa nova com capa embutida ilegível, ou encolher
                    // para a resolução nova falhou: avisa e segue — sem
                    // capa própria no primeiro caso (herda a do álbum),
                    // com a capa de antes intacta no segundo.
                    android.widget.Toast.makeText(
                        context,
                        R.string.album_editor_cover_import_failed,
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
                // Capa nova/embutida que não importou não vira URI morta
                // gravada na linha: sem capa, o cabeçalho herda a do álbum.
                // Com a referência viva, a capa própria de antes fica
                // guardada por baixo (desligar volta a ela); faixa nova não
                // guarda a embutida crua, que poderia morrer com o arquivo.
                val savedCover = imported ?: draft.cover.takeUnless {
                    draft.coverChanged || draft.isNew
                }
                if (savedCover == null && !draft.isNew) {
                    // A capa saiu pelo Preencher: o arquivo importado da
                    // linha não fica órfão no aparelho.
                    CoverStore.delete(context, "local:" + draft.id)
                }
                closing = true
                onSave(draft.toLocalTrack(savedCover))
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                android.widget.Toast.makeText(
                    context,
                    R.string.something_went_wrong,
                    android.widget.Toast.LENGTH_LONG,
                ).show()
                draft.saving = false
            }
        }
    }

    // Voltar fecha a folha/alerta aberto; sem nenhum, é o Cancelar.
    BackHandler(enabled = !closing) {
        when {
            coverSheetOpen -> coverSheetOpen = false
            confirmFill -> confirmFill = false
            confirmDiscard -> if (!draft.saving) confirmDiscard = false
            else -> requestCancel()
        }
    }

    val barColors = rememberPageBarColors(palette = palette, active = true)
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            // Página focada sobre a do álbum, que continua composta atrás:
            // toque em espaço vazio morre aqui, não aciona a tracklist.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Box(Modifier.fillMaxSize().hazeSource(pageHaze)) {
            TrackEditorForm(
                palette = palette,
                contentPadding = contentPadding,
                scrollState = rememberScrollState(),
                coverSources = draft.coverSources,
                headerTitle = draft.title.ifBlank { draft.originalTitle },
                headerTitleIsPlaceholder = draft.title.isBlank(),
                headerArtist = draft.artists.joinToString(", ") { it.name }
                    .ifBlank { draft.originalArtistLine },
                headerArtistIsPlaceholder = draft.artists.isEmpty(),
                saving = draft.saving,
                saveAttempted = draft.saveAttempted,
                canSave = draft.canSave,
                titleMissing = draft.titleMissing,
                title = draft.title,
                onTitleChange = { draft.title = it },
                artists = draft.artists,
                onArtistsChange = { draft.artists = it },
                albumName = albumTitle.orEmpty(),
                numberLabel = stringResource(R.string.local_track_position),
                number = draft.number,
                onNumberChange = { draft.number = it },
                numberInvalid = draft.numberInvalid,
                disc = draft.disc,
                onDiscChange = { draft.disc = it },
                discInvalid = draft.discInvalid,
                explicit = draft.explicit,
                onExplicitChange = { draft.explicit = it },
                footerNote = stringResource(R.string.local_track_note),
                onCoverClick = { if (!draft.saving) coverSheetOpen = true },
                onFillOriginal = {
                    if (draft.dirty) confirmFill = true else draft.fillOriginal()
                },
            )
        }
        // O véu do topo e Cancelar/Pronto: o mesmo chrome das tags.
        EditorEdgeVeil(
            color = palette.background,
            hazeState = pageHaze,
            blur = barColors.paint != PageBarPaint.Solid,
            fromTop = true,
            fadeFraction = 44.dp / (topBarHeight() + 44.dp),
            alpha = { 1f },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topBarHeight() + 44.dp),
        )
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            EditorTopButton(
                text = stringResource(R.string.cancel),
                palette = palette,
                hazeState = pageHaze,
                emphasised = true,
                primary = false,
                enabled = !draft.saving && !closing,
                dimmed = draft.saving,
                onClick = { requestCancel() },
            )
            EditorTopButton(
                text = if (draft.saving) {
                    stringResource(R.string.album_editor_saving)
                } else {
                    stringResource(R.string.album_info_done)
                },
                palette = palette,
                hazeState = pageHaze,
                emphasised = true,
                primary = true,
                enabled = !draft.saving && !closing,
                // Pronto aceso desde o início: há uma faixa para gravar,
                // mesmo sem tocar em nada.
                dimmed = false,
                onClick = { save() },
            )
        }
    }

    // ---- A folha da capa, a mesma das tags ----
    AnimatedVisibility(
        visible = coverSheetOpen,
        enter = fadeIn(tween(0)),
        // A folha reverte a própria mola; o fade é só o teto
        // de segurança para ela desmontar depois de deslizar.
        exit = fadeOut(
            tween(
                editorMs(reduceMotion, 160),
                delayMillis = editorMs(reduceMotion, 260),
            ),
        ),
    ) {
        TrackCoverSheet(
            visible = coverSheetOpen,
            palette = palette,
            hazeState = pageHaze,
            saving = draft.saving,
            onResolutionChanged = { draft.resolutionChanged = true },
            onChooseImage = {
                coverSheetOpen = false
                picker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                    ),
                )
            },
            onDismiss = { coverSheetOpen = false },
            albumCover = draft.albumCover,
            useAlbumCover = draft.useAlbumCover,
            onUseAlbumCover = {
                // Tocar de novo desliga e a capa própria guardada por baixo
                // reaparece; ligar descarta a foto escolhida e ainda não
                // salva — o check e o cabeçalho contam a mesma história.
                if (draft.useAlbumCover) {
                    draft.useAlbumCover = false
                } else {
                    draft.picked = null
                    draft.useAlbumCover = true
                }
                coverSheetOpen = false
            },
        )
    }

    // ---- Descartar: sair sem adicionar (ou sem reapontar) ----
    AnimatedVisibility(
        visible = confirmDiscard,
        enter = fadeIn(tween(0)),
        // A folha reverte a própria mola; o fade é só o teto
        // de segurança para ela desmontar depois de deslizar.
        exit = fadeOut(
            tween(
                editorMs(reduceMotion, 160),
                delayMillis = editorMs(reduceMotion, 260),
            ),
        ),
    ) {
        TrackDiscardAlert(
            visible = confirmDiscard,
            palette = palette,
            hazeState = pageHaze,
            enabled = !draft.saving,
            onDiscard = {
                if (!draft.saving) {
                    confirmDiscard = false
                    closing = true
                    onCancel()
                }
            },
            onSave = {
                confirmDiscard = false
                save()
            },
            onKeep = { confirmDiscard = false },
        )
    }

    // ---- "Trocar pelo original?" antes de preencher com as tags do arquivo ----
    AnimatedVisibility(
        visible = confirmFill,
        enter = fadeIn(tween(0)),
        // A folha reverte a própria mola; o fade é só o teto
        // de segurança para ela desmontar depois de deslizar.
        exit = fadeOut(
            tween(
                editorMs(reduceMotion, 160),
                delayMillis = editorMs(reduceMotion, 260),
            ),
        ),
    ) {
        TrackFillOriginalAlert(
            visible = confirmFill,
            palette = palette,
            hazeState = pageHaze,
            enabled = !draft.saving,
            onFill = {
                if (!draft.saving) {
                    draft.fillOriginal()
                    confirmFill = false
                }
            },
            onKeep = { confirmFill = false },
        )
    }
}
