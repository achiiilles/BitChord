package com.music.bitchord.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.widget.Toast
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import coil3.SingletonImageLoader
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.music.bitchord.R
import com.music.bitchord.data.AppleArtistPhotos
import com.music.bitchord.data.LikeState
import com.music.bitchord.data.OfflinePlaylists
import com.music.bitchord.data.MusicBrainzCredits
import com.music.bitchord.data.canvas.AlbumDescriptionRepository
import com.music.bitchord.data.canvas.CanvasArtwork
import com.music.bitchord.data.canvas.CanvasRepository
import com.music.bitchord.data.canvas.CanvasSource
import com.music.bitchord.download.Downloads
import com.music.bitchord.download.OfflineAlbums
import com.music.bitchord.data.metadata.AlbumEdit
import com.music.bitchord.data.metadata.AlbumDiscs
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.metadata.HiddenTracksStore
import com.music.bitchord.data.metadata.LocalTrackRows
import com.music.bitchord.data.useTrackTags
import com.music.bitchord.data.metadata.ImportedTitleFont
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.metadata.TitleFontStore
import com.music.bitchord.data.metadata.ReleaseTypes
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.albumArtistsOf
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
import com.music.bitchord.ui.components.AlbumMenuBackdropSurface
import com.music.bitchord.ui.components.AlertAction
import com.music.bitchord.ui.components.ConfirmationAction
import com.music.bitchord.ui.components.ConfirmationSheet
import com.music.bitchord.ui.components.AlertRule
import com.music.bitchord.ui.components.ArtistChipsField
import com.music.bitchord.ui.components.EDITOR_CAPSULE_HEIGHT
import com.music.bitchord.ui.components.EDITOR_CAPSULE_PAD_H
import com.music.bitchord.ui.components.EditorEdgeVeil
import com.music.bitchord.ui.components.LocalAppBackdrop
import com.music.bitchord.ui.components.LocalLiquidGlassEnabled
import com.music.bitchord.ui.components.isGlassSupported
import com.music.bitchord.ui.components.backdrop.backdrops.layerBackdrop
import com.music.bitchord.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.music.bitchord.ui.components.capsuleTextEdgeFade
import com.music.bitchord.ui.components.capsuleTextInnerWidth
import com.music.bitchord.ui.components.editorMaterial
import com.music.bitchord.ui.components.rememberCapsuleTextOverflow
import com.music.bitchord.ui.components.EditorTopButton
import com.music.bitchord.ui.components.editorPress
import com.music.bitchord.ui.components.floatingBarInsets
import com.music.bitchord.ui.components.ArtistFieldColors
import com.music.bitchord.ui.components.DOWNLOAD_STATE_DOWNLOAD
import com.music.bitchord.ui.components.DOWNLOAD_STATE_DOWNLOADED
import com.music.bitchord.ui.components.IosMenuShape
import com.music.bitchord.ui.components.albumAlertPanel
import com.music.bitchord.ui.components.alertDestructiveRed
import com.music.bitchord.ui.components.PageBarPaint
import com.music.bitchord.ui.components.SELECTED_TAB_BLUE
import com.music.bitchord.ui.components.rememberAlbumMenuBackdrop
import com.music.bitchord.ui.components.rememberPageBarColors
import com.music.bitchord.ui.components.rememberPageBarPaint
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.AlbumColorSuggestion
import com.music.bitchord.ui.theme.ArtworkPalette
import com.music.bitchord.ui.theme.rememberAlbumColorSuggestions
import com.music.bitchord.ui.theme.rememberArtworkPalette
import com.music.bitchord.ui.components.backupAlbumCoverFiles
import com.music.bitchord.ui.components.importCoverToTemp
import com.music.bitchord.ui.components.importVideoToTemp
import com.music.bitchord.ui.components.localAlbumCover
import com.music.bitchord.ui.components.swapImportedCover
import com.music.bitchord.ui.components.swapImportedVideo
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File
import java.util.Locale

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

/** A curva da casa (ease-in-out do iOS) dos fades do editor. */
private val INFO_SWAP_EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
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
    startCoverSquare: Boolean = false,
    startAnimatedCoverDisabled: Boolean = false,
    startBackgroundColor: Int? = null,
    startFontFamily: String? = null,
    startFontWeight: Int? = null,
    startFontScale: Int = 100,
    val originalDescription: String,
    val originalExplicit: Boolean,
    // Sem teto de resolução aqui de propósito: a foto personalizada do
    // álbum entra intacta (CoverStore preserveOriginal, decisão
    // deliberada), e um campo maxSide que ninguém lia fingia um teto que
    // não existia. A preferência de resolução (AppSettings.coverMaxSide)
    // é das capas de faixa, onde há redução de verdade.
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

    /** O ano salvo: >0 valor, 0 apagado de propósito, null sem edição. */
    private var savedYear: Int? = initial?.year

    /** A descrição salva: "" é apagada de propósito, null sem edição. */
    private var savedDescription: String? = initial?.description

    var year by mutableStateOf(
        when {
            savedYear == 0 -> ""
            savedYear != null -> savedYear.toString()
            else -> originalYear?.toString().orEmpty()
        },
    )

    /**
     * O ano foi apagado (campo vazio por escolha, ou já salvo assim):
     * é o que impede o original de ressuscitar no cartão e no disco.
     * Campo vazio sem nunca ter tido ano não é apagamento, é ausência.
     */
    var yearCleared by mutableStateOf(savedYear == 0)
        private set

    /** O campo do ano escreve por aqui: vazio é apagar, não "sem opinião". */
    fun writeYear(text: String) {
        year = text
        // Apagar só é apagamento quando havia ano (original, salvo ou
        // da sessão): digitar e apagar num álbum sem ano é saldo
        // zero, não edição — não acende o Pronto à toa.
        yearCleared = text.isBlank() &&
            (originalYear != null || savedYear != null ||
                sessionYear.isNotBlank())
    }

    /** Ano parcial (1-3 dígitos): não grava nem acende o Pronto. */
    val yearPartial: Boolean
        get() = year.trim().length in 1..3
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
    private var sessionYear = year
    private var sessionYearCleared = yearCleared
    private var sessionType = type
    private var sessionExplicit = explicit
    private var sessionDescription = description

    /**
     * O retrato de abertura do resto do rascunho (capa, quadro, foco, cor,
     * fonte, extras): é para ele que o Restaurar sem edição salva e o
     * Cancelar voltam, inteiro. O Restaurar com edição salva troca o
     * retrato pelo cru junto, então edição feita depois dele também é
     * desfeita no Cancelar, em vez de o Cancelar pular por já ter havido
     * um Restaurar.
     */
    private var sessionArtistsList = startArtists
    private var sessionCoverPortrait = startCoverPortrait
    private var sessionCoverSquare = startCoverSquare
    private var sessionAnimatedCoverDisabled = startAnimatedCoverDisabled
    private var sessionFocusX = initial?.coverFocusX ?: 0.5f
    private var sessionFocusY = initial?.coverFocusY ?: 0.5f
    private var sessionBackgroundColor = startBackgroundColor
    private var sessionFontFamily = startFontFamily
    private var sessionFontWeight = startFontWeight
    private var sessionFontScale = startFontScale
    private var sessionSavedCover = initial?.cover
    private var sessionSavedVideo = initial?.animatedCover
    private var sessionExtras = initial?.extras

    /** Houve edição fora do estilo desde que a página abriu. */
    val nonStyleDirty: Boolean
        get() =
            title.trim() != sessionTitle.trim() ||
                // Nome E vínculo: remover e readicionar o mesmo nome
                // pela busca troca o browseId, e isso é edição — só o
                // nome deixava a sessão "limpa" e o Pronto saía sem
                // gravar o id novo.
                artists.map { it.name to it.browseId } !=
                    sessionArtistsList.map { it.name to it.browseId } ||
                // Parcial não é edição que grava: não acende o Pronto
                // nem pede confirmação ao cancelar, como se gravasse.
                (!yearPartial &&
                    (year.trim() != sessionYear.trim() ||
                        yearCleared != sessionYearCleared)) ||
                type != sessionType ||
                explicit != sessionExplicit ||
                description.trim() != sessionDescription.trim()

    /**
     * O usuário alternou o quadro (1:1 ↔ 3:4) nesta sessão. Separado do
     * valor porque a detecção de retrato também escreve [coverPortrait]
     * ao abrir, e detecção não é edição: sem esta marca, abrir um álbum
     * de capa local retrato já nascia com a aba CAPA "suja".
     */
    private var coverFormatEdited by mutableStateOf(false)

    /**
     * Alteração da sessão por aba, contra o retrato de abertura — é o que
     * acende o Pronto e põe o pontinho na aba. O [dirty] compara com o
     * cru e já nasce true num álbum com edição salva, então não serve:
     * abrir sem mexer em nada é sessão limpa, tenha o álbum edição ou não.
     */
    val artworkDirty: Boolean
        get() =
            picked != null ||
                pickedVideo != null ||
                savedCover != sessionSavedCover ||
                savedVideo != sessionSavedVideo ||
                coverSquare != sessionCoverSquare ||
                (coverFormatEdited &&
                    coverPortrait != sessionCoverPortrait) ||
                animatedCoverDisabled != sessionAnimatedCoverDisabled ||
                coverFocusX != sessionFocusX ||
                coverFocusY != sessionFocusY

    val colorsDirty: Boolean
        get() = backgroundColor != sessionBackgroundColor

    val fontsDirty: Boolean
        get() =
            fontFamily != sessionFontFamily ||
                fontWeight != sessionFontWeight ||
                fontScale != sessionFontScale

    /** Qualquer alteração nesta sessão, em qualquer aba. */
    val sessionDirty: Boolean
        get() = artworkDirty || nonStyleDirty || colorsDirty || fontsDirty

    /** A capa escolhida é retrato (3:4): o quadro do editor acompanha. */
    var coverPortrait by mutableStateOf(startCoverPortrait)

    /**
     * O usuário escolheu 1:1 mesmo havendo capa animada: o preview fica
     * quadrado com a estática e a animada só volta no 3:4. É uma escolha
     * como as outras do rascunho: Cancelar desfaz, Pronto grava.
     */
    var coverSquare by mutableStateOf(startCoverSquare)

    /**
     * O usuário desligou a capa animada (automática ou manual) neste álbum:
     * o preview e a página mostram só a estática, também em 3:4. É escolha
     * do rascunho como as outras: Cancelar desfaz, Pronto grava — inclusive
     * quando só ela mudou. O quadro ([coverSquare]/[coverPortrait]) fica
     * guardado por baixo, então religar devolve o desenho de antes.
     */
    var animatedCoverDisabled by mutableStateOf(startAnimatedCoverDisabled)

    /** Liga/desliga a animada no rascunho. Devolve se ela ficou ligada. */
    fun toggleAnimatedCover(): Boolean {
        animatedCoverDisabled = !animatedCoverDisabled
        return !animatedCoverDisabled
    }

    /**
     * O quadro que a página mostrará: retrato só sem a escolha 1:1.
     * [hasAnimated] é a animada EFETIVA (existe e está ligada): desligada,
     * quem decide o 3:4 é o retrato da estática.
     */
    fun coverPortraitShown(hasAnimated: Boolean): Boolean =
        !coverSquare && (coverPortrait || hasAnimated)

    /**
     * Alterna o quadro de verdade, com ou sem animada: do 3:4 para o 1:1
     * liga a escolha quadrada (o retrato da estática fica guardado por
     * baixo); do 1:1 para o 3:4 desliga a escolha e a animada assume, ou,
     * sem animada, o recorte retrato da estática. Devolve o quadro novo.
     */
    fun toggleCoverFormat(hasAnimated: Boolean): Boolean {
        coverFormatEdited = true
        return if (coverPortraitShown(hasAnimated)) {
            if (!sessionCoverSquare && !sessionCoverPortrait) {
                // Voltando ao quadrado com que a sessão abriu (capa
                // remota/quadrada, sem escolha 1:1 salva): restaura a
                // representação de abertura em vez de gravar uma
                // escolha quadrada nova — senão alternar e voltar
                // deixava a aba suja com a tela idêntica à abertura.
                coverSquare = false
                coverPortrait = false
            } else {
                coverSquare = true
            }
            false
        } else {
            coverSquare = false
            if (!hasAnimated) coverPortrait = true
            true
        }
    }

    /**
     * A detecção de retrato da capa: enquanto o usuário não alternou o
     * quadro, o retrato da sessão acompanha a detecção — ela é o estado
     * de abertura, não edição. Depois de alternar, quem manda é ele.
     */
    fun noteDetectedCoverPortrait(portrait: Boolean) {
        coverPortrait = portrait
        if (!coverFormatEdited) sessionCoverPortrait = portrait
    }

    /** O ponto focal da capa, 0..1; o centro é 0.5. */
    var coverFocusX by mutableStateOf(initial?.coverFocusX ?: 0.5f)
    var coverFocusY by mutableStateOf(initial?.coverFocusY ?: 0.5f)

    /**
     * A cor de fundo personalizada (ARGB) da aba COLORS: null é a automática
     * gerada da capa — o que a página abre tendo na primeira vez. Escolher por
     * conta-gotas ou swatch preenche; voltar à Automática limpa.
     */
    var backgroundColor by mutableStateOf(startBackgroundColor)

    var fontFamily by mutableStateOf(startFontFamily)

    /**
     * O peso do título na fonte escolhida, do arrastador da aba FONTES.
     * Null é o padrão da fonte; escolher fonte ou arrastar preenche.
     */
    var fontWeight by mutableStateOf(startFontWeight)

    /**
     * O tamanho do título em porcentagem (70..160), do arrastador
     * "Tamanho" abaixo do peso. 100 é o tamanho de sempre e é o que
     * grava como ausência no disco. Trocar de fonte não mexe nele: o
     * tamanho é do álbum, não da fonte.
     */
    var fontScale by mutableStateOf(startFontScale)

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

    /** O Cancelar já desfez a sessão: a detecção da foto não roda mais. */
    var sessionReverted by mutableStateOf(false)
        private set

    /**
     * Quantas vezes a detecção de retrato precisa rodar de novo mesmo sem a
     * capa mudar de texto: Restaurar e "capa padrão" podem devolver a mesma
     * capa que já estava na tela (a salva era a original), e sem este
     * empurrão o efeito, chaveado só na capa, não rodava e o quadro ficava
     * o que o Restaurar tinha zerado.
     */
    var coverDetectionPass by mutableStateOf(0)
        private set

    var saving by mutableStateOf(false)

    /**
     * O ano que o cartão mostra: o do campo, inclusive vazio quando
     * apagado — o original só aparece enquanto o campo nunca foi
     * tocado e o ano original chegou depois da abertura.
     */
    val shownYear: String
        get() = when {
            year.isNotBlank() -> year
            yearCleared -> ""
            else -> originalYear?.toString().orEmpty()
        }

    val dirty: Boolean
        get() =
            picked != null ||
                pickedVideo != null ||
                backgroundColor != sessionBackgroundColor ||
                fontFamily != sessionFontFamily ||
                fontWeight != sessionFontWeight ||
                fontScale != sessionFontScale ||
                coverPortrait != sessionCoverPortrait ||
                coverSquare != sessionCoverSquare ||
                animatedCoverDisabled != sessionAnimatedCoverDisabled ||
                coverFocusX != sessionFocusX ||
                coverFocusY != sessionFocusY ||
                title.trim() != originalTitle.trim() ||
                artists.map { it.name } != originalArtists.map { it.name } ||
                (!yearPartial &&
                    year.trim() != (originalYear?.toString() ?: "")) ||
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
        val trimmedYear = year.trim()
        val yearInt = trimmedYear.takeIf { it.length == 4 }
            ?.toIntOrNull()?.takeIf { it > 0 }
        return AlbumEdit(
            title = title.trim().takeIf { it.isNotEmpty() && it != originalTitle },
            artist = credit.takeIf { artistChanged },
            artistId = if (artistChanged) artistId else null,
            cover = importedCover ?: savedCover,
            animatedCover = importedVideo ?: savedVideo,
            coverPortrait = coverPortrait,
            coverSquare = coverSquare,
            animatedCoverDisabled = animatedCoverDisabled,
            coverFocusX = coverFocusX,
            coverFocusY = coverFocusY,
            backgroundColor = backgroundColor,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            // 100% é o tamanho de sempre: grava como ausência, para
            // álbum que só voltou ao normal não carregar edição fantasma.
            fontScale = fontScale.takeIf { it != 100 },
            originalTitle = originalTitle,
            originalArtist = originalArtist,
            originalCover = originalCover,
            // Ano apagado grava 0, o marcador de "sem ano por escolha"
            // que a página lê como ausência (DetailScreen.headerLines);
            // null continua sendo "sem edição, vale o original". Parcial
            // não grava: fica o que já estava salvo (ou o original, se o
            // artista reescrito levaria o ano do subtítulo junto).
            year = when {
                yearInt != null ->
                    if (artistChanged || yearInt != originalYear) yearInt else null
                trimmedYear.isEmpty() ->
                    if (originalYear != null || savedYear == 0) 0 else null
                artistChanged -> savedYear ?: originalYear
                else -> savedYear
            },
            releaseType = if (artistChanged || type != originalType) type else null,
            explicit = explicit.takeIf { it != originalExplicit },
            // Descrição apagada grava "" — vence as fontes na leitura e
            // a página fica sem descrição; null é "sem edição".
            description = description.trim().let { text ->
                when {
                    text.isEmpty() ->
                        if (originalDescription.isNotBlank() ||
                            savedDescription != null
                        ) {
                            ""
                        } else {
                            null
                        }
                    text != originalDescription.trim() -> text
                    else -> null
                }
            },
            extras = extras,
        )
    }

    /**
     * O "Restaurar" já apagou a edição no disco e remapeou a página: o
     * rascunho volta ao cru de uma vez. O cabeçalho cruza a troca porque o
     * valor que ele desenha muda de uma vez (AlbumInfoScreen,
     * o cabeçalho ao vivo).
     */
    /** #280: o ano/tipo originais que chegam depois entram sem apagar o que ele editou. */
    fun syncOriginals(year: Int?, type: String) {
        if (year == originalYear && type == originalType) return
        val yearTouched = yearCleared ||
            this.year.trim() != (originalYear?.toString() ?: "")
        val typeTouched = this.type != originalType
        originalYear = year
        originalType = type
        // O que chega depois sem ele ter tocado não é edição dele: o retrato
        // de abertura acompanha, senão o Cancel perguntaria à toa.
        if (!yearTouched) {
            this.year = year?.toString().orEmpty()
            sessionYear = this.year
            sessionYearCleared = yearCleared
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
        // A capa padrão volta ao quadro automático: havendo animada ligada,
        // ela manda no quadro de novo. O liga/desliga da animada não muda:
        // é preferência própria, como o vídeo manual, que também fica.
        coverSquare = false
        coverFocusX = 0.5f
        coverFocusY = 0.5f
        // Quadro volta ao automático: a marca de alternância cai e a
        // detecção volta a mandar no retrato da sessão.
        coverFormatEdited = false
        // A padrão pode ser a mesma capa que já estava na tela: a detecção
        // de retrato roda de novo mesmo assim.
        coverDetectionPass++
    }

    /**
     * Vídeo novo escolhido: como a foto nova, ele dita o quadro de novo —
     * a escolha 1:1 era da capa anterior, e a animada nova abre em 3:4.
     */
    fun pickVideo(uri: Uri) {
        pickedVideo = uri
        coverSquare = false
        // Vídeo novo é intenção explícita de animada: religa junto, senão
        // ele entrava invisível atrás do desligado anterior.
        animatedCoverDisabled = false
    }

    /**
     * O menu da capa: remove só o vídeo da capa animada. O liga/desliga
     * fica como está: remover o manual não religa a automática por tabela.
     */
    fun removeAnimatedCover() {
        pickedVideo = null
        savedVideo = null
    }

    /**
     * A foto escolhida já importou e trocou com a anterior no disco (o
     * salvar seguro do editor): ela vira a capa salva do rascunho e o
     * host só grava a edição, sem importar de novo por cima.
     */
    fun noteImportedCover(cover: String) {
        savedCover = cover
        picked = null
    }

    /** O mesmo para o vídeo manual já importado e trocado. */
    fun noteImportedVideo(video: String) {
        savedVideo = video
        pickedVideo = null
    }

    /**
     * A gravação da edição falhou depois da troca dos arquivos: o
     * rascunho volta ao retrato de antes do Pronto (foto/vídeo escolhidos
     * de novo pendentes, capa salva antiga), junto com os arquivos
     * restaurados do backup — tentar de novo é o mesmo gesto.
     */
    fun restoreAfterFailedSave(
        pickedBefore: Uri?,
        pickedVideoBefore: Uri?,
        savedCoverBefore: String?,
        savedVideoBefore: String?,
    ) {
        picked = pickedBefore
        pickedVideo = pickedVideoBefore
        savedCover = savedCoverBefore
        savedVideo = savedVideoBefore
    }

    fun restoreOriginal() {
        title = originalTitle
        artists = originalArtists
        year = originalYear?.toString().orEmpty()
        yearCleared = false
        // Restaurar também esquece o apagamento salvo: sem isto o
        // próximo salvar regravava o 0/"" por cima do original.
        savedYear = null
        savedDescription = null
        type = originalType
        explicit = originalExplicit
        description = originalDescription
        picked = null
        savedCover = null
        pickedVideo = null
        savedVideo = null
        coverPortrait = false
        coverSquare = false
        // Restaurar volta ao automático inteiro: animada ligada.
        animatedCoverDisabled = false
        coverFocusX = 0.5f
        coverFocusY = 0.5f
        backgroundColor = null
        fontFamily = null
        fontWeight = null
        fontScale = 100
        extras = null
        hasSavedEdit = false
        // O Restaurar já apagou a edição: o retrato de abertura volta ao cru
        // junto, inteiro, para o Cancel não perguntar por edição que não
        // existe mais — e para edição feita DEPOIS do Restaurar ser desfeita
        // no Cancelar como qualquer edição da sessão.
        sessionTitle = title
        sessionArtistsList = artists
        sessionYear = year
        sessionYearCleared = yearCleared
        sessionType = type
        sessionExplicit = explicit
        sessionDescription = description
        sessionCoverPortrait = false
        sessionCoverSquare = false
        sessionAnimatedCoverDisabled = false
        sessionFocusX = 0.5f
        sessionFocusY = 0.5f
        sessionBackgroundColor = null
        sessionFontFamily = null
        sessionFontWeight = null
        sessionFontScale = 100
        sessionSavedCover = null
        sessionSavedVideo = null
        sessionExtras = null
        coverFormatEdited = false
        // A capa crua pode ser a mesma que já estava na tela: a detecção de
        // retrato roda de novo mesmo assim.
        coverDetectionPass++
    }

    /** O rascunho inteiro de volta ao retrato de abertura da sessão. */
    private fun applySession() {
        title = sessionTitle
        artists = sessionArtistsList
        year = sessionYear
        yearCleared = sessionYearCleared
        type = sessionType
        explicit = sessionExplicit
        description = sessionDescription
        picked = null
        pickedVideo = null
        savedCover = sessionSavedCover
        savedVideo = sessionSavedVideo
        coverPortrait = sessionCoverPortrait
        coverSquare = sessionCoverSquare
        animatedCoverDisabled = sessionAnimatedCoverDisabled
        coverFocusX = sessionFocusX
        coverFocusY = sessionFocusY
        backgroundColor = sessionBackgroundColor
        fontFamily = sessionFontFamily
        fontWeight = sessionFontWeight
        fontScale = sessionFontScale
        extras = sessionExtras
        coverFormatEdited = false
    }

    /**
     * O Restaurar sem edição salva (ou depois de um Restaurar): nada foi
     * apagado no disco, então ele desfaz a sessão inteira — capa, quadro,
     * foco, cor, fonte e texto — e não só a foto/vídeo escolhidos. A
     * detecção de retrato roda de novo: o quadro de abertura pode ter vindo
     * dela, não do retrato salvo.
     */
    fun restoreSession() {
        applySession()
        coverDetectionPass++
    }

    /**
     * O Cancelar, no começo da saída: o rascunho volta ao que a página
     * mostra, para o cartão crescer já com o conteúdo dela e a entrega não
     * saltar de título, capa ou quadro. Depois do Restaurar o retrato da
     * sessão já é o cru, então edição feita depois dele é desfeita aqui
     * também — nada de pular o desfazer por já ter havido um Restaurar.
     */
    fun revertSession() {
        sessionReverted = true
        applySession()
    }

    /**
     * Fonte importada removida de vez (arquivo e registro apagados, álbuns
     * que a usavam já voltaram ao padrão no disco): o retrato da sessão
     * esquece o id junto. Sem isto o Cancelar devolvia o id morto ao
     * rascunho e um Pronto depois gravava o órfão de volta. O peso da
     * sessão só cai se era o dela; peso da fonte padrão fica.
     */
    fun forgetTitleFont(id: String) {
        if (sessionFontFamily == id) {
            sessionFontFamily = null
            sessionFontWeight = null
        }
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
            ?: offlineRecord?.date?.take(4)
                ?.takeIf { it.length == 4 && it.all(Char::isDigit) }
            ?: offlineRecord?.let { rec ->
                MusicBrainzCredits.albumReleaseDate(rec.title, rec.artist)?.take(4)
            }?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    }
    val resolvedYear = page.releaseYear(storedYear)?.toIntOrNull()
    val resolvedType = infoSubtitleType(
        listOf(
            page.subtitle,
            base?.subtitle.orEmpty(),
            // Tipo guardado no download fecha a fila: editor sem cair no
            // padrão quando o subtítulo cru não chegou.
            offlineRecord?.releaseType.orEmpty(),
        ).joinToString(" • "),
    )
    // Sem artistas da página, o consenso da tracklist — nunca o crédito da
    // primeira faixa, que traz o feat dela para as cápsulas do editor.
    val rawArtists = (base?.artists ?: page.artists)
        .ifEmpty { albumArtistsOf(songs) }
        .map { EditArtist(it.name, it.browseId) }
    // Fora do remember: headerLines é @Composable.
    val credit = page.headerLines(songs.size).first
        .ifBlank { rawArtists.joinToString(", ") { it.name } }
    val described = AlbumDescriptionRepository.cached("${page.browseId}|$language")?.text
        ?: offlineRecord?.description?.takeIf { it.isNotBlank() }
        ?: page.description.orEmpty()
    val draft = remember(page.browseId) {
        val initial = MetadataOverrides.albumEdit(page.browseId)
        // A identidade crua é a dos artistas do álbum, não o crédito cru do
        // subtítulo, que pode trazer o feat da primeira faixa.
        val originalArtist = initial?.originalArtist
            ?: rawArtists.joinToString(", ") { it.name }.ifBlank { credit }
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
            startCoverSquare = initial?.coverSquare == true,
            startAnimatedCoverDisabled = initial?.animatedCoverDisabled == true,
            startBackgroundColor = initial?.backgroundColor,
            startFontFamily = initial?.fontFamily,
            startFontWeight = initial?.fontWeight,
            startFontScale = initial?.fontScale ?: 100,
            originalDescription = described,
            originalExplicit = songs.any { it.isExplicit == true },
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

/** O painel de edição aberto na área de controles; null mostra as abas. */
private enum class EditorPanel { TITLE, ARTIST, YEAR, DESCRIPTION, TYPE, HEX }

/**
 * A amostragem viva do conta-gotas. O dedo vai em coordenadas da janela
 * para a lupa morar na camada do editor e escapar do clip do cartao.
 * O pixel vai no bitmap decodificado para a lupa ampliar o trecho sem
 * decodificar nada por quadro. Settling é o assentamento ao soltar.
 */
private data class EyedropperSample(
    val fingerWindow: Offset,
    val bitmapX: Int,
    val bitmapY: Int,
    val color: Int,
    val inside: Boolean,
    val settling: Boolean,
    val generation: Int,
)

/**
 * A capa local decodificada para o conta-gotas, direto do arquivo (sem
 * cache de imagens), reduzida para ~480px e com a orientação do EXIF
 * aplicada — a mesma que o desenho da capa mostra, para o pixel sob o
 * dedo ser o pixel da tela. Null quando o arquivo não lê.
 */
private suspend fun decodeLocalCoverForPick(
    context: android.content.Context,
    cover: String,
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val uri = if (cover.startsWith("/")) {
            Uri.fromFile(File(cover))
        } else {
            Uri.parse(cover)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return@runCatching null
        }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 480 &&
            bounds.outHeight / (sample * 2) >= 480
        ) {
            sample *= 2
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        } ?: return@runCatching null
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> Unit
        }
        if (matrix.isIdentity) {
            decoded
        } else {
            Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true,
            )
        }
    }.getOrNull()
}

/** As fotos guardadas sobrevivem à saída do editor: escopo do processo. */
private val artistPhotoPersistScope =
    CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * Artista editado ganha foto guardada: ao salvar, TODOS os artistas do
 * crédito (não só o primeiro) entram na fila do pacote offline do álbum
 * baixado e têm os bytes da foto persistidos em filesDir, para o
 * cabeçalho do editor/página abrir com foto sem rede. Sem registro de
 * download os bytes são guardados do mesmo jeito, para quando baixar.
 */
