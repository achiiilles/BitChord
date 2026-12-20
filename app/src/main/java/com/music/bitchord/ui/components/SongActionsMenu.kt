package com.music.bitchord.ui.components

import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.components.trackArtSize
import androidx.compose.ui.layout.ContentScale
import com.music.bitchord.R

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.AppleArtistPhotos
import com.music.bitchord.data.canvas.appleCatalogue
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.model.creditedArtistsOf
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.webdav.WebDavUploads
import com.music.bitchord.download.DownloadState
import com.music.bitchord.download.Downloads
import com.music.bitchord.playback.SleepTimer
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.player.ThinSlider
import com.music.bitchord.ui.theme.ArtworkPalette
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints

/**
 * Long-press menu for a track, in the shape music apps normally use.
 *
 * The account actions lead — rating, playlists, library — because they are
 * what the menu is opened for; the queue and navigation rows below it were
 * always the fallback for "I meant to do something with this song".
 *
 * Everything that writes to the account is hidden outright when [signedIn] is
 * false rather than shown and refused. A track playing from a local file or a
 * finished download (`song.localUri != null`) carries no YouTube identity to
 * rate, fetch again or share, so it gets the offline player's rows instead:
 * Like and Add to playlist against the device's own playlists (see
 * [com.music.bitchord.data.OfflinePlaylists]), signed in or not.
 *
 * [showSleepTimer] and [onShare] are the player's extras: a sleep timer isn't a
 * property of some row in a list, so it only appears where it means something.
 *
 * [onDownload] is only the *start* of a download — cancelling one and deleting
 * a saved file are answered here, because neither needs anything the caller
 * has. Starting one might: below API 29 it needs a storage permission that only
 * an Activity can ask for.
 *
 * Only the rows, in the iOS panel's own colours: the frame is the host's —
 * [IosMenuPopover] hung off the ⋮ or the player's ⋯ that opened it, or
 * [HeldContextMenu] under the row a hold lifted.
 */
