package com.music.bitchord.data.metadata

import com.music.bitchord.data.Http
import com.music.bitchord.data.MusicBrainzCredits
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Os discos de um álbum vindos de terceiros, a fonte automática das seções
 * "Disco 1 / Disco 2": o iTunes primeiro, o MusicBrainz de reserva — como
 * gênero e ℗ já usam os dois.
 *
 * O YouTube Music não carrega número de disco: sem isto, um relançamento de
 * dois discos vira uma tracklist corrida até alguém marcar faixa a faixa nas
 * tags. A primeira fonte é o iTunes Search API — o mesmo endpoint, as mesmas
 * lojas (US, depois BR) e o mesmo casamento artista+título da reserva dos
 * créditos, numa busca de faixas que já traz `discNumber`/`trackNumber`.
 * Quando o iTunes diz "um disco só" ou não conhece a coleção, quem responde
 * é a estrutura de mídias (medium 1/2...) das releases do MusicBrainz: a
 * Anthology da Taylor é um disco só no iTunes e no digital do MusicBrainz,
 * mas a edição em CD separa 16 + 19, que é a separação que o Apple Music
 * mostra. A reserva nunca atrasa o caminho rápido: só entra depois da
 * resposta do iTunes, em segundo plano, pela mesma fila de uma consulta por
 * segundo dos créditos.
 *
 * Velocidade: a busca dispara no toque no card, junto com os outros
 * metadados, numa requisição só (`entity=song` já traz disco e número de
 * cada faixa); álbum conhecido lê o cache antes do primeiro quadro e nasce
 * agrupado. Só a primeira abertura de um álbum nunca visto depende da rede,
 * e mesmo ela desenha a página sem esperar — as seções entram quando a
 * resposta pousa, sem reordenar nada (disco casado sobe na ordem da lista).
 *
 * Casamento é conservador de propósito: seção inventada é pior que seção
 * nenhuma. Só agrupa quando a coleção tem dois discos de verdade, pelo menos
 * 70% das faixas do catálogo casam por título (com a duração desempatando) e
 * os discos casados sobem em ordem na tracklist. Match fraco, ambíguo ou
 * rede fora: a página fica como era, sem erro visível.
 *
 * Precedência na leitura (quem desenha decide, aqui só mora a fonte): o
 * disco editado nas tags vence este, que vence a tag do arquivo local.
 *
 * O resultado — inclusive o "não tem disco" — fica em cache em disco por
 * álbum, para reabrir não rebuscar. O "não" expira em uma semana (o catálogo
 * muda); o "sim" vale enquanto a tracklist for a mesma.
 */
object AlbumDiscs {

    /** O lugar de uma faixa na edição da fonte: disco e número dentro dele. */
    data class Place(val disc: Int, val track: Int?)

    /** Muda quando um álbum ganha (ou perde) discos: a página relê e reagrupa. */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private class Entry(
        /** As faixas do catálogo quando a resposta chegou, para saber se mudou. */
        val songIds: List<String>,
        /** videoId -> lugar. Vazio é o "não tem disco" já respondido. */
        val places: Map<String, Place>,
        val fetchedAt: Long,
    )

    private val lock = Any()
    private val entries = HashMap<String, Entry>()
    /** Lugares por álbum e faixa: a mesma gravação mora em edições diferentes. */
    private val byVideoId = HashMap<Pair<String, String>, Place>()
    /** A busca em andamento por álbum: o toque no card e a página dividem a mesma. */
    private val inFlight = HashMap<String, CompletableDeferred<FetchOutcome?>>()
    /** Faixas já buscadas esperando a tracklist chegar para casar. */
    private val prefetched = HashMap<String, FetchOutcome>()
    /** Álbuns com a resolução (iTunes + reserva) em andamento: uma por álbum. */
    private val resolving = HashMap<String, List<String>>()
    /** O pedido mais novo que chegou durante a resolução, para rodar depois. */
    private val pendingResolutions = HashMap<String, () -> Unit>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var cacheFile: File? = null
    private var loaded = false

    private const val NEGATIVE_TTL_MS = 7L * 24 * 60 * 60 * 1000
    /** 2 = iTunes + MusicBrainz; o negativo da 1 não consultou a reserva. */
    private const val CACHE_VERSION = 2
    private const val SEARCH_LIMIT = 200
    private const val TIMEOUT_MS = 6_000L
    private const val CONNECT_TIMEOUT_MS = 3_000L
    private val COUNTRIES = listOf("US", "BR")
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0 Safari/537.36"

    private val client by lazy {
        Http.transportClient.newBuilder()
            .callTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .build()
    }

