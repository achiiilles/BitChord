package com.music.bitchord.data

import com.music.bitchord.data.model.Song
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.text.Normalizer
import java.util.Locale

/** Nota mínima do MusicBrainz para aceitar um candidato como a mesma gravação. */
private const val MIN_SCORE = 80

/** Relações de gravadora/selo/editora no MusicBrainz que vão para "Fontes". */
private val SOURCE_LABEL_TYPES = setOf("phonographic copyright", "publishing", "copyright")

/**
 * Quantos candidatos a busca pede. Com 5 ficava de fora a própria gravação de
 * estúdio de "drop dead": a busca devolve 19 resultados e as cinco primeiras
 * eram cópias de coletânea, o clipe e o ao vivo; a oficial aparecia na 6ª.
 */
private const val SEARCH_LIMIT = 25

/** Palavras na desambiguação que dizem "outra versão", não a gravação de estúdio. */
private val VARIANT_WORDS = listOf(
    "live", "ao vivo", "demo", "instrumental", "karaoke", "remix", "acoustic", "acústico",
    "acustico", "atmos", "spatial", "cover", "medley", "rehearsal", "session", "mono",
    "edit", "extended",
)

private val BRACKET_TAG = Regex("\\([^)]*\\)|\\[[^]]*]")
private val DASH_SUFFIX = Regex("\\s+[-\\u2013\\u2014]\\s+.*$")
private val DIACRITICS = Regex("\\p{M}+")
private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
private val QUERY_NOISE = Regex("[\\\\\"()\\[\\]{}:]")

private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.int(key: String): Int? = str(key)?.toIntOrNull()

private fun sanitizeQuery(text: String): String =
    text.replace(QUERY_NOISE, " ").replace(Regex("\\s+"), " ").trim()

/** Minúsculas, sem acento e só letras/números: a base do casamento tolerante. */
private fun fold(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    return decomposed.replace(DIACRITICS, "").replace(NON_WORD, " ").trim()
}

/** Tira parênteses/colchetes de versão e o sufixo depois de " - " antes de comparar. */
private fun normalizeTitle(title: String): String {
    val stripped = title.replace(BRACKET_TAG, " ").replace(DASH_SUFFIX, " ")
    return fold(stripped).ifEmpty { fold(title) }
}

private fun titleMatches(ours: String, theirs: String): Boolean {
    val a = normalizeTitle(ours)
    val b = normalizeTitle(theirs)
    if (a.isEmpty() || b.isEmpty()) return false
    if (a == b) return true
    return a.length >= 4 && b.length >= 4 && (a.contains(b) || b.contains(a))
}

private fun artistCreditText(recording: JsonObject): String {
    val credits = recording["artist-credit"] as? JsonArray ?: return ""
    return buildString {
        for (element in credits) {
            val credit = element as? JsonObject ?: continue
            val name = credit.str("name") ?: (credit["artist"] as? JsonObject)?.str("name")
            if (!name.isNullOrBlank()) append(name)
            append(credit.str("joinphrase").orEmpty())
        }
    }.trim()
}

private fun artistMatches(ours: List<String>, theirs: String): Boolean {
    val b = fold(theirs)
    if (b.isEmpty()) return false
    return ours.any { raw ->
        val a = fold(raw)
        a.isNotEmpty() && (a == b || b.contains(a) || a.contains(b))
    }
}

/** Só aceita o candidato que parece a mesma música: nota alta, título e artista. */
private fun plausible(song: Song, candidate: JsonObject): Boolean {
    val score = candidate.int("score") ?: 0
    if (score < MIN_SCORE) return false
    if (!titleMatches(song.title, candidate.str("title").orEmpty())) return false
    val ours = (song.artists.map { it.name } + song.artist)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (ours.isEmpty()) return true
    val theirs = artistCreditText(candidate)
    if (theirs.isBlank()) return false
    return artistMatches(ours, theirs)
}