private fun enqueueArtistPhotosAfterSave(
    context: android.content.Context,
    draft: AlbumInfoDraft,
    songs: List<Song>,
) {
    val names = draft.artists.map { it.name.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
    if (names.isEmpty()) return
    // Foto é enfeite do salvar, nunca motivo para ele travar: qualquer
    // falha aqui fica para a próxima sincronização do pacote.
    runCatching { enqueueArtistPhotos(context, draft, songs, names) }
}

private fun enqueueArtistPhotos(
    context: android.content.Context,
    draft: AlbumInfoDraft,
    songs: List<Song>,
    names: List<String>,
) {
    val record = OfflineAlbums.recordFor(draft.browseId)
    if (record != null &&
        (names.any { name ->
            record.artists.none { it.equals(name, ignoreCase = true) }
        } || names.any { AppleArtistPhotos.localPhoto(it) == null })
    ) {
        // O start com o registro existente só soma os nomes novos à fila
        // de fotos pendentes e dispara o processamento; título/artista/
        // capa guardados não são sobrescritos por ele.
        OfflineAlbums.start(
            context,
            OfflineAlbums.Request(
                albumId = draft.browseId,
                title = draft.title.ifBlank { draft.originalTitle },
                artist = draft.artist,
                coverUrl = null,
                artists = names,
            ),
        )
    }
    val titles = buildList {
        add(draft.originalTitle)
        add(draft.title)
        songs.forEach { add(it.title) }
    }.filter { it.isNotBlank() }.distinct().take(40)
    names.filter { AppleArtistPhotos.localPhoto(it) == null }
        .forEach { name ->
            artistPhotoPersistScope.launch {
                runCatching {
                    AppleArtistPhotos.prepareOffline(name, titles)
                }
            }
        }
}

@Composable
fun AlbumInfoScreen(
    page: DetailPage,
    songs: List<Song>,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onRestore: () -> Unit,
    /**
     * O Pronto do editor: grava o rascunho inteiro e chama o callback com
     * o resultado — true quando a página de baixo já mostra o salvo,
     * false quando falhou e o rascunho continua de pé. A saída anima em
     * paralelo até o piso da entrega e só completa com o true; no false
     * o cartão volta ao repouso com o rascunho intacto.
     */
    onSave: ((Boolean) -> Unit) -> Unit,
    /**
     * Fecha a rota do editor no fim da saída animada, Pronto ou Cancelar.
     * Devolve se fechou: se a rota visível já não é este editor, nada de pop
     * em rota alheia — e o editor, se ainda estiver composto, volta a ser
     * visível em vez de ficar um Dialog invisível travado na saída.
     */
    onExitWithoutSaving: () -> Boolean,
    /** Escolher foto/vídeo da capa: os launchers moram no host. */
    onPickCoverPhoto: () -> Unit,
    onPickCoverVideo: () -> Unit,
    /**
     * Adicionar faixa local (círculo Faixa na aba CAPA): o host abre o
     * seletor de arquivo e depois o editor de tags unificado. Salvar lá
     * adiciona a faixa de verdade, fora do rascunho deste editor —
     * Cancelar aqui depois desfaz só capa/cor/fonte/detalhes, nunca a
     * faixa; e cancelar nas tags volta para cá com o rascunho intacto.
     */
    onAddLocalTrack: () -> Unit,
    /**
     * O fluxo da faixa local está em voo (seletor aberto ou arquivo sendo
     * lido): os controles do editor travam para nenhum toque cair no
     * meio, e o voltar não cancela o editor por baixo do seletor.
     */
    localTrackPending: Boolean = false,
    /**
     * O editor de tags da faixa local está aberto: o Dialog deste editor
     * sai de cena (ele é janela própria e ficaria por cima das tags),
     * mas a composição fica — rascunho, aba e progresso esperam aqui e
     * o retorno é o mesmo cartão, sem reentrar.
     */
    suspendForLocalTrack: Boolean = false,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
) {
    // Estados do editor chaveados pelo álbum: trocar de álbum com o editor
    // composto não herda painel, aba, menu nem progresso do anterior.
    var panel by remember(draft.browseId) { mutableStateOf<EditorPanel?>(null) }
    // O progresso entrada/saída do editor (0 = página, 1 = cartão), lido
    // também pelo conteúdo do cartão: no trecho da entrega as linhas
    // inertes voltam à opacidade da página e o convite de descrição
    // some, para o crossfade não cruzar dois desenhos diferentes.
    val editorProgress = remember(draft.browseId) { Animatable(0f) }
    // O alfa das linhas inertes é lido dentro do graphicsLayer de cada
    // uma (ver os usos): ler o progresso aqui, em composição, recompunha
    // a página espelhada inteira a cada quadro da mola.
    // A entrada assentou: só então entra o brilho da capa (decode +
    // desfoque), trabalho pesado que não faz falta no primeiro quadro e
    // disputaria CPU/GPU com a mola. A capa animada NÃO espera isto: ela
    // monta na abertura e o primeiro quadro vem do cache em disco que a
    // página já populou — esperar a mola terminar era metade dos segundos
    // que ela levava para aparecer no cartão. É a mola TERMINADA (valor
    // no repouso e nada rodando), não um limiar no meio dela. Uma vez
    // assentado fica: na saída nada some no meio do caminho de volta.
    var entrySettled by remember(draft.browseId) { mutableStateOf(false) }
    LaunchedEffect(draft.browseId) {
        snapshotFlow {
            editorProgress.value >= 0.999f && !editorProgress.isRunning
        }.first { it }
        entrySettled = true
    }
    // O duplo toque na capa: o mesmo par ligar/desligar dos toggles do app.
    val coverHaptics = rememberHaptics()

    // O cartão é só exibição: quem edita é o painel na área de controles.
    // Fechar o painel fecha o teclado junto e volta para as abas.
    val focusManager = LocalFocusManager.current
    val closePanel: () -> Unit = {
        focusManager.clearFocus()
        if (draft.title.isBlank()) draft.title = draft.originalTitle
        panel = null
    }
    // Trocar de painel também restaura o título em branco, como fechar.
    val openPanel: (EditorPanel) -> Unit = { next ->
        if (!draft.saving) {
            if (draft.title.isBlank()) draft.title = draft.originalTitle
            // Painel sem campo (tipo): o teclado cai junto com a troca,
            // não depois, em dois tempos.
            if (next == EditorPanel.TYPE) focusManager.clearFocus()
            panel = next
        }
    }
    val context = LocalContext.current
    // A capa do preview lê a cópia local do download antes da URL
    // original: offline depois de reiniciar, preview, paleta,
    // conta-gotas e sugestões nascem do arquivo, sem rede nem cache de
    // imagens. A escolhida e a editada salva continuam vencendo, como na
    // página; a identidade original do rascunho não muda.
    val offlineVersionForCover by OfflineAlbums.updates
        .collectAsStateWithLifecycle()
    val offlineCover = remember(draft.browseId, offlineVersionForCover) {
        localAlbumCover(draft.browseId)
    }
    val cover = draft.picked?.toString() ?: draft.savedCover
        ?: offlineCover ?: draft.originalCover
    // A paleta do host lê a capa original remota enquanto o editor está
    // aberto; com a cópia local em cena, a paleta do editor é lida dela
    // (mesma derivação e mesma semente editada da página), para fundo e
    // capa nunca discordarem offline. Fora desse caso vale a do host,
    // que já lê a escolhida/salva.
    val localPalette = rememberArtworkPalette(
        imageUrl = cover,
        seedColor = draft.backgroundColor,
        albumPage = true,
    )
    val shownPalette = if (
        draft.picked == null && draft.savedCover == null && offlineCover != null
    ) {
        localPalette
    } else {
        palette
    }

    // O conta-gotas da aba COLORS: ligado, o toque/arrasto na capa escolhe a
    // cor de fundo em vez de abrir o menu ou mover o foco. A foto decodificada
    // é a mesma leitura da paleta (480px, fora do hardware bitmap), e o ponto
    // do toque é mapeado pelo mesmo Crop+foco com que a capa é desenhada.
    var eyedropperActive by remember(draft.browseId) { mutableStateOf(false) }
    var pickBitmap by remember(cover) { mutableStateOf<android.graphics.Bitmap?>(null) }
    // O toque na capa sem foto decodificada (ainda carregando, decode
    // falhou ou capa nenhuma) não é morto em silêncio: um Tick avisa que o
    // toque pegou mas não escolheu cor. Uma vez por ativação, para o
    // arrasto não virar chocalho.
    var pickMissTicked by remember(cover) { mutableStateOf(false) }
    var pickLoadAttempt by remember(cover) { mutableStateOf(0) }
    // A foto decodificada do conta-gotas só é pedida quando ele liga:
    // decodificar 480px na abertura era trabalho pesado no caminho crítico
    // de uma ferramenta que talvez nem seja usada nesta sessão. E fica
    // guardada entre ativações: desligar e religar na mesma capa não
    // decodifica de novo (trocar a capa zera o remember acima). Decode que
    // falhou deixa null e a próxima ativação tenta outra vez.
    LaunchedEffect(cover, eyedropperActive, pickLoadAttempt) {
        if (!eyedropperActive) {
            pickMissTicked = false
            return@LaunchedEffect
        }
        val coverUrl = cover
        if (pickBitmap != null || coverUrl == null) return@LaunchedEffect
        // Capa local decodifica direto do arquivo, sem cache de imagens:
        // offline depois de reiniciar o conta-gotas lê a cópia guardada.
        // Remota segue pelo loader de sempre.
        val decoded = if (
            coverUrl.startsWith("file:") || coverUrl.startsWith("content:") ||
            coverUrl.startsWith("/")
        ) {
            decodeLocalCoverForPick(context, coverUrl)
        } else {
            val request = ImageRequest.Builder(context)
                .data(coverUrl.artworkAt(480))
                .size(480, 480)
                .forPixelAccess()
                .build()
            val result = SingletonImageLoader.get(context).execute(request)
            (result as? SuccessResult)?.image?.toImageBitmap()
                ?.asAndroidBitmap()
        }
        if (decoded == null) {
            // Sem foto para amostrar o modo não fica de pé morrendo mudo:
            // avisa e devolve os controles. Religar tenta ler de novo.
            Toast.makeText(
                context,
                R.string.album_editor_eyedropper_no_cover,
                Toast.LENGTH_LONG,
            ).show()
            eyedropperActive = false
        } else {
            pickBitmap = decoded
        }
    }
    // O conta-gotas liga o toque na capa à escolha da cor; desligado, a capa
    // volta aos gestos de sempre (menu, duplo toque, ponto focal).
    // O editor de estilo em tela cheia (a referência): a página encolhe no
    // cartão e os seletores circulares mexem no rascunho. O Cancelar desfaz
    // a sessão pelo retrato de abertura do rascunho (revertSession), cor,
    // fonte e peso dentro dele.
    // O editor abre sempre na primeira seção, CAPA: nenhuma aba anterior é
    // lembrada entre aberturas.
    var editorTab by remember(draft.browseId) { mutableStateOf(AlbumEditorTab.ARTWORK) }
    // As sugestões da aba CORES vêm da capa em edição (a escolhida vence a
    // salva, que vence a original): trocar a foto dentro do editor refaz a
    // grade para a capa nova. A leitura só começa com a entrada assentada
    // ou com a aba CORES aberta, para a abertura em CAPA não decodificar
    // nada disputando com a mola; capa já lida responde do cache. A
    // semente de reserva fica congelada por capa (a cor salva ao abrir ou
    // o fundo daquele instante) para completar as harmonias de uma capa
    // monocromática sem se refazer a cada toque numa sugestão.
    val suggestionFallbackSeed = remember(draft.browseId, cover) {
        draft.backgroundColor ?: shownPalette.background.toArgb()
    }
    // A cor salva ao abrir, congelada: ela entra como primeira sugestão se
    // a grade refeita não a trouxer (harmonia salva vira a semente de
    // reserva e as harmonias novas nascem em volta dela, sem ela), para o
    // círculo salvo estar sempre presente e marcado ao reabrir.
    val savedSuggestionSeed = remember(draft.browseId) { draft.backgroundColor }
    // Sem capa legível não há sugestão da capa: capa nenhuma, ou remota
    // sem rede e sem cópia local, não ganha harmonias da cor de reserva
    // fingindo serem dela — a grade fica só com automática/conta-gotas/
    // hex até haver capa de verdade para ler.
    val meteredConnection by AppSettings.meteredConnection
        .collectAsStateWithLifecycle()
    val coverReadable = cover != null && (
        cover.startsWith("file:") || cover.startsWith("content:") ||
            cover.startsWith("/") || meteredConnection != null
        )
    val colorSuggestions = rememberAlbumColorSuggestions(
        imageUrl = cover,
        fallbackSeedColor = suggestionFallbackSeed,
        savedSeedColor = savedSuggestionSeed,
        enabled = (entrySettled || editorTab == AlbumEditorTab.COLORS) &&
            coverReadable,
    )
    // O menu da capa mora DENTRO do editor (o Dialog é uma
    // janela própria: folha desenhada no host ficaria atrás dele).
    var coverMenuOpen by remember(draft.browseId) { mutableStateOf(false) }
    // O modo conta-gotas é de uma amostragem só no jeito da Apple. Entrar
    // recolhe os controles e soltar sobre a capa confirma e devolve os
    // controles. Soltar fora ou cancelar restaura a cor de antes do gesto.
    var eyedropperSample by remember(draft.browseId) {
        mutableStateOf<EyedropperSample?>(null)
    }
    var colorBeforeEyedropper by remember(draft.browseId) {
        mutableStateOf<Int?>(null)
    }
    var samplingGesture by remember(draft.browseId) { mutableStateOf(false) }
    var sampleGeneration by remember(draft.browseId) { mutableStateOf(0) }
    val pickScope = rememberCoroutineScope()
    val pickReduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // Liga e desliga o modo guardando a cor de entrada. O toque de entrar
    // já vibra pelo círculo. Aqui só o estado muda.
    val setEyedropper: (Boolean) -> Unit = { on ->
        if (on && cover == null) {
            // Sem capa não há o que amostrar: avisa em vez de entrar num
            // modo que só vibra e não escolhe cor nenhuma.
            Toast.makeText(
                context,
                R.string.album_editor_eyedropper_no_cover,
                Toast.LENGTH_LONG,
            ).show()
        } else {
            if (on) {
                colorBeforeEyedropper = draft.backgroundColor
                eyedropperSample = null
                samplingGesture = false
            }
            eyedropperActive = on
        }
    }
    // Cancelar o modo sem amostrar ou no meio do caminho volta a cor de
    // entrada e devolve os controles.
    val cancelEyedropper: () -> Unit = {
        if (eyedropperActive) {
            draft.backgroundColor = colorBeforeEyedropper
            eyedropperActive = false
            samplingGesture = false
            eyedropperSample = null
            coverHaptics.play(Haptic.Tick)
        }
    }
    // Amostra o ponto no quadro da capa pelo mesmo Crop e foco do desenho.
    // Devolve a cor média e o pixel central ou null sem foto decodificada.
    val sampleCoverAt: (Offset, IntSize) -> Triple<Int, Int, Int>? =
        { offset, boxSize ->
            val bitmap = pickBitmap
            if (bitmap == null || boxSize.width <= 0 || boxSize.height <= 0) {
                null
            } else {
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
                // Média de uma vizinhança de 5x5. Um pixel só carrega o
                // ruído do JPEG e a cor tremia sob o dedo parado.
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
                    Triple(
                        android.graphics.Color.rgb(
                            (r / n).toInt(),
                            (g / n).toInt(),
                            (b / n).toInt(),
                        ),
                        bx,
                        by,
                    )
                } else {
                    null
                }
            }
        }
    // O gesto inteiro do conta-gotas. O dedo descendo já pinta o fundo e
    // levanta a lupa. Arrastar amostra ao vivo. Soltar dentro confirma e
    // soltar fora restaura. A lupa assenta encolhendo depois do soltar.
    val pickCoverColor: (CoverPickPhase, Offset, IntSize, Offset) -> Unit =
        { phase, offset, boxSize, fingerWindow ->
            val inside = offset.x >= 0f && offset.y >= 0f &&
                offset.x <= boxSize.width && offset.y <= boxSize.height
            // fingerWindow já vem convertido pelo nó do gesto
            // (localToWindow em DetailScreen): exato sob a escala do
            // cartão, sem reconstruir por razão de retângulo.
            val settle: () -> Unit = {
                val current = eyedropperSample
                if (current != null) {
                    val generation = current.generation
                    eyedropperSample = current.copy(settling = true)
                    pickScope.launch {
                        delay(if (pickReduceMotion) 90L else 260L)
                        val latest = eyedropperSample
                        if (latest != null && latest.settling &&
                            latest.generation == generation
                        ) {
                            eyedropperSample = null
                        }
                    }
                }
            }
            when (phase) {
                CoverPickPhase.START -> {
                    if (eyedropperActive) {
                        samplingGesture = true
                        sampleGeneration += 1
                        colorBeforeEyedropper = draft.backgroundColor
                        val sampled = sampleCoverAt(offset, boxSize)
                        if (sampled == null && pickBitmap == null && cover != null) {
                            pickLoadAttempt += 1
                        }
                        if (sampled == null) {
                            if (!pickMissTicked) {
                                pickMissTicked = true
                                coverHaptics.play(Haptic.Tick)
                            }
                            eyedropperSample = EyedropperSample(
                                fingerWindow = fingerWindow,
                                bitmapX = 0,
                                bitmapY = 0,
                                color = draft.backgroundColor
                                    ?: shownPalette.background.toArgb(),
                                inside = inside,
                                settling = false,
                                generation = sampleGeneration,
                            )
                        } else {
                            draft.backgroundColor = sampled.first
                            coverHaptics.play(Haptic.Tick)
                            eyedropperSample = EyedropperSample(
                                fingerWindow = fingerWindow,
                                bitmapX = sampled.second,
                                bitmapY = sampled.third,
                                color = sampled.first,
                                inside = inside,
                                settling = false,
                                generation = sampleGeneration,
                            )
                        }
                    }
                }
                CoverPickPhase.MOVE -> {
                    if (samplingGesture) {
                        val previous = eyedropperSample
                        val sampled = if (inside) {
                            sampleCoverAt(offset, boxSize)
                        } else {
                            null
                        }
                        if (sampled != null) {
                            draft.backgroundColor = sampled.first
                        }
                        eyedropperSample = EyedropperSample(
                            fingerWindow = fingerWindow,
                            bitmapX = sampled?.second ?: previous?.bitmapX ?: 0,
                            bitmapY = sampled?.third ?: previous?.bitmapY ?: 0,
                            color = sampled?.first ?: previous?.color
                                ?: draft.backgroundColor
                                ?: shownPalette.background.toArgb(),
                            inside = inside,
                            settling = false,
                            generation = sampleGeneration,
                        )
                    }
                }
                CoverPickPhase.END -> {
                    if (samplingGesture) {
                        samplingGesture = false
                        val sampled = if (inside) {
                            sampleCoverAt(offset, boxSize)
                        } else {
                            null
                        }
                        if (sampled != null) {
                            draft.backgroundColor = sampled.first
                            eyedropperSample = EyedropperSample(
                                fingerWindow = fingerWindow,
                                bitmapX = sampled.second,
                                bitmapY = sampled.third,
                                color = sampled.first,
                                inside = true,
                                settling = false,
                                generation = sampleGeneration,
                            )
                            coverHaptics.play(Haptic.Select)
                        } else {
                            // Soltou fora da capa ou sem foto para amostrar.
                            // A cor de antes do gesto volta e nada muda.
                            draft.backgroundColor = colorBeforeEyedropper
                            coverHaptics.play(Haptic.Tick)
                        }
                        // Sem foto decodificada ainda o modo fica de pé
                        // para tentar de novo quando ela chegar. Nos
                        // outros casos soltar encerra a amostragem.
                        if (sampled != null || !inside || pickBitmap != null || cover == null) {
                            eyedropperActive = false
                        }
                        settle()
                    }
                }
                CoverPickPhase.CANCEL -> {
                    if (samplingGesture) {
                        samplingGesture = false
                        draft.backgroundColor = colorBeforeEyedropper
                        eyedropperActive = false
                        coverHaptics.play(Haptic.Tick)
                        settle()
                    }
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
    val disableSpotifyCanvas by AppSettings.disableSpotifyCanvas.collectAsStateWithLifecycle()
    val portraitQuality = CanvasRepository.albumPortraitQuality(
        context.resources.displayMetrics.widthPixels,
    )
    val portraitHeightRange = portraitQuality.heightRange
    // A animada automática que a página mostraria: cache primeiro, busca
    // depois, com o mesmo filtro de fonte da página. Sem a busca, um
    // álbum cuja canvas ainda não estava em cache abria o editor em 1:1
    // e a página em 3:4, e o botão Retrato parecia não responder.
    // Offline depois de reiniciar o cache em memória está vazio e a busca
    // não responde: quem sustenta o preview e o botão Animada é o que
    // ficou guardado — a URL do registro do download (o preview toca a
    // cópia local dela) ou a cópia local achada pelo álbum. Sem isso o
    // editor fingia que o álbum não tinha animada nenhuma.
    var pagePortraitCanvas by remember(page.browseId, canvasEnabled) {
        mutableStateOf<CanvasArtwork?>(
            if (canvasEnabled && page.type == BrowseType.ALBUM) {
                CanvasRepository.cachedAlbum(
                    album = page.catalogueAlbumTitle(),
                    artist = page.catalogueAlbumArtist(),
                    requirePortrait = true,
                    portraitHeightRange = portraitHeightRange,
                ) ?: OfflineAlbums.recordFor(page.browseId)
                    ?.animatedCoverPortraitUrl
                    ?.takeIf { it.isNotBlank() }
                    ?.let { portrait ->
                        CanvasArtwork(
                            url = OfflineAlbums.recordFor(page.browseId)
                                ?.animatedCoverUrl
                                ?.takeIf { it.isNotBlank() } ?: portrait,
                            portraitUrl = portrait,
                            source = runCatching {
                                CanvasSource.valueOf(
                                    OfflineAlbums.recordFor(page.browseId)
                                        ?.animatedCoverSource.orEmpty(),
                                )
                            }.getOrDefault(CanvasSource.OTHER),
                        )
                    }
                    ?: CanvasRepository.localAnimatedCoverForAlbum(
                        context,
                        page.catalogueAlbumTitle(),
                        page.catalogueAlbumArtist(),
                    )?.let { local ->
                        CanvasArtwork(url = local, portraitUrl = local)
                    }
            } else {
                null
            },
        )
    }
    LaunchedEffect(page.browseId, canvasEnabled, portraitHeightRange) {
        if (!canvasEnabled || page.type != BrowseType.ALBUM) {
            pagePortraitCanvas = null
            return@LaunchedEffect
        }
        if (pagePortraitCanvas == null) {
            // Sem espera artificial: a busca é rede/IO e a fila do
            // repositório já serializa com a da página — abrir o editor
            // enquanto a página ainda resolve a canvas só espera a mesma
            // resposta, em vez de somar um atraso próprio a ela. O cache,
            // quando a página já resolveu, entrou no primeiro quadro acima.
            pagePortraitCanvas = CanvasRepository.canvasForAlbum(
                page.catalogueAlbumTitle(),
                page.catalogueAlbumArtist(),
                requirePortrait = true,
                portraitHeightRange = portraitHeightRange,
            )
        }
        // Achou (ou já tinha do registro): a identidade fica no registro
        // do download e os bytes são baixados de verdade para filesDir,
        // para o preview animado e o botão Animada sobreviverem offline
        // e ao reiniciar — URL guardada com segmento só no cache não é
        // cópia.
        pagePortraitCanvas?.let { found ->
            OfflineAlbums.rememberAnimatedCover(
                page.browseId,
                found.url.takeIf {
                    it.startsWith("http://") || it.startsWith("https://")
                },
                found.portraitUrl?.takeIf {
                    it.startsWith("http://") || it.startsWith("https://")
                },
                found.source.name,
            )
            CanvasRepository.enqueuePersistAnimatedCover(
                context = context,
                remoteUrl = found.portraitUrl,
                portraitHeightRange = portraitHeightRange,
                album = page.catalogueAlbumTitle(),
                artist = page.catalogueAlbumArtist(),
            )
        }
    }
    val visiblePortraitCanvas = pagePortraitCanvas?.takeIf {
        it.portraitUrl != null &&
            (!disableSpotifyCanvas || it.source != CanvasSource.SPOTIFY)
    }
    // Há animada para o 3:4 (manual ou automática)? É o que decide o
    // quadro junto com a escolha 1:1 do rascunho.
    // Só o rascunho conta para a animada manual: savedVideo já espelha a
    // salva na abertura, e page.animatedCover continuava contando depois de
    // remover o vídeo — preview em 3:4 contra a página em 1:1.
    val hasAnimatedCover = draft.pickedVideo != null ||
        draft.savedVideo != null ||
        visiblePortraitCanvas != null
    // A animada efetiva: existe e está ligada no rascunho. É ela que manda
    // no quadro e no preview; desligada, a estática decide sozinha
    // (inclusive o 3:4 dela, sem a animada por cima).
    val animatedCoverShown = hasAnimatedCover && !draft.animatedCoverDisabled
    val coverPortraitShown = draft.coverPortraitShown(animatedCoverShown)
    // O vídeo do preview monta na primeira vez que a animada está ligada e
    // fica montado (pausado, dissolvido) ao desligar, para a troca cruzar
    // em vez de cortar. Quem abre já desligado não paga decoder nenhum
    // até religar.
    var animatedPreviewMounted by remember(draft.browseId) {
        mutableStateOf(!draft.animatedCoverDisabled)
    }
    LaunchedEffect(draft.animatedCoverDisabled) {
        if (!draft.animatedCoverDisabled) animatedPreviewMounted = true
    }
    val toggleCoverFormat: () -> Unit = {
        val expands = draft.toggleCoverFormat(animatedCoverShown)
        coverHaptics.play(
            if (expands) Haptic.ToggleOn else Haptic.ToggleOff,
        )
    }

    // A proporção da capa escolhida vem da própria imagem: retrato (até 3:4)
    // ganha o quadro alto, como a capa animada na página. Remota conta como
    // quadrada - o formato é personalização da imagem que ele escolheu.
    var firstCoverPass by remember(draft.browseId) { mutableStateOf(true) }
    LaunchedEffect(cover, draft.coverDetectionPass) {
        // Na abertura, uma escolha salva (o duplo toque) vence a detecção; a
        // partir daí, toda troca de foto dita o quadro. Na saída pelo
        // Cancelar a capa volta à salva e a detecção não pode mexer no
        // quadro no meio da animação.
        if (draft.sessionReverted) return@LaunchedEffect
        val skip = firstCoverPass && draft.picked == null && draft.hasSavedPortrait
        firstCoverPass = false
        if (skip) return@LaunchedEffect
        // Foto nova escolhida dita o quadro de novo: a escolha 1:1 era da
        // capa anterior.
        if (draft.picked != null) draft.coverSquare = false
        val local = cover?.takeIf {
            it.startsWith("file:") || it.startsWith("content:") || it.startsWith("/")
        }
        draft.noteDetectedCoverPortrait(
            local != null && withContext(Dispatchers.IO) {
            runCatching {
                val uri = if (local.startsWith("/")) Uri.fromFile(File(local)) else Uri.parse(local)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)
                    ?.use { BitmapFactory.decodeStream(it, null, bounds) }
                bounds.outHeight > bounds.outWidth
            }.getOrDefault(false)
            },
        )
    }
    val localRowsHere = remember(page.browseId) { LocalTrackRows.inAlbum(page.browseId) }
    // O preview espelha a página: álbum de vários discos mostra as
    // mesmas seções e a mesma numeração que reinicia por disco, na
    // mesma ordem agrupada. Um disco só, a lista de sempre.
    val discsVersion by AlbumDiscs.version.collectAsStateWithLifecycle()
    val discSections = remember(songs, discsVersion, MetadataOverrides.version) {
        songs.isMultiDisc(page.browseId)
    }
    // A mesma chegada animada da página, se os discos pousarem com o
    // editor aberto; conhecido nasce agrupado, sem entrada.
    val discReduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val discReveal = rememberDiscReveal(
        sections = discSections,
        ready = songs.isNotEmpty(),
        reduceMotion = discReduceMotion,
    )
    val shownSongs = remember(songs, MetadataOverrides.version, discsVersion) {
        if (songs.isMultiDisc(page.browseId)) {
            songs.sortedBy { it.effectiveDisc(page.browseId) }
        } else {
            songs
        }
    }
    val discNumbers = remember(shownSongs, MetadataOverrides.version, discsVersion) {
        if (!shownSongs.isMultiDisc(page.browseId)) {
            emptyMap()
        } else {
            val byTag = songs.useTrackTags()
            val explicit = songs.associate { s ->
                s.videoId to (MetadataOverrides.numberFor(s.videoId)
                    ?: (if (byTag) s.trackNumber else null)
                    ?: AlbumDiscs.trackFor(s.videoId, page.browseId))
            }
            shownSongs.discDisplayNumbers(explicit, page.browseId)
        }
    }
    var missingLocal by remember(page.browseId) { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(localRowsHere) {
        missingLocal = if (localRowsHere.isEmpty()) {
            emptySet()
        } else {
            LocalTrackRows.missing(context, page.browseId)
        }
    }
    val likeOverrides by LikeState.overrides.collectAsStateWithLifecycle()
    val offlineLiked by OfflinePlaylists.liked.collectAsStateWithLifecycle()
    val hiddenByAlbum by HiddenTracksStore.hidden.collectAsStateWithLifecycle()
    val hiddenHere = hiddenByAlbum[page.browseId].orEmpty()
    val downloadedIds by Downloads.saved.collectAsStateWithLifecycle()
    // A linha local já está no aparelho: fora da conta, como no cabeçalho
    // da página, senão o glifo nunca acendia com ela na lista.
    val downloadableSongs = songs.filterNot { LocalTrackRows.isLocal(it.videoId) }
    val downloaded = downloadableSongs.isNotEmpty() &&
        downloadableSongs.all { it.videoId in downloadedIds }
    // A linha que está tocando é a mesma linha destacada na página.
    val isCurrentRow = playingRowMatcher(songs, currentSong)
    val pageContent: @Composable () -> Unit = {
    Box(
        Modifier
            .fillMaxSize()
            .background(shownPalette.background),
    ) {

        LazyColumn(
            state = listState,
            // O topo é o da camada do título: quem reserva a barra é o
            // cabeçalho, como na página. O pé leva a altura do teclado.
            contentPadding = PaddingValues(
                bottom = contentPadding.calculateBottomPadding(),
            ),
            modifier = Modifier.fillMaxSize(),
            // O preview é uma foto da página: não rola. Quem se move é o
            // painel embaixo, como nos editores da Apple.
            userScrollEnabled = false,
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
                val draw: @Composable (InfoHeaderFace) -> Unit = { f ->
                    InfoHeaderBlock(
                        face = f,
                        // O quadro do preview é o da página: retrato 3:4
                        // com animada ou estática retrato, 1:1 estática
                        // quando o usuário escolheu o quadrado.
                        portraitCover = coverPortraitShown,
                        // A sangria é a da página: a opção de tela cheia
                        // ligada sangra mesmo sem retrato, e o retrato
                        // mostrado sangra junto.
                        fullBleed = fullBleedSetting || coverPortraitShown,
                        // Sem a opção, o retrato cresce da emoldurada para a
                        // sangrada com a mola, como na página; com ela, já
                        // nasce sangrado.
                        portraitBleedFromSmall = !fullBleedSetting &&
                            coverPortraitShown,
                        // Preview fiel: a manual vence a automática, como
                        // na página; sem manual, a automática buscada
                        // acima toca aqui também — sem ela, desligar a
                        // animada num álbum de estática retrato não
                        // mudava nada visível no cartão.
                        // A animada monta já na abertura, junto com a
                        // mola: a estática embaixo é o pôster e o vídeo
                        // dissolve sobre ela no primeiro quadro, que vem
                        // do cache em disco da página. Esperar a entrada
                        // assentar somava a mola inteira ao buffer e a
                        // capa levava segundos para aparecer no cartão.
                        animatedCover = if (animatedPreviewMounted) {
                            draft.pickedVideo?.toString() ?: draft.savedVideo
                                ?: visiblePortraitCanvas?.portraitUrl
                        } else {
                            null
                        },
                        animatedCoverEnabled = !draft.animatedCoverDisabled,
                        animatedCoverQuality = portraitQuality,
                        glowEnabled = entrySettled,
                        titleFontKey = draft.fontFamily,
                        titleFontWeight = draft.fontWeight,
                        titleFontScale = draft.fontScale,
                        coverFocusX = draft.coverFocusX,
                        coverFocusY = draft.coverFocusY,
                        type = draft.type,
                        year = draft.shownYear,
                        page = page,
                        artist = songs.firstOrNull(),
                        palette = shownPalette,
                        playtime = playtime,
                        onCoverPick = if (eyedropperActive) pickCoverColor else null,
                        // No modo conta-gotas o cartao é só a capa. Tocar
                        // num campo cancela o modo sem mudar a cor em vez
                        // de abrir painel por cima da amostragem.
                        onTitle = {
                            if (eyedropperActive) {
                                cancelEyedropper()
                            } else {
                                openPanel(EditorPanel.TITLE)
                            }
                        },
                        onArtist = {
                            if (eyedropperActive) {
                                cancelEyedropper()
                            } else {
                                openPanel(EditorPanel.ARTIST)
                            }
                        },
                        onCover = {
                            if (eyedropperActive) {
                                cancelEyedropper()
                            } else {
                                closePanel()
                                coverMenuOpen = true
                            }
                        },
                        onCoverAspect = toggleCoverFormat,
                        onCoverDrag = { dx, dy ->
                            // Arrastar a foto para a direita mostra o lado esquerdo.
                            draft.coverFocusX = (draft.coverFocusX - dx).coerceIn(0f, 1f)
                            draft.coverFocusY = (draft.coverFocusY - dy).coerceIn(0f, 1f)
                            // Descobriu o gesto onde a dica aparece
                            // (CAPA, retrato): ela some e nunca mais
                            // volta. Arrastar em outra aba/quadro não
                            // queima a dica antes de ela ser vista.
                            if (editorTab == AlbumEditorTab.ARTWORK &&
                                coverPortraitShown
                            ) {
                                AppSettings.setCoverFrameHintSeen()
                            }
                        },
                        onExplicit = {
                            if (eyedropperActive) {
                                cancelEyedropper()
                            } else if (!draft.saving) {
                                draft.explicit = !draft.explicit
                                coverHaptics.play(
                                    if (draft.explicit) {
                                        Haptic.ToggleOn
                                    } else {
                                        Haptic.ToggleOff
                                    },
                                )
                            }
                        },
                        onType = {
                            if (eyedropperActive) {
                                cancelEyedropper()
                            } else {
                                openPanel(EditorPanel.TYPE)
                            }
                        },
                        onYear = {
                            if (eyedropperActive) {
                                cancelEyedropper()
                            } else {
                                openPanel(EditorPanel.YEAR)
                            }
                        },
                    )
                }
                // Um desenho só, ao vivo: sem cópia cruzando por cima (era o
                // conteúdo fantasma das transições) e sem recriar capa/brilho.
                draw(face)
            }

            // Os botões da página, na ordem da página e no vão dela (#119,
            // #284): 19dp depois do cabeçalho, fixo - com ou sem descrição.
            if (songs.isNotEmpty()) {
                item(key = "info-controls") {
                    Spacer(Modifier.height(INFO_META_ACTIONS_GAP))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = 1f - (1f - INERT_ALPHA) *
                                    editorMorph(editorProgress.value).coerceIn(0f, 1f)
                            }
                            .clearAndSetSemantics { },
                    ) {
                        AlbumActionRow(
                            palette = shownPalette,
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
                            // O espelho acompanha o estado real da página:
                            // tocando uma faixa deste álbum, o play vira
                            // pause (com morph), como na página de baixo.
                            isPlaying = isPlaying && songs.any { isCurrentRow(it) },
                            inert = true,
                        )
                    }
                }
            }

            // A descrição DEPOIS dos botões, como na página, só exibição:
            // tocar nela (ou no convite) abre o painel de edição embaixo.
            // #284: os vãos da página - 12dp até a divisória sem descrição
            // e 4dp com, texto sempre ACIMA da divisória, como na página.
            item(key = "info-description") {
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
                    if (draft.description.isNotBlank()) {
                        AlbumDescriptionBlock(
                            text = draft.description,
                            palette = shownPalette,
                            onEdit = {
                                if (eyedropperActive) {
                                    cancelEyedropper()
                                } else {
                                    openPanel(EditorPanel.DESCRIPTION)
                                }
                            },
                            actionsGap = 0.dp,
                            descriptionTopPadding = 0.dp,
                            highlightColor = shownPalette.onBackground,
                        )
                    } else {
                        Box(
                            Modifier.graphicsLayer {
                                alpha = editorMorph(editorProgress.value).coerceIn(0f, 1f)
                            },
                        ) {
                            InfoDescriptionInvite(
                                palette = shownPalette,
                                onClick = {
                                    if (eyedropperActive) {
                                        cancelEyedropper()
                                    } else {
                                        openPanel(EditorPanel.DESCRIPTION)
                                    }
                                },
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
                            thickness = 1.dp,
                            color = shownPalette.divider,
                        )
                    }
                }
            }

            itemsIndexed(shownSongs, key = { _, song -> "info-row-${song.videoId}" }) { index, song ->
                if (discSections && (index == 0 ||
                        shownSongs[index - 1].effectiveDisc(page.browseId) != song.effectiveDisc(page.browseId))
                ) {
                    AlbumDiscHeader(
                        disc = song.effectiveDisc(page.browseId),
                        palette = shownPalette,
                        first = index == 0,
                        reveal = discReveal,
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = 1f - (1f - INERT_ALPHA) *
                                    editorMorph(editorProgress.value).coerceIn(0f, 1f)
                            }
                            .clearAndSetSemantics { },
                    )
                }
                AlbumTrackRow(
                    song = song,
                    numbered = true,
                    releaseCover = page.thumbnailUrl,
                    palette = shownPalette,
                    trackNumber = if (discSections && discReveal >= 0.5f) {
                        discNumbers[song.videoId] ?: (index + 1)
                    } else {
                        song.trackNumber ?: (index + 1)
                    },
                    trackNumberAlpha = discNumberAlpha(discReveal),
                    artistBadgeSurface = albumExplicitBadgeSurface(shownPalette),
                    detailTint = shownPalette.onBackgroundDetail,
                    downloadedTint = shownPalette.onBackground,
                    liked = likeOverrides[song.videoId] == LikeStatus.LIKE ||
                        (LocalTrackRows.isLocal(song.videoId) && song.localUri in offlineLiked),
                    isCurrent = isCurrentRow(song),
                    isPlaying = isCurrentRow(song) && isPlaying,
                    localRow = LocalTrackRows.row(song.videoId) != null,
                    missing = song.videoId in missingLocal,
                    hidden = song.videoId in hiddenHere,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = 1f - (1f - INERT_ALPHA) *
                                editorMorph(editorProgress.value).coerceIn(0f, 1f)
                        }
                        .clearAndSetSemantics { },
                    inert = true,
                )
                if (index < shownSongs.lastIndex &&
                    !(discSections &&
                        shownSongs[index + 1].effectiveDisc(page.browseId) != song.effectiveDisc(page.browseId))
                ) {
                    AlbumRowDivider(shownPalette)
                }
            }

            if (songs.isNotEmpty()) {
                item(key = "album-tracklist-end") {
                    AlbumTracklistEnd(shownPalette)
                }
            }

        }
    }
    }

    // O Pronto com foto/vídeo manual importa para temporário e só troca
    // com a capa anterior depois de a nova pousar inteira: falha avisa,
    // mantém a anterior e o rascunho, e o editor volta ao repouso — antes
    // a importação que falhava salvava em silêncio sem a capa escolhida
    // (e podia ter apagado a anterior no caminho). Com a troca feita, o
    // host só grava a edição; se essa gravação falhar, arquivos e
    // rascunho voltam ao retrato de antes do Pronto.
    var coverImportInFlight by remember(draft.browseId) {
        mutableStateOf(false)
    }
    val saveScope = rememberCoroutineScope()
    val saveWithSafeCoverImport: ((Boolean) -> Unit) -> Unit = { afterSave ->
        eyedropperActive = false
        if (draft.saving || coverImportInFlight) {
            afterSave(false)
        } else if (draft.picked == null && draft.pickedVideo == null) {
            onSave { saved ->
                if (saved) {
                    enqueueArtistPhotosAfterSave(context, draft, songs)
                }
                afterSave(saved)
            }
        } else {
            coverImportInFlight = true
            val pickedBefore = draft.picked
            val pickedVideoBefore = draft.pickedVideo
            val savedCoverBefore = draft.savedCover
            val savedVideoBefore = draft.savedVideo
            saveScope.launch {
                val coverTemp = pickedBefore?.let { uri ->
                    importCoverToTemp(
                        context,
                        draft.browseId,
                        uri,
                        preserveOriginal = true,
                    )
                }
                val videoTemp = pickedVideoBefore?.let { uri ->
                    importVideoToTemp(context, draft.browseId, uri)
                }
                if ((pickedBefore != null && coverTemp == null) ||
                    (pickedVideoBefore != null && videoTemp == null)
                ) {
                    coverTemp?.delete()
                    videoTemp?.delete()
                    coverImportInFlight = false
                    Toast.makeText(
                        context,
                        R.string.album_editor_cover_import_failed,
                        Toast.LENGTH_LONG,
                    ).show()
                    afterSave(false)
                    return@launch
                }
                val backup = backupAlbumCoverFiles(context, draft.browseId)
                val importedCover = coverTemp?.let { temp ->
                    swapImportedCover(context, draft.browseId, temp)
                }
                val importedVideo = videoTemp?.let { temp ->
                    swapImportedVideo(context, draft.browseId, temp)
                }
                if ((pickedBefore != null && importedCover == null) ||
                    (pickedVideoBefore != null && importedVideo == null)
                ) {
                    coverTemp?.delete()
                    videoTemp?.delete()
                    backup.restore()
                    coverImportInFlight = false
                    Toast.makeText(
                        context,
                        R.string.album_editor_cover_import_failed,
                        Toast.LENGTH_LONG,
                    ).show()
                    afterSave(false)
                    return@launch
                }
                importedCover?.let { draft.noteImportedCover(it) }
                importedVideo?.let { draft.noteImportedVideo(it) }
                onSave { saved ->
                    if (saved) {
                        saveScope.launch { backup.discard() }
                        enqueueArtistPhotosAfterSave(context, draft, songs)
                        coverImportInFlight = false
                        afterSave(true)
                    } else {
                        saveScope.launch {
                            backup.restore()
                            draft.restoreAfterFailedSave(
                                pickedBefore,
                                pickedVideoBefore,
                                savedCoverBefore,
                                savedVideoBefore,
                            )
                            coverImportInFlight = false
                            afterSave(false)
                        }
                    }
                }
            }
        }
    }

    // O editor em zoom out é o ÚNICO editor do álbum: a página espelhada
    // (pageContent) só existe como conteúdo do cartão, fixo e só exibição.
    // Quem edita texto é o painel na área de controles, embaixo.
    AlbumStyleEditorOverlay(
        progress = editorProgress,
        draft = draft,
        palette = shownPalette,
        tab = editorTab,
        onTab = {
            editorTab = it
            if (it != AlbumEditorTab.COLORS) eyedropperActive = false
        },
        eyedropperActive = eyedropperActive,
        onEyedropper = setEyedropper,
        colorSuggestions = colorSuggestions,
        eyedropperSample = eyedropperSample,
        pickBitmap = pickBitmap,
        onEyedropperCancel = cancelEyedropper,
        pageContent = pageContent,
        panel = panel,
        onPanel = {
            eyedropperActive = false
            openPanel(it)
        },
        onClosePanel = closePanel,
        coverPortraitShown = coverPortraitShown,
        onToggleCoverFormat = toggleCoverFormat,
        hasAnimatedCover = hasAnimatedCover,
        onToggleAnimatedCover = { draft.toggleAnimatedCover() },
        onCoverMenu = { coverMenuOpen = true },
        coverMenuOpen = coverMenuOpen,
        onCoverMenuDismiss = { coverMenuOpen = false },
        // Quem acompanha o Restaurar é o retrato da sessão no rascunho
        // (restoreOriginal o troca pelo cru quando o apagar termina): ler
        // cor/fonte aqui, antes do apagar assíncrono, guardava os valores
        // de antes e o Cancelar ressuscitava cor/fonte apagados.
        onRestore = onRestore,
        onPickCoverPhoto = {
            coverMenuOpen = false
            onPickCoverPhoto()
        },
        onPickCoverVideo = {
            coverMenuOpen = false
            onPickCoverVideo()
        },
        onAddLocalTrack = onAddLocalTrack,
        localTrackPending = localTrackPending,
        suspendForLocalTrack = suspendForLocalTrack,
        onPrepareCancel = {
            // No começo da saída o rascunho volta ao que a página mostra:
            // o cartão cresce já com o conteúdo dela. O retrato da sessão
            // já cobre cor, fonte e peso (e acompanha o Restaurar e a
            // remoção de fonte importada, que um snapshot à parte não
            // acompanhava).
            draft.revertSession()
            eyedropperActive = false
        },
        onCancel = {
            if (!draft.saving) onExitWithoutSaving() else false
        },
        onSave = saveWithSafeCoverImport,
        onDone = {
            if (!draft.saving) onExitWithoutSaving() else false
        },
    )
}

