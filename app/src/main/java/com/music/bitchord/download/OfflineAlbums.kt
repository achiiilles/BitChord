package com.music.bitchord.download

import android.content.Context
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
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.creditedArtistsOf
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Serializable
data class OfflineAlbumSong(
    val videoId: String,
    val title: String,
    val artist: String,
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
) {
    val complete: Boolean get() = metadataDone && pendingArtists.isEmpty() && coverDone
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
    )

    private data class MetadataAttempt(val done: Boolean, val snapshot: String?)
    private data class CoverAttempt(val done: Boolean, val localUrl: String?)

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
        retryPendingInBackground()
    }

    fun recordFor(albumId: String): OfflineAlbumRecord? = synchronized(lock) { records[albumId] }

    /**
     * Primeiro passo no toque em BAIXAR: cria/atualiza o registro e dispara a
     * busca de creditos, fotos e capa agora, sem esperar o audio nem a tela.
     */
    fun start(context: Context, request: Request) {
        if (appContext == null) install(context)
        val record = synchronized(lock) {
            val existing = records[request.albumId]
            val title = existing?.title?.takeIf { it.isNotBlank() } ?: request.title.trim()
            val artist = existing?.artist?.takeIf { it.isNotBlank() } ?: request.artist.trim()
            val coverUrl = existing?.coverUrl?.takeIf { it.isNotBlank() }
                ?: request.coverUrl?.takeIf { it.isNotBlank() }
            val songs = mergeSongs(existing?.songs.orEmpty(), request.songs)
            val artists = mergeArtists(existing?.artists.orEmpty(), artist, request.songs)
            val knownArtists = existing?.artists.orEmpty()
            val pending = LinkedHashSet(existing?.pendingArtists.orEmpty())
            artists.forEach { name ->
                if (name !in knownArtists && AppleArtistPhotos.localPhoto(name) == null) {
                    pending.add(name)
                }
            }
            val next = OfflineAlbumRecord(
                albumId = request.albumId,
                title = title,
                artist = artist,
                coverUrl = coverUrl,
                coverLocal = existing?.coverLocal,
                songs = songs,
                artists = artists,
                pendingArtists = pending.toList(),
                metadataDone = existing?.metadataDone ?: false,
                metadataJson = existing?.metadataJson.orEmpty(),
                coverDone = existing?.coverDone ?: false,
            )
            records[request.albumId] = next
            persistLocked()
            next
        }
        if (record.metadataJson.isNotBlank()) restoreMetadata(record)
        _updates.value = _updates.value + 1
        scheduleWork(context.applicationContext, request.albumId)
        launchProcessing(request.albumId)
    }

    private fun restoreMetadata(record: OfflineAlbumRecord) {
        if (record.metadataJson.isBlank() || record.title.isBlank() || record.artist.isBlank()) return
        runCatching {
            MusicBrainzCredits.restoreOfflineAlbum(
                albumTitle = record.title,
                artist = record.artist,
                snapshotJson = record.metadataJson,
                songs = record.toSongs(),
            )
        }.onFailure { Log.w(TAG, "could not restore metadata for ${record.albumId}: ${it.message}") }
    }

    private fun OfflineAlbumRecord.toSongs(): List<Song> =
        songs.map { ref ->
            Song(
                videoId = ref.videoId,
                title = ref.title,
                artist = ref.artist,
                thumbnailUrl = coverUrl,
                albumName = title,
            )
        }

    private fun mergeSongs(existing: List<OfflineAlbumSong>, fresh: List<Song>): List<OfflineAlbumSong> {
        val result = existing.toMutableList()
        val seen = existing.mapTo(HashSet()) { it.videoId }
        fresh.forEach { song ->
            if (song.videoId.isNotBlank() && seen.add(song.videoId)) {
                result += OfflineAlbumSong(song.videoId, song.title, song.artist)
            }
        }
        return result
    }

    private fun mergeArtists(existing: List<String>, artistLine: String, songs: List<Song>): List<String> {
        val names = LinkedHashSet<String>()
        names.addAll(existing)
        fun add(name: String?) {
            val clean = name?.trim().orEmpty()
            if (clean.isNotEmpty() && names.none { it.equals(clean, ignoreCase = true) }) names.add(clean)
        }
        add(artistLine)
        add(AppleArtistPhotos.artistNameFromSubtitle(artistLine))
        songs.forEach { song ->
            val credited = creditedArtistsOf(song).map { it.name }
            if (credited.isEmpty()) add(song.artist) else credited.forEach { add(it) }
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

    private fun launchProcessing(albumId: String) {
        if (running[albumId]?.isActive == true) return
        val job = scope.launch { process(albumId) }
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
        val pending = synchronized(lock) {
            records.values.filter { !it.complete }.map { it.albumId }
        }
        pending.forEach { process(it) }
        return synchronized(lock) { records.values.all { it.complete } }
    }

    private suspend fun process(albumId: String) {
        val context = appContext ?: return
        val mutex = albumLocks.getOrPut(albumId) { Mutex() }
        mutex.withLock {
            val record = recordFor(albumId) ?: return@withLock
            if (record.complete) {
                cancelWork(context, albumId)
                return@withLock
            }
            coroutineScope {
                val coverJob = if (record.coverDone) null else async { fetchCover(context, record) }
                val metadataJob = if (record.metadataDone) null else async { fetchMetadata(record) }
                val photosJob = if (record.pendingArtists.isEmpty()) null else async { fetchPhotos(record) }
                val coverAttempt = coverJob?.await() ?: CoverAttempt(true, record.coverLocal)
                val metadataResult = metadataJob?.await()
                val remaining = photosJob?.await() ?: record.pendingArtists
                val updated = synchronized(lock) {
                    val current = records[albumId]
                    if (current == null) {
                        null
                    } else {
                        val next = current.copy(
                            coverDone = current.coverDone || coverAttempt.done,
                            coverLocal = coverAttempt.localUrl ?: current.coverLocal,
                            metadataDone = current.metadataDone || metadataResult?.done == true,
                            metadataJson = metadataResult?.snapshot?.takeIf { it.isNotBlank() }
                                ?: current.metadataJson,
                            pendingArtists = remaining,
                        )
                        records[albumId] = next
                        persistLocked()
                        next
                    }
                }
                if (updated != null) {
                    _updates.value = _updates.value + 1
                    if (updated.complete) cancelWork(context, albumId)
                }
            }
        }
    }

    private suspend fun fetchMetadata(record: OfflineAlbumRecord): MetadataAttempt {
        val outcome = MusicBrainzCredits.fetchAlbumForOffline(
            albumTitle = record.title,
            artist = record.artist,
            songs = record.toSongs(),
            timeoutMs = METADATA_TIMEOUT_MS,
        )
        val snapshot = MusicBrainzCredits.albumSnapshotJson(record.title, record.artist)
        return when (outcome) {
            MusicBrainzCredits.AlbumFetchOutcome.READY -> MetadataAttempt(true, snapshot)
            MusicBrainzCredits.AlbumFetchOutcome.NOT_FOUND -> MetadataAttempt(true, snapshot)
            MusicBrainzCredits.AlbumFetchOutcome.FAILED -> MetadataAttempt(false, snapshot)
        }
    }

    private suspend fun fetchPhotos(record: OfflineAlbumRecord): List<String> {
        val pending = record.pendingArtists
        if (pending.isEmpty()) return emptyList()
        val titles = buildList {
            if (record.title.isNotBlank()) add(record.title)
            record.songs.forEach { if (it.title.isNotBlank()) add(it.title) }
        }.distinct().take(MAX_PHOTO_TITLES)
        val remaining = Collections.synchronizedList(ArrayList<String>())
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
                    if (result == AppleArtistPhotos.OfflinePhotoResult.FAILED) remaining.add(artist)
                }
            }.awaitAll()
        }
        return remaining.toList()
    }

    private suspend fun fetchCover(context: Context, record: OfflineAlbumRecord): CoverAttempt =
        withContext(Dispatchers.IO) {
            val url = record.coverUrl?.takeIf { it.isNotBlank() }
                ?: return@withContext CoverAttempt(true, record.coverLocal)
            val local = try {
                MediaTagger.cacheArtwork(context, url)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "cover failed for ${record.albumId}: ${e.message}")
                null
            } ?: return@withContext CoverAttempt(false, null)
            Downloads.rememberCollectionArtwork(record.albumId, local)
            CoverAttempt(true, local)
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
