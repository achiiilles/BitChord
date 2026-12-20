package com.music.bitchord.ui.components

import androidx.compose.ui.platform.LocalDensity
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.player.PlayerBackHandler
import com.music.bitchord.ui.player.additiveChrome
import com.music.bitchord.ui.utils.containSheetGestures
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * The menu a *held* item lifts into, in the shape Apple Music uses: the item
 * itself pops out of its list, the page behind it blurs, and the actions hang
 * off it.
 *
 * What lifts is the item exactly as it was drawn — see [HeldItem] — so a
 * grid tile comes up as that tile and a search row as that row. It sits on a
 * frosted plate so it reads as picked up rather than pasted over the blur.
 *
 * Only a hold opens this. The ⋮ opens the same actions hung off itself instead
 * (see [IosMenuPopover]) — the button is already where the finger is, while a
 * hold on the item itself is a gesture about *that item*, answered by lifting
 * it. The ⋮ is left out of the lifted picture: see [leftOutOfHeldPicture].
 *
 * [item] and [held] come and go together: non-null while the menu is wanted,
 * null once anything has closed it. The last pair is kept here so the menu can
 * play its way back into the list after the caller has already let go of it.
 *
 * Both of the app's accessibility switches are honoured: "Reduce animation"
 * (or the system's animator scale at zero) turns the lift into a short fade
 * with nothing moving, and "Reduce dynamic blur" swaps the blurred page for a
 * plain dimming scrim, which is also the cost that setting exists to remove.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun <T : Any> HeldContextMenu(
    item: T?,
    held: HeldItem?,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    /** Tapping the lifted item — open what it stands for. Null leaves it inert. */
    onPreviewClick: ((T) -> Unit)?,
    inPlayerSheet: Boolean = false,
    /** Cor do fundo gerado para a página de álbum que originou o toque longo. */
    albumPageBackground: Color? = null,
    /**
     * #136: o contêiner da barra da página do álbum. No modo BlurTint o painel
     * do menu vira o mesmo vidro da barra; null nos menus das outras telas,
     * que ficam como hoje.
     */
    albumGlassTint: Color? = null,
    /**
     * O fundo capturado da página de álbum, quando este menu abre dentro
     * dela. Null em todo o resto: aí o menu fica com o Haze e o véu de
     * hoje, sem uma linha de diferença.
     */
    albumBackdrop: AlbumMenuBackdrop? = null,
    /** Espaço reservado abaixo do menu para o player e a navegação da página. */
    bottomClearance: Dp = 0.dp,
    /** Optional controls-free rendering; all other origins keep their captured picture. */
    preview: (@Composable (T) -> Unit)? = null,
    /**
     * Uma linha viva no lugar da foto, quando o item segurado precisa continuar
     * andando na tela: o equalizador da faixa que esta tocando. Devolve true
     * quando desenhou o item; false deixa a foto capturada no lugar, do jeito
     * que e hoje.
     */
    livePreview: (@Composable (T) -> Boolean)? = null,
    /** O card de lançamento da página de álbum: capa sozinha, legenda solta embaixo. */
    coverOnly: Boolean = false,
    /**
     * #202: a saída é a entrega do toque à folha do artista (ArtistChoiceSheet).
     * O card e o painel somem em 130 ms (não 170 + 30), e o fundo capturado
     * deixa de ser desenhado já neste quadro: quem desenha a mesma foto é a
     * folha, logo abaixo na composição.
     */
    handoff: Boolean = false,
    actions: @Composable (T) -> Unit,
) {
    val requested = if (item != null && held != null) item to held else null
    var last by remember { mutableStateOf<Pair<T, HeldItem>?>(null) }
    var lastPreview by remember { mutableStateOf<(@Composable (T) -> Unit)?>(null) }
    var lastLivePreview by remember { mutableStateOf<(@Composable (T) -> Boolean)?>(null) }
    // #195: o material da página de álbum é da abertura, não da página que
    // estiver no topo quando o menu sai. Abrir o artista pelo menu troca a
    // página por baixo antes de a saída terminar; guardar o último valor da
    // abertura mantém painel e card na cor e no formato até sumirem.
    var lastAlbumBackground by remember { mutableStateOf<Color?>(null) }
    var lastAlbumGlassTint by remember { mutableStateOf<Color?>(null) }
    var lastAlbumBackdrop by remember { mutableStateOf<AlbumMenuBackdrop?>(null) }
    var lastCoverOnly by remember { mutableStateOf(false) }
    var lastBottomClearance by remember { mutableStateOf(0.dp) }
    if (requested != null) {
        SideEffect {
            lastAlbumBackground = albumPageBackground
            lastAlbumGlassTint = albumGlassTint
            lastAlbumBackdrop = albumBackdrop
            lastCoverOnly = coverOnly
            lastBottomClearance = bottomClearance
        }
    }
    if (requested != null && requested != last) {
        SideEffect {
            last = requested
            lastPreview = preview
            lastLivePreview = livePreview
        }
    }
    val shown = requested ?: last ?: return
    val (menuItem, heldItem) = shown
    val open = requested != null
    // #202: entrega do toque à folha do artista — o fundo já é dela neste quadro.
    val handoffExit = handoff && !open
    val shownAlbumBackground = if (open) albumPageBackground else lastAlbumBackground
    val shownAlbumGlassTint = if (open) albumGlassTint else lastAlbumGlassTint
    val shownAlbumBackdrop = if (open) albumBackdrop else lastAlbumBackdrop
    val shownCoverOnly = if (open) coverOnly else lastCoverOnly
    val shownBottomClearance = if (open) bottomClearance else lastBottomClearance

    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()

    // Com o desfoque reduzido nas opções, o fundo capturado não roda: sobra
    // o véu, que é o que aquele ajuste quer.
    val captured = shownAlbumBackdrop
    val localView = LocalView.current

    // Um begin, um end. Reabrir no meio da saída cancela a corrotina de baixo
    // antes do end dela, e era assim que a contagem ficava presa e a foto não
    // era mais refeita.
    var captureToken by remember { mutableStateOf<Int?>(null) }
    DisposableEffect(captured) {
        onDispose {
            captureToken?.let { token -> captured?.end(token) }
            captureToken = null
        }
    }

    val progress = remember { Animatable(0f) }

    // O fundo tem animação própria: o card continua na mola de sempre (logo
    // abaixo), e este aqui é o único que ela não governa.
    val backdrop = remember { Animatable(0f) }

    // Esconde o item de origem enquanto o card o cobre. Só depois de a foto
    // dele estar pronta: antes disso o card não tem o que mostrar, e o item
    // sumiria por dois frames sem nada no lugar.
    val covered = heldItem.image != null
    // Na página de álbum é o contrário: a foto do fundo sai agora, e a origem
    // tem de estar FORA dela. Ali quem segura a origem fora do desenho é o menu
    // estar aberto, porque o progresso ainda está em 0 (ver heldCoverage).
    val hidesForCapture = captured != null && !reduceDynamicBlur
    // A capa da página de álbum espera a foto: a origem continua no desenho
    // durante a captura, e o card entra por cima dela no mesmo quadro em que
    // ela sai, já opaco e no tamanho dela. Antes a origem saía primeiro e o
    // card entrava transparente: alguns quadros sem uma nem outro - a
    // piscada. Fora da capa (e com animação reduzida) fica como era.
    val coverHandoff = shownCoverOnly && hidesForCapture && !reduceMotion
    // A linha larga e baixa (a faixa da tracklist) sobe com placa justa. Fica
    // aqui, e não mais abaixo, porque a saída precisa saber se o item é linha.
    val isPillRow = with(LocalDensity.current) { heldItem.bounds.height < 76.dp.toPx() } &&
        heldItem.bounds.width > heldItem.bounds.height * 2f
    // A saída da página de álbum: o card da capa e a faixa da tracklist, as
    // duas cópias que pousam no item. Fora da página de álbum nada muda.
    val albumExit = shownAlbumBackground != null && (shownCoverOnly || isPillRow)
    // A faixa da tracklist da pagina de album sobe SEM placa em volta: o que
    // sobe e a linha, no tamanho da linha. So nesse caso (album e linha), e
    // em nenhum outro: as mesmas linhas na Inicio, na biblioteca, na busca e
    // na fila continuam com a placa de hoje, e o card da capa tambem.
    val pillLands = albumExit && isPillRow
    // A vez passando da cópia para a origem: 1 é a cópia na tela com a origem
    // fora dela, 0 é o item já entregue à página. Separado do movimento de
    // propósito: a troca só pode acontecer com as duas no mesmo tamanho e no
    // mesmo lugar, e o movimento é quem leva as duas até lá. Começa em 0
    // porque a primeira abertura da capa só vira 1 depois da foto do fundo.
    val handed = remember { Animatable(0f) }

    // A cor da legenda do card segue o fundo: o material que está na tela é o
    // alfa do fundo capturado; sem a foto (desfoque reduzido), é o progresso
    // do card, que é o mesmo que o fundo usa ali (ver backdropAlpha).
    val cardHandover: () -> Float = remember(hidesForCapture) {
        {
            captionHandover(if (hidesForCapture) backdrop.value else progress.value)
        }
    }
    val isOpen = rememberUpdatedState(open)
    LaunchedEffect(covered, heldItem, hidesForCapture) {
        if (!hidesForCapture && covered) {
            LongPressOrigin.cover(heldItem.bounds) {
                when {
                    isOpen.value -> heldCoverage(progress.value)
                    albumExit -> heldExitCoverage(handed.value)
                    else -> heldExitCoverage(landingCopyAlpha(progress.value))
                }
            }
        }
    }
    DisposableEffect(heldItem) {
        onDispose { LongPressOrigin.uncover() }
    }

    LaunchedEffect(open) {
        if (open) {
            // Na capa que espera a foto, o handed só vira 1 quando a origem sai
            // do desenho (logo abaixo); nas outras entradas ele já abre.
            if (!coverHandoff) handed.snapTo(1f)
            if (captured != null) {
                // Dois frames: o menu entra compondo tudo, e a captura
                // precisa da janela já desenhada. Nesses dois frames nada
                // do menu aparece (progress 0), então a foto sai limpa —
                // sem o véu dentro dela, que é o que faria o véu entrar
                // duas vezes. Mesmo compasso que o IosMenuPopover já usa
                // para esperar o still dele (IosMenu.kt:694–711).
                //
                // A origem sai do desenho ANTES da foto, e o que a mantém
                // fora é a cobertura em 1, não o progresso (que só sai de
                // zero depois que a foto chega). Na saída ela volta INTEIRA,
                // de uma vez, no quadro em que a cópia pousa
                // (heldExitCoverage). A capa é a exceção: ela fica no desenho
                // até a foto chegar e sai junto com a entrada do card (ver
                // coverHandoff).
                    if (hidesForCapture && !coverHandoff) {
                        LongPressOrigin.cover(heldItem.bounds) {
                            if (isOpen.value) {
                                1f
                            } else if (albumExit) {
                                heldExitCoverage(handed.value)
                            } else {
                                heldExitCoverage(landingCopyAlpha(progress.value))
                            }
                        }
                    }
                withFrameNanos { }
                withFrameNanos { }
                // Um quadro a mais: a escrita da cobertura só vale no desenho
                // do quadro seguinte, e o PixelCopy copia o que a janela tem
                // desenhado. Dois quadros desenhados com a origem fora é o que
                // garante a foto limpa.
                withFrameNanos { }
                // Fecha a abertura anterior, se a saída dela foi interrompida,
                // e abre esta.
                captureToken?.let { token -> captured.end(token) }
                captureToken = captured.begin(
                    localView,
                    capture = !reduceDynamicBlur,
                    // A capa da página de álbum fica no desenho durante a foto
                    // (coverHandoff): o retângulo dela sai da foto antes do
                    // desfoque, para não reaparecer borrado atrás do card.
                    exclude = if (coverHandoff) heldItem.bounds else null,
                )
                withTimeoutOrNull(ALBUM_MENU_CAPTURE_WAIT_MS) {
                    snapshotFlow { captured.settled }.first { it }
                }
                if (coverHandoff) {
                    // A foto está pronta: a origem sai do desenho agora, no
                    // mesmo quadro em que o card aparece por cima dela, opaco
                    // e do tamanho dela. A troca é entre dois desenhos iguais.
                    LongPressOrigin.cover(heldItem.bounds) {
                        if (isOpen.value) {
                            1f
                        } else if (albumExit) {
                            heldExitCoverage(handed.value)
                        } else {
                            heldExitCoverage(landingCopyAlpha(progress.value))
                        }
                    }
                    handed.snapTo(1f)
                }
            }
            progress.animateTo(
                1f,
                if (reduceMotion) {
                    tween(durationMillis = 140, easing = LinearEasing)
                } else {
                    spring(dampingRatio = 0.72f, stiffness = 420f)
                },
            )
        } else {
            // Duas fases na página de álbum, uma só fora dela.
            // 1) o movimento: o item volta para o lugar numa curva só, que sai
            //    e chega com velocidade zero;
            // 2) a troca: só depois do movimento, com a cópia já no tamanho e
            //    no lugar da origem, em 30 ms.
            val motionMs = when {
                handoff -> if (reduceMotion) 90 else HANDOFF_EXIT_MOTION_MS
                reduceMotion -> 110
                albumExit -> ALBUM_EXIT_MOTION_MS
                else -> 230
            }
            progress.animateTo(0f, tween(durationMillis = motionMs, easing = FastOutSlowInEasing))
            if (albumExit) {
                if (reduceMotion) {
                    handed.snapTo(0f)
                } else {
                    handed.animateTo(
                        0f,
                        tween(durationMillis = ALBUM_EXIT_HANDOFF_MS, easing = LinearEasing),
                    )
                }
            }
            // O card já pousou de volta no lugar: a origem volta a aparecer.
            LongPressOrigin.uncover()
            last = null
            // Só aqui a foto é solta: até o menu sumir de vez, um outro que
            // abra em cima ainda reaproveita esta.
            captureToken?.let { token -> captured?.end(token) }
            captureToken = null
            // #195: a saída acabou; o material da página de álbum não vale
            // mais para o próximo menu.
            lastAlbumBackground = null
            lastAlbumGlassTint = null
            lastAlbumBackdrop = null
            lastCoverOnly = false
            lastBottomClearance = 0.dp
        }
    }

    // O fundo entra na curva dele, e não na do card. Duas regras:
    // 1) ele só arranca depois que a foto está pronta, no mesmo instante em que
    //    o card começa a subir (o card espera o mesmo evento, ver acima), para a
    //    foto nunca pegar o véu dentro dela;
    // 2) nada aqui segura o card: são duas corrotinas independentes, e a do card
    //    é a de cima, intocada.
    LaunchedEffect(open, hidesForCapture) {
        val state = captured
        if (state == null || !hidesForCapture) {
            // Fora da página de álbum, ou com o desfoque reduzido: nada roda, e
            // o fundo segue preso ao progresso do card, exatamente como hoje.
            backdrop.snapTo(0f)
            return@LaunchedEffect
        }
        if (!open) {
            backdrop.animateTo(
                0f,
                tween(
                    durationMillis = if (reduceMotion) 110 else BACKDROP_EXIT_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
            return@LaunchedEffect
        }
        withTimeoutOrNull(ALBUM_MENU_CAPTURE_WAIT_MS) {
            snapshotFlow { state.settled }.first { it }
        }
        backdrop.animateTo(
            1f,
            if (reduceMotion) {
                tween(durationMillis = 140, easing = LinearEasing)
            } else {
                tween(durationMillis = BACKDROP_ENTER_MS, easing = FastOutSlowInEasing)
            },
        )
    }

    if (inPlayerSheet) {
        PlayerBackHandler(enabled = open, onBack = onDismiss)
    } else {
        BackHandler(enabled = open, onBack = onDismiss)
    }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val albumColors = shownAlbumBackground?.let(::albumIosMenuColors)
    // Plain white or black at half strength, so the blur shows through as
    // frost rather than the surface greys reading as a flat slab over it. With
    // no blur behind there is nothing for that to frost, so the plate firms up
    // to stay legible over the bare scrim.
    val plate = (if (dark) Color.Black else Color.White).copy(alpha = if (reduceDynamicBlur) 0.85f else 0.5f)
    val hairline = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    // On an album page the menu panel already sits, solid, on the album's
    // own colour; the held card takes the same ground and rim so the two
    // read as one material. At half strength the plate let the item behind
    // it — and the page header behind that — ghost through, doubling the
    // very item being held.
    val cardPlate = shownAlbumBackground ?: plate
    val cardHairline = albumColors?.rim ?: hairline
    val cardHairlineWidth = albumColors?.rimWidth ?: GLASS_EDGE_WIDTH
    // The scrim does less work when the blur is there to push the page back,
    // and more when it is the only thing doing it.
    val scrimColor = when {
        reduceDynamicBlur && dark -> Color.Black.copy(alpha = 0.62f)
        reduceDynamicBlur -> Color.Black.copy(alpha = 0.36f)
        dark -> Color.Black.copy(alpha = 0.30f)
        else -> Color.Black.copy(alpha = 0.10f)
    }
    // A short, wide item — a track row — takes pill ends, sized to its own
    // height; a card keeps the plate's corner. Decided from the measured
    // bounds, so an unmeasured item starts as a card and settles.
    val cardShape = if (isPillRow) RoundedCornerShape(50) else RoundedCornerShape(CARD_RADIUS)
    val platePadding = 6.dp

    /** Respiro da placa quando o item é uma linha: metade do de um card. */
    val pillPlatePadding = 3.dp
    // The picture's corners run parallel to the plate's. It is taken inside
    // whatever clip the item had, so a card rounded by a parent comes up
    // square — and a square on a rounded plate reads as cut out of it.
    val pictureShape = if (isPillRow) {
        RoundedCornerShape(50)
    } else {
        RoundedCornerShape(CARD_RADIUS - platePadding)
    }

    val insets = WindowInsets.safeDrawing
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }

    // A altura com que o painel abriu, guardada só na página de álbum. A
    // segunda página do menu da faixa (escolher artista) muda a altura do
    // conteúdo; o LADO em que o painel abriu, acima ou abaixo do card, é
    // decidido uma vez, com esta altura, para ele não pular de um lado para o
    // outro no meio da troca. O quanto o card sobe usa a altura de agora.
    val openedMenuHeight = remember(heldItem) { intArrayOf(0) }

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInWindow() }
            .then(if (inPlayerSheet) Modifier.containSheetGestures() else Modifier)
            // Once it is on its way out nothing on it answers any more — a
            // second tap on a row mid-exit would run its action twice.
            .then(if (open) Modifier else Modifier.pointerInput(Unit) { swallowAll() }),
        content = {
            // The page, pushed back. One alpha fades the whole of it rather
            // than a blur radius being animated per frame.
            // O fundo capturado segue a curva própria; o Haze de fora da página
            // de álbum (linhas 334 e 338, quando não há captura) e o caso do
            // desfoque reduzido continuam presos ao progresso do card, como hoje.
            val backdropAlpha = {
                if (hidesForCapture) {
                    backdrop.value.coerceIn(0f, 1f)
                } else {
                    progress.value.coerceIn(0f, 1f)
                }
            }
            if (captured != null && !handoffExit) {
                // A página, capturada uma vez e empurrada para trás.
                AlbumMenuBackdropSurface(
                    state = captured,
                    fade = backdropAlpha,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = open,
                            onClick = onDismiss,
                        ),
                )
            } else if (handoffExit) {
                // #202: a folha que recebeu o toque já desenha este mesmo fundo;
                // aqui não entra véu nem captura, para não cobrir a folha que
                // está subindo embaixo.
                Spacer(Modifier.fillMaxSize())
            } else {
                Spacer(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (reduceDynamicBlur) {
                                Modifier
                            } else {
                                Modifier.optimizedHazeEffect(
                                    state = hazeState,
                                    style = HazeMaterials.ultraThin(MaterialTheme.colorScheme.background),
                                ) {
                                    alpha = backdropAlpha()
                                }
                            },
                        )
                        .graphicsLayer { alpha = backdropAlpha() }
                        .background(scrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = open,
                            onClick = onDismiss,
                        ),
                )
            }
            // The held item, on its plate. Sized by the layout below to the
            // item's own bounds plus the plate's margin.
            Box(
                Modifier
                    .then(
                        if (shownCoverOnly || reduceMotion || pillLands) {
- linha 530:
                            Modifier
                        } else {
                            Modifier.shadow(20.dp, cardShape, clip = false)
                        },
                    )
                    .pointerInput(Unit) {}
                    .then(
                        if (shownCoverOnly) {
- linha 553:
                            Modifier
                        } else {
                            Modifier
                                .clip(cardShape)
                                .background(cardPlate)
                                .then(
                                    if (pillLands) {
                                        Modifier
                                    } else {
                                        Modifier.border(cardHairlineWidth, cardHairline, cardShape)
                                    },
                                )
                        },
                    )
                    .then(
                        if (onPreviewClick != null) {
                            Modifier.clickable(enabled = open) { onPreviewClick(menuItem) }
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (shownCoverOnly) {
- linha 553:
                            Modifier
                        } else {
                            Modifier.padding(
                                if (pillLands) 0.dp
                                else if (isPillRow) pillPlatePadding
                                else platePadding,
                            )
                        },
                    ),
            ) {
                val renderPreview = if (requested != null) preview else lastPreview
                if (renderPreview != null) {
                    // O card da página de álbum desenha a legenda dentro deste
                    // escopo: é por aqui que ele sabe quanto da cor da página
                    // já voltou (ver LocalHeldCardHandover).
                    CompositionLocalProvider(LocalHeldCardHandover provides cardHandover) {
                        renderPreview(menuItem)
                    }
                } else {
                    // A linha viva, quando quem abriu o card diz que este item
                    // precisa continuar andando. Fora da faixa atual ela nao
                    // desenha nada e a foto volta a ser o card.
                    val live = if (requested != null) livePreview else lastLivePreview
                    val drawnLive = if (live != null) {
                        live(menuItem)
                    } else {
                        false
                    }
                    if (!drawnLive) {
                        heldItem.image?.let { image ->
                            Image(
                                bitmap = image,
                                contentDescription = null,
                                // Fit, never FillBounds: stretching the snapshot to a
                                // taller plate pulled every glyph out of shape.
                                // Na faixa da tracklist, Crop: a foto sai 4 px mais
                                // larga que a placa (o bleed de 2 px de cada lado do
                                // registro) e o Fit encolhia esses 4 px para dentro,
                                // deixando o desenho 2 px menor de cada lado. Crop
                                // desenha 1:1 e corta só o bleed. Nos cards fora da
                                // página de álbum continua Fit, porque ali a placa às
                                // vezes é mais alta que a foto e Crop cortaria a
                                // legenda.
                                contentScale = if (albumExit && isPillRow) {
                                    ContentScale.Crop
                                } else {
                                    ContentScale.Fit
                                },
                                modifier = Modifier.fillMaxSize().clip(pictureShape),
                            )
                        }
                    }
                }
            }
            Column(
                Modifier
                    .pointerInput(Unit) {}
                    .iosMenuPanel(
                        fillOverride = shownAlbumBackground ?: plate,
                        rimOverride = albumColors?.rim ?: hairline,
                        rimWidthOverride = albumColors?.rimWidth ?: GLASS_EDGE_WIDTH,
                        hazeState = hazeState,
                        glassTint = shownAlbumGlassTint,
                    )
                    .padding(vertical = 8.dp),
            ) {
                if (albumColors == null) {
                    // Os menus fora da página de álbum mantêm o material atual.
                    Column(Modifier.additiveChrome(dark && !plain)) {
                        actions(menuItem)
                    }
                } else {
                    // A paleta e o texto seguem a mesma cor calculada para o álbum.
                    CompositionLocalProvider(
                        LocalIosMenuColors provides albumColors,
                        LocalAnimatedMenuPress provides true,
                    ) {
                        MaterialTheme(
                            colorScheme = MaterialTheme.colorScheme.copy(
                                primary = albumColors.label,
                                error = albumColors.label,
                            ),
                        ) {
                            actions(menuItem)
                        }
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 12.dp.roundToPx()
        val gap = 10.dp.roundToPx()
        // Linha larga e baixa sobe com placa justa: 6dp em cima e embaixo de
        // uma linha de 44dp fazem a placa parecer um cartão, e numa faixa com
        // artista o efeito dobra.
        val pad = (if (isPillRow) pillPlatePadding else platePadding).roundToPx()
        // `pad` e a folga do CONTEUDO (a mesma da pagina) e e ele que posiciona
        // o painel; `platePad` e a folga da PLACA, e na faixa que pousa ela e
        // zero: com 3dp em volta o que desce e uma placa 6dp maior que a linha.
        val platePad = if (pillLands) 0 else pad
        // The bottom edge gets extra room — on tall items only: a video
        // card's caption lines can run a few pixels past the bounds its
        // thumbnail reported, and a plate ending exactly there slices
        // through the artist line. A single track row stays thin, at the
        // tracklist's own spacing.
        val videoWithoutCaptionOnAlbum = shownAlbumBackground != null &&
            (menuItem as? Song)?.let {
                it.isVideo && it.artist.isNullOrBlank()
            } == true
        val padBottom = if (
            heldItem.bounds.height.roundToInt() > 76.dp.roundToPx() &&
            !videoWithoutCaptionOnAlbum
        ) {
            pad + 10.dp.roundToPx()
        } else {
            platePad
        }
        val top = insets.getTop(this) + 8.dp.roundToPx()
        val bottom = (
            height -
                insets.getBottom(this) -
                8.dp.roundToPx() -
                shownBottomClearance.roundToPx()
            ).coerceAtLeast(top)

        val backdrop = measurables[0].measure(Constraints.fixed(width, height))

        // The held item, in this layout's own coordinates.
        val itemBounds = heldItem.bounds.translate(-overlayOffset)
        // A placa vai no tamanho do item, para em repouso a imagem nela ser
        // pixel a pixel o que foi segurado. O card de lançamento da página de
        // álbum é o único que não é placa: a capa sozinha, crescida, com a
        // legenda embaixo — por isso é medido em vez de fixado, já que a
        // altura passa a ser a capa mais as linhas da legenda.
        // A placa é o item, no tamanho do item. O card da capa não cresce mais
        // na placa: quem cresce é ele inteiro, na escala do levantamento
        // (liftScale abaixo). É o que permite ele voltar ao tamanho da origem
        // com o texto no tamanho do texto da página.
        val plateW = (itemBounds.width.roundToInt() + if (shownCoverOnly) 0 else platePad * 2)
- linha 696:
            .coerceAtLeast(1)
        val card = if (shownCoverOnly) {
- linha 713:
            measurables[1].measure(
                Constraints(
                    minWidth = plateW,
                    maxWidth = plateW,
                    maxHeight = (bottom - top).coerceAtLeast(0),
                ),
            )
        } else {
            val plateH = (itemBounds.height.roundToInt() + platePad + padBottom).coerceAtLeast(1)
            measurables[1].measure(Constraints.fixed(plateW, plateH))
        }
        val plateH = card.height
        // Quanto o item cresce ao ser levantado. O card da capa cresce inteiro,
        // capa e legenda na mesma escala, para poder voltar sem virar outro
        // objeto; a faixa não cresce (1); os outros itens só encolhem se não
        // couberem na tela.
        val liftScale = if (shownCoverOnly) {
            HELD_COVER_GROWTH
        } else {
            ((width - margin * 2f) / plateW).coerceAtMost(1f)
        }
        val visualW = plateW * liftScale
        val visualH = plateH * liftScale

        // O painel abraça o que tem dentro, até o teto de IosMenuWidth: a
        // largura fixa deixava vazio à direita de todo menu cujo rótulo mais
        // longo era curto. O piso de 200dp é o que a fileira de tiles precisa
        // para "Playlist" caber inteiro numa das três colunas.
        val menuCap = (width - margin * 2)
            .coerceAtMost(IosMenuWidth.roundToPx())
            .coerceAtLeast(0)
        val menuWidth = measurables[2]
            .maxIntrinsicWidth(Int.MAX_VALUE)
            .coerceAtLeast(HELD_MENU_MIN_WIDTH.roundToPx().coerceAtMost(menuCap))
            .coerceAtMost(menuCap)
        val menuMaxHeight = (bottom - top - visualH.roundToInt() - gap).coerceAtLeast(0)
        val menu = measurables[2].measure(
            Constraints(minWidth = menuWidth, maxWidth = menuWidth, maxHeight = menuMaxHeight),
        )

        // Where the lifted item rests. It stays where it was held whenever the
        // menu fits beside it; the menu goes below by preference and above
        // when the item is low on screen, and only when neither fits does the
        // item climb to make room.
        val visualLeft = (itemBounds.center.x - visualW / 2f)
            .coerceIn(margin.toFloat(), (width - margin - visualW).coerceAtLeast(margin.toFloat()))
        var visualTop = (itemBounds.center.y - visualH / 2f)
            .coerceIn(top.toFloat(), (bottom - visualH).coerceAtLeast(top.toFloat()))
        // O lado em que o painel abriu, acima ou abaixo do card, é decidido uma
        // vez, com a altura da abertura: no meio da troca ele não pode pular de
        // um lado para o outro. Já o quanto o card sobe é decidido com a altura
        // de agora: quando a segunda página do menu da faixa (escolher artista)
        // abre, o painel encolhe uns 340dp, o card desce de volta até a linha
        // segurada e o painel encolhe em volta dele: em cima desce, embaixo
        // sobe, e nada fica preso lá no alto. Fora da página de álbum não há
        // segunda página: as duas alturas são a mesma e o caminho é o de hoje.
        if (shownAlbumBackground != null && openedMenuHeight[0] == 0) {
            openedMenuHeight[0] = menu.height
        }
        val placementH = if (shownAlbumBackground != null) openedMenuHeight[0] else menu.height
        val menuBelow: Boolean
        when {
            visualTop + visualH + gap + placementH <= bottom -> menuBelow = true
            visualTop - gap - placementH >= top -> menuBelow = false
            else -> menuBelow = true
        }
        // O card sobe só o que falta para o painel de agora caber abaixo dele, e
        // desce de volta na mesma medida quando o painel encolhe.
        if (menuBelow && visualTop + visualH + gap + menu.height > bottom) {
            visualTop = (bottom - menu.height - gap - visualH).coerceAtLeast(top.toFloat())
        }
        val visualCenterX = visualLeft + visualW / 2f
        val visualCenterY = visualTop + visualH / 2f

        // The menu hangs off the item's nearer edge: its start for an item on
        // the left of the screen, its end for one on the right — a grid's
        // right-hand column keeps its menu under itself.
        // Card (mais alto que largo) alinha sempre pela esquerda, como na
        // fileira da esquerda da tela: o menu é mais largo que a capa, e
        // encostá-lo pela direita faz ele sobrar pra fora do card. Linha
        // larga, como a faixa da tracklist, mantém a regra antiga.
        val isCard = itemBounds.height > itemBounds.width
        val alignEnd = !isCard && visualCenterX > width / 2f
        // O menu alinha com a imagem, não com a placa. O card da capa
        // (coverOnly) é o único sem placa: sem pad de cada lado, não há nada
        // a compensar, e o menu cai no mesmo x da imagem. Nos outros, o pad
        // entra já multiplicado pela escala do levantamento, como na tela.
        // Com a placa do tamanho da linha, a folga que compensava os 3dp da
        // placa sai junto: sem isto o painel andaria 3dp para dentro.
        val contentInset = if (shownCoverOnly || pillLands) 0 else (pad * liftScale).roundToInt()
        val menuX = (
            if (alignEnd) visualLeft + visualW - contentInset - menuWidth
            else visualLeft + contentInset
            ).roundToInt()
            .coerceIn(margin, (width - margin - menuWidth).coerceAtLeast(margin))
        val menuY = if (menuBelow) {
            (visualTop + visualH + gap).roundToInt()
        } else {
            (visualTop - gap - menu.height).roundToInt()
        }

        // The card is placed at its natural size and scaled about its centre,
        // so its centre is where the visual rectangle's is.
        val cardX = (visualCenterX - plateW / 2f).roundToInt()
        val cardY = (visualCenterY - plateH / 2f).roundToInt()
        // How far the card travels back to sit over what was held. At rest
        // in the list it is unscaled, so the picture lands exactly on the item.
        val fromDx = itemBounds.center.x - visualCenterX
        val fromDy = itemBounds.center.y - visualCenterY

        layout(width, height) {
            backdrop.place(0, 0)
            card.placeWithLayer(cardX, cardY) {
                val p = progress.value
                if (reduceMotion) {
                    scaleX = liftScale
                    scaleY = liftScale
                    alpha = p.coerceIn(0f, 1f)
                } else if (open) {
                    // A capa da página de álbum entra do tamanho da origem e
                    // cresce com o movimento, para a troca de quem aparece
                    // ser entre dois desenhos iguais (ver coverHandoff). Todo
                    // outro card abre já na escala do levantamento, como
                    // abria na placa de 177dp.
                    val scale = if (shownCoverOnly && !coverHandoff) {
                        HELD_COVER_GROWTH
                    } else {
                        lerp(1f, liftScale, p)
                    }
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, p)
                    translationY = lerp(fromDy, 0f, p)
                    // Quick, because it starts over the very item it copies:
                    // only the plate and shadow arriving are new. Na capa que
                    // espera a foto, é o handed que abre o card: ele só vira
                    // 1 depois que a origem sai do desenho.
                    alpha = if (coverHandoff) handed.value else (p * 3f).coerceIn(0f, 1f)
                } else if (albumExit) {
                    // Saída da página de álbum, o card da capa e a faixa da
                    // tracklist no mesmo ramo: um objeto só. A escala e a
                    // posição andam juntas, na curva do próprio tween, que sai
                    // e chega com velocidade zero. Em p = 0 a cópia está do
                    // tamanho da origem e centrada nela, pixel a pixel, e a
                    // troca de quem aparece (handed) só começa ali.
                    val scale = lerp(1f, liftScale, p)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, p)
                    translationY = lerp(fromDy, 0f, p)
                    alpha = handed.value
                } else {
                    // On the way out the copy lands first and only then
                    // fades, in place over the item it copies: travel runs
                    // on the first stretch of the exit (p 1 → 0.3), and the
                    // fade on the next (0.3 → 0.12) while the scrim lifts
                    // behind it. Fading mid-travel instead dissolved the
                    // copy above the original reappearing beneath it —
                    // two of the item at once. Landed and aligned, the
                    // crossfade is the one place they may overlap unseen.
                    val travel = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    val scale = lerp(1f, liftScale, travel)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, travel)
                    translationY = lerp(fromDy, 0f, travel)
                    alpha = landingCopyAlpha(p)
                }
            }
            menu.placeWithLayer(menuX, menuY) {
                val p = progress.value
                alpha = ((p - 0.1f) / 0.9f).coerceIn(0f, 1f)
                if (!reduceMotion) {
                    // Grows out of the corner nearest the item, and travels
                    // with it.
                    transformOrigin = TransformOrigin(
                        pivotFractionX = if (alignEnd) 1f else 0f,
                        pivotFractionY = if (menuBelow) 0f else 1f,
                    )
                    val scale = lerp(0.55f, 1f, p)
                    scaleX = scale
                    scaleY = scale
                    // Travels with the card: on the way in with the shared
                    // progress, on the way out with the card's own landing,
                    // so the menu never drifts away from the item it left.
                    // Na página de álbum a saída é a entrada ao contrário, no
                    // mesmo p: o painel acompanha o item do primeiro quadro ao
                    // último, em vez de esperar parado até p = 0,3.
                    val travel = if (open || albumExit) p else ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    translationX = lerp(fromDx, 0f, travel)
                    translationY = lerp(fromDy, 0f, travel)
                }
            }
        }
    }
}

