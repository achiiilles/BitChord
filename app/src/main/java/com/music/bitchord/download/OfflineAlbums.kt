package com.music.bitchord.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.music.bitchord.data.AppleArtistPhotos
import com.music.bitchord.data.DebugLog as Log
import com.music.bitchord.data.MusicBrainzCredits
import com.music.bitchord.data.canvas.AlbumDescriptionLookup
import com.music.bitchord.data.canvas.AlbumDescriptionRepository
import com.music.bitchord.data.canvas.CanvasRepository
import com.music.bitchord.data.metadata.AlbumDiscs
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Serializable
data class OfflineAlbumSong(
    val videoId: String,
    val title: String,
    val artist: String,
    /** Campos com default: registro antigo continua decodificando. */
    val durationText: String = "",
    val isExplicit: Boolean? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
)

@Serializable
data class OfflineAlbumRecord(
    val albumId: String,
    val title: String = "",
    val artist: String = "",
    val coverUrl: String? = null,
    val coverLocal: String? = null,
    val songs: List<OfflineAlbumSong> = emptyList(),
    val artists: List<String> = emptyList(),
    val pendingArtists: List<String> = emptyList(),
    val metadataDone: Boolean = false,
    val metadataJson: String = "",
    val coverDone: Boolean = false,
    /** #251: tipo e ano do cabecalho ("EP", "2023"), genero e ultima sincronizacao com a rede. */
    val releaseType: String = "",
    val year: String = "",
    val genre: String = "",
    val refreshedAt: Long = 0L,
    /**
     * O pacote inteiro do download, em campos explícitos com default (o
     * registro antigo decodifica e o backfill completa): data e selo/℗ do
     * MusicBrainz/iTunes, descrição resolvida, discos por faixa, a capa
     * animada automática encontrada e quem a Apple confirmou não ter foto.
     * Nada aqui é edição do usuário: edição mora em MetadataOverrides e
     * continua vencendo na leitura.
     */
    val date: String = "",
    val label: String = "",
    val copyright: String = "",
    val description: String = "",
    val descriptionSource: String = "",
    val descriptionLanguage: String = "",
    val descriptionDone: Boolean = false,
    val discs: Map<String, Int> = emptyMap(),
    val discsDone: Boolean = false,
    val animatedCoverUrl: String = "",
    val animatedCoverPortraitUrl: String = "",
    val animatedCoverSource: String = "",
    val animatedDone: Boolean = false,
    val photoNone: List<String> = emptyList(),
) {
    /**
     * Completo de verdade: cada parte só fecha com o dado guardado ou com a
     * ausência confirmada por quem respondeu. Capa só fecha com o arquivo
     * no disco (sem URL remota nenhuma não há o que buscar); metadados só
     * com snapshot ou "não existe" confirmado — nunca vazio por falha.
     */
    val complete: Boolean
        get() = metadataDone && pendingArtists.isEmpty() &&
            discsDone && descriptionDone && animatedDone &&
            ((coverDone && coverLocalFileExists()) || coverUrl.isNullOrBlank())

    fun coverLocalFileExists(): Boolean {
        val local = coverLocal ?: return false
        if (local.startsWith("content:")) return true
        val path = when {
            local.startsWith("file://") -> local.substringAfter("file://")
            local.startsWith("file:") -> local.removePrefix("file:")
            else -> return false
        }
        return File(path).isFile
    }
}

/**
 * #247: os creditos, as fotos e a capa de um album baixado, guardados junto do
 * audio. O audio nao espera por isto: o botao vira "baixado" quando as faixas
 * terminam, enquanto o registro aqui e preenchido em paralelo e, se a rede
 * falhar, fica pendente e tenta de novo quando a conexao voltar.
 */
object OfflineAlbums {

    private const val TAG = "OfflineAlbums"
    private const val FILE_NAME = "offline-albums.json"
    private const val WORK_PREFIX = "offline-album-meta:"
    private const val MAX_OFFLINE_ARTISTS = 24
    private const val MAX_PHOTO_TITLES = 40
    private const val PHOTO_PARALLELISM = 4
    private const val METADATA_TIMEOUT_MS = 25_000L
    private const val DESCRIPTION_TIMEOUT_MS = 20_000L
    private const val DISCS_TIMEOUT_MS = 45_000L
    private const val ANIMATED_TIMEOUT_MS = 30_000L
    /** #251: tempo que os dados dos baixados ficam sem re-sincronizar com a rede. */
    private const val REFRESH_INTERVAL_MS = 12 * 60 * 60 * 1000L
    private val HEADER_KINDS = setOf("album", "single", "ep", "compilation", "álbum")

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val listSerializer = ListSerializer(OfflineAlbumRecord.serializer())

    @Volatile private var appContext: Context? = null
    @Volatile private var indexFile: File? = null
    private val lock = Any()
    private val records = LinkedHashMap<String, OfflineAlbumRecord>()
    private val albumLocks = ConcurrentHashMap<String, Mutex>()
    private val running = ConcurrentHashMap<String, Job>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _updates = MutableStateFlow(0L)
    /** Muda quando o registro ou os arquivos mudam; a tela observa. */
    val updates: StateFlow<Long> = _updates.asStateFlow()

    data class Request(
        val albumId: String,
        val title: String,
        val artist: String,
        val coverUrl: String?,
        val songs: List<Song> = emptyList(),
        val subtitle: String = "",
        /** Os artistas do cabeçalho, um a um: a foto de cada um entra na fila. */
        val artists: List<String> = emptyList(),
        /** Descrição que a página já tinha (YouTube), quando o clique veio dela. */
        val description: String = "",
    )

    private data class MetadataAttempt(
        val done: Boolean,
        val snapshot: String?,
        val genre: String = "",
        val date: String = "",
        val label: String = "",
        val copyright: String = "",
    )
    private data class CoverAttempt(val done: Boolean, val localUrl: String?)
    private data class PhotoAttempt(val remaining: List<String>, val none: List<String>)
    private data class DescriptionAttempt(
        val done: Boolean,
        val text: String = "",
        val source: String = "",
    )
    private data class AnimatedAttempt(
        val done: Boolean,
        val url: String = "",
        val portraitUrl: String = "",
        val source: String = "",
    )
    private data class DiscsAttempt(val done: Boolean, val discs: Map<String, Int> = emptyMap())

