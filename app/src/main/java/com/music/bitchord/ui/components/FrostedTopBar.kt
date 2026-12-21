package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.music.bitchord.ui.icons.SfIcons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import com.music.bitchord.R
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.theme.stableStatusBarInsets
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Constraints
import com.music.bitchord.ui.graphics.smootherStep
import com.music.bitchord.ui.screens.ABOUT_GUTTER
import com.music.bitchord.ui.screens.AlbumTitleAnchor

/**
 * The bar's own height, above whatever inset it is sitting under.
 *
 * The single source of truth for it: the bar lays itself out to this, and
 * everything that has to clear the bar — page content padding, either top
 * backdrop, fixed headers that sit directly beneath it — measures from here
 * rather than from a copy of the number.
 */
val TopBarContentHeight = 52.dp

/**
 * The breathing room between the bar's bottom edge and the first thing under
 * it, so content rests below the glass instead of against it.
 */
val TopBarContentGap = 12.dp

/**
 * Altura da barra das telas que vêm da página de álbum — a página do álbum,
 * Informações do álbum, Sobre a faixa e o editor da faixa.
 */
val ArtworkTopBarContentHeight = 56.dp

/** Folga entre essa barra e o conteúdo dessas telas. */
val ArtworkTopBarContentGap = 16.dp

/**
 * How much of each end of the bar is spoken for, so a long title truncates
 * instead of running under what sits there.
 *
 * Only ever consumed through the larger of the two — see the title's padding.
 * They are kept apart rather than collapsed into one number because they
 * describe two different things, and the wordmark is the one that changes when
 * the logo or the Dev badge does.
 */
private val BackInset = 54.dp
private val WordmarkInset = 96.dp
private val ActionsInset = 56.dp

/** Between a filling accessory and the actions pill. */
private val ACCESSORY_GAP = 8.dp

/** What the leading end of the bar needs: a back button, or the wordmark. */
private fun leadingInset(hasBack: Boolean): Dp = if (hasBack) BackInset else WordmarkInset

/**
 * How far down the window the bar actually ends: the status bar inset it is
 * pinned under, plus its own height.
 *
 * This has to be read at composition rather than baked in as a constant — the
 * inset is a property of the device and of the window, not of the app. A phone
 * with a cutout, one without, and a freeform window with no status bar at all
 * are all different numbers, and a fixed guess is wrong on all but one of them:
 * too tight and content is clipped under the bar, too loose and every page
 * opens on a band of empty space.
 *
 * The inset is read whether the status bar is showing or not: the player can
 * hide it while it is open, and every page under the player would otherwise
 * slide up into the space it left behind.
 */
@Composable
fun topBarHeight(): Dp =
    stableStatusBarInsets().asPaddingValues().calculateTopPadding() + TopBarContentHeight

/**
 * Where page content should start: clear of the bar, plus [TopBarContentGap].
 */
@Composable
fun topBarContentPadding(): Dp = topBarHeight() + TopBarContentGap

/** Topo do conteúdo das telas que vêm da página de álbum: barra de 56dp + 16dp. */
@Composable
fun artworkTopBarContentPadding(): Dp =
    stableStatusBarInsets().asPaddingValues().calculateTopPadding() +
        ArtworkTopBarContentHeight + ArtworkTopBarContentGap

/**
 * The top bar's content — title, back affordance, actions — over no blur of its
 * own.
 *
 * The app mounts it with [transparentBackdrop] and [artworkPageChrome] on every
 * page, in either material: no full-width pane, just floating circles over the
 * shared top gradient — liquid glass when that is on, the navbar's blur when it
 * is not. The bounded-pane path ([TopBarBlur] underneath, lower hairline, solid
 * fill under Reduce dynamic blur) is kept for previews only.
 *
 * Apple Music behaviour: the big in-list header owns the title at rest;
 * once the list scrolls, the small centered title fades in.
 */