    /**
     * O cache em disco mora no cacheDir, como o do MusicBrainz — mas a
     * leitura é síncrona, antes da primeira composição: álbum já conhecido
     * nasce agrupado no primeiro quadro, sem piscar tracklist corrida e
     * depois seções. O arquivo é pequeno (um mapa por álbum respondido).
     */
    fun installCacheDir(directoryOf: () -> File) {
        synchronized(lock) {
            if (cacheFile != null) return
            cacheFile = File(directoryOf(), "album-discs.json")
        }
        loadDisk()
    }

    /**
     * O disco que a fonte diz para esta faixa NESTE álbum, ou null sem
     * resposta/casamento. O álbum faz parte da chave: a mesma gravação na
     * edição deluxe de dois discos e na padrão de um não pode vazar de uma
     * página para a outra.
     */
    fun discFor(videoId: String?, albumId: String?): Int? =
        if (videoId == null || albumId == null) {
            null
        } else {
            synchronized(lock) { byVideoId[albumId to videoId]?.disc }
        }

    /** O número dentro do disco que a fonte diz, idem. */
    fun trackFor(videoId: String?, albumId: String?): Int? =
        if (videoId == null || albumId == null) {
            null
        } else {
            synchronized(lock) { byVideoId[albumId to videoId]?.track }
        }

    /** Os lugares já respondidos deste álbum (vazio = um disco só ou sem resposta). */
    fun placesFor(albumId: String): Map<String, Place> = synchronized(lock) {
        entries[albumId]?.places.orEmpty()
    }

    /** A fonte já respondeu para este álbum (inclusive "um disco só")? */
    fun answered(albumId: String): Boolean = synchronized(lock) { albumId in entries }

    /**
     * Devolve os discos guardados junto do download, sem exigir tracklist
     * idêntica: cada faixa nomeada ganha o disco dela e a página offline
     * agrupa mesmo com o cache em disco limpo. Não cria resposta de cache —
     * com rede, o [ensure] continua podendo confirmar/atualizar.
     */
    fun restore(albumId: String, discs: Map<String, Int>) {
        if (discs.isEmpty()) return
        var changed = false
        synchronized(lock) {
            discs.forEach { (videoId, disc) ->
                if (disc in 1..99) {
                    val key = albumId to videoId
                    val current = byVideoId[key]
                    if (current == null) {
                        byVideoId[key] = Place(disc, null)
                        changed = true
                    }
                }
            }
        }
        if (changed) _version.value += 1
    }

    /**
     * Dispara a busca já no toque no card, junto com gênero/selo/foto —
     * antes de a página e a tracklist chegarem. As faixas do iTunes ficam
     * esperando em memória; quando a página chama [ensure], o casamento é
     * local e instantâneo. Sem tracklist ainda não dá para casar nem para
     * guardar resposta: quem guarda é o [ensure].
     */
    fun prefetch(albumId: String?, albumTitle: String, artist: String) {
        val id = albumId?.takeIf { it.isNotBlank() } ?: return
        val title = albumTitle.trim()
        val lead = artist.trim()
        if (title.isEmpty() || lead.isEmpty()) return
        synchronized(lock) {
            // Já respondido (sim ou não): reabrir não rebusca. Quem decide
            // se a resposta venceu é o ensure, com a tracklist na mão.
            if (id in entries) return
            if (id in prefetched || id in inFlight) return
        }
        startFetch(id, title, lead)
    }