/**
 * O menu da capa, aberto pelo toque nela: uma folha no rodapé com o mesmo
 * material, a mesma mola e as mesmas linhas dos alertas do app. Só aparece o
 * que faz sentido no estado - "Voltar à capa original" só quando há uma escolhida.
 */
@Composable
internal fun CoverActionsSheet(
    /** Aberta ou saindo: a saída reverte a mesma mola da entrada. */
    visible: Boolean,
    palette: ArtworkPalette,
    /** A fonte de borrão do cartão, para o painel no BlurTint. */
    hazeState: HazeState?,
    hasCover: Boolean,
    hasVideo: Boolean,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onRemoveVideo: () -> Unit,
    onUseDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = rememberPageBarColors(palette = palette, active = true)
    // O mesmo painel dos alertas (albumAlertPanel), nos três modos. O
    // canto é o do menu da faixa (30dp contínuo).
    val shape = IosMenuShape
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // O mesmo fundo dos menus da página, como em toda folha do app:
    // 12+ desfoque de verdade, 11- o desfoque simulado da foto
    // capturada e borrada. Só reduzir desfoque fica no véu tingido.
    val captureBackdrop = !reduceDynamicBlur

    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val backdrop = rememberAlbumMenuBackdrop()
    var captureToken by remember { mutableStateOf<Int?>(null) }
    var ready by remember { mutableStateOf(!captureBackdrop) }
    val enter = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // Arrasto para fechar: o deslocamento soma ao translationY da
    // entrada; soltar longe fecha pela mesma mola, perto volta.
    val dragY = remember { Animatable(0f) }
    var panelHeightPx by remember { mutableStateOf(0) }
    LaunchedEffect(visible) {
        // Folha nunca atrás do teclado, como nas confirmações:
        // abrir encerra a digitação e o imePadding do véu segura
        // a folha acima do IME enquanto ele desce.
        if (visible) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    LaunchedEffect(Unit) {
        if (captureBackdrop) {
            // Captura já, em paralelo, como nos menus da página:
            // emitir o begin e segurar a folha invisível por UM
            // quadro para a foto sair do editor limpo, sem véu nem
            // painel nela. A folha sobe logo em seguida, sem
            // esperar a foto — ela cruza em fade quando fica pronta.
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
            // Saída simétrica: desliza de volta para baixo com a
            // mesma mola, em vez de só dissolver no lugar.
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
            if (reduceMotion) tween(0) else tween(200, easing = INFO_SWAP_EASING),
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            captureToken?.let { token -> backdrop.end(token) }
            captureToken = null
        }
    }
    // Sem foto (captura falhou), o chão é o fundo tingido do editor
    // com o véu por cima — nunca preto puro. Só entra depois da
    // captura: antes, ele mesmo seria fotografado no lugar do editor.
    val editorTint = lerp(palette.background, Color.Black, 0.55f)
    val cancelLabel = stringResource(R.string.cancel)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (captureBackdrop && ready && backdrop.settled && backdrop.image == null) {
                    Modifier.background(editorTint)
                } else {
                    Modifier
                },
            )
            // Véu tingido desde o toque nos três modos (com desfoque
            // reduzido ele é o chão inteiro; senão a foto borrada
            // cruza por cima quando chega).
            .background(editorTint.copy(alpha = 0.45f * veil.value))
            .semantics {
                contentDescription = cancelLabel
                role = Role.Button
            }
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (captureBackdrop) {
            // Véu tingido, nunca preto puro: o chão do editor já é a
            // cor do álbum escurecida, e véu preto por cima lia como
            // fundo preto num quadro do menu.
            AlbumMenuBackdropSurface(
                state = backdrop,
                fade = { enter.value },
                veilColor = editorTint,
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
                        // A mesma largura das barras de baixo (mini
                        // player e navegação), para a folha ler como
                        // o mesmo objeto.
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
                            // Desliza a altura inteira: entra de baixo
                            // da tela e sai pelo mesmo caminho.
                            translationY = (1f - p) *
                                (panelHeightPx + 16.dp.toPx()) + dragY.value
                            alpha = p.coerceIn(0f, 1f)
                        }
                        // O painel do alerta, nos três modos.
                        .albumAlertPanel(shape, colors, hazeState)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { })
                        }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        val next = dragY.value + dragAmount
                                        dragY.snapTo(
                                            // Para cima só um respiro
                                            // elástico; para baixo, livre.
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
                                    if (dragY.value > 80.dp.toPx()) {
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
                            label = stringResource(R.string.cover_back_to_original),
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
    /** Conta-gotas ativo: o gesto na capa amostra a cor. Null é o gesto normal. */
    onCoverPick: ((CoverPickPhase, Offset, IntSize, Offset) -> Unit)? = null,
    /** O ponto focal da capa estática, 0..1 (0.5 = centro). */
    coverFocusX: Float = 0.5f,
    coverFocusY: Float = 0.5f,
    /** O vídeo da capa animada em edição (escolhido ou já salvo); null sem vídeo. */
    animatedCover: String? = null,
    /** A animada ligada no rascunho; desligada, o preview é só a estática. */
    animatedCoverEnabled: Boolean = true,
    /** A régua do 3:4 da página: mesma variante HLS, mesmo cache em disco. */
    animatedCoverQuality: CanvasRepository.AlbumPortraitQuality? = null,
    /** A fonte do título no rascunho (aba FONTES); null é a fonte do app. */
    titleFontKey: String? = null,
    /** O peso do título no rascunho; null é o padrão da fonte. */
    titleFontWeight: Int? = null,
    /** O tamanho do título no rascunho, em porcentagem (70..160). */
    titleFontScale: Int = 100,
    /** O brilho da capa só depois da entrada assentar (decode + desfoque). */
    glowEnabled: Boolean = true,
    type: String,
    year: String,
    page: DetailPage,
    artist: Song?,
    palette: ArtworkPalette,
    playtime: String?,
    onTitle: () -> Unit,
    onArtist: () -> Unit,
    onCover: () -> Unit,
    /** O duplo toque na capa: alterna o quadro 1:1 ↔ 3:4. */
    onCoverAspect: () -> Unit,
    /** O arrasto na capa, em fração do quadro: move o ponto focal. */
    onCoverDrag: (Float, Float) -> Unit,
    onExplicit: () -> Unit,
    onType: () -> Unit,
    onYear: () -> Unit,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val glowUrl = if (glowEnabled && page.type == BrowseType.ALBUM && !reduceDynamicBlur) {
        face.cover.artworkAt(HEADER_ART_PX)
    } else {
        null
    }
    val albumGlow = rememberAlbumCoverGlow(glowUrl)
    val mbVersion by MusicBrainzCredits.updates.collectAsStateWithLifecycle()
    // O gênero do preview com o MESMO fallback da página: o guardado no
    // registro do download primeiro (offline ele é a verdade), depois o
    // MusicBrainz pela identidade de catálogo e, por último, pelo título
    // exibido — antes o preview só perguntava ao MusicBrainz e o gênero
    // sumia no cartão de um álbum que a página mostrava com gênero.
    val offlineVersionForGenre by OfflineAlbums.updates
        .collectAsStateWithLifecycle()
    val offlineRecordForGenre = remember(
        page.browseId,
        offlineVersionForGenre,
    ) {
        OfflineAlbums.recordFor(page.browseId)
    }
    val infoGenre = remember(
        mbVersion,
        page.browseId,
        page.title,
        page.subtitle,
        face.credit,
        offlineRecordForGenre?.genre,
        offlineRecordForGenre?.title,
        offlineRecordForGenre?.artist,
    ) {
        val recordedTitle = if (page.type == BrowseType.ALBUM) {
            offlineRecordForGenre?.title?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val recordedArtist = if (page.type == BrowseType.ALBUM) {
            offlineRecordForGenre?.artist?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val genreTitle = if (page.type == BrowseType.ALBUM) {
            page.catalogueAlbumTitle().ifBlank { recordedTitle.orEmpty() }
        } else {
            ""
        }
        val genreArtist = page.catalogueAlbumArtist()
            .takeIf { it.isNotBlank() }
            ?: recordedArtist
            ?: page.originals?.subtitle?.takeIf { it.isNotBlank() }
            ?: page.subtitle.ifBlank { face.credit }
        val altGenreArtist = page.subtitle.ifBlank { genreArtist }
        offlineRecordForGenre?.genre?.takeIf { it.isNotBlank() }
            ?: if (genreTitle.isBlank()) {
                null
            } else {
                MusicBrainzCredits.albumGenre(genreTitle, genreArtist)
                    ?: if (page.title.isNotBlank() &&
                        page.title != genreTitle
                    ) {
                        MusicBrainzCredits.albumGenre(
                            page.title,
                            altGenreArtist,
                        )
                    } else {
                        null
                    }
            }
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
            genre = albumGenreName(infoGenre),
        ),
        isExplicit = face.explicit,
        // O corte escolhido na aba FONTES desenha o título do cartão na
        // hora: sem isto a escolha só existia no rascunho e no campo do
        // painel, e tocar num peso não mudava nada na prévia.
        titleFontKey = titleFontKey,
        titleFontWeight = titleFontWeight,
        titleFontScale = titleFontScale,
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
        animatedCoverEnabled = animatedCoverEnabled,
        animatedCoverQuality = animatedCoverQuality,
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
        // Só exibição: título/artista em repouso, toques abrem o painel.
        titleField = null,
        artistEditor = null,
        artistEditing = false,
    )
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
    onType: () -> Unit,
    onYear: () -> Unit,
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
            onTap = onType,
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
    // Sem ano conhecido o marcador ainda existe no editor: tocar abre o
    // painel do ano, que é onde ele é posto.
    // Sem ano, o "0000" é convite, não conteúdo: tinta secundária, como o
    // placeholder do painel. Com ano, é campo na cor principal.
    val yearColor = if (year.isEmpty()) metaApagada else palette.onBackground
    segments += AlbumMetaSegment(
        text = year.ifEmpty { "0000" },
        content = {
            AnimatedMetaLabel(
                text = year.ifEmpty { "0000" },
                color = yearColor,
                onTap = onYear,
                restingMarkColor = yearColor,
            )
        },
        color = yearColor,
    )
    if (!playtime.isNullOrEmpty()) {
        // #284: a duração não se edita, então vai apagada como os botões
        // inertes - na secundária da paleta, a mesma do gênero, que #160
        // garante acima do piso de contraste (o 38% dos botões não passava).
        segments += AlbumMetaSegment(text = playtime, color = metaApagada)
    }
    return segments
}

/** As abas do editor de estilo, na barrinha de baixo. */
private enum class AlbumEditorTab(val labelRes: Int) {
    ARTWORK(R.string.album_editor_tab_artwork),
    DETAILS(R.string.album_editor_tab_details),
    COLORS(R.string.album_editor_tab_colors),
    FONTS(R.string.album_editor_tab_fonts),
}

/** Para onde a saída animada do editor vai quando ela termina. */
private enum class EditorExit { CANCEL, DONE }

/**
 * A camada de controles do editor (Cancelar/Pronto em cima, abas e
 * painéis embaixo) lida do MESMO progresso do cartão: entra e sai como
 * uma camada só, sem escalonamento entre grupos, no trecho final da
 * mola em que o cartão já encolheu o bastante para não cobri-la.
 */
private fun Modifier.editorChromeLayer(progress: Animatable<Float, *>): Modifier =
    this.graphicsLayer {
        // Lido aqui dentro: a camada entra/sai sem recompor os controles
        // a cada quadro da mola do cartão.
        val shown = ((editorMorph(progress.value) - 0.35f) / 0.65f)
            .coerceIn(0f, 1f)
        alpha = shown
        translationY = (1f - shown) * 12.dp.toPx()
    }

/** O piso da saída pelo Pronto: cartão em tela cheia e opaco (crossfade
 *  da entrega em 1), esperando o salvar confirmar para completar. */
private const val EDITOR_EXIT_FLOOR = 0.04f

/**
 * O trecho do progresso que é geometria: 0 é o cartão casado com a
 * página (tela cheia, topo e escala dela), 1 é o cartão em repouso.
 * O primeiro trecho do progresso (até [EDITOR_EXIT_FLOOR]) é só o alfa
 * da entrega, com o cartão já alinhado sobre a página: antes a
 * geometria andava junto com o alfa, e o crossfade final cruzava duas
 * cópias desencontradas — capa ~14dp abaixo da página, título e
 * metadados duplicados em alturas diferentes. Agora o fade cruza
 * cópias no mesmo lugar (só o chrome da página aparece através dele)
 * e o encolher/crescer acontece inteiro com o cartão opaco: um objeto
 * só, sem fantasma. Sem teto em 1: o overshoot da mola continua
 * encolhendo um fio além do repouso, como antes.
 */
private fun editorMorph(progress: Float): Float =
    ((progress - EDITOR_EXIT_FLOOR) / (1f - EDITOR_EXIT_FLOOR))
        .coerceAtLeast(0f)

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
 * Entrada e saída são um progresso só, numa mola: 0 é a página em tela
 * cheia, 1 é o cartão. O cartão nasce exatamente na geometria da página
 * (que continua composta atrás do Dialog), encolhe com raio concêntrico
 * e o fundo tingido junto; Cancelar/Pronto e controles são uma camada
 * só nesse mesmo progresso. Na saída o caminho inverte: o cartão cresce
 * até casar com a geometria da página, os controles saem juntos e só
 * então, já alinhado, o alfa entrega para a página de baixo — miniplayer
 * e barra de abas aparecem através do fade, sem segunda cópia de capa
 * ou título em outro lugar (ver editorMorph). Só quando a mola assenta
 * em 0 a rota fecha, uma vez só. Reduzir animação é troca seca.
 */
@Composable
private fun AlbumStyleEditorOverlay(
    /** 0 = página em tela cheia, 1 = cartão em repouso. */
    progress: Animatable<Float, *>,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    tab: AlbumEditorTab,
    onTab: (AlbumEditorTab) -> Unit,
    eyedropperActive: Boolean,
    onEyedropper: (Boolean) -> Unit,
    /** As sugestões da capa para a aba CORES; vazia enquanto a capa é lida. */
    colorSuggestions: List<AlbumColorSuggestion>,
    /** A amostragem viva para a lupa. Null fora do gesto e do assentamento. */
    eyedropperSample: EyedropperSample?,
    /** A foto decodificada que a lupa amplia. Null enquanto ela carrega. */
    pickBitmap: android.graphics.Bitmap?,
    /** Sai do modo conta-gotas restaurando a cor de entrada. */
    onEyedropperCancel: () -> Unit,
    pageContent: @Composable () -> Unit,
    /** Painel de edição aberto na área de controles; null mostra as abas. */
    panel: EditorPanel?,
    onPanel: (EditorPanel) -> Unit,
    onClosePanel: () -> Unit,
    /** O quadro que a página mostrará agora: o botão Formato lê isto. */
    coverPortraitShown: Boolean,
    onToggleCoverFormat: () -> Unit,
    /** Há capa animada (automática ou manual): só então o botão Animada existe. */
    hasAnimatedCover: Boolean,
    onToggleAnimatedCover: () -> Unit,
    onCoverMenu: () -> Unit,
    coverMenuOpen: Boolean,
    onCoverMenuDismiss: () -> Unit,
    onRestore: () -> Unit,
    onPickCoverPhoto: () -> Unit,
    onPickCoverVideo: () -> Unit,
    /** Círculo Faixa da aba CAPA: seletor de arquivo + editor de tags. */
    onAddLocalTrack: () -> Unit,
    /** Fluxo da faixa local em voo: controles travados, voltar contido. */
    localTrackPending: Boolean,
    /** Tags da faixa local abertas: o Dialog sai, a composição fica. */
    suspendForLocalTrack: Boolean,
    /** Desfaz a sessão no começo da saída pelo Cancelar. */
    onPrepareCancel: () -> Unit,
    /** Fecha a rota; false se a rota visível já não é este editor. */
    onCancel: () -> Boolean,
    /** Grava e chama o callback com o resultado (página atualizada ou falha). */
    onSave: ((Boolean) -> Unit) -> Unit,
    /** Fecha a rota; false se a rota visível já não é este editor. */
    onDone: () -> Boolean,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val coverFrameHintSeen by AppSettings.coverFrameHintSeen
        .collectAsStateWithLifecycle()
    // Medidas da composição: o topo medido ancora o cartão, e o retângulo
    // dos controles separa "tocar fora" de "tocar no painel".
    var topBarHeight by remember(draft.browseId) { mutableStateOf(96.dp) }
    var controlsBounds by remember(draft.browseId) { mutableStateOf(Rect.Zero) }
    // A altura medida da área de controles (abas ou painel, com o
    // teclado e a barra de navegação dentro da medida) e a altura dela
    // só com as abas: é o excesso sobre as abas que encolhe o cartão,
    // lido direto da medida
    // animada — painel, teclado e resultados já animam essa altura, e o
    // cartão acompanha os mesmos quadros em vez de perseguir com outra
    // mola por cima.
    var controlsHeight by remember(draft.browseId) { mutableStateOf(0.dp) }
    var tabControlsHeight by remember(draft.browseId) { mutableStateOf(0.dp) }
    // A fonte de desfoque dos véus e das pílulas é o próprio cartão,
    // registrado dentro do Dialog. O hazeState do host amostra a página
    // em tela cheia atrás do Dialog: borrão desalinhado do cartão
    // encolhido, um fantasma da página por cima dele no Android 12+.
    // Com a fonte no cartão, véu e pílulas borram o que está de fato
    // atrás deles. No repouso o multiplicador do cartão é 1 e a
    // geometria medida é a desenhada, então o borrão assenta alinhado;
    // durante a entrada/saída ele acompanha a geometria medida (sem o
    // multiplicador visual) enquanto o véu ainda está entrando/saindo
    // com a camada de controles, sem fantasma parado no repouso.
    val cardHazeState = remember(draft.browseId) { HazeState() }

    // Um progresso só para entrada e saída: 0 é a página em tela cheia,
    // 1 é o cartão em repouso. Cartão, fundo tingido e camada de
    // controles leem todos dele, então nada entra ou sai em outro tempo.
    // `exitAction` trava qualquer outro toque até a rota fechar.
    val editorSpring = spring<Float>(dampingRatio = 0.92f, stiffness = 300f)
    var exitAction by remember(draft.browseId) { mutableStateOf<EditorExit?>(null) }
    var askDiscard by remember(draft.browseId) { mutableStateOf(false) }
    var askRestore by remember(draft.browseId) { mutableStateOf(false) }
    // Os alertas da aba FONTES: arquivo que não é fonte e remover importada.
    var fontImportFailed by remember(draft.browseId) { mutableStateOf(false) }
    var fontToRemove by remember(draft.browseId) {
        mutableStateOf<ImportedTitleFont?>(null)
    }
    // Importação de fonte em voo: mora aqui, e não na aba FONTES, porque
    // ela trava o editor inteiro (controlsEnabled) — Pronto/Cancelar no
    // meio da importação gravavam/saíam sem a fonte que estava chegando,
    // ou o resultado caía num rascunho já descartado. Trocar de aba no
    // meio também cancelava o escopo da aba e perdia o resultado.
    var fontImporting by remember(draft.browseId) { mutableStateOf(false) }
    // O job da importação, para o chip de espera e o voltar cancelarem
    // de verdade em vez de só abandonar o resultado.
    var fontImportJob by remember(draft.browseId) { mutableStateOf<Job?>(null) }
    // Voltar salvando força o chip de espera a aparecer na hora: o
    // gesto tem resposta visível sem cancelar a gravação no meio.
    var savingChipForced by remember(draft.browseId) { mutableStateOf(false) }
    val overlayScope = rememberCoroutineScope()
    LaunchedEffect(draft.browseId) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, editorSpring)
        }
    }
    // Gravando ou já saindo, nada responde: um segundo pop levaria a página
    // do álbum junto, e um segundo Done gravaria duas vezes. Na entrada,
    // enquanto a camada de controles ainda está invisível (o trecho do
    // progresso em que editorChromeLayer a mantém em alfa 0), Cancelar/
    // Pronto também não respondem: toque no que não se vê não sai nem grava.
    // O progresso NÃO é lido em composição: cartão, fundo, véus e camada
    // de controles leem dele dentro de graphicsLayer/offset/draw. Aqui só
    // o limiar que liga os controles, derivado — ele vira uma vez na
    // entrada e uma na saída, sem recompor o editor a cada quadro.
    val pastChromeThreshold by remember(progress) {
        derivedStateOf { editorMorph(progress.value) > 0.35f }
    }
    // Alerta ou folha abertos são modais: controles travados e o
    // conteúdo atrás fora da árvore do TalkBack (ver BoxWithConstraints).
    val modalOpen = askDiscard || askRestore || fontImportFailed ||
        fontToRemove != null || coverMenuOpen
    val controlsEnabled = !draft.saving && exitAction == null && !modalOpen &&
        !fontImporting && !localTrackPending && pastChromeThreshold
    val exiting = exitAction != null
    // No modo conta-gotas os controles recolhem com a mola do editor e o
    // cartao ganha destaque. Um progresso só move abas e pílulas do topo
    // e cresce o cartao de leve. Reduzir animação troca seco sem crescer.
    // Na saída a mesma mola continua: desligar o conta-gotas e sair
    // antes de ela assentar fazia o tween(0) saltar o cartão até ~4,5%
    // num quadro. Com a mola, o boost morre junto com o crescimento,
    // sem salto e sem perseguição — é a mesma régua do progresso.
    // Lido como State, dentro dos graphicsLayer.
    val eyedropperBoostState = animateFloatAsState(
        targetValue = if (eyedropperActive) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.92f, stiffness = 300f)
        },
        label = "eyedropperBoost",
    )
    // A geometria do cartão congelada na saída: fechar painel e teclado
    // não pode mover escala nem topo enquanto o cartão cresce. Os valores
    // vivos são espelhados aqui (SideEffect na caixa do cartão) para a
    // saída capturar os do instante do toque.
    var liveCardScale by remember(draft.browseId) { mutableStateOf<Float?>(null) }
    var liveCardTop by remember(draft.browseId) {
        mutableStateOf<androidx.compose.ui.unit.Dp?>(null)
    }
    var frozenCardScale by remember(draft.browseId) { mutableStateOf<Float?>(null) }
    var frozenCardTop by remember(draft.browseId) {
        mutableStateOf<androidx.compose.ui.unit.Dp?>(null)
    }
    val freezeCardGeometry: () -> Unit = {
        frozenCardScale = liveCardScale
        frozenCardTop = liveCardTop
    }
    val chromeEnabled = controlsEnabled && !eyedropperActive
    // O retangulo da raiz na janela. A lupa recebe o dedo em coordenadas
    // da janela e desenha em coordenadas desta raiz.
    var rootBounds by remember(draft.browseId) { mutableStateOf(Rect.Zero) }

    val overlayFocus = LocalFocusManager.current
    // O resultado do salvar do Pronto: null enquanto grava. A saída anima
    // em paralelo até o piso da entrega e espera este valor para
    // completar (true) ou voltar ao repouso (false, rascunho intacto).
    var saveResult by remember(draft.browseId) { mutableStateOf<Boolean?>(null) }
    val startExit: (EditorExit) -> Unit = { action ->
        // O latch vale também sem animação: sem ele, toque duplo em
        // Cancelar (ou Cancelar+Pronto) podia dar dois pops.
        if (exitAction == null && !draft.saving && !fontImporting &&
            !localTrackPending
        ) {
            exitAction = action
            // Congela escala/topo antes de fechar painel e teclado: os
            // dois encolhem a área de controles, e sem o congelamento o
            // cartão mudava de escala no meio da saída.
            freezeCardGeometry()
            onClosePanel()
            overlayFocus.clearFocus()
            if (draft.title.isBlank()) draft.title = draft.originalTitle
            // Cancelar desfaz a sessão já no começo: o cartão cresce com
            // o conteúdo da página, não com o rascunho descartado.
            if (action == EditorExit.CANCEL) onPrepareCancel()
            overlayScope.launch {
                if (reduceMotion) {
                    progress.snapTo(0f)
                } else {
                    // A mesma mola da entrada, ao contrário, de onde ela
                    // estiver: a rota só fecha quando ela assenta em 0,
                    // sem prazo fixo desencontrado da animação.
                    progress.animateTo(0f, editorSpring)
                    progress.snapTo(0f)
                }
                val popped = if (action == EditorExit.CANCEL) onCancel() else onDone()
                if (!popped) {
                    // A rota visível já não era este editor e o pop não
                    // aconteceu: se este Dialog ainda está composto, ele
                    // volta a ser o cartão visível e tocável, em vez de
                    // ficar invisível (progresso 0) com o latch da saída
                    // prendendo qualquer toque.
                    exitAction = null
                    frozenCardScale = null
                    frozenCardTop = null
                    progress.snapTo(1f)
                }
            }
        }
    }
    // Voltar (gesto/botão do sistema) fecha primeiro o que está aberto por
    // cima — menu, Hex, campo — e só depois cancela. A pílula Cancelar
    // cancela de verdade, mesmo com um campo aberto.
    val requestCancel: (Boolean) -> Unit = { fromBack ->
        when {
            // Voltar importando cancela a importação e fica no editor.
            fontImporting -> fontImportJob?.cancel()
            // Voltar salvando não cancela a gravação (importação e
            // commit não são atômicos), mas responde: o chip de
            // espera aparece na hora, visível e anunciado.
            draft.saving && exitAction == EditorExit.DONE ->
                savingChipForced = true
            draft.saving || exitAction != null || localTrackPending -> Unit
            // Voltar com o alerta aberto só fecha o alerta, de volta ao editor.
            askDiscard -> askDiscard = false
            askRestore -> askRestore = false
            fontImportFailed -> fontImportFailed = false
            fontToRemove != null -> fontToRemove = null
            // Voltar no modo conta-gotas sai só do modo e restaura a cor.
            fromBack && eyedropperActive -> onEyedropperCancel()
            // Voltar com o menu aberto fecha só ele, de volta ao editor.
            fromBack && coverMenuOpen -> onCoverMenuDismiss()
            // Voltar com um painel aberto fecha o painel e volta às abas,
            // sem sair do editor.
            fromBack && panel != null -> onClosePanel()
            // Edição fora do estilo (título/artista/ano/descrição...) feita
            // nesta sessão não some sem confirmar: o Cancel pergunta antes,
            // com o mesmo alerta da página. Só estilo sai direto, como antes.
            draft.nonStyleDirty -> {
                overlayFocus.clearFocus()
                askDiscard = true
            }
            else -> startExit(EditorExit.CANCEL)
        }
    }
    val requestDone: () -> Unit = {
        // Título apagado volta ao original, como ao fechar o painel:
        // normalizar antes de testar a sessão evita salvar à toa.
        if (draft.title.isBlank()) draft.title = draft.originalTitle
        if (!draft.saving && exitAction == null && !modalOpen &&
            !fontImporting && !localTrackPending && !draft.sessionDirty
        ) {
            // Pronto limpo só sai, como nas tags: presente e tocável,
            // apagado, sem gravar nada à toa.
            startExit(EditorExit.DONE)
        } else if (!draft.saving && exitAction == null && !modalOpen &&
            !fontImporting && !localTrackPending
        ) {
            exitAction = EditorExit.DONE
            savingChipForced = false
            freezeCardGeometry()
            // O painel NÃO fecha aqui: se salvar falhar, ele continua
            // composto onde estava, sem cair nas abas. A geometria
            // congelada já impede o cartão de se mover; só o teclado
            // desce.
            overlayFocus.clearFocus()
            if (draft.title.isBlank()) draft.title = draft.originalTitle
            saveResult = null
            // Salvar e sair JUNTOS, no toque: antes a saída só começava no
            // callback do salvar inteiro (importação + commit), e o Pronto
            // parecia travado. Agora o cartão cresce até o piso da entrega
            // (progresso 0,04: tela cheia, opaco, controles já fora) e só
            // completa o crossfade quando o salvar confirmar que a página
            // de baixo mostra o salvo. Se falhar, volta a 1 com o
            // rascunho intacto para tentar de novo.
            onSave { saved -> saveResult = saved }
            overlayScope.launch {
                if (!reduceMotion) {
                    // Criticamente amortecida até o piso: sem passar dele,
                    // para o crossfade não revelar a página ainda não
                    // salva por baixo do cartão.
                    launch {
                        progress.animateTo(
                            EDITOR_EXIT_FLOOR,
                            spring(dampingRatio = 1f, stiffness = 300f),
                        )
                    }
                }
                val saved = snapshotFlow { saveResult }.first { it != null } == true
                if (saved) {
                    if (reduceMotion) {
                        progress.snapTo(0f)
                    } else {
                        progress.animateTo(0f, editorSpring)
                        progress.snapTo(0f)
                    }
                    if (!onDone()) {
                        exitAction = null
                        frozenCardScale = null
                        frozenCardTop = null
                        progress.snapTo(1f)
                    }
                } else {
                    // Falhou gravando (o host já avisou): o cartão volta
                    // ao repouso e o editor continua de pé, rascunho
                    // intacto. O latch e o congelamento só soltam com o
                    // cartão de volta, para nenhum toque cair no meio.
                    if (!reduceMotion) {
                        // Criticamente amortecida, como a descida: a
                        // mola subamortecida passava de 1 e o cartão
                        // encolhia além do repouso — o salto da falha.
                        progress.animateTo(
                            1f,
                            spring(dampingRatio = 1f, stiffness = 300f),
                        )
                    }
                    savingChipForced = false
                    exitAction = null
                    frozenCardScale = null
                    frozenCardTop = null
                }
            }
        }
    }

    // O primeiro trecho do progresso é só o alfa da entrega, com o
    // cartão já casado com a geometria da página (editorMorph = 0):
    // fundo e cartão cruzam com a página de baixo no mesmo lugar, e o
    // que aparece através do fade é só o chrome dela (voltar, ...,
    // miniplayer, barra de abas). Linhas inertes e convite já voltaram
    // ao desenho da página nesse trecho, porque leem o morph, não o
    // progresso cru. O alfa é lido dentro de draw/graphicsLayer.

    // O ambiente do editor é a cor do álbum escurecida, não preto puro:
    // quem edita continua dentro do álbum, e trocar a cor na aba CORES
    // tinge a tela inteira junto com o cartão. A cor anima (não corta) e
    // respeita reduzir animação. Os controles usam o mesmo contêiner da
    // página (PageBarColors) que Cancelar/Pronto já usam — um material só.
    val pageBar = rememberPageBarColors(palette = palette, active = true)
    // Na saída o fundo congela sem tween: o Cancelar desfaz a cor no
    // começo dela, e animar o ambiente por 300 ms enquanto o cartão
    // cresce era uma segunda animação desencontrada da entrega.
    val editorBackgroundState = animateColorAsState(
        targetValue = lerp(palette.background, Color.Black, 0.55f),
        animationSpec = tween(
            durationMillis = if (reduceMotion || exiting) 0 else 300,
            easing = INFO_SWAP_EASING,
        ),
        label = "editorBackdrop",
    )
    val editorBackground by editorBackgroundState
    // Tinta dos rótulos dos seletores: eles flutuam sobre o pé do cartão,
    // então quem manda é o fundo da página, não o ambiente escurecido —
    // em álbum claro, branco sobre o cartão sumiria.
    // Limiar no cruzamento real branco/preto (~0,18), não 0,35: álbum
    // médio-claro punha tinta branca sobre fundo claro demais.
    val editorInk = if (palette.background.luminance() < 0.18f) {
        Color.White
    } else {
        palette.onBackground
    }
    // O vidro líquido dentro do Dialog amostra ESTE backdrop (ambiente
    // tingido + cartão, registrado no cartão abaixo), não o da Activity:
    // o do host refratava a página em tela cheia atrás do Dialog, o
    // fantasma desalinhado que o Haze já tinha corrigido com o
    // cardHazeState. A cor do ambiente é lida no draw, então trocar a
    // cor em CORES tinge a amostragem junto, sem recriar a camada.
    val paintEditorBackdrop: ContentDrawScope.() -> Unit =
        remember(editorBackgroundState) {
            {
                drawRect(editorBackgroundState.value)
                drawContent()
            }
        }
    val editorBackdrop = rememberLayerBackdrop(onDraw = paintEditorBackdrop)

    // Com as tags da faixa local abertas, o Dialog sai de cena: ele é
    // janela própria e ficaria por cima delas. Tudo acima desta linha
    // (rascunho, progresso, travas) continua composto e lembrado, então
    // voltar das tags é o mesmo editor, sem reentrada nem perda.
    if (!suspendForLocalTrack) {
    CompositionLocalProvider(LocalAppBackdrop provides editorBackdrop) {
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
        // Configurada UMA vez: antes isto era um SideEffect a cada quadro
        // da mola (a composição lia o progresso), reconfigurando a janela
        // inteira 60x/s. Só os glifos das barras mudam depois, e só
        // quando a luminância cruza o limiar (efeito abaixo).
        LaunchedEffect(dialogWindow) {
            dialogWindow?.let { window ->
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
                // Fundo da janela transparente: quem pinta é o backdrop
                // animado; opaco, ele matava o fade de entrada/saída.
                window.setBackgroundDrawable(
                    android.graphics.drawable.ColorDrawable(
                        android.graphics.Color.TRANSPARENT,
                    ),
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
                // Sem animação de janela da plataforma: quem anima a
                // entrada/saída é o progresso do cartão. O fade padrão
                // do Dialog cruzava a janela inteira com a página por
                // cima do morph, duplicando capa e título desalinhados.
                window.attributes = window.attributes.apply {
                    windowAnimations = 0
                }
            }
        }
        // Os glifos de cada barra leem a cor que está ATRÁS dela: em
        // cima, o ambiente escurecido; embaixo, o fim do véu dos
        // controles (a cor da página, que em álbum claro é clara mesmo
        // com o ambiente escuro — glifo branco ali sumia) ou, com
        // painel aberto e o véu apagado, o ambiente de novo.
        val lightStatusBars by remember(editorBackgroundState) {
            derivedStateOf { editorBackgroundState.value.luminance() > 0.35f }
        }
        val lightNavigationBars = if (panel == null && !eyedropperActive) {
            palette.background.luminance() > 0.35f
        } else {
            lightStatusBars
        }
        LaunchedEffect(dialogWindow, lightStatusBars, lightNavigationBars) {
            dialogWindow?.let { window ->
                androidx.core.view.WindowCompat
                    .getInsetsController(window, dialogView)
                    .apply {
                        isAppearanceLightStatusBars = lightStatusBars
                        isAppearanceLightNavigationBars = lightNavigationBars
                    }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootBounds = it.boundsInWindow() }
                // O alfa da entrega é lido no draw: fundo e cartão cruzam
                // com a página no trecho final sem recompor nada.
                .drawBehind {
                    val handoff = (progress.value / EDITOR_EXIT_FLOOR)
                        .coerceIn(0f, 1f)
                    drawRect(editorBackground.copy(alpha = handoff))
                }
                // Tocar fora dos controles fecha o painel e o teclado.
                // Dentro do painel (rótulo, respiro, entre cápsulas) não
                // fecha: o painel é um lugar, não um "fora".
                .pointerInput(panel, controlsBounds) {
                    detectTapGestures(onTap = { offset ->
                        if (panel != null && !controlsBounds.contains(offset)) {
                            onClosePanel()
                        }
                    })
                },
        ) {
            // A composição é a dos editores da Apple: o cartão grande no
            // meio, Cancelar/Pronto flutuando em cima e os controles
            // flutuando embaixo, sobre o pé do cartão. O imePadding mora só
            // nos controles; a escala do cartão lê a altura medida deles
            // (painel que abraça o conteúdo + teclado), então um movimento
            // só — o que já anima painel, teclado e resultados — move os
            // dois juntos, com o topo ancorado, sem perseguição em dois
            // tempos até virar um selo.
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .then(
                        // Modal aberto, salvando, importando ou ainda no
                        // zoom de entrada: o conteúdo atrás sai da
                        // árvore do TalkBack e a travessia fica presa
                        // no alerta/folha/chip, que são irmãos depois
                        // desta caixa. Sem isto dava para ativar
                        // Pronto/Restaurar/campos por trás da folha.
                        if (modalOpen || draft.saving || fontImporting ||
                            exitAction != null || !pastChromeThreshold
                        ) {
                            Modifier.clearAndSetSemantics { }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                val density = LocalDensity.current
                val configuration = LocalConfiguration.current
                val screenWidth = configuration.screenWidthDp.dp
                val screenHeight = configuration.screenHeightDp.dp
                val restingScale = minOf(
                    maxWidth * 0.88f / screenWidth,
                    (maxHeight - topBarHeight - 12.dp) / screenHeight,
                ).coerceAtLeast(0.3f)
                // Sem fator fixo por painel: o cartão encolhe o tanto que
                // os controles cresceram além das abas (painel abraçando o
                // conteúdo, teclado subindo, resultados aparecendo), lido
                // da altura já animada deles — medida fora do
                // windowInsetsPadding, então o IME entra na conta e o
                // excesso é o teclado real, não só o painel. Uma mola só
                // manda no movimento — a que anima
                // painel/teclado/resultados — e o
                // cartão anda nos mesmos quadros, sem salto nem perseguição
                // em dois tempos. O piso segura o cartão legível quando
                // painel e teclado juntos pedem mais do que a tela tem: aí
                // o painel flutua sobre o pé do cartão, como as abas já
                // flutuam sobre a tracklist.
                val controlsExcess = (controlsHeight - tabControlsHeight)
                    .coerceAtLeast(0.dp)
                val liveScale = (restingScale - controlsExcess / screenHeight)
                    .coerceIn(restingScale * 0.58f, restingScale)
                // Na saída vale a geometria congelada no toque: fechar
                // painel/teclado não move escala nem topo do cartão.
                val scale = frozenCardScale ?: liveScale
                val cardTopTarget = frozenCardTop ?: if (panel == null) {
                    maxOf(
                        topBarHeight + 4.dp,
                        (maxHeight - screenHeight * restingScale) / 2f,
                    )
                } else {
                    topBarHeight + 6.dp
                }
                val cardTopState = animateDpAsState(
                    targetValue = cardTopTarget,
                    animationSpec = if (reduceMotion || exiting) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.92f, stiffness = 300f)
                    },
                    label = "editorCardTop",
                )
                SideEffect {
                    liveCardScale = liveScale
                    liveCardTop = cardTopState.value
                }
                // A escala visual do cartão (interpolação exata entre a
                // página em tela cheia e o repouso), o raio concêntrico e
                // o alfa da entrega são lidos dentro do graphicsLayer do
                // cartão, abaixo — nada disso recompõe por quadro.
                // Os véus de legibilidade entram e saem com a camada de
                // controles (o mesmo trecho do progresso, lido no lambda
                // de alfa deles); o de baixo some quando um painel abre,
                // porque o painel já é uma superfície opaca — véu atrás
                // dele só escureceria o cartão à toa. Na saída, sem tween.
                val bottomVeilAlphaState = animateFloatAsState(
                    targetValue = if (panel == null) 1f else 0f,
                    animationSpec = tween(
                        durationMillis = if (reduceMotion || exiting) 0 else 200,
                        easing = INFO_SWAP_EASING,
                    ),
                    label = "editorBottomVeil",
                )
                // A mesma régua de material do app: Solid (Android 11 e
                // abaixo, ou desfoque reduzido) é degradê puro; BlurTint e
                // vidro líquido (12+) ganham o borrão progressivo atrás.
                val veilBlur = pageBar.paint != PageBarPaint.Solid
                // Tocar fora do cartao cancela o conta-gotas. A camada
                // mora abaixo do cartao e dos controles então a capa e os
                // campos recebem o toque primeiro e o resto cai aqui.
                if (eyedropperActive) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { onEyedropperCancel() })
                            },
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        // Offset em lambda: o progresso move o cartão na
                        // fase de layout, sem recompor a página espelhada.
                        .offset {
                            IntOffset(
                                x = 0,
                                y = (cardTopState.value.toPx() * editorMorph(progress.value))
                                    .roundToInt(),
                            )
                        }
                        .size(screenWidth * scale, screenHeight * scale)
                        .graphicsLayer {
                            // Geometria lê o morph (alinhado com a página
                            // no trecho da entrega); só o alfa lê o
                            // progresso cru. Escrever tudo sempre: valor
                            // não escrito guarda o quadro anterior.
                            val p = editorMorph(progress.value)
                            val visualScale = 1f + (scale - 1f) * p
                            val cardBoost = if (reduceMotion) {
                                1f
                            } else {
                                1f + 0.045f * eyedropperBoostState.value
                            }
                            val multiplier = visualScale / scale * cardBoost
                            scaleX = multiplier
                            scaleY = multiplier
                            alpha = (progress.value / EDITOR_EXIT_FLOOR)
                                .coerceIn(0f, 1f)
                            // Origem no topo: a página nasce alinhada com
                            // a tela cheia e encolhe para o cartão, sem
                            // salto vertical na entrada nem na saída.
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            // O raio concêntrico mora na própria camada:
                            // 40dp visíveis no repouso, reto na página,
                            // dividido pelo multiplicador porque o clip
                            // está dentro da camada escalada. Antes era um
                            // clip(RoundedCornerShape) novo a cada quadro.
                            shape = RoundedCornerShape(
                                (40f * p.coerceIn(0f, 1f) / multiplier).dp,
                            )
                            clip = true
                            // Sombra macia sobre o ambiente, nascendo
                            // com o cartão: sem ela (e sem o fio abaixo)
                            // a borda sumia em álbum escuro saturado.
                            shadowElevation = 20.dp.toPx() * p.coerceIn(0f, 1f)
                        }
                        // A fonte que os véus e as pílulas borram (ver
                        // cardHazeState). Só registrada quando há borrão:
                        // no Solid ninguém lê a camada gravada, e gravá-la
                        // a cada quadro era o custo que o modo existe
                        // para não pagar.
                        .then(
                            if (veilBlur) {
                                Modifier.hazeSource(cardHazeState)
                            } else {
                                Modifier
                            },
                        )
                        // A fonte do vidro líquido do editor: ambiente
                        // + cartão. Só no modo vidro — nos outros
                        // ninguém lê a camada e gravá-la era custo puro.
                        .then(
                            if (pageBar.paint == PageBarPaint.LiquidGlass) {
                                Modifier.layerBackdrop(editorBackdrop)
                            } else {
                                Modifier
                            },
                        )
                        // O fio do cartão, no raio concêntrico dele,
                        // nascendo com o progresso (na página em tela
                        // cheia não há borda nenhuma).
                        .drawWithContent {
                            drawContent()
                            val p = editorMorph(progress.value).coerceIn(0f, 1f)
                            if (p > 0f) {
                                // Inset de meio fio: o clip da camada
                                // cortaria a metade externa do traço.
                                val inset = 0.5.dp.toPx()
                                val radius = (40.dp.toPx() * p - inset)
                                    .coerceAtLeast(0f)
                                drawRoundRect(
                                    color = pageBar.edge.copy(
                                        alpha = pageBar.edge.alpha * p,
                                    ),
                                    topLeft = Offset(inset, inset),
                                    size = size.copy(
                                        width = size.width - inset * 2,
                                        height = size.height - inset * 2,
                                    ),
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(1.dp.toPx()),
                                )
                            }
                        },
                ) {
                    // A página é medida no tamanho real da tela e
                    // posicionada escalada em (0,0) dentro do cartão, com
                    // o layout reportando exatamente o tamanho do cartão:
                    // geometria fechada por construção (cartão = tela x
                    // escala, origem no canto do cartão).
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
                // Véu sob Cancelar/Pronto: a capa sangrada do cartão deixa
                // de brigar com as pílulas e com os ícones da barra de
                // status, dissolvendo na cor do ambiente.
                EditorEdgeVeil(
                    color = editorBackground,
                    hazeState = cardHazeState,
                    blur = veilBlur,
                    fromTop = true,
                    fadeFraction = 44.dp / (topBarHeight + 44.dp),
                    alpha = {
                        val chrome = ((editorMorph(progress.value) - 0.35f) / 0.65f)
                            .coerceIn(0f, 1f)
                        chrome * (1f - 0.55f * eyedropperBoostState.value)
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(topBarHeight + 44.dp),
                )
                // Véu sob os controles: círculos, hex e abas flutuam sobre
                // a tracklist do cartão; atrás deles ela dissolve na cor da
                // página (a que os rótulos já leem bem, claro ou escuro, e
                // que acompanha a troca em CORES). A faixa cobre os
                // controles e sobe 88dp dissolvendo, sem borda dura — a
                // dissolução mais alta é o que permite a cor assentar
                // quase inteira onde os controles começam (leitura da
                // fonte, hex) sem virar laje.
                // A altura é a das abas (a referência), congelada: quem o
                // véu cobre são as abas, e ler a altura viva dos controles
                // fazia a faixa crescer junto com o painel enquanto ela
                // sumia no fade de saída. Com painel aberto o véu está em
                // alfa 0 e a altura dele não importa; ao fechar, ele volta
                // já na altura das abas, sem perseguir o painel descendo.
                // A referência já inclui a faixa de navegação (a medida
                // mora fora do windowInsetsPadding), então o véu chega
                // à borda inferior da tela, atrás do traço de gestos,
                // sem somar o inset de novo: parando onde a faixa
                // começa, sobrava embaixo o ambiente escurecido e o
                // degradê parecia cortado, com o gesto sobre uma cor
                // mais escura que a página. Com painel aberto o véu
                // apaga no fade e a faixa volta ao ambiente, na mesma
                // transição — sem corte nos dois estados.
                // A aba FONTES é mais alta que a referência (144dp de
                // círculos contra 88): sem o
                // excedente, as linhas dela moravam dentro
                // da dissolução, brigando com o cartão. O excedente
                // anda na mesma mola da altura da aba.
                val veilFontsExtra by animateDpAsState(
                    targetValue = when {
                        tab != AlbumEditorTab.FONTS -> 0.dp
                        // Referência já medida na FONTES: sem excedente.
                        tabControlsHeight > 224.dp -> 0.dp
                        else -> 80.dp
                    },
                    animationSpec = if (reduceMotion || exiting) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.92f, stiffness = 300f)
                    },
                    label = "editorBottomVeilFontsExtra",
                )
                val bottomVeilControls = if (tabControlsHeight > 0.dp) {
                    tabControlsHeight + veilFontsExtra
                } else {
                    150.dp
                }
                EditorEdgeVeil(
                    color = palette.background,
                    hazeState = cardHazeState,
                    blur = veilBlur,
                    fromTop = false,
                    fadeFraction = 88.dp / (bottomVeilControls + 88.dp),
                    settledFraction = 0.92f,
                    maxAlphaSolid = 1f,
                    maxAlphaBlur = 0.80f,
                    alpha = {
                        val chrome = ((editorMorph(progress.value) - 0.35f) / 0.65f)
                            .coerceIn(0f, 1f)
                        chrome * bottomVeilAlphaState.value *
                            (1f - eyedropperBoostState.value)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(bottomVeilControls + 88.dp),
                )
                // A dica do ponto focal, uma vez só: arrastar a capa
                // para enquadrar existia sem nada contar. Chip discreto
                // sobre o pé da capa retrato na aba CAPA; some no
                // primeiro arrasto (persistido) e nunca mais volta.
                // Sem gesto próprio: o arrasto atravessa para a capa.
                AnimatedVisibility(
                    visible = !coverFrameHintSeen &&
                        pastChromeThreshold &&
                        tab == AlbumEditorTab.ARTWORK &&
                        coverPortraitShown &&
                        panel == null &&
                        !eyedropperActive &&
                        !coverMenuOpen &&
                        exitAction == null &&
                        (draft.picked != null || draft.savedCover != null ||
                            draft.originalCover != null),
                    enter = fadeIn(tween(if (reduceMotion) 0 else 220)) +
                        slideInVertically(
                            tween(
                                if (reduceMotion) 0 else 220,
                                easing = INFO_SWAP_EASING,
                            ),
                        ) { it / 2 },
                    exit = fadeOut(tween(if (reduceMotion) 0 else 180)) +
                        slideOutVertically(
                            tween(
                                if (reduceMotion) 0 else 180,
                                easing = INFO_SWAP_EASING,
                            ),
                        ) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        // Offset em lambda: ler cardTopState em
                        // composição recompunha o overlay a cada quadro
                        // da animação do cartão. 92dp acima do pé: o
                        // título sobrepõe os últimos 44dp da capa, e o
                        // chip não pode tampar o cabeçalho.
                        .offset {
                            IntOffset(
                                0,
                                (cardTopState.value +
                                    screenWidth * scale * (4f / 3f) -
                                    92.dp).roundToPx(),
                            )
                        }
                        .editorChromeLayer(progress)
                        .zIndex(1f),
                ) {
                    Box(
                        Modifier
                            .editorMaterial(
                                shape = RoundedCornerShape(999.dp),
                                solidColor = pageBar.container,
                                edgeColor = pageBar.edge,
                                edgeWidth = 1.dp,
                                hazeState = cardHazeState,
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.album_editor_drag_to_frame,
                            ),
                            color = pageBar.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Row(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        // Cancelar/Pronto sempre por cima do cartão, mesmo
                        // durante a entrada: nunca somem atrás dele.
                        .zIndex(2f)
                        .onGloballyPositioned {
                            topBarHeight = with(density) { it.size.height.toDp() }
                        }
                        .editorChromeLayer(progress)
                        .graphicsLayer {
                            val boost = eyedropperBoostState.value
                            alpha = 1f - 0.78f * boost
                            translationY = -26.dp.toPx() * boost
                        }
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    EditorTopButton(
                        text = stringResource(R.string.cancel),
                        palette = palette,
                        hazeState = cardHazeState,
                        // Cancelar regular, em tinta cheia: quem manda é o
                        // Pronto, em SemiBold, como nos alertas da Apple.
                        emphasised = true,
                        primary = false,
                        enabled = chromeEnabled,
                        dimmed = draft.saving || fontImporting ||
                            localTrackPending,
                        onClick = { requestCancel(false) },
                    )
                    EditorTopButton(
                        text = if (draft.saving) {
                            stringResource(R.string.album_editor_saving)
                        } else {
                            stringResource(R.string.album_info_done)
                        },
                        palette = palette,
                        hazeState = cardHazeState,
                        // Pronto acende com qualquer edição da sessão
                        // (não só estilo): ele salva o rascunho inteiro.
                        // Limpo, apaga mas fica presente e tocável, na
                        // mesma língua das tags — tocar só sai.
                        emphasised = true,
                        primary = true,
                        enabled = chromeEnabled,
                        dimmed = fontImporting || draft.saving ||
                            localTrackPending || !draft.sessionDirty,
                        onClick = requestDone,
                    )
                }
            // A área de controles flutua embaixo: abas ou painel de edição,
            // um movimento só entre os dois. O teclado empurra ela (o
            // windowInsetsPadding mora nela, não na tela) e a altura
            // medida fora do padding faz o cartão encolher junto, no
            // mesmo movimento.
            // O teto da lista do artista é dinâmico: 360dp fixos com o
            // teclado aberto faziam o painel inteiro (~460dp com cabeçalho
            // e respiros) cobrir o Cancelar/Pronto. O que cabe é a tela
            // menos a barra do topo, menos o que o teclado e a barra de
            // navegação ocupam embaixo, menos o resto do painel (respiros
            // de fora 12dp, padding de dentro 16dp, cabeçalho 44dp e o
            // vão de 2dp) e um respiro de 8dp sob as pílulas. O piso de
            // 120dp mantém o campo e um resultado usáveis em tela curta,
            // mesmo que aí o painel encoste no topo.
            // A mesma base da barra de navegação do app: inset com
            // piso de gesto (floatingBarInsets), para o segmentado
            // assentar onde ela assenta mesmo com a dica de gesto
            // desligada; 3 botões, mais altos, continuam mandando.
            val controlsInsets = WindowInsets.ime.union(floatingBarInsets)
            val controlsBottomInset = with(density) {
                controlsInsets.getBottom(density).toDp()
            }
            val artistPanelMaxHeight = minOf(
                360.dp,
                maxHeight - topBarHeight - controlsBottomInset - 84.dp,
            ).coerceAtLeast(120.dp)
            val panelColor = lerp(editorBackground, pageBar.container, 0.55f)
            val panelInk = if (panelColor.luminance() < 0.18f) {
                Color.White
            } else {
                palette.onBackground
            }
            CompositionLocalProvider(
                LocalEditorChrome provides EditorChrome(
                    hazeState = cardHazeState,
                    container = pageBar.container,
                    ink = pageBar.title,
                    secondaryInk = pageBar.secondary,
                    edge = pageBar.edge,
                    backdropInk = editorInk,
                    panel = panelColor,
                    panelInk = panelInk,
                    panelSecondaryInk = panelInk.copy(alpha = 0.62f),
                ),
            ) {
            AnimatedContent(
                targetState = panel,
                transitionSpec = {
                    // Na saída o painel fecha sem tween: quem anima é o
                    // cartão, e a troca painel->abas não pode persegui-lo.
                    val enterMs = if (reduceMotion || exiting) 0 else 220
                    val exitMs = if (reduceMotion || exiting) 0 else 160
                    (
                        fadeIn(tween(enterMs, easing = INFO_SWAP_EASING)) +
                            slideInVertically(tween(enterMs, easing = INFO_SWAP_EASING)) {
                                it / 8
                            }
                        ) togetherWith
                        fadeOut(tween(exitMs, easing = INFO_SWAP_EASING)) using SizeTransform(clip = true) { _, _ ->
                        if (reduceMotion || exiting) {
                            tween(0)
                        } else {
                            spring(dampingRatio = 0.92f, stiffness = 300f)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    // A medida mora FORA do windowInsetsPadding: dentro,
                    // ela via só o conteúdo (abas/painel) e o teclado
                    // subia sem encolher o cartão, que ficava atrás dele.
                    // Fora, a altura é conteúdo + IME + barra de
                    // navegação; a referência das abas inclui a barra, e
                    // o excesso sobre ela é painel + teclado de verdade.
                    .onSizeChanged { size ->
                        val height = with(density) { size.height.toDp() }
                        controlsHeight = height
                        // A referência das abas é a menor altura sem painel:
                        // fechar o painel com o teclado ainda descendo não
                        // pode inflar a referência e fazer o cartão saltar.
                        if (panel == null &&
                            (tabControlsHeight == 0.dp || height < tabControlsHeight)
                        ) {
                            tabControlsHeight = height
                        }
                    }
                    .windowInsetsPadding(controlsInsets)
                    // Os limites do "tocar fora" continuam sendo os do
                    // conteúdo visível, dentro do padding.
                    .onGloballyPositioned { controlsBounds = it.boundsInWindow() }
                    .editorChromeLayer(progress)
                    .graphicsLayer {
                        val boost = eyedropperBoostState.value
                        alpha = 1f - boost
                        translationY = 110.dp.toPx() * boost
                    },
                label = "editorControls",
            ) { currentPanel ->
            if (currentPanel == null) {
            // A base assenta onde a barra de navegação do app assenta:
            // 6dp acima do inset de gestos (o NAV_BAR_LIFT dela), não
            // flutuando 22dp acima — o cartão ganha o espaço e o
            // segmentado mora na última linha antes do traço. Com
            // navegação de 3 botões o inset é maior e ele sobe junto,
            // sem colidir com os botões do sistema.
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            ) {
                // A aba FONTES é mais alta: os arrastadores de peso e
                // tamanho moram acima dos círculos, em duas linhas
                // iguais. A altura é a mesma em qualquer fonte — no
                // peso único a barra some mas a linha fica — e anima
                // com a mesma mola do editor; o cartão acompanha pela
                // medida dos controles; reduzir animação é troca seca.
                val tabCirclesHeight by animateDpAsState(
                    targetValue = when {
                        tab != AlbumEditorTab.FONTS -> 88.dp
                        else -> 168.dp
                    },
                    animationSpec = if (reduceMotion || exiting) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.92f, stiffness = 300f)
                    },
                    label = "editorTabHeight",
                )
                // A troca de aba: um conjunto cruza com o outro no mesmo
                // lugar, sem deslize — deslizar duplicava os rótulos no
                // meio do movimento (fantasma de Texto/Artista/Ano sobre a
                // fileira anterior) e em sequência sobrava um buraco
                // vazio entre a saída e a entrada.
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        // Crossfade de verdade, como o segmentado do
                        // SwiftUI: entra e sai no mesmo tempo, sem o
                        // buraco vazio entre um e outro. Sem deslize,
                        // que duplicava os rótulos no meio do caminho.
                        val swapMs = if (reduceMotion || exiting) 0 else 160
                        fadeIn(
                            tween(swapMs, easing = INFO_SWAP_EASING),
                        ) togetherWith fadeOut(
                            tween(swapMs, easing = INFO_SWAP_EASING),
                        ) using SizeTransform(clip = true) { _, _ -> tween(0) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tabCirclesHeight),
                    label = "editorTabCircles",
                ) { currentTab ->
                    if (currentTab == AlbumEditorTab.FONTS) {
                        FontsTabControls(
                            draft = draft,
                            enabled = chromeEnabled,
                            dimmed = draft.saving,
                            ink = pageBar.title,
                            importing = fontImporting,
                            onImportingChange = { fontImporting = it },
                            onImportJob = { fontImportJob = it },
                            onImportFailed = { fontImportFailed = true },
                            onRemoveFont = { fontToRemove = it },
                        )
                        return@AnimatedContent
                    }
                    // A aba DETALHES cabe inteira sem rolagem (seis círculos
                    // menores, distribuídos); as outras rolam como antes.
                    val detailsTab = currentTab == AlbumEditorTab.DETAILS
                    // Seis células na margem da casa. Em tela estreita
                    // o círculo não encolhe abaixo do alvo de 44: a
                    // fileira rola como as outras, com fade de borda.
                    val screenWidthDp = LocalConfiguration.current.screenWidthDp
                    val detailsFits = (screenWidthDp - 40) / 6 >= 44
                    val detailsCircleSize = if (detailsFits) {
                        minOf(50.dp, (screenWidthDp.dp - 40.dp) / 6)
                    } else {
                        50.dp
                    }
                    val rowScrollState = rememberScrollState()
                    Row(
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (detailsTab && detailsFits) {
                                    Modifier.padding(horizontal = 20.dp)
                                } else {
                                    Modifier
                                        .horizontalEdgeFade(
                                            canScrollBackward =
                                                rowScrollState.canScrollBackward,
                                            canScrollForward =
                                                rowScrollState.canScrollForward,
                                        )
                                        .horizontalScroll(rowScrollState)
                                        .padding(horizontal = 20.dp)
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (detailsTab && detailsFits) {
                            Arrangement.Start
                        } else {
                            Arrangement.spacedBy(14.dp)
                        },
                    ) {
                        when (currentTab) {
                            AlbumEditorTab.ARTWORK -> {
                                EditorCircle(
                                    stringResource(R.string.album_editor_change),
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    onClick = onCoverMenu,
                                ) {
                                    Icon(
                                        SfIcons.Photo,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.album_editor_format),
                                    // 3:4 e 1:1 são dois estados válidos,
                                    // não ligado/desligado: sem marca de
                                    // seleção, quem diz o formato é o
                                    // próprio símbolo (e o TalkBack).
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    onClick = onToggleCoverFormat,
                                    accessibilityLabel = stringResource(
                                        R.string.album_editor_format,
                                    ) + if (coverPortraitShown) {
                                        ", 3:4"
                                    } else {
                                        ", 1:1"
                                    },
                                ) {
                                    // A moldura no formato que a página
                                    // mostra: retrato ou quadrada, no
                                    // mesmo símbolo SF dos vizinhos em
                                    // vez da proporção escrita.
                                    Icon(
                                        if (coverPortraitShown) {
                                            SfIcons.PortraitFrame
                                        } else {
                                            SfIcons.SquareFrame
                                        },
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                // Liga/desliga a capa animada deste álbum.
                                // Sem animada existente o botão não existe:
                                // controle que não se aplica não aparece
                                // (o jeito da Apple), em vez de um círculo
                                // morto pedindo explicação. Ligada é o
                                // círculo marcado com play; desligada, o
                                // livephoto cortado sem marca — legível
                                // também no material sólido do Android 11,
                                // onde não há desfoque para separar estados.
                                if (hasAnimatedCover) {
                                    EditorCircle(
                                        stringResource(R.string.album_editor_animated),
                                        selected = !draft.animatedCoverDisabled,
                                        enabled = chromeEnabled,
                                        dimmed = draft.saving,
                                        haptic = if (draft.animatedCoverDisabled) {
                                            Haptic.ToggleOn
                                        } else {
                                            Haptic.ToggleOff
                                        },
                                        onClick = onToggleAnimatedCover,
                                    ) {
                                        Icon(
                                            if (draft.animatedCoverDisabled) {
                                                SfIcons.MotionPhotosOff
                                            } else {
                                                SfIcons.PlayCircle
                                            },
                                            contentDescription = null,
                                            tint = pageBar.title,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                // Adicionar faixa local: o arquivo do
                                // celular entra na tracklist pelo editor
                                // de tags unificado, e salvar lá já
                                // adiciona de verdade — fora do rascunho
                                // daqui, então o Cancelar deste editor
                                // não remove a faixa. Mora aqui, e não no
                                // menu ... do álbum: um lugar só, junto
                                // do resto da personalização. O rótulo
                                // curto cabe no círculo; o TalkBack ouve
                                // a ação inteira.
                                EditorCircle(
                                    stringResource(R.string.album_editor_track),
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    onClick = onAddLocalTrack,
                                    accessibilityLabel = stringResource(
                                        R.string.add_local_track,
                                    ),
                                ) {
                                    Icon(
                                        SfIcons.AddTrack,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                // O único Restaurar do editor, com
                                // confirmação: apaga a edição salva (ou
                                // desfaz a capa escolhida nesta sessão,
                                // quando não há edição salva). Não há
                                // outro embaixo da tracklist do cartão.
                                EditorCircle(
                                    stringResource(R.string.metadata_restore),
                                    selected = null,
                                    enabled = chromeEnabled &&
                                        (draft.hasSavedEdit ||
                                            draft.sessionDirty),
                                    dimmed = draft.saving ||
                                        (!draft.hasSavedEdit &&
                                            !draft.sessionDirty),
                                    onClick = { askRestore = true },
                                ) {
                                    Icon(
                                        SfIcons.Cached,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            AlbumEditorTab.DETAILS -> {
                                EditorCircle(
                                    stringResource(R.string.metadata_title),
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    modifier = if (detailsFits) Modifier.weight(1f) else Modifier,
                                    circleSize = detailsCircleSize,
                                    labelFillsCell = true,
                                    onClick = { onPanel(EditorPanel.TITLE) },
                                ) {
                                    Icon(
                                        SfIcons.Font,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.metadata_artist),
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    modifier = if (detailsFits) Modifier.weight(1f) else Modifier,
                                    circleSize = detailsCircleSize,
                                    labelFillsCell = true,
                                    onClick = { onPanel(EditorPanel.ARTIST) },
                                ) {
                                    Icon(
                                        SfIcons.Person,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.album_info_year),
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    modifier = if (detailsFits) Modifier.weight(1f) else Modifier,
                                    circleSize = detailsCircleSize,
                                    labelFillsCell = true,
                                    onClick = { onPanel(EditorPanel.YEAR) },
                                ) {
                                    Icon(
                                        SfIcons.Calendar,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                // Explícito alterna direto no círculo, com o
                                // estado que ele já mostra: um painel de um
                                // interruptor só era um toque a mais para a
                                // ação mais simples da tela. O azul dos
                                // interruptores do app não muda; aqui nem
                                // interruptor há, é o círculo selecionado.
                                EditorCircle(
                                    stringResource(R.string.metadata_explicit),
                                    selected = draft.explicit,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    modifier = if (detailsFits) Modifier.weight(1f) else Modifier,
                                    circleSize = detailsCircleSize,
                                    labelFillsCell = true,
                                    haptic = if (draft.explicit) {
                                        Haptic.ToggleOff
                                    } else {
                                        Haptic.ToggleOn
                                    },
                                    onClick = { draft.explicit = !draft.explicit },
                                ) {
                                    Icon(
                                        SfIcons.Explicit,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                EditorCircle(
                                    stringResource(R.string.album_info_description),
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    modifier = if (detailsFits) Modifier.weight(1f) else Modifier,
                                    circleSize = detailsCircleSize,
                                    labelFillsCell = true,
                                    onClick = { onPanel(EditorPanel.DESCRIPTION) },
                                ) {
                                    Icon(
                                        SfIcons.Description,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                // O tipo pelo glifo, sem o valor espremido no
                                // círculo truncando: o valor mora na linha de
                                // metadados do cartão e no painel.
                                EditorCircle(
                                    stringResource(R.string.album_editor_type),
                                    selected = null,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    modifier = if (detailsFits) Modifier.weight(1f) else Modifier,
                                    circleSize = detailsCircleSize,
                                    labelFillsCell = true,
                                    onClick = { onPanel(EditorPanel.TYPE) },
                                ) {
                                    Icon(
                                        SfIcons.ReleaseType,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            AlbumEditorTab.COLORS -> {
                                // A ordem é a do gesto: primeiro os jeitos
                                // de escolher (automática, conta-gotas,
                                // hex), depois as cores da própria capa.
                                // Antes os presets fixos empurravam
                                // conta-gotas e hex para o fim da rolagem
                                // e não tinham nada a ver com o álbum.
                                EditorCircle(
                                    stringResource(R.string.album_editor_automatic),
                                    selected = draft.backgroundColor == null,
                                    enabled = chromeEnabled,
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
                                EditorCircle(
                                    stringResource(R.string.album_editor_eyedropper),
                                    selected = eyedropperActive,
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    onClick = { onEyedropper(!eyedropperActive) },
                                ) {
                                    Icon(
                                        SfIcons.Eyedropper,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                EditorCircle(
                                    "Hex",
                                    // Cor manual que não é sugestão marca
                                    // o Hex: antes nenhum círculo de
                                    // CORES ficava marcado nesse caso.
                                    selected = draft.backgroundColor != null &&
                                        (
                                            colorSuggestions.isEmpty() ||
                                                colorSuggestions.none {
                                                    it.seedColor ==
                                                        draft.backgroundColor
                                                }
                                            ),
                                    enabled = chromeEnabled,
                                    dimmed = draft.saving,
                                    onClick = { onPanel(EditorPanel.HEX) },
                                    accessibilityLabel = stringResource(
                                        R.string.album_editor_background_color,
                                    ),
                                ) {
                                    Icon(
                                        SfIcons.Number,
                                        contentDescription = null,
                                        tint = pageBar.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                // As sugestões chegam prontas de uma vez
                                // (do cache no primeiro quadro ou quando a
                                // leitura da capa assenta) e entram
                                // expandindo com fade: nenhum círculo
                                // troca de cor debaixo do dedo. O círculo
                                // mostra o fundo que a página ganha e o
                                // rótulo é o hex dele; o toque grava a
                                // semente, que é a identidade que volta
                                // selecionada ao reabrir o editor.
                                AnimatedVisibility(
                                    visible = colorSuggestions.isNotEmpty(),
                                    enter = if (reduceMotion) {
                                        fadeIn(tween(0))
                                    } else {
                                        expandHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = 0.92f,
                                                stiffness = 300f,
                                            ),
                                            expandFrom = Alignment.Start,
                                        ) + fadeIn(
                                            tween(200, easing = INFO_SWAP_EASING),
                                        )
                                    },
                                    exit = if (reduceMotion) {
                                        fadeOut(tween(0))
                                    } else {
                                        shrinkHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = 0.92f,
                                                stiffness = 300f,
                                            ),
                                            shrinkTowards = Alignment.Start,
                                        ) + fadeOut(
                                            tween(140, easing = INFO_SWAP_EASING),
                                        )
                                    },
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        colorSuggestions.forEach { suggestion ->
                                            val hex = "#%06X".format(
                                                suggestion.background.toArgb() and 0xFFFFFF,
                                            )
                                            EditorCircle(
                                                label = hex,
                                                // Hex sozinho não diz o que o
                                                // círculo faz no TalkBack.
                                                accessibilityLabel =
                                                    stringResource(
                                                        R.string.album_editor_background_color,
                                                    ) + ", " + hex,
                                                selected = draft.backgroundColor ==
                                                    suggestion.seedColor,
                                                enabled = chromeEnabled,
                                                dimmed = draft.saving,
                                                onClick = {
                                                    draft.backgroundColor =
                                                        suggestion.seedColor
                                                },
                                                circleColor = suggestion.background,
                                            )
                                        }
                                    }
                                }
                            }
                            // A aba FONTES desenha acima, fora da
                            // fileira: ela tem o arrastador de peso
                            // sobre os círculos.
                            AlbumEditorTab.FONTS -> Unit
                        }
                    }
                }
                EditorSegmentedTabs(
                    tab = tab,
                    enabled = chromeEnabled,
                    dimmed = draft.saving,
                    changed = { t ->
                        when (t) {
                            AlbumEditorTab.ARTWORK -> draft.artworkDirty
                            AlbumEditorTab.DETAILS -> draft.nonStyleDirty
                            AlbumEditorTab.COLORS -> draft.colorsDirty
                            AlbumEditorTab.FONTS -> draft.fontsDirty
                        }
                    },
                    onTab = onTab,
                )
            }
            } else {
                EditorFieldPanel(
                    panel = currentPanel,
                    draft = draft,
                    palette = palette,
                    enabled = chromeEnabled,
                    artistMaxHeight = artistPanelMaxHeight,
                    onClose = onClosePanel,
                )
            }
            }
            }
            }

            // A pílula discreta do modo no lugar dos controles recolhidos.
            // Reaproveita o rótulo que já existe traduzido e tocar nela
            // cancela o modo restaurando a cor.
            // A cor amostrada, anunciada ao assentar: quem usa TalkBack
            // não vê a lupa, e o hex é a única leitura do gesto.
            if (eyedropperSample?.settling == true) {
                Box(
                    Modifier
                        .size(1.dp)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = "#%06X".format(
                                eyedropperSample.color and 0xFFFFFF,
                            )
                        },
                )
            }
            AnimatedVisibility(
                visible = eyedropperActive,
                enter = fadeIn(tween(if (reduceMotion) 0 else 200)) +
                    slideInVertically(
                        tween(if (reduceMotion) 0 else 220, easing = INFO_SWAP_EASING),
                    ) { it / 2 },
                exit = fadeOut(tween(if (reduceMotion) 0 else 160)) +
                    slideOutVertically(
                        tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING),
                    ) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 26.dp)
                    .zIndex(4f),
            ) {
                val eyedropperCancelLabel = stringResource(
                    R.string.album_editor_eyedropper,
                ) + ", " + stringResource(R.string.cancel)
                Row(
                    Modifier
                        .heightIn(min = 44.dp)
                        .editorMaterial(
                            shape = RoundedCornerShape(999.dp),
                            solidColor = pageBar.container,
                            edgeColor = pageBar.edge,
                            edgeWidth = 1.dp,
                            hazeState = cardHazeState,
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = eyedropperCancelLabel
                            role = Role.Button
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onEyedropperCancel,
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        SfIcons.Eyedropper,
                        contentDescription = null,
                        tint = pageBar.title,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = stringResource(R.string.album_editor_eyedropper),
                        color = pageBar.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // A lupa flutua acima do dedo na camada do editor. Ela lê a
            // amostragem viva e some assentando ao soltar.
            if (eyedropperSample != null) {
                EyedropperLoupe(
                    sample = eyedropperSample,
                    bitmap = pickBitmap,
                    rootBounds = rootBounds,
                    modifier = Modifier.zIndex(5f),
                )
            }

            // Saindo, gravando ou importando fonte, nada responde: nem
            // abrir painel, menu da capa, duplo toque ou arrasto do
            // foco pelo cartão no meio da animação de saída, do
            // salvamento ou da importação (abrir painel desmontava a
            // aba FONTES e perdia o resultado). Sem clique semântico:
            // o bloqueador não vira nó mudo na árvore.
            if (exitAction != null || draft.saving || fontImporting ||
                !pastChromeThreshold
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(3f)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { })
                        },
                )
            }

            // Chip de espera do salvar/importar: salvar lento não é
            // mais página congelada sem sinal, e importar fonte não
            // trava o editor mudo. Atraso curto para o rápido não
            // piscar; voltar salvando força na hora.
            val busySaving = exitAction == EditorExit.DONE && draft.saving
            val busy = busySaving || fontImporting
            var busyDelayed by remember(draft.browseId) {
                mutableStateOf(false)
            }
            LaunchedEffect(busy) {
                if (busy) {
                    delay(400)
                    busyDelayed = true
                } else {
                    busyDelayed = false
                }
            }
            // Congela o último estado ocupado: na saída o conteúdo
            // recompõe com fontImporting já falso e o chip trocava
            // para "Salvando…" e saltava de altura no meio do fade.
            var chipImporting by remember(draft.browseId) {
                mutableStateOf(false)
            }
            SideEffect {
                if (busy) chipImporting = fontImporting
            }
            AnimatedVisibility(
                visible = busy && (busyDelayed || savingChipForced),
                enter = fadeIn(tween(if (reduceMotion) 0 else 200)) +
                    slideInVertically(
                        tween(
                            if (reduceMotion) 0 else 220,
                            easing = INFO_SWAP_EASING,
                        ),
                    ) { it / 2 },
                exit = fadeOut(tween(if (reduceMotion) 0 else 160)) +
                    slideOutVertically(
                        tween(
                            if (reduceMotion) 0 else 180,
                            easing = INFO_SWAP_EASING,
                        ),
                    ) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (chipImporting) 118.dp else 26.dp)
                    .zIndex(4f),
            ) {
                EditorBusyChip(
                    text = stringResource(
                        if (chipImporting) {
                            R.string.album_editor_font_importing
                        } else {
                            R.string.album_editor_saving
                        },
                    ),
                    palette = palette,
                    hazeState = cardHazeState,
                    onCancel = if (chipImporting) {
                        { fontImportJob?.cancel() }
                    } else {
                        null
                    },
                )
            }

            // O mesmo alerta de descartar da página, por cima do editor:
            // confirmar sai (com a saída animada), negar volta ao editor.
            AnimatedVisibility(
                visible = askDiscard,
                enter = fadeIn(tween(0)),
                // A folha reverte a própria mola; o fade é só o teto
                // de segurança para ela desmontar depois de deslizar.
                exit = fadeOut(
                    tween(
                        if (reduceMotion) 0 else 160,
                        delayMillis = if (reduceMotion) 0 else 260,
                    ),
                ),
            ) {
                DiscardEditsAlert(
                    visible = askDiscard,
                    palette = palette,
                    hazeState = cardHazeState,
                    onDiscard = {
                        askDiscard = false
                        startExit(EditorExit.CANCEL)
                    },
                    onKeep = { askDiscard = false },
                )
            }

            // Restaurar apaga a edição salva inteira, sem desfazer:
            // alerta próprio dizendo isso, com o botão destrutivo —
            // não o alerta de descartar a sessão, que promete menos
            // do que a ação faz.
            AnimatedVisibility(
                visible = askRestore,
                enter = fadeIn(tween(0)),
                // A folha reverte a própria mola; o fade é só o teto
                // de segurança para ela desmontar depois de deslizar.
                exit = fadeOut(
                    tween(
                        if (reduceMotion) 0 else 160,
                        delayMillis = if (reduceMotion) 0 else 260,
                    ),
                ),
            ) {
                EditorAlert(
                    visible = askRestore,
                    palette = palette,
                    hazeState = cardHazeState,
                    message = stringResource(
                        R.string.album_editor_restore_message,
                    ),
                    actionLabel = stringResource(R.string.metadata_restore),
                    destructive = true,
                    onAction = {
                        askRestore = false
                        if (draft.hasSavedEdit) {
                            onRestore()
                        } else {
                            // Sem edição salva não há o que apagar no
                            // disco: o Restaurar desfaz a sessão inteira
                            // (capa, quadro, foco, cor/fonte, texto), não
                            // só a foto/vídeo escolhidos.
                            draft.restoreSession()
                        }
                    },
                    onKeep = { askRestore = false },
                )
            }

            // Arquivo escolhido que não é fonte utilizável: erro claro,
            // nada muda no rascunho nem nas importadas.
            AnimatedVisibility(
                visible = fontImportFailed,
                enter = fadeIn(tween(0)),
                // A folha reverte a própria mola; o fade é só o teto
                // de segurança para ela desmontar depois de deslizar.
                exit = fadeOut(
                    tween(
                        if (reduceMotion) 0 else 160,
                        delayMillis = if (reduceMotion) 0 else 260,
                    ),
                ),
            ) {
                EditorAlert(
                    visible = fontImportFailed,
                    palette = palette,
                    hazeState = cardHazeState,
                    message = stringResource(R.string.album_editor_font_invalid),
                    actionLabel = stringResource(R.string.done),
                    destructive = false,
                    onAction = { fontImportFailed = false },
                    onKeep = null,
                )
            }

            // Remover fonte importada apaga o arquivo para todo álbum que
            // a usa: confirma antes, no mesmo alerta.
            AnimatedVisibility(
                visible = fontToRemove != null,
                enter = fadeIn(tween(0)),
                exit = fadeOut(
                    tween(
                        if (reduceMotion) 0 else 160,
                        delayMillis = if (reduceMotion) 0 else 260,
                    ),
                ),
            ) {
                // Na saída o estado já é nulo: guarda a última fonte
                // para a folha deslizar em vez de sumir no toque.
                var lastRemoving by remember {
                    mutableStateOf<ImportedTitleFont?>(null)
                }
                if (fontToRemove != null) lastRemoving = fontToRemove
                val removing = fontToRemove ?: lastRemoving
                if (removing != null) {
                    EditorAlert(
                        visible = fontToRemove != null,
                        palette = palette,
                        hazeState = cardHazeState,
                        message = stringResource(
                            R.string.album_editor_font_remove_message,
                            removing.familyName,
                        ),
                        actionLabel = stringResource(R.string.remove),
                        destructive = true,
                        onAction = {
                            fontToRemove = null
                            if (draft.fontFamily == removing.id) {
                                draft.fontFamily = null
                                draft.fontWeight = null
                            }
                            // O retrato da sessão esquece o id junto:
                            // sem isto o Cancelar o ressuscitava.
                            draft.forgetTitleFont(removing.id)
                            TitleFontStore.removeFont(removing.id)
                        },
                        onKeep = { fontToRemove = null },
                    )
                }
            }

            // Menu da capa DENTRO do editor: o Dialog é uma janela própria,
            // folha desenhada no host ficaria atrás dele.
            AnimatedVisibility(
                visible = coverMenuOpen,
                enter = fadeIn(tween(0)),
                // A folha reverte a própria mola; o fade é só o teto
                // de segurança para ela desmontar depois de deslizar.
                exit = fadeOut(
                    tween(
                        if (reduceMotion) 0 else 160,
                        delayMillis = if (reduceMotion) 0 else 260,
                    ),
                ),
            ) {
                CoverActionsSheet(
                    visible = coverMenuOpen,
                    palette = palette,
                    hazeState = cardHazeState,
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
        }
    }
    }
    }
}

/**
 * A lupa do conta-gotas como disco de vidro, no espírito do Liquid Glass:
 * a capa ampliada mora até a borda do círculo, sem aro chapado nem
 * pontinha. Perto do rim, camadas da mesma imagem com ampliação crescente
 * entortam o desenho como lente (refração simulada com desenho, sem blur
 * nem shader — igual no Android 11 sólido e nos modos de cima, onde só o
 * especular ganha força com o vidro líquido ligado). O fio de luz mora na
 * borda (forte em cima, sutil embaixo), a cor amostrada vira anel fino
 * por dentro do rim e o centro é um anelzinho discreto com o ponto exato.
 *
 * Um círculo flutuando a 88dp do dedo; perto do topo ele vira para baixo
 * do dedo, com histerese de 16dp para não tremer na fronteira; nas bordas
 * ele gruda com margem e o nascimento cresce a partir do lado do dedo.
 *
 * A POSIÇÃO é direta, 1:1 com o dedo via offset em lambda: a mola de
 * perseguição de antes era reiniciada a cada MOVE, e o centro vivia ~70ms
 * atrás do dedo com estilingue ao parar. Só o flip anima (o lift de -88
 * para +88dp, criticamente amortecido, sem overshoot), a entrada cresce
 * do dedo com um respiro de mola e soltar encolhe um tiquinho sumindo.
 * Reduzir animação: sem escala de entrada e flip seco.
 * Fora da capa só a imagem e o anel da cor apagam — vidro e sombra ficam.
 */
@Composable
private fun EyedropperLoupe(
    sample: EyedropperSample,
    bitmap: android.graphics.Bitmap?,
    rootBounds: Rect,
    modifier: Modifier = Modifier,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val liquidGlass = LocalLiquidGlassEnabled.current &&
        isGlassSupported() && !reduceDynamicBlur
    val density = LocalDensity.current
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    // Caixa quadrada: sem pontinha, o disco é o desenho inteiro; a folga
    // em volta guarda sombra e halo sem corte na borda do Canvas.
    val boxSize = 144.dp
    val radiusPx = with(density) { 56.dp.toPx() }
    val marginPx = with(density) { 10.dp.toPx() }
    val liftPx = with(density) { 88.dp.toPx() }
    val hysteresisPx = with(density) { 16.dp.toPx() }
    val fingerLocal = sample.fingerWindow - rootBounds.topLeft
    val topLimit = radiusPx + marginPx
    val bottomLimit = maxOf(topLimit, rootBounds.height - radiusPx - marginPx)
    val centerX = fingerLocal.x.coerceIn(
        radiusPx + marginPx,
        maxOf(radiusPx + marginPx, rootBounds.width - radiusPx - marginPx),
    )
    // O nascimento cresce a partir do dedo: quando o clamp segura o
    // centro na borda, o pivô anda para o lado do dedo.
    val pivotShiftPx = (fingerLocal.x - centerX)
        .coerceIn(-with(density) { 26.dp.toPx() }, with(density) { 26.dp.toPx() })
    // Flip com histerese: vira para baixo quando o centro acima encostaria
    // no topo, e só volta para cima 16dp depois do ponto de virada.
    // Chaveado pela geração: um gesto novo que começa com a lupa ainda
    // assentando (sample trocado sem sair da composição) nasce do dedo
    // dele, sem herdar flip/lift/escala da amostragem anterior.
    var flipped by remember(sample.generation) {
        mutableStateOf(fingerLocal.y - liftPx < topLimit)
    }
    LaunchedEffect(fingerLocal.y) {
        val flipPoint = liftPx + topLimit
        flipped = if (flipped) {
            fingerLocal.y < flipPoint + hysteresisPx
        } else {
            fingerLocal.y < flipPoint
        }
    }
    val lift = remember(sample.generation) {
        Animatable(if (flipped) liftPx else -liftPx)
    }
    LaunchedEffect(flipped) {
        val target = if (flipped) liftPx else -liftPx
        if (reduceMotion) {
            lift.snapTo(target)
        } else {
            lift.animateTo(target, spring(dampingRatio = 1f, stiffness = 900f))
        }
    }
    // Entrada: nasce crescendo do dedo, com um respiro de mola. Soltar:
    // encolhe um tiquinho enquanto some, sem duplicar.
    val appear = remember(sample.generation) {
        Animatable(if (reduceMotion) 1f else 0.68f)
    }
    LaunchedEffect(sample.generation) {
        if (!reduceMotion) {
            appear.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 640f))
        }
    }
    val settleScale by animateFloatAsState(
        targetValue = if (sample.settling && !reduceMotion) 0.92f else 1f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 180,
            easing = INFO_SWAP_EASING,
        ),
        label = "eyedropperLoupeSettleScale",
    )
    val loupeAlpha by animateFloatAsState(
        targetValue = if (sample.settling) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 180,
            easing = INFO_SWAP_EASING,
        ),
        label = "eyedropperLoupeAlpha",
    )
    val sampledColor = Color(sample.color)
    Box(
        modifier
            // Posição direta do dedo, sem Animatable perseguindo: o offset
            // em lambda lê o lift animado do flip e o resto é o dedo.
            .offset {
                val centerY = (fingerLocal.y + lift.value)
                    .coerceIn(topLimit, bottomLimit)
                IntOffset(
                    x = (centerX - boxSize.toPx() / 2f).roundToInt(),
                    y = (centerY - boxSize.toPx() / 2f).roundToInt(),
                )
            }
            .size(boxSize)
            .graphicsLayer {
                val scale = appear.value * settleScale
                scaleX = scale
                scaleY = scale
                alpha = loupeAlpha
                transformOrigin = TransformOrigin(
                    pivotFractionX = 0.5f + pivotShiftPx / boxSize.toPx(),
                    pivotFractionY = if (flipped) 0.06f else 0.94f,
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = radiusPx
            // Fora da capa só imagem e anel da cor apagam; vidro fica.
            val insideAlpha = if (sample.inside) 1f else 0.45f
            // O especular ganha força com o vidro líquido ligado; no
            // sólido do Android 11 o desenho simula o vidro sozinho.
            val specular = if (liquidGlass) 1.25f else 1f

            // Sombra de flutuação em degradê radial macio, deslocada para
            // baixo, com um halo sutil da cor amostrada em volta do disco.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sampledColor.copy(alpha = 0.20f * insideAlpha),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = r + 14.dp.toPx(),
                ),
                radius = r + 14.dp.toPx(),
                center = c,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.34f),
                        Color.Transparent,
                    ),
                    center = c + Offset(0f, 9.dp.toPx()),
                    radius = r + 15.dp.toPx(),
                ),
                radius = r + 15.dp.toPx(),
                center = c + Offset(0f, 9.dp.toPx()),
            )

            // O chão do disco é a cor amostrada: sem foto decodificada a
            // lupa mostra a cor em vez de um buraco transparente.
            drawCircle(
                sampledColor.copy(alpha = sampledColor.alpha * insideAlpha),
                r,
                c,
            )
            if (image != null && bitmap != null) {
                // A imagem mora até a borda. A base amplia um trecho de 80
                // pixels do bitmap; perto do rim, anéis da mesma imagem
                // com trecho cada vez menor (ampliação crescente) entortam
                // o desenho como lente — refração simulada com cinco
                // desenhos recortados, barato em qualquer Android. Nas
                // bordas da foto o recorte encolhe e o destino anda junto
                // para o centro continuar sobre o pixel amostrado.
                // (raio interno do anel em fração de r, trecho, alfa)
                val layers = listOf(
                    Triple(0f, 80, 1f),
                    Triple(0.80f, 70, 0.20f),
                    Triple(0.87f, 62, 0.28f),
                    Triple(0.92f, 55, 0.36f),
                    Triple(0.96f, 49, 0.44f),
                )
                for ((innerFraction, srcDiameter, layerAlpha) in layers) {
                    val pxPerBitmapPx = (2f * r) / srcDiameter
                    var srcLeft = sample.bitmapX - srcDiameter / 2
                    var srcTop = sample.bitmapY - srcDiameter / 2
                    var dstLeft = c.x - r
                    var dstTop = c.y - r
                    if (srcLeft < 0) {
                        dstLeft += -srcLeft * pxPerBitmapPx
                        srcLeft = 0
                    }
                    if (srcTop < 0) {
                        dstTop += -srcTop * pxPerBitmapPx
                        srcTop = 0
                    }
                    val srcWidth = minOf(srcDiameter, bitmap.width - srcLeft)
                    val srcHeight = minOf(srcDiameter, bitmap.height - srcTop)
                    if (srcWidth <= 0 || srcHeight <= 0) continue
                    val clip = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r))
                        if (innerFraction > 0f) {
                            val innerR = r * innerFraction
                            addOval(
                                Rect(
                                    c.x - innerR,
                                    c.y - innerR,
                                    c.x + innerR,
                                    c.y + innerR,
                                ),
                            )
                        }
                    }
                    clipPath(clip) {
                        drawImage(
                            image = image,
                            srcOffset = IntOffset(srcLeft, srcTop),
                            srcSize = IntSize(srcWidth, srcHeight),
                            dstOffset = IntOffset(
                                dstLeft.roundToInt(),
                                dstTop.roundToInt(),
                            ),
                            dstSize = IntSize(
                                (srcWidth * pxPerBitmapPx).roundToInt(),
                                (srcHeight * pxPerBitmapPx).roundToInt(),
                            ),
                            alpha = insideAlpha * layerAlpha,
                        )
                    }
                }
            }

            // A espessura do vidro: vinheta que escurece só no rim e
            // especular radial no canto superior esquerdo, sobre a imagem.
            clipPath(
                Path().apply {
                    addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r))
                },
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.62f to Color.Transparent,
                            0.88f to Color.Black.copy(alpha = 0.05f),
                            1f to Color.Black.copy(alpha = 0.22f),
                        ),
                        center = c,
                        radius = r,
                    ),
                    radius = r,
                    center = c,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f * specular),
                            Color.Transparent,
                        ),
                        center = Offset(c.x - r * 0.40f, c.y - r * 0.46f),
                        radius = r * 0.95f,
                    ),
                    radius = r * 0.95f,
                    center = Offset(c.x - r * 0.40f, c.y - r * 0.46f),
                )
                // Reflexo de baixo, bem mais fraco: a luz volta do ambiente.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.07f * specular),
                            Color.Transparent,
                        ),
                        center = Offset(c.x + r * 0.30f, c.y + r * 0.72f),
                        radius = r * 0.80f,
                    ),
                    radius = r * 0.80f,
                    center = Offset(c.x + r * 0.30f, c.y + r * 0.72f),
                )
            }

            // Anel fino da cor amostrada por dentro do rim, com fio branco
            // separando da imagem: a cor lida, sem aro chapado.
            drawCircle(
                Color.White.copy(alpha = 0.55f * insideAlpha),
                r - 4.5.dp.toPx(),
                c,
                style = Stroke(1.dp.toPx()),
            )
            drawCircle(
                sampledColor.copy(alpha = sampledColor.alpha * insideAlpha),
                r - 2.75.dp.toPx(),
                c,
                style = Stroke(2.5.dp.toPx()),
            )

            // Fio de luz da borda: arco superior forte, inferior sutil e
            // um hairline inteiro fechando o disco — luz de cima, como no
            // vidro líquido, sem anel grosso.
            drawCircle(
                Color.White.copy(alpha = 0.30f * specular),
                r - 0.75.dp.toPx(),
                c,
                style = Stroke(1.5.dp.toPx()),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.65f * specular),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(c.x - r + 1.dp.toPx(), c.y - r + 1.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(
                    (r - 1.dp.toPx()) * 2f,
                    (r - 1.dp.toPx()) * 2f,
                ),
                style = Stroke(2.dp.toPx()),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.22f * specular),
                startAngle = 35f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(c.x - r + 1.dp.toPx(), c.y - r + 1.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(
                    (r - 1.dp.toPx()) * 2f,
                    (r - 1.dp.toPx()) * 2f,
                ),
                style = Stroke(1.5.dp.toPx()),
            )

            // Centro discreto: anelzinho branco com sombra e o ponto da
            // cor exata — mira sem grosseria.
            drawCircle(
                Color.Black.copy(alpha = 0.28f),
                6.5.dp.toPx(),
                c + Offset(0f, 1.dp.toPx()),
                style = Stroke(2.dp.toPx()),
            )
            drawCircle(
                Color.White.copy(alpha = 0.95f),
                6.5.dp.toPx(),
                c,
                style = Stroke(1.4.dp.toPx()),
            )
            drawCircle(
                sampledColor.copy(alpha = sampledColor.alpha * insideAlpha),
                2.4.dp.toPx(),
                c,
            )
            drawCircle(Color.White, 2.4.dp.toPx(), c, style = Stroke(0.8.dp.toPx()))
        }
    }
}