@Composable
fun FrostedTopBar(
    title: String,
    // A lambda, not a value: this flips as a feed leaves its very top, and
    // reading it in the caller would recompose the whole app on that frame of
    // the scroll.
    scrolled: () -> Boolean,
    modifier: Modifier = Modifier,
    /** Leaves the whole bar transparent so the page's own top gradient is the backdrop. */
    transparentBackdrop: Boolean = false,
    /** Circular back surface and no collapsing title, for artwork-led pages. */
    artworkPageChrome: Boolean = false,
    /** Source sampled by floating top-bar surfaces when liquid glass is off. */
    backButtonHazeState: HazeState? = null,
    backButtonWithoutSurface: Boolean = false,
    /** Cor do círculo atrás dos ícones soltos; Unspecified não desenha círculo. */
    iconCircleColor: Color = Color.Unspecified,
    /** 0 com a página no topo, 1 depois da faixa de rolagem. */
    iconCircleProgress: () -> Float = { 1f },
    trailingTitle: String? = null,
    onBack: (() -> Unit)? = null,
    refreshing: Boolean = false,
    // A lambda, not a value: the drag changes every frame, and reading it in
    // the caller would recompose the whole app on each one.
    pullFraction: () -> Float = { 0f },
    /**
     * Desenha o disco de atualizar sob a borda da barra. Desligado numa página
     * que atualiza sem indicador (a do álbum). O padrão é ligado: as outras
     * chamadas não passam nada e continuam idênticas.
     */
    showRefreshPuck: Boolean = true,
    /**
     * A page control filling the bar from the leading gutter to [actions] — the
     * Search tab's field — set on a pill of its own; see [AccessoryPill].
     * Root tabs have no back button there for it to collide with.
     */
    accessory: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val useFloatingChrome = artworkPageChrome ||
        (LocalLiquidGlassEnabled.current && isGlassSupported())
    val titleAlpha by animateFloatAsState(
        targetValue = if (scrolled() || trailingTitle != null) 1f else 0f,
        animationSpec = tween(220),
        label = "topBarTitleAlpha",
    )
    // Every bounded bar uses the same hairline, whether its pane is blurred or
    // solid. A transparent artwork page has no pane edge for a line to mark.
    val dividerColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.outline.copy(
            alpha = when {
                transparentBackdrop -> 0f
                else -> 0.6f
            },
        ),
        animationSpec = tween(220),
        label = "topBarDivider",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (reduceDynamicBlur && !transparentBackdrop) {
                    Modifier.background(MaterialTheme.colorScheme.surface)
                } else Modifier,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(stableStatusBarInsets())
                .height(TopBarContentHeight),
        ) {
            /* Temporarily hidden: keep the scrolling center-title implementation
             * intact so it can be restored without rebuilding its transitions.
             *
            // Artwork pages keep their large in-page heading and never create a
            // duplicate title in the status bar, including in accessibility.
            if (!artworkPageChrome) {
                AnimatedContent(
                    targetState = trailingTitle,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(260)) + slideInHorizontally(animationSpec = tween(260)) { it / 3 }) togetherWith
                            (fadeOut(animationSpec = tween(200)) + slideOutHorizontally(animationSpec = tween(200)) { -it / 3 })
                    },
                    label = "topBarTitleAnimation",
                    modifier = Modifier
                        .align(Alignment.Center)
                        // Reserve room for whatever flanks the title — and reserve
                        // the *same* room on both sides. Equal is the whole point:
                        // the title is centered within this padded box, so an inset
                        // that differs end to end moves it off the bar's centre by
                        // half that difference. Reserving what each side actually
                        // needs (96dp for the wordmark, 56dp for the actions) put
                        // every root tab's title 20dp right of centre, which is
                        // visible against a status bar clock that is not.
                        .padding(horizontal = max(leadingInset(onBack != null), ActionsInset))
                        .fillMaxWidth()
                        .graphicsLayer { alpha = titleAlpha },
                ) { trailing ->
                    if (trailing != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = trailing,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    } else {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
             */
            // On a pushed page the back affordance is always visible, since
            // there is no large in-list header to fall back on.
            if (onBack != null) {
                if (useFloatingChrome) {
                    ArtworkPageBackButton(
                        onClick = onBack,
                        hazeState = backButtonHazeState,
                        showSurface = !backButtonWithoutSurface,
                        circleColor = iconCircleColor,
                        circleProgress = iconCircleProgress,
                        // The surface edge aligns with the floating navbar. The
                        // padding belongs outside the circle; its icon remains
                        // centred in the same 44dp control in every material.
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = BAR_GUTTER),
                    )
                } else {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                    ) {
                        Icon(
                            SfIcons.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            // No wordmark at the leading end: the root tabs carry it above
            // their large heading instead (LargePageTitle in :sharedUi).
            // The accessory takes everything from the leading gutter up to the
            // actions, which keep their own width at the trailing end.
            val edge = if (useFloatingChrome) BAR_GUTTER else 4.dp
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .then(if (accessory != null) Modifier.fillMaxWidth().padding(start = edge) else Modifier)
                    // The page's gutter (the navbar keeps Apple's wider one);
                    // the pill's inset below is internal padding around the
                    // icons, not extra margin.
                    .padding(end = if (backButtonWithoutSurface) PAGE_GUTTER + 6.dp else edge),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (accessory != null) {
                    Box(Modifier.weight(1f)) {
                        AccessoryPill(content = accessory)
                    }
                    Spacer(Modifier.width(ACCESSORY_GAP))
                }
                if (useFloatingChrome && backButtonWithoutSurface) {
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides TOP_CONTROL_SIZE) {
                        actions()
                    }
                } else if (useFloatingChrome) {
                    ArtworkPageActions(hazeState = backButtonHazeState, content = actions)
                } else {
                    actions()
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
        if (showRefreshPuck) {
            RefreshPuck(refreshing = refreshing, pullFraction = pullFraction)
        }
    }
}

/** A ação à direita da barra das telas que vêm da página de álbum. */
enum class ArtworkTopBarAction { More, Edit, Save }

/**
 * A barra do topo das telas que vêm da página de álbum: voltar à esquerda e
 * uma ação à direita, sem título central (as páginas têm o título grande logo
 * abaixo). Barra de 56dp, alvos de 48dp, glifos de 24dp com traço de 2dp, e o
 * traço desenhado — não a caixa — encostando na margem de 22dp do conteúdo.
 *
 * O círculo atrás dos ícones ao rolar é o [ArtworkTopBarCircle]: 40dp centrado
 * em cada alvo de 48dp, e o material segue o [PageBarPaint] (o círculo liso de
 * hoje no 11 e abaixo, desfoque com o tom da página no 12+ sem vidro líquido,
 * e vidro líquido puro no 12+ com o vidro ligado).
 *
 * [action] null deixa só o voltar; [actionSaving] troca o glifo do check pelo
 * anel de 18dp; [actionEnabled] false apaga o check com [inactiveActionColor];
 * [extraActions] fica à esquerda da ação principal, no alvo de 44dp de antes
 * (o botão de download da barra).
 */
@Composable
fun ArtworkTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    action: ArtworkTopBarAction? = null,
    onAction: () -> Unit = {},
    actionDescription: String? = null,
    actionEnabled: Boolean = true,
    actionSaving: Boolean = false,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    inactiveActionColor: Color = contentColor.copy(alpha = 0.38f),
    circleColor: Color = Color.Unspecified,
    circleProgress: () -> Float = { 0f },
    hazeState: HazeState? = null,
    actionModifier: Modifier = Modifier,
    refreshing: Boolean = false,
    pullFraction: () -> Float = { 0f },
    showRefreshPuck: Boolean = true,
    extraActions: (@Composable () -> Unit)? = null,
    /**
     * Página do álbum (#118): chevron e ⋮ com a leitura óptica nivelada em
     * torno da capa centrada (ver os três ARTWORK_*_ALBUM). Falso mantém as
     * outras telas de arte idênticas.
     */
    albumOpticalBalance: Boolean = false,
    /**
     * #220: leitura óptica do círculo do voltar na página do álbum: só o
     * círculo anda [ARTWORK_BACK_CIRCLE_INWARD] para dentro, sem mexer no
     * chevron. Falso mantém Informações, editor e as outras telas iguais.
     */
    albumBackCircleInward: Boolean = false,
    /**
     * Opacidade do tom no modo Solid quando não vem [solidCircleColor]. Null
     * mantém o 0,40. Não afeta BlurTint nem LiquidGlass.
     */
    solidCircleAlpha: Float? = null,
    /**
     * Página do álbum (#161): preenchimento do círculo no modo Solid, a mesma
     * cor do mini player e da barra de baixo ([PageBarColors.container], opaca).
     * Null mantém a cor da página com [solidCircleAlpha]. Não afeta BlurTint
     * nem LiquidGlass.
     */
    solidCircleColor: Color? = null,
    /** Fio em volta do círculo; Unspecified/0dp = sem fio (padrão das outras telas). */
    circleEdgeColor: Color = Color.Unspecified,
    circleEdgeWidth: Dp = 0.dp,
    /**
     * #200: o véu da barra da página do álbum, preso à rolagem. Null mantém
     * a barra das outras telas (Informações, editor, playlist, artista)
     * exatamente como hoje.
     */
    barVeilColors: PageBarColors? = null,
    /**
     * #200: 0 no topo (só os círculos), 1 depois da rampa do véu. Lido no
     * graphicsLayer do véu; rolar não recompõe a barra. Null desliga.
     */
    barVeilProgress: (() -> Float)? = null,
    /**
     * #207: o título da página do álbum numa peça só (AlbumMorphTitle). Entra
     * depois do véu e antes dos círculos: por cima do degradê, por baixo dos
     * botões. Null mantém as outras telas idênticas (a barra segue sem título,
     * como no #93/#174).
     */
    morphTitle: (@Composable () -> Unit)? = null,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val useLiquidGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val activeColor = if (useLiquidGlass && !reduceDynamicBlur) {
        glassContentColor()
    } else {
        contentColor
    }
    val resolvedSolidAlpha = solidCircleAlpha ?: ICON_CIRCLE_ALPHA
    // #207: com o véu em degradê (que cai 28dp abaixo da barra) ou o título
    // que caminha, a caixa da barra ocupa a tela para o desenho não ser
    // clipado pelo AnimatedContent; sem nenhum dos dois nada muda.
    val fullScreenOverlay = morphTitle != null ||
        (barVeilProgress != null && barVeilColors != null)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (fullScreenOverlay) Modifier.fillMaxSize() else Modifier),
    ) {
        // #200/#207: o véu entra primeiro, atrás de tudo (os círculos e o
        // título). O degradê dele agora desce até a página.
        if (barVeilProgress != null && barVeilColors != null) {
            ArtworkBarVeil(
                colors = barVeilColors,
                progress = barVeilProgress,
                hazeState = hazeState,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
        // #207: o título único fica entre o véu e os círculos.
        if (morphTitle != null) {
            morphTitle()
        }
        Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(stableStatusBarInsets())
                .height(ArtworkTopBarContentHeight),
        ) {
            ArtworkTopBarButton(
                onClick = onBack,
                contentDescription = stringResource(R.string.back),
                icon = SfIcons.AlbumChevronBack,
                tint = activeColor,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = BAR_GUTTER)
                    .offset(
                        x = if (albumOpticalBalance) {
                            ARTWORK_BACK_OFFSET_ALBUM
                        } else {
                            ARTWORK_BACK_OFFSET
                        },
                    ),
                circleColor = circleColor,
                circleProgress = circleProgress,
                hazeState = hazeState,
                solidCircleAlpha = resolvedSolidAlpha,
                solidColor = solidCircleColor,
                circleEdgeColor = circleEdgeColor,
                circleEdgeWidth = circleEdgeWidth,
                circleOffsetX = if (albumBackCircleInward) {
                    ARTWORK_BACK_CIRCLE_INWARD
                } else {
                    0.dp
                },
            )
            if (action != null || extraActions != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = ARTWORK_CONTENT_GUTTER),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (extraActions != null) {
                        CompositionLocalProvider(
                            LocalMinimumInteractiveComponentSize provides TOP_CONTROL_SIZE,
                        ) {
                            extraActions()
                        }
                    }
                    if (action != null) {
                        val icon = when (action) {
                            ArtworkTopBarAction.More -> SfIcons.AlbumMoreHoriz
                            ArtworkTopBarAction.Edit -> SfIcons.AlbumPencil
                            ArtworkTopBarAction.Save -> SfIcons.AlbumCheck
                        }
                        val edgeOffset = when (action) {
                            ArtworkTopBarAction.More -> if (albumOpticalBalance) {
                                ARTWORK_MORE_OFFSET_ALBUM
                            } else {
                                ARTWORK_MORE_OFFSET
                            }
                            ArtworkTopBarAction.Edit -> if (albumOpticalBalance) {
                                ARTWORK_MORE_OFFSET_ALBUM
                            } else {
                                ARTWORK_PENCIL_OFFSET
                            }
                            ArtworkTopBarAction.Save -> if (albumOpticalBalance) {
                                ARTWORK_MORE_OFFSET_ALBUM
                            } else {
                                ARTWORK_CHECK_OFFSET
                            }
                        }
                        ArtworkTopBarButton(
                            onClick = onAction,
                            contentDescription = actionDescription,
                            icon = icon,
                            tint = if (actionEnabled || actionSaving) {
                                activeColor
                            } else {
                                inactiveActionColor
                            },
                            enabled = actionEnabled,
                            saving = actionSaving,
                            modifier = Modifier.offset(x = edgeOffset),
                            buttonModifier = actionModifier,
                            circleColor = circleColor,
                            circleProgress = circleProgress,
                            hazeState = hazeState,
                            solidCircleAlpha = resolvedSolidAlpha,
                            solidColor = solidCircleColor,
                            circleEdgeColor = circleEdgeColor,
                            circleEdgeWidth = circleEdgeWidth,
                        )
                    }
                }
            }
        }
        if (showRefreshPuck) {
            RefreshPuck(refreshing = refreshing, pullFraction = pullFraction)
        }
        }
    }
}