    /**
     * Garante a resposta para este álbum: do cache quando ela ainda vale,
     * da busca do toque no card quando ela já pousou, senão uma busca em
     * segundo plano — a página desenha sem esperar rede nenhuma e as
     * seções entram quando a resposta chega. Chamar a cada abertura é
     * barato: álbum respondido e tracklist igual não rebusca, e aberturas
     * ao mesmo tempo dividem a mesma busca.
     */
    fun ensure(albumId: String?, albumTitle: String, artist: String, songs: List<Song>) {
        val id = albumId?.takeIf { it.isNotBlank() } ?: return
        val title = albumTitle.trim()
        val lead = artist.trim()
        if (title.isEmpty() || lead.isEmpty()) return
        // Só faixa de catálogo casa: arquivo do aparelho tem a tag e a
        // edição dele, e um título igual não faz dele a faixa do iTunes.
        val catalogue = songs.filter { !LocalTrackRows.isDeviceFile(it) }
        if (catalogue.size < 2) return
        val ids = catalogue.map { it.videoId }
        val ready: FetchOutcome?
        val pending: CompletableDeferred<FetchOutcome?>?
        synchronized(lock) {
            val entry = entries[id]
            if (entry != null && entry.songIds == ids &&
                (entry.places.isNotEmpty() ||
                    System.currentTimeMillis() - entry.fetchedAt < NEGATIVE_TTL_MS)
            ) {
                return
            }
            // A página pode chamar de novo enquanto a primeira resolução
            // ainda espera rede: o mesmo pedido divide a mesma, sem repetir
            // consulta nenhuma — principalmente as do MusicBrainz, que têm
            // fila. Pedido diferente (tracklist maior, identidade melhor)
            // fica guardado e roda quando a primeira terminar.
            if (id in resolving) {
                if (resolving[id] != ids) {
                    pendingResolutions[id] = { ensure(albumId, albumTitle, artist, songs) }
                }
                return
            }
            resolving[id] = ids
            ready = prefetched[id]
            pending = inFlight[id]
        }
        // Termina a resolução e dispara o pedido mais novo, se houve um.
        fun finish() {
            val next = synchronized(lock) {
                resolving.remove(id)
                pendingResolutions.remove(id)
            }
            next?.invoke()
        }
        scope.launch {
            var outcome = ready ?: pending?.await()
            // A busca do card usou o título do card; se ela não casou e a
            // página conhece a identidade de catálogo, uma segunda chance
            // com ela — senão o "não" do card calaria o álbum por uma semana.
            if (outcome != null && outcome.rows.isEmpty() &&
                (outcome.title != title || outcome.artist != lead)
            ) {
                outcome = null
            }
            if (outcome == null) {
                outcome = startFetch(id, title, lead).await()
            }
            // Null no iTunes é rede/servidor, não resposta: a reserva ainda
            // pode agrupar, mas o "não" final só vira cache se as duas
            // fontes responderam.
            val found = outcome
            var places = if (found != null) matchPlaces(catalogue, found.rows) else emptyMap()
            // A busca de faixas pode truncar álbum grande: coleção de dois
            // discos que não cobriu a página ganha o lookup completo, uma
            // segunda requisição só neste caso raro.
            if (places.isEmpty() && found?.collectionId != null &&
                (found.rows.size < catalogue.size ||
                    (found.trackCount != null && found.rows.size < found.trackCount))
            ) {
                val full = try {
                    lookupTracks(found.collectionId, found.country)
                } catch (e: Exception) {
                    null
                }
                if (full != null) places = matchPlaces(catalogue, full)
            }
            // iTunes não agrupou (um disco, não achou ou falhou): a reserva
            // é o MusicBrainz. Falha dele (rede, servidor ocupado) não vira
            // "não tem disco" em cache — nada fica guardado e a próxima
            // abertura tenta de novo.
            if (places.isEmpty()) {
                val rows = try {
                    fetchMusicBrainz(title, lead, catalogue.size)
                } catch (e: Exception) {
                    null
                }
                if (rows == null || (rows.isEmpty() && found == null)) {
                    finish()
                    return@launch
                }
                if (rows.isNotEmpty()) places = matchPlaces(catalogue, rows)
                if (places.isEmpty() && found == null) {
                    finish()
                    return@launch
                }
            }
            synchronized(lock) {
                entries[id]?.places?.keys?.forEach { byVideoId.remove(id to it) }
                entries[id] = Entry(ids, places, System.currentTimeMillis())
                for ((videoId, place) in places) byVideoId[id to videoId] = place
                prefetched.remove(id)
            }
            _version.value += 1
            saveDisk()
            finish()
        }
    }

    /** O que uma busca trouxe: as faixas da coleção, ou lista vazia de resposta. */
    private class FetchOutcome(
        val title: String,
        val artist: String,
        val collectionId: Long?,
        val country: String,
        val rows: List<SourceTrack>,
        /** O total de faixas que a coleção declara: diz se a busca truncou. */
        val trackCount: Int? = null,
    )

    /** Começa (ou devolve) a busca deste álbum; uma por álbum, sem fila. */
    private fun startFetch(
        id: String,
        title: String,
        artist: String,
    ): CompletableDeferred<FetchOutcome?> {
        synchronized(lock) {
            inFlight[id]?.let { return it }
            val deferred = CompletableDeferred<FetchOutcome?>()
            inFlight[id] = deferred
            scope.launch {
                val outcome = try {
                    fetch(title, artist)
                } catch (e: Exception) {
                    null
                }
                synchronized(lock) {
                    inFlight.remove(id)
                    if (outcome != null) prefetched[id] = outcome
                }
                deferred.complete(outcome)
            }
            return deferred
        }
    }

    // ---- a busca -----------------------------------------------------------