/** O material dos controles do editor: o contêiner/tinta da página, um só. */
private data class EditorChrome(
    /** A fonte de borrão do cartão, para o material dos controles. */
    val hazeState: HazeState?,
    val container: Color,
    val ink: Color,
    val secondaryInk: Color,
    val edge: Color,
    val backdropInk: Color,
    /** O painel: um degrau acima do fundo do editor, não uma laje clara. */
    val panel: Color,
    val panelInk: Color,
    val panelSecondaryInk: Color,
)

private val LocalEditorChrome = staticCompositionLocalOf<EditorChrome> {
    // Sem default cinza: quem lê fora do provider do editor é bug, e
    // nascer cinza de tema escuro em qualquer álbum escondia isso.
    error("LocalEditorChrome fora do editor do álbum")
}

/**
 * A aba FONTES: o arrastador de peso em cima, os círculos das fontes
 * embaixo. Cada fonte é um círculo só, com o "Aa" desenhado nela mesma;
 * selecionar muda o título do cartão na hora e o arrastador deixa ele
 * mais grosso ou mais fino sem trocar de fonte. No fim da fileira ficam
 * as importadas do usuário e o círculo de importar outra (TTF/OTF/TTC).
 */
@Composable
private fun FontsTabControls(
    draft: AlbumInfoDraft,
    enabled: Boolean,
    dimmed: Boolean,
    ink: Color,
    /** Importação em voo, do overlay: ela trava o editor inteiro. */
    importing: Boolean,
    onImportingChange: (Boolean) -> Unit,
    /** Registra o job no overlay, dono do cancelar (chip/voltar). */
    onImportJob: (Job?) -> Unit,
    onImportFailed: () -> Unit,
    onRemoveFont: (ImportedTitleFont) -> Unit,
) {
    val chrome = LocalEditorChrome.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imported by TitleFontStore.imported.collectAsStateWithLifecycle()
    val fontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        onImportingChange(true)
        val job = scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    TitleFontStore.importFont(context, uri)
                }
                result.onSuccess { font ->
                    draft.fontFamily = font.id
                    draft.fontWeight = null
                }.onFailure {
                    onImportFailed()
                }
            } catch (cancelled: CancellationException) {
                // Cancelar pelo chip/voltar não é arquivo inválido:
                // nada de alerta, e a fonte não fica registrada
                // (o store checa o cancelamento antes de gravar).
                throw cancelled
            } finally {
                // Falha, sucesso ou cancelamento: o editor destrava
                // sempre, nunca fica preso esperando uma importação que
                // já acabou.
                onImportingChange(false)
                onImportJob(null)
            }
        }
        onImportJob(job)
    }
    val choices = ALBUM_TITLE_FONTS + imported.map { importedTitleFontChoice(it) }
    // Id que não existe mais (importada removida, legado) desenha como a
    // padrão: é ela que fica marcada, igual ao título do cartão.
    val effectiveId = choices.firstOrNull { it.id == draft.fontFamily }?.id
    val selected = choices.first { it.id == effectiveId }
    val shownWeight = albumTitleFontShownWeight(selected, draft.fontWeight)
    // Peso único (Anton, Pacifico, Pirata, Silkscreen, importada de um
    // corte só): não há o que arrastar, então a barra some e a leitura
    // diz isso em vez do número.
    val singleWeight = selected.weightMax <= selected.weightMin
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // A barra que está saindo continua desenhando a última fonte
    // ajustável: recompor com a de peso único jogava a alça para o
    // centro no meio do fade.
    // Holder sem delegate: lido só no peso único, escrever nele a
    // cada tick do arrasto não agenda recomposição da aba.
    val lastAdjustable = remember { mutableStateOf(selected to shownWeight) }
    SideEffect {
        if (!singleWeight &&
            (lastAdjustable.value.first.id != selected.id ||
                lastAdjustable.value.second != shownWeight)
        ) {
            lastAdjustable.value = selected to shownWeight
        }
    }
    val sliderChoice = if (singleWeight) {
        lastAdjustable.value.first
    } else {
        selected
    }
    val sliderWeight = if (singleWeight) {
        lastAdjustable.value.second
    } else {
        shownWeight
    }
    val selectedImported = imported.firstOrNull { it.id == effectiveId }
    val removeLabel = stringResource(R.string.remove) +
        (selectedImported?.let { ", ${it.familyName}" } ?: "")
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Peso e Tamanho são a mesma linha: rótulo à esquerda,
        // barra no meio, valor à direita. Nome e estética da fonte
        // saíram da leitura — o círculo marcado e o nome embaixo já
        // dizem qual é; repetir aqui só pesava a linha.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .compactRowHeight(reportedDp = 44f)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = stringResource(R.string.album_editor_font_weight),
                style = TextStyle(
                    color = chrome.backdropInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 10.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp,
                ),
                modifier = Modifier
                    .width(76.dp)
                    .then(
                        // Com barra, o TalkBack lê o slider, que já
                        // anuncia rótulo e valor; no peso único não há
                        // slider e o texto fala por si.
                        if (singleWeight) Modifier else Modifier.clearAndSetSemantics { },
                    ),
            )
            Spacer(Modifier.width(12.dp))
            // A barra some no peso único sem encolher a linha: o
            // espaço fica, a aba não muda de altura entre fontes e
            // os círculos não pulam ao trocar.
            Box(Modifier.weight(1f)) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !singleWeight,
                    enter = fadeIn(tween(if (reduceMotion) 0 else 160)),
                    exit = fadeOut(tween(if (reduceMotion) 0 else 100)),
                ) {
                    FontWeightSlider(
                        choice = sliderChoice,
                        weight = sliderWeight,
                        // Saindo, a barra não responde: toque ou
                        // TalkBack no meio do fade não grava peso
                        // numa fonte única.
                        enabled = enabled && !singleWeight,
                        dimmed = dimmed,
                        onWeight = { draft.fontWeight = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            // Largura mínima fixa: o número mudando de casas no meio
            // do arrasto encolheria o trilho sob o dedo. No peso
            // único o valor é o texto, sem número para mostrar.
            BasicText(
                text = if (singleWeight) {
                    stringResource(R.string.album_editor_font_weight_single)
                } else {
                    "$shownWeight"
                },
                style = TextStyle(
                    color = chrome.backdropInk.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 10.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp,
                ),
                modifier = Modifier
                    .widthIn(min = 42.dp)
                    .then(
                        if (singleWeight) {
                            Modifier.semantics {
                                liveRegion = LiveRegionMode.Polite
                            }
                        } else {
                            Modifier.clearAndSetSemantics { }
                        },
                    ),
            )
            // A lixeira tem largura reservada sempre: antes ela entrava
            // ao selecionar uma importada e o trilho encolhia sob o
            // dedo. Sem importada selecionada o espaço fica, vazio e
            // fora da árvore; o círculo cruza em fade quando aparece.
            Spacer(Modifier.width(2.dp))
            val trashAlpha by animateFloatAsState(
                targetValue = if (selectedImported != null) {
                    if (dimmed) INERT_ALPHA else 1f
                } else {
                    0f
                },
                animationSpec = tween(if (reduceMotion) 0 else 160),
                label = "fontTrashAlpha",
            )
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = trashAlpha }
                    .size(44.dp)
                    .then(
                        if (selectedImported != null) {
                            Modifier.semantics(mergeDescendants = true) {
                                contentDescription = removeLabel
                                role = Role.Button
                                if (!enabled) disabled()
                            }
                        } else {
                            Modifier.clearAndSetSemantics { }
                        },
                    )
                    .editorPress(
                        enabled = enabled && selectedImported != null,
                        haptic = Haptic.Tap,
                        onClick = {
                            selectedImported?.let(onRemoveFont)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .editorMaterial(
                            shape = CircleShape,
                            solidColor = chrome.container,
                            edgeColor = chrome.edge,
                            edgeWidth = 1.dp,
                            hazeState = chrome.hazeState,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        SfIcons.Trash,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        // Respiro entre as duas linhas: os pontinhos do Stepped
        // moram abaixo do trilho do Peso e quase encostavam no
        // trilho do Tamanho. O espaço é fixo (vale também no peso
        // único, com a barra escondida) e a altura da aba cresceu
        // junto, então nada pula ao trocar de fonte.
        Spacer(Modifier.height(6.dp))
        // O tamanho do título, logo abaixo do peso: controles de
        // tipografia moram juntos. Fonte de glifo pequeno no corpo
        // (a manuscrita importada) lia sumida mesmo com a escala
        // óptica da família; aqui o usuário cresce o título do álbum
        // até 160% ou encolhe até 70%, na mesma barra azul do peso.
        // Ele fica também no peso único — é justamente nessas fontes
        // que o título some.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .compactRowHeight(reportedDp = 44f)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Rótulo e leitura encolhem com a fonte do sistema grande
            // em vez de comer o trilho: quem cede é a letra, nunca o
            // arrasto. O TalkBack lê o slider, que já anuncia os dois.
            BasicText(
                text = stringResource(R.string.album_editor_font_size),
                style = TextStyle(
                    color = chrome.backdropInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 10.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp,
                ),
                modifier = Modifier
                    .width(76.dp)
                    .clearAndSetSemantics { },
            )
            Spacer(Modifier.width(12.dp))
            EditorBlueSlider(
                value = draft.fontScale,
                min = 70,
                max = 160,
                stops = null,
                defaultValue = 100,
                label = stringResource(R.string.album_editor_font_size),
                stateText = "${draft.fontScale}%",
                tickDivisor = 10,
                resetKey = "titleSize",
                enabled = enabled,
                dimmed = dimmed,
                onValue = { draft.fontScale = it },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            // Largura fixa: "99" virando "100" no meio do arrasto
            // encolheria o trilho e deslocaria o valor sob o dedo.
            // Sem o %: ele empurrava os dígitos e desalinhava a
            // leitura da do Peso logo acima; o TalkBack continua
            // anunciando a porcentagem pelo stateText do slider.
            BasicText(
                text = "${draft.fontScale}",
                style = TextStyle(
                    color = chrome.backdropInk.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 10.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp,
                ),
                modifier = Modifier
                    .width(42.dp)
                    .clearAndSetSemantics { },
            )
        }
        // A fileira abre com a selecionada à vista (ela pode estar no
        // fim, importada ou nova) e o Importar continua no fim dela.
        val selectedIndex = choices.indexOfFirst { it.id == effectiveId }
        val rowState = rememberLazyListState(
            initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0),
        )
        // Remover a importada selecionada ou Restaurar joga a seleção
        // para a Padrão com a fileira rolada no fim: traz a marcada de
        // volta à vista. Seleção por toque já está visível e não rola.
        LaunchedEffect(effectiveId) {
            val visible = rowState.layoutInfo.visibleItemsInfo
            if (visible.isNotEmpty() && visible.none { it.index == selectedIndex }) {
                if (reduceMotion) {
                    rowState.scrollToItem(
                        (selectedIndex - 1).coerceAtLeast(0),
                    )
                } else {
                    rowState.animateScrollToItem(
                        (selectedIndex - 1).coerceAtLeast(0),
                    )
                }
            }
        }
        LazyRow(
            state = rowState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .horizontalEdgeFade(
                    canScrollBackward = rowState.canScrollBackward,
                    canScrollForward = rowState.canScrollForward,
                ),
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(choices, key = { _, choice -> "font:" + (choice.id ?: "default") }) { _, choice ->
                val isSelected = choice.id == effectiveId
                // O "Aa" é a amostra da fonte: família dela, num peso
                // característico (não tudo em 800 chapado, que igualava
                // Nunito, Archivo e Mono), dimensionado e centrado pelos
                // limites visuais dos glifos dela. A selecionada
                // acompanha o arrastador ao vivo.
                val sampleWeight = if (isSelected) {
                    shownWeight
                } else {
                    choice.sampleWeight
                }
                val sample = albumTitleFont(choice.id, sampleWeight)
                EditorCircle(
                    label = if (choice.id == null) {
                        stringResource(R.string.font_default)
                    } else {
                        choice.label
                    },
                    // O rótulo curto é desenho; o TalkBack ouve o nome
                    // inteiro da família (Space Grotesk, não "Space").
                    accessibilityLabel = if (choice.id == null) {
                        stringResource(R.string.font_default)
                    } else {
                        choice.fullLabel
                    },
                    selected = isSelected,
                    dot = isSelected,
                    prominentLabel = true,
                    enabled = enabled,
                    dimmed = dimmed,
                    onClick = {
                        if (!isSelected) {
                            draft.fontFamily = choice.id
                            draft.fontWeight = null
                        }
                    },
                ) {
                    FontSampleAa(choice = choice, sample = sample, ink = ink)
                }
            }
            item(key = "import") {
                EditorCircle(
                    label = stringResource(R.string.album_editor_font_import),
                    selected = null,
                    prominentLabel = true,
                    enabled = enabled && !importing,
                    dimmed = dimmed || importing,
                    onClick = { fontPicker.launch(arrayOf("*/*")) },
                ) {
                    if (importing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ink,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            SfIcons.PlusCircle,
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * O "Aa" do círculo da fonte, adaptado a ela: tamanho e centro saem
 * dos limites visuais dos glifos, não do corpo nominal nem da caixa
 * de linha. Cada fonte declara um corpo diferente para o mesmo
 * desenho — a manuscrita importada guarda o glifo pequeno num corpo
 * de ascendente enorme, a pixel desenha largo e baixo, a larga
 * estoura de lado — então no mesmo tamanho nominal uma nascia
 * pequena e fora do centro e outra encostava na borda. Aqui o "Aa"
 * de toda fonte ocupa a mesma fração generosa do círculo (altura
 * alvo, largura com teto) e o centro dele é o centro do desenho.
 *
 * A medida é feita no peso característico da fonte, uma vez: a
 * selecionada acompanha o arrastador no peso, mas tamanho e posição
 * não pulam enquanto engrossa. Fonte que não mede cai no tamanho
 * nominal de sempre, centrado pela caixa como antes.
 */
@Composable
private fun FontSampleAa(
    choice: AlbumTitleFontChoice,
    sample: InfoTitleFont?,
    ink: Color,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    // Sem remember na referência: ela sai de cache e a identidade da
    // família é o sinal de que a fonte de verdade chegou. Medir na
    // primeira composição, com a embutida ainda não materializada,
    // guardava os limites da fonte do app para a sessão inteira e o
    // "Aa" da script nascia no tamanho de outra fonte, encostando na
    // borda. Família nova, medida nova.
    val reference = albumTitleFont(choice.id, choice.sampleWeight)
    val bounds = remember(choice.id, choice.sampleWeight, reference?.family) {
        albumTitleFontGlyphBounds(context, choice.id, choice.sampleWeight, "Aa")
    }
    val fallbackFamily = MaterialTheme.typography.bodyLarge.fontFamily
    // O tamanho que põe o desenho na área segura do círculo de 50dp:
    // altura manda, largura larga demais segura pelo teto, e os dois
    // tetos deixam o mesmo respiro em volta de qualquer fonte — a
    // larga (Unbounded, Silkscreen) não encosta mais que a estreita
    // (Anton, Pirata). A folga de tinta entra na conta porque o
    // floreio de script e a franja do antialias pintam um fio além
    // da caixa medida. O limite de cima é rede para fonte
    // patológica de glifo minúsculo no corpo não virar um "Aa"
    // maior que o círculo.
    val fontSize = remember(bounds, density) {
        if (bounds == null || bounds.width <= 0f || bounds.height <= 0f) {
            FONT_SAMPLE_FALLBACK_SP.sp
        } else {
            with(density) {
                val inkWidth = bounds.width + FONT_SAMPLE_INK_SLACK_EM
                val inkHeight = bounds.height + FONT_SAMPLE_INK_SLACK_EM
                val byHeight = FONT_SAMPLE_TARGET_HEIGHT.toPx() / inkHeight
                val byWidth = FONT_SAMPLE_MAX_WIDTH.toPx() / inkWidth
                minOf(byHeight, byWidth)
                    .coerceIn(
                        FONT_SAMPLE_MIN_SIZE.toPx(),
                        FONT_SAMPLE_MAX_SIZE.toPx(),
                    )
                    .toSp()
            }
        }
    }
    val lineHeight = (fontSize.value * 1.15f).sp
    // O deslocamento que leva o centro visual dos glifos ao centro da
    // caixa que o círculo centra: a caixa nasce da linha (avanço ×
    // altura de linha) e o desenho mora deslocado dentro dela pelo
    // bearing e pela distância da linha de base. Medido no peso de
    // referência, como o tamanho.
    val shift = remember(bounds, fontSize, reference?.family, reference?.weight, density) {
        if (bounds == null) {
            IntOffset.Zero
        } else {
            val layout = measurer.measure(
                text = "Aa",
                style = TextStyle(
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = reference?.weight ?: FontWeight.ExtraBold,
                    fontFamily = reference?.family ?: fallbackFamily,
                ),
                maxLines = 1,
                softWrap = false,
            )
            val sizePx = with(density) { fontSize.toPx() }
            val glyphCenterX = bounds.centerX * sizePx
            val glyphCenterY = layout.firstBaseline + bounds.centerY * sizePx
            // A caixa de verdade mora no círculo de 50dp: avanço
            // maior que ele (bearing enorme de manuscrita) é capado
            // na medição do layout, e o centro é o da caixa capada.
            val circlePx = with(density) { FONT_SAMPLE_CIRCLE.toPx() }
            val boxWidth = minOf(layout.size.width.toFloat(), circlePx)
            val boxHeight = minOf(layout.size.height.toFloat(), circlePx)
            // Trava final: mesmo com medida estranha (importada
            // extrema, floreio que vaza do avanço), a caixa de tinta
            // fica dentro do círculo com respiro — o centro cede
            // antes de a borda cortar o desenho.
            val insetPx = with(density) { FONT_SAMPLE_SAFE_INSET.toPx() }
            val inkWidthPx = bounds.width * sizePx
            val inkHeightPx = bounds.height * sizePx
            // Tinta maior que a área segura (importada extrema no
            // piso de corpo): o respiro encolhe até centrar, em vez
            // de fixar uma borda e empurrar a outra para fora.
            val insetXPx = minOf(insetPx, (circlePx - inkWidthPx) / 2f)
            val insetYPx = minOf(insetPx, (circlePx - inkHeightPx) / 2f)
            val originX = (circlePx - boxWidth) / 2f + bounds.left * sizePx
            val originY = (circlePx - boxHeight) / 2f +
                layout.firstBaseline + bounds.top * sizePx
            val shiftX = (boxWidth / 2f - glyphCenterX).coerceIn(
                insetXPx - originX,
                circlePx - insetXPx - inkWidthPx - originX,
            )
            val shiftY = (boxHeight / 2f - glyphCenterY).coerceIn(
                insetYPx - originY,
                circlePx - insetYPx - inkHeightPx - originY,
            )
            IntOffset(
                x = shiftX.roundToInt(),
                y = shiftY.roundToInt(),
            )
        }
    }
    Text(
        "Aa",
        color = ink,
        style = TextStyle(
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = sample?.weight ?: FontWeight.ExtraBold,
            fontFamily = sample?.family ?: fallbackFamily,
        ),
        maxLines = 1,
        softWrap = false,
        // Amostra visual: quem anuncia é o rótulo do círculo (nome
        // da fonte), não um "Aa" solto.
        modifier = Modifier
            .offset { shift }
            .clearAndSetSemantics { },
    )
}

/** O diâmetro do círculo que guarda o "Aa" (o do EditorCircle). */
private val FONT_SAMPLE_CIRCLE = 50.dp

/** A altura visual que o "Aa" ocupa no círculo. */
private val FONT_SAMPLE_TARGET_HEIGHT = 16.dp

/**
 * O teto de largura visual: 28dp num círculo de 50 deixa mais de
 * 10dp de respiro de cada lado mesmo na fonte mais larga, e a corda
 * do círculo na altura do desenho ainda sobra. Fonte larga encolhe
 * até aqui, nunca encosta.
 */
private val FONT_SAMPLE_MAX_WIDTH = 28.dp

/** O respiro mínimo entre a tinta e a borda do círculo. */
private val FONT_SAMPLE_SAFE_INSET = 9.dp

/** Folga de tinta além da caixa medida (floreio, antialias), em em. */
private const val FONT_SAMPLE_INK_SLACK_EM = 0.07f

/** Piso e teto do corpo calculado, rede para métrica patológica. */
private val FONT_SAMPLE_MIN_SIZE = 6.dp
private val FONT_SAMPLE_MAX_SIZE = 44.dp

/** O tamanho nominal quando a fonte não mede. */
private const val FONT_SAMPLE_FALLBACK_SP = 20f

/**
 * Compacta a altura reportada de uma fileira sem encolher o desenho
 * nem o alvo de toque: o conteúdo mede o tamanho de sempre (alça de
 * 44dp, lixeira de 44dp) e é colocado centrado, mas a fileira só
 * ocupa [reportedDp] no ritmo da coluna. É o que cola a
 * leitura ("Peso", nome da fonte, "%") na barra dela: antes cada
 * fileira pagava os 44dp inteiros e o texto flutuava longe do trilho.
 */
private fun Modifier.compactRowHeight(
    reportedDp: Float,
): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    // Altura fixa, não teto: selecionar uma fonte importada (lixeira
    // na fileira) não pode empurrar sliders e círculos para baixo.
    val reported = reportedDp.dp.roundToPx()
    layout(placeable.width, reported) {
        placeable.placeRelative(0, (reported - placeable.height) / 2)
    }
}

/**
 * O arrastador de peso da fonte selecionada, no desenho dos sliders do
 * iOS: trilho fino arredondado, trecho percorrido no azul do sistema
 * (#0A84FF, o mesmo da aba selecionada), restante na tinta do fundo
 * apagada e alça oval branca maior que o trilho, com sombra macia.
 * Sólido primeiro: no Android 11 é azul/branco/tinta legível em álbum
 * claro e escuro; no vidro líquido a alça vira vidro claro e o azul
 * continua azul.
 *
 * Em repouso a alça é menor, proporcional ao trilho fino; pegar faz
 * ela inflar como balão e levantar, soltar murcha de volta.
 * Arrastar segue o dedo 1:1, sem mola perseguindo. Toque em
 * qualquer ponto do trilho leva o valor para lá e a
 * alça desliza até ele; arrasto de verdade assume o dedo na hora.
 *
 * Nas bordas, continuar puxando vira gelatina iOS 26: o valor trava
 * no mínimo/máximo e o excedente do dedo estica a alça na direção do
 * puxão (ancorada no lado de dentro, afinando na altura, azul
 * acompanhando), com resistência e teto — puxar muito não deforma
 * infinito. Voltar o dedo desfaz 1:1; soltar volta com mola
 * subamortecida, balançando uma vez. "Reduzir animação" desliga a
 * deformação e o balanço: borda seca.
 *
 * Fonte variável é o slider Continuous: sem marcas, o arrasto anda
 * livre entre os limites do eixo wght e o título do cartão acompanha
 * quadro a quadro. Fonte de cortes discretos é o Stepped: pontinhos
 * abaixo do trilho marcam os pesos que existem (azuis até o valor,
 * apagados depois), o arrasto encaixa neles e cada parada vibra um
 * Tick ao passar. Fonte de peso único nem chega aqui: a aba esconde a
 * barra e a leitura diz "Peso único".
 */
@Composable
private fun FontWeightSlider(
    choice: AlbumTitleFontChoice,
    weight: Int,
    enabled: Boolean,
    dimmed: Boolean,
    onWeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    EditorBlueSlider(
        value = weight,
        min = choice.weightMin,
        max = choice.weightMax,
        stops = choice.discreteWeights,
        defaultValue = choice.defaultWeight,
        label = stringResource(R.string.album_editor_font_weight),
        stateText = "$weight",
        tickDivisor = 100,
        resetKey = choice.id,
        enabled = enabled,
        dimmed = dimmed,
        onValue = onWeight,
        modifier = modifier,
    )
}

/**
 * O arrastador azul da aba FONTES, um só para peso e tamanho: mesmo
 * trilho, mesma alça, mesma gelatina nas bordas e mesmo gesto — os
 * dois controles de tipografia moram juntos e falam a mesma língua.
 * [stops] são as paradas discretas (pesos que existem); sem elas o
 * arrasto é contínuo e o Tick sai a cada [tickDivisor] do valor.
 * [resetKey] troca a identidade do gesto quando o dono troca (fonte
 * nova), sem vazar alça crescida nem gelatina de um para o outro.
 */
@Composable
private fun EditorBlueSlider(
    value: Int,
    min: Int,
    max: Int,
    stops: List<Int>?,
    defaultValue: Int,
    label: String,
    stateText: String,
    tickDivisor: Int,
    resetKey: Any?,
    enabled: Boolean,
    dimmed: Boolean,
    onValue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalEditorChrome.current
    val haptics = rememberHaptics()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    var pressed by remember(resetKey) { mutableStateOf(false) }
    // Dedo andando de verdade (passou do limiar): aí a alça é do dedo.
    // Toque parado é salto animado até o ponto, como no iOS.
    var dragging by remember(resetKey) { mutableStateOf(false) }
    // Repouso menor e proporcional ao trilho fino: a alça de layout
    // continua 46×28 (centro, viagem e alvo de toque de 44dp não
    // mudam), mas desenhada a 0,72 ela lê ~33×20 e as duas linhas
    // param de quase se encostar. Pegar infla como balão até ~49×30
    // com mola subamortecida (leve overshoot); soltar murcha de
    // volta. "Reduzir animação" troca de tamanho seco, sem balão.
    val thumbScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 1.06f else 0.72f,
        animationSpec = when {
            reduceMotion -> snap()
            pressed -> spring(dampingRatio = 0.62f, stiffness = 420f)
            else -> spring(dampingRatio = 0.85f, stiffness = 380f)
        },
        label = "editorSliderThumb",
    )
    val thumbLift by animateDpAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 300f),
        label = "editorSliderThumbLift",
    )
    val thumbShadow by animateDpAsState(
        targetValue = if (pressed && enabled) 10.dp else 2.dp,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.92f, stiffness = 300f)
        },
        label = "editorSliderThumbShadow",
    )
    // A gelatina das bordas, em dp com sinal lógico: positivo estica
    // para o máximo, negativo para o mínimo (em RTL o desenho espelha
    // sozinho, como o resto da barra). No arrasto ela é função direta
    // do excedente do dedo; ao soltar, uma mola subamortecida traz de
    // volta balançando uma vez. Pegar a alça no meio do balanço
    // assenta rápido, sem salto.
    val currentReduceMotion by rememberUpdatedState(reduceMotion)
    val jellyScope = rememberCoroutineScope()
    var jelly by remember(resetKey) { mutableFloatStateOf(0f) }
    var jellyJob by remember(resetKey) { mutableStateOf<Job?>(null) }
    // Resíduo de um balanço retomado no meio: quando o dedo puxa além
    // da borda antes de assentar, a deformação vigente vira base que
    // decai sozinha, em vez de sumir num quadro. O desenho soma os
    // dois.
    var jellyBase by remember(resetKey) { mutableFloatStateOf(0f) }
    var jellyBaseJob by remember(resetKey) { mutableStateOf<Job?>(null) }
    fun decayJellyBase() {
        if (jellyBase == 0f || jellyBaseJob?.isActive == true) return
        if (currentReduceMotion) {
            jellyBase = 0f
            return
        }
        jellyBaseJob = jellyScope.launch {
            val job = currentCoroutineContext()[Job]
            animate(
                initialValue = jellyBase,
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 700f),
            ) { value, _ ->
                if (job?.isActive != false) jellyBase = value
            }
        }
    }
    fun settleJelly(bouncy: Boolean) {
        jellyJob?.cancel()
        decayJellyBase()
        if (jelly == 0f) return
        if (currentReduceMotion) {
            jelly = 0f
            return
        }
        jellyJob = jellyScope.launch {
            val job = currentCoroutineContext()[Job]
            animate(
                initialValue = jelly,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = if (bouncy) 0.6f else 0.92f,
                    stiffness = if (bouncy) 380f else 700f,
                ),
            ) { value, _ ->
                // Quadro já em voo quando o dedo retoma não pisa no
                // arrasto.
                if (job?.isActive != false) jelly = value
            }
        }
    }
    val fraction = if (max > min) {
        (value - min).toFloat() /
            (max - min).toFloat()
    } else {
        0.5f
    }
    // Onde a alça está desenhada. No arrasto contínuo ela cola no valor
    // (dedo 1:1); no toque e entre paradas discretas ela desliza com a
    // mola do editor em vez de teleportar.
    val shown = remember(resetKey) { Animatable(fraction) }
    LaunchedEffect(fraction, dragging, reduceMotion) {
        when {
            reduceMotion -> shown.snapTo(fraction)
            dragging && stops == null -> shown.snapTo(fraction)
            dragging -> shown.animateTo(
                fraction,
                spring(dampingRatio = 0.92f, stiffness = 700f),
            )
            else -> shown.animateTo(
                fraction,
                spring(dampingRatio = 0.92f, stiffness = 300f),
            )
        }
    }
        // O gesto e a acessibilidade leem o valor vivo, não o do quadro em
    // que foram instalados.
    val currentValue by rememberUpdatedState(value)
    val currentOnValue by rememberUpdatedState(onValue)
    fun valueAt(at: Float): Int {
        val raw = min +
            at.coerceIn(0f, 1f) * (max - min)
        return if (stops != null) {
            stops.minByOrNull { kotlin.math.abs(it - raw) }
                ?: defaultValue
        } else {
            raw.roundToInt()
        }
    }
    val capsule = RoundedCornerShape(999.dp)
    // Em RTL o mínimo mora na direita, como nos sliders do sistema.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dimAlpha by animateFloatAsState(
        targetValue = if (dimmed) INERT_ALPHA else 1f,
        animationSpec = tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING),
        label = "editorSliderDim",
    )
    val resetLabel = stringResource(R.string.reset_to_default)
    val defaultLabel = stringResource(R.string.font_default)
    BoxWithConstraints(
        modifier = modifier
            .height(44.dp)
            .graphicsLayer { alpha = dimAlpha }
            .semantics {
                contentDescription = label
                // No padrão, diz que é o padrão; fora dele, a ação
                // customizada volta para ele.
                stateDescription = if (value == defaultValue) {
                    "$stateText, $defaultLabel"
                } else {
                    stateText
                }
                if (enabled && max > min && value != defaultValue) {
                    customActions = listOf(
                        CustomAccessibilityAction(resetLabel) {
                            haptics.play(Haptic.Tick)
                            currentOnValue(defaultValue)
                            true
                        },
                    )
                }
                if (!enabled || max <= min) disabled()
                if (max > min) {
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = fraction,
                        range = 0f..1f,
                        steps = if (stops != null) {
                            (stops.size - 2).coerceAtLeast(0)
                        } else {
                            0
                        },
                    )
                }
                if (enabled && max > min) {
                    setProgress { target ->
                        val next = valueAt(target)
                        if (next != currentValue) {
                            haptics.play(Haptic.Tick)
                            currentOnValue(next)
                        }
                        true
                    }
                }
            }
            .pointerInput(resetKey, enabled, rtl) {
                if (!enabled || max <= min) {
                    return@pointerInput
                }
                // O centro da alça anda entre meia alça e largura menos
                // meia alça: nas pontas ela encosta na borda do trilho,
                // nunca vaza para fora das margens do editor.
                val inset = 23.dp.toPx()
                val slop = 4.dp.toPx()
                var lastTick = currentValue
                // Pegar a alça fora do centro não salta o valor: o
                // deslocamento da pegada acompanha o arrasto inteiro.
                // Toque fora da alça é salto para o ponto, como no iOS.
                var grabOffset = 0f
                // Duplo toque volta ao padrão (a marquinha no trilho).
                var lastTapAt = 0L
                var lastTapX = 0f
                // Este gesto chegou a puxar além da borda? Só ele
                // merece o balanço ao soltar; toque que só pegou um
                // balanço em voo assenta sem inventar outro.
                var pulledBeyond = false
                fun apply(rawX: Float) {
                    val x = if (rtl) size.width - rawX else rawX
                    val travel = (size.width - inset * 2).coerceAtLeast(1f)
                    val rawFraction = (x - grabOffset - inset) / travel
                    val next = valueAt(rawFraction)
                    // Tick ao cruzar parada (discreta) ou a grade do valor
                    // (contínua): o dedo sente a grade sem virar chocalho.
                    val tickAt = if (stops != null) next else next / tickDivisor
                    val lastAt = if (stops != null) lastTick else lastTick / tickDivisor
                    if (tickAt != lastAt) haptics.play(Haptic.Tick)
                    lastTick = next
                    if (next != currentValue) currentOnValue(next)
                    // Gelatina: o excedente além da borda vira esticão
                    // com resistência e teto de 16dp; voltar o dedo
                    // desfaz na mesma curva, 1:1, sem salto. Na ponta do
                    // trilho a pegada é rebaseada no toque (abaixo),
                    // então o excedente nasce zero e cresce com o dedo
                    // desde o primeiro movimento — toque parado na
                    // ponta não deforma. Se
                    // um balanço de soltura ainda está assentando e o
                    // dedo está dentro da faixa, ele termina sozinho.
                    val overDp = (
                        (rawFraction - rawFraction.coerceIn(0f, 1f)) *
                            travel
                        ).toDp().value
                    if (overDp != 0f) pulledBeyond = true
                    if (overDp != 0f || jellyJob?.isActive != true) {
                        val curve = if (currentReduceMotion) {
                            0f
                        } else {
                            16f * overDp /
                                (48f + kotlin.math.abs(overDp))
                        }
                        if (jellyJob?.isActive == true) {
                            // Retomou um balanço em voo puxando além da
                            // borda: o que ainda deformava vira base
                            // que decai, sem encolher num quadro.
                            jellyBaseJob?.cancel()
                            jellyBase += jelly - curve
                            jellyJob?.cancel()
                            decayJellyBase()
                        }
                        jelly = curve
                    }
                }
                try {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        pressed = true
                        dragging = false
                        pulledBeyond = false
                        // Pegou no meio do balanço: assenta rápido sob
                        // o dedo em vez de congelar deformada.
                        settleJelly(bouncy = false)
                        lastTick = currentValue
                        val downX = if (rtl) {
                            size.width - down.position.x
                        } else {
                            down.position.x
                        }
                        val travel = (size.width - inset * 2)
                            .coerceAtLeast(1f)
                        val liveFraction = if (
                            max > min
                        ) {
                            (currentValue - min).toFloat() /
                                (max - min)
                                    .toFloat()
                        } else {
                            0.5f
                        }
                        val center = inset + travel * liveFraction
                        grabOffset = if (kotlin.math.abs(downX - center) <= inset) {
                            downX - center
                        } else {
                            0f
                        }
                        // Dedo além do centro da borda (toque na ponta
                        // do trilho): rebaseia a pegada nesse centro.
                        // Sem isso o excedente da gelatina nasceria
                        // cheio no primeiro movimento e o arrasto para
                        // dentro teria zona morta. Só aí — nos outros
                        // toques o mapeamento continua absoluto, para
                        // os limiares de snap/Tick do stepped ficarem
                        // sob o dedo, não deslocados pelo resíduo do
                        // toque.
                        val tapped = valueAt(
                            (downX - grabOffset - inset) / travel,
                        )
                        if (
                            (tapped == min && downX < inset) ||
                            (
                                tapped == max &&
                                    downX > inset + travel
                                )
                        ) {
                            val tappedFraction = if (
                                tapped == min
                            ) {
                                0f
                            } else {
                                1f
                            }
                            grabOffset =
                                downX - (inset + travel * tappedFraction)
                        }
                        val now = down.uptimeMillis
                        val doubleTap = now - lastTapAt in 1..350 &&
                            kotlin.math.abs(down.position.x - lastTapX) <=
                            48.dp.toPx()
                        if (doubleTap) {
                            lastTapAt = 0L
                            if (currentValue != defaultValue) {
                                haptics.play(Haptic.Tick)
                                currentOnValue(defaultValue)
                            }
                        } else {
                            apply(down.position.x)
                        }
                        var finished = false
                        while (!finished) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull {
                                it.id == down.id
                            }
                            if (change == null) {
                                finished = true
                            } else if (change.changedToUp()) {
                                change.consume()
                                if (!doubleTap) apply(change.position.x)
                                finished = true
                            } else if (!change.pressed) {
                                finished = true
                            } else {
                                change.consume()
                                if (!dragging &&
                                    kotlin.math.abs(
                                        change.position.x - down.position.x,
                                    ) > slop
                                ) {
                                    dragging = true
                                }
                                if (!doubleTap) apply(change.position.x)
                            }
                        }
                        // Só toque (sem arrasto) arma o duplo toque.
                        if (!dragging && !doubleTap) {
                            lastTapAt = now
                            lastTapX = down.position.x
                        }
                        pressed = false
                        dragging = false
                        // Soltou depois de puxar além da borda: volta
                        // balançando uma vez.
                        settleJelly(bouncy = pulledBeyond)
                    }
                }
                } finally {
                    // Gesto cancelado no meio (troca de enabled/direção,
                    // saída da composição) não deixa a alça crescida
                    // nem deformada. Balanço já em voo continua; não
                    // relança do zero a cada restart do gesto.
                    pressed = false
                    dragging = false
                    if (jellyJob?.isActive != true) {
                        settleJelly(bouncy = true)
                    }
                }
            },
    ) {
        val travel = (maxWidth - 46.dp).coerceAtLeast(0.dp)
        // No arrasto contínuo a alça desenha o valor direto (dedo 1:1,
        // sem o quadro de atraso do Animatable); toque e paradas
        // discretas deslizam pelo shown. CenterStart e offset já
        // espelham em RTL sozinhos — só o gesto, que lê coordenada
        // física do ponteiro, inverte na mão.
        val valueFraction = if (dragging && stops == null) {
            fraction
        } else {
            shown.value
        }.coerceIn(0f, 1f)
        // O esticão da gelatina: a alça alonga na direção do puxão
        // ancorada no lado de dentro e afina na altura (volume
        // preservado); o azul acompanha até a ponta esticada. O trilho
        // restante e os pontinhos não se movem — parada é parada.
        val stretch = if (reduceMotion) 0f else jelly + jellyBase
        val stretchAbs = kotlin.math.abs(stretch)
        // O trilho fino da referência: restante na tinta do fundo
        // apagada (legível em álbum claro e escuro, nos três modos),
        // percorrido no azul do sistema até o centro da alça. A linha
        // do trilho mora um pouco acima do centro do alvo de toque
        // para os pontinhos do Stepped caberem embaixo dela.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(y = (-2).dp)
                .fillMaxWidth()
                .height(6.dp)
                .clip(capsule)
                .background(chrome.backdropInk.copy(alpha = 0.38f)),
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = minOf(stretch, 0f).dp, y = (-2).dp)
                .width(23.dp + travel * valueFraction + stretchAbs.dp)
                .height(6.dp)
                .clip(capsule)
                .background(SELECTED_TAB_BLUE),
        )
        // A marquinha do padrão: um fio atravessando o trilho onde o
        // valor de fábrica mora — duplo toque volta para ele.
        if (max > min) {
            val defaultAt = (defaultValue - min).toFloat() / (max - min)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 22.dp + travel * defaultAt, y = (-2).dp)
                    .size(width = 2.dp, height = 12.dp)
                    .background(
                        chrome.backdropInk.copy(alpha = 0.65f),
                        RoundedCornerShape(999.dp),
                    )
                    .clearAndSetSemantics { },
            )
        }
        // As paradas dos cortes discretos, abaixo do trilho como no
        // Stepped da referência: azuis até o valor, apagadas depois.
        stops?.forEach { stop ->
            val at = if (max > min) {
                (stop - min).toFloat() /
                    (max - min).toFloat()
            } else {
                0.5f
            }
            // Canvas, não clip+fundo: a 5-6dp o disco clipado
            // serrilhava no Android 11; desenhado, o antialiasing
            // deixa a bolinha lisa.
            val stopColor = if (stop <= value) {
                SELECTED_TAB_BLUE
            } else {
                chrome.backdropInk.copy(alpha = 0.45f)
            }
            Canvas(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 20.dp + travel * at, y = 16.dp)
                    .size(6.dp),
            ) {
                drawCircle(
                    color = stopColor,
                    radius = size.minDimension / 2f,
                )
            }
        }
        // A alça oval branca, com sombra macia; no vidro líquido ela
        // é o vidro claro da casa. O layout é 46×28, mas a escala a
        // desenha ~33×20 em repouso e infla como balão ao pegar.
        val glassThumb = rememberPageBarPaint() == PageBarPaint.LiquidGlass
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(
                    x = travel * valueFraction + minOf(stretch, 0f).dp,
                    y = (-2).dp,
                )
                .size(
                    width = 46.dp + stretchAbs.dp,
                    height = (
                        28f * kotlin.math.sqrt(46f / (46f + stretchAbs))
                        ).dp,
                )
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                    translationY = -thumbLift.toPx()
                }
                .shadow(thumbShadow, capsule)
                .then(
                    if (glassThumb) {
                        Modifier.editorMaterial(
                            shape = capsule,
                            solidColor = Color.White,
                            edgeColor = Color.Black.copy(alpha = 0.10f),
                            edgeWidth = 1.dp,
                            hazeState = chrome.hazeState,
                            tintColor = Color.White,
                        )
                    } else {
                        Modifier
                            .clip(capsule)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White, Color(0xFFE8E8ED)),
                                ),
                            )
                            .border(
                                1.dp,
                                Color.Black.copy(alpha = 0.10f),
                                capsule,
                            )
                    },
                ),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                // Especular no canto superior esquerdo, o brilho do
                // vidro sólido da lupa em miniatura.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.30f, size.height * 0.22f),
                        radius = size.width * 0.55f,
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.30f, size.height * 0.22f),
                )
                // Fio de luz direcional: arco superior branco, inferior
                // preto, como no aro da lupa.
                val insetPx = 0.5.dp.toPx()
                val thumbSize = androidx.compose.ui.geometry.Size(
                    size.width - insetPx * 2f,
                    size.height - insetPx * 2f,
                )
                val thumbCorner = CornerRadius(size.height / 2f)
                clipRect(bottom = size.height / 2f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(insetPx, insetPx),
                        size = thumbSize,
                        cornerRadius = thumbCorner,
                        style = Stroke(1.dp.toPx()),
                    )
                }
                clipRect(top = size.height / 2f) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.14f),
                        topLeft = Offset(insetPx, insetPx),
                        size = thumbSize,
                        cornerRadius = thumbCorner,
                        style = Stroke(1.dp.toPx()),
                    )
                }
            }
        }
    }
}