@Composable
fun SongActionsMenu(
    song: Song,
    signedIn: Boolean,
    likeStatus: LikeStatus,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartRadio: () -> Unit,
    onDownload: () -> Unit,
    /**
     * Copies this track to the WebDAV server. Null hides the row — the caller
     * passes one only for a readable device file while a server is
     * configured. Uploading while another upload of the same track runs just
     * re-runs it; the conflict dialog keeps that idempotent.
     */
    onUploadToWebDav: (() -> Unit)? = null,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    /**
     * #182: quando a faixa credita mais de um artista, a linha "Abrir artista"
     * entrega a escolha ao host, que fecha o menu e abre o [ArtistChoiceSheet]
     * — uma folha própria, no lugar da segunda página pequena dentro do painel.
     * Null em todo mundo menos na página de álbum (os outros chamadores não
     * usam a lista do álbum).
     */
    onOpenArtistChoice: ((Song) -> Unit)? = null,
    modifier: Modifier = Modifier,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    /**
     * Takes this track out of the song cache. Null hides the row — the caller
     * passes one only while the cache actually holds some of it.
     */
    onRemoveFromCache: (() -> Unit)? = null,
    /**
     * Removes this track from the account's listening history. Null hides the
     * row — the History screen passes one only when the menu is opened there.
     */
    onRemoveFromHistory: (() -> Unit)? = null,
    showSleepTimer: Boolean = false,
    /**
     * Sends the playing track back to YouTube's own upload, and keeps it there.
     * Offered for any player item that has one behind it — a substituted copy
     * can be the wrong recording from the first second, not only after a
     * visible upgrade. See
     * [com.music.bitchord.playback.hasYouTubeOriginal].
     */
    onRollbackToOriginal: (() -> Unit)? = null,
    /**
     * The way back from a revert: available only for a player item the listener
     * has pinned to YouTube's own upload, where nothing will go looking for a
     * better copy again until they ask.
     * See [com.music.bitchord.playback.OriginalVersion].
     */
    onUpgradeQuality: (() -> Unit)? = null,
    /** Keeps the upgrade row visible but untappable while its lookup is running. */
    upgradeQualityInProgress: Boolean = false,
    /**
     * Switches the playing track between its video and audio-only cuts. Null
     * hides the row — offered for the playing track only. See
     * [com.music.bitchord.playback.PlaybackService.smoothSwapCurrentTrackVersion].
     */
    onToggleAudioVersion: (() -> Unit)? = null,
    /** Which cut is playing now, so the row can offer the other one. */
    isAudioVersion: Boolean = false,
    /**
     * A switch already looked for the other cut and found none: the row says
     * so, greyed out, rather than offering the same dead end again.
     */
    audioVersionMissing: Boolean = false,
    onShare: (() -> Unit)? = null,
    /**
     * Abre o editor de metadados; o host levanta a folha. Só a página de
     * álbum passa isto, então fora dela o menu sai idêntico ao de hoje.
     */
    onEditMetadata: (() -> Unit)? = null,
    /**
     * Abre a página de informações da faixa no lugar do diálogo. Só a página de
     * álbum passa isto: o player, a fila e as outras listas continuam com o
     * cartão de sempre.
     */
    onOpenSongInfo: (() -> Unit)? = null,
    /** Grava as tags dentro do arquivo desta linha. So a pagina de album passa. */
    onWriteFileTags: (() -> Unit)? = null,
    /**
     * Copies what the app logged while starting this track. Null everywhere
     * except the player, where "this track" means something.
     */
    onCopyLog: (() -> Unit)? = null,
    /** Opens the timing control offered only by the main player's menu. */
    onLyricsOffset: (() -> Unit)? = null,
    /**
     * Opens the Automix mix popup on the next transition. Null hides the row —
     * the player passes one only while Automix is on.
     */
    onAutomixOverview: (() -> Unit)? = null,
    /**
     * True while a lookup for this track's album/artist ids is still in
     * flight, so it isn't yet known whether "Open album" and "Open artist"
     * belong on this menu at all. Only the player ever opens a menu before
     * it knows; everywhere else this is simply false, and the two rows behave
     * as before — present when the id is there, absent when it never was.
     */
    resolvingLinks: Boolean = false,
    /** Queue rows already belong to the queue, so hide its insertion actions. */
    fromQueue: Boolean = false,
    /**
     * A row of an album page's own track list: that page orders the menu its
     * own way, see [AlbumTrackMenuRows]. Every other caller (the player's ⋯,
     * a queue row, a playlist, an artist page, a feed) leaves it false and
     * draws the menu below exactly as it did before.
     */
    albumPage: Boolean = false,
    /**
     * #201: só o menu da faixa aberto na página do álbum (pelo ⋮ ou pelo
     * toque longo): altura presa à janela, rolagem por dentro e o esmaecido
     * de "tem mais" nas bordas. Falso em todo o resto (player, fila, playlist,
     * artista, busca, histórico), que continua exatamente como hoje.
     */
    cappedScroll: Boolean = false,
    /** Esta linha é um arquivo do celular encaixado no álbum. */
    localFile: Boolean = false,
    /** Reaponta o arquivo da mesma linha. Null fora da página de álbum. */
    onReplaceLocalFile: (() -> Unit)? = null,
    /** Tira a linha do álbum. Null fora da página de álbum. */
    onRemoveLocalRow: (() -> Unit)? = null,
    /** Ocultar/mostrar esta faixa neste álbum. Null fora da página de álbum. */
    onToggleHiddenInAlbum: (() -> Unit)? = null,
    /** True quando a faixa já está oculta neste álbum. */
    hiddenInAlbum: Boolean = false,
) {
    var showingSongInfo by remember(song.videoId) { mutableStateOf(false) }
    var pickingSleepTimer by remember { mutableStateOf(false) }
    // A menu has no pages to swap, so Song Info opens as a dialog.
    if (showingSongInfo) SongInfoDialog(song) { showingSongInfo = false }
    // Neutral rather than the sleeve's colours: the panel floats over the page
    // or the player, and an accent pitched against the artwork's tint is not
    // guaranteed to read against the panel.
    val palette = neutralMenuPalette()
    val liked = likeStatus == LikeStatus.LIKE
    val disliked = likeStatus == LikeStatus.DISLIKE
    // A local file or a finished download has no YouTube identity behind it to
    // rate, save, queue into a playlist, fetch again, or share a link for.
    val isOffline = song.localUri != null

    val rows: @Composable ColumnScope.() -> Unit = rows@{
        // An album page has its own order for a track: see
        // [AlbumTrackMenuRows]. Everything else draws the menu below.
        if (albumPage) {
            AlbumTrackMenuRows(
                song = song,
                palette = palette,
                liked = liked,
                disliked = disliked,
                canRate = isOffline || signedIn,
                showDislike = signedIn && !isOffline,
                isOffline = isOffline,
                onToggleLike = onToggleLike,
                onToggleDislike = onToggleDislike,
                onDownload = onDownload,
                onAddToPlaylist = onAddToPlaylist,
                onStartRadio = onStartRadio,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onOpenArtistChoice = onOpenArtistChoice,
                onShowSongInfo = onOpenSongInfo ?: { showingSongInfo = true },
                onShare = onShare,
                onEditMetadata = onEditMetadata,
                onWriteFileTags = onWriteFileTags,
                resolvingLinks = resolvingLinks,
                localFile = localFile,
                onReplaceLocalFile = onReplaceLocalFile,
                onRemoveLocalRow = onRemoveLocalRow,
                onToggleHiddenInAlbum = onToggleHiddenInAlbum,
                hiddenInAlbum = hiddenInAlbum,
            )
            return@rows
        }
        // Groups are drawn as they turn out to have something in them, and the
        // separator goes *before* a group, never after — so a menu whose last
        // group is empty doesn't end on a stray line.
        var drawnAny = false
        fun startsGroup(): Boolean = drawnAny.also { drawnAny = true }
        val canRate = isOffline || signedIn
        val shareAction = onShare?.takeIf { !isOffline }

        // Leads with the actions it is opened for most, as tiles: the rating
        // — kept up after a tap, so the new state shows in place — and Share.
        if (canRate || shareAction != null) {
            if (startsGroup()) IosMenuSeparator()
            IosMenuQuickActions {
                if (canRate) {
                    IosMenuQuickAction(
                        icon = if (liked) SfIcons.StarFill else SfIcons.Star,
                        label = stringResource(R.string.like),
                        tint = if (liked) palette.accent else null,
                        onClick = onToggleLike,
                    )
                }
                // No dislike for a device file: there is no recommendation
                // feed on the device for one to steer.
                if (signedIn && !isOffline) {
                    IosMenuQuickAction(
                        // A thumb, not a broken heart: dislike is a steering
                        // signal, and the filled thumb in the accent tint
                        // reads as its active half of the like pair.
                        icon = if (disliked) SfIcons.ThumbsDownFill else SfIcons.ThumbsDown,
                        label = stringResource(R.string.dislike),
                        tint = if (disliked) palette.accent else null,
                        onClick = onToggleDislike,
                    )
                }
                shareAction?.let {
                    IosMenuQuickAction(icon = SfIcons.Share, label = stringResource(R.string.share), onClick = it)
                }
            }
        }

        // Leads the list whenever it's available: which recording is playing
        // is the one question that has to be answered before any of the rows
        // below mean anything — there is no point rating, queueing or
        // downloading the wrong version of a song.
        //
        // The two are never both present — one is offered for a track playing
        // a substituted copy, the other for a track held on YouTube's own —
        // and between them they are the whole of the choice, which is why they
        // sit in the same group.
        if (
            onRollbackToOriginal != null ||
            onUpgradeQuality != null ||
            onToggleAudioVersion != null
        ) {
            if (startsGroup()) IosMenuSeparator()
            (onRollbackToOriginal ?: onUpgradeQuality)?.let {
                ActionRow(
                    icon = if (onRollbackToOriginal != null) SfIcons.Revert else SfIcons.Upgrade,
                    label = stringResource(
                        if (onRollbackToOriginal != null) {
                            R.string.revert_to_original
                        } else {
                            R.string.upgrade_quality
                        },
                    ),
                    accent = palette.accent,
                    enabled = onRollbackToOriginal != null || !upgradeQualityInProgress,
                    onClick = it,
                )
            }
            // Which recording, not which quality — a different question from
            // the row above, so it sits right under it rather than merged
            // into it.
            onToggleAudioVersion?.let {
                ActionRow(
                    // A swap, not a camera: converting is exchanging the
                    // version playing now, while choosing (below) is
                    // picking which clip that exchange should land on.
                    // The same icon on both rows made them read as one.
                    icon = Icons.Rounded.SwapHoriz,
                    label = stringResource(
                        when {
                            audioVersionMissing && isAudioVersion -> R.string.no_video_version
                            audioVersionMissing -> R.string.no_audio_version
                            isAudioVersion -> R.string.convert_to_video
                            else -> R.string.convert_to_audio
                        },
                    ),
                    accent = palette.accent,
                    enabled = !audioVersionMissing,
                    onClick = it,
                )
            }
        }

        // Where the track goes next — the primary intent of a track menu,
        // so it leads the list proper: play it next, queue it, or let the
        // radio take it from here.
        if (startsGroup()) IosMenuSeparator()
        if (!fromQueue) {
            ActionRow(
                icon = SfIcons.PlayNext,
                label = stringResource(R.string.play_next),
                accent = palette.accent,
                onClick = onPlayNext,
            )
            ActionRow(
                icon = SfIcons.PlayLast,
                label = stringResource(R.string.add_to_queue),
                onClick = onAddToQueue,
            )
        }
        ActionRow(
            icon = SfIcons.Radio,
            label = stringResource(R.string.start_radio),
            accent = palette.accent,
            onClick = onStartRadio,
        )

        // Organising the track: the account's playlist rows, or for a local
        // file or download the offline player's own pair — a heart that
        // files the track under this device's Liked playlist, and the
        // device's playlists. [likeStatus] is that playlist's answer
        // there, not YouTube's, and neither needs an account. Remove stands
        // without an account too: a playlist imported onto this device is
        // the user's to edit while signed out. What is kept of the track
        // (its download and cache rows) rides in this group rather than
        // one of its own because for a device file they can all be absent,
        // and a group may not be empty.
        if (
            canRate ||
            onRemoveFromPlaylist != null ||
            onDownload != null ||
            onRemoveFromCache != null ||
            onUploadToWebDav != null ||
            onRemoveFromHistory != null
        ) {
            if (startsGroup()) IosMenuSeparator()
            if (canRate) {
                ActionRow(
                    icon = SfIcons.AddToPlaylist,
                    label = stringResource(R.string.add_to_playlist),
                    accent = palette.accent,
                    onClick = onAddToPlaylist,
                )
            }
            onRemoveFromPlaylist?.let {
                ActionRow(
                    icon = SfIcons.RemoveFromPlaylist,
                    label = stringResource(R.string.remove_from_playlist),
                    accent = palette.accent,
                    onClick = it,
                )
            }
            DownloadRow(song, palette, isOffline, onDownload)
            onRemoveFromCache?.let {
            ActionRow(
                icon = SfIcons.Trash,
                label = stringResource(R.string.remove_from_cache),
                accent = palette.accent,
                onClick = it,
            )
        }
        WebDavUploadRow(song, palette, isOffline, onUploadToWebDav)
            onRemoveFromHistory?.let {
                ActionRow(
                    icon = SfIcons.History,
                    label = stringResource(R.string.remove_from_history),
                    accent = palette.accent,
                    onClick = it,
                )
            }
        }

        if (startsGroup()) IosMenuSeparator()
        // Names where each one leads under it, as a menu's "Go to" does.
        when (val id = song.albumId) {
            null -> if (resolvingLinks) {
                LoadingActionRow(SfIcons.Album, stringResource(R.string.open_album), palette)
            }
            else -> ActionRow(
                SfIcons.Album,
                stringResource(R.string.open_album),
                accent = palette.accent,
                description = song.albumName,
            ) { onOpenAlbum(id) }
        }
        when (val id = song.artistId) {
            null -> if (resolvingLinks) {
                LoadingActionRow(SfIcons.Artist, stringResource(R.string.open_artist), palette)
            }
            else -> ActionRow(
                SfIcons.Artist,
                stringResource(R.string.open_artist),
                accent = palette.accent,
                description = song.artist.takeIf { it.isNotBlank() },
            ) { onOpenArtist(id) }
        }
        ActionRow(SfIcons.Info, stringResource(R.string.song_info), accent = palette.accent) {
            showingSongInfo = true
        }
        onEditMetadata?.let {
            ActionRow(SfIcons.Pencil, stringResource(R.string.edit_tags), accent = palette.accent, onClick = it)
        }

        // The player's own: about the track playing right now rather than
        // about the song as a thing in a library.
        if (showSleepTimer || onLyricsOffset != null || onAutomixOverview != null || onCopyLog != null) {
            if (startsGroup()) IosMenuSeparator()
            if (showSleepTimer) {
                ActionRow(
                    icon = SfIcons.SleepTimer,
                    label = stringResource(R.string.sleep_timer),
                    value = sleepTimerStatus(),
                    accent = palette.accent,
                ) { pickingSleepTimer = true }
            }
            // The same popup "Mixing" opens mid-blend, on the transition
            // still to come.
            onAutomixOverview?.let {
                ActionRow(
                    icon = SfIcons.GraphicEq,
                    label = stringResource(R.string.automix_overview),
                    accent = palette.accent,
                    onClick = it,
                )
            }
            // Local files and completed downloads use the same player lyric
            // clock (including embedded synced lyrics), so they need this
            // control just as much as streamed songs do.
            onLyricsOffset?.let {
                ActionRow(
                    icon = SfIcons.Sliders,
                    label = stringResource(R.string.lyrics_offset),
                    accent = palette.accent,
                    onClick = it,
                )
            }
            // Last: the one row here nobody reaches for by accident.
            onCopyLog?.let {
                ActionRow(SfIcons.Bug, stringResource(R.string.copy_log), accent = palette.accent, onClick = it)
            }
        }
    }

    val rowBounds = remember { AlbumMenuRowBounds() }
    CompositionLocalProvider(
        LocalActionRowStyle provides ActionRowStyle.Menu,
        LocalAlbumMenuRowBounds provides if (cappedScroll) rowBounds else null,
    ) {
        val menuContent: @Composable ColumnScope.() -> Unit = {
            // The player's menu has the sleep timer, and swaps its rows for
            // the picker in place.
            if (pickingSleepTimer) {
                SleepTimerPicker(palette = palette, onBack = { pickingSleepTimer = false })
            } else {
                rows()
            }
        }
        if (cappedScroll) {
            CappedScrollMenu(modifier = modifier, rowBounds = rowBounds, content = menuContent)
        } else {
            Column(
                modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                content = menuContent,
            )
        }
    }
}

