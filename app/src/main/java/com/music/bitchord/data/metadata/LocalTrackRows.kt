package com.music.bitchord.data.metadata

import android.content.Context
import com.music.bitchord.data.LocalMediaRepository
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.contextEntryKey

/**
 * As linhas locais como linhas de verdade na tracklist, e o ponto único
 * que as encaixa na lista do álbum.
 *
 * [withRows] é idempotente: tira as locais que já estiverem ali e recoloca
 * na posição de cada uma. Assim o mesmo chamado serve para a primeira
 * carga, para a página que cresce com continuação e para o depois de
 * salvar uma edição, sem duplicar nada.
 */
object LocalTrackRows {

    fun isLocal(videoId: String?): Boolean = LocalTrackStore.find(videoId) != null

    /**
     * Arquivo do aparelho sem id no catálogo: linha local ou arquivo cru.
     * Faixa baixada também tem localUri, mas o id dela é do catálogo e ela
     * se comporta como faixa online em tudo — curtir, playlist da conta,
     * rádio, compartilhar.
     */
    fun isDeviceFile(song: Song): Boolean = song.localUri != null &&
        (isLocal(song.videoId) ||
            song.videoId.startsWith("content://") || song.videoId.startsWith("file://"))

    /** A capa do álbum fora da página: a editada, ou a original guardada. */
    fun albumCoverFor(row: LocalTrack): String? =
        MetadataOverrides.albumEdit(row.albumId)?.let { it.cover ?: it.originalCover }

    fun row(videoId: String?): LocalTrack? = LocalTrackStore.find(videoId)

    fun inAlbum(albumId: String?): List<LocalTrack> =
        albumId?.let { LocalTrackStore.forAlbum(it) }.orEmpty()

    /**
     * A lista de arquivos do aparelho com as linhas locais no lugar do
     * arquivo cru: busca na Biblioteca e Música local mostram a faixa como
     * ela foi editada e encaixada no álbum — título, capa, artistas e o
     * caminho de volta ao álbum — em vez de uma segunda identidade vinda
     * das tags do MediaStore. Linha cujo arquivo o MediaStore não indexa
     * (escolhido via SAF) entra no fim em vez de não existir na busca.
     */
    fun mergedInto(songs: List<Song>): List<Song> {
        val rows = LocalTrackStore.all()
        if (rows.isEmpty()) return songs
        val byUri = rows.associateBy { it.uri }
        val seen = HashSet<String>()
        val merged = songs.map { song ->
            // Só o arquivo cru vira linha: baixada do catálogo que por acaso
            // aponta para o mesmo uri mantém a identidade dela.
            val raw = song.videoId.startsWith("content://") || song.videoId.startsWith("file://")
            val row = if (raw) song.localUri?.let { byUri[it] } else null
            if (row == null) return@map song
            seen += row.id
            row.toSong(albumCoverFor(row))
                .copy(albumName = row.albumTitle, localDateAddedSeconds = song.localDateAddedSeconds)
        }
        val missing = rows.filterNot { it.id in seen }
            // Arquivo que sumiu do disco não entra como faixa morta; o que
            // não dá para conferir aqui (content:// sem caminho) entra.
            .filter { row -> row.path == null || java.io.File(row.path).exists() }
            .map { row ->
                row.toSong(albumCoverFor(row)).copy(albumName = row.albumTitle)
            }
        return merged + missing
    }

    /**
     * A lista do álbum com as linhas locais nas posições delas.
     *
     * O número de cada uma é a posição; inserir no meio empurra as do
     * YouTube abaixo, e o mapa de números da página (que conta posição)
     * segue sozinho.
     */
    fun withRows(albumId: String, songs: List<Song>, fallbackCover: String? = null): List<Song> {
        val rows = LocalTrackStore.forAlbum(albumId)
        if (rows.isEmpty()) return songs
        // Uma linha registrada antes deste campo existir nao tem nome de
        // album, e sem nome ela nao conta para album nenhum (ver
        // ListeningRecorder.enriched). O nome esta nos irmaos do YouTube
        // desta mesma lista, e este e o unico ponto que tem os dois em maos.
        // Escreve uma vez por linha e some: com o nome preenchido, o filtro
        // nao acha mais nada.
        val albumTitle = songs.firstNotNullOfOrNull { it.albumName }
        if (albumTitle != null) {
            rows.filter { it.albumTitle == null }.forEach { row ->
                LocalTrackStore.save(row.copy(albumTitle = albumTitle))
            }
        }
        // A capa do álbum como ela está agora: a editada vence; sem edição,
        // a miniatura das irmãs (a página já as entrega com a arte do álbum
        // e com a capa editada aplicada). É ela que a linha com referência
        // viva desenha — trocar a capa do álbum e remontar a lista troca a
        // da faixa junto, sem imagem copiada no registro.
        val albumCover = MetadataOverrides.albumEdit(albumId)?.cover
            ?.takeIf { it.isNotBlank() }
            ?: songs.filterNot { isLocal(it.videoId) }
                .filter { MetadataOverrides.trackEdit(it.videoId)?.cover.isNullOrBlank() }
                .firstNotNullOfOrNull { it.thumbnailUrl?.takeIf { url -> url.isNotBlank() } }
            ?: fallbackCover?.takeIf { it.isNotBlank() }
        val out = songs.filterNot { isLocal(it.videoId) }.toMutableList()
        rows.sortedBy { it.number }.forEach { row ->
            out.add((row.number - 1).coerceIn(0, out.size), row.toSong(albumCover))
        }
        return out
    }