/**
 * O chip de espera do editor (salvando/importando fonte): spinner e
 * texto na mesma pílula de material do conta-gotas, anunciado como
 * região viva. Importar ganha Cancelar de verdade; salvar, não — a
 * gravação termina e o chip some com ela.
 */
@Composable
private fun EditorBusyChip(
    text: String,
    palette: ArtworkPalette,
    hazeState: HazeState,
    onCancel: (() -> Unit)?,
) {
    val pageBar = rememberPageBarColors(palette = palette, active = true)
    Row(
        Modifier
            .heightIn(min = 44.dp)
            .editorMaterial(
                shape = RoundedCornerShape(999.dp),
                solidColor = pageBar.container,
                edgeColor = pageBar.edge,
                edgeWidth = 1.dp,
                hazeState = hazeState,
            )
            // Sem fundir: o Cancelar precisa continuar focável.
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = text
            }
            .padding(start = 16.dp, end = if (onCancel != null) 6.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = pageBar.title,
            strokeWidth = 2.dp,
        )
        Text(
            text = text,
            color = pageBar.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.W600,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics { },
        )
        if (onCancel != null) {
            val cancelLabel = stringResource(R.string.cancel)
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = cancelLabel
                        role = Role.Button
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCancel,
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cancelLabel,
                    color = pageBar.title.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.W600,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * O alerta do editor (Restaurar, arquivo inválido, remover importada),
 * na folha de confirmação da família: grupo embaixo com a mensagem e a
 * ação, Cancelar em pílula separada. Sem [onKeep], a ação única é a
 * pílula isolada e o véu/arrasto fazem o papel dela.
 */
@Composable
private fun EditorAlert(
    visible: Boolean = true,
    palette: ArtworkPalette,
    hazeState: HazeState?,
    message: String,
    actionLabel: String,
    destructive: Boolean,
    onAction: () -> Unit,
    onKeep: (() -> Unit)?,
) {
    ConfirmationSheet(
        visible = visible,
        palette = palette,
        hazeState = hazeState,
        message = message,
        actions = listOf(
            ConfirmationAction(
                label = actionLabel,
                emphasised = onKeep == null,
                destructive = destructive,
                onClick = onAction,
            ),
        ),
        cancelLabel = if (onKeep != null) {
            stringResource(R.string.cancel)
        } else {
            null
        },
        onCancel = onKeep ?: onAction,
    )
}

/**
 * O pontinho do editor (aba alterada, fonte marcada): desenhado em
 * Canvas, um círculo só com antialiasing de verdade e a separação
 * como anel grosso da cor do contêiner em volta da tinta. Antes era
 * clip + fundo + fio de 1dp num disco de 9-11dp: no Android 11 o fio
 * hairline sobre o fundo escuro serrilhava e a bolinha lia sem
 * qualidade. Um tiquinho maior e sem fio, ela renderiza lisa.
 */
@Composable
private fun EditorDot(
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    /** Cor do anel de separação: a do fundo onde o ponto mora. */
    ringColor: Color? = null,
) {
    val chrome = LocalEditorChrome.current
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // Nasce crescendo com a mola da casa, em vez de aparecer seco.
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            appear.animateTo(
                1f,
                spring(dampingRatio = 0.82f, stiffness = 500f),
            )
        }
    }
    Canvas(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = appear.value
                scaleY = appear.value
            },
    ) {
        val outer = this.size.minDimension / 2f
        drawCircle(color = ringColor ?: chrome.container, radius = outer)
        drawCircle(
            color = chrome.ink,
            radius = (outer - 2.dp.toPx()).coerceAtLeast(0f),
        )
    }
}

