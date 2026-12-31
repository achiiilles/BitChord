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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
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
import com.music.bitchord.data.metadata.CoverStore
import com.music.bitchord.data.metadata.TrackEdit
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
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
import com.music.bitchord.data.LocalMediaRepository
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
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import kotlinx.coroutines.withTimeoutOrNull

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
    enabled: Boolean = true,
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
            enabled = enabled,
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
    // O estado salvo com que a página abriu: é contra ele que o "sujo" se
    // mede. Abrir uma faixa já editada sem tocar em nada é abrir limpo — o
    // Pronto apaga e sair não pede confirmação. Comparar com o original do
    // catálogo (como antes) abria toda faixa editada já "suja".
    private val initialTitle: String = initial?.title ?: originalTitle
    private val initialArtists: List<EditArtist> = initial?.artists ?: originalArtists
    private val initialNumber: String =
        (initial?.number ?: originalNumber)?.toString().orEmpty()
    private val initialExplicit: Boolean = initial?.explicit ?: originalExplicit ?: false
    private val initialExtras: MetadataExtras = initial?.extras ?: MetadataExtras()

    var title by mutableStateOf(initialTitle)
    var artists by mutableStateOf(initialArtists)
    var number by mutableStateOf(initialNumber)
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

    /** O que o check precisa: nada de Título nem de Nº errado. */
    val canSave: Boolean get() = !titleMissing && !numberInvalid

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
        val newCover = importedCover ?: if (savedCoverRemoved) null else initial?.cover
        return TrackEdit(
            title = newTitle,
            artists = newArtists,
            number = number.toIntOrNull()?.takeIf { it in 1..999 && it != originalNumber },
            cover = newCover,
            originalTitle = originalTitle,
            originalArtist = initial?.originalArtist ?: originalArtist,
            originalArtists = originalArtists,
            originalNumber = originalNumber,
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
// A mesma linguagem dos painéis do editor do álbum, sobre o fundo tingido
// pela capa: campo de uma linha é cápsula de verdade (véu da tinta sobre o
// fundo assentado, fio do chrome, respiro de 20dp), o cabeçalho da capa é
// um cartão de identidade no tom do chrome da página (pageBar.container, um
// degrau acima do fundo, sem escurecer com preto) e a ação secundária mora
// numa lista agrupada de raio concêntrico. A margem lateral é 20dp, a mesma
// das pílulas Cancelar/Pronto do topo, para as duas colunas baterem.

/** A margem lateral: a das pílulas do topo (20dp). */
private val EDITOR_GUTTER = 20.dp

/** O raio do cartão do cabeçalho, contínuo como os menus do app. */
private val GROUP_SHAPE: CornerBasedShape = RoundedCornerShape(28.dp).continuous()

/** O recuo do conteúdo dentro do cartão do cabeçalho. */
private val GROUP_INSET = 16.dp

/** A capa do cabeçalho de identidade: protagonista sem virar buraco. */
private val COVER_THUMB = 72.dp

/** O raio da capa dentro do cartão: concêntrico com ele. */
private val COVER_SHAPE: CornerBasedShape = RoundedCornerShape(14.dp).continuous()

/** A folga entre a capa e a coluna de texto ao lado dela. */
private val COVER_GAP = 14.dp

/** O respiro entre uma seção e a próxima. */
private val SECTION_GAP = 24.dp

/** O respiro entre um campo e o próximo. */
private val FIELD_GAP = 16.dp

/** A altura de um campo cápsula e de uma linha tocável. */
private val ROW_TOUCH = 52.dp

/**
 * A superfície de um campo cápsula, a mesma dos painéis do editor do álbum:
 * véu da tinta a 7% sobre o fundo já assentado nos três materiais (sólido,
 * desfocado e vidro leem o mesmo desenho, porque o véu mora sobre a página
 * tingida e não amostra nada), fio do chrome e respiro de 20dp para o texto
 * não colar na curva.
 */
@Composable
private fun Modifier.trackCapsuleSurface(edge: Color): Modifier = this
    .clip(CircleShape)
    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f))
    .border(1.dp, edge, CircleShape)

/** O rótulo de um campo: pequeno, semibold, alinhado à curva da cápsula. */
@Composable
private fun TrackFieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

/**
 * O editor da faixa como página focada, na linguagem dos painéis do editor
 * do álbum, sobre o fundo tingido.
 *
 * De cima para baixo: o cabeçalho de identidade (capa menor, título e
 * artista ao vivo ao lado e a cápsula de trocar, com as opções dela na folha
 * do host), "Informações" com Título, Artistas, Álbum, Nº e Explícito em
 * campos cápsula, e a lista agrupada final com "Preencher com o original" e
 * o rodapé. Miniplayer e barra de navegação somem enquanto ela está aberta
 * (o host cuida disso): tela de editar é tela de editar.
 *
 * O fundo é o da página de álbum, e vem da paleta da capa: o host já passa
 * [palette] por esta rota (MainActivity, albumPage, com TrackEditor na lista) e
 * a página a pinta de ponta a ponta. Cancelar/Pronto e o véu do topo são do
 * host, no mesmo chrome do editor do álbum; a folha da capa também mora no
 * host, para ficar por cima das barras de baixo como os menus do app.
 */
