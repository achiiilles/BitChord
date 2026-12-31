package com.music.bitchord.ui.components

import com.music.bitchord.ui.icons.SfIcons
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UserPlaylist
import com.music.bitchord.data.metadata.LocalTrackRows
import com.music.bitchord.download.DownloadState
import com.music.bitchord.download.Downloads

/**
 * The album or playlist a long-press is acting on.
 *
 * Deliberately not one of the browse models: every surface in the app describes
 * a release with a different type — a [com.music.bitchord.data.model.ShelfItem]
 * on the home feed, a [com.music.bitchord.data.model.BrowseItem] in search, a
 * [com.music.bitchord.data.model.DetailPage] on the page itself, a plain album
 * name on the Local Music tab — and the menu needs the same five things from
 * all of them.
 */
data class BrowseTarget(
    /**
     * What to fetch the track list with, or null when there is nothing to
     * fetch: a Local Music album is a grouping of rows already on screen, not
     * a page anything can be asked for.
     */
    val browseId: String?,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String? = null,
    val type: BrowseType = BrowseType.OTHER,
    /**
     * The tracks already in hand. Empty for a card whose page was never
     * opened — the queue actions then fetch the listing themselves, which is
     * why they are offered either way.
     */
    val songs: List<Song> = emptyList(),
    /**
     * Set when this is one of the account's own playlists, which is the only
     * case where renaming and deleting are things that can be done to it.
     *
     * Filled in where the menu is raised rather than by whatever built the
     * target: only the playlist's own page states who made it, so for a card
     * this has to be sent for and arrives after the menu is already up. Left
     * null by every caller, and null is also the honest answer while the
     * question is still out.
     */
    val playlist: UserPlaylist? = null,
    /**
     * False when the menu was opened from the page it would otherwise navigate
     * to — the release page's own overflow. Play, Shuffle and Open are already
     * on that page, so there they are left off the menu.
     */
    val fromCard: Boolean = true,
    /**
     * The id this release is recorded under in [com.music.bitchord.download.Downloads.collections],
     * when it was downloaded whole — set so [onDelete] in the caller can offer
     * "Delete download" alongside (or instead of) deleting the account's own
     * copy.
     *
     * Left for the caller to resolve rather than derived here: a card off the
     * Local Music screen has no browse id to derive it from at all (see
     * `albumEntries` in `LocalMusicScreen`), while a real page's id needs
     * `Downloads.recordIdOf` run on it first for a downloaded playlist. Both are
     * questions about the download record, not about what this menu is.
     */
    val downloadId: String? = null,
)

/**
 * Long-press menu for an album or playlist — the collection-level counterpart
 * to [SongActionsMenu], and like it only the rows: the frame is the host's,
 * [IosMenuPopover] off a ⋯ or [HeldContextMenu] under a held card.
 *
 * Every action is optional, and which ones a caller passes is how the same
 * menu serves a card on the home feed and the page that card opens. A card
 * has no other way to play its album without navigating to it, so it gets Play
 * and Shuffle; the page's own header already carries both, so there they are
 * null and the menu is the queue rows and the download.
 *
 * The queue rows are always offered. They are the reason this menu exists: a
 * release is exactly the kind of thing someone wants *after* what is playing
 * rather than instead of it, and until now the only way to queue one was to
 * open it and long-press its tracks one at a time.
 *
 * Deleting asks a second time, in place. A playlist is the only thing in this
 * app whose loss can't be undone by tapping the same row again, and a
 * mis-tapped card in a shelf is exactly how it would happen.
 */
