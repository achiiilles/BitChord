package com.music.bitchord.data.canvas

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import com.music.bitchord.data.DebugLog as Log
import com.music.bitchord.data.Http
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Finds the looping video that belongs behind a track's or a release's cover
 * art — Spotify's Canvas, Apple's motion artwork.
 *
 * Four sources, asked in turn until one answers. They cover genuinely
 * different ground rather than being four routes to the same catalogue:
 * Apple has the most, Tidal has square covers on a lot of what Apple misses,
 * the community index is the only one that reaches back catalogue, and
 * Spotify has the original Canvas but needs the listener's own session
 * cookie to reach (see [SpotifyCanvas]) and is a free no-op without one.
 * Spotify goes last by default even once it's set up: it's the heaviest of the
 * four to reach (an offscreen WebView, not just a request) and the other three
 * between them already cover most of what it would have answered. The Spotify
 * integration setting can deliberately put it first when its original Canvas
 * is more important to the listener than that lookup cost.
 *
 * Every one of them is a public endpoint belonging to someone else, reached
 * without an account, and all of them will confidently answer a search with
 * the wrong record. So the shape of this is: ask, then re-check the answer
 * against what was asked for ([CanvasArtwork.matches]), and treat any failure
 * — network, parse, mismatch — as simply no canvas. The still art is always
 * underneath, so nothing here can break the player or the album page.
 *
 * Results are cached, misses included: nothing having a canvas is the common
 * case, and without negative caching every revisit would pay for three
 * lookups again to learn the same thing.
 */
object CanvasRepository {

    private const val TAG = "CanvasRepository"
    private const val CACHE_SIZE = 64

    /**
     * A settled answer for one track or release.
     *
     * [withAlbum] records whether the album name was known when this was
     * worked out. It is the one thing that can turn a miss into a hit later:
     * the album is what makes the catalogue searches land, and on the player
     * it resolves a beat after the track starts. A miss reached without it is
     * therefore provisional; everything else is final.
     */
    private class Entry(val artwork: CanvasArtwork?, val withAlbum: Boolean)