/**
 * #200/#207: o véu da barra da página do álbum, preso ao rolar: 0 no topo (só
 * os círculos) até 1 em [ALBUM_BAR_VEIL_RAMP] de rolagem. Em vez do painel
 * reto com fio embaixo do #200, é um degradê: cheio atrás da status bar e dos
 * círculos (até status + 44dp), morrendo em smootherStep até zero 28dp abaixo
 * da barra, já na página — sem fio, sem borda, sem degrau de baixo. O material
 * de cada modo é o mesmo (Solid: o contêiner da página; BlurTint: Haze +
 * contêiner a 0,32; LiquidGlass: o vidro), e os três passam pela mesma máscara
 * DstIn que apaga a base. Com Reduzir animação o material vira Solid (só o
 * fade preso à rolagem). A opacidade é lida no graphicsLayer: rolar não
 * recompõe a barra.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun ArtworkBarVeil(
    colors: PageBarColors,
    progress: () -> Float,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
) {
    val visible by remember(progress) { derivedStateOf { progress() > 0f } }
    if (!visible) return
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val mode = if (reduceAnimation) PageBarPaint.Solid else colors.paint
    val density = LocalDensity.current
    val statusTop = stableStatusBarInsets().asPaddingValues().calculateTopPadding()
    val fullUntil = statusTop + ARTWORK_BAR_VEIL_FULL_UNTIL
    val veilHeight = statusTop + ArtworkTopBarContentHeight + ARTWORK_BAR_VEIL_TAIL
    val veilHeightPx = with(density) { veilHeight.roundToPx() }
    val fullUntilPx = with(density) { fullUntil.roundToPx() }
        .coerceIn(0, veilHeightPx)
    val maskBrush = remember(fullUntilPx, veilHeightPx) {
        val h = veilHeightPx.toFloat().coerceAtLeast(1f)
        val full = (fullUntilPx / h).coerceIn(0f, 1f)
        Brush.verticalGradient(
            colorStops = Array(ARTWORK_BAR_VEIL_FADE_STOPS + 2) { index ->
                when (index) {
                    0 -> 0f to Color.White
                    1 -> full to Color.White
                    else -> {
                        val t = (index - 1) / ARTWORK_BAR_VEIL_FADE_STOPS.toFloat()
                        val y = fullUntilPx + (veilHeightPx - fullUntilPx) * t
                        (y / h).coerceIn(0f, 1f) to Color.White.copy(alpha = 1f - smootherStep(t))
                    }
                }
            },
            startY = 0f,
            endY = h,
        )
    }
    Box(
        modifier = modifier.layout { measurable, constraints ->
            val width = constraints.maxWidth
            val placeable = measurable.measure(
                Constraints(
                    minWidth = width,
                    maxWidth = width,
                    minHeight = veilHeightPx,
                    maxHeight = veilHeightPx,
                ),
            )
            // Relata altura zero: o véu não muda a altura da barra; só desenha
            // a cauda de 28dp por cima da página.
            layout(width, 0) { placeable.place(0, 0) }
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(veilHeight)
                .graphicsLayer {
                    // #268: duas passadas de smootherStep: começa bem
                    // devagar e só fica cheio quando o título chega à barra.
                    val veilT = progress().coerceIn(0f, 1f)
                    val veilEased = smootherStep(veilT)
                    alpha = veilEased * veilEased
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                },
        ) {
            when (mode) {
                PageBarPaint.Solid -> Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colors.container),
                )
                PageBarPaint.BlurTint -> Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (hazeState != null) {
                                Modifier.optimizedHazeEffect(
                                    state = hazeState,
                                    style = pageGlassFrost(MaterialTheme.colorScheme.surface),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .background(colors.container.copy(alpha = PAGE_BAR_BLUR_TINT_ALPHA)),
                )
                PageBarPaint.LiquidGlass -> Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(ARTWORK_BAR_VEIL_SHAPE)
                        .liquidGlass(shape = ARTWORK_BAR_VEIL_SHAPE),
                )
            }
        }
    }
}

/** #268: sólido até aqui a partir do topo da barra (status + 24dp = logo
 *  acima do meio dos botões de 48dp, que caem em 28dp). */