/**
 * Quanto do item o card cobre na ENTRADA: cheio a partir de um terço do
 * caminho. Na saída quem responde é heldExitCoverage, logo abaixo.
 */
internal fun heldCoverage(progress: Float): Float =
    ((progress - 0.12f) / 0.18f).coerceIn(0f, 1f)

/**
 * O alfa da cópia na saída de sempre (fora da página de álbum): opaca até o
 * pouso, em p = 0,30, e desbotando até zero em p = 0,12. Era a conta que
 * morava solta dentro do placement do card (760-764); agora ela é lida também
 * pela cobertura, para as duas nunca discordarem.
 */
internal fun landingCopyAlpha(progress: Float): Float {
    val travel = ((progress - 0.3f) / 0.7f).coerceIn(0f, 1f)
    return if (travel > 0f) 1f else ((progress - 0.12f) / 0.18f).coerceIn(0f, 1f)
}

/**
 * Quanto a cópia cobre a origem na SAÍDA: tudo enquanto ela está opaca (no ar
 * ou já pousada), nada a partir do primeiro quadro em que começa a desbotar.
 *
 * É o que tira a piscada. Cópia e origem desbotando juntas deixam um quadro
 * com as duas em torno de meio transparentes, e o que está atrás (a página)
 * aparece por dentro do card - no tema escuro, a capa escurecendo ~25% num
 * quadro só. Com a origem INTEIRA por baixo e a cópia opaca em cima, a troca
 * não muda nada na tela, e o desbote cai sobre um desenho idêntico, no mesmo
 * lugar e no mesmo tamanho.
 */