    private val cache = object : LinkedHashMap<String, Entry>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>) =
            size > CACHE_SIZE
    }

    // Skipping through a queue fires a lookup per track. Serialising them
    // keeps three providers' worth of requests off the wire at once, and means
    // a track that was already resolved by the time its turn comes up is
    // answered from the cache instead of fetched again.
    private val lock = Mutex()

    /**
     * The canvas for [song], or null when there isn't one. Never throws.
     *
     * A local file with no catalogue identity (no [Song.videoId]) is answered
     * as a miss without a request — there is nothing to search on.  Downloaded
     * tracks carry a videoId and full metadata, so they get the same canvas
     * lookup as streaming ones; network guards live in the caller
     * ([NowPlayingScreen], which checks [AppSettings.canvasOverCellular]).
     */
    suspend fun canvasFor(song: Song): CanvasArtwork? {
        // Only skip when there is no catalogue identity to search on.
        if (song.videoId.isBlank() && (song.localUri != null || song.localPath != null)) return null

        val title = song.title.cleaned()
        val artist = song.artist.cleaned()
        if (title.isBlank() || artist.isBlank()) return null

        // Keyed on the track alone. The album is deliberately not part of
        // this: it arrives after the player opens, and keying on it made the
        // late arrival look like a different question and run the whole chain
        // a second time. [reusable] decides when the earlier answer still
        // stands instead.
        val album = song.albumName
        val spotifyFirst = AppSettings.effectivePrioritizeSpotifyCanvas.value
        val spotifyDisabled = AppSettings.disableSpotifyCanvas.value
        val key = cacheKey("song|${song.videoId}", spotifyFirst, spotifyDisabled)

        return resolve(key, album != null) {
            if (spotifyFirst) {
                firstHit(
                    { if (AppSettings.disableSpotifyCanvas.value) null else SpotifyCanvas.search(title, artist, album) },
                    { AppleMusicCanvas.search(title, artist, album) },
                    { TidalCanvas.search(title, artist, album) },
                    { CommunityCanvas.search(title, artist, album) },
                ) { it.matches(title, artist, album) }
            } else {
                firstHit(
                    { AppleMusicCanvas.search(title, artist, album) },
                    { TidalCanvas.search(title, artist, album) },
                    { CommunityCanvas.search(title, artist, album) },
                    { if (AppSettings.disableSpotifyCanvas.value) null else SpotifyCanvas.search(title, artist, album) },
                ) { it.matches(title, artist, album) }
            }
        }
    }

    /**
     * The animated covers the lyrics share can offer for [song], by source.
     *
     * Starts from the clip the player is already showing ([cached]) — that is
     * the one the listener has seen, and it was found with the album in hand,
     * which is what lets Apple's search land. Searching again here without it
     * was turning the player's own clip down. Whatever source the player's
     * clip didn't come from is then looked up on its own, Apple and Spotify
     * each, rather than first-hit-wins. A clip from Tidal or the community
     * index comes back under [CanvasSource.OTHER]. Each search is held to
     * [CanvasArtwork.matches].
     */
    suspend fun shareClipsFor(song: Song): Map<CanvasSource, CanvasArtwork> = coroutineScope {
        val playing = cached(song)
        val title = song.title.cleaned()
        val artist = song.artist.cleaned()
        if (title.isBlank() || artist.isBlank()) {
            return@coroutineScope playing?.let { mapOf(it.source to it) }.orEmpty()
        }
        val album = song.albumName ?: playing?.album
        fun CanvasArtwork?.ok() = this?.takeIf { it.matches(title, artist, album) }
        val apple = async(Dispatchers.IO) {
            if (playing?.source == CanvasSource.APPLE) playing
            else runCatching { AppleMusicCanvas.search(title, artist, album) }.getOrNull().ok()
        }
        val spotify = async(Dispatchers.IO) {
            when {
                AppSettings.disableSpotifyCanvas.value -> null
                playing?.source == CanvasSource.SPOTIFY -> playing
                else -> runCatching { SpotifyCanvas.search(title, artist, album) }.getOrNull().ok()
            }
        }
        buildMap {
            if (playing?.source == CanvasSource.OTHER) put(CanvasSource.OTHER, playing)
            apple.await()?.let { put(CanvasSource.APPLE, it) }
            spotify.await()?.let { put(CanvasSource.SPOTIFY, it) }
        }
    }

    /**
     * A canvas already worked out for [song], without going near the network.
     *
     * Lets a caller paint what it knows before it starts waiting on anything —
     * reopening the player on a track resolved a minute ago should not go
     * through the settling delay again to arrive back at the same clip.
     */
    fun cached(song: Song): CanvasArtwork? {
        val key = cacheKey(
            base = "song|${song.videoId}",
            spotifyFirst = AppSettings.effectivePrioritizeSpotifyCanvas.value,
            spotifyDisabled = AppSettings.disableSpotifyCanvas.value,
        )
        return synchronized(cache) { cache[key]?.artwork }
            ?.takeUnless { AppSettings.disableSpotifyCanvas.value && it.source == CanvasSource.SPOTIFY }
    }

    /**
     * The canvas for a release, for the album page's header artwork.
     *
     * A separate lookup rather than the first track's: the services hang
     * motion artwork off the album, so asking for it directly is both fewer
     * requests and a better match than picking a song and hoping it sits on
     * the right edition.
     */
    /** #240: janela de qualidade do 3:4 do álbum, medida na tela real. */
    data class AlbumPortraitQuality(val heightRange: IntRange, val maxWidthPx: Int)

    fun albumPortraitQuality(displayWidthPx: Int): AlbumPortraitQuality {
        val screenHeight = (displayWidthPx * 4 / 3).coerceAtLeast(1)
        val ceiling = maxOf(screenHeight, 1440).coerceAtMost(2732)
        val floor = maxOf(960, screenHeight * 9 / 10).coerceAtMost(ceiling)
        return AlbumPortraitQuality(floor..ceiling, ceiling * 3 / 4)
    }

    suspend fun canvasForAlbum(
        album: String,
        artist: String,
        requirePortrait: Boolean = false,
        /**
         * #210: altura (px) aceita do vídeo 3:4 no master do Apple. Só vale
         * com requirePortrait: 1080p no mínimo, até o que a tela do aparelho
         * pede (largura do display × 4/3) — nada de 720p, nada de 4K.
         */
        portraitHeightRange: IntRange = 1080..Int.MAX_VALUE,
    ): CanvasArtwork? {
        val name = album.cleaned()
        val credit = artist.cleaned()
        if (name.isBlank() || credit.isBlank()) return null

        val spotifyFirst = AppSettings.effectivePrioritizeSpotifyCanvas.value
        val spotifyDisabled = AppSettings.disableSpotifyCanvas.value
        val portraitKey = if (requirePortrait) {
            "${portraitHeightRange.first}..${portraitHeightRange.last}"
        } else {
            ""
        }
        return resolve(
            cacheKey(
                "album|$name|$credit|portrait=$requirePortrait|ph=$portraitKey",
                spotifyFirst,
                spotifyDisabled,
            ),
            withAlbum = true,
        ) {
            val found = if (spotifyFirst) {
                firstHit(
                    { if (AppSettings.disableSpotifyCanvas.value) null else SpotifyCanvas.searchAlbum(name, credit) },
                    { AppleMusicCanvas.searchAlbum(name, credit) },
                    { TidalCanvas.searchAlbum(name, credit) },
                    { CommunityCanvas.searchAlbum(name, credit) },
                ) { it.matches(name, credit, name) && (!requirePortrait || !it.portraitUrl.isNullOrBlank()) }
            } else {
                firstHit(
                    { AppleMusicCanvas.searchAlbum(name, credit) },
                    { TidalCanvas.searchAlbum(name, credit) },
                    { CommunityCanvas.searchAlbum(name, credit) },
                    { if (AppSettings.disableSpotifyCanvas.value) null else SpotifyCanvas.searchAlbum(name, credit) },
                ) { it.matches(name, credit, name) && (!requirePortrait || !it.portraitUrl.isNullOrBlank()) }
            }
            // #240: o master 3:4 precisa ter uma faixa na janela de qualidade.
            // Só recusa quando o manifesto foi lido e não tem; se o GET falhou
            // (rede), não grava "não tem": o filtro do player ainda decide.
            val masterOk = if (requirePortrait && found != null) {
                portraitMasterHasTrack(found.portraitUrl.orEmpty(), portraitHeightRange)
            } else {
                true
            }
            if (requirePortrait && found != null && masterOk == false) null else found
        }
    }

    fun cachedAlbum(
        album: String,
        artist: String,
        requirePortrait: Boolean = false,
        portraitHeightRange: IntRange = 1080..Int.MAX_VALUE,
    ): CanvasArtwork? {
        val name = album.cleaned()
        val credit = artist.cleaned()
        if (name.isBlank() || credit.isBlank()) return null
        val spotifyFirst = AppSettings.effectivePrioritizeSpotifyCanvas.value
        val spotifyDisabled = AppSettings.disableSpotifyCanvas.value
        val portraitKey = if (requirePortrait) {
            "${portraitHeightRange.first}..${portraitHeightRange.last}"
        } else {
            ""
        }
        val key = cacheKey(
            "album|$name|$credit|portrait=$requirePortrait|ph=$portraitKey",
            spotifyFirst,
            spotifyDisabled,
        )
        return synchronized(cache) { cache[key]?.artwork }
            ?.takeUnless {
                AppSettings.disableSpotifyCanvas.value && it.source == CanvasSource.SPOTIFY
            }
    }

    /**
     * #210: o master HLS do 3:4 tem uma faixa retrato 3:4 na faixa de altura
     * pedida? O Apple anuncia RESOLUTION=largura x altura em #EXT-X-STREAM-INF.
     * Fora da faixa (720p, 486x648, 4K) não conta; falha de rede é "não tem"
     * e a estática quadrada fica de pé. Roda dentro do Dispatchers.IO do
     * resolve(), então o GET bloqueante não trava a principal.
     */
    private fun portraitMasterHasTrack(url: String, heightRange: IntRange): Boolean? {
        if (url.isBlank() || heightRange.first > heightRange.last) return false
        val body = canvasGet(url, mapOf("User-Agent" to CANVAS_UA)) ?: return null
        val resolution = Regex("""RESOLUTION=(\d+)x(\d+)""")
        return body.lineSequence().any { line ->
            resolution.findAll(line).any { match ->
                val width = match.groupValues[1].toIntOrNull() ?: return@any false
                val height = match.groupValues[2].toIntOrNull() ?: return@any false
                height > 0 &&
                    kotlin.math.abs(width.toFloat() / height - 0.75f) <= 0.01f &&
                    height in heightRange
            }
        }
    }

    /** Provider settings are part of the question, not just the search order. */
    private fun cacheKey(base: String, spotifyFirst: Boolean, spotifyDisabled: Boolean): String =
        "$base|spotifyFirst=$spotifyFirst|spotifyDisabled=$spotifyDisabled"

    private suspend fun resolve(
        key: String,
        withAlbum: Boolean,
        lookUp: suspend () -> CanvasArtwork?,
    ): CanvasArtwork? = lock.withLock {
        synchronized(cache) {
            cache[key]?.let {
                if (it.reusable(withAlbum) &&
                    !(AppSettings.disableSpotifyCanvas.value && it.artwork?.source == CanvasSource.SPOTIFY)
                ) return@withLock it.artwork
            }
        }
        val found = try {
            withContext(Dispatchers.IO) { lookUp() }
        } catch (failed: LookupFailed) {
            // Miss por falha de rede não é resposta: não cacheia, para a
            // próxima abertura tentar de novo quando a rede voltar.
            return@withLock null
        }
        if (AppSettings.disableSpotifyCanvas.value && found?.source == CanvasSource.SPOTIFY) return@withLock null
        if (found == null && AppSettings.meteredConnection.value == null) {
            // Sem rede ativa, "não achei" não prova ausência.
            return@withLock null
        }
        synchronized(cache) { cache[key] = Entry(found, withAlbum) }
        found
    }

    /**
     * Whether this answer can stand in for a lookup that now knows [withAlbum].
     *
     * A hit is a hit — the album could only have confirmed it. A miss stands
     * too, unless it was reached blind and there is now an album name to try,
     * which is the one case worth spending a second round of requests on.
     */
    private fun Entry.reusable(withAlbum: Boolean): Boolean =
        artwork != null || this.withAlbum || !withAlbum

    /**
     * The first source that answers with something that survives [accept].
     *
     * Sources are passed unevaluated so each is only reached — and only paid
     * for — if the ones before it came up empty. One that throws is treated as
     * one that found nothing: none of these hosts are ours, and a missing
     * canvas is not worth surfacing as an error.
     */
    /** Uma fonte falhou (rede/servidor) e nenhuma respondeu com clip. */
    private class LookupFailed : Exception()

    private suspend fun firstHit(
        vararg sources: suspend () -> CanvasArtwork?,
        accept: (CanvasArtwork) -> Boolean,
    ): CanvasArtwork? {
        var anyFailed = false
        for (source in sources) {
            val found = runCatching { source() }
                .onFailure {
                    anyFailed = true
                    Log.d(TAG, "source failed: ${it.message}")
                }
                .getOrNull()
                ?: continue
            if (!accept(found)) {
                Log.d(TAG, "rejected '${found.title}' by '${found.artist}'")
                continue
            }
            return found
        }
        if (anyFailed) throw LookupFailed()
        return null
    }

    /**
     * YouTube Music titles carry packaging the catalogue services never see —
     * "| Official Video", bracketed tags, "(Lyrical)". Searching with it finds
     * nothing and matching against it rejects everything, so it comes off
     * before either. Same treatment as the lyrics lookup gives it.
     */
    private fun String.cleaned(): String = replace(NOISE, " ")
        .substringBefore(" | ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .ifBlank { this }

    private val NOISE = Regex(
        """\((?:from|official|lyrical|video|audio)[^)]*\)|\[[^]]*]|""" +
            """\b(?:official (?:video|audio|music video)|lyrical|full song|4k video)\b""",
        RegexOption.IGNORE_CASE,
    )

    // A CÓPIA GUARDADA DA ANIMADA -------------------------------------------
    //
    // A URL guardada no registro do download não é a capa animada: sem rede
    // ela só toca se os segmentos tiverem sobrevivido no cache do player
    // (cacheDir, apagável pelo sistema e pelo usuário). A cópia de verdade
    // mora em filesDir/animated-covers/<sha256 da URL>/: o MP4 inteiro, ou
    // a playlist HLS da variante escolhida reescrita para os segmentos
    // baixados ao lado dela. Só entra no lugar depois de baixar tudo para
    // uma pasta temporária irmã — cópia pela metade nunca é lida como
    // pronta (o marcador "complete" é a última peça, e a leitura confere
    // cada arquivo que a playlist cita).

    private const val ANIMATED_DIR = "animated-covers"
    private const val ANIMATED_MARKER = "complete"

    /** Teto da cópia: clipe de capa é segundos de vídeo, não um filme. */
    private const val ANIMATED_MAX_BYTES = 96L * 1024 * 1024

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persisting = ConcurrentHashMap.newKeySet<String>()

    private fun animatedRoot(context: Context): File =
        File(context.applicationContext.filesDir, ANIMATED_DIR)

    private fun animatedDir(context: Context, remoteUrl: String): File =
        File(animatedRoot(context), sha256Hex(remoteUrl))

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    /**
     * A cópia local de [remoteUrl], como `file://`, ou null quando ela não
     * existe ou não está inteira. Leitura barata (stat + a playlist, que é
     * curta): pode ser chamada na composição, como o `lastModified` da
     * capa manual já é.
     */
    fun localAnimatedCover(context: Context, remoteUrl: String?): String? {
        val url = remoteUrl?.trim().orEmpty()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        return runCatching {
            val dir = animatedDir(context, url)
            val marker = File(dir, ANIMATED_MARKER)
            if (!marker.isFile) return@runCatching null
            val mainName = marker.readText().trim()
            if (mainName.isBlank() || '/' in mainName || '\\' in mainName) {
                return@runCatching null
            }
            val main = File(dir, mainName)
            if (!main.isFile || main.length() == 0L) return@runCatching null
            if (mainName.endsWith(".m3u8")) {
                // Playlist sem um segmento citado é cópia quebrada: não
                // promete animada para o player morrer no meio dela.
                val cited = main.readLines().flatMap { line ->
                    val trimmed = line.trim()
                    when {
                        trimmed.isEmpty() -> emptyList()
                        trimmed.startsWith("#") ->
                            Regex("""URI="([^"]+)"""").findAll(trimmed)
                                .map { it.groupValues[1] }.toList()
                        else -> listOf(trimmed)
                    }
                }
                if (cited.isEmpty() || cited.any { name ->
                        '/' in name || '\\' in name ||
                            !File(dir, name).isFile || File(dir, name).length() == 0L
                    }
                ) {
                    return@runCatching null
                }
            }
            "file://${main.absolutePath}"
        }.getOrNull()
    }

    /**
     * A cópia local da animada deste álbum, achada pelo ponteiro que
     * [persistAnimatedCover] deixa com álbum/artista — é o que deixa o
     * editor abrir com a animada (e o botão Animada) sem rede e sem
     * registro de download, depois de reiniciar o app.
     */
    fun localAnimatedCoverForAlbum(
        context: Context,
        album: String,
        artist: String,
    ): String? {
        val pointer = File(
            animatedRoot(context),
            sha256Hex(albumPointerKey(album, artist)) + ".album",
        )
        val url = runCatching { pointer.readText().trim() }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: return null
        return localAnimatedCover(context, url)
    }

    private fun albumPointerKey(album: String, artist: String): String =
        album.cleaned().lowercase(Locale.ROOT) + "|" +
            artist.cleaned().lowercase(Locale.ROOT)

    /**
     * Baixa [remoteUrl] de verdade para filesDir e devolve o `file://` da
     * cópia, ou null quando não deu (rede, formato, teto de tamanho).
     * Cópia que já existe responde na hora, sem rede. Com [album]/[artist]
     * o ponteiro do álbum é gravado junto, para [localAnimatedCoverForAlbum].
     *
     * [portraitHeightRange] é a janela do 3:4 da página: no master HLS a
     * variante baixada é a retrato dentro dela, a mesma que a página
     * tocaria — baixar outra variante era guardar um clipe que o quadro
     * recusa.
     */
    suspend fun persistAnimatedCover(
        context: Context,
        remoteUrl: String,
        portraitHeightRange: IntRange? = null,
        album: String? = null,
        artist: String? = null,
    ): String? {
        val url = remoteUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        localAnimatedCover(context, url)?.let { existing ->
            rememberAlbumPointer(context, url, album, artist)
            return existing
        }
        return withContext(Dispatchers.IO) {
            val root = animatedRoot(context)
            val target = animatedDir(context, url)
            val temporary = File(
                root,
                ".tmp-${target.name}-${System.nanoTime()}",
            )
            try {
                root.mkdirs()
                temporary.mkdirs()
                val mainName = if (url.substringBefore('?')
                        .endsWith(".m3u8", ignoreCase = true)
                ) {
                    downloadHls(url, portraitHeightRange, temporary)
                } else {
                    downloadFile(url, temporary, "video")
                } ?: return@withContext null
                File(temporary, ANIMATED_MARKER).writeText(mainName)
                // A troca é a última coisa: até aqui a cópia antiga (ou a
                // ausência dela) continua sendo a verdade no disco.
                if (target.exists()) target.deleteRecursively()
                if (!temporary.renameTo(target)) {
                    temporary.copyRecursively(target, overwrite = true)
                    temporary.deleteRecursively()
                }
                rememberAlbumPointer(context, url, album, artist)
                localAnimatedCover(context, url)
            } catch (cancelled: CancellationException) {
                temporary.deleteRecursively()
                throw cancelled
            } catch (e: Exception) {
                Log.d(TAG, "could not persist animated cover: ${e.message}")
                temporary.deleteRecursively()
                null
            }
        }
    }

    /**
     * [persistAnimatedCover] em segundo plano, sem segurar quem chamou e
     * sem duplicar o mesmo download: fechar o editor no meio não cancela
     * a cópia, que é do álbum, não da tela.
     */
    fun enqueuePersistAnimatedCover(
        context: Context,
        remoteUrl: String?,
        portraitHeightRange: IntRange? = null,
        album: String? = null,
        artist: String? = null,
    ) {
        val url = remoteUrl?.trim().orEmpty()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        // Download oportunista respeita a preferência de canvas em rede
        // medida; o download explícito do álbum chama a versão suspend.
        if (AppSettings.meteredConnection.value == true &&
            !AppSettings.canvasOverCellular.value
        ) {
            return
        }
        if (localAnimatedCover(context, url) != null) {
            rememberAlbumPointer(context, url, album, artist)
            return
        }
        if (!persisting.add(url)) return
        val appContext = context.applicationContext
        persistScope.launch {
            try {
                persistAnimatedCover(
                    appContext,
                    url,
                    portraitHeightRange,
                    album,
                    artist,
                )
            } finally {
                persisting.remove(url)
            }
        }
    }

    /**
     * Esquece a cópia de [remoteUrl] (ela não tocou): sem isto, uma cópia
     * quebrada era tentada de novo a cada abertura. A remoção roda fora
     * da main; quem chamou já caiu para a remota/estática nesta sessão.
     */
    fun forgetLocalAnimatedCover(context: Context, remoteUrl: String?) {
        val url = remoteUrl?.trim().orEmpty()
        if (url.isBlank()) return
        val appContext = context.applicationContext
        persistScope.launch {
            runCatching {
                animatedDir(appContext, url).deleteRecursively()
                animatedRoot(appContext).listFiles()
                    ?.filter { it.name.endsWith(".album") }
                    ?.forEach { pointer ->
                        if (runCatching { pointer.readText().trim() }
                                .getOrNull() == url
                        ) {
                            pointer.delete()
                        }
                    }
            }
        }
    }

    private fun rememberAlbumPointer(
        context: Context,
        remoteUrl: String,
        album: String?,
        artist: String?,
    ) {
        if (album.isNullOrBlank() || artist.isNullOrBlank()) return
        runCatching {
            val root = animatedRoot(context)
            root.mkdirs()
            val pointer = File(
                root,
                sha256Hex(albumPointerKey(album, artist)) + ".album",
            )
            if (runCatching { pointer.readText().trim() }.getOrNull() != remoteUrl) {
                val temporary = File(root, pointer.name + ".tmp-${System.nanoTime()}")
                temporary.writeText(remoteUrl)
                if (!temporary.renameTo(pointer)) {
                    pointer.writeText(remoteUrl)
                    temporary.delete()
                }
            }
        }
    }

    /** Baixa um arquivo só (MP4 das fontes que não são Apple). Nome local ou null. */
    private suspend fun downloadFile(
        url: String,
        directory: File,
        baseName: String,
    ): String? {
        val extension = url.substringBefore('?').substringAfterLast('.', "")
            .lowercase(Locale.ROOT)
            .takeIf { it.length in 2..5 && it.all { c -> c.isLetterOrDigit() } }
            ?: "mp4"
        val name = "$baseName.$extension"
        return name.takeIf { downloadTo(url, File(directory, name)) }
    }

    /**
     * A playlist da variante certa, com init/segmentos/chave baixados e os
     * URIs reescritos para os nomes locais. Devolve "playlist.m3u8" ou
     * null. Segmento com #EXT-X-BYTERANGE baixa o recurso inteiro e mantém
     * a tag: o recorte continua valendo sobre o arquivo local.
     */
    private suspend fun downloadHls(
        masterUrl: String,
        portraitHeightRange: IntRange?,
        directory: File,
        depth: Int = 0,
    ): String? {
        if (depth > 2) return null
        val body = canvasGet(masterUrl, mapOf("User-Agent" to CANVAS_UA))
            ?: return null
        val lines = body.lineSequence().map { it.trim() }.toList()
        if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
            val variant = chooseVariant(lines, portraitHeightRange) ?: return null
            return downloadHls(
                resolveUrl(masterUrl, variant),
                portraitHeightRange,
                directory,
                depth + 1,
            )
        }
        // Cada recurso citado uma vez só, na ordem em que aparece.
        val resources = LinkedHashMap<String, String>()
        var segmentIndex = 0
        fun localNameFor(resolved: String, kind: String): String =
            resources.getOrPut(resolved) {
                val extension = resolved.substringBefore('?')
                    .substringAfterLast('.', "")
                    .lowercase(Locale.ROOT)
                    .takeIf {
                        it.length in 2..5 && it.all { c -> c.isLetterOrDigit() }
                    }
                when (kind) {
                    "init" -> "init.${extension ?: "mp4"}"
                    "key" -> "key.${extension ?: "bin"}"
                    else -> "seg-%04d.%s".format(
                        segmentIndex++,
                        extension ?: "ts",
                    )
                }
            }
        val rewritten = ArrayList<String>(lines.size + 1)
        for (line in lines) {
            when {
                line.isEmpty() -> Unit
                line.startsWith("#EXT-X-MAP:") || line.startsWith("#EXT-X-KEY:") -> {
                    val kind = if (line.startsWith("#EXT-X-MAP:")) "init" else "key"
                    val uri = Regex("""URI="([^"]+)"""").find(line)
                        ?.groupValues?.get(1)
                    if (uri == null || uri.startsWith("data:")) {
                        rewritten += line
                    } else {
                        val local = localNameFor(resolveUrl(masterUrl, uri), kind)
                        rewritten += line.replace(
                            Regex("""URI="[^"]+""""),
                            "URI=\"$local\"",
                        )
                    }
                }
                line.startsWith("#") -> rewritten += line
                else -> rewritten += localNameFor(
                    resolveUrl(masterUrl, line),
                    "segment",
                )
            }
        }
        if (resources.isEmpty()) return null
        var total = 0L
        for ((resolved, local) in resources) {
            currentCoroutineContext().ensureActive()
            val file = File(directory, local)
            if (!downloadTo(resolved, file)) return null
            total += file.length()
            if (total > ANIMATED_MAX_BYTES) return null
        }
        if (rewritten.none { it.startsWith("#EXT-X-ENDLIST") }) {
            rewritten += "#EXT-X-ENDLIST"
        }
        File(directory, "playlist.m3u8")
            .writeText(rewritten.joinToString("\n") + "\n")
        return "playlist.m3u8"
    }

    /**
     * A variante do master na mesma régua da página: retrato 3:4 dentro da
     * janela de altura quando ela é conhecida; sem janela, a maior retrato
     * que não passa da classe 1440; sem retrato nenhum, a maior variante
     * abaixo do mesmo teto. Banda desempata.
     */
    private fun chooseVariant(
        lines: List<String>,
        portraitHeightRange: IntRange?,
    ): String? {
        data class Variant(
            val uri: String,
            val width: Int,
            val height: Int,
            val bandwidth: Long,
        )
        val variants = ArrayList<Variant>()
        var pending: Triple<Int, Int, Long>? = null
        for (line in lines) {
            when {
                line.startsWith("#EXT-X-STREAM-INF") -> {
                    val resolution = Regex("""RESOLUTION=(\d+)x(\d+)""")
                        .find(line)
                    val bandwidth = Regex("""(?:AVERAGE-)?BANDWIDTH=(\d+)""")
                        .find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                    pending = Triple(
                        resolution?.groupValues?.get(1)?.toIntOrNull() ?: 0,
                        resolution?.groupValues?.get(2)?.toIntOrNull() ?: 0,
                        bandwidth,
                    )
                }
                line.isNotEmpty() && !line.startsWith("#") -> {
                    pending?.let { (width, height, bandwidth) ->
                        variants += Variant(line, width, height, bandwidth)
                    }
                    pending = null
                }
            }
        }
        if (variants.isEmpty()) return null
        val portrait = variants.filter { variant ->
            variant.height > 0 &&
                kotlin.math.abs(
                    variant.width.toFloat() / variant.height - 0.75f,
                ) <= 0.01f
        }
        val ceiling = portraitHeightRange?.last ?: 1440
        val floor = portraitHeightRange?.first ?: 0
        val pool = portrait.ifEmpty { variants }
        val inWindow = pool.filter { it.height in floor..ceiling }
        val chosen = (inWindow.ifEmpty {
            pool.filter { it.height in 1..ceiling }
        }.ifEmpty { pool })
            .maxWithOrNull(
                compareBy<Variant> { it.height }
                    .thenBy { it.width }
                    .thenBy { it.bandwidth },
            )
        return chosen?.uri
    }

    private fun resolveUrl(base: String, relative: String): String =
        runCatching { URL(URL(base), relative).toString() }
            .getOrDefault(relative)

    /** GET em fluxo para [target], com o teto da cópia. False sem arquivo. */
    private fun downloadTo(url: String, target: File): Boolean {
        val request = Request.Builder().url(url)
            .header("User-Agent", CANVAS_UA)
            .build()
        return try {
            Http.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                if (body.contentLength() > ANIMATED_MAX_BYTES) return false
                var copied = 0L
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            copied += read
                            if (copied > ANIMATED_MAX_BYTES) return false
                            output.write(buffer, 0, read)
                        }
                    }
                }
                copied > 0L
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            Log.d(TAG, "animated cover download failed: ${e.message}")
            false
        }
    }
}
