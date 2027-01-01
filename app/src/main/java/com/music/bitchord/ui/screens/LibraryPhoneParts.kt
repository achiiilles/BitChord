package com.music.bitchord.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.spotify_logo
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.download.Downloads
import com.music.bitchord.download.OfflineAlbums
import com.music.bitchord.download.SavedCollection
import java.io.File
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.ReplayCardRowSkeleton
import com.music.bitchord.ui.replay.ReplayCardRow
import com.music.bitchord.ui.replay.ReplayHeroCard
import com.music.bitchord.ui.replay.ReplayStoryPage

// The phone's halves of the shared Library page: its list of folders, what
// sits on its "On device" shelf, and the way in to Replay at its head.

/**
 * The phone's folders, drawn as a list under the Replay cards: Downloads and
 * Local Music, the song cache when Settings has it shown, and the two remote
 * libraries it can reach.
 */
@Composable
fun libraryLinks(): List<LibraryLink> {
    val webdavConfigured by AppSettings.webdavUrl.collectAsStateWithLifecycle()
    val smbHost by AppSettings.smbHost.collectAsStateWithLifecycle()
    val smbShare by AppSettings.smbShare.collectAsStateWithLifecycle()
    val showCacheFolder by AppSettings.showCacheFolder.collectAsStateWithLifecycle()
    val spotifyConnected by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    fun link(title: String, subtitle: String, browseId: String, icon: ImageVector = deviceFolderIcon(browseId) ?: Icons.Rounded.Cloud) = LibraryLink(
        item = ShelfItem(
            title = title,
            subtitle = subtitle,
            thumbnailUrl = null,
            videoId = null,
            browseId = browseId,
        ),
        icon = icon,
    )
    return listOfNotNull(
        link(
            stringResource(R.string.downloads),
            stringResource(R.string.downloaded_songs),
            "local:downloads",
        ),
        link(
            stringResource(R.string.local_music),
            stringResource(R.string.audio_files_on_device),
            "local:all",
        ),
        // Opt-in from Settings → Storage: what the song cache is holding from
        // YouTube and JioSaavn. See [com.music.bitchord.playback.AudioCache.cachedSongs].
        link(
            stringResource(R.string.cached_songs),
            stringResource(R.string.cached_songs_subtitle),
            CACHE_FOLDER_BROWSE_ID,
        ).takeIf { showCacheFolder },
        // Only once set up in Sources; unconfigured, they'd just be dead ends.
        link(
            stringResource(R.string.webdav),
            stringResource(R.string.webdav_subtitle),
            com.music.bitchord.data.webdav.WebDavConfig.BROWSE_ID,
        ).takeIf { webdavConfigured.isNotBlank() },
        link(
            stringResource(R.string.smb),
            stringResource(R.string.smb_subtitle),
            com.music.bitchord.data.smb.SmbConfig.BROWSE_ID,
        ).takeIf { smbHost.isNotBlank() && smbShare.isNotBlank() },
        // Only while signed in to Spotify in Settings → Accounts; it opens that
        // account's playlists rather than a browse page.
        link(
            stringResource(R.string.spotify),
            stringResource(R.string.spotify_library_subtitle),
            SPOTIFY_BROWSE_ID,
        ).takeIf { spotifyConnected.isNotBlank() }?.copy(logo = Res.drawable.spotify_logo),
    )
}

/**
 * The phone's "On device" shelf: the playlists and albums downloaded whole —
 * the same promise the folders above it make, here, now, without a network.
 * Nothing is truncated: the shelf is a row that scrolls, so "all of them"
 * costs nothing.
 */
@Composable
fun libraryDeviceItems(downloadedReleases: List<SavedCollection>): List<ShelfItem> {
    val downloadedPlaylist = stringResource(R.string.downloaded_playlist)
    // A cópia local da capa pode pousar depois de a prateleira já estar na
    // tela (pacote do download ainda andando): sem observar o registro, o
    // cartão ficava na URL remota até a página remontar — offline, no
    // placeholder, mesmo com o arquivo já no disco.
    OfflineAlbums.updates.collectAsStateWithLifecycle().value
    return downloadedReleases.map { release ->
        // Local primeiro, conferindo o arquivo: a prateleira "No aparelho"
        // desenhava a URL remota e ignorava a cópia guardada no download.
        val localCover = OfflineAlbums.localCoverFor(release.id)
            ?: release.localArtwork?.takeIf { uri ->
                uri.startsWith("content:") ||
                    (uri.startsWith("file:") &&
                        File(uri.removePrefix("file://").removePrefix("file:")).isFile)
            }
        MetadataOverrides.shelfItem(ShelfItem(
            title = release.title,
            // The credit the release was downloaded with, because this is also
            // what the page it opens bills itself by — see `headerLines`, which
            // reads the kind and the owner back out of it. Saying "Downloaded
            // playlist" here instead would make that header read "Downloaded
            // playlist" over "PLAYLIST • 12 SONGS", and the shelf this card is on
            // already says where it lives.
            subtitle = release.subtitle.ifBlank { if (release.playlist) downloadedPlaylist else "" },
            thumbnailUrl = localCover ?: release.thumbnailUrl,
            videoId = null,
            // #248: album baixado abre a pagina do proprio album (id real);
            // so a playlist baixada tem pagina propria no prefixo
            // local:playlist:.
            browseId = if (release.playlist) Downloads.pageIdFor(release.id) else release.id,
        ))
    }
}