internal fun heldExitCoverage(copyAlpha: Float): Float =
    if (copyAlpha >= 1f) 1f else 0f

/** Movimento da saída na página de álbum: 170 ms, uma curva só, sem mola. */
private const val ALBUM_EXIT_MOTION_MS = 170
/** #202: a saída na entrega do toque à folha do artista: 130 ms. */
private const val HANDOFF_EXIT_MOTION_MS = 130
/** A troca da cópia pela origem, depois do movimento: 30 ms, dois quadros a
 *  60 Hz. É o menor tempo que garante o mesmo quadro nos dois desenhos. */
private const val ALBUM_EXIT_HANDOFF_MS = 30
private val CARD_RADIUS = 20.dp

/** Abertura do fundo: 260 ms numa curva monótona, sem overshoot. Ajuste só aqui. */
private const val BACKDROP_ENTER_MS = 260
/** Saída do fundo: a mesma curva do card (230 ms), 10 ms mais curta para
 *  o véu nunca ser cortado pela desmontagem do overlay. Ver a seção D. */
private const val BACKDROP_EXIT_MS = 220

// Card levantado da página de álbum. Ajuste só aqui.
/** Quanto o card cresce ao ser levantado: o card inteiro, capa e legenda, na
 *  mesma escala (150dp -> 177dp). Não é só a capa: é a escala do levantamento,
 *  e é ela que volta a 1,00 na saída. */