/**
 * Fade de borda das fileiras que rolam: a ponta que ainda tem
 * conteúdo dissolve em vez de cortar o círculo no seco, e o fade
 * some ao chegar no fim da rolagem. Máscara DstIn sobre camada
 * offscreen — o conteúdo da fileira não transborda da caixa.
 */
@Composable
private fun Modifier.horizontalEdgeFade(
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
): Modifier {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // Em RTL o "para trás" mora na direita física.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val startAlpha by animateFloatAsState(
        targetValue = if (if (rtl) canScrollForward else canScrollBackward) {
            0f
        } else {
            1f
        },
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "edgeFadeStart",
    )
    val endAlpha by animateFloatAsState(
        targetValue = if (if (rtl) canScrollBackward else canScrollForward) {
            0f
        } else {
            1f
        },
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "edgeFadeEnd",
    )
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = 28.dp.toPx()
            if (startAlpha < 1f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = startAlpha),
                            Color.Black,
                        ),
                        startX = 0f,
                        endX = fade,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (endAlpha < 1f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black,
                            Color.Black.copy(alpha = endAlpha),
                        ),
                        startX = size.width - fade,
                        endX = size.width,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}

/** Um seletor circular do editor, com o rótulo embaixo e o ponto quando marcado. */
@Composable
private fun EditorCircle(
    label: String,
    // null é botão de navegação (Trocar, Restaurar, DETALHES, Hex,
    // Importar): sem estado de seleção para anunciar. true/false são
    // os toggles e seletores de verdade.
    selected: Boolean?,
    onClick: () -> Unit,
    /**
     * O que o TalkBack anuncia quando o rótulo visível não basta (o hex
     * da cor de fundo). Null anuncia o próprio [label].
     */
    accessibilityLabel: String? = null,
    circleColor: Color? = null,
    dot: Boolean = false,
    enabled: Boolean = true,
    dimmed: Boolean = false,
    circleSize: androidx.compose.ui.unit.Dp = 50.dp,
    /** A célula na fileira (peso igual na aba TÍTULO). */
    modifier: Modifier = Modifier,
    /**
     * O rótulo ocupa a célula inteira e encolhe até caber: na aba
     * TÍTULO as seis células dividem a largura da tela e nenhum idioma
     * (nem fonte do sistema maior) corta o rótulo com reticências.
     * Nas abas que rolam, a célula abraça o rótulo e ele nunca corta.
     */
    labelFillsCell: Boolean = false,
    /**
     * Rótulo protagonista (nome da fonte na aba Fontes): maior, mais
     * grosso e em tinta quase cheia — é ele que diz qual fonte é qual
     * sem precisar tocar. A selecionada ainda manda (tinta cheia e
     * SemiBold); as outras leem de verdade, sem recuar a ponto de
     * sumir sobre o véu.
     */
    prominentLabel: Boolean = false,
    haptic: Haptic = Haptic.Select,
    onPositioned: ((Rect) -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val chrome = LocalEditorChrome.current
    // Selecionado lê por preenchimento, como um botão do SwiftUI: o
    // anel branco grosso de antes lia Android. O fio continua hairline
    // nos dois estados, só um degrau mais presente no selecionado.
    val borderColor by animateColorAsState(
        targetValue = if (selected == true) {
            lerp(chrome.edge, chrome.ink, 0.35f)
        } else {
            chrome.edge
        },
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleBorder",
    )
    // O preenchimento do selecionado: no sólido quem carrega é o
    // contêiner clareado em direção à tinta; nos translúcidos, o
    // reforço por cima do frost/vidro (mesma régua das abas).
    val fillColor by animateColorAsState(
        targetValue = if (selected == true) {
            lerp(chrome.container, chrome.ink, 0.22f)
        } else {
            chrome.container
        },
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleFill",
    )
    val fillOverlay by animateFloatAsState(
        targetValue = if (selected == true) 0.22f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleFillOverlay",
    )
    // Quem não está escolhido recua um degrau (ícone e "Aa" juntos);
    // botão de navegação (selected null) fica em tinta cheia.
    val contentAlpha by animateFloatAsState(
        targetValue = if (selected == false) 0.72f else 1f,
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleContent",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected == true) {
            chrome.backdropInk
        } else if (prominentLabel) {
            // Nome da fonte não recua: 0,92 lê sobre o véu em
            // qualquer cor de página, e quem distingue a escolhida
            // é a tinta cheia com SemiBold.
            chrome.backdropInk.copy(alpha = 0.92f)
        } else {
            // 0,78: o rótulo flutua sobre o véu assentado; atenuado
            // o bastante para o selecionado mandar, sem sumir numa
            // capa/tracklist clara.
            chrome.backdropInk.copy(alpha = 0.78f)
        },
        animationSpec = tween(if (reduceMotion) 0 else 160, easing = INFO_SWAP_EASING),
        label = "editorCircleLabel",
    )
    // Capturado fora do bloco de semântica: lá dentro, o parâmetro
    // `selected` sombreia a propriedade do receptor, então a escrita
    // precisa do `this.` para cair na propriedade.
    val isSelected = selected
    // Apagar/acender cruza, não corta: o dimmed era alfa direto.
    val dimAlpha by animateFloatAsState(
        targetValue = if (dimmed) INERT_ALPHA else 1f,
        animationSpec = tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING),
        label = "editorCircleDim",
    )
    Column(
        modifier = modifier
            // Nome de fonte importada comprido não estica a célula:
            // teto de largura e quem cede é a letra (autoSize).
            .then(
                if (prominentLabel) {
                    Modifier.widthIn(max = 92.dp)
                } else {
                    Modifier
                },
            )
            // ModulateAlpha pelo mesmo motivo do conteúdo: camada
            // offscreen recortaria o "Aa" e o pontinho que mora
            // metade fora do círculo quando a fileira apaga.
            .graphicsLayer {
                alpha = dimAlpha
                compositingStrategy = CompositingStrategy.ModulateAlpha
                clip = false
            }
            // A célula inteira toca, rótulo inclusive: antes o nome
            // embaixo era área morta e o alvo era só o disco.
            .editorPress(enabled = enabled, haptic = haptic, onClick = onClick)
            // Um nó só para o TalkBack: rótulo, papel de botão e estado
            // selecionado (Animada, Explícito, cor/fonte escolhidas).
            // Sem isto a fileira era uma sequência de botões mudos, com
            // o rótulo solto embaixo como texto sem ação.
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityLabel ?: label
                if (isSelected != null) this.selected = isSelected
                role = Role.Button
                if (!enabled) disabled()
            }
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
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(circleSize)
                    .then(
                        if (circleColor != null) {
                            // Sugestão de cor: a cor é conteúdo, não
                            // material — fica sólida nos três modos.
                            Modifier
                                .clip(CircleShape)
                                .background(circleColor)
                                .border(1.dp, borderColor, CircleShape)
                        } else {
                            // Sem cor própria, o círculo é o material do
                            // editor, como Cancelar/Pronto: sólido
                            // tingido, frost ou vidro conforme o modo.
                            Modifier.editorMaterial(
                                shape = CircleShape,
                                solidColor = fillColor,
                                tintColor = chrome.container,
                                overlay = chrome.ink.copy(alpha = fillOverlay),
                                edgeColor = borderColor,
                                edgeWidth = 1.dp,
                                hazeState = chrome.hazeState,
                            )
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Sem Modifier.alpha: alfa < 1 em camada offscreen
                // recorta o conteúdo nos limites da caixa, e o "Aa"
                // da fonte desenha além da caixa de linha (floreio de
                // script, bearing negativo) — era essa tesoura que
                // cortava o exemplo das não selecionadas (0,72),
                // mesmo com a área segura de 1126b18. ModulateAlpha
                // atenua sem recortar, como no infoField do título.
                Box(
                    Modifier.graphicsLayer {
                        alpha = contentAlpha
                        compositingStrategy =
                            CompositingStrategy.ModulateAlpha
                        clip = false
                    },
                ) {
                    content()
                }
                // Sugestão de cor escolhida: check discreto no meio,
                // na tinta que contrasta com a própria cor — sem anel
                // grosso em volta do círculo.
                if (circleColor != null) {
                    val checkAlpha by animateFloatAsState(
                        targetValue = if (selected == true) 1f else 0f,
                        animationSpec = tween(
                            if (reduceMotion) 0 else 160,
                            easing = INFO_SWAP_EASING,
                        ),
                        label = "editorCircleCheck",
                    )
                    Icon(
                        SfIcons.Check,
                        contentDescription = null,
                        tint = if (circleColor.luminance() < 0.18f) {
                            Color.White
                        } else {
                            Color.Black
                        },
                        modifier = Modifier
                            .size(20.dp)
                            .alpha(checkAlpha),
                    )
                }
            }
            if (dot) {
                // Metade do pontinho mora sobre o véu: o anel do
                // contêiner separa ele dos dois fundos.
                EditorDot(
                    size = 13.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp),
                )
            }
        }
        // Rótulo protagonista é mais alto: o respiro cede 2dp para a
        // fileira caber na altura fixa da aba mesmo com fonte do
        // sistema grande, sem o nome encostar no círculo.
        Spacer(Modifier.height(if (prominentLabel) 4.dp else 6.dp))
        // Uma linha sempre, na mesma altura em toda a fileira (círculos
        // alinhados): quem cede é o tamanho da letra, até 7,5sp — é o
        // piso que faz o pior rótulo (Description, em inglês) caber na
        // célula de ~56dp de uma tela de 360dp com a fonte do sistema
        // a 1,3x, onde ele ainda lê como ~9,8dp. Cortar com
        // reticências, nunca.
        BasicText(
            text = label,
            style = TextStyle(
                color = labelColor,
                fontSize = if (prominentLabel) 12.5.sp else 11.sp,
                lineHeight = if (prominentLabel) 14.sp else 13.sp,
                fontWeight = when {
                    !prominentLabel -> FontWeight.Normal
                    selected == true -> FontWeight.SemiBold
                    else -> FontWeight.Medium
                },
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = if (prominentLabel) 10.sp else 8.5.sp,
                maxFontSize = if (prominentLabel) 12.5.sp else 11.sp,
                stepSize = 0.5.sp,
            ),
            modifier = (if (labelFillsCell) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
            })
                // O rótulo já entra no nó fundido do círculo; solto aqui
                // ele duplicaria o anúncio.
                .clearAndSetSemantics { },
        )
    }
}