/**
 * As faixas baixadas do registro privado do app, para a busca da
 * Biblioteca: o download mora fora da pasta que o MediaStore lista, então
 * procurar só nos arquivos do sistema nunca achava um álbum baixado pelo
 * nome dele — nem pelo da faixa — sem rede.
 *
 * Cada linha sai completa para o filtro de sempre ([com.music.bitchord.data.matchesSearch]
 * lê título, artista e [Song.albumName]): o nome do álbum vem do registro
 * do download ou da coleção quando o metadado da faixa não o guardou, e a
 * capa é a cópia local, não a URL remota. O que [alreadyListed] já traz
 * (a mesma faixa vinda da pasta local) não entra de novo.
 *
 * Quem chama é a leitura da fonte Biblioteca (MainViewModel.loadLibrarySongs):
 * `songs = LocalTrackRows.mergedInto(listed) + libraryDownloadedSearchSongs(context, merged)`,
 * e a lista deixa de exigir permissão de armazenamento quando só há
 * download para mostrar.
 */
suspend fun libraryDownloadedSearchSongs(
    context: Context,
    alreadyListed: List<Song>,
): List<Song> {
    val listedIds = alreadyListed.mapTo(HashSet()) { it.videoId }
    val listedUris = alreadyListed.mapNotNullTo(HashSet()) { it.localUri }
    val collections = Downloads.collections.value
    return Downloads.getDownloadedSongs(context)
        .filter { it.videoId !in listedIds && it.localUri !in listedUris }
        .map { song ->
            val albumId = song.albumId ?: OfflineAlbums.albumOf(song.videoId)
            val record = albumId?.let { OfflineAlbums.recordFor(it) }
            val recorded = record?.songs?.firstOrNull { it.videoId == song.videoId }
            song.copy(
                title = song.title.ifBlank { recorded?.title.orEmpty() },
                artist = song.artist.ifBlank {
                    recorded?.artist?.takeIf { it.isNotBlank() } ?: record?.artist.orEmpty()
                },
                thumbnailUrl = albumId?.let { OfflineAlbums.localCoverFor(it) }
                    ?: song.thumbnailUrl,
                albumId = albumId,
                albumName = song.albumName?.takeIf { it.isNotBlank() }
                    ?: record?.title?.takeIf { it.isNotBlank() }
                    ?: albumId?.let { collections[it]?.title?.takeIf { title -> title.isNotBlank() } },
                trackNumber = song.trackNumber ?: recorded?.trackNumber,
                discNumber = song.discNumber ?: recorded?.discNumber
                    ?: albumId?.let { record?.discs?.get(song.videoId) },
                isExplicit = song.isExplicit ?: recorded?.isExplicit,
            )
        }
}

/**
 * The glyph a device folder is drawn with — its row on the Library page, and
 * the placeholder cover its own page opens on. Null for anything that isn't
 * one of the folders.
 */
fun deviceFolderIcon(browseId: String): ImageVector? = when (browseId) {
    "local:downloads" -> Icons.Rounded.Download
    "local:all" -> Icons.Rounded.Folder
    CACHE_FOLDER_BROWSE_ID -> Icons.Rounded.Storage
    com.music.bitchord.data.webdav.WebDavConfig.BROWSE_ID -> Icons.Rounded.Cloud
    com.music.bitchord.data.smb.SmbConfig.BROWSE_ID -> Icons.Rounded.Lan
    else -> null
}

/** The Library row that opens the connected Spotify account; handled by the app, not a browse page. */
const val SPOTIFY_BROWSE_ID = "app:spotify"

/** The Cached songs folder's page id — one of the `local:` device folders. */
const val CACHE_FOLDER_BROWSE_ID = "local:cache"

/**
 * The phone's way in to Replay: its row of headline cards, placeholders for
 * them while the history is read, and nothing at all while there is not yet
 * enough listening to deal them — Settings still opens Replay either way.
 */
@Composable
fun LibraryReplayEntry(
    cards: List<ReplayHeroCard>,
    loading: Boolean,
    holder: String,
    memberSince: String?,
    onOpenReplay: (ReplayStoryPage) -> Unit,
) {
    if (loading) {
        ReplayCardRowSkeleton()
    } else if (cards.isNotEmpty()) {
        ReplayCardRow(
            cards = cards,
            holder = holder,
            memberSince = memberSince,
            onCardClick = onOpenReplay,
            modifier = Modifier.padding(vertical = 6.dp),
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        )
    }
}