private val HELD_COVER_GROWTH = 1.18f
/** Canto da capa: o mesmo do card na fileira (10dp), para o canto não pular no
 *  instante da troca. Na escala do levantamento ele aparece com ~11,8dp, que é
 *  o que você vê hoje com o card aberto. */
private val HELD_COVER_RADIUS = 10.dp
/** A mesma sombra que a placa tinha; agora é ela que dá o relevo. */
private val HELD_COVER_ELEVATION = 20.dp
/** Respiro entre a capa e a legenda. */
private val HELD_CAPTION_GAP = 8.dp

/** Sombra atrás da legenda branca do tema escuro; no claro ela não entra. */
private val HELD_CAPTION_SHADOW = Shadow(
    color = Color.Black.copy(alpha = 0.45f),
    offset = Offset(0f, 1f),
    blurRadius = 4f,
)

/**
 * De quem é a cor da legenda do card, por quadro: 0 é a tinta medida contra o
 * fundo desfocado, 1 é a cor do texto da página. O card da página de álbum lê
 * este valor para a legenda trocar de cor junto com o fundo em vez de trocar
 * de um quadro para o outro — ver AlbumCardCaption.
 *
 * Fora do card da página de álbum ninguém fornece nada: o padrão 0 deixa a
 * legenda exatamente como é hoje.
 */