private val ARTWORK_BAR_VEIL_FULL_UNTIL = 24.dp

/** #268: sem cauda abaixo da barra; o fade (32dp) zera no pé dela. */
private val ARTWORK_BAR_VEIL_TAIL = 0.dp

/** #207: passos do degradê em smootherStep, para não bandear no escuro. */
private const val ARTWORK_BAR_VEIL_FADE_STOPS = 12

/** #200: a barra é um retângulo; o LiquidGlass pede CornerBasedShape. */
private val ARTWORK_BAR_VEIL_SHAPE = RoundedCornerShape(0.dp)
/** #207: corpo final do título na barra (o mesmo 17sp do #199). */
private const val ALBUM_MORPH_TITLE_END_SP = 17f

/** #254: piso legível de título curto na barra (ex.: "Sticky"): só quando cabe
 *  na largura da barra; título longo segue nos 17sp acima. */
private const val ALBUM_MORPH_TITLE_SHORT_END_SP = 20f

/** #207: entrelinha final do título na barra (a mesma 22sp do #199). */
private const val ALBUM_MORPH_LINE_END_SP = 22f

/**
 * #236: faixa de rolagem em que o título vai do cabeçalho até pousar na
 * barra, depois que o topo encosta no pé dela. Antes era a própria altura do
 * título (36-80dp); 180dp (o mesmo número do ALBUM_BAR_VEIL_RAMP) deixa o ir
 * e voltar progressivo, numa curva só e reversível.
 */
private val ALBUM_MORPH_DISTANCE = 180.dp

/** #254: a partir desta fração o bloco de 2 linhas já está chegando na barra
 *  e só então faz o fade discreto para a linha compacta com "…". */
private const val ALBUM_MORPH_FADE_START = 0.72f

/**
 * #254: a curva do "+" que cresce no arrasto da faixa para o lado
 * ("Adicionar à fila", Common.kt: queuePlusGrowth/QUEUE_PLUS_RESISTANCE =
 * 0.55, a mesma resistência do puxe do app em IosOverscroll.rubberBandConstant).
 * Cresce depressa no começo e pousa sem estalo; é monotônica de 0 a 1, então o
 * título nunca infla nem volta.
 */
private const val ALBUM_MORPH_RESISTANCE = 0.55f

private fun albumMorphCurve(t: Float): Float {
    val c = ALBUM_MORPH_RESISTANCE
    val x = t.coerceIn(0f, 1f)
    val full = 1f - 1f / (1f + c)
    return ((1f - 1f / (1f + c * x)) / full).coerceIn(0f, 1f)
}

/**
 * #207/#236/#254: o título da página do álbum num desenho só, do cabeçalho até
 * a barra.
 *
 * O AlbumHeaderBlock continua dono do lugar (o Text dele fica invisível e
 * segue medindo): este recebe topo, altura e corpo medidos e desenha o mesmo
 * texto. Enquanto a lista rola, ele sobe 1:1 com o conteúdo (o #175) e soma o
 * puxão da mola ([pullOffset]), como a capa e o degrau. Quando o topo encosta
 * no pé da barra, a fração de rolagem leva o texto até a barra ao longo de
 * [ALBUM_MORPH_DISTANCE], na curva do "+" do arrasto ([albumMorphCurve]), sem
 * tempo, sem overshoot e reversível a cada quadro.
 *
 * Título de uma linha é o mesmo layout encolhendo continuamente; curto para
 * em 20sp quando cabe (piso legível), longo em 17sp. Título de duas ou mais
 * linhas é o mesmo bloco subindo e encolhendo linha a linha até o centro da
 * barra; o fade para a linha compacta (uma linha com "…") só entra no fim
 * (ALBUM_MORPH_FADE_START), sem crossfade durante o trajeto e sem o corte de
 * maxLines que dava o pulo. Rolar só invalida o desenho (o LazyListState é
 * lido no draw); não recompõe a página. Com Reduzir movimento não é chamado.
 */
