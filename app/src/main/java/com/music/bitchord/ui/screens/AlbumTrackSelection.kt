package com.music.bitchord.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.ArtworkTopBarContentHeight
import com.music.bitchord.ui.components.BAR_GUTTER
import com.music.bitchord.ui.components.IosMenuQuickAction
import com.music.bitchord.ui.components.IosMenuQuickActions
import com.music.bitchord.ui.components.IosMenuRow
import com.music.bitchord.ui.components.IosMenuSeparator
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.ARTWORK_BACK_CIRCLE_INWARD
import com.music.bitchord.ui.components.ArtworkTopBarCircle
import com.music.bitchord.ui.components.ArtworkTopBarSurface
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.stableStatusBarInsets
import dev.chrisbanes.haze.HazeState

/**
 * Seleção múltipla da tracklist da página de álbum, ligada pelo toque longo
 * numa faixa. Mora aqui, acima das linhas da lista, porque a LazyColumn
 * recicla as linhas ao rolar: o que fica marcado é o videoId, não o item.
 * Fora da página de álbum ninguém passa este objeto, e nada muda.
 */
@Stable
class AlbumTrackSelection {
    var keys by mutableStateOf(emptySet<String>())
        private set

    val active: Boolean get() = keys.isNotEmpty()
    val count: Int get() = keys.size

    fun isSelected(videoId: String): Boolean = videoId in keys

    /** Toque longo numa faixa com o modo desligado: liga marcando só esta. */
    fun start(videoId: String) {
        keys = setOf(videoId)
    }

    /** Toque numa linha com o modo ligado: marca ou desmarca. */
    fun toggle(videoId: String) {
        keys = if (videoId in keys) keys - videoId else keys + videoId
    }

    fun clear() {
        keys = emptySet()
    }
}

/** Alvo dos ícones da barra do topo, o mesmo da ArtworkTopBar. */
private val SELECTION_TOP_CONTROL_SIZE = 48.dp

/** Margem óptica do ⋮: a mesma do ArtworkTopBar (ABOUT_GUTTER = PAGE_GUTTER + 6dp). */
private val SELECTION_MORE_GUTTER = PAGE_GUTTER + 6.dp

/**
 * #159: os recuos da barra normal da página do álbum (#118), não os genéricos
 * das outras telas de arte. Em FrostedTopBar.kt: ARTWORK_MORE_OFFSET_ALBUM =
 * 16,5dp e ARTWORK_BACK_OFFSET_ALBUM =
 * -10,5dp; a margem do ⋮ é a mesma SELECTION_MORE_GUTTER acima (PAGE_GUTTER +
 * 6dp, a ARTWORK_CONTENT_GUTTER). Com 15dp e -12dp o X caía 1,5dp à esquerda do
 * voltar e o ⋮ 1,5dp à esquerda; no vertical os dois círculos ficam no mesmo centro (#166).
 */
private val SELECTION_MORE_OFFSET = 16.5.dp
private val SELECTION_BACK_OFFSET = (-10.5).dp

/** Altura da pílula da contagem: a mesma do círculo dos botões (40dp). */
private val SELECTION_COUNT_PILL_HEIGHT = 40.dp

/** Respiro horizontal do texto dentro da pílula. */
private val SELECTION_COUNT_PILL_PADDING = 16.dp

/** Folga lateral até os alvos do X e do ⋮ (o mesmo 54dp que o texto já tinha). */
private val SELECTION_COUNT_SIDE_INSET = 54.dp

/** Curva do app (#105) para o fade da coluna e da contagem. */
private val SELECTION_EASE = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * O X do modo seleção: 24dp, traço de 2dp e ponta redonda, no mesmo estilo do
 * AlbumChevronBack do voltar. Tinta de 12dp x 12dp centrada (x e y de 6 a 18),
 * então a borda esquerda da tinta fica 6dp dentro da caixa, como a do chevron.
 */