internal val LocalHeldCardHandover = compositionLocalOf<() -> Float> { { 0f } }

/**
 * Em que alfa do fundo a troca de cor começa, e quanto ela leva, também em
 * alfa do fundo. Começa com o fundo ainda forte (0,95) e termina em 0,25, ou
 * seja: a legenda já é a da página antes de a cópia pousar, e a troca da
 * cópia pela origem, no fim, acontece entre dois desenhos idênticos.
 *
 * Como o alfa do fundo anda na curva dele (FastOutSlowIn, 260 ms na entrada e
 * 220 ms na saída), a cor anda nessa mesma curva, sem curva própria.
 * SPAN menor = troca mais rápida; AT maior = a legenda passa mais tempo com a
 * cor da página antes de pousar.
 */
private const val CAPTION_HANDOVER_AT = 0.95f
private const val CAPTION_HANDOVER_SPAN = 0.70f

/** Onde a legenda está entre a tinta medida (0) e a cor da página (1). */
private fun captionHandover(material: Float): Float =
    ((1f - material - (1f - CAPTION_HANDOVER_AT)) / CAPTION_HANDOVER_SPAN).coerceIn(0f, 1f)
/** Piso de largura do menu — ver o item 5. */
private val HELD_MENU_MIN_WIDTH = 200.dp