@Composable
fun TrackEditorPage(
    draft: TrackEditDraft,
    contentPadding: PaddingValues,
    palette: ArtworkPalette,
    onCoverClick: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
) {
    var confirmFill by remember(draft.videoId) { mutableStateOf(false) }
    val reduceMotion = rememberReduceMotion()
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(draft.saveAttempted, draft.titleMissing) {
        if (draft.saveAttempted && draft.titleMissing) titleFocus.requestFocus()
    }
    // Voltar com a confirmação aberta fecha só ela, não a página.
    BackHandler(enabled = confirmFill) { confirmFill = false }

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
                    TrackSaveError(draft)
                    Spacer(Modifier.height(12.dp))
                }
            }
            TrackCoverGroup(
                colors = barColors,
                sources = draft.coverSources,
                title = draft.title.ifBlank { draft.originalTitle },
                titleIsPlaceholder = draft.title.isBlank(),
                artist = draft.artists.joinToString(", ") { it.name }
                    .ifBlank { draft.originalArtist },
                artistIsPlaceholder = draft.artists.isEmpty(),
                enabled = !draft.saving,
                onOpen = onCoverClick,
            )
            Spacer(Modifier.height(SECTION_GAP))
            TrackSectionHeader(stringResource(R.string.metadata_info_section))
            TrackField(
                label = stringResource(R.string.metadata_title),
                value = draft.title,
                onValueChange = { draft.title = it },
                enabled = !draft.saving,
                error = if (draft.saveAttempted && draft.titleMissing) {
                    stringResource(R.string.metadata_error_title)
                } else {
                    null
                },
                edge = barColors.edge,
                focusRequester = titleFocus,
            )
            Spacer(Modifier.height(FIELD_GAP))
            TrackArtistsRow(
                palette = palette,
                colors = barColors,
                artists = draft.artists,
                onChange = { draft.artists = it },
                enabled = !draft.saving,
            )
            Spacer(Modifier.height(FIELD_GAP))
            TrackStoredRow(
                label = stringResource(R.string.metadata_album_name),
                value = draft.currentAlbum.orEmpty(),
                edge = barColors.edge,
            )
            Spacer(Modifier.height(FIELD_GAP))
            TrackField(
                label = stringResource(R.string.metadata_number),
                value = draft.number,
                onValueChange = { draft.number = it.filter(Char::isDigit).take(3) },
                enabled = !draft.saving,
                hint = stringResource(R.string.metadata_number_hint),
                error = if (draft.saveAttempted && draft.numberInvalid) {
                    stringResource(R.string.metadata_error_number)
                } else {
                    null
                },
                keyboardType = KeyboardType.Number,
                edge = barColors.edge,
            )
            Spacer(Modifier.height(FIELD_GAP))
            TrackToggleRow(
                label = stringResource(R.string.metadata_explicit),
                checked = draft.explicit,
                onCheckedChange = { draft.explicit = it },
                enabled = !draft.saving,
                edge = barColors.edge,
            )
            Spacer(Modifier.height(SECTION_GAP))
            TrackFillOriginalRow(
                colors = barColors,
                enabled = !draft.saving,
                onClick = {
                    // A confirmação é para não perder edição não salva;
                    // sem nada sujo, preencher é direto (e fica sujo se
                    // havia edição salva para apagar).
                    if (draft.dirty) confirmFill = true else draft.fillOriginal()
                },
            )
            Spacer(Modifier.height(10.dp))
            TrackFooterNote(stringResource(R.string.metadata_priority_note))
            Spacer(Modifier.height(24.dp))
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
        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
    )
}

/**
 * O cabeçalho de identidade da faixa: capa menor, título e artista ao vivo
 * ao lado e a cápsula de trocar — o cartão inteiro responde à pressão e
 * abre a folha da capa do host (escolher imagem, resolução). Nada de
 * retângulo oco com "Toque para trocar" solto: quem a faixa é aparece aqui,
 * e a affordance é a cápsula.
 */