/**
 * As abas do editor como um controle segmentado só, na língua do
 * SwiftUI/iOS 26: uma cápsula-container no material do editor e, dentro
 * dela, a pílula selecionada deslizando com a mola da casa entre os
 * segmentos — em vez de quatro cápsulas soltas com borda e caixa alta,
 * que liam Material. Rótulos em caixa normal (a tradução continua como
 * está; só a exibição normaliza), 13sp SemiBold, selecionado em tinta
 * cheia e os demais atenuados. Segmentos de largura igual dentro das
 * margens da casa; idioma comprido encolhe a letra até caber, nunca
 * corta. O pontinho de aba alterada mora no canto do segmento.
 *
 * O gesto é o da Apple, não só o clique: segurar e arrastar leva a
 * pílula com o dedo 1:1 como prévia — o toque de seleção marca cada
 * cruzamento, mas aba e conteúdo só mudam quando o dedo solta, de
 * uma vez, na aba onde a pílula parou. Continuar arrastando além da
 * primeira/última aba estica a barra inteira como gelatina, com
 * resistência e teto — ancorada na borda oposta ao puxão, afinando
 * ao alongar — e soltar assenta na aba com a mola subamortecida
 * balançando uma vez. Toque simples continua trocando na hora, com
 * a pílula deslizando; arrasto cancelado volta sem trocar.
 * "Reduzir animação" é borda seca: sem gelatina nem balanço.
 */