@Composable
internal fun AlbumMorphTitle(
    title: String,
    anchor: AlbumTitleAnchor,
    listState: LazyListState,
    color: Color,
    modifier: Modifier = Modifier,
    /** #236: o puxão da mola da lista, em px (o mesmo que a capa já soma). */
    pullOffset: () -> Float = { 0f },
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseStyle = MaterialTheme.typography.headlineMedium.copy(
        fontWeight = FontWeight.ExtraBold,
        lineBreak = LineBreak.Heading,
    )
    val statusTop = stableStatusBarInsets().asPaddingValues().calculateTopPadding()
    val barBottomPx = with(density) { (statusTop + ArtworkTopBarContentHeight).toPx() }
    val barCenterPx = with(density) { (statusTop + ArtworkTopBarContentHeight / 2).toPx() }
    val gutterPx = with(density) { ABOUT_GUTTER.toPx() }
    val insetPx = with(density) { ARTWORK_TITLE_INSET.toPx() }
    val topPx = with(density) { anchor.topDp.dp.toPx() }
    val heightPx = with(density) { anchor.heightDp.dp.toPx() }
    val morphPx = with(density) { ALBUM_MORPH_DISTANCE.toPx() }
    val startSp = anchor.sizeSp
    val rawLineSp = baseStyle.lineHeight.value
    val startLineSp = if (rawLineSp.isFinite() && rawLineSp > 0f) rawLineSp else startSp * 1.25f
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics { }
            .drawWithCache {
                val widthPx = size.width
                if (widthPx <= 0f || heightPx <= 0f || startSp <= 0f) {
                    onDrawBehind { }
                } else {
                    val big = textMeasurer.measure(
                        text = title,
                        style = baseStyle.copy(fontSize = startSp.sp, lineHeight = startLineSp.sp),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                        softWrap = true,
                        constraints = Constraints(
                            maxWidth = (widthPx - gutterPx * 2f).roundToInt().coerceAtLeast(1),
                        ),
                    )
                    val compact = if (big.lineCount <= 1) {
                        null
                    } else {
                        textMeasurer.measure(
                            text = title,
                            style = baseStyle.copy(
                                fontSize = ALBUM_MORPH_TITLE_END_SP.sp,
                                lineHeight = ALBUM_MORPH_LINE_END_SP.sp,
                            ),
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            softWrap = true,
                            constraints = Constraints(
                                maxWidth = (widthPx - insetPx * 2f).roundToInt().coerceAtLeast(1),
                            ),
                        )
                    }
                    // #254: curto para em 20sp quando cabe na barra; longo em 17sp.
                    val barContentWidthPx = (widthPx - insetPx * 2f).coerceAtLeast(1f)
                    val baseEndScale = ALBUM_MORPH_TITLE_END_SP / startSp
                    val shortEndScale = (ALBUM_MORPH_TITLE_SHORT_END_SP / startSp).coerceAtMost(1f)
                    val endScale = if (
                        big.lineCount <= 1 &&
                        shortEndScale > baseEndScale &&
                        big.size.width * shortEndScale <= barContentWidthPx
                    ) {
                        shortEndScale
                    } else {
                        baseEndScale
                    }
                    // #254: cada linha do bloco de 2+ linhas medida uma vez, e o
                    // centro vertical de cada uma no layout grande.
                    val lineLayouts = if (compact == null) {
                        emptyList()
                    } else {
                        (0 until big.lineCount).map { i ->
                            textMeasurer.measure(
                                text = title.substring(big.getLineStart(i), big.getLineEnd(i)).trimEnd(),
                                style = baseStyle.copy(fontSize = startSp.sp, lineHeight = startLineSp.sp),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }
                    val lineCenters = if (compact == null) {
                        emptyList()
                    } else {
                        (0 until big.lineCount).map { i ->
                            (big.getLineTop(i) + big.getLineBottom(i)) / 2f
                        }
                    }
                    val distance = if (morphPx > heightPx) morphPx else heightPx
                    onDrawBehind {
                        val offTop = listState.firstVisibleItemIndex > 0
                        val scrolled = if (offTop) {
                            Float.MAX_VALUE
                        } else {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        }
                        val pull = if (offTop) 0f else pullOffset()
                        val start = topPx - barBottomPx
                        val fraction = if (offTop) {
                            1f
                        } else {
                            ((scrolled - start) / distance).coerceIn(0f, 1f)
                        }
                        // #254/#267: a mesma curva do "+" do arrasto, presa à fração.
                        val eased = albumMorphCurve(fraction)
                        val naturalTop = if (offTop) barCenterPx else topPx - scrolled + pull
                        val bigScale = 1f + (endScale - 1f) * eased
                        // #267: no morph o ponto de partida é FIXO: onde o título
                        // está na fração 0 (topo no pé da barra). Interpolar do
                        // naturalTop (que segue subindo com a rolagem e passa da
                        // barra) com o alvo barCenter fazia o título passar da
                        // linha da barra e voltar; agora ele só sobe até ela.
                        val pinned = fraction > 0f
                        if (compact == null) {
                            val startCenterX = gutterPx + big.size.width / 2f
                            val anchorCenterY = barBottomPx + big.size.height / 2f
                            val centerX = startCenterX + (widthPx / 2f - startCenterX) * eased
                            val centerY = when {
                                offTop -> barCenterPx
                                pinned -> anchorCenterY + (barCenterPx - anchorCenterY) * eased
                                else -> naturalTop + big.size.height / 2f
                            }
                            val left = centerX - big.size.width * bigScale / 2f
                            val top = centerY - big.size.height * bigScale / 2f
                            withTransform({
                                translate(left = left, top = top)
                                scale(scaleX = bigScale, scaleY = bigScale, pivot = Offset.Zero)
                            }) {
                                drawText(textLayoutResult = big, color = color, topLeft = Offset.Zero)
                            }
                        } else {
                            // #254: o bloco de 2 linhas é o mesmo objeto subindo e
                            // encolhendo; o fade para a linha compacta só entra no fim.
                            val ending = ((eased - ALBUM_MORPH_FADE_START) /
                                (1f - ALBUM_MORPH_FADE_START)).coerceIn(0f, 1f)
                            val blockAlpha = 1f - ending
                            for (i in lineLayouts.indices) {
                                val line = lineLayouts[i]
                                val lineCenterX = gutterPx + big.getLineLeft(i) + line.size.width / 2f
                                val anchorLineCenterY = barBottomPx + lineCenters[i]
                                val centerX = lineCenterX + (widthPx / 2f - lineCenterX) * eased
                                val centerY = when {
                                    offTop -> barCenterPx
                                    pinned -> anchorLineCenterY + (barCenterPx - anchorLineCenterY) * eased
                                    else -> naturalTop + lineCenters[i]
                                }
                                val left = centerX - line.size.width * bigScale / 2f
                                val top = centerY - line.size.height * bigScale / 2f
                                withTransform({
                                    translate(left = left, top = top)
                                    scale(scaleX = bigScale, scaleY = bigScale, pivot = Offset.Zero)
                                }) {
                                    drawText(
                                        textLayoutResult = line,
                                        color = color.copy(alpha = color.alpha * blockAlpha),
                                        topLeft = Offset.Zero,
                                    )
                                }
                            }
                            if (ending > 0f) {
                                val left = widthPx / 2f - compact.size.width / 2f
                                val top = barCenterPx - compact.size.height / 2f
                                drawText(
                                    textLayoutResult = compact,
                                    color = color.copy(alpha = color.alpha * ending),
                                    topLeft = Offset(left, top),
                                )
                            }
                        }
                    }
                }
            },
    )
}

@Composable
private fun ArtworkTopBarButton(
    onClick: () -> Unit,
    contentDescription: String?,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier,
    enabled: Boolean = true,
    saving: Boolean = false,
    circleColor: Color = Color.Unspecified,
    circleProgress: () -> Float = { 0f },
    hazeState: HazeState? = null,
    solidCircleAlpha: Float = ICON_CIRCLE_ALPHA,
    solidColor: Color? = null,
    circleEdgeColor: Color = Color.Unspecified,
    circleEdgeWidth: Dp = 0.dp,
    circleOffsetX: Dp = 0.dp,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled && !saving,
        modifier = modifier
            .size(ARTWORK_TOP_CONTROL_SIZE)
            .then(buttonModifier),
    ) {
        ArtworkTopBarCircle(
            color = circleColor,
            progress = circleProgress,
            hazeState = hazeState,
            modifier = Modifier.offset(x = circleOffsetX),
            solidAlpha = solidCircleAlpha,
            solidColor = solidColor,
            edgeColor = circleEdgeColor,
            edgeWidth = circleEdgeWidth,
        )
        val animatedTint by animateColorAsState(
            targetValue = tint,
            animationSpec = tween(200),
            label = "topBarActionTint",
        )
        AnimatedContent(
            targetState = saving,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150))) togetherWith
                    (fadeOut(tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)))
            },
            contentAlignment = Alignment.Center,
            label = "topBarActionSwap",
        ) { isSaving ->
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = animatedTint,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = animatedTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * Um círculo liso atrás de um ícone solto: na cor de fundo da própria página,
 * com alfa baixo, aparecendo conforme a página rola. Sem desfoque e sem barra.
 */
internal fun Modifier.iconCircle(
    color: Color,
    progress: () -> Float = { 1f },
): Modifier = drawBehind {
    val fraction = progress().coerceIn(0f, 1f)
    if (fraction <= 0f || color == Color.Unspecified) return@drawBehind
    drawCircle(
        color = color.copy(alpha = ICON_CIRCLE_ALPHA * fraction),
        radius = ICON_CIRCLE_RADIUS.toPx(),
        center = center,
    )
}

/** Diâmetro do círculo atrás da seta de voltar e dos três pontinhos. */
private val ICON_CIRCLE_DIAMETER = 40.dp

/** Raio: metade do diâmetro. É o limite do círculo, sem borda suave. */
private val ICON_CIRCLE_RADIUS = ICON_CIRCLE_DIAMETER / 2

/**
 * 40% de alfa: o círculo liso das telas fora da página do álbum (Solid).
 * O modo BlurTint usa PAGE_BAR_BLUR_TINT_ALPHA (0,32) desde o #136.
 */
internal const val ICON_CIRCLE_ALPHA = 0.40f

/**
 * O círculo atrás dos botões do ArtworkTopBar (voltar, ⋮, lápis, check), pela
 * mesma régua da barra de baixo e do mini player ([PageBarPaint]):
 *
 * - Solid (Android 11 e abaixo, ou "reduzir desfoque dinâmico"): 40dp, a cor
 *   do mini player quando vem em [solidColor] (#161); senão a cor da página
 *   com [solidAlpha] (0,40).
 * - BlurTint (Android 12+ sem vidro líquido): 40dp, Haze (pageGlassFrost) por
 *   baixo e o tom de 0,32 da página por cima (#136).
 * - LiquidGlass (Android 12+ com vidro líquido): vidro líquido puro, sem tom.
 *
 * Aparece com [progress] nos três: no topo (0) nada é composto.
 */
@Composable
internal fun ArtworkTopBarCircle(
    color: Color,
    progress: () -> Float,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    solidAlpha: Float = ICON_CIRCLE_ALPHA,
    solidColor: Color? = null,
    edgeColor: Color = Color.Unspecified,
    edgeWidth: Dp = 0.dp,
) {
    ArtworkTopBarSurface(
        color = color,
        progress = progress,
        hazeState = hazeState,
        modifier = modifier.size(ICON_CIRCLE_DIAMETER),
        shape = CircleShape,
        solidAlpha = solidAlpha,
        solidColor = solidColor,
        edgeColor = edgeColor,
        edgeWidth = edgeWidth,
    )
}

private fun Modifier.circleEdge(width: Dp, color: Color, shape: CornerBasedShape): Modifier =
    if (width > 0.dp && color != Color.Unspecified) border(width, color, shape) else this

/**
 * O fundo dos controles soltos da barra do topo da página do álbum: o círculo
 * dos botões e a pílula da contagem da seleção. Mesma forma por parâmetro
 * ([shape]), mesmo tamanho por [modifier] e mesma régua de opacidade nos dois.
 *
 * - Solid: [solidColor] quando vier (a cor do mini player, opaca, #161);
 *   senão a cor da página com [solidAlpha], sempre x progresso.
 * - BlurTint: Haze (pageGlassFrost, #136) por baixo e o tom de
 *   [PAGE_BAR_BLUR_TINT_ALPHA] (0,32) por cima.
 * - LiquidGlass: o vidro líquido puro, sem tom.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun ArtworkTopBarSurface(
    color: Color,
    progress: () -> Float,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = CircleShape,
    solidAlpha: Float = ICON_CIRCLE_ALPHA,
    solidColor: Color? = null,
    edgeColor: Color = Color.Unspecified,
    edgeWidth: Dp = 0.dp,
) {
    if (color == Color.Unspecified) return
    val visible by remember(progress) { derivedStateOf { progress() > 0f } }
    if (!visible) return
    val mode = rememberPageBarPaint()
    when (mode) {
        PageBarPaint.Solid -> Box(
            modifier = modifier
                .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
                .clip(shape)
                .background(solidColor ?: color.copy(alpha = solidAlpha))
                .then(Modifier.circleEdge(edgeWidth, edgeColor, shape)),
        )
        PageBarPaint.BlurTint -> Box(
            modifier = modifier
                .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
                .clip(shape)
                .then(
                    if (hazeState != null) {
                        Modifier.optimizedHazeEffect(
                            state = hazeState,
                            style = pageGlassFrost(MaterialTheme.colorScheme.surface),
                        )
                    } else {
                        Modifier
                    },
                )
                .background(color.copy(alpha = PAGE_BAR_BLUR_TINT_ALPHA))
                .then(Modifier.circleEdge(edgeWidth, edgeColor, shape)),
        )
        PageBarPaint.LiquidGlass -> Box(
            modifier = modifier
                .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
                .clip(shape)
                .liquidGlass(shape = shape),
        )
    }
}

/** Circular floating back affordance, material-matched to the navbar. */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun ArtworkPageBackButton(
    onClick: () -> Unit,
    hazeState: HazeState?,
    showSurface: Boolean = true,
    modifier: Modifier = Modifier,
    circleColor: Color = Color.Unspecified,
    circleProgress: () -> Float = { 1f },
) {
    val shape = CircleShape
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val useLiquidGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val contentColor = if (useLiquidGlass && !reduceDynamicBlur) {
        glassContentColor()
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(TOP_CONTROL_SIZE)
            .then(
                when {
                    showSurface -> artworkPageSurface(shape = shape, hazeState = hazeState)
                    circleColor != Color.Unspecified ->
                        Modifier.iconCircle(color = circleColor, progress = circleProgress)
                    else -> Modifier
                },
            ),
    ) {
        Icon(
            imageVector = if (showSurface) SfIcons.ArrowBack else SfIcons.AlbumArrowBack,
            contentDescription = stringResource(R.string.back),
            tint = contentColor,
            modifier = Modifier
                .size(if (showSurface) 24.dp else 30.dp)
                .graphicsLayer {
                    translationX = 0f
                },
        )
    }
}

/** One shared pill for every action at the right of a floating top bar. */
@Composable
private fun ArtworkPageActions(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ActionsRow(
        modifier = modifier
            .then(artworkPageSurface(shape = CircleShape, hazeState = hazeState))
            // Keep the right edge fixed while a new action opens room to its
            // left. The surface itself therefore grows instead of jumping to
            // its new width in a single frame.
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            // One profile target with no inset is a true circle, the back
            // button's size. Once another action exists, Apple's inset opens at
            // both ends. This is layout padding inside the surface, not an
            // outer margin, so BAR_GUTTER remains unchanged.
            .artworkActionEdgePadding(),
    ) {
        // Apple's pill is as tall as its back button, 44pt, where the actions'
        // own 48dp touch targets stood it 4dp taller than the circle beside it.
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides TOP_CONTROL_SIZE) {
            content()
        }
    }
}