    /**
     * A linha no formato que a tracklist, o player e a fila já entendem.
     * Com [LocalTrack.useAlbumCover], a miniatura é a capa atual do álbum
     * ([albumCover], resolvida por quem monta a lista); sem ela em mãos, a
     * capa própria guardada continua valendo de reserva.
     */
    fun LocalTrack.toSong(albumCover: String? = null): Song = Song(
        videoId = id,
        title = title,
        artist = artistLine,
        artists = artists,
        artistId = artists.firstOrNull { !it.browseId.isNullOrBlank() }?.browseId,
        thumbnailUrl = if (useAlbumCover) albumCover ?: cover else cover,
        durationText = durationText,
        albumId = albumId,
        // Sem albumName e sem trackNumber de propósito: o álbum desta
        // página não tem tag em faixa nenhuma, e o número aqui é a
        // posição (ver D).
        albumName = null,
        trackNumber = null,
        // O disco, ao contrário do número, viaja na linha: ele não é
        // posição, é o agrupamento que a página desenha.
        discNumber = disc,
        // O selo E da linha, do interruptor do editor: desligado é
        // ausência de selo, não um "não explícito" afirmado.
        isExplicit = explicit.takeIf { it },
        localUri = uri,
        localPath = path,
        playbackSourceType = com.music.bitchord.data.model.PlaybackSourceType.BROWSE,
        playbackSourceId = albumId,
    )

    /**
     * Os ids das linhas locais que o arquivo não está mais onde a linha
     * diz. Usa a checagem que a Música local já faz: MediaStore para o que
     * ele indexa, o disco para file://, e a linha é mantida quando não dá
     * para verificar.
     */
    suspend fun missing(context: Context, albumId: String): Set<String> {
        val rows = LocalTrackStore.forAlbum(albumId)
        if (rows.isEmpty()) return emptySet()
        val alive = LocalMediaRepository.present(context, rows.map { it.toSong() })
            .mapNotNullTo(HashSet()) { it.localUri }
        return rows.filter { it.uri !in alive }.mapTo(HashSet()) { it.id }
    }

    /**
     * O que o player recebe ao tocar esta lista: as linhas ausentes saem,
     * e o índice passa a apontar para a faixa tocada, ou para a próxima
     * que existe, quando a tocada é justamente a que sumiu. Null quando
     * não sobrou nada para tocar.
     */
    fun playable(
        songs: List<Song>,
        index: Int,
        missing: Set<String>,
    ): Pair<List<Song>, Int>? {
        if (missing.isEmpty()) return songs to index
        val tapped = songs.getOrNull(index)
        val kept = songs.filterNot { it.videoId in missing }
        if (kept.isEmpty()) return null
        if (tapped == null) return kept to 0
        val same = kept.indexOfFirst { it.contextEntryKey() == tapped.contextEntryKey() }
        if (same >= 0) return kept to same
        // A tocada sumiu: começa na próxima que existe depois dela.
        val after = kept.indexOfFirst { candidate ->
            songs.indexOfFirst { it.contextEntryKey() == candidate.contextEntryKey() } >= index
        }
        return kept to (if (after >= 0) after else 0)
    }

    /** O último resultado da checagem da página, por álbum. */
    private val missingByAlbum = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()

    fun publishMissing(albumId: String, missing: Set<String>) {
        if (missing.isEmpty()) missingByAlbum.remove(albumId)
        else missingByAlbum[albumId] = missing
    }

    fun missingSync(context: Context, albumId: String): Set<String> = missingByAlbum[albumId].orEmpty()
}