@Composable
private fun EditorSegmentedTabs(
    tab: AlbumEditorTab,
    enabled: Boolean,
    dimmed: Boolean,
    changed: (AlbumEditorTab) -> Boolean,
    onTab: (AlbumEditorTab) -> Unit,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val chrome = LocalEditorChrome.current
    val haptics = rememberHaptics()
    val tabs = AlbumEditorTab.values()
    val selectedIndex = tabs.indexOf(tab).coerceAtLeast(0)
    val currentOnTab by rememberUpdatedState(onTab)
    val currentTab by rememberUpdatedState(tab)
    val currentReduceMotion by rememberUpdatedState(reduceMotion)
    // Posição da pílula em segmentos (0 = primeira aba). Nasce na aba
    // certa: voltar de um painel não desliza desde a primeira. Fora do
    // arrasto ela persegue a aba selecionada com a mola da casa; no
    // arrasto quem manda é o dedo, 1:1, sem mola atrás.
    val pillPos = remember { Animatable(selectedIndex.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    // Aba sob a pílula durante o arrasto: só prévia (tinta do rótulo
    // e háptico). Quem troca aba e conteúdo é o soltar do dedo.
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    // Soltar de um arrasto assenta balançando uma vez; toque e troca
    // programática usam a mola da casa.
    var settleBouncy by remember { mutableStateOf(false) }
    // Gelatina das bordas em dp, com sinal lógico (positivo além da
    // última aba, negativo além da primeira; em RTL o desenho espelha
    // sozinho). No arrasto é função direta do excedente do dedo; ao
    // soltar, a mola subamortecida traz de volta balançando uma vez.
    var jelly by remember { mutableFloatStateOf(0f) }
    val jellyScope = rememberCoroutineScope()
    var jellyJob by remember { mutableStateOf<Job?>(null) }
    fun settleJelly(bouncy: Boolean) {
        jellyJob?.cancel()
        if (jelly == 0f) return
        if (currentReduceMotion) {
            jelly = 0f
            return
        }
        jellyJob = jellyScope.launch {
            val job = currentCoroutineContext()[Job]
            animate(
                initialValue = jelly,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = if (bouncy) 0.6f else 0.92f,
                    stiffness = if (bouncy) 380f else 700f,
                ),
            ) { value, _ ->
                if (job?.isActive != false) jelly = value
            }
        }
    }
    LaunchedEffect(selectedIndex, dragging, reduceMotion, settleBouncy) {
        if (dragging) return@LaunchedEffect
        if (reduceMotion) {
            pillPos.snapTo(selectedIndex.toFloat())
        } else {
            val bouncy = settleBouncy
            settleBouncy = false
            pillPos.animateTo(
                selectedIndex.toFloat(),
                if (bouncy) {
                    spring(dampingRatio = 0.72f, stiffness = 380f)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
            )
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Largura viva da barra, para a gelatina virar escala do
    // contêiner inteiro: alongar 16dp numa barra de ~330 é ~5%,
    // rótulos deformam junto sem perder leitura.
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    val stretch = if (reduceMotion) 0f else jelly
    val dimAlpha by animateFloatAsState(
        targetValue = if (dimmed) INERT_ALPHA else 1f,
        animationSpec = tween(if (reduceMotion) 0 else 180, easing = INFO_SWAP_EASING),
        label = "editorTabsDim",
    )
    // Pegar a pílula cresce com mola, não num quadro só.
    val pillGrow by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f),
        label = "editorPillGrow",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp)
            .graphicsLayer { alpha = dimAlpha },
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .onSizeChanged { barWidthPx = it.width.toFloat() }
                .graphicsLayer {
                    // A barra toda é a gelatina: estica na direção
                    // do puxão ancorada na borda oposta e afina ao
                    // alongar, volume preservado. Escrito sempre —
                    // camada não escrita guarda o valor anterior. A
                    // origem troca de lado quando o sinal cruza o
                    // zero, onde a escala é 1 e nada salta. Em RTL a
                    // última aba mora à esquerda, então o sinal
                    // lógico espelha a âncora.
                    val stretchAbs = kotlin.math.abs(stretch)
                    val scale = if (barWidthPx > 0f) {
                        1f + stretchAbs.dp.toPx() / barWidthPx
                    } else {
                        1f
                    }
                    val anchorStart = (stretch >= 0f) != rtl
                    transformOrigin = TransformOrigin(
                        if (anchorStart) 0f else 1f,
                        0.5f,
                    )
                    scaleX = scale
                    scaleY = 1f / kotlin.math.sqrt(scale)
                }
                .editorMaterial(
                    shape = RoundedCornerShape(999.dp),
                    // Opaco como os vizinhos: translúcido no sólido lia
                    // como material de outra família.
                    solidColor = chrome.container,
                    tintColor = chrome.container,
                    edgeColor = chrome.edge,
                    edgeWidth = 1.dp,
                    hazeState = chrome.hazeState,
                )
                .pointerInput(enabled, rtl, tabs.size) {
                    if (!enabled) return@pointerInput
                    val slop = 4.dp.toPx()
                    try {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                )
                                down.consume()
                                // Largura corrente: girar a tela não
                                // recria a Activity nem este gesto.
                                val segmentPx =
                                    size.width.toFloat() / tabs.size
                                pressed = true
                                // Pegou no meio do balanço: assenta
                                // rápido sob o dedo.
                                settleJelly(bouncy = false)
                                var startX = down.position.x
                                val startY = down.position.y
                                var lastY = startY
                                var startPos = pillPos.value
                                var lastIndex = startPos.roundToInt()
                                    .coerceIn(0, tabs.lastIndex)
                                var pulledBeyond = false
                                var finished = false
                                var cancelled = false
                                while (!finished) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes
                                        .firstOrNull { it.id == down.id }
                                    when {
                                        change == null -> {
                                            finished = true
                                            cancelled = true
                                        }
                                        change.changedToUp() -> {
                                            change.consume()
                                            finished = true
                                        }
                                        !change.pressed -> {
                                            finished = true
                                            cancelled = true
                                        }
                                        else -> {
                                            change.consume()
                                            lastY = change.position.y
                                            val dx = change.position.x -
                                                startX
                                            if (!dragging &&
                                                kotlin.math.abs(dx) > slop
                                            ) {
                                                dragging = true
                                                // Rebaseia na posição
                                                // viva: pegar a pílula
                                                // no meio do deslize de
                                                // um toque anterior não
                                                // pode teleportá-la de
                                                // volta ao ponto do
                                                // down.
                                                startPos = pillPos.value
                                                startX = change.position.x
                                                lastIndex = startPos
                                                    .roundToInt()
                                                    .coerceIn(
                                                        0,
                                                        tabs.lastIndex,
                                                    )
                                                previewIndex = lastIndex
                                            }
                                            if (dragging) {
                                                // Relativo à pegada: a
                                                // pílula anda o que o
                                                // dedo anda, sem saltar
                                                // para o centro dele.
                                                val dragDx =
                                                    change.position.x -
                                                        startX
                                                val rawPos = startPos +
                                                    (if (rtl) {
                                                        -dragDx
                                                    } else {
                                                        dragDx
                                                    }) / segmentPx
                                                val clamped = rawPos
                                                    .coerceIn(
                                                        0f,
                                                        tabs.lastIndex
                                                            .toFloat(),
                                                    )
                                                jellyScope.launch {
                                                    pillPos.snapTo(clamped)
                                                }
                                                val overDp = (
                                                    (rawPos - clamped) *
                                                        segmentPx
                                                    ).toDp().value
                                                if (overDp != 0f) {
                                                    pulledBeyond = true
                                                }
                                                if (overDp != 0f ||
                                                    jellyJob?.isActive !=
                                                    true
                                                ) {
                                                    jelly = if (
                                                        currentReduceMotion
                                                    ) {
                                                        0f
                                                    } else {
                                                        16f * overDp /
                                                            (48f +
                                                                kotlin.math
                                                                    .abs(
                                                                        overDp,
                                                                    ))
                                                    }
                                                }
                                                val index = clamped
                                                    .roundToInt()
                                                    .coerceIn(
                                                        0,
                                                        tabs.lastIndex,
                                                    )
                                                if (index != lastIndex) {
                                                    lastIndex = index
                                                    // Prévia tátil e
                                                    // visual, sem trocar
                                                    // aba nem conteúdo:
                                                    // quem confirma é o
                                                    // soltar do dedo.
                                                    previewIndex = index
                                                    haptics.play(
                                                        Haptic.Select,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (!dragging && !cancelled &&
                                    kotlin.math.abs(lastY - startY) <=
                                    18.dp.toPx()
                                ) {
                                    // Toque simples: troca para o
                                    // segmento sob o dedo e a pílula
                                    // desliza até lá.
                                    val x = if (rtl) {
                                        size.width - startX
                                    } else {
                                        startX
                                    }
                                    val index = (x / segmentPx).toInt()
                                        .coerceIn(0, tabs.lastIndex)
                                    if (tabs[index] != currentTab) {
                                        haptics.play(Haptic.Select)
                                        currentOnTab(tabs[index])
                                    }
                                }
                                if (dragging && !cancelled &&
                                    tabs[lastIndex] != currentTab
                                ) {
                                    // Soltou: agora sim, aba e
                                    // conteúdo mudam de uma vez para
                                    // onde a pílula parou.
                                    currentOnTab(tabs[lastIndex])
                                }
                                settleBouncy = dragging
                                previewIndex = null
                                pressed = false
                                dragging = false
                                settleJelly(bouncy = pulledBeyond)
                            }
                        }
                    } finally {
                        previewIndex = null
                        pressed = false
                        dragging = false
                        if (jellyJob?.isActive != true) {
                            settleJelly(bouncy = true)
                        }
                    }
                },
        ) {
            val segmentWidth = maxWidth / tabs.size
            // A pílula selecionada: preenchimento mais claro dentro do
            // container, sem borda própria — quem desenha o contorno é
            // o container, um objeto só. Ela não reamostra o material:
            // no sólido é o contêiner clareado; no desfoque/vidro, só
            // o reforço de tinta sobre o material do container (vidro
            // dentro de vidro ganharia rim e sombra próprios). O
            // offset já é ciente de direção: acompanha a fileira em
            // RTL sem fórmula manual. A gelatina é da barra inteira
            // (escala do contêiner, acima); a pílula deforma junto
            // com ela, sem esticar sozinha por cima.
            val pillShape = RoundedCornerShape(999.dp)
            Box(
                Modifier
                    .offset(x = segmentWidth * pillPos.value)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .padding(3.dp)
                    .graphicsLayer {
                        // Pegar a pílula cresce um degrau, como o
                        // vidro do iOS 26 sob o dedo; soltar assenta.
                        scaleX = pillGrow
                        scaleY = pillGrow
                    }
                    .then(
                        if (rememberPageBarPaint() == PageBarPaint.Solid) {
                            Modifier.editorMaterial(
                                shape = pillShape,
                                solidColor = lerp(
                                    chrome.container,
                                    chrome.ink,
                                    0.20f,
                                ),
                                edgeColor = Color.Transparent,
                                edgeWidth = 0.dp,
                                hazeState = chrome.hazeState,
                            )
                        } else {
                            Modifier
                                .clip(pillShape)
                                .background(chrome.ink.copy(alpha = 0.20f))
                        },
                    ),
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, t ->
                    EditorTabSegment(
                        label = stringResource(t.labelRes),
                        // No arrasto a tinta cheia segue a prévia da
                        // pílula; o TalkBack continua ouvindo a aba
                        // de verdade até o dedo soltar.
                        selected = index ==
                            (previewIndex ?: selectedIndex),
                        semanticsSelected = t == tab,
                        changed = changed(t),
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        onSelect = { onTab(t) },
                    )
                }
            }
        }
    }
}

/** Um segmento do controle: rótulo em caixa normal, tinta cheia ou atenuada. */
@Composable
private fun EditorTabSegment(
    label: String,
    selected: Boolean,
    semanticsSelected: Boolean,
    changed: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val chrome = LocalEditorChrome.current
    val haptics = rememberHaptics()
    val ink by animateColorAsState(
        targetValue = if (selected) chrome.ink else chrome.secondaryInk,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 160,
            easing = INFO_SWAP_EASING,
        ),
        label = "editorTabInk",
    )
    // Caixa normal na exibição: "CAPA" vira "Capa" sem tocar nas
    // traduções.
    val labelLocale = LocalConfiguration.current.locales[0]
    val shownLabel = label
        .lowercase(labelLocale)
        .replaceFirstChar { it.uppercase(labelLocale) }
    val isSelected = semanticsSelected
    val changedLabel = stringResource(R.string.album_editor_tab_changed)
    Box(
        modifier
            .fillMaxHeight()
            .semantics(mergeDescendants = true) {
                contentDescription = shownLabel
                // O pontinho de aba alterada, dito: antes era mudo.
                if (changed) stateDescription = changedLabel
                this.selected = isSelected
                role = Role.Tab
                if (!enabled) disabled()
                // O toque/arrasto é do container do segmentado; o
                // TalkBack troca de aba por esta ação.
                onClick {
                    if (enabled) {
                        haptics.play(Haptic.Select)
                        onSelect()
                        true
                    } else {
                        false
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = shownLabel,
            style = TextStyle(
                color = ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 9.5.sp,
                maxFontSize = 13.sp,
                stepSize = 0.5.sp,
            ),
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .clearAndSetSemantics { },
        )
        if (changed) {
            EditorDot(
                size = 10.dp,
                // Anel na cor do fundo onde o ponto mora: pílula
                // selecionada ou container, não um tom terceiro.
                ringColor = if (selected) {
                    lerp(chrome.container, chrome.ink, 0.20f)
                } else {
                    chrome.container
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 4.dp)
                    .clearAndSetSemantics { },
            )
        }
    }
}

/**
 * O painel de edição flutuando embaixo (o jeito Fotos/Música): o cartão
 * fica quieto em cima, atualizando ao vivo, e quem se move é este painel,
 * um degrau acima do fundo do editor. Sem um segundo "Pronto" escrito
 * competindo com o do topo: fecha pelo círculo discreto do iOS, pelo Done
 * do teclado, tocando fora ou voltando. Cabeçalho enxuto de 44dp, campos
 * de uma linha em cápsula de verdade, sem caixa dentro da caixa,
 * como as folhas da Apple.
 */
@Composable
private fun EditorFieldPanel(
    panel: EditorPanel,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    enabled: Boolean,
    /** Teto da lista do artista, calculado no overlay (tela, topo, teclado). */
    artistMaxHeight: androidx.compose.ui.unit.Dp,
    onClose: () -> Unit,
) {
    val chrome = LocalEditorChrome.current
    // Canto contínuo da família dos menus/alertas, não raio comum.
    val shape = IosMenuShape
    val label = when (panel) {
        EditorPanel.TITLE -> stringResource(R.string.metadata_title)
        EditorPanel.ARTIST -> stringResource(R.string.metadata_artists)
        EditorPanel.YEAR -> stringResource(R.string.album_info_year)
        EditorPanel.DESCRIPTION -> stringResource(R.string.album_info_description)
        // Um nome só para o tipo: o das tags. O círculo diz "Tipo"
        // porque é curto; o painel diz o nome inteiro.
        EditorPanel.TYPE -> stringResource(R.string.metadata_release_type)
        // "Cor de fundo", não "Hexadecimal do fundo": o campo embaixo já
        // mostra o #RRGGBB, o título não precisa assustar com o termo.
        EditorPanel.HEX -> stringResource(R.string.album_editor_background_color)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .padding(bottom = 6.dp)
            .editorMaterial(
                shape = shape,
                solidColor = chrome.panel,
                edgeColor = chrome.edge,
                edgeWidth = 1.dp,
                hazeState = chrome.hazeState,
                // No frost/vidro o painel assenta com o próprio tom por
                // cima, para o campo ler sobre o cartão desfocado.
                overlay = chrome.panel.copy(alpha = 0.35f),
            )
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
    ) {
        // Cabeçalho enxuto: faixa útil de 44dp, título de 16sp alinhado
        // com o campo embaixo e o fechar do iOS — círculo de 28dp no
        // véu do painel com o xmark SF, alvo de toque de 44dp. O
        // deslocamento de 8dp alinha a borda do círculo com a do campo,
        // sem o alvo empurrar o título.
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = chrome.panelInk,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            val closeLabel = stringResource(R.string.close)
            // Em RTL o fechar mora à esquerda: o deslocamento troca de
            // sinal para o círculo continuar alinhado com o campo.
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Box(
                Modifier
                    .offset(x = if (rtl) (-8).dp else 8.dp)
                    .size(44.dp)
                    .editorPress(enabled = enabled, haptic = Haptic.Tap, onClick = onClose)
                    .semantics { contentDescription = closeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        // Véu da tinta sobre o painel já assentado, o
                        // mesmo desenho do campo: material próprio aqui
                        // amostaria o cartão de novo dentro do painel e
                        // o alpha viraria outro nos modos translúcidos.
                        .clip(CircleShape)
                        .background(chrome.panelInk.copy(alpha = 0.10f))
                        .border(1.dp, chrome.edge, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        SfIcons.Close,
                        contentDescription = null,
                        tint = chrome.panelInk.copy(alpha = 0.72f),
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        // O painel abraça o conteúdo: nada de altura reservada com vão
        // vazio embaixo do campo. Quem anima a troca de altura é o
        // SizeTransform dos controles (a mola do editor), e o cartão
        // acompanha a altura medida dos controles no mesmo movimento —
        // resultado de busca crescendo o painel encolhe o cartão junto,
        // uma vez, sem perseguição em dois tempos.
        when (panel) {
            EditorPanel.TITLE -> PanelTitleField(draft, palette, enabled, onClose)
            EditorPanel.ARTIST -> Box(
                Modifier
                    // Teto dinâmico (ver o cálculo no overlay): abaixo dele
                    // o painel tem a altura do conteúdo; acima ele rola por
                    // dentro em vez de cobrir o Cancelar/Pronto, mesmo com
                    // o teclado aberto.
                    .heightIn(max = artistMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
              InfoFieldTheme(chrome.panelInk) {
                ArtistChipsField(
                    artists = draft.artists,
                    onChange = { next ->
                        if (next.isNotEmpty()) draft.artists = next
                    },
                    colors = ArtistFieldColors(
                        ink = chrome.panelInk,
                        secondary = chrome.panelSecondaryInk,
                        chip = chrome.panelInk.copy(alpha = 0.08f),
                        accent = chrome.panelInk,
                        chipEdge = chrome.edge,
                        chipEdgeWidth = 1.dp,
                    ),
                    pinnedCount = 0,
                    minArtists = 1,
                    maxResults = 2,
                    enabled = enabled,
                    // A busca na mesma cápsula dos outros campos do
                    // painel, com lupa, e os resultados em linhas
                    // direto no painel.
                    searchFieldPadH = EDITOR_CAPSULE_PAD_H,
                    searchFieldPadV = 10.dp,
                    groupedResults = true,
                )
              }
            }
            EditorPanel.YEAR -> PanelYearField(draft, palette, enabled, onClose)
            EditorPanel.DESCRIPTION -> PanelDescriptionField(draft, palette, enabled)
            // Sem caixa dentro da caixa: o painel é a superfície e as
            // opções são linhas direto nele, divisórias recuadas. A
            // selecionada lê só pelo check e pela tinta cheia — sem
            // retângulo arredondado atrás, que brigava com a divisória
            // logo abaixo (o jeito da lista do iOS).
            EditorPanel.TYPE -> Column {
                ReleaseTypes.all.forEachIndexed { index, option ->
                    val selected = option == draft.type
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 12.dp),
                            thickness = 0.5.dp,
                            color = chrome.panelInk.copy(alpha = 0.14f),
                        )
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .editorPress(
                                enabled = enabled,
                                haptic = Haptic.Select,
                                onClick = {
                                    draft.type = option
                                    onClose()
                                },
                            )
                            .heightIn(min = EDITOR_CAPSULE_HEIGHT)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .semantics { this.selected = selected },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = releaseTypeLabel(option) ?: option,
                            color = chrome.panelInk,
                            fontSize = 15.sp,
                            fontWeight = if (selected) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Medium
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Icon(
                                SfIcons.Check,
                                contentDescription = null,
                                tint = chrome.panelInk,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            EditorPanel.HEX -> PanelHexField(draft, palette, enabled, onClose)
        }
    }
}

/**
 * A superfície do campo dentro do painel. Uma linha é cápsula de verdade
 * (raio = metade da altura, a altura mínima dos campos dos editores e
 * respiro lateral para o texto não colar na curva); a descrição,
 * multilinha, fica num raio discreto. Nos três
 * modos é o véu da tinta sobre o painel já assentado no material do
 * editor, com o fio comum.
 */
@Composable
private fun Modifier.panelFieldSurface(multiline: Boolean = false): Modifier {
    val chrome = LocalEditorChrome.current
    val shape = if (multiline) RoundedCornerShape(20.dp) else CircleShape
    return this
        .then(
            if (multiline) {
                Modifier
            } else {
                Modifier.heightIn(min = EDITOR_CAPSULE_HEIGHT)
            },
        )
        .clip(shape)
        .background(chrome.panelInk.copy(alpha = 0.07f))
        .border(1.dp, chrome.edge, shape)
        .padding(
            horizontal = if (multiline) 16.dp else EDITOR_CAPSULE_PAD_H,
            // Uma linha não leva respiro vertical no modificador: quem
            // centra o texto é a caixa de decoração, na altura inteira
            // da cápsula. Com padding aqui o texto colava no topo e
            // sobrava espaço embaixo (o Ano descentralizado).
            vertical = if (multiline) 12.dp else 0.dp,
        )
}

/**
 * O gesto dos seletores gráficos de cor. O dedo descendo já move a alça
 * sem esperar limiar de arrasto e o movimento segue livre em duas
 * dimensões. Soltar e cancelar avisam para a alça assentar.
 */
@Composable
private fun Modifier.colorPickerDrag(
    enabled: Boolean,
    onPosition: (Offset, IntSize) -> Unit,
    onActiveChange: (Boolean) -> Unit,
): Modifier {
    val haptics = rememberHaptics()
    return this.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                haptics.play(Haptic.Tick)
                onActiveChange(true)
                onPosition(down.position, size)
                var finished = false
                while (!finished) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        finished = true
                    } else if (change.changedToUp()) {
                        change.consume()
                        onPosition(change.position, size)
                        finished = true
                    } else if (!change.pressed) {
                        finished = true
                    } else {
                        change.consume()
                        onPosition(change.position, size)
                    }
                }
                onActiveChange(false)
            }
        }
    }
}

/**
 * A alça circular dos seletores de cor: a mesma linguagem de vidro da
 * alça do arrastador de peso — borda branca, especular no canto
 * superior esquerdo, fio de luz direcional e crescimento com a mola do
 * editor (0,92/300) ao pegar. A faixa de matiz já é a cápsula grossa
 * de 30dp do iOS 26; com a alça igual, nenhuma barra do editor destoa.
 */
@Composable
private fun ColorPickerHandle(
    color: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val scale by animateFloatAsState(
        targetValue = if (active && !reduceMotion) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 300f),
        label = "colorPickerHandle",
    )
    val shadow by animateDpAsState(
        targetValue = if (active && !reduceMotion) 9.dp else 5.dp,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 300f),
        label = "colorPickerHandleShadow",
    )
    Box(
        modifier
            .size(28.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(shadow, CircleShape)
            .clip(CircleShape)
            .background(color)
            .border(3.dp, Color.White, CircleShape),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.35f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.32f, size.height * 0.26f),
                    radius = size.width * 0.55f,
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.32f, size.height * 0.26f),
            )
            val insetPx = 1.5.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.55f),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(insetPx, insetPx),
                size = androidx.compose.ui.geometry.Size(
                    size.width - insetPx * 2f,
                    size.height - insetPx * 2f,
                ),
                style = Stroke(1.dp.toPx()),
            )
            drawArc(
                color = Color.Black.copy(alpha = 0.16f),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(insetPx, insetPx),
                size = androidx.compose.ui.geometry.Size(
                    size.width - insetPx * 2f,
                    size.height - insetPx * 2f,
                ),
                style = Stroke(1.dp.toPx()),
            )
        }
    }
}

/**
 * O Hex gráfico no jeito do seletor da Apple. O quadrado mistura
 * saturação na horizontal com brilho na vertical e a faixa embaixo anda
 * pelo matiz. Arrastar pinta o cartão e o fundo ao vivo e o campo
 * #RRGGBB embaixo acompanha. Digitar um hex válido move as alças para a
 * cor digitada. As alças nascem na cor atual do álbum sem salto e o
 * teclado só sobe ao tocar no campo de texto.
 */
@Composable
private fun PanelHexField(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    enabled: Boolean,
    onClose: () -> Unit,
) {
    val chrome = LocalEditorChrome.current
    // A cor de partida é a escolhida ou a automática da paleta. Abrir o
    // painel não muda nada e as alças nascem exatamente nela.
    val startArgb = remember {
        draft.backgroundColor ?: palette.background.toArgb()
    }
    val startHsv = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(startArgb, it) }
    }
    var hue by remember { mutableStateOf(startHsv[0]) }
    var saturation by remember { mutableStateOf(startHsv[1]) }
    var value by remember { mutableStateOf(startHsv[2]) }
    // Cursor nasce no fim, como nos outros campos do editor.
    var hexDraft by remember {
        val start = "%06X".format(startArgb and 0xFFFFFF)
        mutableStateOf(TextFieldValue(start, TextRange(start.length)))
    }
    var squareActive by remember { mutableStateOf(false) }
    var hueActive by remember { mutableStateOf(false) }
    val currentArgb = android.graphics.Color.HSVToColor(
        floatArrayOf(hue, saturation, value),
    )
    val currentColor = Color(currentArgb)
    val pureHueColor = Color.hsv(hue, 1f, 1f)
    // Escreve a cor dos seletores no rascunho e no campo ao mesmo tempo.
    val applyHsv: (Float, Float, Float) -> Unit = { h, sat, v ->
        hue = h.coerceIn(0f, 360f)
        saturation = sat.coerceIn(0f, 1f)
        value = v.coerceIn(0f, 1f)
        val argb = android.graphics.Color.HSVToColor(
            floatArrayOf(hue, saturation, value),
        )
        draft.backgroundColor = argb
        val next = "%06X".format(argb and 0xFFFFFF)
        hexDraft = TextFieldValue(next, TextRange(next.length))
    }
    val hueLabel = stringResource(R.string.album_editor_color_hue)
    val saturationLabel = stringResource(R.string.album_editor_color_saturation)
    val brightnessLabel = stringResource(R.string.album_editor_color_brightness)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Saturação e brilho. Branco à esquerda e matiz puro à direita
        // com preto dissolvendo de cima para baixo por cima dos dois.
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(144.dp)
                // TalkBack: o quadrado é o slider de saturação, e o
                // brilho anda pelas ações customizadas — antes os
                // dois seletores eram mudos.
                .semantics {
                    contentDescription = saturationLabel
                    stateDescription = "${(saturation * 100).roundToInt()}%, " +
                        "$brightnessLabel ${(value * 100).roundToInt()}%"
                    if (!enabled) disabled()
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = saturation,
                        range = 0f..1f,
                        steps = 0,
                    )
                    if (enabled) {
                        setProgress { target ->
                            applyHsv(hue, target, value)
                            true
                        }
                        customActions = listOf(
                            CustomAccessibilityAction(
                                "$brightnessLabel +",
                            ) {
                                applyHsv(hue, saturation, value + 0.05f)
                                true
                            },
                            CustomAccessibilityAction(
                                "$brightnessLabel −",
                            ) {
                                applyHsv(hue, saturation, value - 0.05f)
                                true
                            },
                        )
                    }
                }
                .colorPickerDrag(
                    enabled = enabled,
                    onPosition = { offset, boxSize ->
                        if (boxSize.width > 0 && boxSize.height > 0) {
                            applyHsv(
                                hue,
                                (offset.x / boxSize.width).coerceIn(0f, 1f),
                                1f - (offset.y / boxSize.height).coerceIn(0f, 1f),
                            )
                        }
                    },
                    onActiveChange = { squareActive = it },
                ),
        ) {
            // O fundo recorta nos cantos e a alça não. Ela mora sobre a
            // borda nos extremos como no seletor da Apple.
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.White, pureHueColor),
                        ),
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black),
                        ),
                    )
                    .border(1.dp, chrome.edge, RoundedCornerShape(16.dp)),
            )
            ColorPickerHandle(
                color = currentColor,
                active = squareActive,
                modifier = Modifier.offset(
                    x = maxWidth * saturation - 14.dp,
                    y = maxHeight * (1f - value) - 14.dp,
                ),
            )
        }
        // A faixa do matiz com o arco-íris inteiro de ponta a ponta.
        // Alvo de 44dp com a faixa visual de 28 no meio.
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .semantics {
                    contentDescription = hueLabel
                    stateDescription = "${hue.roundToInt()}°"
                    if (!enabled) disabled()
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = hue / 360f,
                        range = 0f..1f,
                        steps = 0,
                    )
                    if (enabled) {
                        setProgress { target ->
                            applyHsv(target * 360f, saturation, value)
                            true
                        }
                    }
                }
                .colorPickerDrag(
                    enabled = enabled,
                    onPosition = { offset, boxSize ->
                        if (boxSize.width > 0) {
                            applyHsv(
                                (offset.x / boxSize.width).coerceIn(0f, 1f) * 360f,
                                saturation,
                                value,
                            )
                        }
                    },
                    onActiveChange = { hueActive = it },
                ),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.hsv(0f, 1f, 1f),
                                Color.hsv(60f, 1f, 1f),
                                Color.hsv(120f, 1f, 1f),
                                Color.hsv(180f, 1f, 1f),
                                Color.hsv(240f, 1f, 1f),
                                Color.hsv(300f, 1f, 1f),
                                Color.hsv(360f, 1f, 1f),
                            ),
                        ),
                    )
                    .border(1.dp, chrome.edge, RoundedCornerShape(15.dp)),
            )
            ColorPickerHandle(
                color = pureHueColor,
                active = hueActive,
                modifier = Modifier.offset(
                    x = maxWidth * (hue / 360f) - 14.dp,
                    y = 8.dp,
                ),
            )
        }
        // O campo de texto continua o mesmo material dos outros painéis.
        // Sem foco automático. O teclado só sobe ao tocar nele.
        InfoFieldTheme(chrome.panelInk) {
            BasicTextField(
                value = hexDraft,
                onValueChange = { next ->
                    val upper = next.text.uppercase()
                    val clean = upper
                        .filter { it in "0123456789ABCDEF" }
                        .take(6)
                    // Seleção de intervalo sobrevive (selecionar tudo e
                    // substituir, maiusculizar não a colapsa); só o
                    // offset remapeia quando a filtragem tirou
                    // caractere antes do cursor.
                    hexDraft = if (clean == upper) {
                        next.copy(text = clean)
                    } else {
                        val keptBefore = next.text
                            .take(next.selection.start)
                            .count { it.uppercaseChar() in "0123456789ABCDEF" }
                        TextFieldValue(
                            clean,
                            TextRange(minOf(keptBefore, clean.length)),
                        )
                    }
                    if (clean.length == 6) {
                        clean.toIntOrNull(16)?.let { rgb ->
                            val argb = 0xFF000000.toInt() or rgb
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(argb, hsv)
                            // Cor cinza ou preta não tem matiz próprio. A
                            // faixa fica onde estava para o próximo arrasto
                            // não saltar para o vermelho sem aviso.
                            val nextHue = if (hsv[1] > 0.001f && hsv[2] > 0.001f) {
                                hsv[0]
                            } else {
                                hue
                            }
                            hue = nextHue
                            saturation = hsv[1]
                            value = hsv[2]
                            draft.backgroundColor = argb
                        }
                    }
                },
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    color = chrome.panelInk,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                cursorBrush = SolidColor(chrome.panelInk),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onClose() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .panelFieldSurface(),
                decorationBox = { inner ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = EDITOR_CAPSULE_HEIGHT),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "#",
                            color = chrome.panelSecondaryInk,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Box(Modifier.weight(1f)) {
                            if (hexDraft.text.isEmpty()) {
                                Text(
                                    text = "RRGGBB",
                                    color = chrome.panelSecondaryInk,
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            inner()
                        }
                        // A amostra da cor atual no fim do campo.
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(currentColor)
                                .border(1.dp, chrome.edge, CircleShape),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun PanelTitleField(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    enabled: Boolean,
    onClose: () -> Unit,
) {
    val chrome = LocalEditorChrome.current
    val focus = remember { FocusRequester() }
    var value by remember {
        mutableStateOf(
            TextFieldValue(draft.title, TextRange(draft.title.length)),
        )
    }
    LaunchedEffect(draft.title) {
        if (draft.title != value.text) {
            value = TextFieldValue(draft.title, TextRange(draft.title.length))
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    // O campo escreve na fonte padrão do app, em tamanho de
    // formulário: a fonte do álbum mora no cartão e na página. No
    // campo ela lia pequena e mexida, difícil de conferir a palavra
    // enquanto edita.
    val overflow = rememberCapsuleTextOverflow()
    InfoFieldTheme(chrome.panelInk) {
        BasicTextField(
            value = value,
            onTextLayout = { overflow.textWidthPx = it.size.width },
            onValueChange = { next ->
                // Título é uma linha: colar texto com quebra não entra.
                val clean = next.text.filter { it != '\n' && it != '\r' }
                value = if (clean == next.text) {
                    next
                } else {
                    TextFieldValue(
                        clean,
                        TextRange(minOf(next.selection.start, clean.length)),
                    )
                }
                draft.title = value.text
            },
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                color = chrome.panelInk,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            cursorBrush = SolidColor(chrome.panelInk),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onClose() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .panelFieldSurface(),
            decorationBox = { inner ->
                // Título maior que a cápsula dissolve na ponta que esconde
                // texto, em vez de cortar reto encostando na curva. A
                // ponta do cursor nunca dissolve.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = EDITOR_CAPSULE_HEIGHT)
                        .capsuleTextInnerWidth(overflow)
                        .capsuleTextEdgeFade(
                            startFade = overflow.overflows &&
                                value.selection.start > 0,
                            endFade = overflow.overflows &&
                                value.selection.end < value.text.length,
                            overflowPx = overflow.textWidthPx -
                                overflow.innerWidthPx,
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = draft.originalTitle,
                            color = chrome.panelSecondaryInk,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun PanelYearField(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    enabled: Boolean,
    onClose: () -> Unit,
) {
    val chrome = LocalEditorChrome.current
    val focus = remember { FocusRequester() }
    // Cursor nasce no fim do ano, não no começo: campo de String
    // crua sempre abria com a seleção zerada.
    var value by remember {
        mutableStateOf(TextFieldValue(draft.year, TextRange(draft.year.length)))
    }
    LaunchedEffect(draft.year) {
        if (draft.year != value.text) {
            value = TextFieldValue(draft.year, TextRange(draft.year.length))
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    InfoFieldTheme(chrome.panelInk) {
        BasicTextField(
            value = value,
            onValueChange = { next ->
                val clean = next.text.filter(Char::isDigit).take(4)
                // Seleção de intervalo sobrevive; o offset só remapeia
                // quando a filtragem tirou caractere antes do cursor.
                value = if (clean == next.text) {
                    next
                } else {
                    val keptBefore = next.text
                        .take(next.selection.start)
                        .count(Char::isDigit)
                    TextFieldValue(
                        clean,
                        TextRange(minOf(keptBefore, clean.length)),
                    )
                }
                draft.writeYear(clean)
            },
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                color = chrome.panelInk,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            cursorBrush = SolidColor(chrome.panelInk),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onClose() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .panelFieldSurface(),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = EDITOR_CAPSULE_HEIGHT),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = "0000",
                            color = chrome.panelSecondaryInk,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun PanelDescriptionField(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    enabled: Boolean,
) {
    val chrome = LocalEditorChrome.current
    val focus = remember { FocusRequester() }
    var value by remember {
        mutableStateOf(
            TextFieldValue(draft.description, TextRange(draft.description.length)),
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
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    InfoFieldTheme(chrome.panelInk) {
        BasicTextField(
            value = value,
            onValueChange = { next ->
                value = next
                draft.description = next.text
            },
            enabled = enabled,
            textStyle = TextStyle(
                color = chrome.panelInk,
                fontSize = 16.sp,
                lineHeight = 22.sp,
            ),
            cursorBrush = SolidColor(chrome.panelInk),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            modifier = Modifier
                .fillMaxWidth()
                // Altura fixa e rolagem só a interna do campo, que segue o
                // cursor: sem rolagem aninhada brigando com a do painel.
                .height(96.dp)
                .focusRequester(focus)
                .panelFieldSurface(multiline = true),
            decorationBox = { inner ->
                if (value.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.album_info_add_description),
                        color = chrome.panelSecondaryInk,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                    )
                }
                inner()
            },
        )
    }
}

/**
 * Um pedaço tocável da linha de metadados (tipo, ano): texto em repouso com
 * a marquinha discreta de campo. Sem cópia cruzando por cima ao trocar o
 * texto — digitar no painel atualiza o cartão ao vivo, um desenho só.
 */
@Composable
private fun AnimatedMetaLabel(
    text: String,
    color: Color,
    onTap: (() -> Unit)? = null,
    /** #163 (item 11): a marquinha discreta de campo que se toca, em repouso. */
    restingMarkColor: Color? = null,
) {
    val style = albumMetaLineStyle().copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
    )
    Box(
        modifier = Modifier
            // O mesmo feedback de pressão do título e do artista, com
            // respiro invisível em volta: o alvo deixa de ser só o glifo.
            .then(
                if (onTap != null) {
                    Modifier.infoField(onTap)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 2.dp, vertical = 7.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier.then(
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
            ),
        ) {
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

// OS CAMPOS NO LUGAR ------------------------------------------------------------

/**
 * A seleção e as alças do texto, na tinta da superfície onde o campo
 * mora (painel ou página), nunca no primary do tema Material.
 */
@Composable
private fun InfoFieldTheme(color: Color, content: @Composable () -> Unit) {
    val selection = remember(color) {
        TextSelectionColors(
            handleColor = color,
            backgroundColor = color.copy(alpha = INFO_FIELD_SELECTION_ALPHA),
        )
    }
    CompositionLocalProvider(LocalTextSelectionColors provides selection) { content() }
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
    InfoFieldTheme(palette.onBackground) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = INFO_DESCRIPTION_ROW_MIN)
                .infoField(onClick = onClick)
                .padding(horizontal = ABOUT_GUTTER),
            contentAlignment = Alignment.CenterStart,
        ) {
            // Convite, não conteúdo: tinta secundária e peso médio, para
            // não ler como uma descrição de verdade de uma linha.
            Text(
                text = stringResource(R.string.album_info_add_description),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = palette.onBackgroundVariant,
            )
        }
    }
}

// O ALERTA DE DESCARTAR ---------------------------------------------------------

/**
 * "Tem certeza que quer descartar a edição?" — na folha de confirmação
 * da família, embaixo da tela: Descartar em vermelho no grupo, Cancelar
 * em pílula separada. Fica no host, para o véu cobrir a tela toda.
 */
@Composable
fun DiscardEditsAlert(
    visible: Boolean = true,
    palette: ArtworkPalette,
    hazeState: HazeState?,
    onDiscard: () -> Unit,
    onKeep: () -> Unit,
) {
    ConfirmationSheet(
        visible = visible,
        palette = palette,
        hazeState = hazeState,
        message = stringResource(R.string.album_info_discard),
        actions = listOf(
            ConfirmationAction(
                label = stringResource(R.string.album_info_discard_action),
                destructive = true,
                onClick = onDiscard,
            ),
        ),
        cancelLabel = stringResource(R.string.cancel),
        onCancel = onKeep,
    )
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
    // Sem clip e sem Modifier.alpha: era o clip daqui que cortava o
    // descendente do título no cartão (g/y de manuscrita importada
    // descem além da caixa de linha), enquanto a página — que não
    // passa por este modificador — desenhava o transbordo inteiro.
    // A altura de linha maior nunca resolveu porque o corte não era
    // falta de espaço, era esta tesoura. O alfa de pressão vai por
    // ModulateAlpha pelo mesmo motivo: alfa < 1 em camada offscreen
    // também recorta o conteúdo nos limites da caixa, e o rabinho
    // sumiria durante o toque. Sem ripple, o clip não servia a nada.
    return this
        .clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
        .graphicsLayer {
            alpha = pressAlpha
            compositingStrategy = CompositingStrategy.ModulateAlpha
            clip = false
        }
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