private val SelectionClose: ImageVector by lazy {
    ImageVector.Builder(
        name = "SelectionClose",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        addPath(
            pathData = addPathNodes("M6.7,6.7 L17.3,17.3 M17.3,6.7 L6.7,17.3"),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }.build()
}

/**
 * Barra do topo em modo seleção: mesma altura e mesmos alvos da ArtworkTopBar,
 * X no lugar do voltar, "N selecionadas" centralizado e o ⋮ à direita, no
 * mesmo lugar do ⋮ da página do álbum (mesmo glifo, alvo de 48dp e margem
 * óptica). O ⋮ abre o menu das ações da seleção.
 */
@Composable
fun AlbumTrackSelectionTopBar(
    count: Int,
    onExit: () -> Unit,
    onActions: () -> Unit,
    contentColor: Color,
    circleColor: Color,
    circleProgress: () -> Float,
    hazeState: HazeState? = null,
    actionsModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
    circleEdgeColor: Color = Color.Unspecified,
    circleEdgeWidth: Dp = 0.dp,
    solidCircleColor: Color? = null,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    Column(modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(stableStatusBarInsets())
                .height(ArtworkTopBarContentHeight),
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = BAR_GUTTER)
                    .offset(x = SELECTION_BACK_OFFSET)
                    .size(SELECTION_TOP_CONTROL_SIZE),
            ) {
                ArtworkTopBarCircle(
                    color = circleColor,
                    progress = circleProgress,
                    hazeState = hazeState,
                    modifier = Modifier.offset(x = ARTWORK_BACK_CIRCLE_INWARD),
                    solidColor = solidCircleColor,
                    edgeColor = circleEdgeColor,
                    edgeWidth = circleEdgeWidth,
                )
                Icon(
                    imageVector = SelectionClose,
                    contentDescription = stringResource(R.string.album_selection_exit),
                    tint = contentColor,
                    // #271: o mesmo +2dp do círculo, para o X ficar centrado nele.
                    modifier = Modifier.size(24.dp).offset(x = ARTWORK_BACK_CIRCLE_INWARD),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = SELECTION_COUNT_SIDE_INSET)
                    .height(SELECTION_COUNT_PILL_HEIGHT)
                    .clip(CircleShape)
                    .animateContentSize(
                        animationSpec = tween(
                            durationMillis = if (reduceMotion) 0 else 200,
                            easing = SELECTION_EASE,
                        ),
                        alignment = Alignment.Center,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ArtworkTopBarSurface(
                    color = circleColor,
                    progress = circleProgress,
                    hazeState = hazeState,
                    modifier = Modifier.matchParentSize(),
                    shape = CircleShape,
                    solidColor = solidCircleColor,
                    // #163 (item 9): a pílula é a mesma superfície dos dois
                    // círculos e recebe o mesmo fio nos modos que o desenham.
                    edgeColor = circleEdgeColor,
                    edgeWidth = circleEdgeWidth,
                )
                Text(
                    text = pluralStringResource(R.plurals.album_selection_count, count, count),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = SELECTION_COUNT_PILL_PADDING),
                )
            }
            IconButton(
                onClick = onActions,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = SELECTION_MORE_GUTTER)
                    .offset(x = SELECTION_MORE_OFFSET)
                    .size(SELECTION_TOP_CONTROL_SIZE)
                    .then(actionsModifier),
            ) {
                ArtworkTopBarCircle(
                    color = circleColor,
                    progress = circleProgress,
                    hazeState = hazeState,
                    solidColor = solidCircleColor,
                    edgeColor = circleEdgeColor,
                    edgeWidth = circleEdgeWidth,
                )
                Icon(
                    imageVector = SfIcons.AlbumMoreHoriz,
                    contentDescription = stringResource(R.string.more),
                    tint = contentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * As ações da seleção, no formato do menu da faixa: três tiles em cima
 * (Curtir, Baixar, Playlist), a fila em lista no meio (Tocar a seguir,
 * Adicionar à fila) e o grupo final isolado (Ocultar neste álbum, Não curtir).
 * Só o que vale para várias faixas; rádio, abrir álbum/artista, informações e
 * compartilhar ficam de fora.
 */
@Composable
fun AlbumTrackSelectionMenu(
    onLike: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onHideInAlbum: () -> Unit,
    onDislike: () -> Unit,
) {
    val haptics = rememberHaptics()
    IosMenuQuickActions {
        IosMenuQuickAction(
            icon = SfIcons.Star,
            label = stringResource(R.string.like),
            onClick = {
                haptics.play(Haptic.Tap)
                onLike()
            },
        )
        IosMenuQuickAction(
            icon = SfIcons.Download,
            label = stringResource(R.string.download),
            onClick = {
                haptics.play(Haptic.Tap)
                onDownload()
            },
        )
        IosMenuQuickAction(
            icon = SfIcons.AddToPlaylist,
            label = stringResource(R.string.playlist_action),
            onClick = {
                haptics.play(Haptic.Tap)
                onAddToPlaylist()
            },
        )
    }
    IosMenuSeparator()
    IosMenuRow(
        label = stringResource(R.string.play_next),
        icon = SfIcons.PlayNext,
        onClick = {
            haptics.play(Haptic.Tap)
            onPlayNext()
        },
    )
    IosMenuRow(
        label = stringResource(R.string.add_to_queue),
        icon = SfIcons.PlayLast,
        onClick = {
            haptics.play(Haptic.Tap)
            onAddToQueue()
        },
    )
    IosMenuSeparator()
    IosMenuRow(
        label = stringResource(R.string.hide_in_this_album),
        icon = SfIcons.AlbumMinusCircle,
        onClick = {
            haptics.play(Haptic.Tap)
            onHideInAlbum()
        },
    )
    IosMenuRow(
        label = stringResource(R.string.dislike),
        icon = SfIcons.ThumbsDown,
        onClick = {
            haptics.play(Haptic.Tap)
            onDislike()
        },
    )
}
