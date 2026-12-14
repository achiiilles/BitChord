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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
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
    actions: @Composable (T) -> Unit,
) {
    val requested = if (item != null && held != null) item to held else null
    var last by remember { mutableStateOf<Pair<T, HeldItem>?>(null) }
    var lastPreview by remember { mutableStateOf<(@Composable (T) -> Unit)?>(null) }
    var lastLivePreview by remember { mutableStateOf<(@Composable (T) -> Boolean)?>(null) }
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
    val captured = albumBackdrop
    val localView = LocalView.current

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
    // A saída da FAIXA da tracklist da página de álbum: a única em que a cópia
    // já pousa do tamanho da linha (escala 1) e em que o cruzamento com ela
    // precisa de tempo. Fora da página de álbum, e no card da capa, nada muda.
    val albumRowExit = albumPageBackground != null && !coverOnly
    val isOpen = rememberUpdatedState(open)
    LaunchedEffect(covered, heldItem, hidesForCapture) {
        if (!hidesForCapture && covered) {
            LongPressOrigin.cover(heldItem.bounds) {
                if (coverOnly && !isOpen.value) cardExitCoverage(progress.value)
                else if (albumRowExit && !isOpen.value) rowExitCoverage(progress.value)
                else heldCoverage(progress.value)
            }
        }
    }
    DisposableEffect(heldItem) {
        onDispose { LongPressOrigin.uncover() }
    }

    LaunchedEffect(open) {
        if (open) {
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
                // zero depois que a foto chega). Na saída ela volta a seguir
                // o progresso, então o pouso continua como está.
                    if (hidesForCapture) {
                        LongPressOrigin.cover(heldItem.bounds) {
                            if (isOpen.value) 1f
                            else if (coverOnly) cardExitCoverage(progress.value)
                            else if (albumRowExit) rowExitCoverage(progress.value)
                            else heldCoverage(progress.value)
                        }
                    }
                withFrameNanos { }
                withFrameNanos { }
                // Um quadro a mais: a escrita da cobertura só vale no desenho
                // do quadro seguinte, e o PixelCopy copia o que a janela tem
                // desenhado. Dois quadros desenhados com a origem fora é o que
                // garante a foto limpa.
                withFrameNanos { }
                captured.begin(localView, capture = !reduceDynamicBlur)
                withTimeoutOrNull(ALBUM_MENU_CAPTURE_WAIT_MS) {
                    snapshotFlow { captured.settled }.first { it }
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
            progress.animateTo(
                0f,
                tween(durationMillis = if (reduceMotion) 110 else 230, easing = FastOutSlowInEasing),
            )
            // O card já pousou de volta no lugar: a origem volta a aparecer.
            LongPressOrigin.uncover()
            last = null
            // Só aqui a foto é solta: até o menu sumir de vez, um outro que
            // abra em cima ainda reaproveita esta.
            captured?.end()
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
    val albumColors = albumPageBackground?.let(::albumIosMenuColors)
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
    val cardPlate = albumPageBackground ?: plate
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
    val isPillRow = with(LocalDensity.current) { heldItem.bounds.height < 76.dp.toPx() } &&
        heldItem.bounds.width > heldItem.bounds.height * 2f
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
    // conteúdo; a decisão de onde o card pousa e de o menu ficar acima ou
    // abaixo é tomada uma vez, com esta altura, para o card e a borda do
    // painel que encosta nele ficarem parados durante a troca.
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
            if (captured != null) {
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
                        if (coverOnly || reduceMotion) {
                            Modifier
                        } else {
                            Modifier.shadow(20.dp, cardShape, clip = false)
                        },
                    )
                    .pointerInput(Unit) {}
                    .then(
                        if (coverOnly) {
                            Modifier
                        } else {
                            Modifier
                                .clip(cardShape)
                                .background(cardPlate)
                                .border(cardHairlineWidth, cardHairline, cardShape)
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
                        if (coverOnly) {
                            Modifier
                        } else {
                            Modifier.padding(if (isPillRow) pillPlatePadding else platePadding)
                        },
                    ),
            ) {
                val renderPreview = if (requested != null) preview else lastPreview
                if (renderPreview != null) {
                    renderPreview(menuItem)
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
                                contentScale = if (albumRowExit && isPillRow) {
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
                        fillOverride = albumPageBackground ?: plate,
                        rimOverride = albumColors?.rim ?: hairline,
                        rimWidthOverride = albumColors?.rimWidth ?: GLASS_EDGE_WIDTH,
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
                    CompositionLocalProvider(LocalIosMenuColors provides albumColors) {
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
        // The bottom edge gets extra room — on tall items only: a video
        // card's caption lines can run a few pixels past the bounds its
        // thumbnail reported, and a plate ending exactly there slices
        // through the artist line. A single track row stays thin, at the
        // tracklist's own spacing.
        val videoWithoutCaptionOnAlbum = albumPageBackground != null &&
            (menuItem as? Song)?.let {
                it.isVideo && it.artist.isNullOrBlank()
            } == true
        val padBottom = if (
            heldItem.bounds.height.roundToInt() > 76.dp.roundToPx() &&
            !videoWithoutCaptionOnAlbum
        ) {
            pad + 10.dp.roundToPx()
        } else {
            pad
        }
        val top = insets.getTop(this) + 8.dp.roundToPx()
        val bottom = (
            height -
                insets.getBottom(this) -
                8.dp.roundToPx() -
                bottomClearance.roundToPx()
            ).coerceAtLeast(top)

        val backdrop = measurables[0].measure(Constraints.fixed(width, height))

        // The held item, in this layout's own coordinates.
        val itemBounds = heldItem.bounds.translate(-overlayOffset)
        // A placa vai no tamanho do item, para em repouso a imagem nela ser
        // pixel a pixel o que foi segurado. O card de lançamento da página de
        // álbum é o único que não é placa: a capa sozinha, crescida, com a
        // legenda embaixo — por isso é medido em vez de fixado, já que a
        // altura passa a ser a capa mais as linhas da legenda.
        val coverW = (itemBounds.width * HELD_COVER_GROWTH).roundToInt().coerceAtLeast(1)
        val plateW = if (coverOnly) {
            coverW
        } else {
            (itemBounds.width.roundToInt() + pad * 2).coerceAtLeast(1)
        }
        val card = if (coverOnly) {
            measurables[1].measure(
                Constraints(
                    minWidth = plateW,
                    maxWidth = plateW,
                    maxHeight = (bottom - top).coerceAtLeast(0),
                ),
            )
        } else {
            val plateH = (itemBounds.height.roundToInt() + pad + padBottom).coerceAtLeast(1)
            measurables[1].measure(Constraints.fixed(plateW, plateH))
        }
        val plateH = card.height
        val liftScale = ((width - margin * 2f) / plateW).coerceAtMost(1f)
        // Onde a cópia pousa: na largura do card da fileira, não na da placa. No
        // card da página de álbum a placa é a capa crescida (HELD_COVER_GROWTH),
        // então para voltar ao lugar exato esses 18% têm de descer na saída.
        val landScale = (itemBounds.width / plateW).coerceIn(0f, 1f)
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
        // A troca de página do menu da faixa muda a altura do painel. A
        // decisão usa a altura da abertura: o card não pula de canto e a borda
        // do painel que encosta nele não se mexe enquanto o resto encolhe.
        // Fora da página de álbum nada é guardado e o caminho é o de hoje.
        if (albumPageBackground != null && openedMenuHeight[0] == 0) {
            openedMenuHeight[0] = menu.height
        }
        val placementH = if (albumPageBackground != null) openedMenuHeight[0] else menu.height
        val menuBelow: Boolean
        when {
            visualTop + visualH + gap + placementH <= bottom -> menuBelow = true
            visualTop - gap - placementH >= top -> menuBelow = false
            else -> {
                menuBelow = true
                visualTop = (bottom - placementH - gap - visualH).coerceAtLeast(top.toFloat())
            }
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
        val contentInset = if (coverOnly) 0 else (pad * liftScale).roundToInt()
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
                    val scale = lerp(1f, liftScale, p)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, p)
                    translationY = lerp(fromDy, 0f, p)
                    // Quick, because it starts over the very item it copies:
                    // only the plate and shadow arriving are new.
                    alpha = (p * 3f).coerceIn(0f, 1f)
                } else if (coverOnly) {
                    // Saída do card da página de álbum: uma peça só, do
                    // começo ao fim dos 230 ms. O card desce inteiro (acelera
                    // e freia, sem a emenda em p = 0.3), a escala chega na
                    // largura do card na fileira - os 18% da capa levantada
                    // descem com a origem ainda escondida - e só no último
                    // trecho a cópia desbota, cruzando com a origem que volta
                    // na mesma curva (cardExitCoverage). A entrada continua
                    // idêntica, no ramo de cima.
                    val land = p.coerceIn(0f, 1f)
                    val scale = lerp(landScale, liftScale, land)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, land)
                    translationY = lerp(fromDy, 0f, land)
                    alpha = cardExitCoverage(land)
                } else if (albumRowExit) {
                    // Saída da faixa da tracklist da página de álbum: uma
                    // curva só. A cópia volta para a linha com freada de
                    // verdade - land x land percorre a distância e chega com
                    // velocidade zero, sem a emenda em p = 0.3 -, e no último
                    // trecho ela desbota enquanto a origem volta na mesma curva
                    // (rowExitCoverage). O cruzamento passa de 36 ms para os
                    // 127 ms que faltam, e em p = 0 só a linha está na tela.
                    val land = ((p - ROW_EXIT_CROSS_AT) / (1f - ROW_EXIT_CROSS_AT))
                        .coerceIn(0f, 1f)
                    val travel = land * land
                    val scale = lerp(1f, liftScale, travel)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(fromDx, 0f, travel)
                    translationY = lerp(fromDy, 0f, travel)
                    alpha = rowExitCoverage(p)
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
                    alpha = if (travel > 0f) {
                        1f
                    } else {
                        ((p - 0.12f) / 0.18f).coerceIn(0f, 1f)
                    }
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
                    val travel = if (open) p else ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    translationX = lerp(fromDx, 0f, travel)
                    translationY = lerp(fromDy, 0f, travel)
                }
            }
        }
    }
}

/**
 * Quanto do item o card cobre: cheio a partir de um terço do caminho, e
 * desbotando só depois do pouso, na saída, no mesmo ponto em que a cópia
 * começa a desbotar (ver o placement do card). Assim o item de origem
 * volta exatamente quando o card pousa em cima dele.
 */
internal fun heldCoverage(progress: Float): Float =
    ((progress - 0.12f) / 0.18f).coerceIn(0f, 1f)

/**
 * Alfa da cópia e cobertura da origem na saída do card da página de álbum:
 * cheio até o último [CARD_EXIT_FADE_FROM] do progresso, zero quando ele
 * pousa. As duas pontas usam esta mesma função, então a cópia e a origem
 * trocam no mesmo quadro - é o cruzamento que faltava.
 */
internal fun cardExitCoverage(progress: Float): Float =
    (progress / CARD_EXIT_FADE_FROM).coerceIn(0f, 1f)

/**
 * Alfa da cópia e cobertura da origem na saída da FAIXA da tracklist da página
 * de álbum: cheio enquanto ela viaja, zero quando encosta na linha. As duas
 * pontas usam esta mesma função, então a cópia e a linha trocam no mesmo
 * quadro, e a soma das duas é 1 em todo quadro: não há escurecida no meio nem
 * duas na tela no fim.
 */
internal fun rowExitCoverage(progress: Float): Float =
    (progress / ROW_EXIT_CROSS_AT).coerceIn(0f, 1f)

/** Ajuste só aqui: fração final do progresso em que a cópia do card desbota. */
private const val CARD_EXIT_FADE_FROM = 0.14f
/** Ajuste só aqui: onde a cópia da faixa encosta na linha e começa o
 *  cruzamento. 0.30 = os mesmos 103 ms da viagem de hoje. */
private const val ROW_EXIT_CROSS_AT = 0.30f
private val CARD_RADIUS = 20.dp

/** Abertura do fundo: 260 ms numa curva monótona, sem overshoot. Ajuste só aqui. */
private const val BACKDROP_ENTER_MS = 260
/** Saída do fundo: a mesma curva do card (230 ms), 10 ms mais curta para
 *  o véu nunca ser cortado pela desmontagem do overlay. Ver a seção D. */
private const val BACKDROP_EXIT_MS = 220

// Card levantado da página de álbum. Ajuste só aqui.
/** Quanto a capa cresce sobre a largura do card na seção: 150dp → ~177dp. */
private val HELD_COVER_GROWTH = 1.18f
/** Canto da capa: hoje é 14dp (CARD_RADIUS 20 − platePadding 6). */
private val HELD_COVER_RADIUS = 8.dp
/** A mesma sombra que a placa tinha; agora é ela que dá o relevo. */
private val HELD_COVER_ELEVATION = 20.dp
/** Respiro entre a capa e a legenda. */
private val HELD_CAPTION_GAP = 8.dp
/** Título: 13sp semibold. */
private val HELD_CAPTION_TITLE_SIZE = 13.sp
private val HELD_CAPTION_TITLE_LINE = 17.sp
/** Subtítulo: 12sp. No escuro, 65% do branco; no claro, a cor secundária da paleta. */
private val HELD_CAPTION_SUBTITLE_SIZE = 12.sp
private val HELD_CAPTION_SUBTITLE_LINE = 16.sp
private const val HELD_CAPTION_SUBTITLE_ALPHA = 0.65f

/** Sombra atrás da legenda branca do tema escuro; no claro ela não entra. */
private val HELD_CAPTION_SHADOW = Shadow(
    color = Color.Black.copy(alpha = 0.45f),
    offset = Offset(0f, 1f),
    blurRadius = 4f,
)

/**
 * Véu claro atrás da legenda, no tema claro. Vem do `elevated` da paleta (a
 * mesma cor dos chips da página) e existe porque a página clara de uma capa
 * com cor é de meia-luz: preto direto sobre ela dá 5,5:1 no título e 3,6:1 no
 * subtítulo. Com o véu o título vai a 8,1:1 e o subtítulo a 5,5:1, e numa capa
 * neutra ele é quase invisível. Ajuste só aqui.
 */
private const val HELD_CAPTION_VEIL_ALPHA = 0.62f
/** Sangria do véu acima e abaixo das duas linhas. */
private val HELD_CAPTION_VEIL_BLEED = 3.dp
/** Canto do véu: o mesmo da capa. */
private val HELD_CAPTION_VEIL_RADIUS = 8.dp
/** Piso de largura do menu — ver o item 5. */
private val HELD_MENU_MIN_WIDTH = 200.dp

/**
 * O card que um toque longo levanta na página de álbum: só a capa, um pouco
 * maior do que ela está na seção, e o lançamento nomeado embaixo como legenda
 * solta sobre a cor da página — a caixa em volta recortava o card da seção, e
 * o fundo que ela punha atrás da capa repetia o que a página já era.
 *
 * [contentColor] vem da paleta da página: branco sobre o fundo escuro que ela
 * gera, escuro quando o álbum clareia a página.
 */
@Composable
internal fun AlbumCardCoverPreview(
    target: BrowseTarget,
    contentColor: Color = Color.White,
    /** Cor secundária do subtítulo. Null mantém o branco/preto a 65%. */
    pageSecondary: Color? = null,
    /** Cor do véu atrás do texto. Null não desenha véu (tema escuro). */
    pageElevated: Color? = null,
) {
    val secondaryColor = pageSecondary ?: contentColor.copy(alpha = HELD_CAPTION_SUBTITLE_ALPHA)
    val veil = pageElevated?.copy(alpha = HELD_CAPTION_VEIL_ALPHA)
    // Sobre um chão claro a sombra preta só engrossa a letra: ela fica no escuro.
    val captionShadow = if (veil == null) HELD_CAPTION_SHADOW else null
    Column(horizontalAlignment = Alignment.Start) {
        AsyncImage(
            model = target.thumbnailUrl.artworkAt(CARD_ART_PX),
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
        // A legenda ganha uma coluna própria só para o véu poder ser desenhado
        // atrás dela sem mexer na medida nem no alinhamento do texto.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val color = veil ?: return@drawBehind
                    val bleed = HELD_CAPTION_VEIL_BLEED.toPx()
                    val radius = HELD_CAPTION_VEIL_RADIUS.toPx()
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(0f, -bleed),
                        size = Size(size.width, size.height + bleed * 2f),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                },
        ) {
            Text(
                text = target.title,
                color = contentColor,
                style = TextStyle(
                    fontSize = HELD_CAPTION_TITLE_SIZE,
                    lineHeight = HELD_CAPTION_TITLE_LINE,
                    fontWeight = FontWeight.SemiBold,
                    shadow = captionShadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (target.subtitle.isNotBlank()) {
                Text(
                    text = target.subtitle,
                    color = secondaryColor,
                    style = TextStyle(
                        fontSize = HELD_CAPTION_SUBTITLE_SIZE,
                        lineHeight = HELD_CAPTION_SUBTITLE_LINE,
                        shadow = captionShadow,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