/**
 * The actions side by side, centred on the pill's height, with Apple's gap
 * between each and the one before it.
 *
 * Each gap opens with the width of the action after it, so one sliding in from
 * nothing — the download ring — brings its gap with it rather than the row
 * jumping by a gap's width the frame it appears.
 */
@Composable
private fun ActionsRow(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val target = TOP_CONTROL_SIZE.roundToPx()
        val gap = ACTION_GAP.toPx()
        val gaps = placeables.mapIndexed { index, placeable ->
            if (index == 0) 0 else (gap * (placeable.width.toFloat() / target).coerceIn(0f, 1f)).roundToInt()
        }
        val width = placeables.sumOf { it.width } + gaps.sum()
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            var x = 0
            placeables.forEachIndexed { index, placeable ->
                x += gaps[index]
                placeable.placeRelative(x, (height - placeable.height) / 2)
                x += placeable.width
            }
        }
    }
}

/**
 * The bar's accessory — the Search tab's field — as a squircle pill at the
 * height of the controls beside it, in the field's own solid fill.
 *
 * Deliberately the same with Liquid Glass on as off: the field is somewhere
 * to type, and on glass its hint and text took the glass's content colour
 * over whatever page was scrolling under it. The controls beside it still
 * follow the glass setting.
 */
@Composable
private fun AccessoryPill(content: @Composable () -> Unit) {
    val shape = remember { SquirclePillShape() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(TOP_CONTROL_SIZE)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        CompositionLocalProvider(LocalSearchFieldOnSurface provides true, content = content)
    }
}