    fun install(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val file = File(File(app.filesDir, "offline-albums"), FILE_NAME)
        indexFile = file
        if (file.exists()) {
            val loaded = runCatching {
                json.decodeFromString(listSerializer, file.readText())
            }.getOrNull().orEmpty()
            synchronized(lock) {
                records.clear()
                loaded.forEach { records[it.albumId] = it }
            }
            loaded.forEach { restoreMetadata(it) }
        }
        // Coleção baixada sem registro (download antigo, de antes do #247, ou
        // registro perdido) ganha registro agora e entra na fila do pacote;
        // capa que sumiu do disco volta a pendente em vez de fechar vazia.
        backfillCollections()
        revalidateCovers()
        synchronized(lock) { records.values.toList() }.forEach { record ->
            if (record.discs.isNotEmpty()) AlbumDiscs.restore(record.albumId, record.discs)
        }
        retryPendingInBackground()
        // #251: ao abrir o app, sincroniza com a rede o que os baixados guardam.
        scope.launch { refresh(app) }
    }

    /**
     * A que álbum pertence uma faixa já baixada: o registro do download manda
     * (ele guarda a ordem do álbum) e a coleção cobre o resto. O índice é
     * refeito só quando os registros ou as coleções mudam.
     */
    private var albumOfKey: Triple<Long, Any, Map<String, String>>? = null

    fun albumOf(videoId: String?): String? {
        if (videoId == null) return null
        val collections = Downloads.collections.value
        val version = updates.value
        val cached = albumOfKey
        val index = if (cached != null && cached.first == version && cached.second === collections) {
            cached.third
        } else {
            val built = HashMap<String, String>()
            synchronized(lock) {
                records.values.forEach { record ->
                    record.songs.forEach { built.putIfAbsent(it.videoId, record.albumId) }
                }
            }
            collections.forEach { (id, collection) ->
                collection.videoIds.forEach { built.putIfAbsent(it, id) }
            }
            albumOfKey = Triple(version, collections, built)
            built
        }
        return index[videoId]
    }

    fun recordFor(albumId: String): OfflineAlbumRecord? = synchronized(lock) { records[albumId] }

    /** A cópia local da capa, só se o arquivo ainda estiver no disco. */
    fun localCoverFor(albumId: String): String? =
        recordFor(albumId)?.takeIf { it.coverLocalFileExists() }?.coverLocal

    /** Nomes dos sidecars de capa que a limpeza de órfãos não pode apagar. */
    fun referencedCoverNames(): Set<String> = synchronized(lock) {
        records.values.mapNotNull { it.coverLocal }
            .filter { it.startsWith("file:") }
            .map { it.substringAfterLast('/') }
            .filter { it.isNotBlank() }
            .toSet()
    }

    /** Esquece o registro (a coleção foi apagada): nada dele fica para trás. */
    fun forget(albumId: String) {
        val removed = synchronized(lock) {
            val gone = records.remove(albumId) != null
            if (gone) persistLocked()
            gone
        }
        if (removed) {
            appContext?.let { cancelWork(it, albumId) }
            _updates.value = _updates.value + 1
        }
    }

    private fun remoteCover(url: String?): String? =
        url?.takeIf { it.startsWith("http://") || it.startsWith("https://") }

    private fun localCover(url: String?): String? = url?.takeIf {
        (it.startsWith("file:") || it.startsWith("content:")) &&
            OfflineAlbumRecord(albumId = "", coverLocal = it).coverLocalFileExists()
    }

    /** O crédito do cabeçalho em nomes um a um ("A, B & C" -> A, B, C). */
    private fun splitCredit(credit: String): List<String> =
        credit.split(',', '&')
            .map { it.trim().removePrefix("and ").trim() }
            .filter { it.isNotEmpty() }

    private fun collectionSongs(albumId: String): List<OfflineAlbumSong> {
        val collection = Downloads.collections.value[albumId] ?: return emptyList()
        return collection.videoIds.mapNotNull { videoId ->
            val meta = Downloads.savedMetadataFor(videoId)
            OfflineAlbumSong(
                videoId = videoId,
                title = meta?.title.orEmpty(),
                artist = meta?.artist.orEmpty(),
                durationText = meta?.durationText.orEmpty(),
                isExplicit = meta?.isExplicit,
                trackNumber = meta?.trackNumber,
                discNumber = meta?.discNumber,
            )
        }
    }

    /**
     * Registro para toda coleção baixada que não é playlist e ainda não tem
     * um — título, subtítulo, capa e faixas vêm da própria coleção — e
     * completamento do que um registro existente não tem (faixas, capa
     * local já guardada na coleção, URL remota). Quem entra ou muda fica
     * pendente e o processamento busca o pacote inteiro.
     */
    private fun backfillCollections() {
        val collections = Downloads.collections.value.values.filterNot { it.playlist }
        if (collections.isEmpty()) return
        var changed = false
        synchronized(lock) {
            collections.forEach { collection ->
                val existing = records[collection.id]
                if (existing == null) {
                    val (kind, year) = headerParts(collection.subtitle)
                    val credit = collection.subtitle.split("•", "·")
                        .map { it.trim() }
                        .firstOrNull { it.isNotEmpty() && it != kind && it != year }
                        .orEmpty()
                    val artists = splitCredit(credit)
                    records[collection.id] = OfflineAlbumRecord(
                        albumId = collection.id,
                        title = collection.title,
                        artist = credit,
                        coverUrl = remoteCover(collection.thumbnailUrl),
                        coverLocal = localCover(collection.localArtwork),
                        songs = collectionSongs(collection.id),
                        artists = artists,
                        pendingArtists = artists.filter {
                            AppleArtistPhotos.localPhoto(it) == null
                        },
                        releaseType = kind,
                        year = year,
                    )
                    changed = true
                } else {
                    val next = existing.copy(
                        title = existing.title.ifBlank { collection.title },
                        coverUrl = existing.coverUrl ?: remoteCover(collection.thumbnailUrl),
                        coverLocal = existing.coverLocal.takeIf { existing.coverLocalFileExists() }
                            ?: localCover(collection.localArtwork),
                        songs = existing.songs.ifEmpty { collectionSongs(collection.id) },
                    )
                    if (next != existing) {
                        records[collection.id] = next
                        changed = true
                    }
                }
            }
            if (changed) persistLocked()
        }
        if (changed) _updates.value = _updates.value + 1
    }

