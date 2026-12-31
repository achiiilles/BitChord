package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.music.bitchord.ui.components.ArtworkTopControl
import com.music.bitchord.ui.components.ARTWORK_ACTION_INSET
import com.music.bitchord.ui.components.ARTWORK_BACK_INSET
import com.music.bitchord.ui.components.ARTWORK_CONTENT_GUTTER
import com.music.bitchord.ui.components.BAR_GUTTER
import com.music.bitchord.ui.components.IosMenuQuickAction
import com.music.bitchord.ui.components.IosMenuQuickActions
import com.music.bitchord.ui.components.IosMenuRow
import com.music.bitchord.ui.components.IosMenuSeparator
import com.music.bitchord.ui.components.ArtworkTopBarSurface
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
 * AlbumChevronBack do voltar — os glifos da barra são desenhados à mão nessa
 * régua (chevron, ⋮, lápis, check), e o X segue a mesma para o morph entre
 * ele e o chevron não trocar de peso no meio do caminho. Tinta de 12dp x
 * 12dp centrada (x e y de 6 a 18), então a borda esquerda da tinta fica 6dp
 * dentro da caixa, como a do chevron.
 */
internal val SelectionClose: ImageVector by lazy {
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
 * A pílula "N selecionadas" do modo seleção, na mesma superfície dos dois
 * círculos da barra. Entra e sai com fade e escala - a barra é uma só, então o
 * ⋮ nunca é redesenhado e o voltar vira X no mesmo círculo.
 */
@Composable
internal fun AlbumSelectionCountPill(
    visible: Boolean,
    count: Int,
    contentColor: Color,
    circleColor: Color,
    circleProgress: () -> Float,
    hazeState: HazeState?,
    solidCircleColor: Color?,
    circleEdgeColor: Color,
    circleEdgeWidth: Dp,
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // Nos mesmos tempos do morph do voltar em X: a barra inteira troca de
    // modo num movimento só, e a pílula nasce e morre no centro, sem empurrar
    // os círculos das pontas.
    val enterMs = if (reduceMotion) 0 else 220
    val exitMs = if (reduceMotion) 0 else 180
    // Ao sair da seleção a contagem zera no mesmo quadro em que a pílula
    // começa a sumir: sem guardar a última, ela desvanecia dizendo
    // "0 selecionadas". O texto mostra a última contagem de verdade.
    var lastCount by remember { mutableIntStateOf(count) }
    val shownCount = if (count > 0) count else lastCount
    SideEffect { if (count > 0) lastCount = count }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(enterMs, easing = SELECTION_EASE)) +
            scaleIn(
                initialScale = 0.92f,
                animationSpec = tween(enterMs, easing = SELECTION_EASE),
            ),
        exit = fadeOut(tween(exitMs, easing = SELECTION_EASE)) +
            scaleOut(
                targetScale = 0.92f,
                animationSpec = tween(exitMs, easing = SELECTION_EASE),
            ),
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = SELECTION_COUNT_SIDE_INSET)
                .height(SELECTION_COUNT_PILL_HEIGHT)
                .clip(CircleShape)
                .animateContentSize(
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 0 else 220,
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
                text = pluralStringResource(R.plurals.album_selection_count, shownCount, shownCount),
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = SELECTION_COUNT_PILL_PADDING),
            )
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
    /** Null quando só há arquivo do aparelho: já está baixado por definição. */
    onDownload: (() -> Unit)?,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onHideInAlbum: () -> Unit,
    /** Null quando só há arquivo do aparelho: não há avaliação da conta. */
    onDislike: (() -> Unit)?,
) {
    // Sem haptic aqui: IosMenuRow/IosMenuQuickAction já tocam o Select no
    // toque, e o Tap que cada onClick tocava virava vibração dupla.
    IosMenuQuickActions {
        IosMenuQuickAction(
            icon = SfIcons.Star,
            label = stringResource(R.string.like),
            onClick = onLike,
        )
        onDownload?.let { download ->
            IosMenuQuickAction(
                icon = SfIcons.Download,
                label = stringResource(R.string.download),
                onClick = download,
            )
        }
        IosMenuQuickAction(
            icon = SfIcons.AddToPlaylist,
            label = stringResource(R.string.playlist_action),
            onClick = onAddToPlaylist,
        )
    }
    IosMenuSeparator()
    IosMenuRow(
        label = stringResource(R.string.play_next),
        icon = SfIcons.PlayNext,
        onClick = onPlayNext,
    )
    IosMenuRow(
        label = stringResource(R.string.add_to_queue),
        icon = SfIcons.PlayLast,
        onClick = onAddToQueue,
    )
    IosMenuSeparator()
    IosMenuRow(
        label = stringResource(R.string.hide_in_this_album),
        icon = SfIcons.AlbumMinusCircle,
        onClick = onHideInAlbum,
    )
    onDislike?.let { dislike ->
        IosMenuRow(
            label = stringResource(R.string.dislike),
            icon = SfIcons.ThumbsDown,
            onClick = dislike,
        )
    }
}