    /**
     * Uma requisição só: a busca por faixas (`entity=song`) já traz cada
     * faixa com coleção, `discNumber` e `trackNumber` — não precisa achar
     * o álbum e depois pedir as faixas dele. Loja US, BR só se a primeira
     * não conhece a coleção. Null é falha de rede/servidor.
     */
    private fun fetch(albumTitle: String, artist: String): FetchOutcome? {
        for (country in COUNTRIES) {
            val term = "${artist.trim()} ${albumTitle.trim()}".trim()
            val url = "https://itunes.apple.com/search?term=${URLEncoder.encode(term, "UTF-8")}" +
                "&entity=song&limit=$SEARCH_LIMIT&country=$country"
            val results = try {
                getJson(url)?.optJSONArray("results")
            } catch (e: Exception) {
                return null
            } ?: continue
            val candidates = ArrayList<CollectionCandidate>()
            for (i in 0 until results.length()) {
                val row = results.optJSONObject(i) ?: continue
                candidates += CollectionCandidate(
                    id = row.optLong("collectionId", 0L),
                    name = row.optString("collectionName"),
                    artist = row.optString("artistName"),
                    wrapper = row.optString("wrapperType"),
                    kind = row.optString("collectionType"),
                )
            }
            val collectionId = pickCollection(albumTitle, artist, candidates) ?: continue
            val rows = ArrayList<SourceTrack>()
            var trackCount: Int? = null
            for (i in 0 until results.length()) {
                val row = results.optJSONObject(i) ?: continue
                if (row.optLong("collectionId", 0L) != collectionId) continue
                trackOf(row)?.let { rows += it }
                if (trackCount == null) {
                    trackCount = row.optInt("trackCount", 0).takeIf { it > 0 }
                }
            }
            return FetchOutcome(albumTitle, artist, collectionId, country, rows, trackCount)
        }
        return FetchOutcome(albumTitle, artist, null, COUNTRIES[0], emptyList())
    }

    /** As faixas completas da coleção; só para quando a busca truncou. */
    private fun lookupTracks(collectionId: Long, country: String): List<SourceTrack> {
        val url = "https://itunes.apple.com/lookup?id=$collectionId&entity=song&limit=200&country=$country"
        val results = getJson(url)?.optJSONArray("results") ?: return emptyList()
        val tracks = ArrayList<SourceTrack>()
        for (i in 0 until results.length()) {
            val row = results.optJSONObject(i) ?: continue
            trackOf(row)?.let { tracks += it }
        }
        return tracks
    }

    /** Uma linha do iTunes como faixa, ou null se ela não é faixa com nome. */
    private fun trackOf(row: JSONObject): SourceTrack? {
        if (!row.optString("wrapperType").equals("track", ignoreCase = true)) return null
        val name = row.optString("trackName").trim()
        if (name.isEmpty()) return null
        return SourceTrack(
            title = name,
            disc = row.optInt("discNumber", 1).coerceAtLeast(1),
            track = row.optInt("trackNumber", 0).takeIf { it in 1..999 },
            durationMs = row.optLong("trackTimeMillis", 0L).takeIf { it > 0 },
        )
    }

