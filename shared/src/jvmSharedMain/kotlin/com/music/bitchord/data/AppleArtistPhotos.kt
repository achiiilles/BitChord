package com.music.bitchord.data

import com.music.bitchord.data.DebugLog as Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import okio.Buffer
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

/**
 * An artist's photo as Apple Music shows it — the square portrait on their
 * artist page — found from nothing but their name. Top Picks draws its
 * artists with these rather than YouTube's channel art.
 *
 * Two public, unauthenticated requests, both small:
 *  - the iTunes search API turns the name into the artist's Apple Music
 *    page, taken only when the name it gives back is the name asked for *and*
 *    that Apple artist shares a song or release title with the YouTube
 *    artist's own page ([AppleCatalogue]) — a name alone has put another
 *    "Krsna"'s face on KR$NA;
 *  - that page's `og:image`, read off the first few kilobytes of the page —
 *    the tag sits near the top of a document that runs to most of a megabyte,
 *    so the rest is never downloaded.
 *
 * The photo comes back as an `is1-ssl.mzstatic.com` template whose last path
 * segment is the size; callers ask for the size they draw at (see the UI's
 * `croppedAt`). Answers, misses included, are kept for the process and handed
 * to [seed] / [snapshot] to outlive it, so a row rebuilt on every Home open
 * looks each artist up once.
 */
object AppleArtistPhotos {

    private const val TAG = "AppleArtistPhotos"
    private const val HEAD_LIMIT = 64 * 1024
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0 Safari/537.36"

    /**
     * [KEY_PREFIX] + normalised name → photo, or "" for an artist Apple has no
     * (proven) photo of.
     */
    private val known = ConcurrentHashMap<String, String>()

    /**
     * Marks answers made with the catalogue check. Answers stored before it
     * were matched on name alone, so [seed] drops anything without it. v3
     * also drops every earlier miss: artists Apple has no portrait for were
     * remembered as photoless, and the promo-image fallback below gives
     * them a second chance.
     */
    private const val KEY_PREFIX = "v3|"

    /**
     * #183: o cache também em disco — a foto que já foi encontrada (ou a
     * ausência que já foi conferida) chega na primeira composição da página,
     * sem repetir a busca no iTunes e no Apple Music a cada abertura do app.
     * Mesma ideia do cache da paleta (#163).
     */
    private const val DISK_FILE = "artist-photos.tsv"
    /** #247: bytes das fotos guardadas com os albuns baixados (filesDir, fora do cacheDir). */
    private const val PHOTO_FILES_FILE = "artist-photo-files.tsv"
    @Volatile private var photoDir: File? = null
    private val photoFiles = ConcurrentHashMap<String, String>()
    private val photoDiskLock = Any()
    private val _updates = MutableStateFlow(0L)
    /** Muda quando uma foto local e gravada; a tela observa. */
    val updates: StateFlow<Long> = _updates.asStateFlow()
    @Volatile private var diskFile: File? = null
    @Volatile private var diskInstalled = false
    private val diskLock = Any()

    /** Uma busca por artista de cada vez: o prefetch e o cabeçalho não pedem duas vezes. */
    private val locks = ConcurrentHashMap<String, Mutex>()

    private val prefetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefetchLimiter = Semaphore(2)