/** #201: o menu da faixa do álbum não passa desta fração da janela. */
private const val ALBUM_TRACK_MENU_HEIGHT_SHARE = 0.45f
/** #201: piso e teto em dp — paisagem e telas grandes. */
private val ALBUM_TRACK_MENU_MIN_HEIGHT = 320.dp
private val ALBUM_TRACK_MENU_MAX_HEIGHT = 440.dp
/** #201/#207: altura do esmaecido que avisa que há mais opção (24 -> 26dp). */
private val ALBUM_TRACK_MENU_SCROLL_FADE = 26.dp
/** #207: pedaço da próxima linha que fica à mostra no corte do teto. */
private val ALBUM_TRACK_MENU_PEEK = 28.dp

/** #207: faixas verticais (topo até fim, em px) de cada linha do menu do álbum. */
private class AlbumMenuRowBounds {
    val rows = ArrayList<IntRange>()
}

private val LocalAlbumMenuRowBounds = staticCompositionLocalOf<AlbumMenuRowBounds?> { null }

/**
 * #201/#207: a coluna do menu da faixa na página do álbum, com teto de altura
 * preso à janela. Quando o conteúdo não cabe, ele rola dentro do painel, as
 * bordas de cima/baixo ganham o esmaecido de 26dp só quando ainda há opção
 * naquela direção, e o teto não corta num vão: o AlbumMenuPeekColumn anota
 * onde cada linha começa, e a altura para em linha.top + 28dp — a cabecinha
 * da próxima opção fica à mostra, cortada pelo fade. Ao rolar até o fim o
 * esmaecido de baixo some (canScrollDown false). A máscara é DstIn no próprio
 * conteúdo; o que está atrás (painel sólido ou vidro) aparece inteiro. Fora
 * deste caminho nada muda.
 */
@Composable
private fun CappedScrollMenu(
    modifier: Modifier = Modifier,
    rowBounds: AlbumMenuRowBounds,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val canScrollUp by remember { derivedStateOf { scroll.value > 0 } }
    val canScrollDown by remember { derivedStateOf { scroll.value < scroll.maxValue } }
    val density = LocalDensity.current
    val windowHeight = LocalConfiguration.current.screenHeightDp.dp
    val capHeight = (windowHeight * ALBUM_TRACK_MENU_HEIGHT_SHARE)
        .coerceIn(ALBUM_TRACK_MENU_MIN_HEIGHT, ALBUM_TRACK_MENU_MAX_HEIGHT)
    val capPx = with(density) { capHeight.roundToPx() }
    val peekPx = with(density) { ALBUM_TRACK_MENU_PEEK.roundToPx() }
    var snappedPx by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (snappedPx > 0) {
                    Modifier.height(with(density) { snappedPx.toDp() })
                } else {
                    Modifier.heightIn(max = capHeight)
                },
            )
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (!canScrollUp && !canScrollDown) return@drawWithContent
                val h = size.height
                if (h <= 0f) return@drawWithContent
                val edge = ALBUM_TRACK_MENU_SCROLL_FADE.toPx().coerceAtMost(h / 2f)
                val f = edge / h
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (canScrollUp) 0f else 1f),
                        f to Color.White,
                        1f - f to Color.White,
                        1f to Color.White.copy(alpha = if (canScrollDown) 0f else 1f),
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .onSizeChanged {
                    val rows = rowBounds.rows
                    val contentPx = rows.lastOrNull()?.last?.plus(1) ?: it.height
                    val next = albumMenuSnappedHeight(rows, contentPx, capPx, peekPx)
                    if (next != snappedPx) snappedPx = next
                },
            content = content,
        )
    }
}

/**
 * #207: altura do menu para o corte cair 28dp dentro da próxima linha: pega a
 * última linha que começa com folga para o peek dentro do teto (ignora os
 * separadores de 11dp, que não são "próxima opção"). Zero = deixa o heightIn
 * (conteúdo cabe no teto, ainda não há linhas medidas ou é o seletor de
 * dormir).
 */
private fun albumMenuSnappedHeight(
    rows: List<IntRange>,
    contentPx: Int,
    capPx: Int,
    peekPx: Int,
): Int {
    if (rows.isEmpty()) return 0
    if (contentPx <= capPx) return 0
    var snapped = 0
    for (row in rows) {
        val height = row.last - row.first + 1
        if (height < peekPx) continue
        val bottom = row.first + peekPx
        if (bottom <= capPx) snapped = bottom
    }
    return if (snapped > 0) snapped else capPx
}

/**
 * #207: a coluna do menu da página do álbum que anota, na medição, o topo e o
 * fim de cada linha (filho direto). Fora do menu do álbum o CompositionLocal
 * é nulo e o desenho é o de uma Column comum.
 */
@Composable
private fun AlbumMenuPeekColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val bounds = LocalAlbumMenuRowBounds.current
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val childConstraints = Constraints(
            minWidth = 0,
            maxWidth = width,
            minHeight = 0,
            maxHeight = Constraints.Infinity,
        )
        val placeables = measurables.map { it.measure(childConstraints) }
        val recorded = bounds?.rows
        recorded?.clear()
        var y = 0
        placeables.forEach { placeable ->
            recorded?.add(y until (y + placeable.height))
            y += placeable.height
        }
        layout(width, y) {
            var py = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(0, py)
                py += placeable.height
            }
        }
    }
}

/**
 * The track menu as an album page orders it.
 *
 * The three things done to a song far more often than anything else lead
 * as tiles: rate it, keep it on the phone, file it into a playlist. The
 * radio comes next, alone, where the clip picker used to sit; then the
 * queue's two rows; then where the track goes (album, artist, info); and
 * last, behind its own line, the one row that rates the song down.
 *
 * Only the album page draws this: the player's menu, a queue row, a
 * playlist or an artist page keep the generic menu in [SongActionsMenu].
 */