/**
 * Edge padding that collapses only for the profile-only state.
 *
 * Invisible/animating action slots can measure between zero and a full target,
 * so the natural content width—not the number of emitted composables—is the
 * reliable source of truth. At exactly one icon target the pill stays circular;
 * above that it gains Apple's inset while retaining fully round ends.
 */
private fun Modifier.artworkActionEdgePadding(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    val oneActionWidth = TOP_CONTROL_SIZE.roundToPx()
    val extraActionFraction = ((placeable.width - oneActionWidth).toFloat() / oneActionWidth)
        .coerceIn(0f, 1f)
    val edgePadding = (ACTION_EDGE_INSET.roundToPx() * extraActionFraction).roundToInt()
    val width = (placeable.width + edgePadding * 2).coerceIn(constraints.minWidth, constraints.maxWidth)

    layout(width, placeable.height) {
        placeable.placeRelative(edgePadding, 0)
    }
}

/** The navbar's exact material choice, reusable by every floating top control. */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun artworkPageSurface(
    shape: CornerBasedShape,
    hazeState: HazeState?,
): Modifier {
    val container = MaterialTheme.colorScheme.surface
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val useLiquidGlass = LocalLiquidGlassEnabled.current && isGlassSupported()

    return Modifier
        .clip(shape)
        .then(
            when {
                useLiquidGlass -> Modifier.liquidGlass(shape)
                reduceDynamicBlur || hazeState == null -> Modifier.background(container)
                else -> Modifier.optimizedHazeEffect(
                    state = hazeState,
                    style = HazeMaterials.regular(container),
                )
            },
        )
        // Keep the same explicit hairline as FloatingBottomBar. Liquid glass
        // also has its refractive highlight, but the navbar retains this edge
        // so these surfaces do as well.
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

/**
 * The account affordance at the right end of the bar.
 *
 * It is the signed-in Google account's own photo — the same one YouTube Music
 * shows there — and tapping it opens Settings, where the account lives. Signed
 * out, or before the account menu has come back, it falls back to a person
 * glyph on a filled circle so the tap target never disappears.
 *
 * The hairline ring is what keeps a photo with light edges from dissolving into
 * the bar's glass; it is the same one thumbnails elsewhere carry.
 */
@Composable
fun TopBarAccountButton(
    account: Account?,
    onClick: () -> Unit,
    onSwipeProfile: ((forward: Boolean) -> Boolean)? = null,
    modifier: Modifier = Modifier,
) {
    val translation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // Wrapped in an IconButton so it keeps the touch target, the ripple and the
    // spacing every other action in this bar has.
    IconButton(
        onClick = onClick,
        modifier = modifier
            .graphicsLayer { translationY = translation.value }
            .pointerInput(onSwipeProfile) {
                if (onSwipeProfile == null) return@pointerInput
                var drag = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { change, amount -> change.consume(); drag += amount },
                    onDragEnd = {
                        if (kotlin.math.abs(drag) < 28f) return@detectVerticalDragGestures
                        if (!onSwipeProfile.invoke(drag > 0f)) scope.launch {
                            translation.snapTo(if (drag > 0f) 9f else -9f)
                            translation.animateTo(0f, spring())
                        }
                    },
                )
            },
    ) {
        val photo = account?.thumbnailUrl
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = stringResource(R.string.switch_account),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(AVATAR_SIZE)
                    .clip(CircleShape)
                    .thumbnailBorder(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(AVATAR_SIZE)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .thumbnailBorder(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = stringResource(R.string.switch_account),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * The refresh indicator: a round puck that slides out from under the bar's
 * bottom edge as the list is pulled, Chrome-style.
 *
 * It is drawn by the bar rather than by the pull-to-refresh box, so it lands on
 * top of the glass instead of behind it, and it is clipped to the band just
 * below the bar so it emerges from the edge instead of appearing over the
 * status bar. Its position is the pull state's own distance fraction — which
 * the pull box holds at 1 while refreshing and animates back to 0 when done —
 * so the slide down, the rest while loading and the slide back up are all one
 * value. The arc fills with the drag, then spins once the refresh is away.
 *
 * Laid out at zero height, so the bar keeps its size and the puck overhangs
 * the content without taking any touches from it.
 */
@Composable
private fun RefreshPuck(refreshing: Boolean, pullFraction: () -> Float, modifier: Modifier = Modifier) {
    val currentFraction by rememberUpdatedState(pullFraction)
    val pulling by remember { derivedStateOf { currentFraction() > 0f } }
    if (!refreshing && !pulling) return

    val travel = with(LocalDensity.current) { (PUCK_REST + PUCK_SIZE).toPx() }
    Box(
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minHeight = 0))
                layout(placeable.width, 0) { placeable.place(0, 0) }
            }
            .fillMaxWidth()
            .height(PUCK_REST + PUCK_SIZE + PUCK_OVERSHOOT + 12.dp)
            .clipToBounds(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val f = currentFraction().coerceIn(0f, 2f)
                    // Past the threshold the puck keeps following, but
                    // reluctantly, like the list under it.
                    val eased = if (f <= 1f) f else 1f + (f - 1f) * 0.35f
                    translationY = travel * eased - PUCK_SIZE.toPx()
                    alpha = (f * 3f).coerceAtMost(1f)
                }
                .shadow(6.dp, CircleShape)
                .size(PUCK_SIZE)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val indicatorModifier = Modifier.size(22.dp)
            if (refreshing) {
                CircularProgressIndicator(
                    modifier = indicatorModifier,
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.5.dp,
                    strokeCap = StrokeCap.Round,
                )
            } else {
                CircularProgressIndicator(
                    progress = { (currentFraction() * 0.8f).coerceIn(0f, 0.8f) },
                    modifier = indicatorModifier.graphicsLayer {
                        rotationZ = currentFraction().coerceIn(0f, 2f) * 180f
                    },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent,
                    strokeWidth = 2.5.dp,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                )
            }
        }
    }
}