    /** Capa marcada pronta sem arquivo no disco volta a pendente. */
    private fun revalidateCovers() {
        var changed = false
        synchronized(lock) {
            records.values.toList().forEach { record ->
                if ((record.coverDone || record.coverLocal != null) &&
                    !record.coverLocalFileExists()
                ) {
                    records[record.albumId] = record.copy(coverDone = false, coverLocal = null)
                    changed = true
                }
            }
            if (changed) persistLocked()
        }
        if (changed) _updates.value = _updates.value + 1
    }

    /** A descrição que a página/download resolveu fica no registro. */
    fun rememberDescription(
        albumId: String,
        text: String?,
        source: String = "",
        language: String = java.util.Locale.getDefault().language,
    ) {
        val clean = text?.trim().orEmpty()
        if (clean.isEmpty()) return
        var changed = false
        synchronized(lock) {
            val record = records[albumId] ?: return
            if (record.description != clean || !record.descriptionDone) {
                records[albumId] = record.copy(
                    description = clean,
                    descriptionSource = source.ifBlank { record.descriptionSource },
                    descriptionLanguage = language.ifBlank { record.descriptionLanguage },
                    descriptionDone = true,
                )
                persistLocked()
                changed = true
            }
        }
        if (changed) _updates.value = _updates.value + 1
    }

    /** A capa animada automática que a página encontrou fica no registro. */
    fun rememberAnimatedCover(
        albumId: String,
        url: String?,
        portraitUrl: String?,
        source: String = "",
    ) {
        val clean = url?.trim().orEmpty()
        val portrait = portraitUrl?.trim().orEmpty()
        if (clean.isEmpty() && portrait.isEmpty()) return
        var changed = false
        synchronized(lock) {
            val record = records[albumId] ?: return
            val next = record.copy(
                animatedCoverUrl = clean.ifBlank { record.animatedCoverUrl },
                animatedCoverPortraitUrl = portrait.ifBlank { record.animatedCoverPortraitUrl },
                animatedCoverSource = source.ifBlank { record.animatedCoverSource },
                animatedDone = true,
            )
            if (next != record) {
                records[albumId] = next
                persistLocked()
                changed = true
            }
        }
        if (changed) _updates.value = _updates.value + 1
    }

    /**
     * Os créditos de uma faixa baixada, do snapshot guardado, casados com as
     * faixas da coleção — não só com as do registro, que podem estar vazias
     * quando o download veio do card antes de a tracklist ser conhecida.
     */
    fun restoreForTrack(videoId: String) {
        val albumId = albumOf(videoId) ?: return
        val record = recordFor(albumId) ?: return
        restoreMetadata(record)
    }

    /** #251: "EP", "2023" etc. do subtitulo ("Artista • EP • 2023"). */
    private fun headerParts(subtitle: String): Pair<String, String> {
        val parts = subtitle.split("•", "·").map { it.trim() }.filter { it.isNotEmpty() }
        val kind = parts.firstOrNull { it.lowercase(Locale.ROOT) in HEADER_KINDS }.orEmpty()
        val year = parts.lastOrNull { it.length == 4 && it.all(Char::isDigit) }.orEmpty()
        return kind to year
    }

    /**
     * #251: a linha do cabecalho como a pagina online a mostra — artista, tipo
     * (EP/Album/Single) e ano. O que ja vier na linha fica; o que faltar vem do
     * subtitulo da colecao baixada, do registro e, por ultimo, do ano da data do
     * MusicBrainz. Sem tipo nem ano devolve a linha como veio.
     */
    fun headerSubtitle(albumId: String, artistLine: String, collectionSubtitle: String): String {
        val line = headerParts(artistLine)
        if (line.first.isNotBlank() && line.second.isNotBlank()) return artistLine
        val saved = headerParts(collectionSubtitle)
        val record = recordFor(albumId)
        val kind = line.first.ifBlank { saved.first }.ifBlank { record?.releaseType.orEmpty() }
        val year = line.second.ifBlank { saved.second }.ifBlank { record?.year.orEmpty() }
            .ifBlank { record?.date?.take(4).orEmpty() }
            .ifBlank {
                record?.let { MusicBrainzCredits.albumReleaseDate(it.title, it.artist)?.take(4) }.orEmpty()
            }
        if (kind.isBlank() && year.isBlank()) return artistLine
        return listOfNotNull(
            artistLine.takeIf { it.isNotBlank() },
            kind.takeIf { it.isNotBlank() },
            year.takeIf { it.isNotBlank() },
        ).joinToString(" • ")
    }