    private fun getJson(url: String): JSONObject? {
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        val body = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("iTunes HTTP ${response.code}")
            response.body?.string() ?: throw java.io.IOException("iTunes: empty body")
        }
        return runCatching { JSONObject(body) }.getOrNull()
    }

    // ---- a reserva: MusicBrainz ---------------------------------------------
    //
    // Só entra quando o iTunes não agrupou. Duas consultas pela
    // fila dos créditos (uma por segundo, mesmo User-Agent): a busca da
    // release e o lookup dela com as gravações. O que interessa é a
    // estrutura de mídias: cada medium vira um disco, na ordem.

    private const val MB_SEARCH_LIMIT = 25

    /**
     * As faixas da release escolhida, ou lista vazia quando o MusicBrainz
     * respondeu e não há edição de vários discos que sirva. Null é falha
     * (rede/servidor ocupado): quem chama não guarda resposta nenhuma.
     */
    private suspend fun fetchMusicBrainz(
        albumTitle: String,
        artist: String,
        expectedTracks: Int,
    ): List<SourceTrack>? {
        suspend fun search(title: String): List<MbReleaseCandidate>? {
            val query = "release:\"${sanitizeMbQuery(title)}\"" +
                " AND artist:\"${sanitizeMbQuery(artist)}\""
            val json = musicBrainzJson(
                "/release",
                mapOf("query" to query, "fmt" to "json", "limit" to MB_SEARCH_LIMIT.toString()),
            ) ?: return null
            // Sem o array de releases a resposta veio malformada: é falha,
            // não "não achei" — quem chama não guarda negativo por isso.
            val releases = json.optJSONArray("releases") ?: return null
            val candidates = ArrayList<MbReleaseCandidate>()
            for (i in 0 until releases.length()) {
                val release = releases.optJSONObject(i) ?: continue
                mbCandidateOf(release)?.let { candidates += it }
            }
            return candidates
        }
        var candidates = search(albumTitle) ?: return null
        var releaseId = pickMusicBrainzRelease(albumTitle, artist, expectedTracks, candidates)
        if (releaseId == null) {
            // "Album (Deluxe Edition)" na página costuma ser só "Album" na
            // release, com a edição na desambiguação: segunda busca com o
            // título limpo, como os créditos já fazem.
            val cleaned = albumTitle.replace(BRACKET_TAG, " ").replace(DASH_SUFFIX, " ")
                .replace(Regex("\\s+"), " ").trim()
            if (cleaned.isNotEmpty() && cleaned != albumTitle) {
                candidates = search(cleaned) ?: return null
                releaseId = pickMusicBrainzRelease(cleaned, artist, expectedTracks, candidates)
            }
        }
        if (releaseId == null) return emptyList()
        val detail = musicBrainzJson(
            "/release/$releaseId",
            mapOf("inc" to "recordings+artist-credits", "fmt" to "json"),
            timeoutMs = MB_LOOKUP_TIMEOUT_MS,
        ) ?: return null
        // A release escolhida declarou mídias com faixas: lookup sem faixa
        // nenhuma é resposta malformada, não álbum sem discos.
        return musicBrainzRows(detail).ifEmpty { null }
    }

    /**
     * Uma consulta ao MusicBrainz pela fila dos créditos, com uma segunda
     * chance depois de uma pausa curta: servidor ocupado e interrupção por
     * pedido mais prioritário são passageiros, e desistir na primeira
     * deixaria o álbum sem discos até a próxima abertura.
     */
    private suspend fun musicBrainzJson(
        path: String,
        parameters: Map<String, String>,
        timeoutMs: Long = 8_000L,
    ): JSONObject? {
        repeat(2) { attempt ->
            val body = try {
                MusicBrainzCredits.musicBrainzGet(path, parameters, timeoutMs)
            } catch (e: Exception) {
                null
            }
            if (body != null) return runCatching { JSONObject(body) }.getOrNull()
            if (attempt == 0) delay(MB_RETRY_DELAY_MS)
        }
        return null
    }

    private const val MB_RETRY_DELAY_MS = 1_500L
    /** O lookup da release inteira é grande; o teto curto cortava álbum grande. */
    private const val MB_LOOKUP_TIMEOUT_MS = 20_000L

    /** Tira da frase da busca o que quebraria a sintaxe dela. */
    private fun sanitizeMbQuery(text: String): String =
        text.replace(Regex("[\\\\\"()\\[\\]{}:?]"), " ").replace(Regex("\\s+"), " ").trim()

    /** Uma release candidata da busca, já fora do JSON. */
    internal class MbReleaseCandidate(
        val id: String,
        val title: String,
        val artist: String,
        val official: Boolean,
        val primaryType: String,
        /** Tipos secundários da release-group ("Remix", "Live"...), minúsculos. */
        val secondaryTypes: List<String> = emptyList(),
        /** Formato de cada medium, na ordem ("CD", "Digital Media"...). */
        val mediaFormats: List<String>,
        /** Faixas de cada medium, na mesma ordem. */
        val mediaTrackCounts: List<Int>,
    )

    private fun mbCandidateOf(release: JSONObject): MbReleaseCandidate? {
        val id = release.optString("id").trim().takeIf { it.isNotEmpty() } ?: return null
        val media = release.optJSONArray("media") ?: return null
        val formats = ArrayList<String>()
        val counts = ArrayList<Int>()
        for (i in 0 until media.length()) {
            val medium = media.optJSONObject(i) ?: continue
            formats += medium.optString("format").trim()
            counts += medium.optInt("track-count", 0)
        }
        if (formats.isEmpty()) return null
        val credits = release.optJSONArray("artist-credit") ?: JSONArray()
        val artist = buildString {
            for (i in 0 until credits.length()) {
                val credit = credits.optJSONObject(i) ?: continue
                val name = credit.optString("name").ifBlank {
                    credit.optJSONObject("artist")?.optString("name").orEmpty()
                }
                append(name)
                append(credit.optString("joinphrase"))
            }
        }.trim()
        return MbReleaseCandidate(
            id = id,
            title = release.optString("title"),
            artist = artist,
            official = release.optString("status").equals("Official", ignoreCase = true),
            primaryType = release.optJSONObject("release-group")
                ?.optString("primary-type").orEmpty(),
            secondaryTypes = run {
                val types = release.optJSONObject("release-group")
                    ?.optJSONArray("secondary-types") ?: JSONArray()
                (0 until types.length()).map { types.optString(it).lowercase(Locale.ROOT) }
            },
            mediaFormats = formats,
            mediaTrackCounts = counts,
        )
    }

    /**
     * A release de vários discos que pode responder pela página, ou null.
     *
     * Conservador como o resto: oficial, álbum/EP, artista e título batendo
     * (exato primeiro, edição pelo título-base depois) e total de faixas
     * perto do da página — a edição em CD da Anthology tem 35 para uma
     * página de 31 (quatro acústicas de bônus), e é o casamento de faixas
     * depois que confirma a cobertura. Só CD e digital contam como disco:
     * vinil e fita dividem pelo lado físico, e aceitar a divisão deles
     * inventaria "Disco 1/2" em álbum que no digital é um disco só. Entre
     * candidatas, ganha o total mais perto do da página; empate, digital
     * antes de CD.
     */
    internal fun pickMusicBrainzRelease(
        albumTitle: String,
        artist: String,
        expectedTracks: Int,
        candidates: List<MbReleaseCandidate>,
    ): String? {
        val want = fold(albumTitle)
        val wantBase = baseTitle(albumTitle)
        val slack = maxOf(6, expectedTracks / 4)
        fun eligible(candidate: MbReleaseCandidate): Boolean {
            if (!candidate.official) return false
            val primary = candidate.primaryType.lowercase(Locale.ROOT)
            if (primary != "album" && primary != "ep") return false
            // Ao vivo/coletânea/demo com o mesmo título é outra edição:
            // a divisão dela inventaria seção na página de um disco só.
            // Remix e trilha ficam — o Fancy Some More? é Remix e separa
            // de verdade.
            if (candidate.secondaryTypes.any { it in MB_REJECTED_SECONDARY }) return false
            if (!artistMatches(artist, candidate.artist)) return false
            if (candidate.mediaFormats.size !in 2..8) return false
            if (candidate.mediaFormats.any { it !in MB_DISC_FORMATS }) return false
            if (candidate.mediaTrackCounts.any { it < 2 }) return false
            val total = candidate.mediaTrackCounts.sum()
            return total >= expectedTracks - slack && total <= expectedTracks + slack
        }
        fun rank(candidate: MbReleaseCandidate): Int =
            kotlin.math.abs(candidate.mediaTrackCounts.sum() - expectedTracks) * 2 +
                if (candidate.mediaFormats.all { it == "Digital Media" }) 0 else 1
        val pool = candidates.filter(::eligible)
        val exact = pool.filter { fold(it.title) == want }
        val edition = pool.filter {
            wantBase.isNotEmpty() && baseTitle(it.title) == wantBase
        }
        return (exact.ifEmpty { edition }).minByOrNull(::rank)?.id
    }

    private val MB_DISC_FORMATS = setOf("CD", "Digital Media")
    private val MB_REJECTED_SECONDARY = setOf(
        "live", "compilation", "demo", "mixtape/street", "dj-mix", "interview",
        "audiobook", "audio drama",
    )

    /** As faixas do lookup da release: cada medium é um disco, na ordem. */
    private fun musicBrainzRows(detail: JSONObject): List<SourceTrack> {
        val rows = ArrayList<SourceTrack>()
        val media = detail.optJSONArray("media") ?: return rows
        for (m in 0 until media.length()) {
            val medium = media.optJSONObject(m) ?: continue
            val tracks = medium.optJSONArray("tracks") ?: continue
            for (i in 0 until tracks.length()) {
                val track = tracks.optJSONObject(i) ?: continue
                val recording = track.optJSONObject("recording")
                val name = track.optString("title").trim()
                    .ifEmpty { recording?.optString("title")?.trim().orEmpty() }
                if (name.isEmpty()) continue
                rows += SourceTrack(
                    title = name,
                    disc = m + 1,
                    track = track.optInt("position", 0).takeIf { it in 1..999 },
                    durationMs = track.optLong("length", 0L).takeIf { it > 0 }
                        ?: recording?.optLong("length", 0L)?.takeIf { it > 0 },
                )
            }
        }
        return rows
    }

    // ---- o casamento -------------------------------------------------------

    /** Uma faixa como a fonte a lista: título, disco, número e duração. */
    internal class SourceTrack(
        val title: String,
        val disc: Int,
        val track: Int?,
        val durationMs: Long?,
    )

    /**
     * A coleção certa entre os resultados: artista bate e título bate —
     * exato primeiro, depois o mesmo título com sufixo de edição (deluxe,
     * remaster, expanded...), que é onde o relançamento de dois discos mora.
     */
    /** Uma coleção candidata da busca, já fora do JSON. */
    internal class CollectionCandidate(
        val id: Long,
        val name: String,
        val artist: String,
        val wrapper: String = "track",
        val kind: String = "",
    )

    internal fun pickCollection(
        albumTitle: String,
        artist: String,
        candidates: List<CollectionCandidate>,
    ): Long? {
        val want = fold(albumTitle)
        val wantBase = baseTitle(albumTitle)
        var exact: Long? = null
        var edition: Long? = null
        for (row in candidates) {
            if (row.wrapper.isNotEmpty() &&
                !row.wrapper.equals("collection", ignoreCase = true) &&
                !row.wrapper.equals("track", ignoreCase = true)
            ) {
                continue
            }
            if (row.kind.isNotEmpty() && !row.kind.equals("Album", ignoreCase = true)) continue
            if (!artistMatches(artist, row.artist)) continue
            val id = row.id.takeIf { it > 0 } ?: continue
            when {
                fold(row.name) == want -> if (exact == null) exact = id
                wantBase.isNotEmpty() && baseTitle(row.name) == wantBase ->
                    if (edition == null) edition = id
            }
        }
        return exact ?: edition
    }

    /**
     * Casa as faixas da página com as da coleção e devolve os lugares — ou
     * mapa vazio quando não há dois discos de verdade ou o casamento não é
     * forte o bastante para desenhar seção nenhuma.
     */
    internal fun matchPlaces(songs: List<Song>, rows: List<SourceTrack>): Map<String, Place> {
        if (rows.map { it.disc }.distinct().size < 2) return emptyMap()
        val used = BooleanArray(rows.size)
        val places = LinkedHashMap<String, Place>()
        for (song in songs) {
            val index = matchRow(song, rows, used) ?: continue
            used[index] = true
            val row = rows[index]
            places[song.videoId] = Place(row.disc, row.track)
        }
        // Cobertura: a maioria da página precisa ter casado, senão as que
        // sobraram cairiam no disco 1 por falta de resposta, não por serem
        // dele — e a seção desenharia uma mentira arrumada.
        if (places.size * 10 < songs.size * 7) return emptyMap()
        if (places.values.map { it.disc }.distinct().size < 2) return emptyMap()
        // Ordem: na tracklist da página os discos só sobem. Casamento que
        // desce é casamento errado (versões trocadas), não edição exótica.
        var highest = 1
        for (song in songs) {
            val disc = places[song.videoId]?.disc ?: continue
            if (disc < highest) return emptyMap()
            highest = disc
        }
        return places
    }

    /**
     * A linha da coleção que é esta faixa: título inteiro normalizado
     * primeiro ("Illegal (with Anitta)" não casa com a do SEVENTEEN), o
     * título sem o parêntese só com a duração confirmando, e a duração
     * desempatando homônimas. Ambíguo de verdade não casa.
     */
    private fun matchRow(song: Song, rows: List<SourceTrack>, used: BooleanArray): Int? {
        val full = titleKey(song.title)
        val base = baseTitle(song.title)
        val duration = song.durationMillis().takeIf { it > 0 }
        fun candidates(key: (SourceTrack) -> String, want: String): List<Int> =
            rows.indices.filter { !used[it] && key(rows[it]) == want }
        fun pick(
            candidates: List<Int>,
            needDuration: Boolean,
            prefer: (Int) -> Boolean = { true },
        ): Int? {
            if (candidates.isEmpty()) return null
            if (candidates.size == 1 && !needDuration) return candidates[0]
            if (duration == null) return null
            val near = candidates.filter { index ->
                val theirs = rows[index].durationMs ?: return@filter false
                abs(theirs - duration) <= DURATION_TOLERANCE_MS
            }
            // Empate entre a faixa e a versão dela ("Fortnight" e
            // "Fortnight (acoustic version)" com a mesma duração na edição
            // em CD): fica a linha sem sufixo de versão.
            val preferred = near.filter(prefer)
            val close = preferred.ifEmpty { near }
            return close.minByOrNull { abs((rows[it].durationMs ?: 0L) - duration) }
                ?.takeIf { best ->
                    // Empate de duração entre homônimas continua ambíguo.
                    close.count {
                        abs((rows[it].durationMs ?: 0L) - duration) ==
                            abs((rows[best].durationMs ?: 0L) - duration)
                    } == 1
                }
        }
        pick(candidates({ titleKey(it.title) }, full), needDuration = false)?.let { return it }
        if (base.isNotEmpty()) {
            pick(
                candidates({ baseTitle(it.title) }, base),
                needDuration = true,
                prefer = { titleKey(rows[it].title) == base },
            )?.let { return it }
        }
        return null
    }

    private const val DURATION_TOLERANCE_MS = 3_000L

    // ---- normalização ------------------------------------------------------

    private val DIACRITICS = Regex("\\p{M}+")
    private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
    private val BRACKET_TAG = Regex("\\([^)]*\\)|\\[[^]]*]")
    private val DASH_SUFFIX = Regex("\\s+[-\\u2013\\u2014]\\s+.*$")

    /** Minúsculas, sem acento, só palavras: a base do casamento tolerante. */
    internal fun fold(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed.replace(DIACRITICS, "").replace(NON_WORD, " ").trim()
    }

    /**
     * O título inteiro comparável: "feat./featuring/with" são a mesma
     * palavra nos dois catálogos, e é o nome depois dela que distingue as
     * versões — ele fica.
     */
    internal fun titleKey(title: String): String =
        fold(stripPlusGuest(title)).split(' ')
            .filter { it.isNotEmpty() && it !in FEAT_WORDS }
            .joinToString(" ")

    private val FEAT_WORDS = setOf("feat", "featuring", "ft", "with", "part")

    /**
     * O YouTube Music escreve o convidado duas vezes nos remixes —
     * "Illegal + Anitta (part. Anitta)" — onde o iTunes escreve uma só,
     * "Illegal (with Anitta)". O trecho "+ convidado" antes do parêntese
     * de participação sai; o nome dentro do parêntese fica, que é ele que
     * distingue as versões. Um "+" sem parêntese de participação depois
     * ("Me + You") é título, não convidado, e não sai.
     */
    private val PLUS_GUEST = Regex(
        """\s+\+\s+([^\(\[]*?)(?=\(\s*(?:part|feat|featuring|ft)\.?\s+([^)]*)\))""",
        RegexOption.IGNORE_CASE,
    )

    private fun stripPlusGuest(title: String): String =
        PLUS_GUEST.replace(title) { match ->
            // Só sai quando é o mesmo convidado repetido: "Me + You
            // (feat. X)" tem o "+" no título, não no crédito, e fica.
            val repeated = fold(match.groupValues[1])
            val credited = fold(match.groupValues[2])
            if (repeated.isNotEmpty() &&
                (repeated == credited || credited.contains(repeated))
            ) {
                " "
            } else {
                match.value
            }
        }

    /**
     * O título sem o enfeite de edição/versão: parênteses, sufixo depois do
     * travessão e as palavras que só dizem a edição (deluxe, remaster...).
     * Curto demais não prova nada e volta vazio.
     */
    internal fun baseTitle(title: String): String {
        val stripped = stripPlusGuest(title).replace(BRACKET_TAG, " ").replace(DASH_SUFFIX, " ")
        val words = fold(stripped).split(' ')
            .filter { it.isNotEmpty() && it !in EDITION_WORDS }
        return words.joinToString(" ").takeIf { it.length >= 4 }.orEmpty()
    }

    private val EDITION_WORDS = setOf(
        "deluxe", "remaster", "remastered", "expanded", "anniversary", "edition",
        "version", "explicit", "clean", "bonus", "special", "complete",
    )

    private fun artistMatches(ours: String, theirs: String): Boolean {
        val a = fold(ours)
        val b = fold(theirs)
        return a.isNotEmpty() && b.isNotEmpty() && (a == b || b.contains(a) || a.contains(b))
    }

    // ---- o cache em disco --------------------------------------------------

    private fun loadDisk() {
        val file = synchronized(lock) { cacheFile } ?: return
        val root = runCatching {
            if (file.exists()) JSONObject(file.readText()) else null
        }.getOrNull()
        // Versão 1 era só iTunes: o "não tem disco" dela não consultou o
        // MusicBrainz, então não vale como resposta — só o "sim" sobrevive.
        val version = root?.optInt("v", 1) ?: 1
        synchronized(lock) {
            if (loaded) return
            loaded = true
            val albums = root?.optJSONObject("albums") ?: return
            val keys = albums.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val album = albums.optJSONObject(id) ?: continue
                val ids = ArrayList<String>()
                val idArray = album.optJSONArray("songs") ?: JSONArray()
                for (i in 0 until idArray.length()) {
                    idArray.optString(i).takeIf { it.isNotEmpty() }?.let { ids += it }
                }
                val places = HashMap<String, Place>()
                val placeObject = album.optJSONObject("places") ?: JSONObject()
                val placeKeys = placeObject.keys()
                while (placeKeys.hasNext()) {
                    val videoId = placeKeys.next()
                    val pair = placeObject.optJSONArray(videoId) ?: continue
                    val disc = pair.optInt(0, 0).takeIf { it in 1..99 } ?: continue
                    places[videoId] = Place(disc, pair.optInt(1, 0).takeIf { it in 1..999 })
                }
                if (version < CACHE_VERSION && places.isEmpty()) continue
                // O que a sessão já respondeu vence o disco.
                if (id !in entries) {
                    entries[id] = Entry(ids, places, album.optLong("at", 0L))
                    for ((videoId, place) in places) byVideoId[id to videoId] = place
                }
            }
        }
        _version.value += 1
    }

    private fun saveDisk() {
        val file = synchronized(lock) { cacheFile } ?: return
        val snapshot = synchronized(lock) { HashMap(entries) }
        scope.launch {
            runCatching {
                val albums = JSONObject()
                for ((id, entry) in snapshot) {
                    val places = JSONObject()
                    for ((videoId, place) in entry.places) {
                        places.put(videoId, JSONArray().put(place.disc).put(place.track ?: 0))
                    }
                    albums.put(
                        id,
                        JSONObject()
                            .put("songs", JSONArray(entry.songIds))
                            .put("places", places)
                            .put("at", entry.fetchedAt),
                    )
                }
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(
                    JSONObject().put("v", CACHE_VERSION).put("albums", albums).toString(),
                )
                tmp.renameTo(file)
            }
        }
    }
}