/**
 * O card que um toque longo levanta na página de álbum: só a capa, um pouco
 * maior do que ela está na seção, e o lançamento nomeado embaixo como legenda
 * solta sobre a cor da página — a caixa em volta recortava o card da seção, e
 * o fundo que ela punha atrás da capa repetia o que a página já era.
 *
 * [tone] é a tinta medida contra o fundo desfocado na abertura. [pageInk] e
 * [pageSubtitle] são as cores do texto do card na fileira: a legenda caminha
 * delas até [tone] conforme o fundo entra (ver AlbumCardCaption), para no
 * pouso os dois desenhos serem o mesmo.
 */
@Composable
internal fun AlbumCardCoverPreview(
    target: BrowseTarget,
    tone: CaptionTone,
    pageInk: Color = tone.ink,
    pageSubtitle: Color = tone.ink.copy(alpha = tone.subtitleAlpha),
) {
    val context = LocalContext.current
    // Sem crossfade: a capa já está no cache de memória, desenhada pela
    // fileira, e o fade de 200 ms do loader aparecia como uma piscada entre
    // o card vazio e a foto. Cortando, ela entra no primeiro quadro.
    val art = remember(target.thumbnailUrl) {
        ImageRequest.Builder(context)
            .data(target.thumbnailUrl.artworkAt(CARD_ART_PX))
            .crossfade(false)
            .build()
    }
    Column(horizontalAlignment = Alignment.Start) {
        AsyncImage(
            model = art,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(HELD_COVER_ELEVATION, RoundedCornerShape(HELD_COVER_RADIUS), clip = false)
                .clip(RoundedCornerShape(HELD_COVER_RADIUS))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.height(HELD_CAPTION_GAP))
        AlbumCardCaption(
            target = target,
            tone = tone,
            pageInk = pageInk,
            pageSubtitle = pageSubtitle,
        )
    }
}