private val INSTRUMENT_WORDS = listOf(
    "guitar", "violão", "violao", "bass", "baixo", "drum", "bateria", "percussion",
    "percuss", "piano", "keyboard", "teclado", "synth", "organ", "órgão", "string",
    "corda", "violin", "violino", "viola", "cello", "sax", "trumpet", "trompete",
    "flute", "flauta", "harp", "harpa", "harmonica", "harmônica", "mellotron",
    "trombone", "tuba", "clarinete", "clarinet", "oboé", "oboe", "banjo", "ukulele",
    "bandolim", "mandolin", "acordeão", "accordion", "marimba", "xilofone", "vibrafone",
    "timpani", "tímpano", "conga", "pandeiro", "tamborim", "theremin", "program", "beat",
)

private fun isInstrumentAttribute(attribute: String): Boolean =
    INSTRUMENT_WORDS.any { attribute.contains(it) }

/** O nome do instrumento do MusicBrainz no rótulo que a folha já usa. */
private fun instrumentRole(attribute: String): String {
    val name = attribute.lowercase(Locale.ROOT)
    return when {
        name.contains("mellotron") -> "Mellotron"
        name.contains("bass") -> "Baixo"
        name.contains("guitar") || name.contains("violão") || name.contains("violao") -> "Guitarras"
        name.contains("percussion") || name.contains("percuss") -> "Percussão"
        name.contains("drum") -> "Bateria"
        name.contains("piano") -> "Piano"
        name.contains("keyboard") -> "Teclados"
        name.contains("synth") -> "Sintetizador"
        name.contains("program") -> "Programação"
        name.contains("string") || name.contains("corda") -> "Cordas"
        name.contains("violin") -> "Violino"
        name.contains("viola") -> "Viola"
        name.contains("cello") -> "Cello"
        name.contains("sax") -> "Saxofone"
        name.contains("trumpet") || name.contains("trompete") -> "Trompete"
        name.contains("flute") || name.contains("flauta") -> "Flauta"
        name.contains("harp") || name.contains("harpa") -> "Harpa"
        name.contains("harmonica") || name.contains("harmônica") -> "Harmônica"
        name.contains("organ") || name.contains("órgão") -> "Órgão"
        else -> attribute.replaceFirstChar { it.uppercaseChar().toString() }
    }
}