    private val client by lazy {
        Http.client.newBuilder()
            .callTimeout(8, TimeUnit.SECONDS)
            .connectTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    private val json = Json { ignoreUnknownKeys = true }

    private val OG_IMAGE = Regex("""property="og:image"\s+content="([^"]+)"""")

    /**
     * #183: chamar uma vez, antes da composição, com o cacheDir. Lê o arquivo
     * na hora (é pequeno) para [cached] já responder no primeiro quadro.
     */
    fun installCacheDir(directoryOf: () -> File) {
        if (diskInstalled) return
        diskInstalled = true
        val directory = runCatching { directoryOf() }.getOrNull() ?: return
        val file = File(directory, DISK_FILE)
        diskFile = file
        if (!file.exists()) return
        runCatching {
            file.forEachLine { line ->
                val tab = line.indexOf('\t')
                if (tab <= 0) return@forEachLine
                val key = line.substring(0, tab)
                val value = line.substring(tab + 1)
                if (!key.startsWith(KEY_PREFIX)) return@forEachLine
                val usable = value.isEmpty() || value.startsWith("https://is1-ssl.mzstatic.com/image/thumb/")
                if (usable) known.putIfAbsent(key, value)
            }
        }
    }

    /** #247: chamar uma vez com a pasta das fotos guardadas (filesDir). */
    fun installPhotoDir(directoryOf: () -> File) {
        if (photoDir != null) return
        val directory = runCatching { directoryOf() }.getOrNull() ?: return
        if (!directory.exists()) runCatching { directory.mkdirs() }
        photoDir = directory
        val file = File(directory, PHOTO_FILES_FILE)
        if (!file.exists()) return
        runCatching {
            file.forEachLine { line ->
                val tab = line.indexOf('\t')
                if (tab <= 0) return@forEachLine
                val key = line.substring(0, tab)
                val path = line.substring(tab + 1)
                if (key.startsWith(KEY_PREFIX) && path.isNotEmpty() && File(path).isFile) {
                    photoFiles.putIfAbsent(key, path)
                }
            }
        }
    }

    private fun savePhotoFiles() {
        val directory = photoDir ?: return
        synchronized(photoDiskLock) {
            runCatching {
                val text = buildString {
                    photoFiles.forEach { (key, path) ->
                        append(key)
                        append('\t')
                        append(path)
                        append('\n')
                    }
                }
                directory.mkdirs()
                val file = File(directory, PHOTO_FILES_FILE)
                val temporary = File(directory, PHOTO_FILES_FILE + ".tmp")
                temporary.writeText(text)
                if (!temporary.renameTo(file)) {
                    file.writeText(text)
                    temporary.delete()
                }
            }
        }
    }

    /** #247: file:// da foto guardada no aparelho, ou null se nao ha copia local. */
    fun localPhoto(artistName: String): String? {
        val name = artistName.matchKey()
        if (name.isEmpty()) return null
        val path = photoFiles[KEY_PREFIX + name] ?: return null
        val file = File(path)
        if (!file.isFile || file.length() == 0L) return null
        return "file://${file.absolutePath}"
    }

    /** #247: a local vence a remota (abre sem rede); sem local, a URL de sempre. */
    fun displayPhoto(artistName: String): String? = localPhoto(artistName) ?: cached(artistName)

    private fun persistPhotoBytes(key: String, url: String): Boolean {
        val directory = photoDir ?: return false
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        val target = File(directory, "$hash.jpg")
        if (target.isFile && target.length() > 0L) {
            photoFiles[key] = target.absolutePath
            return true
        }
        return try {
            val request = Request.Builder().url(portraitUrl(url)).header("User-Agent", USER_AGENT).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val bytes = response.body?.bytes() ?: return false
                if (bytes.isEmpty()) return false
                if (!directory.exists() && !directory.mkdirs()) return false
                val temporary = File(directory, ".$hash-${System.nanoTime()}.part")
                try {
                    temporary.writeBytes(bytes)
                    if (!temporary.renameTo(target)) {
                        temporary.copyTo(target, overwrite = true)
                        temporary.delete()
                    }
                } finally {
                    temporary.delete()
                }
                photoFiles[key] = target.absolutePath
                savePhotoFiles()
                _updates.value = _updates.value + 1
                true
            }
        } catch (e: Exception) {
            Log.d(TAG, "could not save photo bytes for $key: $e")
            false
        }
    }

    enum class OfflinePhotoResult { SAVED, NONE, FAILED }

    /**
     * #247: garante a foto do artista guardada em bytes para abrir sem rede.
     * SAVED = arquivo pronto; NONE = a Apple nao tem foto (nao tenta de novo);
     * FAILED = rede/servidor falhou (fica pendente para tentar quando voltar).
     */
    suspend fun prepareOffline(artistName: String, titles: Collection<String>): OfflinePhotoResult =
        withContext(Dispatchers.IO) {
            val name = artistName.matchKey()
            if (name.isEmpty()) return@withContext OfflinePhotoResult.NONE
            val key = KEY_PREFIX + name
            known[key]?.let { url ->
                if (url.isEmpty()) return@withContext OfflinePhotoResult.NONE
                if (localPhoto(artistName) != null) return@withContext OfflinePhotoResult.SAVED
                return@withContext if (persistPhotoBytes(key, url)) OfflinePhotoResult.SAVED
                else OfflinePhotoResult.FAILED
            }
            val lock = synchronized(locks) { locks.getOrPut(key) { Mutex() } }
            lock.withLock {
                known[key]?.let { url ->
                    if (url.isEmpty()) return@withLock OfflinePhotoResult.NONE
                    if (localPhoto(artistName) != null) return@withLock OfflinePhotoResult.SAVED
                    return@withLock if (persistPhotoBytes(key, url)) OfflinePhotoResult.SAVED
                    else OfflinePhotoResult.FAILED
                }
                val keys = AppleCatalogue.keys(runCatching { titles }.getOrDefault(emptyList()))
                if (keys.isEmpty()) return@withLock OfflinePhotoResult.FAILED
                val found = try {
                    lookup(artistName, name, keys)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.d(TAG, "offline photo lookup failed for $artistName: $e")
                    return@withLock OfflinePhotoResult.FAILED
                }
                val value = found.orEmpty()
                known[key] = value
                saveDisk()
                if (value.isEmpty()) return@withLock OfflinePhotoResult.NONE
                if (persistPhotoBytes(key, value)) OfflinePhotoResult.SAVED
                else OfflinePhotoResult.FAILED
            }
        }

    private fun saveDisk() {
        val file = diskFile ?: return
        synchronized(diskLock) {
            runCatching {
                val text = buildString {
                    known.forEach { (key, url) ->
                        if (key.startsWith(KEY_PREFIX)) {
                            append(key)
                            append('\t')
                            append(url)
                            append('\n')
                        }
                    }
                }
                file.parentFile?.mkdirs()
                val temporary = File(file.parentFile, file.name + ".tmp")
                temporary.writeText(text)
                if (!temporary.renameTo(file)) {
                    file.writeText(text)
                    temporary.delete()
                }
            }
        }
    }

    /**
     * #183: o que já está em memória ou em disco para [artistName], sem rede —
     * null quando nunca foi buscado ou quando a busca já disse que não há foto.
     * É o que deixa o cabeçalho do álbum desenhar a foto no primeiro quadro.
     */
    fun cached(artistName: String): String? {
        val name = artistName.matchKey()
        if (name.isEmpty()) return null
        return known[KEY_PREFIX + name]?.ifEmpty { null }
    }

    /**
     * #183: aquece o cache da foto do artista em segundo plano, sem segurar a
     * tela. [titles] são os títulos do álbum (ou da página) usados para provar
     * que o artista da Apple é o mesmo; [onFound] recebe a URL quando pronta
     * (para o chamador já pedir o bitmap ao Coil, se quiser).
     */
    fun prefetch(
        artistName: String,
        titles: Collection<String>,
        onFound: ((String) -> Unit)? = null,
    ) {
        val name = artistName.matchKey()
        if (name.isEmpty() || titles.isEmpty()) return
        val key = KEY_PREFIX + name
        if (known.containsKey(key)) {
            known[key]?.takeIf { it.isNotEmpty() }?.let { url ->
                onFound?.let { callback -> runCatching { callback(url) } }
            }
            return
        }
        prefetchScope.launch {
            prefetchLimiter.withPermit {
                val url = runCatching {
                    photoFor(artistName, catalogue = { titles })
                }.getOrNull() ?: return@withPermit
                onFound?.let { callback -> runCatching { callback(url) } }
            }
        }
    }

    /** Answers from an earlier process. */
    fun seed(photos: Map<String, String>) {
        photos.forEach { (key, url) ->
            val usable = url.startsWith("https://is1-ssl.mzstatic.com/image/thumb/")
            if (key.startsWith(KEY_PREFIX) && (url.isEmpty() || usable)) known.putIfAbsent(key, url)
        }
    }

    /** Everything known now, misses included, for [seed] next time. */
    fun snapshot(): Map<String, String> = HashMap(known)

    /**
     * [artistName]'s Apple Music photo, or null when Apple has none that
     * provably is them. [catalogue] is the YouTube artist's own song and
     * release titles ([AppleCatalogue.titlesOf]); it is only asked for on a
     * cache miss, since it may cost a page fetch. With no titles nothing can be
     * proved, and nothing is asked or remembered. Never throws.
     */
    suspend fun photoFor(
        artistName: String,
        catalogue: suspend () -> Collection<String>,
        forceRefresh: Boolean = false,
    ): String? {
        val name = artistName.matchKey()
        if (name.isEmpty()) return null
        val key = KEY_PREFIX + name
        if (!forceRefresh) known[key]?.let { return it.ifEmpty { null } }
        val lock = synchronized(locks) { locks.getOrPut(key) { Mutex() } }
        return lock.withLock {
            if (!forceRefresh) known[key]?.let { return@withLock it.ifEmpty { null } }
            val titles = AppleCatalogue.keys(runCatching { catalogue() }.getOrDefault(emptyList()))
            if (titles.isEmpty()) return@withLock null
            val found = withContext(Dispatchers.IO) {
                runCatching { lookup(artistName, name, titles) }
                    .onFailure { Log.d(TAG, "lookup failed for $artistName: $it") }
                    .getOrElse { return@withContext null } // a network miss: not remembered
                    ?: ""
            } ?: return@withLock null
            known[key] = found
            withContext(Dispatchers.IO) { saveDisk() }
            found.ifEmpty { null }
        }
    }

    /** O avatar quadrado da linha do artista: 720x720 quando o og:image é o banner 1200x630. */
    fun portraitUrl(url: String): String =
        if (url.endsWith("/1200x630cw.png")) {
            url.substringBeforeLast("/") + "/720x720cc.jpg"
        } else {
            url
        }

    /** O primeiro artista de uma linha de crédito vinda de subtitle ("Album • Artista • 2023"). */
    fun artistNameFromSubtitle(subtitle: String): String {
        val parts = subtitle.split('•', '·').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""
        if (parts.size == 1) return parts[0].substringBefore(',').trim()
        val year = parts.lastOrNull { it.length == 4 && it.all { ch -> ch.isDigit() } }
        val credit = parts
            .filter { it != year && it.lowercase(Locale.ROOT) !in ALBUM_KIND_WORDS }
            .joinToString(", ")
        return credit.substringBefore(',').trim()
    }

    /**
     * The same search the artist page's header art makes
     * (`AppleArtistArtRepository`), so a Top Picks card shows the face that
     * page does: the US store, names compared on their letters and digits
     * alone — "Vishal-Shekhar" and "Vishal & Shekhar" are one name — and the
     * best-known match first.
     *
     * Apple can list the same artist twice, and the lesser entry often has no
     * photo, only one of their record covers. So a match whose page has no
     * real photo passes the turn to the next one with the same name. Every
     * candidate must first share a title with [titles]; one that doesn't is
     * somebody else and is never counted against [MATCHES_TRIED].
     */
    private fun lookup(artistName: String, key: String, titles: Set<String>): String? {
        val url = "https://itunes.apple.com/search?term=${URLEncoder.encode(artistName, "UTF-8")}" +
            "&entity=musicArtist&limit=5"
        val body = client.newCall(Request.Builder().url(url).header("User-Agent", USER_AGENT).build())
            .execute().use { response ->
                if (!response.isSuccessful) throw java.io.IOException("iTunes search HTTP ${response.code}")
                response.body?.string() ?: throw java.io.IOException("iTunes search: empty body")
            }
        val results = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return null
        val links = results.asSequence()
            .map { it.jsonObject }
            .filter { it.string("artistName").orEmpty().matchKey() == key }
            .filter { it.string("artistLinkUrl").orEmpty().startsWith("https://music.apple.com/") }
            .filter { result ->
                val id = result.string("artistId")?.toLongOrNull() ?: return@filter false
                AppleCatalogue.sharesTitles(id, titles).also { shares ->
                    if (!shares) Log.d(TAG, "$artistName: Apple ${result.string("artistName")} ($id) shares no titles, skipped")
                }
            }
            .mapNotNull { it.string("artistLinkUrl")?.substringBefore('?') }
            .take(MATCHES_TRIED)
            .toList()
        // A real portrait first. Artists Apple has no portrait uploaded for
        // (plenty of older and smaller catalogues) fall back to the page's
        // own promo image — name and catalogue proof above still hold, so
        // it is provably this artist's page even when the picture is a
        // record cover rather than a face.
        return links.firstNotNullOfOrNull { ogImage(it, requirePortrait = true) }
            ?: links.firstNotNullOfOrNull { ogImage(it, requirePortrait = false) }
    }

    private const val MATCHES_TRIED = 2

    private fun String.matchKey(): String = AppleCatalogue.matchKey(this)

    /** The page's `og:image`, read off its head and the download dropped as soon as it's found. */
    private fun ogImage(pageUrl: String, requirePortrait: Boolean): String? =
        client.newCall(Request.Builder().url(pageUrl).header("User-Agent", USER_AGENT).build()).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("Apple page HTTP ${response.code}")
            val source = response.body?.source() ?: return null
            val buffer = Buffer()
            val head = StringBuilder()
            while (head.length < HEAD_LIMIT && source.read(buffer, 8_192) != -1L) {
                head.append(buffer.readUtf8())
                OG_IMAGE.find(head)?.let { found ->
                    val url = found.groupValues[1]
                    return if (!requirePortrait || isArtistPhoto(url)) url else null
                }
                if ("</head>" in head) return null
            }
            null
        }

    /**
     * A portrait rather than a stand-in. Apple's artist photos live under
     * `Features…` or `AMCArtistImages…`; an artist it has no photo of gets the
     * cover of one of their records instead (`Music…`), which on a card billed
     * "Featuring" reads as a film poster, not a person — so that counts as no
     * photo.
     */
    private fun isArtistPhoto(url: String): Boolean {
        val bucket = url.substringAfter("mzstatic.com/image/thumb/", "").substringBefore('/')
        return bucket.startsWith("Features") || bucket.startsWith("AMCArtistImages")
    }

    private fun JsonObject.string(name: String): String? = this[name]?.jsonPrimitive?.content
}

/** Palavras de subtitle que dizem o tipo de página, não quem é o artista. */
private val ALBUM_KIND_WORDS = setOf(
    "album", "single", "ep", "playlist", "artist", "podcast", "episode", "song", "video",
    "álbum", "artista", "episódio", "música", "vídeo",
)