@Composable
private fun AlbumTrackMenuRows(
    song: Song,
    palette: ArtworkPalette,
    liked: Boolean,
    disliked: Boolean,
    canRate: Boolean,
    showDislike: Boolean,
    isOffline: Boolean,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onStartRadio: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenArtistChoice: ((Song) -> Unit)? = null,
    onShowSongInfo: () -> Unit,
    onShare: (() -> Unit)? = null,
    onEditMetadata: (() -> Unit)? = null,
    onWriteFileTags: (() -> Unit)? = null,
    resolvingLinks: Boolean,
    localFile: Boolean = false,
    onReplaceLocalFile: (() -> Unit)? = null,
    onRemoveLocalRow: (() -> Unit)? = null,
    /** Ocultar/mostrar esta faixa neste álbum. Null fora da página de álbum. */
    onToggleHiddenInAlbum: (() -> Unit)? = null,
    /** True quando a faixa já está oculta neste álbum. */
    hiddenInAlbum: Boolean = false,
) {
    // #176: a lista é a linha inteira do crédito, não só os artistas que o
    // YouTube ligou a um canal — "Ariana Grande, Ty Dolla $ign" tem dois, e o
    // segundo continua sendo creditado mesmo sem canal (a página dele é
    // procurada pelo nome exato na hora do toque).
    val artistChoices = creditedArtistsOf(song)

    AlbumTrackMenuList(
        song = song,
        palette = palette,
        liked = liked,
        disliked = disliked,
        canRate = canRate,
        showDislike = showDislike,
        isOffline = isOffline,
        artistChoices = artistChoices,
        // #182: com mais de um artista, a escolha abre numa folha própria no
        // host; o menu fecha antes (ver MainActivity, onOpenArtistChoice).
        onChooseArtist = { onOpenArtistChoice?.invoke(song) },
        onToggleLike = onToggleLike,
        onToggleDislike = onToggleDislike,
        onDownload = onDownload,
        onAddToPlaylist = onAddToPlaylist,
        onStartRadio = onStartRadio,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onShowSongInfo = onShowSongInfo,
        onShare = onShare,
        onEditMetadata = onEditMetadata,
        onWriteFileTags = onWriteFileTags,
        resolvingLinks = resolvingLinks,
        localFile = localFile,
        onReplaceLocalFile = onReplaceLocalFile,
        onRemoveLocalRow = onRemoveLocalRow,
        onToggleHiddenInAlbum = onToggleHiddenInAlbum,
        hiddenInAlbum = hiddenInAlbum,
    )
}

/**
 * A lista do menu da faixa na página de álbum: as linhas de hoje, na ordem de
 * hoje, sem nenhuma mudança de cor, altura ou alvo de toque.
 *
 * #160/#182: o tile de curtir alterna "Curtir" / "Descurtir" (a troca animada
 * em [AlbumLikeTile]) e o "Não curtir" fica sempre no fim do menu, gostando ou
 * não da faixa: ele é a avaliação negativa da conta, separada da curtida.
 */
@Composable
private fun AlbumTrackMenuList(
    song: Song,
    palette: ArtworkPalette,
    liked: Boolean,
    disliked: Boolean,
    canRate: Boolean,
    showDislike: Boolean,
    isOffline: Boolean,
    artistChoices: List<ArtistRef>,
    onChooseArtist: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onStartRadio: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onShowSongInfo: () -> Unit,
    onShare: (() -> Unit)? = null,
    onEditMetadata: (() -> Unit)? = null,
    onWriteFileTags: (() -> Unit)? = null,
    resolvingLinks: Boolean,
    localFile: Boolean = false,
    onReplaceLocalFile: (() -> Unit)? = null,
    onRemoveLocalRow: (() -> Unit)? = null,
    /** Ocultar/mostrar esta faixa neste álbum. Null fora da página de álbum. */
    onToggleHiddenInAlbum: (() -> Unit)? = null,
    /** True quando a faixa já está oculta neste álbum. */
    hiddenInAlbum: Boolean = false,
) {
    var drawnAny = false
    fun startsGroup(): Boolean = drawnAny.also { drawnAny = true }

    if (localFile) {
        LocalFileMenuRows(
            song = song,
            palette = palette,
            onEditMetadata = onEditMetadata,
            onWriteFileTags = onWriteFileTags,
            onReplaceFile = onReplaceLocalFile,
            onRemoveRow = onRemoveLocalRow,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist,
            onShowSongInfo = onShowSongInfo,
        )
        return
    }

    AlbumMenuPeekColumn(Modifier.fillMaxWidth()) {
        if (canRate || !isOffline) {
            // Marca o primeiro grupo já desenhado: sem isto, o startsGroup()
            // antes do rádio devolve false e o traço acima dele some.
            if (startsGroup()) IosMenuSeparator()
            IosMenuQuickActions {
                if (canRate) {
                    // #182: o mesmo tile, com a troca de glifo e rótulo animada
                    // (ver AlbumLikeTile logo abaixo da lista).
                    AlbumLikeTile(
                        liked = liked,
                        palette = palette,
                        onToggleLike = onToggleLike,
                    )
                }
                if (!isOffline) {
                    SongDownloadTile(song, palette, onDownload)
                }
                if (canRate) {
                    IosMenuQuickAction(
                        icon = SfIcons.AddToPlaylist,
                        label = stringResource(R.string.playlist_action),
                        onClick = onAddToPlaylist,
                    )
                }
            }
        }

        // Alone in its group, where the clip picker used to be: handing the
        // track over to the radio is a bigger ask than the two rows under it.
        if (startsGroup()) IosMenuSeparator()
        ActionRow(
            icon = SfIcons.Radio,
            label = stringResource(R.string.start_radio),
            accent = palette.accent,
            onClick = onStartRadio,
        )

        if (startsGroup()) IosMenuSeparator()
        ActionRow(
            icon = SfIcons.PlayNext,
            label = stringResource(R.string.play_next),
            accent = palette.accent,
            onClick = onPlayNext,
        )
        ActionRow(
            icon = SfIcons.PlayLast,
            label = stringResource(R.string.add_to_queue),
            onClick = onAddToQueue,
        )

        // Names where each one leads under it, as a menu's "Go to" does.
        if (startsGroup()) IosMenuSeparator()
        when (val id = song.albumId) {
            null -> if (resolvingLinks) {
                LoadingActionRow(SfIcons.Album, stringResource(R.string.open_album), palette)
            } else -> ActionRow(
                SfIcons.Album,
                stringResource(R.string.open_album),
                accent = palette.accent,
                description = song.albumName,
            ) { onOpenAlbum(id) }
        }
        when {
            artistChoices.size > 1 -> ActionRow(
                SfIcons.Artist,
                stringResource(R.string.open_artist),
                accent = palette.accent,
                description = song.artist.takeIf { it.isNotBlank() },
            ) { onChooseArtist() }
            else -> {
                val soloId = song.artistId?.takeIf { it.isNotBlank() }
                    ?: artistChoices.singleOrNull()?.browseId?.takeIf { it.isNotBlank() }
                when (soloId) {
                    null -> if (resolvingLinks) {
                        LoadingActionRow(SfIcons.Artist, stringResource(R.string.open_artist), palette)
                    }
                    else -> ActionRow(
                        SfIcons.Artist,
                        stringResource(R.string.open_artist),
                        accent = palette.accent,
                        description = song.artist.takeIf { it.isNotBlank() },
                    ) { onOpenArtist(soloId) }
                }
            }
        }
        ActionRow(SfIcons.Info, stringResource(R.string.song_info), accent = palette.accent, onClick = onShowSongInfo)
        onEditMetadata?.let {
            ActionRow(SfIcons.Pencil, stringResource(R.string.edit_tags), accent = palette.accent, onClick = it)
        }
        onWriteFileTags?.let {
            ActionRow(SfIcons.Storage, stringResource(R.string.tags_write), accent = palette.accent, onClick = it)
        }
        onShare?.let {
            ActionRow(icon = SfIcons.Share, label = stringResource(R.string.share), onClick = it)
        }

        // Último grupo, isolado pelo divisor: "Ocultar neste álbum" (ou
        // "Mostrar neste álbum") logo acima do "Não curtir", os dois juntos.
        // #182: o "Não curtir" fica SEMPRE visível para quem está logado,
        // curtindo ou não a faixa — ele é a avaliação negativa da conta (o
        // polegar para baixo do par curtir/não curtir), uma ação separada da
        // curtida; quem alterna "Curtir"/"Descurtir" é o tile de cima.
        if (onToggleHiddenInAlbum != null || showDislike) {
            IosMenuSeparator()
            onToggleHiddenInAlbum?.let { toggle ->
                ActionRow(
                    icon = if (hiddenInAlbum) SfIcons.AlbumPlusCircle else SfIcons.AlbumMinusCircle,
                    label = stringResource(
                        if (hiddenInAlbum) R.string.show_in_this_album else R.string.hide_in_this_album,
                    ),
                    accent = palette.accent,
                    onClick = toggle,
                )
            }
            if (showDislike) {
                ActionRow(
                    icon = if (disliked) SfIcons.ThumbsDownFill else SfIcons.ThumbsDown,
                    label = stringResource(R.string.dislike),
                    tint = if (disliked) palette.accent else null,
                    accent = palette.accent,
                    onClick = onToggleDislike,
                )
            }
        }
    }
}