/**
 * A legenda do card levantado: o título e o lançamento, com o véu atrás quando
 * a medida pediu um.
 *
 * Em composable separado de propósito. A troca de cor é lida uma vez por
 * quadro enquanto o fundo entra e sai; se ela morasse no corpo de
 * [AlbumCardCoverPreview], a capa (o AsyncImage) seria recomposta no mesmo
 * compasso e o pedido de imagem andaria junto, quadro a quadro.
 *
 * A troca só existe quando a tinta medida e a cor da página são diferentes: no
 * tema escuro as duas são brancas e aqui nada roda — a legenda é a de sempre.
 */
@Composable
private fun AlbumCardCaption(
    target: BrowseTarget,
    tone: CaptionTone,
    pageInk: Color,
    pageSubtitle: Color,
) {
    val handover = if (tone.ink != pageInk) LocalHeldCardHandover.current.invoke() else 0f
    val ink = lerp(tone.ink, pageInk, handover)
    val subtitleInk = lerp(tone.ink.copy(alpha = tone.subtitleAlpha), pageSubtitle, handover)
    // A sombra anda com a tinta: existe porque no tema escuro o texto está
    // sobre o fundo escuro, e a fileira não tem sombra nenhuma.
    val captionShadow = if (tone.ink.luminance() > 0.5f) {
        HELD_CAPTION_SHADOW.copy(
            color = HELD_CAPTION_SHADOW.color.copy(
                alpha = HELD_CAPTION_SHADOW.color.alpha * (1f - handover),
            ),
        )
    } else {
        null
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = target.title,
            color = ink,
            // O mesmo estilo do título do card na fileira (SectionCard:
            // titleMedium com SemiBold por cima, entrelinha da fonte, uma
            // ou duas linhas). Com o card na escala do levantamento, este
            // texto chega na página no tamanho do texto do card.
            // A sombra vai dentro do estilo: Text não tem parâmetro shadow.
            style = MaterialTheme.typography.titleMedium.copy(shadow = captionShadow),
            fontWeight = FontWeight.SemiBold,
            minLines = 1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (target.subtitle.isNotBlank()) {
            Text(
                text = target.subtitle,
                color = subtitleInk,
                style = MaterialTheme.typography.bodyMedium.copy(shadow = captionShadow),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * O card vivo da tracklist: a faixa que esta tocando, redesenhada como linha
 * de verdade dentro da placa, para o equalizador continuar andando. Fora da
 * faixa atual nada disto e chamado, e o card continua sendo a foto capturada.
 *
 * [releaseCredit] e o credito do lancamento: a linha de album esconde o artista
 * quando ele e o mesmo, e o card tem de esconder igual, senao aparece embaixo
 * do titulo um nome que a linha nao mostra.
 */
@Composable
internal fun AlbumTrackCardPreview(
    song: Song,
    isPlaying: Boolean,
    onBackground: Color,
    onBackgroundVariant: Color,
    accent: Color,
    releaseCredit: String,
    trackNumber: Int? = null,
) {
    val rowSong = remember(song, releaseCredit) {
        val trackArtist = song.artist.trim()
        val releaseArtist = releaseCredit.trim()
        val hiddenArtist = trackArtist.isBlank() ||
            trackArtist.equals("Unknown artist", ignoreCase = true) ||
            (releaseArtist.isNotBlank() && trackArtist.equals(releaseArtist, ignoreCase = true))
        if (hiddenArtist) song.copy(artist = "") else song
    }
    SongRowPreview(
        song = rowSong,
        modifier = Modifier.fillMaxSize(),
        trackNumber = trackNumber,
        // A placa e o realce: a linha entra como a atual, sem pintar fundo.
        isCurrent = true,
        isPlaying = isPlaying,
        searchPlayingStyle = true,
        activeTint = accent,
        subtitleColor = onBackgroundVariant,
        downloadedTint = onBackground,
        showDownloadedMarkAfterTitle = true,
        downloadedMarkIcon = SfIcons.DownloadFill,
        alignAlbumTrackTrailing = true,
        compactAlbumTracklist = true,
        artistMetadataChrome = onBackground == Color.White,
        trackTitleFontWeight = FontWeight.SemiBold,
        trackSubtitleFontWeight = FontWeight.Medium,
        trackNumberFontWeight = FontWeight.Medium,
        reserveAlbumTrackStarSpace = true,
        trackTitleColor = onBackground,
    )
}

private suspend fun PointerInputScope.swallowAll() {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}