@Composable
private fun TrackCoverGroup(
    colors: PageBarColors,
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
            .clip(GROUP_SHAPE)
            .background(colors.container)
            .border(colors.edgeWidth, colors.edge, GROUP_SHAPE)
            .padding(GROUP_INSET),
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
                    fontSize = 17.sp,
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
            Spacer(Modifier.height(10.dp))
            // A affordance de trocar: cápsula discreta com o símbolo de
            // foto, no mesmo véu dos campos. O toque é do cartão inteiro.
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                    )
                    .border(1.dp, colors.edge, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    SfIcons.Photo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = coverTapLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Um campo cápsula, na linguagem dos painéis do editor do álbum: rótulo
 * pequeno acima, pílula de verdade embaixo (raio = metade da altura,
 * respiro de 20dp) e o fio acendendo na cor da página quando ganha foco.
 * A dica mora dentro da cápsula vazia, discreta, sem linha extra.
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
    edge: Color,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val reduceMotion = rememberReduceMotion()
    val focusGlow by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(editorMs(reduceMotion, 160)),
        label = "trackFieldFocus",
    )
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxWidth()) {
        TrackFieldLabel(label)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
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
                .fillMaxWidth()
                .heightIn(min = ROW_TOUCH)
                .then(
                    if (focusRequester != null) {
                        Modifier.focusRequester(focusRequester)
                    } else {
                        Modifier
                    },
                )
                .editorBringIntoViewOnFocus()
                .onFocusChanged { focused = it.isFocused }
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f),
                )
                .border(
                    1.dp,
                    lerp(edge, accent.copy(alpha = 0.30f), focusGlow),
                    CircleShape,
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            decorationBox = { inner ->
                if (value.isEmpty() && hint != null) {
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
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp),
                )
            }
        }
    }
}

/**
 * Os artistas, pelo mesmo campo do editor do álbum (cápsulas, busca e
 * resultados), sem pedir foco ao abrir e podendo ficar vazio. A busca é a
 * mesma cápsula dos outros campos (52dp, respiro de 20dp) e os resultados
 * vêm agrupados no raio concêntrico, como no painel.
 */
@Composable
private fun TrackArtistsRow(
    palette: ArtworkPalette,
    colors: PageBarColors,
    artists: List<EditArtist>,
    onChange: (List<EditArtist>) -> Unit,
    enabled: Boolean = true,
) {
    Column(Modifier.fillMaxWidth()) {
        TrackFieldLabel(stringResource(R.string.metadata_artists))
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
            autoFocus = false,
            bringIntoViewOnFocus = true,
            searchFieldPadH = 20.dp,
            searchFieldPadV = 16.dp,
            groupedResults = true,
        )
    }
}

/** Um valor que a faixa só mostra, porque ele é do álbum: Álbum. */
@Composable
private fun TrackStoredRow(label: String, value: String, edge: Color) {
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $value"
            },
    ) {
        TrackFieldLabel(label)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_TOUCH)
                .trackCapsuleSurface(edge)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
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
            )
        }
    }
}

/**
 * Explícito: linha cápsula enxuta, inteira tocável, o interruptor é o
 * desenho (o azul é o padrão do app inteiro e fica). A vibração vem do
 * próprio IosSwitch, que vibra quando o valor vira, por qualquer caminho.
 */
@Composable
private fun TrackToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    edge: Color,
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
            .trackCapsuleSurface(edge)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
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
 * "Preencher com o original" como linha de lista agrupada iOS: contêiner de
 * raio concêntrico no véu dos campos, símbolo de reverter, texto à esquerda
 * e chevron — ação secundária, sem gritar mais que o Pronto. A nota de
 * prioridade é o rodapé da seção, embaixo dela.
 */