/**
 * #182: o tile de curtir do menu da faixa na página de álbum, com a troca
 * animada. As medidas são as de [IosMenuQuickAction] (23dp de glifo, 12/15sp de
 * rótulo, 120ms de realce de toque e a pílula de 16dp); o que muda é que glifo,
 * cor e rótulo não piscam de um estado para o outro: o antigo sai em 70ms e o
 * novo entra em 90ms (160ms no total), na curva do app, sem mudar a altura da
 * fileira. Com "Reduzir animação" ligado, fica só um fade curto, sem escala.
 * O [IosMenuQuickAction] compartilhado não muda: os outros menus continuam
 * idênticos (a fileira do álbum ganha este irmão privado, com as mesmas medidas).
 */
@Composable
private fun RowScope.AlbumLikeTile(
    liked: Boolean,
    palette: ArtworkPalette,
    onToggleLike: () -> Unit,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val animatedPress = LocalAnimatedMenuPress.current
    val pressFill by animateColorAsState(
        targetValue = if (pressed) colors.pressed else Color.Transparent,
        animationSpec = tween(120),
        label = "likeTilePress",
    )
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val color = colors.label
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(if (animatedPress) pressFill else if (pressed) colors.pressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onToggleLike)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(23.dp), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = liked,
                transitionSpec = { likeSwapTransition(reduceMotion) },
                contentAlignment = Alignment.Center,
                label = "likeGlyph",
            ) { on ->
                Icon(
                    imageVector = if (on) SfIcons.StarFill else SfIcons.Star,
                    contentDescription = null,
                    tint = if (on) palette.accent else color,
                    modifier = Modifier.size(23.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        AnimatedContent(
            targetState = liked,
            transitionSpec = { likeSwapTransition(reduceMotion) },
            contentAlignment = Alignment.Center,
            label = "likeLabel",
        ) { on ->
            Text(
                text = stringResource(if (on) R.string.unlike else R.string.like),
                color = color,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** #182: a troca do tile de curtir — o antigo sai primeiro, o novo entra depois; sem cruzamento. */
private fun AnimatedContentTransitionScope<*>.likeSwapTransition(reduceMotion: Boolean): ContentTransform {
    if (reduceMotion) {
        val enter = fadeIn(tween(durationMillis = 90, delayMillis = 40))
        val exit = fadeOut(tween(durationMillis = 40))
        return (enter togetherWith exit).using(
            SizeTransform(clip = false) { _, _ -> tween(durationMillis = 130) },
        )
    }
    val enter = fadeIn(
        tween(durationMillis = 90, delayMillis = 70, easing = FastOutSlowInEasing),
    ) + scaleIn(
        initialScale = 0.86f,
        animationSpec = tween(
            durationMillis = 90,
            delayMillis = 70,
            easing = FastOutSlowInEasing,
        ),
    )
    val exit = fadeOut(
        tween(durationMillis = 70, easing = FastOutLinearInEasing),
    ) + scaleOut(
        targetScale = 0.94f,
        animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing),
    )
    return (enter togetherWith exit).using(
        SizeTransform(clip = false) { _, _ ->
            tween(durationMillis = 90, delayMillis = 70, easing = FastOutSlowInEasing)
        },
    )
}

/**
 * #182/#202: o seletor de artista do menu da faixa na página de álbum, quando
 * a faixa credita mais de um artista. É uma folha própria, no pé da tela, com
 * o mesmo material do menu da página (vidro BlurTint, vidro líquido ou sólido,
 * conforme o tema) e o mesmo realce de toque. Entra deslizando de baixo com a
 * mola do app (0,85 / 380), ou só com um fade curto com "Reduzir animação". O
 * toque fora e o voltar fecham.
 *
 * #202: atrás dela vai o MESMO fundo dos menus da página (a janela capturada,
 * desfocada e com véu de 50% — AlbumMenuBackdrop/AlbumMenuBackdropSurface), e
 * não mais um preto liso. A folha herda a foto do menu que a abriu — a mesma
 * abertura, sem tirar outra —, então o fundo não pisca na passagem.
 *
 * #202: a folha vai até o pé da tela, atrás da barra de navegação; o conteúdo
 * é que respeita a altura da barra (navigationBarsPadding na Column interna).
 *
 * O título é "Abrir artista" (R.string.open_artist), o mesmo rótulo que a
 * pessoa tocou, com o título da faixa embaixo; não há seta de voltar porque
 * não é mais uma página dentro do menu.
 *
 * [item] é não nulo enquanto a folha é querida; o último é mantido até a saída
 * terminar, como em [IosMenuPopover].
 */
@Composable
fun ArtistChoiceSheet(
    item: Song?,
    album: DetailPage?,
    palette: ArtworkPalette,
    albumBackground: Color?,
    glassTint: Color?,
    hazeState: HazeState?,
    onDismiss: () -> Unit,
    onOpen: (ArtistRef) -> Unit,
    /**
     * #202: o fundo capturado da página do álbum — o mesmo objeto que os menus
     * da página recebem (albumPageMenuBackdrop, em MainActivity). Null fora da
     * página de álbum, e aí fica o véu liso de sempre.
     */
    albumBackdrop: AlbumMenuBackdrop? = null,
) {
    var last by remember { mutableStateOf<Song?>(null) }
    // #195: o material da página de álbum é da abertura da folha, não da
    // página que estiver no topo quando ela sai. Escolher o artista troca a
    // página por baixo antes de a folha terminar de descer; guardar o último
    // valor mantém a folha na cor da página até sumir, sem piscar o menu
    // padrão do tema.
    var lastAlbumBackground by remember { mutableStateOf<Color?>(null) }
    var lastGlassTint by remember { mutableStateOf<Color?>(null) }
    var lastPalette by remember { mutableStateOf(palette) }
    if (item != null) {
        SideEffect {
            lastAlbumBackground = albumBackground
            lastGlassTint = glassTint
            lastPalette = palette
        }
    }
    if (item != null && item !== last) {
        SideEffect { last = item }
    }
    val shown = item ?: last ?: return
    val open = item != null
    val sheetAlbumBackground = if (open) albumBackground else lastAlbumBackground
    val sheetGlassTint = if (open) glassTint else lastGlassTint
    val sheetPalette = if (open) palette else lastPalette
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val progress = remember { Animatable(0f) }

    // #202: o fundo atrás da folha é o mesmo dos menus da página de álbum:
    // a janela capturada uma vez, desfocada com o gaussiano do Android (meia
    // tela) e com o véu de 50% de preto — AlbumMenuBackdropSurface, o que o
    // HeldContextMenu e o ⋮ da faixa já desenham. Com "reduzir desfoque
    // dinâmico" ligado não há captura e fica só o véu, como nos menus.
    val captureState = albumBackdrop
    val captureUp = captureState != null && !reduceDynamicBlur
    val view = LocalView.current
    var captureToken by remember { mutableStateOf<Int?>(null) }
    DisposableEffect(captureState) {
        onDispose {
            captureToken?.let { token -> captureState?.end(token) }
            captureToken = null
        }
    }

    LaunchedEffect(open) {
        if (open) {
            if (captureUp) {
                // O menu que abriu a folha ainda está de pé (sai em ~130 ms) e
                // já tem a foto: holdExisting herda a mesma foto em vez de
                // tirar outra — que pegaria o próprio véu e escureceria duas
                // vezes. Se ela ainda não settleu, espera o teto de sempre.
                captureToken?.let { token -> captureState?.end(token) }
                captureToken = captureState?.begin(view, holdExisting = true)
                withTimeoutOrNull(ALBUM_MENU_CAPTURE_WAIT_MS) {
                    snapshotFlow { captureState?.settled == true }.first { it }
                }
            }
            progress.animateTo(
                1f,
                if (reduceMotion) {
                    tween(durationMillis = 120, easing = LinearEasing)
                } else {
                    spring(dampingRatio = 0.85f, stiffness = 380f)
                },
            )
        } else {
            progress.animateTo(
                0f,
                tween(
                    durationMillis = if (reduceMotion) 100 else 180,
                    easing = FastOutSlowInEasing,
                ),
            )
            // #202: a folha saiu; solta a captura. O menu que a abriu já soltou
            // a dele no fim da saída, e a foto morre com a última abertura.
            captureToken?.let { token -> captureState?.end(token) }
            captureToken = null
            last = null
            // #195: a folha saiu; o material da página de álbum não vale mais
            // para a próxima abertura.
            lastAlbumBackground = null
            lastGlassTint = null
        }
    }
    BackHandler(enabled = open) { onDismiss() }

    val artists = creditedArtistsOf(shown)
    // #202: as fotos das linhas vêm do cache do #183 (AppleArtistPhotos:
    // memória + artist-photos.tsv), o mesmo do avatar do cabeçalho do álbum —
    // já aquecido na abertura do álbum para TODOS os artistas creditados (ver
    // MainActivity). O contador recompõe a linha se alguma chegar depois.
    var photoVersion by remember { mutableStateOf(0) }
    val albumTitles = remember(album?.browseId) { album?.appleCatalogue().orEmpty() }
    LaunchedEffect(shown.videoId, open, albumTitles) {
        if (!open) return@LaunchedEffect
        artists.forEach { ref ->
            launch {
                if (albumTitles.isNotEmpty()) {
                    AppleArtistPhotos.photoFor(ref.name, catalogue = { albumTitles })
                }
                photoVersion++
            }
        }
    }

    val dark = sheetPalette.background.luminance() < 0.5f
    val scrim = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
    val fallbackColors = iosMenuColors()
    val colors = sheetAlbumBackground?.let { albumIosMenuColors(it) } ?: fallbackColors

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxHeight = maxHeight
        val travel = with(LocalDensity.current) { boxHeight.toPx() }
        Box(
            Modifier
                .fillMaxSize()
                // #202: com a captura de pé, o fundo entra já no primeiro
                // quadro (é o mesmo do menu que saiu, sem piscar); sem ela, o
                // véu liso de sempre, que entra com a folha.
                .graphicsLayer { alpha = if (open && captureUp) 1f else progress.value.coerceIn(0f, 1f) }
                .then(if (captureUp) Modifier else Modifier.background(scrim))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = open,
                    onClick = onDismiss,
                ),
        ) {
            if (captureUp && captureState != null) {
                AlbumMenuBackdropSurface(state = captureState)
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                // #202: sem navigationBarsPadding nem margem de baixo: a folha
                // desce até o pé da tela e cobre a área da barra de navegação
                // (como uma bottom sheet do iOS que sangra até o fim). O
                // espaço da barra é respeitado pelo conteúdo, na Column.
                .padding(horizontal = 14.dp)
                .padding(top = 12.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .pointerInput(Unit) {}
                .graphicsLayer {
                    val p = progress.value
                    translationY = if (reduceMotion) 0f else (1f - p) * travel
                    if (reduceMotion) alpha = p.coerceIn(0f, 1f)
                }
                .iosMenuShadow()
                .iosMenuPanel(
                    colors = colors,
                    translucent = true,
                    hazeState = hazeState,
                    fillOverride = sheetAlbumBackground,
                    rimOverride = colors.rim,
                    rimWidthOverride = colors.rimWidth,
                    castsShadow = false,
                    legacyAlbumBackground = sheetAlbumBackground,
                    glassTint = sheetGlassTint,
                ),
        ) {
            CompositionLocalProvider(
                LocalIosMenuColors provides colors,
                LocalAnimatedMenuPress provides true,
            ) {
                MaterialTheme(
                    colorScheme = MaterialTheme.colorScheme.copy(
                        primary = colors.label,
                        error = colors.label,
                    ),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            // #202: a altura da barra de navegação entra como
                            // respiro do conteúdo, dentro do material da folha.
                            .navigationBarsPadding()
                            .padding(bottom = 8.dp),
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(width = 36.dp, height = 4.dp)
                                    .clip(CircleShape)
                                    .background(colors.secondaryLabel.copy(alpha = 0.35f)),
                            )
                        }
                        Text(
                            text = stringResource(R.string.open_artist),
                            color = colors.label,
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = shown.title,
                            color = colors.secondaryLabel,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        IosMenuSeparator(colors)
                        artists.forEach { artist ->
                            ArtistChoiceRow(
                                artist = artist,
                                photoVersion = photoVersion,
                                colors = colors,
                                onClick = { onOpen(artist) },
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}

/** #182/#202: uma linha do seletor de artista: retrato de 26dp e o nome, 48dp de alvo. */
@Composable
private fun ArtistChoiceRow(
    artist: ArtistRef,
    photoVersion: Int,
    colors: IosMenuColors,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressFill by animateColorAsState(
        targetValue = if (pressed) colors.pressed else Color.Transparent,
        animationSpec = tween(120),
        label = "artistChoicePress",
    )
    // #202: o retrato quadrado do mesmo cache do cabeçalho (o og:image do
    // Apple Music passado para 720x720, quando é o banner 1200x630), pelo
    // nome do artista — não depende mais de browseId nem do cache em memória
    // do AppleArtistArtRepository, que só era pedido quando a folha abria.
    val photoUrl = remember(artist.name, photoVersion) {
        AppleArtistPhotos.cached(artist.name)?.let { AppleArtistPhotos.portraitUrl(it) }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(pressFill)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(colors.label.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            if (photoUrl != null) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = SfIcons.Artist,
                    contentDescription = null,
                    tint = colors.label,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = artist.name,
            color = colors.label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.3).sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The download of one track as a tile, with the same three states the
 * album header's own button has.
 *
 * State, cancellation and deletion are read and answered here rather than
 * threaded through the menu's signature, exactly as [DownloadRow] does
 * for the row version: they change while the menu is open, and the caller
 * has nothing to add to them.
 */
@Composable
private fun RowScope.SongDownloadTile(
    song: Song,
    palette: ArtworkPalette,
    onDownload: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active by Downloads.active.collectAsStateWithLifecycle()
    val saved by Downloads.saved.collectAsStateWithLifecycle()
    val recorded = saved[song.videoId]
    val file by produceState(recorded?.let(Uri::parse), song.videoId, recorded) {
        value = Downloads.savedUri(context, song.videoId)
    }
    DisposableEffect(song.videoId) {
        onDispose { Downloads.dismissFailure(song.videoId) }
    }

    val error = MaterialTheme.colorScheme.error
    val running = active[song.videoId]
    // Um controle só para os três estados, como o do cabeçalho: é ele que
    // escolhe o glifo, o rótulo e o que o toque faz, em vez de cada ramo
    // dizer o seu.
    val download = rememberDownloadAction(
        state = when {
            running is DownloadState.Queued || running is DownloadState.Running ->
                DOWNLOAD_STATE_PROGRESS
            file != null -> DOWNLOAD_STATE_DOWNLOADED
            else -> DOWNLOAD_STATE_DOWNLOAD
        },
        title = song.title,
        downloadLabel = stringResource(R.string.download),
        resetKey = song.videoId,
        onDownload = onDownload,
        // Cancelar e apagar leem o mesmo Downloads que o cabeçalho lê: isto
        // não precisa chegar pelo menu.
        onCancel = { Downloads.cancel(song.videoId) },
        onRemove = { scope.launch { Downloads.delete(context, song.videoId) } },
    )
    // Só os dois estados em andamento têm fração: nos outros o glifo é
    // estático e nenhum anel é desenhado.
    val fraction = when (running) {
        is DownloadState.Running -> running.fraction
        is DownloadState.Queued -> 0f
        else -> null
    }

    if (running is DownloadState.Failed) {
        IosMenuQuickAction(
            icon = SfIcons.ErrorOutline,
            label = stringResource(R.string.retry),
            tint = error,
            onClick = onDownload,
        )
        return
    }

    IosMenuQuickAction(
        // A fila mantém a palavra dela: "Baixando" só é verdade depois que o
        // primeiro byte chegou.
        label = if (running is DownloadState.Queued) {
            stringResource(R.string.queued)
        } else {
            download.label
        },
        enabled = download.enabled,
        onClick = download.onClick,
    ) { _ ->
        DownloadGlyph(
            action = download,
            tint = palette.accent,
            activeTint = palette.accent,
            size = 23.dp,
            armedTint = error,
            progressFraction = fraction,
        )
    }
}

/**
 * Row density and layout, set by whichever surface the rows are drawn on: the
 * playlist picker's sheet, or a menu panel.
 */
internal enum class ActionRowStyle { Sheet, Menu }

internal val LocalActionRowStyle = staticCompositionLocalOf { ActionRowStyle.Sheet }

/**
 * The popup's colours: the iOS menu panel's own, so the menu reads the same in
 * light and dark whatever the artwork is. Shaped as an [ArtworkPalette] so every
 * row below takes it exactly as it takes a sleeve's.
 */
@Composable
private fun neutralMenuPalette(): ArtworkPalette {
    val accent = MaterialTheme.colorScheme.primary
    val colors = iosMenuColors()
    return remember(accent, colors) {
        ArtworkPalette(
            background = colors.fill,
            wash = colors.fill,
            elevated = colors.fill,
            accent = accent,
            onBackground = colors.label,
            onBackgroundVariant = colors.secondaryLabel,
            divider = colors.separator,
        )
    }
}

/**
 * One row carrying the whole life of a download: start it, watch it, cancel it,
 * and delete what it produced.
 *
 * A row rather than a screen because that is the size of the decision. The
 * files land in the device's own Music folder, which already has a manager
 * — the Files app — and building a second one inside this app would be
 * duplicating it in a worse place. What this app uniquely knows is which *song*
 * a file belongs to, and that is exactly what this row says.
 *
 * The state comes straight from [Downloads] rather than through the caller: it
 * changes while the menu is open, and threading a flow through the menu's
 * signature would buy nothing over reading it where it's drawn — the same
 * arrangement the sleep timer row already uses.
 */
@Composable
private fun DownloadRow(song: Song, palette: ArtworkPalette, isOffline: Boolean, onDownload: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active by Downloads.active.collectAsStateWithLifecycle()
    val saved by Downloads.saved.collectAsStateWithLifecycle()

    // The record is a claim about a folder the user manages themselves, so it
    // is checked against the disk rather than trusted — re-checked whenever the
    // record for this track changes, which is what makes the row settle onto
    // "Saved" the moment a download finishes.
    //
    // Seeded with the record rather than with null so that moment isn't a
    // flicker: a finished download clears the running state and writes the
    // record in the same breath, and starting pessimistic would show "Download"
    // again for as long as the check off the main thread takes.
    val recorded = saved[song.videoId]
    val file by produceState(recorded?.let(Uri::parse), song.videoId, recorded) {
        value = Downloads.savedUri(context, song.videoId)
    }

    // A failure is worth stating once. Leaving it set would have the row still
    // reporting last week's dead connection the next time the menu is opened.
    DisposableEffect(song.videoId) {
        onDispose { Downloads.dismissFailure(song.videoId) }
    }

    when (val state = active[song.videoId]) {
        is DownloadState.Queued -> ActionRow(
            icon = SfIcons.Download,
            label = stringResource(R.string.queued),
            value = stringResource(R.string.cancel),
            accent = palette.accent,
        ) { Downloads.cancel(song.videoId) }

        is DownloadState.Running -> ActionRow(
            icon = SfIcons.Download,
            label = stringResource(R.string.download_notification_title),
            // Indeterminate until the first response names a length; a
            // stuck "0%" reads as broken where a bare label reads as starting.
            value = if (state.fraction > 0f) "${(state.fraction * 100).toInt()}%" else null,
            tint = palette.accent,
            accent = palette.accent,
        ) { Downloads.cancel(song.videoId) }

        is DownloadState.Failed -> ActionRow(
            icon = SfIcons.ErrorOutline,
            label = state.reason,
            value = stringResource(R.string.retry),
            // Not the artwork's colour: a failure has to stay legible as a
            // failure whatever the sleeve happens to be tinted.
            tint = MaterialTheme.colorScheme.error,
            accent = MaterialTheme.colorScheme.error,
            onClick = onDownload,
        )

        null -> if (file != null) {
            ActionRow(
                icon = SfIcons.DownloadFill,
                label = stringResource(R.string.saved_to_downloads),
                value = stringResource(R.string.delete),
                tint = palette.accent,
                accent = palette.accent,
            ) { scope.launch { Downloads.delete(context, song.videoId) } }
        } else if (!isOffline) {
            ActionRow(
                icon = SfIcons.Download,
                label = stringResource(R.string.download),
                accent = palette.accent,
                onClick = onDownload,
            )
        }
    }
}

/**
 * Sends a device file to the WebDAV server. Sits beside the download row
 * because it is the same idea in the other direction — and like that row it
 * reads its state where it is drawn rather than threading it through the
 * menu's signature.
 *
 * Shown only for readable local files. A track already on the server, or a
 * stream with no bytes on this device, has nothing to send up.
 */
@Composable
private fun WebDavUploadRow(
    song: Song,
    palette: ArtworkPalette,
    isOffline: Boolean,
    onUpload: (() -> Unit)?,
) {
    onUpload ?: return
    if (!isOffline || !WebDavUploads.isUploadable(song)) return
    val active by WebDavUploads.active.collectAsStateWithLifecycle()
    when (val state = active[song.videoId]) {
        is WebDavUploads.TrackState.Running -> ActionRow(
            icon = SfIcons.Upload,
            label = stringResource(R.string.upload_to_webdav),
            value = "${(state.fraction * 100).toInt()}%",
            tint = palette.accent,
            accent = palette.accent,
            // In flight already; there is no cancel, so the row only reports.
            onClick = {},
        )
        is WebDavUploads.TrackState.Failed -> ActionRow(
            icon = SfIcons.Upload,
            label = state.reason,
            value = stringResource(R.string.try_again),
            tint = MaterialTheme.colorScheme.error,
            accent = MaterialTheme.colorScheme.error,
            onClick = onUpload,
        )
        else -> ActionRow(
            icon = SfIcons.Upload,
            label = stringResource(R.string.upload_to_webdav),
            accent = palette.accent,
            onClick = onUpload,
        )
    }
}

/** End of track or a duration, plus a way out once one is running. */
@Composable
private fun SleepTimerPicker(palette: ArtworkPalette, onBack: () -> Unit) {
    val chosen by SleepTimer.minutes.collectAsStateWithLifecycle()
    val afterTrack by SleepTimer.afterTrack.collectAsStateWithLifecycle()
    val countdown = sleepTimerCountdown()
    // A running timer no preset matches is a custom one: the row ticks and names it.
    val custom = chosen?.takeIf { it !in SleepTimer.PRESETS }
    var pickingCustom by remember { mutableStateOf(false) }

    if (pickingCustom) {
        CustomSleepTimerPage(
            palette = palette,
            initialMinutes = custom ?: 90,
            onBack = { pickingCustom = false },
            onStart = { minutes ->
                SleepTimer.start(minutes)
                onBack()
            },
        )
        return
    }

    Column(Modifier.fillMaxWidth()) {
        SleepTimerHeader(
            title = stringResource(R.string.sleep_timer),
            subtitle = when {
                countdown != null -> stringResource(R.string.pause_countdown, countdown)
                afterTrack -> stringResource(R.string.pause_after_song)
                else -> stringResource(R.string.pause_after_a_while)
            },
            onBack = onBack,
        )
        HorizontalDivider(thickness = 0.5.dp, color = palette.divider)

        // Finishing the song is the one people reach for at the end of a
        // listen, so it leads rather than sitting under the durations.
        SleepOption(
            label = stringResource(R.string.after_this_song),
            selected = afterTrack,
            accent = palette.accent,
        ) {
            SleepTimer.startAfterTrack()
            onBack()
        }
        SleepTimer.PRESETS.forEach { minutes ->
            SleepOption(
                label = if (minutes == 60) {
                    stringResource(R.string.one_hour)
                } else {
                    pluralStringResource(R.plurals.minute_count, minutes, minutes)
                },
                selected = minutes == chosen,
                accent = palette.accent,
            ) {
                SleepTimer.start(minutes)
                onBack()
            }
        }
        SleepOption(
            label = custom?.let {
                stringResource(R.string.sleep_timer_custom) + " · " + sleepDuration(it)
            } ?: stringResource(R.string.sleep_timer_custom),
            selected = custom != null,
            accent = palette.accent,
        ) { pickingCustom = true }

        HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
        val fadeOut by AppSettings.sleepTimerFadeOut.collectAsStateWithLifecycle()
        IosMenuRow(
            label = stringResource(R.string.sleep_timer_fade_out),
            icon = if (fadeOut) SfIcons.Check else null,
            onClick = { AppSettings.setSleepTimerFadeOut(!fadeOut) },
            iconTint = palette.accent,
        )

        if (chosen != null || afterTrack) {
            ActionRow(SfIcons.Close, stringResource(R.string.turn_off_timer), accent = palette.accent) {
                SleepTimer.cancel()
                onBack()
            }
        }
    }
}

/**
 * Back arrow, title and a line under it — the top of the panel's own pages.
 * The title at the size of a menu row's label, as the heading of a menu's own
 * sub-page, not a page's.
 */
@Composable
private fun SleepTimerHeader(title: String, subtitle: String, onBack: () -> Unit) {
    val colors = iosMenuColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 22.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                SfIcons.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = colors.label,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.3).sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.label,
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                color = colors.secondaryLabel,
            )
        }
    }
}

/**
 * Any length up to twelve hours, set the way the player's lyrics offset is:
 * a large readout over the player's own thin slider, with − and + for a
 * single step either way. A page of this menu rather than an alert on top
 * of it, so it stays on the panel like the presets it sits with.
 */
@Composable
private fun CustomSleepTimerPage(
    palette: ArtworkPalette,
    initialMinutes: Int,
    onBack: () -> Unit,
    onStart: (Int) -> Unit,
) {
    var minutes by remember { mutableIntStateOf(initialMinutes) }
    val foreground = MaterialTheme.colorScheme.onBackground
    val readout = iosMenuColors().label

    Column(Modifier.fillMaxWidth()) {
        SleepTimerHeader(
            title = stringResource(R.string.sleep_timer_custom),
            subtitle = stringResource(R.string.pause_after_a_while),
            onBack = onBack,
        )
        HorizontalDivider(thickness = 0.5.dp, color = palette.divider)

        Text(
            text = sleepDuration(minutes),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = readout,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepButton(
                label = "−",
                contentDescription = stringResource(R.string.less),
                enabled = minutes > SleepTimer.STEP_MINUTES,
            ) { minutes -= SleepTimer.STEP_MINUTES }
            ThinSlider(
                value = SleepTimer.fractionOf(minutes),
                onValueChange = { minutes = SleepTimer.minutesAt(it) },
                idleHeight = 6.dp,
                activeHeight = 10.dp,
                activeColor = foreground.copy(alpha = 0.92f),
                inactiveColor = foreground.copy(alpha = 0.26f),
                modifier = Modifier.weight(1f),
            )
            StepButton(
                label = "+",
                contentDescription = stringResource(R.string.more),
                enabled = minutes < SleepTimer.MAX_MINUTES,
            ) { minutes += SleepTimer.STEP_MINUTES }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
        ActionRow(SfIcons.SleepTimer, stringResource(R.string.start_sleep_timer), accent = palette.accent) {
            onStart(minutes)
        }
    }
}

@Composable
private fun StepButton(
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { this.contentDescription = contentDescription },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) iosMenuColors().label else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f),
        )
    }
}

/** "45 min", or "1h 25m" from an hour up. */
@Composable
private fun sleepDuration(minutes: Int): String = if (minutes >= 60) {
    stringResource(R.string.hours_minutes_short, minutes / 60, minutes % 60)
} else {
    stringResource(R.string.minutes_short, minutes)
}

@Composable
private fun SleepOption(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    // The tick leads, in the glyph column, as a menu's picker marks its choice.
    IosMenuRow(
        label = label,
        icon = if (selected) SfIcons.Check else null,
        onClick = onClick,
        iconTint = accent,
    )
}

/** What the sleep timer row shows on the right, or null when none is armed. */
@Composable
private fun sleepTimerStatus(): String? {
    val afterTrack by SleepTimer.afterTrack.collectAsStateWithLifecycle()
    return sleepTimerCountdown() ?: stringResource(R.string.after_this_song).takeIf { afterTrack }
}

/** Live "m:ss" until the sleep timer fires, or null when none is running. */
@Composable
private fun sleepTimerCountdown(): String? {
    val deadline by SleepTimer.deadline.collectAsStateWithLifecycle()
    val remaining by produceState<Long?>(initialValue = SleepTimer.remainingMs(), deadline) {
        while (deadline != null) {
            value = SleepTimer.remainingMs()
            delay(1_000)
        }
        value = null
    }
    return remaining?.let {
        val seconds = it / 1000
        "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
    }
}

/**
 * One line of an actions list: an iOS menu row on a menu panel, a full-width
 * row on the playlist picker's sheet — so the two read as the same control
 * rather than as two lists that happen to look alike.
 *
 * [tint] is for rows whose icon carries state — a filled heart on a liked
 * track — and is otherwise the ordinary foreground. [accent] colours the
 * trailing [value], and defaults to the app's own red; a surface with an
 * accent of its own passes that instead, so the row belongs to what it is
 * drawn on.
 */
@Composable
internal fun ActionRow(
    icon: ImageVector,
    label: String,
    value: String? = null,
    tint: Color? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    /** A dimmer second line — only the popup draws it, as iOS menus do. */
    description: String? = null,
    onClick: () -> Unit,
) {
    if (LocalActionRowStyle.current == ActionRowStyle.Menu) {
        IosMenuRow(
            label = label,
            icon = icon,
            onClick = onClick,
            description = description,
            value = value,
            iconTint = tint,
            valueColor = accent,
            enabled = enabled,
        )
        return
    }
    val foreground = MaterialTheme.colorScheme.onBackground
    val alpha = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = (tint ?: foreground).copy(alpha = alpha),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = foreground.copy(alpha = alpha),
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = accent.copy(alpha = alpha),
                maxLines = 1,
            )
        }
    }
}

/**
 * Stands in for [ActionRow] while whether it belongs on the menu at all is
 * still unknown — "Open album" or "Open artist" before the lookup for their
 * ids has come back. A spinner rather than the row simply being missing, so
 * it doesn't read as decided against until it actually is.
 */
@Composable
private fun LoadingActionRow(icon: ImageVector, label: String, palette: ArtworkPalette) {
    IosMenuRow(label = label, icon = icon, onClick = null, enabled = false) {
        CircularProgressIndicator(
            color = palette.onBackgroundVariant,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * The track the playlist picker is adding, drawn at its head — the same track
 * the menu it was opened from was about.
 *
 * [title] is set when that track's artwork and artist preview an album instead.
 *
 * [subtitleColor] is for ground other than the flat theme background, where
 * the usual dim grey may not hold.
 */
@Composable
internal fun SheetTrackHeader(
    song: Song,
    modifier: Modifier = Modifier,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    title: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = song.artworkAt(ROW_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .trackArtSize(52.dp, song.isVideo)
                .clip(RoundedCornerShape(8.dp))
                .thumbnailBorder(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (title == null) {
                ExplicitSongTitle(
                    song = song,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The heading over a sheet's second half — "Add to playlist". */
@Composable
internal fun SheetHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 4.dp),
    )
}

/**
 * O menu de uma faixa que está no celular: o que existe para um arquivo,
 * na ordem do menu do álbum. Rádio, curtir, baixar, compartilhar e a
 * escolha de versão não existem para um arquivo, e por isso não estão
 * aqui, nem desligados.
 */
@Composable
private fun LocalFileMenuRows(
    song: Song,
    palette: ArtworkPalette,
    onEditMetadata: (() -> Unit)?,
    onWriteFileTags: (() -> Unit)?,
    onReplaceFile: (() -> Unit)?,
    onRemoveRow: (() -> Unit)?,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onShowSongInfo: () -> Unit,
) {
    var drawnAny = false
    fun startsGroup(): Boolean = drawnAny.also { drawnAny = true }

    AlbumMenuPeekColumn(Modifier.fillMaxWidth()) {
        if (startsGroup()) IosMenuSeparator()
        onEditMetadata?.let {
            ActionRow(SfIcons.Pencil, stringResource(R.string.edit_tags), accent = palette.accent, onClick = it)
        }
        onWriteFileTags?.let {
            ActionRow(SfIcons.Storage, stringResource(R.string.tags_write), accent = palette.accent, onClick = it)
        }
        onReplaceFile?.let {
            ActionRow(SfIcons.Phone, stringResource(R.string.local_file_replace), accent = palette.accent, onClick = it)
        }

        if (startsGroup()) IosMenuSeparator()
        ActionRow(SfIcons.PlayNext, stringResource(R.string.play_next), accent = palette.accent, onClick = onPlayNext)
        ActionRow(SfIcons.PlayLast, stringResource(R.string.add_to_queue), onClick = onAddToQueue)

        if (startsGroup()) IosMenuSeparator()
        song.albumId?.let { id ->
            ActionRow(
                SfIcons.Album,
                stringResource(R.string.open_album),
                accent = palette.accent,
                description = song.albumName,
            ) { onOpenAlbum(id) }
        }
        song.artistId?.let { id ->
            ActionRow(
                SfIcons.Artist,
                stringResource(R.string.open_artist),
                accent = palette.accent,
                description = song.artist.takeIf { it.isNotBlank() },
            ) { onOpenArtist(id) }
        }
        ActionRow(SfIcons.Info, stringResource(R.string.song_info), accent = palette.accent, onClick = onShowSongInfo)

        onRemoveRow?.let {
            IosMenuSeparator()
            ActionRow(
                SfIcons.Trash,
                stringResource(R.string.local_file_remove),
                tint = MaterialTheme.colorScheme.error,
                accent = MaterialTheme.colorScheme.error,
                onClick = it,
            )
        }
    }
}