    /**
     * #251/#280: o cabecalho da pagina online e a verdade do catalogo - ele
     * atualiza o que o registro guarda (titulo, artista, tipo, ano e capa
     * remota), para a copia baixada concordar com a pagina. As edicoes do
     * usuario (MetadataOverrides) nao entram aqui: sao aplicadas na leitura.
     */
    fun rememberHeader(
        albumId: String,
        subtitle: String,
        title: String? = null,
        coverUrl: String? = null,
    ) {
        val (kind, year) = headerParts(subtitle)
        val artistLine = subtitle.split("•", "·")
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && it != kind && it != year }
            .orEmpty()
        var changed = false
        var coverChanged = false
        synchronized(lock) {
            val record = records[albumId] ?: return
            val remote = remoteCover(coverUrl)
            coverChanged = remote != null && remote != record.coverUrl
            val next = record.copy(
                title = title?.takeIf { it.isNotBlank() } ?: record.title,
                artist = artistLine.ifBlank { record.artist },
                coverUrl = remote ?: record.coverUrl,
                // Capa nova do catálogo: a cópia local antiga não vale mais
                // como pronta — volta a pendente até o arquivo novo pousar.
                coverLocal = record.coverLocal, // antiga desenha até a nova pousar
                coverDone = if (coverChanged) false else record.coverDone,
                releaseType = kind.ifBlank { record.releaseType },
                year = year.ifBlank { record.year },
            )
            if (next != record) {
                records[albumId] = next
                persistLocked()
                changed = true
            }
        }
        if (changed) _updates.value = _updates.value + 1
        if (coverChanged) {
            appContext?.let { context ->
                scheduleWork(context, albumId)
                launchProcessing(albumId)
            }
        }
    }

    /**
     * #251: com rede, os dados guardados dos baixados acompanham o que a
     * biblioteca e a pagina tem de mais recente. Tipo e ano vem do subtitulo
     * atual da colecao; genero, data, P e creditos sao re-buscados no
     * MusicBrainz; capa nova e baixada; foto que falta volta para a fila.
     * Edicoes (MetadataOverrides) sao aplicadas na leitura e nao se guardam aqui.
     * Chamado ao abrir o app (install) e quando a biblioteca sincroniza.
     */
    fun refresh(context: Context) {
        if (appContext == null) install(context)
        // Coleção sem registro entra, capa sumida volta a pendente: o refresh
        // é também o backfill de quem baixou antes do pacote existir.
        backfillCollections()
        revalidateCovers()
        val collections = Downloads.collections.value
        val now = System.currentTimeMillis()
        val due = ArrayList<String>()
        var changed = false
        synchronized(lock) {
            records.values.forEach { record ->
                val release = collections[record.albumId]
                val (kind, year) = headerParts(release?.subtitle.orEmpty())
                // So a URL remota: rememberCollectionArtwork troca a colecao pela
                // copia local (file:), e isso nao e capa nova.
                val coverUrl = release?.thumbnailUrl?.takeIf {
                    it.isNotBlank() && !it.startsWith("file:") && !it.startsWith("content:")
                }
                val coverChanged = coverUrl != null && coverUrl != record.coverUrl
                // Registro antigo guardava o crédito inteiro como um artista
                // só: abre em nomes um a um, e quem não tem arquivo (e não é
                // "a Apple não tem foto" confirmado) volta para a fila.
                val artists = mergeArtists(record.artists, record.artist)
                val missingPhotos = artists.filter { name ->
                    name !in record.pendingArtists &&
                        name !in record.photoNone &&
                        AppleArtistPhotos.localPhoto(name) == null
                }
                val next = record.copy(
                    artists = artists,
                    title = release?.title?.takeIf { it.isNotBlank() } ?: record.title,
                    releaseType = kind.ifBlank { record.releaseType },
                    year = year.ifBlank { record.year },
                    genre = record.genre.ifBlank {
                        MusicBrainzCredits.albumGenre(record.title, record.artist).orEmpty()
                    },
                    coverUrl = coverUrl ?: record.coverUrl,
                    coverLocal = record.coverLocal, // antiga desenha até a nova pousar
                    coverDone = if (coverChanged) false else record.coverDone,
                    pendingArtists = record.pendingArtists + missingPhotos,
                )
                if (next != record) {
                    records[record.albumId] = next
                    changed = true
                }
                if (!next.complete || now - next.refreshedAt >= REFRESH_INTERVAL_MS) {
                    due += record.albumId
                }
            }
            if (changed) persistLocked()
        }
        // Álbum parcial se completa sozinho: faixa que falta sem falha
        // guardada e sem remoção do usuário volta para a fila (offline,
        // ela só espera a rede). É o que conserta álbum que perdeu jobs
        // numa queda de rede ou de processo.
        backfillMissingTracks(context.applicationContext)
        if (due.isEmpty()) return
        _updates.value = _updates.value + 1
        due.forEach { albumId -> launchProcessing(albumId, refresh = true) }
    }

    /** Re-enfileira as faixas faltantes de todo álbum registrado. */
    private fun backfillMissingTracks(context: Context) {
        val snapshot = synchronized(lock) { records.values.toList() }
        snapshot.forEach { record ->
            val songs = record.toSongs()
            if (songs.isNotEmpty()) {
                Downloads.backfillAlbum(context, record.albumId, songs, record.title)
            }
        }
    }

    /**
     * Primeiro passo no toque em BAIXAR: cria/atualiza o registro e dispara a
     * busca de creditos, fotos e capa agora, sem esperar o audio nem a tela.
     */
    fun start(context: Context, request: Request) {
        if (appContext == null) install(context)
        val (headerKind, headerYear) = headerParts(request.subtitle)
        val record = synchronized(lock) {
            val existing = records[request.albumId]
            val title = existing?.title?.takeIf { it.isNotBlank() } ?: request.title.trim()
            val artist = existing?.artist?.takeIf { it.isNotBlank() } ?: request.artist.trim()
            // Só a URL remota do catálogo: capa editada (file:) não é a capa
            // a guardar, e guardá-la fazia a busca do arquivo falhar para sempre.
            val requestedCover = remoteCover(request.coverUrl)
            val coverChanged = requestedCover != null && existing?.coverUrl != null &&
                requestedCover != existing.coverUrl
            val coverUrl = requestedCover ?: existing?.coverUrl
            val songs = mergeSongs(
                existing?.songs.orEmpty().ifEmpty { collectionSongs(request.albumId) },
                request.songs,
            )
            val artists = mergeArtists(
                existing?.artists.orEmpty(),
                artist,
                request.artists,
            )
            val pending = LinkedHashSet(existing?.pendingArtists.orEmpty())
            artists.forEach { name ->
                if (name !in existing?.photoNone.orEmpty() &&
                    AppleArtistPhotos.localPhoto(name) == null
                ) {
                    pending.add(name)
                }
            }
            val base = existing ?: OfflineAlbumRecord(albumId = request.albumId)
            val next = base.copy(
                title = title,
                artist = artist,
                coverUrl = coverUrl,
                coverLocal = when {
                    coverChanged -> existing?.coverLocal
                    base.coverLocalFileExists() -> base.coverLocal
                    else -> localCover(
                        Downloads.collections.value[request.albumId]?.localArtwork,
                    )
                },
                coverDone = if (coverChanged) false else base.coverDone,
                songs = songs,
                artists = artists,
                pendingArtists = pending.toList(),
                releaseType = base.releaseType.takeIf { it.isNotBlank() } ?: headerKind,
                year = base.year.takeIf { it.isNotBlank() } ?: headerYear,
                description = base.description.ifBlank { request.description.trim() },
                descriptionSource = if (base.description.isBlank() &&
                    request.description.isNotBlank()
                ) {
                    "YouTube"
                } else {
                    base.descriptionSource
                },
                descriptionDone = base.descriptionDone || request.description.isNotBlank(),
            )
            records[request.albumId] = next
            persistLocked()
            next
        }
        if (record.metadataJson.isNotBlank()) restoreMetadata(record)
        if (record.discs.isNotEmpty()) AlbumDiscs.restore(record.albumId, record.discs)
        _updates.value = _updates.value + 1
        scheduleWork(context.applicationContext, request.albumId)
        launchProcessing(request.albumId)
        // O toque em baixar é explícito: falha/remoção guardada contra
        // estas faixas cai, e o que falta do álbum volta para a fila aqui
        // mesmo — sem depender de a tela enfileirar faixa a faixa, e sem
        // rede a fila só espera ela voltar. A pré-checagem de espaço do
        // álbum inteiro roda antes: álbum que não cabe é recusado como um
        // todo, não baixado pela metade.
        val asked = request.songs.ifEmpty { record.toSongs() }
        Downloads.clearAlbumSuppression(request.albumId, asked.map { it.videoId })
        if (asked.size > 1) {
            val app = context.applicationContext
            scope.launch {
                val check = Downloads.spacePrecheck(app, asked)
                if (check.fits) {
                    Downloads.backfillAlbum(app, request.albumId, asked, record.title)
                } else {
                    Downloads.refuseForSpace(app, asked, check.neededBytes, record.title)
                }
            }
        } else {
            Downloads.backfillAlbum(
                context.applicationContext,
                request.albumId,
                asked,
                record.title,
            )
        }
    }

    /**
     * Quanto do álbum baixado está de fato no aparelho, e o que falta —
     * o estado persistido da coleção, para a página mostrar álbum parcial
     * e oferecer retomar em vez de baixar de novo.
     */
    fun downloadState(albumId: String): Downloads.CollectionDownloadState? =
        Downloads.collectionState(albumId)

    private fun restoreMetadata(record: OfflineAlbumRecord) {
        if (record.metadataJson.isBlank() || record.title.isBlank() || record.artist.isBlank()) return
        runCatching {
            MusicBrainzCredits.restoreOfflineAlbum(
                albumTitle = record.title,
                artist = record.artist,
                snapshotJson = record.metadataJson,
                songs = record.toSongs().ifEmpty {
                    collectionSongs(record.albumId).map { ref ->
                        Song(
                            videoId = ref.videoId,
                            title = ref.title,
                            artist = ref.artist,
                            thumbnailUrl = record.coverLocal ?: record.coverUrl,
                            albumName = record.title,
                            durationText = ref.durationText.takeIf { it.isNotBlank() },
                            isExplicit = ref.isExplicit,
                            trackNumber = ref.trackNumber,
                            discNumber = ref.discNumber,
                        )
                    }
                },
            )
        }.onFailure { Log.w(TAG, "could not restore metadata for ${record.albumId}: ${it.message}") }
    }

    private fun OfflineAlbumRecord.toSongs(): List<Song> =
        songs.map { ref ->
            Song(
                videoId = ref.videoId,
                title = ref.title,
                artist = ref.artist,
                thumbnailUrl = coverLocal ?: coverUrl,
                albumName = title,
                durationText = ref.durationText.takeIf { it.isNotBlank() },
                isExplicit = ref.isExplicit,
                trackNumber = ref.trackNumber,
                discNumber = ref.discNumber ?: discs[ref.videoId],
            )
        }

    private fun mergeSongs(existing: List<OfflineAlbumSong>, fresh: List<Song>): List<OfflineAlbumSong> {
        val byId = LinkedHashMap<String, OfflineAlbumSong>()
        existing.forEach { byId[it.videoId] = it }
        fresh.forEach { song ->
            if (song.videoId.isBlank()) return@forEach
            val old = byId[song.videoId]
            byId[song.videoId] = OfflineAlbumSong(
                videoId = song.videoId,
                title = song.title.ifBlank { old?.title.orEmpty() },
                artist = song.artist.ifBlank { old?.artist.orEmpty() },
                durationText = song.durationText?.takeIf { it.isNotBlank() }
                    ?: old?.durationText.orEmpty(),
                isExplicit = song.isExplicit ?: old?.isExplicit,
                trackNumber = song.trackNumber ?: old?.trackNumber,
                discNumber = song.discNumber ?: old?.discNumber,
            )
        }
        // A ordem nova (a da página/card) lidera; o que só o registro tinha
        // continua no fim, na ordem dele.
        val freshIds = fresh.map { it.videoId }.filter { it.isNotBlank() }.distinct()
        return (freshIds + byId.keys.filter { it !in freshIds }).mapNotNull { byId[it] }
    }

    private fun mergeArtists(
        existing: List<String>,
        artistLine: String,
        headerArtists: List<String> = emptyList(),
    ): List<String> {
        val names = LinkedHashSet<String>()
        fun add(name: String?) {
            val clean = name?.trim().orEmpty()
            if (clean.isNotEmpty() && names.none { it.equals(clean, ignoreCase = true) }) {
                names.add(clean)
            }
        }
        // A lista do cabeçalho manda (nome com "&" continua um nome só); sem
        // ela, o crédito é aberto um a um. Registro antigo com o crédito
        // inteiro como um artista é reaberto do mesmo jeito.
        if (headerArtists.isNotEmpty()) {
            headerArtists.forEach(::add)
        } else {
            splitCredit(artistLine).forEach(::add)
        }
        existing.forEach { entry ->
            if (headerArtists.isEmpty() && (',' in entry || " & " in entry)) {
                splitCredit(entry).forEach(::add)
            } else {
                add(entry)
            }
        }
        return names.take(MAX_OFFLINE_ARTISTS)
    }

    private fun persistLocked() {
        val file = indexFile ?: return
        val snapshot = records.values.toList()
        runCatching {
            file.parentFile?.mkdirs()
            val text = json.encodeToString(listSerializer, snapshot)
            val temporary = File(file.parentFile, file.name + ".tmp")
            temporary.writeText(text)
            if (!temporary.renameTo(file)) {
                file.writeText(text)
                temporary.delete()
            }
        }.onFailure { Log.w(TAG, "could not persist offline albums: ${it.message}") }
    }

    private fun launchProcessing(albumId: String, refresh: Boolean = false) {
        if (running[albumId]?.isActive == true) return
        val job = scope.launch { process(albumId, refresh) }
        running[albumId] = job
        job.invokeOnCompletion { running.remove(albumId, job) }
    }

    private fun retryPendingInBackground() {
        val context = appContext ?: return
        val pending = synchronized(lock) {
            records.values.filter { !it.complete }.map { it.albumId }
        }
        pending.forEach { albumId ->
            scheduleWork(context, albumId)
            launchProcessing(albumId)
        }
    }

    /** Chamado pelo worker: processa todos os pendentes e diz se acabou tudo. */
    suspend fun retryPending(context: Context): Boolean {
        if (appContext == null) install(context)
        // O worker só roda com rede: é a hora de a faixa faltante do álbum
        // parcial voltar para a fila junto com o pacote de metadados.
        backfillMissingTracks(context.applicationContext)
        val pending = synchronized(lock) {
            records.values.filter { !it.complete }.map { it.albumId }
        }
        pending.forEach { process(it) }
        return synchronized(lock) { records.values.all { it.complete } }
    }

    /**
     * O pacote inteiro do clique em baixar, em paralelo: capa, créditos
     * (gênero, data, selo/℗ e créditos das faixas), fotos de todos os
     * artistas do cabeçalho, descrição, discos e capa animada automática.
     * O que a rede não deixar fechar fica pendente e o worker tenta de novo
     * quando ela voltar — sem depender de abrir a página depois.
     */
    private suspend fun process(albumId: String, refresh: Boolean = false) {
        val context = appContext ?: return
        val mutex = albumLocks.getOrPut(albumId) { Mutex() }
        mutex.withLock {
            val record = recordFor(albumId) ?: return@withLock
            if (record.complete && !refresh) {
                cancelWork(context, albumId)
                return@withLock
            }
            coroutineScope {
                val coverJob = if (!refresh && record.coverDone &&
                    record.coverLocalFileExists()
                ) {
                    null
                } else {
                    async { fetchCover(context, record) }
                }
                val metadataJob = if (record.metadataDone && !refresh) {
                    null
                } else {
                    async { fetchMetadata(record, refresh) }
                }
                val photosJob = if (record.pendingArtists.isEmpty()) {
                    null
                } else {
                    async { fetchPhotos(record) }
                }
                val descriptionJob = if (record.descriptionDone && !refresh) {
                    null
                } else {
                    async { fetchDescription(context, record) }
                }
                val discsJob = if (record.discsDone && !refresh) {
                    null
                } else {
                    async { fetchDiscs(record) }
                }
                val animatedJob = if (record.animatedDone && !refresh &&
                    (record.animatedCoverUrl.isBlank() &&
                        record.animatedCoverPortraitUrl.isBlank() ||
                        CanvasRepository.localAnimatedCover(
                            context,
                            record.animatedCoverPortraitUrl
                                .ifBlank { record.animatedCoverUrl },
                        ) != null)
                ) {
                    null
                } else {
                    async { fetchAnimated(context, record) }
                }
                val coverAttempt = coverJob?.await()
                    ?: CoverAttempt(record.coverLocalFileExists(), record.coverLocal)
                val metadataResult = metadataJob?.await()
                val photos = photosJob?.await()
                    ?: PhotoAttempt(record.pendingArtists, record.photoNone)
                val description = descriptionJob?.await()
                val discs = discsJob?.await()
                val animated = animatedJob?.await()
                val updated = synchronized(lock) {
                    val current = records[albumId]
                    if (current == null) {
                        null
                    } else {
                        val date = metadataResult?.date?.takeIf { it.isNotBlank() }
                            ?: current.date
                        val next = current.copy(
                            // Capa só fecha com arquivo existente; a cópia
                            // que já estava no disco continua valendo.
                            coverDone = coverAttempt.done &&
                                (coverAttempt.localUrl ?: current.coverLocal) != null,
                            coverLocal = coverAttempt.localUrl ?: current.coverLocal,
                            metadataDone = current.metadataDone ||
                                metadataResult?.done == true,
                            metadataJson = metadataResult?.snapshot
                                ?.takeIf { it.isNotBlank() } ?: current.metadataJson,
                            genre = metadataResult?.genre?.takeIf { it.isNotBlank() }
                                ?: current.genre,
                            date = date,
                            label = metadataResult?.label?.takeIf { it.isNotBlank() }
                                ?: current.label,
                            copyright = metadataResult?.copyright
                                ?.takeIf { it.isNotBlank() } ?: current.copyright,
                            // Ano/tipo também da data do MusicBrainz no
                            // fechamento, quando o subtítulo não os trouxe.
                            year = current.year.ifBlank { date.take(4) }
                                .takeIf { it.length == 4 && it.all(Char::isDigit) }
                                ?: current.year,
                            refreshedAt = if (metadataResult?.done == true) {
                                System.currentTimeMillis()
                            } else {
                                current.refreshedAt
                            },
                            pendingArtists = photos.remaining,
                            photoNone = (current.photoNone + photos.none).distinct(),
                            description = description?.text?.takeIf { it.isNotBlank() }
                                ?: current.description,
                            descriptionSource = description?.source
                                ?.takeIf { it.isNotBlank() } ?: current.descriptionSource,
                            descriptionDone = current.descriptionDone ||
                                description?.done == true,
                            discs = discs?.discs?.takeIf { it.isNotEmpty() }
                                ?: current.discs,
                            discsDone = current.discsDone || discs?.done == true,
                            animatedCoverUrl = animated?.url?.takeIf { it.isNotBlank() }
                                ?: current.animatedCoverUrl,
                            animatedCoverPortraitUrl = animated?.portraitUrl
                                ?.takeIf { it.isNotBlank() }
                                ?: current.animatedCoverPortraitUrl,
                            animatedCoverSource = animated?.source
                                ?.takeIf { it.isNotBlank() }
                                ?: current.animatedCoverSource,
                            animatedDone = current.animatedDone ||
                                animated?.done == true,
                        )
                        records[albumId] = next
                        persistLocked()
                        next
                    }
                }
                if (updated != null) {
                    _updates.value = _updates.value + 1
                    if (updated.discs.isNotEmpty()) {
                        AlbumDiscs.restore(updated.albumId, updated.discs)
                    }
                    if (updated.complete) cancelWork(context, albumId)
                }
            }
        }
    }

    private suspend fun fetchMetadata(record: OfflineAlbumRecord, refresh: Boolean = false): MetadataAttempt {
        val songs = record.toSongs().ifEmpty {
            collectionSongs(record.albumId).map { ref ->
                Song(
                    videoId = ref.videoId,
                    title = ref.title,
                    artist = ref.artist,
                    thumbnailUrl = record.coverLocal ?: record.coverUrl,
                    albumName = record.title,
                    durationText = ref.durationText.takeIf { it.isNotBlank() },
                    isExplicit = ref.isExplicit,
                    trackNumber = ref.trackNumber,
                    discNumber = ref.discNumber,
                )
            }
        }
        val outcome = MusicBrainzCredits.fetchAlbumForOffline(
            albumTitle = record.title,
            artist = record.artist,
            songs = songs,
            timeoutMs = METADATA_TIMEOUT_MS,
            force = refresh,
        )
        val snapshot = MusicBrainzCredits.albumSnapshotJson(record.title, record.artist)
        val genre = MusicBrainzCredits.albumGenre(record.title, record.artist).orEmpty()
        val date = MusicBrainzCredits.albumReleaseDate(record.title, record.artist).orEmpty()
        val label = MusicBrainzCredits.albumLabel(record.title, record.artist).orEmpty()
        val copyright = MusicBrainzCredits.albumCopyright(record.title, record.artist).orEmpty()
        return when (outcome) {
            // Pronto só com snapshot guardável: READY sem snapshot é vazio
            // disfarçado e fica pendente para a próxima tentativa.
            MusicBrainzCredits.AlbumFetchOutcome.READY ->
                MetadataAttempt(!snapshot.isNullOrBlank(), snapshot, genre, date, label, copyright)
            // Ausência confirmada fecha mesmo sem snapshot.
            MusicBrainzCredits.AlbumFetchOutcome.NOT_FOUND ->
                MetadataAttempt(true, snapshot, genre, date, label, copyright)
            MusicBrainzCredits.AlbumFetchOutcome.FAILED ->
                MetadataAttempt(false, snapshot, genre, date, label, copyright)
        }
    }

    private suspend fun fetchPhotos(record: OfflineAlbumRecord): PhotoAttempt {
        val pending = record.pendingArtists
        if (pending.isEmpty()) return PhotoAttempt(emptyList(), record.photoNone)
        val titles = buildList {
            if (record.title.isNotBlank()) add(record.title)
            record.songs.forEach { if (it.title.isNotBlank()) add(it.title) }
            if (size <= 1) {
                collectionSongs(record.albumId).forEach {
                    if (it.title.isNotBlank()) add(it.title)
                }
            }
        }.distinct().take(MAX_PHOTO_TITLES)
        val remaining = Collections.synchronizedList(ArrayList<String>())
        val none = Collections.synchronizedList(ArrayList<String>())
        val gate = Semaphore(PHOTO_PARALLELISM)
        coroutineScope {
            pending.map { artist ->
                async {
                    val result = gate.withPermit {
                        if (titles.isEmpty()) {
                            AppleArtistPhotos.OfflinePhotoResult.FAILED
                        } else {
                            try {
                                AppleArtistPhotos.prepareOffline(artist, titles)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                AppleArtistPhotos.OfflinePhotoResult.FAILED
                            }
                        }
                    }
                    when (result) {
                        AppleArtistPhotos.OfflinePhotoResult.FAILED -> remaining.add(artist)
                        AppleArtistPhotos.OfflinePhotoResult.NONE -> none.add(artist)
                        AppleArtistPhotos.OfflinePhotoResult.SAVED -> Unit
                    }
                }
            }.awaitAll()
        }
        return PhotoAttempt(remaining.toList(), none.toList())
    }

    private suspend fun fetchCover(context: Context, record: OfflineAlbumRecord): CoverAttempt =
        withContext(Dispatchers.IO) {
            // A cópia que já está no disco (coleção ou registro) fecha sem rede.
            localCover(record.coverLocal)?.let { return@withContext CoverAttempt(true, it) }
            localCover(Downloads.collections.value[record.albumId]?.localArtwork)?.let {
                Downloads.rememberCollectionArtwork(record.albumId, it)
                return@withContext CoverAttempt(true, it)
            }
            val url = remoteCover(record.coverUrl)
                ?: remoteCover(Downloads.collections.value[record.albumId]?.thumbnailUrl)
                ?: return@withContext CoverAttempt(false, null)
            val local = try {
                MediaTagger.cacheArtwork(context, url)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "cover failed for ${record.albumId}: ${e.message}")
                null
            } ?: return@withContext CoverAttempt(false, null)
            if (localCover(local) == null) return@withContext CoverAttempt(false, null)
            Downloads.rememberCollectionArtwork(record.albumId, local)
            CoverAttempt(true, local)
        }

    private suspend fun fetchDescription(
        context: Context,
        record: OfflineAlbumRecord,
    ): DescriptionAttempt {
        if (record.description.isNotBlank()) {
            return DescriptionAttempt(true, record.description, record.descriptionSource)
        }
        if (record.title.isBlank() || record.artist.isBlank()) {
            return DescriptionAttempt(true)
        }
        val language = runCatching {
            context.resources.configuration.locales[0].language
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: Locale.getDefault().language
        val key = "${record.albumId}|${language.lowercase(Locale.ROOT)}"
        AlbumDescriptionRepository.cached(key)?.let { cached ->
            return DescriptionAttempt(true, cached.text, cached.source)
        }
        val tracks = record.songs.map { it.title }.filter { it.isNotBlank() }
        return when (
            val result = withTimeoutOrNull(DESCRIPTION_TIMEOUT_MS) {
                AlbumDescriptionRepository.resolve(
                    key = key,
                    album = record.title,
                    artist = record.artist,
                    tracks = tracks,
                    language = language,
                )
            }
        ) {
            is AlbumDescriptionLookup.Found ->
                DescriptionAttempt(true, result.description.text, result.description.source)
            AlbumDescriptionLookup.Missing -> DescriptionAttempt(true)
            // Rede fora/formato: não fecha, o worker tenta quando voltar.
            AlbumDescriptionLookup.Unavailable, null -> DescriptionAttempt(false)
        }
    }

    private suspend fun fetchDiscs(record: OfflineAlbumRecord): DiscsAttempt {
        val songs = record.toSongs().ifEmpty {
            collectionSongs(record.albumId).map { ref ->
                Song(
                    videoId = ref.videoId,
                    title = ref.title,
                    artist = ref.artist,
                    durationText = ref.durationText.takeIf { it.isNotBlank() },
                )
            }
        }
        if (songs.size < 2 || record.title.isBlank() || record.artist.isBlank()) {
            return DiscsAttempt(true, record.discs)
        }
        AlbumDiscs.ensure(record.albumId, record.title, record.artist, songs)
        // ensure resolve em segundo plano (iTunes, depois MusicBrainz): espera
        // a resposta pousar, sem segurar as outras partes do pacote.
        val answered = withTimeoutOrNull(DISCS_TIMEOUT_MS) {
            while (!AlbumDiscs.answered(record.albumId)) delay(250L)
            true
        } == true
        if (!answered) return DiscsAttempt(false, record.discs)
        val places = AlbumDiscs.placesFor(record.albumId)
        return DiscsAttempt(true, places.mapValues { it.value.disc })
    }

    private suspend fun fetchAnimated(
        context: Context,
        record: OfflineAlbumRecord,
    ): AnimatedAttempt {
        if (!AppSettings.animatedCanvas.value) return AnimatedAttempt(true)
        if (record.animatedCoverUrl.isNotBlank() ||
            record.animatedCoverPortraitUrl.isNotBlank()
        ) {
            // URL guardada sem bytes não fecha: baixa a cópia local agora
            // (registro antigo "completo" ganha os bytes no backfill).
            val remote = record.animatedCoverPortraitUrl
                .ifBlank { record.animatedCoverUrl }
            val local = CanvasRepository.localAnimatedCover(context, remote)
                ?: CanvasRepository.persistAnimatedCover(
                    context,
                    remote,
                    CanvasRepository.albumPortraitQuality(
                        context.resources.displayMetrics.widthPixels,
                    ).heightRange,
                    record.title,
                    record.artist,
                )
            return AnimatedAttempt(
                local != null,
                record.animatedCoverUrl,
                record.animatedCoverPortraitUrl,
                record.animatedCoverSource,
            )
        }
        if (record.title.isBlank() || record.artist.isBlank()) return AnimatedAttempt(true)
        val widthPx = context.resources.displayMetrics.widthPixels
        val quality = CanvasRepository.albumPortraitQuality(widthPx)
        val found = try {
            withTimeoutOrNull(ANIMATED_TIMEOUT_MS) {
                CanvasRepository.canvasForAlbum(
                    album = record.title,
                    artist = record.artist,
                    requirePortrait = true,
                    portraitHeightRange = quality.heightRange,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (found != null) {
            val local = CanvasRepository.persistAnimatedCover(
                context,
                found.portraitUrl ?: found.url,
                quality.heightRange,
                record.title,
                record.artist,
            )
            return AnimatedAttempt(
                done = local != null,
                url = found.url,
                portraitUrl = found.portraitUrl.orEmpty(),
                source = found.source.name,
            )
        }
        // Miss sem rede não fecha: quando ela voltar, tenta de novo. Miss com
        // rede é ausência respondida pelas fontes e fecha.
        return AnimatedAttempt(done = hasNetwork(context))
    }

    private fun hasNetwork(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = runCatching {
            manager.getNetworkCapabilities(network)
        }.getOrNull() ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun scheduleWork(context: Context, albumId: String) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<OfflineAlbumMetadataWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_PREFIX + albumId,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }.onFailure { Log.w(TAG, "could not schedule metadata retry: ${it.message}") }
    }

    private fun cancelWork(context: Context, albumId: String) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_PREFIX + albumId)
        }
    }
}

/** #247: tenta de novo, quando a rede volta, os creditos/fotos/capa pendentes. */
class OfflineAlbumMetadataWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = runCatching {
        if (OfflineAlbums.retryPending(applicationContext)) Result.success() else Result.retry()
    }.getOrElse { Result.retry() }
}