/** Os attributes da relação, em minúsculas ("drum machine", "strings", "guest"...). */
private fun attributesOf(relation: JsonObject): List<String> =
    (relation["attributes"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.lowercase(Locale.ROOT) }
        .orEmpty()

/** "instrument arranger" com "strings" vira "Arranjo de cordas"; o resto, "Arranjos". */
private fun arrangerRole(attributes: List<String>): String =
    if (attributes.any { it.contains("string") || it.contains("corda") }) {
        "Arranjo de cordas"
    } else {
        "Arranjos"
    }

/** As relações da obra (compositor, letrista, escritor, arranjador). */
private fun addWorkCredits(work: JsonObject, add: (String, String) -> Unit) {
    val relations = work["relations"] as? JsonArray ?: return
    for (element in relations) {
        val relation = element as? JsonObject ?: continue
        val artist = relation["artist"] as? JsonObject ?: continue
        val name = artist.str("name") ?: continue
        val type = relation.str("type").orEmpty().lowercase(Locale.ROOT)
        when (type) {
            "composer" -> add("Composição", name)
            "lyricist", "librettist" -> add("Letrista", name)
            "writer" -> add("Autores", name)
            "arranger" -> add("Arranjos", name)
            "instrument arranger" -> add(arrangerRole(attributesOf(relation)), name)
            "vocal arranger" -> add("Arranjo vocal", name)
            "orchestrator" -> add("Arranjos", name)
            "publishing", "publisher" -> add("editora", name)
            else -> Unit
        }
    }
}

/** As relações da gravação com uma pessoa: produção, engenharia, voz, instrumento. */
private fun addRecordingCredit(
    type: String,
    attributes: List<String>,
    name: String,
    add: (String, String) -> Unit,
) {
    val attrs = attributes.map { it.lowercase(Locale.ROOT) }
    val guest = attrs.any { it == "guest" || it == "convidado" }
    val assistant = attrs.any { it.contains("assistant") || it.contains("assistente") }
    when (type) {
        "producer" -> add(
            when {
                attrs.any { it == "executive" } -> "Produção executiva"
                attrs.any { it == "co" || it == "co-" } -> "Produção conjunta"
                else -> "Produção"
            },
            name,
        )
        "co-producer" -> add("Produção conjunta", name)
        "executive producer" -> add("Produção executiva", name)
        "engineer", "audio" -> add(
            when {
                assistant -> "Assistente de engenharia"
                attrs.any { it == "mastering" || it == "master" } -> "Engenharia de masterização"
                attrs.any { it == "mix" || it == "mixing" || it == "balance" } -> "Engenharia de mixagem"
                attrs.any { it == "recording" || it == "record" } -> "Engenharia de gravação"
                else -> "Engenharia"
            },
            name,
        )
        "mastering" -> add(if (assistant) "Assistente de engenharia" else "Engenharia de masterização", name)
        "mix", "mixing", "balance" -> add(
            if (assistant) "Assistente de engenharia" else "Engenharia de mixagem",
            name,
        )
        "recording", "field recordist" -> add("Engenharia de gravação", name)
        "editor" -> add("Edição", name)
        "remixer" -> add("Remix", name)
        "programming" -> add(
            if (attrs.any { it.contains("drum machine") || it.contains("caixa de ritmos") || it.contains("bateria") }) {
                "Programação de bateria eletrônica"
            } else {
                "Programação"
            },
            name,
        )
        "publishing", "phonographic copyright", "copyright" -> add("editora", name)
        "vocal" -> {
            if (guest) {
                add("Participação especial", name)
            } else {
                val backing = attrs.any { it.contains("backing") || it.contains("background") }
                add(if (backing) "Vocal de fundo" else "Vocais", name)
            }
        }
        "instrument" -> {
            // Todo "instrument" do MusicBrainz traz o nome do instrumento nos
            // attributes ("bass guitar", "mellotron", "drums (drum set)"...).
            // Vale cada um, conhecido ou não: era o filtro por palavra-chave
            // (isInstrumentAttribute) que fazia o mellotron virar "Interpretação".
            if (guest) {
                add("Participação especial", name)
            } else {
                val instruments = attrs.filter { it != "guest" && it != "convidado" }
                if (instruments.isEmpty()) {
                    add("Interpretação", name)
                } else {
                    instruments.forEach { attribute -> add(instrumentRole(attribute), name) }
                }
            }
        }
        "performer" -> {
            if (guest) {
                add("Participação especial", name)
            } else {
                val instruments = attrs.filter(::isInstrumentAttribute)
                if (instruments.isEmpty()) {
                    add("Interpretação", name)
                } else {
                    instruments.forEach { attribute -> add(instrumentRole(attribute), name) }
                }
            }
        }
        "conductor" -> add("Regência", name)
        "performing orchestra", "chorus master", "concertmaster" -> add("Interpretação", name)
        "arranger" -> add("Arranjos", name)
        "instrument arranger" -> add(arrangerRole(attrs), name)
        "vocal arranger" -> add("Arranjo vocal", name)
        "orchestrator" -> add("Arranjos", name)
        else -> Unit
    }
}

/**
 * Os créditos das faixas pelo MusicBrainz (#122).
 *
 * A folha "Sobre a música" desenha o que este cache devolver: quando há
 * créditos do MusicBrainz para a faixa, eles substituem os do YouTube Music;
 * quando não há (ou a rede falhou), fica o do YouTube, como antes. A busca de
 * fundo roda na fila: uma consulta por vez, no máximo uma por segundo, com o
 * User-Agent do app. A primeira da fila é sempre a faixa que está tocando ou a
 * que a folha abriu; a tracklist do álbum entra atrás, na ordem dela.
 *
 * O cache é por videoId, em memória, com teto como o do #88. Um resultado
 * vazio quer dizer "consultei e não achei" e também fica guardado (para não
 * repetir a consulta); uma falha de rede não é guardada, então a próxima
 * tentativa busca de novo. `queued` + `activeId` impedem consultar a mesma
 * faixa duas vezes ao mesmo tempo.
 */
object MusicBrainzCredits {
    private const val BASE_URL = "https://musicbrainz.org/ws/2"
    private const val USER_AGENT = "BitChord/1.0 ( https://github.com/achiiilles/BitChord )"
    private const val REQUEST_INTERVAL_MS = 1_050L
    private const val TIMEOUT_MS = 8_000L
    private const val CACHE_LIMIT = 160
    private const val RELEASE_CACHE_LIMIT = 40
    private const val MAX_QUEUE = 80

    private val client = HttpClient(OkHttp) {
        engine { preconfigured = Http.transportClient }
        install(HttpTimeout) {
            requestTimeoutMillis = TIMEOUT_MS
            connectTimeoutMillis = TIMEOUT_MS
            socketTimeoutMillis = TIMEOUT_MS
        }
    }

    /** Créditos por videoId: vazio = consultado e sem resultado; ausente = ainda não consultado. */
    private val cache = object : LinkedHashMap<String, List<SongCredit>>(0, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, List<SongCredit>>?,
        ): Boolean = size > CACHE_LIMIT
    }

    /** Os selos da release já consultados (as faixas de um álbum repetem a release). */
    private val releaseCache = object : LinkedHashMap<String, List<String>>(0, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, List<String>>?,
        ): Boolean = size > RELEASE_CACHE_LIMIT
    }

    private val _updates = MutableStateFlow(0L)

    /** Muda a cada faixa consultada; a folha observa e relê o cache. */
    val updates: StateFlow<Long> = _updates.asStateFlow()

    private val queue = ArrayDeque<Song>()
    private val queued = HashSet<String>()
    private var activeId: String? = null
    private val lock = Any()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val requestMutex = Mutex()
    private var lastRequestAt = 0L

    init {
        scope.launch { runWorker() }
    }

    /** Os créditos já consultados desta faixa; null = ainda não consultado. */
    fun cached(videoId: String): List<SongCredit>? = synchronized(cache) { cache[videoId] }

    /** Enfileira as faixas na ordem recebida (a tracklist do álbum, as primeiras primeiro). */
    fun prefetch(songs: List<Song>) {
        synchronized(lock) {
            for (song in songs) {
                if (!eligible(song)) continue
                if (synchronized(cache) { cache.containsKey(song.videoId) }) continue
                if (song.videoId == activeId) continue
                if (!queued.add(song.videoId)) continue
                if (queue.size >= MAX_QUEUE) {
                    queued.remove(song.videoId)
                    break
                }
                queue.addLast(song)
            }
        }
        wake.trySend(Unit)
    }

    /** Põe a faixa na frente da fila (a que está tocando ou a que a folha abriu). */
    fun prefetchFirst(song: Song) {
        if (!eligible(song)) return
        synchronized(lock) {
            if (synchronized(cache) { cache.containsKey(song.videoId) }) return
            if (song.videoId == activeId) return
            if (queued.remove(song.videoId)) {
                queue.removeAll { it.videoId == song.videoId }
            }
            queued.add(song.videoId)
            queue.addFirst(song)
        }
        wake.trySend(Unit)
    }

    private fun eligible(song: Song): Boolean =
        song.localUri == null && song.videoId.isNotBlank() && song.title.isNotBlank()

    private suspend fun runWorker() {
        while (true) {
            val song = synchronized(lock) {
                queue.removeFirstOrNull()?.also {
                    activeId = it.videoId
                    queued.remove(it.videoId)
                }
            }
            if (song == null) {
                wake.receive()
                continue
            }
            val result = try {
                fetch(song)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            synchronized(lock) { if (activeId == song.videoId) activeId = null }
            if (result != null) {
                synchronized(cache) { cache[song.videoId] = result }
                _updates.value = _updates.value + 1
            }
        }
    }

    /** GET no MusicBrainz, um pedido por vez e espaçado para respeitar 1 consulta/s. */
    private suspend fun mbGet(
        path: String,
        block: HttpRequestBuilder.() -> Unit,
    ): JsonObject? = requestMutex.withLock {
        val wait = REQUEST_INTERVAL_MS - (MonotonicClock.nowMs() - lastRequestAt)
        if (lastRequestAt > 0L && wait > 0L) delay(wait)
        try {
            suspend fun request() = client.get("$BASE_URL$path") {
                header("User-Agent", USER_AGENT)
                header("Accept", "application/json")
                block()
            }
            var attempt = 0
            var response = request()
            // 503 = servidor ocupado; acontece intermitente no MusicBrainz.
            // Tenta mais duas vezes (1,5 s e 3 s) antes de desistir.
            while (response.status.value == 503 && attempt < 2) {
                attempt++
                delay(1_500L * attempt)
                response = request()
            }
            if (response.status.value == 200) {
                val body = response.bodyAsText()
                return@withLock runCatching {
                    Json.parseToJsonElement(body) as? JsonObject
                }.getOrNull()
            }
            // Outro código de erro desiste na hora.
            return@withLock null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            lastRequestAt = MonotonicClock.nowMs()
        }
    }

    /**
     * Busca a gravação e devolve os créditos mapeados. null = falha de rede ou
     * resposta inesperada (não guarda); lista vazia = consultou e não achou.
     */
    private suspend fun fetch(song: Song): List<SongCredit>? {
        val rawTitle = song.title.trim()
        // O título do YouTube vem com "(Official Video)", "Remastered 2011"...
        // O MusicBrainz não acha nada com isso na frase da busca; tira o que a
        // comparação também tira antes de consultar.
        val title = rawTitle.replace(BRACKET_TAG, " ").replace(DASH_SUFFIX, " ").trim()
            .ifEmpty { rawTitle }
        val artist = song.artists.firstOrNull()?.name?.trim()?.takeIf { it.isNotEmpty() }
            ?: song.artist.trim()
        var search = searchRecordings(title, artist) ?: return null
        if (search["error"] != null) return null
        var match = bestMatch(song, search)
        if (match == null && artist.isNotEmpty()) {
            // O artista do YouTube pode não ser o nome do MusicBrainz:
            // tenta de novo só pelo título antes de dizer que não achou.
            search = searchRecordings(title, "") ?: return null
            if (search["error"] != null) return null
            match = bestMatch(song, search)
        }
        val mbid = match?.str("id") ?: return emptyList()
        val lookup = mbGet("/recording/$mbid") {
            parameter(
                "inc",
                "artist-credits+artist-rels+recording-rels+work-rels+work-level-rels+label-rels+releases",
            )
            parameter("fmt", "json")
        } ?: return null

        val byRole = LinkedHashMap<String, LinkedHashSet<String>>()
        fun add(role: String, name: String) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return
            byRole.getOrPut(role) { LinkedHashSet() }.add(trimmed)
        }
        val addCredit: (String, String) -> Unit = { role, name -> add(role, name) }

        val relations = lookup["relations"] as? JsonArray ?: JsonArray(emptyList())
        for (element in relations) {
            val relation = element as? JsonObject ?: continue
            val work = relation["work"] as? JsonObject
            if (work != null) {
                addWorkCredits(work, addCredit)
                continue
            }
            if (relation["recording"] is JsonObject) continue
            val label = relation["label"] as? JsonObject
            if (label != null) {
                val type = relation.str("type").orEmpty().lowercase(Locale.ROOT)
                if (type in SOURCE_LABEL_TYPES) {
                    label.str("name")?.let { add("editora", it) }
                }
                continue
            }
            val artist = relation["artist"] as? JsonObject ?: continue
            val name = artist.str("name") ?: continue
            val type = relation.str("type").orEmpty().lowercase(Locale.ROOT)
            val attributes = (relation["attributes"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                .orEmpty()
            addRecordingCredit(type, attributes, name, addCredit)
        }

        releaseLabels(lookup, song.albumName).forEach { add("editora", it) }

        return byRole.map { (role, names) -> SongCredit(role, names.toList()) }
    }

    /** O melhor candidato da busca que parece a mesma música, ou null. */
    private fun bestMatch(song: Song, search: JsonObject): JsonObject? =
        (search["recordings"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            ?.filter { plausible(song, it) }
            ?.maxByOrNull { candidateRank(song, it) }

    /** A release é álbum, single ou EP oficial: não coletânea, ao vivo ou DJ mix. */
    private fun releaseIsMain(release: JsonObject): Boolean {
        if (!isOfficial(release)) return false
        val group = release["release-group"] as? JsonObject
        val primary = group?.str("primary-type").orEmpty().lowercase(Locale.ROOT)
        if (primary != "album" && primary != "single" && primary != "ep") return false
        val secondaries = (group?.get("secondary-types") as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.lowercase(Locale.ROOT) }
            .orEmpty()
        return secondaries.none { it == "compilation" || it == "live" || it == "dj-mix" }
    }

    /**
     * A nota do candidato para escolher a gravação: a nota do MusicBrainz mais o
     * que diz que é a gravação de estúdio da faixa e do álbum que está tocando.
     * Na busca tudo empata em 100 (coletâneas, clipe, ao vivo, mix Atmos), e a
     * gravação oficial de "drop dead" vem até com 99; é esta soma que põe na
     * frente a gravação que tem os créditos completos.
     */
    private fun candidateRank(song: Song, candidate: JsonObject): Int {
        var rank = candidate.int("score") ?: 0
        if (normalizeTitle(candidate.str("title").orEmpty()) == normalizeTitle(song.title)) rank += 20
        val releases = (candidate["releases"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            .orEmpty()
        val album = song.albumName?.let(::fold)?.takeIf { it.length >= 4 }.orEmpty()
        if (album.isNotEmpty() && releases.any { release ->
                releaseIsMain(release) &&
                    fold(release.str("title").orEmpty()).let { title ->
                        title.isNotEmpty() &&
                            (title == album || title.contains(album) || album.contains(title))
                    }
            }
        ) {
            rank += 80
        }
        if (releases.any(::releaseIsMain)) rank += 30
        if (candidate.str("video").equals("true", ignoreCase = true)) rank -= 50
        val disambiguation = fold(candidate.str("disambiguation").orEmpty())
        if (VARIANT_WORDS.any { disambiguation.contains(it) }) rank -= 30
        return rank
    }

    /** A busca de gravações; [artist] vazio consulta só pelo título. */
    private suspend fun searchRecordings(title: String, artist: String): JsonObject? {
        val query = buildString {
            append("recording:\"")
            append(sanitizeQuery(title))
            append("\"")
            if (artist.isNotEmpty()) {
                append(" AND artist:\"")
                append(sanitizeQuery(artist))
                append("\"")
            }
        }
        return mbGet("/recording") {
            parameter("query", query)
            parameter("fmt", "json")
            parameter("limit", SEARCH_LIMIT)
        }
    }

    /** O selo da release da faixa (preferindo a release do álbum que está tocando). */
    private suspend fun releaseLabels(lookup: JsonObject, albumName: String?): List<String> {
        val releases = (lookup["releases"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            .orEmpty()
        if (releases.isEmpty()) return emptyList()
        val album = albumName?.let(::fold)?.takeIf { it.isNotEmpty() }
        val release = releases.firstOrNull { r ->
            album != null && isOfficial(r) && fold(r.str("title").orEmpty()) == album
        } ?: releases.firstOrNull { r ->
            val title = fold(r.str("title").orEmpty())
            album != null && title.isNotEmpty() && (title.contains(album) || album.contains(title))
        } ?: releases.firstOrNull { isOfficial(it) } ?: releases.firstOrNull()
        val releaseId = release?.str("id") ?: return emptyList()
        synchronized(releaseCache) { releaseCache[releaseId] }?.let { return it }
        val detail = mbGet("/release/$releaseId") {
            parameter("inc", "labels")
            parameter("fmt", "json")
        } ?: return emptyList()
        val infos = detail["label-info"] as? JsonArray ?: return emptyList()
        val labels = infos.mapNotNull { info ->
            ((info as? JsonObject)?.get("label") as? JsonObject)?.str("name")
                ?.trim()?.takeIf { it.isNotEmpty() }
        }.distinctBy { it.lowercase(Locale.ROOT) }
        synchronized(releaseCache) { releaseCache[releaseId] = labels }
        return labels
    }
}

private fun isOfficial(release: JsonObject): Boolean =
    release.str("status")?.equals("Official", ignoreCase = true) == true