@Composable
fun BrowseActionsMenu(
    target: BrowseTarget,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    modifier: Modifier = Modifier,
    onPlay: (() -> Unit)? = null,
    /** True quando este alvo já está tocando: o tile de Tocar vira pause. */
    playingThisTarget: Boolean = false,
    /** Pausa a reprodução, para o tile em estado de pausa. */
    onPause: (() -> Unit)? = null,
    onShuffle: (() -> Unit)? = null,
    onAddToPlaylists: (() -> Unit)? = null,
    onCreateMix: (() -> Unit)? = null,
    /** Removes the saved album from the account library, not its downloaded files. */
    onRemoveFromLibrary: (() -> Unit)? = null,
    /** True only for the album page's own top-bar menu. */
    albumHeaderLayout: Boolean = false,
    /**
     * True só para o card de uma das seções da página de álbum. Fora dela o
     * card mantém o tile de antes, então Início, busca e biblioteca não mudam.
     */
    albumPageCard: Boolean = false,
    /** Null while the page has not resolved whether this album is saved. */
    librarySaved: Boolean? = null,
    onToggleLibrary: (() -> Unit)? = null,
    /** Null where the menu was opened from the page it would navigate to. */
    onOpen: (() -> Unit)? = null,
    onDownloadAll: (() -> Unit)? = null,
    /**
     * Calls off a download already running for this release, the way the
     * release header's own button does. Null leaves the tile reporting progress
     * without answering taps.
     */
    onCancelDownload: (() -> Unit)? = null,
    /**
     * Shares the release's own YouTube Music link — the album/playlist
     * counterpart to a track's own Share tile in [SongActionsMenu]. Null for
     * anything with no such link to share: an artist card, or a page built
     * from something other than a real browse id (a Local Music grouping).
     */
    onShare: (() -> Unit)? = null,
    /**
     * Set whenever [target] is a playlist, regardless of who owns it — pinning
     * doesn't touch the account, only what sits at the top of this device's
     * Library tab. Null everywhere else (albums, artists), where "pin" has
     * nothing to mean.
     */
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onRename: ((String) -> Unit)? = null,
    /**
     * Opens the reorder page for one of the account's own playlists — set
     * under the same rule as [onRename], since YouTube refuses to rearrange a
     * playlist the account only saved.
     */
    onReorder: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    /**
     * Removes the files this release was downloaded as, when it was downloaded
     * whole — see [BrowseTarget.downloadId]. Independent of [onDelete]: that one
     * deletes the playlist from the account, this one only ever touches what's
     * on the device, so both can be offered together for an owned playlist that
     * also happens to be downloaded.
     */
    onDeleteDownload: (() -> Unit)? = null,
    /**
     * Rename: a text field and its keyboard have no place on a menu floating
     * over the page, so the row hands the job to the host, which raises a
     * sheet holding only the form — this, composed again with [startRenaming].
     */
    onRenameInSheet: (() -> Unit)? = null,
    startRenaming: Boolean = false,
    /**
     * Abre o editor de metadados; o host levanta a folha. Só aparece no ⋮ do
     * cabeçalho do álbum e no card de álbum: playlist e artista não têm o que
     * editar.
     */
    onEditMetadata: (() -> Unit)? = null,
    /**
     * Abre o seletor de arquivo do celular para encaixar uma faixa neste
     * álbum. Só o menu do cabeçalho da página de álbum passa isto: é lá que
     * as faixas estão em mãos para a posição padrão ser o fim da lista — de
     * um card cuja página nunca abriu ela nasceria 1.
     */
    onAddLocalTrack: (() -> Unit)? = null,
) {
    var renaming by remember { mutableStateOf(startRenaming) }
    var confirmingDelete by remember { mutableStateOf(false) }
    var confirmingDeleteDownload by remember { mutableStateOf(false) }

    val playlist = target.playlist
    val useAlbumHeaderLayout = albumHeaderLayout &&
        !target.fromCard &&
        target.type == BrowseType.ALBUM
    if (renaming && playlist != null && onRename != null) {
        RenamePlaylistForm(
            playlist = playlist,
            onBack = { renaming = false },
            onRename = onRename,
            modifier = modifier,
        )
        return
    }


    CompositionLocalProvider(LocalActionRowStyle provides ActionRowStyle.Menu) {
        Column(
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            if (useAlbumHeaderLayout) {
                // Ordered by how the menu is actually used, top first: the
                // quick row holds the frequent, reversible verbs for this
                // album (save, download, mix, playlist); below it the
                // listening intent (play, shuffle, next, queue), then the
                // tail — share, the rare customise, and the one destructive
                // row alone at the end, where a reaching thumb cannot land
                // on it by mistake.
                // No library toggle here: the header's star button owns
                // saving this album. Two controls for one act, with two
                // different glyphs, was the incongruence this layout had.
                IosMenuQuickActions {
                    val active by Downloads.active.collectAsStateWithLifecycle()
                    val requested by Downloads.requested.collectAsStateWithLifecycle()
                    val saved by Downloads.saved.collectAsStateWithLifecycle()
                    val waiting = target.browseId?.let { requested[it] }.orEmpty().any { id ->
                        when (active[id]) {
                            is DownloadState.Queued, is DownloadState.Running -> true
                            else -> false
                        }
                    }
                    val ids = remember(target.songs) {
                        target.songs.filterNot { LocalTrackRows.isLocal(it.videoId) }
                            .mapTo(HashSet()) { it.videoId }
                    }
            val downloaded = !waiting && ids.isNotEmpty() && ids.all { it in saved }

                    // A fração do álbum inteiro, como a do cabeçalho: salvas
                    // contam 1, rodando contam a fração dela, o resto 0.
                    val requestedIds = target.browseId?.let { requested[it] }.orEmpty()
                    val albumFraction = if (requestedIds.isEmpty()) {
                        null
                    } else {
                        (requestedIds.sumOf { id ->
                            when {
                                id in saved -> 1.0
                                else -> (active[id] as? DownloadState.Running)?.fraction?.toDouble() ?: 0.0
                            }
                        } / requestedIds.size).toFloat()
                    }
                    val downloadAction = rememberDownloadAction(
                        // No "loading" state here: off a card the tracks are
                        // not in hand yet, and tapping is what fetches them.
                        state = when {
                            waiting -> DOWNLOAD_STATE_PROGRESS
                            downloaded -> DOWNLOAD_STATE_DOWNLOADED
                            else -> DOWNLOAD_STATE_DOWNLOAD
                        },
                        title = target.title,
                        downloadLabel = stringResource(R.string.download),
                        resetKey = target.browseId,
                        onDownload = onDownloadAll,
                        onCancel = onCancelDownload,
                        onRemove = onDeleteDownload,
                    )
                    IosMenuQuickAction(
                        label = downloadAction.label,
                        enabled = downloadAction.enabled,
                        onClick = downloadAction.onClick,
                    ) { color ->
                        DownloadGlyph(
                            action = downloadAction,
                            tint = color,
                            activeTint = color,
                            size = 23.dp,
                            progressFraction = albumFraction,
                            // A destructive question keeps the red it had as a
                            // row before it became a glyph.
                            armedTint = MaterialTheme.colorScheme.error,
                        )
                    }

                    IosMenuQuickAction(
                        icon = SfIcons.Radio,
                        label = stringResource(R.string.radio),
                        enabled = onCreateMix != null,
                        onClick = { onCreateMix?.invoke() },
                    )

                    // Shortened to fit the tile beside the mix: the full
                    // "add to playlist" only ellipsises at this width.
                    onAddToPlaylists?.let {
                        IosMenuQuickAction(
                            icon = SfIcons.AddToPlaylist,
                            label = stringResource(R.string.playlist_action),
                            onClick = it,
                        )
                    }
                }

                IosMenuSeparator()
                onPlay?.let { ActionRow(SfIcons.Play, stringResource(R.string.play), onClick = it) }
                onShuffle?.let { ActionRow(SfIcons.Shuffle, stringResource(R.string.shuffle), onClick = it) }
                ActionRow(
                    SfIcons.PlayNext,
                    stringResource(R.string.play_next),
                    onClick = onPlayNext,
                )
                ActionRow(
                    SfIcons.PlayLast,
                    stringResource(R.string.add_to_queue),
                    onClick = onAddToQueue,
                )

                IosMenuSeparator()
                onShare?.let {
                    ActionRow(SfIcons.Share, stringResource(R.string.share), onClick = it)
                }
                if (onEditMetadata != null || onAddLocalTrack != null) {
                    // Sem Compartilhar, o separador acima já abriu este grupo;
                    // outro aqui viraria duas hairlines coladas.
                    if (onShare != null) IosMenuSeparator()
                    // Informação, não edição: a linha abre uma página, e o lápis
                    // já quer dizer "editar" em todo o resto do app.
                    onEditMetadata?.let {
                        ActionRow(SfIcons.Info, stringResource(R.string.edit_album), onClick = it)
                    }
                    // Customização do álbum, ao lado de Editar álbum: a faixa
                    // que só existe em vinil ou compra digital entra na
                    // tracklist pelo arquivo do celular.
                    onAddLocalTrack?.let {
                        ActionRow(
                            SfIcons.PlusCircle,
                            stringResource(R.string.add_local_file),
                            onClick = it,
                        )
                    }
                }
            } else if (!target.fromCard) {
                onAddToPlaylists?.let {
                    ActionRow(
                        icon = SfIcons.AddToPlaylist,
                        label = stringResource(R.string.add_to_playlist),
                        onClick = it,
                    )
                }
                onRemoveFromLibrary?.let {
                    ActionRow(
                        icon = SfIcons.StarFill,
                        label = stringResource(R.string.remove_from_library),
                        onClick = it,
                    )
                }
            }
            // O menu de card abre como o do cabeçalho do álbum: uma fileira de
            // tiles para o que se toca — tocar, baixar e playlist — e o resto
            // em lista. Grupos são desenhados conforme têm o que mostrar, e a
            // divisória vai *antes* de um grupo, nunca depois — assim um menu
            // cujo último grupo ficou vazio não termina numa linha solta.
            val cardMenu = target.fromCard && !useAlbumHeaderLayout
            var drawnAny = false
            fun startsGroup(): Boolean = drawnAny.also { drawnAny = true }

            // Lido antes dos tiles: o tile do download também diz em que estado
            // está, e a linha do download (fora do card) usa o mesmo cálculo.
            val active by Downloads.active.collectAsStateWithLifecycle()
            val requested by Downloads.requested.collectAsStateWithLifecycle()
            val saved by Downloads.saved.collectAsStateWithLifecycle()
            // Only the tracks *this release* asked for — two releases can share
            // a track, and reading the whole queue would show this release
            // waiting on a download some other one started. Failed entries stay
            // in [Downloads.active] until dismissed, and a failure is not a wait.
            val waiting = target.browseId?.let { requested[it] }.orEmpty().any { id ->
                when (active[id]) {
                    is DownloadState.Queued, is DownloadState.Running -> true
                    else -> false
                }
            }
            // The same reading [DownloadedBadge] does per row: a release counts
            // as downloaded once every one of its tracks is in the saved set,
            // not from any record of the release itself. Empty for a card whose
            // page was never opened, which is not an answer either way.
            val ids = remember(target.songs) { target.songs.mapTo(HashSet()) { it.videoId } }
            val downloaded = target.downloadId != null ||
                (!waiting && ids.isNotEmpty() && ids.all { it in saved })

            // A fração do release inteiro, para o anel do tile do card: salvas
            // contam 1, rodando contam a fração dela, o resto 0.
            val requestedIds = target.browseId?.let { requested[it] }.orEmpty()
            val albumFraction = if (requestedIds.isEmpty()) {
                null
            } else {
                (requestedIds.sumOf { id ->
                    when {
                        id in saved -> 1.0
                        else -> (active[id] as? DownloadState.Running)?.fraction?.toDouble() ?: 0.0
                    }
                } / requestedIds.size).toFloat()
            }

            if (cardMenu) {
                if (onPlay != null || onDownloadAll != null || onAddToPlaylists != null) {
                    if (startsGroup()) IosMenuSeparator()
                    IosMenuQuickActions {
                        if (playingThisTarget || onPlay != null) {
                            val showPause = playingThisTarget && onPause != null
                            IosMenuQuickAction(
                                icon = if (showPause) SfIcons.PauseFill else SfIcons.PlayFill,
                                label = stringResource(if (showPause) R.string.pause else R.string.play),
                                onClick = if (showPause) {
                                    { onPause.invoke() }
                                } else {
                                    { onPlay?.invoke() }
                                },
                            )
                        }
                        onDownloadAll?.let { download ->
                            if (albumPageCard) {
                                CardDownloadTile(
                                    target = target,
                                    waiting = waiting,
                                    downloaded = downloaded || target.downloadId != null,
                                    fraction = albumFraction,
                                    onDownload = download,
                                    onCancel = onCancelDownload,
                                    onRemove = onDeleteDownload,
                                )
                            } else {
                                IosMenuQuickAction(
                                    icon = when {
                                        waiting -> SfIcons.Clock
                                        downloaded -> SfIcons.Downloaded
                                        else -> SfIcons.Download
                                    },
                                    label = stringResource(
                                        when {
                                            waiting -> R.string.downloading
                                            downloaded -> R.string.downloaded
                                            else -> R.string.download
                                        },
                                    ),
                                    enabled = !downloaded && !waiting,
                                    onClick = download,
                                )
                            }
                        }
                        // "Playlist", não "Adicionar à playlist": é o rótulo
                        // que cabe numa das três colunas — o mesmo do cabeçalho.
                        onAddToPlaylists?.let {
                            IosMenuQuickAction(
                                icon = SfIcons.AddToPlaylist,
                                label = stringResource(R.string.playlist_action),
                                onClick = it,
                            )
                        }
                    }
                }
                // Grupo do meio: aleatório na frente, e as filas logo abaixo.
                if (onShuffle != null || !useAlbumHeaderLayout) {
                    if (startsGroup()) IosMenuSeparator()
                }
            }
            onShuffle?.takeUnless { useAlbumHeaderLayout }?.let {
                ActionRow(SfIcons.Shuffle, stringResource(R.string.shuffle), onClick = it)
            }
            onCreateMix?.takeUnless { useAlbumHeaderLayout }?.let {
                ActionRow(
                    SfIcons.Radio,
                    stringResource(R.string.create_mix),
                    onClick = it,
                )
            }
            if (!useAlbumHeaderLayout) {
                ActionRow(
                    SfIcons.PlayNext,
                    stringResource(R.string.play_next),
                    onClick = onPlayNext,
                )
                ActionRow(
                    SfIcons.PlayLast,
                    stringResource(R.string.add_to_queue),
                    onClick = onAddToQueue,
                )
            }
            onDownloadAll?.takeUnless { useAlbumHeaderLayout || cardMenu }?.let { download ->
                // Saying which of the three it is, rather than offering the same row
                // whatever the state — this is where a release is asked for now that
                // its page's header spends that spot on the search, and a menu that
                // can't say "already on the device" leaves the question open. The
                // tap is left live in every state: [Downloads.enqueue] leaves a
                // track that is saved, queued or running alone.
                ActionRow(
                    icon = when {
                        waiting -> SfIcons.Clock
                        downloaded -> SfIcons.Downloaded
                        else -> SfIcons.Download
                    },
                    label = stringResource(R.string.download),
                    value = when {
                        waiting -> stringResource(R.string.downloading)
                        downloaded -> stringResource(R.string.downloaded)
                        else -> null
                    },
                    onClick = download,
                )
            }
            // Último grupo: abrir (onde ele ainda existe) e compartilhar — na
            // página de álbum, com o gate do item 4, sobra só o compartilhar,
            // sozinho. Um card de Música local não tem link para compartilhar
            // e o grupo simplesmente não abre.
            if (cardMenu && (onOpen != null || onShare != null)) {
                if (startsGroup()) IosMenuSeparator()
            }
            onOpen?.let {
                ActionRow(
                    SfIcons.Open,
                    target.type.localizedOpenLabel(),
                    onClick = it,
                )
            }
            onShare?.takeUnless { useAlbumHeaderLayout }?.let {
                ActionRow(SfIcons.Share, stringResource(R.string.share), onClick = it)
            }
            onTogglePin?.let {
                ActionRow(
                    SfIcons.Pin,
                    stringResource(if (isPinned) R.string.unpin else R.string.pin),
                    onClick = it,
                )
            }
            // Só álbum tem metadados para editar: sem este gate a linha
            // apareceria em playlist e artista.
            if (onEditMetadata != null && target.type == BrowseType.ALBUM && !useAlbumHeaderLayout) {
                ActionRow(SfIcons.Info, stringResource(R.string.edit_album), onClick = onEditMetadata)
            }
            if (onRename != null) {
                ActionRow(SfIcons.Pencil, stringResource(R.string.rename)) {
                    if (onRenameInSheet != null) {
                        onRenameInSheet()
                    } else {
                        renaming = true
                    }
                }
            }
            onReorder?.let {
                ActionRow(SfIcons.Reorder, stringResource(R.string.reorder_songs), onClick = it)
            }
            if (onDelete != null) {
                if (confirmingDelete) {
                    ActionRow(
                        icon = SfIcons.Trash,
                        label = stringResource(R.string.delete_playlist_confirmation, target.title),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onDelete,
                    )
                } else {
                    ActionRow(SfIcons.Trash, stringResource(R.string.delete_playlist)) { confirmingDelete = true }
                }
            }
            if (onDeleteDownload != null && !useAlbumHeaderLayout && !albumPageCard) {
                if (confirmingDeleteDownload) {
                    ActionRow(
                        icon = SfIcons.Trash,
                        label = stringResource(R.string.delete_download_confirmation, target.title),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onDeleteDownload,
                    )
                } else {
                    ActionRow(SfIcons.Trash, stringResource(R.string.delete_download)) {
                        confirmingDeleteDownload = true
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseType.localizedOpenLabel(): String = when (this) {
    BrowseType.ALBUM -> stringResource(R.string.open_album)
    BrowseType.ARTIST -> stringResource(R.string.open_artist)
    BrowseType.PLAYLIST -> stringResource(R.string.open_playlist)
    BrowseType.OTHER -> stringResource(R.string.open)
}

/**
 * O tile de download de um card da página de álbum: o mesmo controle do
 * cabeçalho do álbum e do menu da faixa, para o mesmo download não se desenhar
 * de três jeitos. O rótulo continua o do tile - "Baixar", "Baixando",
 * "Baixado" e "Excluir?" armado - e o que o toque faz vem do
 * rememberDownloadAction: baixa, cancela, e no segundo toque apaga.
 */
@Composable
private fun RowScope.CardDownloadTile(
    target: BrowseTarget,
    waiting: Boolean,
    downloaded: Boolean,
    fraction: Float?,
    onDownload: () -> Unit,
    onCancel: (() -> Unit)?,
    onRemove: (() -> Unit)?,
) {
    val action = rememberDownloadAction(
        state = when {
            waiting -> DOWNLOAD_STATE_PROGRESS
            downloaded -> DOWNLOAD_STATE_DOWNLOADED
            else -> DOWNLOAD_STATE_DOWNLOAD
        },
        title = target.title,
        downloadLabel = stringResource(R.string.download),
        resetKey = target.browseId,
        onDownload = onDownload,
        onCancel = onCancel,
        onRemove = onRemove,
    )
    IosMenuQuickAction(
        label = action.label,
        enabled = action.enabled,
        onClick = action.onClick,
    ) { color ->
        DownloadGlyph(
            action = action,
            tint = color,
            activeTint = color,
            size = 23.dp,
            progressFraction = fraction,
            // A pergunta destrutiva mantém o vermelho que ela tinha como linha.
            armedTint = MaterialTheme.colorScheme.error,
        )
    }
}