private val PUCK_SIZE = 40.dp

/**
 * The floating top controls' height — the back circle and the actions pill
 * alike — and each action's slot in the pill: Apple's 44pt.
 */
private val TOP_CONTROL_SIZE = 44.dp

/** Alvo de toque dos controles da barra das telas de álbum. */
private val ARTWORK_TOP_CONTROL_SIZE = 48.dp

/** Margem do conteúdo dessas telas: ABOUT_GUTTER (DetailScreen.kt) = PAGE_GUTTER + 6dp. */
private val ARTWORK_CONTENT_GUTTER = PAGE_GUTTER + 6.dp

/** Quanto o alvo do voltar recua para o traço do chevron (x=6 no glifo de 24) cair em 22dp. */
private val ARTWORK_BACK_OFFSET = (-12).dp

/** Quanto o alvo da ação avança para o traço direito do glifo encostar em 22dp. */
private val ARTWORK_MORE_OFFSET = 15.dp
private val ARTWORK_PENCIL_OFFSET = 16.dp
private val ARTWORK_CHECK_OFFSET = 15.5.dp

/**
 * Página do álbum (#118): o chevron e o ⋮ nivelados em torno da capa a 66%.
 * Medido no print de 17/12 23:03 (720 px = 411dp): com os dois traços a 22dp
 * da borda, o vão chevron→capa ficava 36,5dp e o vão capa→⋮ 29,7dp; os dois
 * centros ópticos ficavam a 28,0dp e 31,6dp da borda. Cada um anda 1,5dp para
 * a direita: chevron em 23,5dp (centro 29,5dp) e ⋮ com margem de 20,5dp
 * (centro a 29,5dp da direita), média das margens de volta a 22dp.
 * No vertical os dois círculos ficam no mesmo centro da barra (#166): o
 * -1dp que subia o ⋮ inteiro deixava o círculo dele 1dp acima do voltar.
 */
private val ARTWORK_BACK_OFFSET_ALBUM = (-10.5).dp
private val ARTWORK_MORE_OFFSET_ALBUM = 16.5.dp

/** #220: quanto só o círculo do voltar anda para dentro (direita) na página do álbum. */
internal val ARTWORK_BACK_CIRCLE_INWARD = 2.dp

/**
 * #199: recuo simétrico do título compacto para caber entre os dois círculos.
 * Os alvos de 48dp terminam a 53,5dp de cada borda (16dp de margem -10,5/16,5
 * de leitura óptica + 48); 56dp deixa 2,5dp livres do alvo e ~6,5dp do círculo.
 */
private val ARTWORK_TITLE_INSET = 56.dp

/**
 * Between two actions in the pill, and from each end to the action there,
 * measured off Apple Music's share-and-more pill: 101pt wide, its glyphs
 * centred 23.4pt in from the ends and 54pt apart.
 */
private val ACTION_GAP = 10.dp
private val ACTION_EDGE_INSET = 1.5.dp

/** How far below the bar's edge the puck rests while a refresh runs. */
private val PUCK_REST = 16.dp

/** Headroom for the damped travel past the threshold. */
private val PUCK_OVERSHOOT = 20.dp

/**
 * The account photo's diameter.
 *
 * Smaller than an icon's 24dp box: a filled circle carries more weight than a
 * glyph does, and at 24 it sat heavier in the bar than the wordmark opposite it.
 */
private val AVATAR_SIZE = 28.dp
