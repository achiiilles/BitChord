package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.ArtworkTopBarContentHeight
import com.music.bitchord.ui.components.BAR_GUTTER
import com.music.bitchord.ui.components.PageBarColors
import com.music.bitchord.ui.components.iconCircle
import com.music.bitchord.ui.components.optimizedHazeEffect
import com.music.bitchord.ui.components.pageBarSurface
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.ArtworkPalette
import com.music.bitchord.ui.theme.stableStatusBarInsets
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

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

/**
 * Barra do topo em modo seleção: mesma altura e mesmos alvos da ArtworkTopBar,
 * X no lugar do voltar e "N selecionadas" centralizado.
 */
@Composable
fun AlbumTrackSelectionTopBar(
    count: Int,
    onExit: () -> Unit,
    contentColor: Color,
    circleColor: Color,
    circleProgress: () -> Float,
    modifier: Modifier = Modifier,
) {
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
                    .size(SELECTION_TOP_CONTROL_SIZE)
                    .iconCircle(color = circleColor, progress = circleProgress),
            ) {
                Icon(
                    imageVector = SfIcons.Close,
                    contentDescription = stringResource(R.string.album_selection_exit),
                    tint = contentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = pluralStringResource(R.plurals.album_selection_count, count, count),
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 54.dp),
            )
        }
    }
}

/**
 * Barra de ações da seleção: ocupa, na base, o lugar do mini player (ou do
 * now playing da GlassNavBar) e usa a mesma superfície dele, com a cor e o fio
 * da página (pageBarSurface). Quatro ações, iguais, com rótulo em até 2 linhas.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun AlbumTrackSelectionActionBar(
    palette: ArtworkPalette,
    pageBar: PageBarColors?,
    hazeState: HazeState,
    onAddToPlaylist: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = BAR_GUTTER)
            .pageBarSurface(
                shape = RoundedCornerShape(16.dp),
                colors = pageBar,
                behind = if (reduceDynamicBlur) {
                    Modifier.background(MaterialTheme.colorScheme.surface)
                } else {
                    Modifier.optimizedHazeEffect(
                        state = hazeState,
                        style = HazeMaterials.thin(MaterialTheme.colorScheme.surface),
                    )
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumSelectionAction(
                icon = SfIcons.AddToPlaylist,
                label = stringResource(R.string.add_to_playlist),
                tint = palette.onBackground,
            ) {
                haptics.play(Haptic.Tap)
                onAddToPlaylist()
            }
            AlbumSelectionAction(
                icon = SfIcons.PlayLast,
                label = stringResource(R.string.add_to_queue),
                tint = palette.onBackground,
            ) {
                haptics.play(Haptic.Tap)
                onAddToQueue()
            }
            AlbumSelectionAction(
                icon = SfIcons.Download,
                label = stringResource(R.string.download),
                tint = palette.onBackground,
            ) {
                haptics.play(Haptic.Tap)
                onDownload()
            }
            AlbumSelectionAction(
                icon = SfIcons.Share,
                label = stringResource(R.string.share),
                tint = palette.onBackground,
            ) {
                haptics.play(Haptic.Tap)
                onShare()
            }
        }
    }
}

@Composable
private fun RowScope.AlbumSelectionAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = tint,
                fontSize = 11.sp,
                lineHeight = 13.sp,
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