@Composable
private fun TrackFillOriginalRow(
    colors: PageBarColors,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val haptics = rememberHaptics()
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_TOUCH)
            .semantics(mergeDescendants = true) {}
            .editorPressable(scale = 0.99f, pressedAlpha = 0.85f, enabled = enabled) {
                haptics.play(Haptic.Tap)
                onClick()
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f))
            .border(1.dp, colors.edge, shape)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            SfIcons.Revert,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.metadata_fill_original),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Icon(
            SfIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(14.dp),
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
    Row(
        modifier = Modifier.padding(start = 4.dp),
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
 * [TrackEditDraft.resolutionChanged], para o Pronto encolher também a
 * capa que esta faixa já tem salva.
 */
@Composable
fun TrackCoverSheet(
    palette: ArtworkPalette,
    /** A fonte de borrão do host, para o painel no BlurTint. */
    hazeState: HazeState?,
    draft: TrackEditDraft,
    onChooseImage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = rememberPageBarColors(palette = palette, active = true)
    val shape = IosMenuShape
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceMotion = rememberReduceMotion()
    val coverMaxSide by AppSettings.coverMaxSide.collectAsStateWithLifecycle()

    // O mesmo fundo dos menus do ⋮ da página do álbum: foto da janela,
    // desfocada, com véu tingido por cima. Desfoca em qualquer versão,
    // inclusive Android 11. Sem foto, fica só o véu tingido.
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val backdrop = rememberAlbumMenuBackdrop()
    var captureToken by remember { mutableStateOf<Int?>(null) }
    var ready by remember { mutableStateOf(false) }
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // A folha abre sobre a pagina: o campo que tinha o foco o perde e o
        // teclado desce, em vez de ficar cobrindo as opções da capa.
        focusManager.clearFocus()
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
    // Sem foto (captura falhou), o chão é o fundo tingido da página com o véu
    // por cima — nunca preto puro. Com desfoque reduzido a página continua
    // visível sob o véu, como nos menus do álbum.
    val pageTint = lerp(palette.background, Color.Black, 0.55f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!reduceDynamicBlur && ready && backdrop.image == null) {
                    Modifier.background(pageTint)
                } else {
                    Modifier
                },
            )
            // Reduzir desfoque: véu tingido da página, não preto.
            .then(
                if (reduceDynamicBlur) {
                    Modifier.background(pageTint.copy(alpha = 0.45f))
                } else {
                    Modifier
                },
            )
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (!reduceDynamicBlur) {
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
                        .graphicsLayer {
                            val p = enter.value
                            val scale = 0.98f + 0.02f * p
                            scaleX = scale
                            scaleY = scale
                            translationY = (1f - p) * 16.dp.toPx()
                            alpha = p
                        }
                        // O painel do alerta, nos três modos: antes o
                        // BlurTint era surface cinza do tema com o tom
                        // por cima, sem frost nenhum.
                        .albumAlertPanel(shape, colors, hazeState)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    AlertAction(
                        label = stringResource(R.string.metadata_choose_cover),
                        emphasised = false,
                        enabled = !draft.saving,
                        onClick = onChooseImage,
                    )
                    AlertRule()
                    Text(
                        text = stringResource(R.string.metadata_cover_resolution),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 2.dp),
                    )
                    // 2000 para a capa em 3:4 de largura toda: 1000 era ampliada.
                    listOf(2000, 1000, 600, 300).forEach { side ->
                        TrackCoverResolutionRow(
                            label = stringResource(
                                R.string.metadata_cover_resolution_value,
                                side,
                            ),
                            selected = coverMaxSide == side,
                            enabled = !draft.saving,
                            onClick = {
                                // A preferência grava já; a flag é o que
                                // faz o Pronto rodar o shrink na capa
                                // existente em vez de só sair limpo.
                                draft.resolutionChanged = true
                                AppSettings.setCoverMaxSide(side)
                            },
                        )
                    }
                    Text(
                        text = stringResource(R.string.metadata_cover_resolution_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    )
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

/** Uma resolução da folha, na métrica do AlertAction, com o check na que vale. */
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ACTION_HEIGHT)
            .background(
                if (pressed) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
            ) {
                // Só quando a escolha muda: tocar no que já vale não vibra.
                if (!selected) haptics.play(Haptic.Select)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
            color = MaterialTheme.colorScheme.primary,
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .size(16.dp),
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

/**
 * "Descartar alterações?" do editor da faixa: Descartar, Salvar ou continuar
 * editando (Cancelar, o toque no véu e o voltar fecham só o alerta).
 */
@Composable
fun TrackDiscardAlert(
    palette: ArtworkPalette,
    hazeState: HazeState?,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    onKeep: () -> Unit,
    /** Salvando, nenhuma ação responde: descartar aqui sairia duas vezes. */
    enabled: Boolean = true,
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
            .background(
                // Véu tingido do ambiente, nunca preto puro.
                lerp(palette.background, Color.Black, 0.55f)
                    .copy(alpha = 0.45f),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onKeep,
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
                    enabled = enabled,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        onDiscard()
                    },
                )
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.metadata_save),
                    emphasised = true,
                    enabled = enabled,
                    onClick = {
                        haptics.play(Haptic.Select)
                        onSave()
                    },
                )
                AlertRule()
                AlertAction(
                    label = stringResource(R.string.cancel),
                    emphasised = false,
                    enabled = enabled,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        onKeep()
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
    enabled: Boolean = true,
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
            .background(
                // Véu tingido do ambiente, nunca preto puro.
                lerp(palette.background, Color.Black, 0.55f)
                    .copy(alpha = 0.45f),
            )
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
                    enabled = enabled,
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
                // no mesmo canto e no mesmo tamanho da capa de faixa: o
                // teto é a preferência global de resolução, como nas
                // outras faixas — sem passá-lo ela caía no padrão fixo.
                val source = pickedCover ?: cover?.let(Uri::parse)
                val saved = source?.let {
                    CoverStore.import(
                        context,
                        "local:$id",
                        it,
                        maxSide = AppSettings.coverMaxSide.value,
                    )
                }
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
