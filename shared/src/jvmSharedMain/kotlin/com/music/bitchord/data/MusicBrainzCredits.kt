package com.music.bitchord.data

import com.music.bitchord.data.model.Song
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.io.File
import java.text.Normalizer
import java.util.Locale
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import okhttp3.Request

/** Nota mínima do MusicBrainz para aceitar um candidato como a mesma gravação. */
private const val MIN_SCORE = 80

/** Relações de gravadora/selo/editora no MusicBrainz que vão para "Fontes". */
private val SOURCE_LABEL_TYPES = setOf("phonographic copyright", "publishing", "copyright")

/** #156: marca o phonographic copyright em Fontes ("℗ Olivia Rodrigo"), como no Apple Music. */
private const val PHONOGRAPHIC_MARK = "℗ "
/** #237: endpoint, limites e regex da reserva do iTunes (Search API). */
private const val ITUNES_SEARCH_URL = "https://itunes.apple.com/search"
private const val ITUNES_SEARCH_LIMIT = 10
private const val ITUNES_TIMEOUT_MS = 6_000L
private const val ITUNES_CONNECT_TIMEOUT_MS = 3_000L
private const val ITUNES_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0 Safari/537.36"
private val ITUNES_COUNTRIES = listOf("US", "BR")
private val ISO_FULL_DATE = Regex("\\d{4}-\\d{2}-\\d{2}")
private val PHONO_YEAR = Regex("℗\\s*((?:19|20)\\d{2})")
private val ANY_YEAR = Regex("\\b(?:19|20)\\d{2}\\b")

/**
 * Quantos candidatos a busca pede. Com 5 ficava de fora a própria gravação de
 * estúdio de "drop dead": a busca devolve 19 resultados e as cinco primeiras
 * eram cópias de coletânea, o clipe e o ao vivo; a oficial aparecia na 6ª.
 */
private const val SEARCH_LIMIT = 25

/** Quantos releases a busca do álbum pede (só precisa da release certa). */
private const val ALBUM_SEARCH_LIMIT = 8

/**
 * Marcadores de versão: o sufixo que diz que é OUTRA gravação (take, acústica,
 * ao vivo, remix...), não a padrão. Frase já dobrada (minúsculas, sem acento)
 * → marcador canônico. "Remastered", "Explicit", "Official Video", feat/part,
 * "Radio Edit", "Stereo", "Dolby Atmos" e "Cover" não entram: o MusicBrainz
 * cataloga essas com título puro e o pessoal é o mesmo — marcador aí só
 * esvaziaria os créditos.
 */
private val VERSION_MARKERS = listOf(
    "ao vivo" to "live", "live" to "live",
    "acustico" to "acoustic", "acustica" to "acoustic", "acoustic" to "acoustic",
    "unplugged" to "unplugged",
    "piano" to "piano",
    "remixed" to "remix", "remixes" to "remix", "remixada" to "remix",
    "remixado" to "remix", "remix" to "remix",
    "demos" to "demo", "demo" to "demo",
    "instrumental" to "instrumental",
    "karaoke" to "karaoke",
    "sped up" to "spedup", "speed up" to "spedup", "acelerada" to "spedup",
    "nightcore" to "nightcore",
    "slowed" to "slowed", "desacelerada" to "slowed",
    "reverb" to "reverb",
    "medley" to "medley",
    "rehearsal" to "rehearsal", "ensaio" to "rehearsal",
    "sessions" to "session", "session" to "session", "sessao" to "session",
    "stripped" to "stripped",
    "orchestral" to "orchestral", "orquestral" to "orchestral",
    "symphonic" to "symphonic", "sinfonica" to "symphonic",
    "a cappella" to "acappella", "acapella" to "acappella", "a capela" to "acappella",
    "alternate" to "alternate", "alternative" to "alternate",
    "outtake" to "outtake",
    "re recorded" to "rerecorded", "rerecorded" to "rerecorded",
    "regravada" to "rerecorded", "regravado" to "rerecorded",
    "taylor s version" to "rerecorded",
    "reprise" to "reprise",
    "radio mix" to "mix", "club mix" to "mix", "dance mix" to "mix", "dub mix" to "mix",
)

private val TAKE_MARKER = Regex("\\btake\\s*(\\d+)\\b")

/** "Part 2"/"Pt. 2" é outra faixa; "part." de participação não tem número. */
private val PART_MARKER = Regex("\\b(?:part|pt)\\s*(\\d+)\\b")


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

/** Os marcadores de versão de um trecho já dobrado ("take 2 on piano" → take2, piano). */
private fun markersIn(folded: String): Set<String> {
    if (folded.isEmpty()) return emptySet()
    val padded = " $folded "
    val markers = LinkedHashSet<String>()
    for ((phrase, marker) in VERSION_MARKERS) {
        if (padded.contains(" $phrase ")) markers += marker
    }
    TAKE_MARKER.find(folded)?.let { markers += "take" + it.groupValues[1] }
    PART_MARKER.find(folded)?.let { markers += "part" + it.groupValues[1] }
    return markers
}

/**
 * A identidade de versão do título: só o que está entre parênteses/colchetes
 * ou depois do " - ", nunca o título base ("Live Forever" não é ao vivo).
 * [extra] é a desambiguação do MusicBrainz, que diz a versão fora do título.
 */
internal fun versionMarkers(title: String, extra: String = ""): Set<String> {
    val markers = LinkedHashSet<String>()
    for (match in BRACKET_TAG.findAll(title)) markers += markersIn(fold(match.value))
    DASH_SUFFIX.find(title)?.let { markers += markersIn(fold(it.value)) }
    if (extra.isNotBlank()) markers += markersIn(fold(extra))
    return markers
}

/**
 * O candidato pode ser a gravação da nossa faixa? Faixa sem sufixo de versão
 * casa como sempre (o rank prefere a padrão). Faixa variante só casa com
 * gravação variante compatível: marcador nenhum é a padrão — os créditos
 * dela (bateria, viola) não são os da versão só piano — e marcador de fora
 * (take 1, live) é outra gravação. Subconjunto vale: o MusicBrainz pode
 * catalogar "piano" onde o título diz "take 2 on piano".
 */
/** Os trechos de versão do título (parênteses e sufixo com hífen), para guardar junto da faixa. */
private fun versionSegments(title: String): String {
    val segments = BRACKET_TAG.findAll(title).map { it.value }.toMutableList()
    DASH_SUFFIX.find(title)?.let { segments += it.value }
    return segments.joinToString(" ").trim()
}

internal fun versionCompatible(ours: Set<String>, theirs: Set<String>): Boolean =
    ours.isEmpty() || (theirs.isNotEmpty() && ours.containsAll(theirs))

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

/** O artista de um crédito de página/card ("A • B", "A · 2023"): o primeiro. */
private fun primaryArtist(text: String): String =
    text.split('•', '·').firstOrNull()?.trim().orEmpty()

/** Só aceita o candidato que parece a mesma música: nota alta, título e artista. */
private fun plausible(song: Song, candidate: JsonObject): Boolean {
    val score = candidate.int("score") ?: 0
    if (score < MIN_SCORE) return false
    if (!titleMatches(song.title, candidate.str("title").orEmpty())) return false
    val theirVersion = versionMarkers(
        candidate.str("title").orEmpty(),
        candidate.str("disambiguation").orEmpty(),
    )
    if (!versionCompatible(versionMarkers(song.title), theirVersion)) return false
    val ours = (song.artists.map { it.name } + song.artist)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (ours.isEmpty()) return true
    val theirArtist = artistCreditText(candidate)
    if (theirArtist.isBlank()) return false
    return artistMatches(ours, theirArtist)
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
        "phonographic copyright" -> add("editora", PHONOGRAPHIC_MARK + name)
        "publishing", "copyright" -> add("editora", name)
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

/** Os créditos de uma gravação: as relações dela + as obras dela + os selos. */
private fun creditsFromRecording(recording: JsonObject, labels: List<String>): List<SongCredit> {
    val byRole = LinkedHashMap<String, LinkedHashSet<String>>()
    fun add(role: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        byRole.getOrPut(role) { LinkedHashSet() }.add(trimmed)
    }
    val addCredit: (String, String) -> Unit = { role, name -> add(role, name) }

    val relations = recording["relations"] as? JsonArray ?: JsonArray(emptyList())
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
                val mark = if (type == "phonographic copyright") PHONOGRAPHIC_MARK else ""
                label.str("name")?.let { add("editora", mark + it) }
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
    labels.forEach { add("editora", it) }
    return byRole.map { (role, names) ->
        val finalNames =
            if (role == "editora") collapseContained(names.toList()) else names.toList()
        SongCredit(role, finalNames)
    }
}

/**
 * #156: o selo de cada label-info da release. O selo (label) e a imprint (o
 * nome curto da marca, de tipo "Imprint") vêm como entradas separadas; a
 * imprint só fica quando é a única da release. Os nomes saem sem repetição e
 * sem o curto contido noutro.
 */
private fun labelsOf(release: JsonObject): List<String> {
    val entries = (release["label-info"] as? JsonArray)
        ?.mapNotNull { it as? JsonObject }
        .orEmpty()
        .mapNotNull { info ->
            val label = info["label"] as? JsonObject ?: return@mapNotNull null
            val name = label.str("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val imprint = label.str("type").orEmpty().equals("Imprint", ignoreCase = true)
            name to imprint
        }
    val kept = entries.filter { !it.second }.ifEmpty { entries }
    return collapseContained(kept.map { it.first })
}

/** #193: o detentor dos direitos fonográficos da release e o ano do ℗. */
private class PhonographicCopyright(val holder: String, val year: String?)

/**
 * #193: a relação "phonographic copyright" da release (label-rels), com o
 * nome do detentor por extenso ("RECORDS Label, LLC") em vez do selo
 * ("RECORDS"). Se houver mais de uma, fica a que começa pelo selo da release;
 * senão a que tem o selo como palavra inteira; senão a primeira. O ano vem do
 * begin/end da relação, com o ano da release como reserva (em albumCopyright).
 */
private fun phonographicCopyrightOf(release: JsonObject, labels: List<String>): PhonographicCopyright? {
    val relations = (release["relations"] as? JsonArray)
        ?.mapNotNull { it as? JsonObject }
        .orEmpty()
        .filter { it.str("type").orEmpty().equals("phonographic copyright", ignoreCase = true) }
        .mapNotNull { relation ->
            val label = relation["label"] as? JsonObject ?: return@mapNotNull null
            val name = label.str("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            PhonographicCopyright(name, yearOf(relation.str("begin")) ?: yearOf(relation.str("end")))
        }
    if (relations.isEmpty()) return null
    val keys = labels.map { fold(it.removePrefix(PHONOGRAPHIC_MARK)) }.filter { it.isNotEmpty() }
    return relations.firstOrNull { candidate ->
        val name = fold(candidate.holder)
        keys.any { name.startsWith(it) }
    } ?: relations.firstOrNull { candidate ->
        val words = fold(candidate.holder).split(' ')
        keys.any { words.contains(it) }
    } ?: relations.first()
}

/** #193: um ano de 4 dígitos vindo de uma data do MusicBrainz ("2026", "2026-05-01"). */
private fun yearOf(text: String?): String? =
    text?.trim()?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }

/** #222: nome que o MusicBrainz dá ao selo "sem selo"; não é selo de verdade. */
private fun isNoLabelPlaceholder(name: String): Boolean =
    name.trim().lowercase(Locale.ROOT) in NO_LABEL_PLACEHOLDERS

private val NO_LABEL_PLACEHOLDERS = setOf("[no label]", "no label")

/**
 * #156: em Fontes fica o selo mais completo. Ignora maiúscula, acento e
 * pontuação, e tira o nome curto contido noutro ("Columbia" dentro de
 * "Columbia Records"): fica o mais longo, na ordem em que veio. O nome com ℗
 * nunca é descartado por ser curto, para o phonographic copyright não sumir.
 */
private fun collapseContained(names: List<String>): List<String> {
    val clean = names.map { it.trim() }.filter { it.isNotEmpty() }
    val keys = clean.map { fold(it.removePrefix(PHONOGRAPHIC_MARK)) }
    val result = ArrayList<String>()
    val seen = HashMap<String, Int>()
    clean.forEachIndexed { index, name ->
        val key = keys[index]
        val marked = name.startsWith(PHONOGRAPHIC_MARK)
        val contained = !marked && clean.indices.any { other ->
            other != index && keys[other].length > key.length && keys[other].contains(key)
        }
        if (contained) return@forEachIndexed
        val already = seen[key]
        if (already == null) {
            seen[key] = result.size
            result.add(name)
        } else if (marked && !result[already].startsWith(PHONOGRAPHIC_MARK)) {
            result[already] = name
        }
    }
    return result
}

/** #151: o genero principal da release-group — o de maior count (empate: o primeiro). */
private fun genreOf(release: JsonObject): String? {
    val group = release["release-group"] as? JsonObject ?: return null
    val genres = (group["genres"] as? JsonArray)
        ?.mapNotNull { it as? JsonObject }
        .orEmpty()
    return genres
        .filter { !it.str("name").isNullOrBlank() }
        .maxByOrNull { it.int("count") ?: 0 }
        ?.str("name")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

/**
 * Os créditos das faixas pelo MusicBrainz (#122, #150).
 *
 * A folha "Sobre a música" desenha o que este cache devolver: quando há
 * créditos do MusicBrainz para a faixa, eles substituem os do YouTube Music;
 * quando não há (ou a rede falhou), fica o do YouTube, como antes.
 *
 * #150: o álbum inteiro sai numa consulta só. A página do álbum (ou o card,
 * ou a faixa que começa a tocar) pede o álbum por título e artista; o worker
 * busca a release (1) e o lookup dela com `recordings` + relações + `labels`
 * (2) — duas consultas trazem todas as faixas, já com o selo, e cada uma é
 * guardada no cache por videoId. Sozinha, uma faixa fora de álbum conhecido
 * cai na busca por gravação de sempre (busca + lookup; o selo vem da release
 * do candidato, que já vai no resultado da busca).
 *
 * A fila respeita o limite do MusicBrainz de uma consulta por segundo, agora
 * contada do INÍCIO de um pedido ao seguinte. As prioridades, da frente para
 * trás: o álbum aberto; a faixa que toca ou cujo menu abriu; a tracklist do
 * álbum; os álbuns visíveis da Início/biblioteca. Uma tarefa de baixa
 * prioridade é interrompida entre dois pedidos quando chega uma de cima (o
 * que ela já publicou no cache fica).
 *
 * O cache é por videoId, em memória, com teto como o do #88, e desde o #157
 * também em disco (installCacheDir): o que já foi consultado abre na hora nas
 * próximas aberturas do app. Um resultado
 * vazio quer dizer "consultei e não achei" e também fica guardado (para não
 * repetir a consulta); uma falha de rede não é guardada, então a próxima
 * tentativa busca de novo.
 */
object MusicBrainzCredits {
    private const val BASE_URL = "https://musicbrainz.org/ws/2"
    private const val USER_AGENT = "BitChord/1.0 ( https://github.com/achiiilles/BitChord )"
    private const val REQUEST_INTERVAL_MS = 1_050L
    private const val TIMEOUT_MS = 8_000L
    /** O lookup da release inteira é grande; 8 s cortavam álbuns grandes no meio. */
    private const val ALBUM_TIMEOUT_MS = 20_000L
    /** #247: lookup do album disparado pelo download: falha rapido e deixa pendente. */
    private const val DOWNLOAD_ALBUM_TIMEOUT_MS = 8_000L
    /** Quantas vezes um pedido que levou 503 é repetido antes de desistir. */
    private const val RETRIES_ON_503 = 3
    /** Espera mínima depois de um 503, quando o servidor não manda Retry-After. */
    private const val BUSY_FLOOR_MS = 1_000L
    /** Quantas vezes o pedido do álbum volta à fila depois de falha do servidor/rede. */
    private const val MAX_ALBUM_ATTEMPTS = 3
    private const val CACHE_LIMIT = 160
    private const val RELEASE_CACHE_LIMIT = 40
    private const val ALBUM_CACHE_LIMIT = 24
    private const val MAX_QUEUE = 80
    private const val MAX_BACKGROUND_ALBUMS = 12
    /** "Álbum não está no MusicBrainz" vale por uma semana, como nos discos. */
    private const val MISSING_ALBUM_TTL_MS = 7L * 24 * 60 * 60 * 1000
    /** Créditos vazios expiram: single novo ganha relações dias depois. */
    private const val EMPTY_CREDITS_TTL_MS = 3L * 24 * 60 * 60 * 1000

    /** O cache em disco (#157): o arquivo e a versão do formato. */
    private const val DISK_FILE = "musicbrainz-credits.json"
    private const val DISK_VERSION = 6
    private const val DISK_SAVE_DELAY_MS = 1_500L

    /** Prioridade: menor número passa na frente. */
    private const val TIER_DOWNLOAD = -1
    private const val TIER_ALBUM = 0
    private const val TIER_URGENT = 1
    private const val TIER_TRACK = 2
    private const val TIER_BACKGROUND = 3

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

    /**
     * Uma faixa da release do MusicBrainz, já com os créditos mapeados.
     * [version] é a desambiguação da gravação ("live", "take 2"...): a versão
     * pode morar fora do título e é parte da identidade no casamento.
     */
    private class AlbumTrack(
        val title: String,
        val artist: String,
        val credits: List<SongCredit>,
        val version: String = "",
    )

    /** Os créditos de um álbum inteiro, para casar com as faixas por título. */
private class AlbumCredits(
    val artist: String,
    val tracks: List<AlbumTrack>,
    val genre: String? = null,
    val labels: List<String> = emptyList(),
    val year: String? = null,
    /** #181: a data de lançamento do álbum em ISO, podendo vir parcial ("2016-05-20", "2016-05", "2016"). */
    val date: String? = null,
    /** #193: o detentor dos direitos fonográficos (ex. "RECORDS Label, LLC") e o ano do ℗. */
    val copyright: String? = null,
    val copyrightYear: String? = null,
    /** MBID da release: com ele a re-busca é um lookup direto, sem a busca. */
    val releaseId: String? = null,
) {
    /**
     * #270: o album só vale como definitivo quando tem as faixas e os campos
     * que a página mostra: gênero, data e ℗ (detentor/selo ou ano). Um
     * registro antigo do disco só com as faixas não conta como completo.
     */
    fun isComplete(): Boolean =
        tracks.isNotEmpty() &&
            !genre.isNullOrBlank() &&
            !date.isNullOrBlank() &&
            hasCopyright()

    private fun hasCopyright(): Boolean {
        val phono = copyright?.trim().orEmpty()
        if (phono.isNotEmpty() && !isNoLabelPlaceholder(phono)) return true
        if (labels.any { it.isNotBlank() && !isNoLabelPlaceholder(it) }) return true
        return yearOf(copyrightYear) != null || yearOf(year) != null
    }
}

    /** O pedido do álbum inteiro: o título e o artista com que a release é procurada. */
    private class AlbumRequest(val key: String, val title: String, var artist: String) {
        val songs = ArrayList<Song>()
        var attempts = 0
        /** #247: pedido do download: prioridade maxima e timeout curto. */
        var fast: Boolean = false
        /** #259: o download pediu re-busca mesmo com album no cache (refresh forcado). */
        var force: Boolean = false
        /** #247: quem espera o resultado (fetchAlbumForOffline). */
        val waiters = ArrayList<CompletableDeferred<Boolean>>()
        /** MBID já conhecido (cache ou busca já feita): pula a busca da release. */
        var releaseId: String? = null
        /** Faixas que o Sobre/menu pediu com urgência enquanto o álbum buscava. */
        val urgentSongs = ArrayList<Song>()
        /** Lookup direto pelo MBID já falhou e a busca já foi o plano B. */
        var searchedAfterKnownId = false
    }

    /** Os créditos de álbum já consultados (pela chave = título normalizado). */
    private val albumCache = object : LinkedHashMap<String, AlbumCredits>(0, 0.75f, true) {}

    /** #247: chaves de albuns baixados; nao saem do cache em memoria. */
    private val pinned = HashSet<String>()

    /** Álbuns que o MusicBrainz não tem (chave -> quando soube): sem re-buscar a cada abertura. */
    private val missingAlbums = HashMap<String, Long>()

    /** Completude já re-buscada nesta sessão: não repetir a cada abertura. */
    private val refreshedAlbums = HashSet<String>()

    /** Quando cada faixa consultada voltou sem créditos (videoId -> instante). */
    private val emptyCreditsAt = HashMap<String, Long>()

    private val _updates = MutableStateFlow(0L)

    /** Muda a cada faixa/álbum consultado; a folha observa e relê o cache. */
    val updates: StateFlow<Long> = _updates.asStateFlow()

    private val queue = ArrayDeque<Song>()
    private val queued = HashSet<String>()
    private var urgent: Song? = null
    private val albumRequests = LinkedHashMap<String, AlbumRequest>()
    private val foregroundAlbums = ArrayDeque<String>()
    private val backgroundAlbums = ArrayDeque<String>()
    private val downloadAlbums = ArrayDeque<String>()
    private var activeId: String? = null
    private var activeAlbumKey: String? = null
    private val lock = Any()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val requestMutex = Mutex()
    private var lastRequestAt = 0L

    /** Até quando o servidor pediu para esperar (503 com Retry-After). */
    private var busyUntilMs = 0L

    /** Onde o cache em disco mora (#157); null até [installCacheDir]. */
    @Volatile private var diskDirOf: (() -> File)? = null
    @Volatile private var diskFile: File? = null
    private var saveJob: kotlinx.coroutines.Job? = null
    @Volatile private var diskLoaded = false
    @Volatile private var savePending = false

    private class Job(val tier: Int, val song: Song?, val album: AlbumRequest?)

    /** Como terminou o pedido de um álbum (ver [fetchAlbum]). */
    private enum class AlbumOutcome { DONE, NOT_FOUND, FAILED }

    /** Pedido interrompido entre dois pedidos por outro de prioridade maior. */
    private class Preempted : Exception()

    init {
        scope.launch { runWorker() }
    }

    /** Os créditos já consultados desta faixa; null = ainda não consultado. */
    fun cached(videoId: String): List<SongCredit>? {
        val credits = synchronized(cache) { cache[videoId] } ?: return null
        if (credits.isNotEmpty()) return credits
        val at = synchronized(lock) { emptyCreditsAt[videoId] } ?: return credits
        if (System.currentTimeMillis() - at < EMPTY_CREDITS_TTL_MS) return credits
        // Revalida sob o lock: uma publicação fresca no meio do caminho
        // não pode ser apagada pela expiração do vazio velho.
        synchronized(lock) {
            if (emptyCreditsAt[videoId] == at) {
                emptyCreditsAt.remove(videoId)
                synchronized(cache) {
                    if (cache[videoId]?.isEmpty() == true) cache.remove(videoId)
                }
            }
        }
        return cached(videoId)
    }

    /**
     * #163 (item 21): o álbum do cache pela chave nova (título + artista) e,
     * para o que veio do disco com a chave antiga (só o título), pela chave
     * antiga quando o artista bate. O título sozinho juntava dois "Greatest
     * Hits" de artistas diferentes.
     */
    private fun albumFor(albumTitle: String, artist: String): AlbumCredits? {
        val title = albumTitle.trim()
        if (title.isEmpty()) return null
        val lead = primaryArtist(artist)
        val key = if (lead.isEmpty()) fold(title) else albumKey(title, lead)
        return synchronized(albumCache) {
            albumCache[key]?.let { return it }
            val legacy = albumCache[fold(title)]
            if (legacy != null &&
                (lead.isEmpty() || artistMatches(listOf(lead), legacy.artist))
            ) {
                return legacy
            }
            val prefix = fold(title) + "|"
            albumCache.entries.firstOrNull { (k, v) ->
                k.startsWith(prefix) && artistMatches(listOf(lead), v.artist)
            }?.value
        }
    }

    /**
     * #151: genero do album consultado (o principal da release-group); null se nao chegou ou nao tem.
     * #180: so a primeira letra sobe ("electropop" -> "Electropop", "k-pop" -> "K-pop"); o resto fica como veio do MusicBrainz, nao e Title Case ("uk garage" -> "Uk garage").
     */
    fun albumGenre(albumTitle: String, artist: String): String? =
        albumInfoFor(albumTitle, artist)?.genre?.replaceFirstChar { it.titlecase(Locale.ROOT) }

    /**
     * #275: o registro do álbum para exibir: a chave exata e, quando ela não
     * tem nada, o álbum mais recente do cache do MESMO artista cujo título
     * contém (ou está contido no) procurado. É o que faz um "EP"/"PA" colado,
     * ou um título editado antes e restaurado depois, não esconderem o gênero,
     * a data e o ℗ já guardados. Não é usado para decidir se busca: lá vale a
     * chave exata, para não deixar de pedir dados novos.
     */
    private fun albumInfoFor(albumTitle: String, artist: String): AlbumCredits? {
        albumFor(albumTitle, artist)?.let { return it }
        val want = fold(albumTitle)
        val lead = fold(primaryArtist(artist))
        if (want.length < 4 || lead.isEmpty()) return null
        synchronized(albumCache) {
            return albumCache.entries
                .toList()
                .asReversed()
                .firstOrNull { (key, _) ->
                    val bar = key.indexOf('|')
                    if (bar <= 0) return@firstOrNull false
                    val title = key.substring(0, bar)
                    val entryLead = key.substring(bar + 1)
                    entryLead == lead &&
                        title.length >= 4 &&
                        (title.contains(want) || want.contains(title))
                }
                ?.value
        }
    }

    /**
     * #163 (item 22): a linha de selo do pé da página ("℗ 2024 Selo"), do mesmo
     * pedido do álbum que já traz o selo para Fontes. Null enquanto não chegou
     * ou quando a release não tem selo.
     */
    /** O selo (label) da release, cru, para guardar junto do download. */
    fun albumLabel(albumTitle: String, artist: String): String? =
        albumInfoFor(albumTitle, artist)?.labels
            ?.firstOrNull { it.isNotBlank() && !isNoLabelPlaceholder(it) }
            ?.trim()

    fun albumCopyright(albumTitle: String, artist: String): String? {
        val album = albumInfoFor(albumTitle, artist) ?: return null
        val names = listOfNotNull(album.copyright) + album.labels
        val holder = names
            .firstOrNull { name -> name.trim().let { it.isNotEmpty() && !isNoLabelPlaceholder(it) } }
            ?.trim()
        val year = yearOf(album.copyrightYear) ?: yearOf(album.year)
        if (holder != null) {
            val marked = if (holder.startsWith("℗")) holder else "℗ $holder"
            return if (year != null) "℗ $year ${marked.removePrefix("℗").trim()}" else marked
        }
        // #222: "[no label]" é o selo "sem selo" do MusicBrainz, não é nome
        // de gravadora. Sobra só o ano ("℗ 2024") e, sem ano, nada.
        if (names.none { isNoLabelPlaceholder(it) }) return null
        return year?.let { "℗ $it" }
    }

    /**
     * #181: a data de lançamento do álbum como o MusicBrainz a guarda:
     * "2016-05-20" (dia, mês e ano), "2016-05" (mês e ano) ou "2016" (só o
     * ano). Null enquanto não chegou ou quando a release não traz data. Quem
     * escreve por extenso é a tela (DetailScreen, albumReleaseDateText).
     */
    fun albumReleaseDate(albumTitle: String, artist: String): String? {
        val date = albumInfoFor(albumTitle, artist)?.date?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        val year = date.take(4)
        return date.takeIf { year.length == 4 && year.all(Char::isDigit) }
    }

    private fun bump() {
        _updates.value = _updates.value + 1
        scheduleDiskSave()
    }

    // ---- O cache em disco (#157) ----------------------------------------------

    /**
     * O cache sobrevive ao app: chamar uma vez com o cacheDir. Na abertura
     * seguinte, o gênero do álbum e os créditos da faixa já consultados
     * aparecem na hora, sem repetir a consulta ao MusicBrainz.
     */
    fun installCacheDir(directoryOf: () -> File) {
        if (diskDirOf != null) return
        diskDirOf = directoryOf
        scope.launch { loadDisk() }
    }

    private fun loadDisk() {
        try {
            loadDiskIntoCache()
        } finally {
            diskLoaded = true
        }
        if (savePending) {
            savePending = false
            scheduleDiskSave()
        }
    }

    private fun loadDiskIntoCache() {
        val directory = runCatching { diskDirOf?.invoke() }.getOrNull() ?: return
        val file = File(directory, DISK_FILE)
        diskFile = file
        if (!file.exists()) return
        val root = runCatching {
            Json.parseToJsonElement(file.readText()) as? JsonObject
        }.getOrNull() ?: return
        val version = root.int("version")
        // #259: aceita qualquer versão conhecida (1..DISK_VERSION); um bump de
        // versão não pode jogar fora gênero/data/℗ que já estavam gravados.
        if (version == null || version > DISK_VERSION) return
        // Créditos por faixa de formato antigo podem ser da gravação padrão
        // casada numa faixa variante ("take 2 on piano" com bateria): só o
        // formato atual entra, o resto é consultado de novo com a versão na
        // identidade. Álbum (gênero/data/℗) continua entrando de qualquer
        // versão conhecida, e o casamento dentro dele já respeita a versão.
        if (version == DISK_VERSION) {
            (root["tracks"] as? JsonObject)?.forEach { (videoId, value) ->
                // Vazio não entra do disco: a gravação pode ter ganhado
                // créditos desde a última sessão; re-consulta uma vez.
                if (value is JsonArray && value.isNotEmpty() && !cachedContains(videoId)) {
                    val credits = songCreditsOf(value)
                    if (credits.isNotEmpty()) {
                        synchronized(cache) { cache[videoId] = credits }
                    }
                }
            }
        }
        (root["pinned"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }?.let { keys ->
            synchronized(albumCache) { pinned.addAll(keys) }
        }
        (root["albums"] as? JsonObject)?.forEach { (key, value) ->
            val album = value as? JsonObject ?: return@forEach
            val artist = album.str("artist").orEmpty()
            // #163: a chave antiga era só o título; migra para título + artista.
            val migrated = if (key.contains("|") || artist.isBlank()) key else albumKey(key, artist)
            // #270: registro antigo sem gênero/data/℗ não é definitivo; ignora
            // para o álbum ser buscado de novo (o parcial não fica no cache).
            // Formato anterior ao atual não guardava a desambiguação das
            // faixas: gênero/data/℗ entram, as faixas não — sem a versão, o
            // casamento dentro do álbum pode entregar a variante como padrão
            // e o álbum completo nunca seria rebuscado.
            val parsed = albumCreditsOf(album)
            // Álbum incompleto (sem gênero/data/℗) fica: as faixas dele já
            // dão os créditos na abertura, e a completude é re-buscada em
            // segundo plano pelo MBID guardado. Jogar fora aqui fazia toda
            // abertura pagar busca + lookup de novo atrás da fila.
            val loaded = if (version == DISK_VERSION) parsed else parsed.withoutTracks()
            synchronized(albumCache) {
                val current = albumCache[migrated]
                if (!(migrated in pinned && current != null) &&
                    (current == null || current.tracks.isEmpty())
                ) {
                    // Esqueleto do iTunes que chegou antes da carga não
                    // perde gênero/data/℗ para o registro do disco.
                    albumCache[migrated] = if (current != null && loaded.tracks.isNotEmpty()) {
                        mergedWithItunes(
                            loaded,
                            ItunesAlbum(
                                current.genre,
                                current.date,
                                current.copyright,
                                current.copyrightYear,
                            ),
                        ) ?: loaded
                    } else {
                        loaded
                    }
                    trimAlbumCacheLocked()
                }
            }
        }
        (root["missingAlbums"] as? JsonObject)?.forEach { (key, value) ->
            val at = (value as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: return@forEach
            if (System.currentTimeMillis() - at < MISSING_ALBUM_TTL_MS) {
                synchronized(lock) { missingAlbums[key] = at }
            }
        }
        // Avisa quem já está na tela sem agendar outra gravação do mesmo arquivo.
        _updates.value = _updates.value + 1
    }

    private fun scheduleDiskSave() {
        if (!diskLoaded) {
            savePending = true
            return
        }
        if (diskFile == null) return
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(DISK_SAVE_DELAY_MS)
            saveDisk()
        }
    }

    private fun albumJson(album: AlbumCredits): JsonObject = buildJsonObject {
        put("version", DISK_VERSION)
        put("artist", album.artist)
        album.releaseId?.let { put("releaseId", it) }
        album.genre?.let { put("genre", it) }
        album.year?.let { put("year", it) }
        album.date?.let { put("date", it) }
        if (album.labels.isNotEmpty()) {
            putJsonArray("labels") { album.labels.forEach { add(it) } }
        }
        album.copyright?.let { put("copyright", it) }
        album.copyrightYear?.let { put("copyrightYear", it) }
        putJsonArray("tracks") {
            album.tracks.forEach { track ->
                add(buildJsonObject {
                    put("title", track.title)
                    put("artist", track.artist)
                    if (track.version.isNotBlank()) put("version", track.version)
                    put("credits", songCreditsJson(track.credits))
                })
            }
        }
    }

    private fun albumCreditsOf(album: JsonObject): AlbumCredits {
        val tracks = (album["tracks"] as? JsonArray)?.mapNotNull { entry ->
            val track = entry as? JsonObject ?: return@mapNotNull null
            AlbumTrack(
                title = track.str("title").orEmpty(),
                artist = track.str("artist").orEmpty(),
                credits = songCreditsOf(track["credits"]),
                version = track.str("version").orEmpty(),
            )
        }.orEmpty()
        val labels = (album["labels"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            .orEmpty()
        return AlbumCredits(
            artist = album.str("artist").orEmpty(),
            tracks = tracks,
            genre = album.str("genre"),
            labels = labels,
            copyright = album.str("copyright"),
            copyrightYear = album.str("copyrightYear"),
            year = album.str("year"),
            date = album.str("date"),
            releaseId = album.str("releaseId"),
        )
    }

    /** O álbum sem as faixas: gênero/data/℗ ficam, os créditos são rebuscados. */
    private fun AlbumCredits.withoutTracks(): AlbumCredits = AlbumCredits(
        artist = artist,
        tracks = emptyList(),
        genre = genre,
        labels = labels,
        copyright = copyright,
        copyrightYear = copyrightYear,
        year = year,
        date = date,
        releaseId = releaseId,
    )

    private fun saveDisk() {
        if (!diskLoaded) {
            savePending = true
            return
        }
        val file = diskFile ?: return
        val tracks = synchronized(cache) { cache.toMap() }
        val albums = synchronized(albumCache) { albumCache.toMap() }
        val pinnedKeys = synchronized(albumCache) { pinned.toList() }
        val missing = synchronized(lock) {
            val now = System.currentTimeMillis()
            missingAlbums.entries.removeAll { now - it.value >= MISSING_ALBUM_TTL_MS }
            missingAlbums.toMap()
        }
        runCatching {
            val root = buildJsonObject {
                put("version", DISK_VERSION)
                putJsonArray("pinned") { pinnedKeys.forEach { add(it) } }
                putJsonObject("tracks") {
                    tracks.forEach { (videoId, credits) ->
                        if (credits.isNotEmpty()) put(videoId, songCreditsJson(credits))
                    }
                }
                putJsonObject("albums") {
                    albums.forEach { (key, album) -> put(key, albumJson(album)) }
                }
                putJsonObject("missingAlbums") {
                    missing.forEach { (key, at) -> put(key, at) }
                }
            }
            file.parentFile?.mkdirs()
            val temporary = File(file.parentFile, file.name + ".tmp")
            temporary.writeText(root.toString())
            if (!temporary.renameTo(file)) {
                file.writeText(root.toString())
                temporary.delete()
            }
        }
    }

    private fun saveDiskNow() {
        saveJob?.cancel()
        if (!diskLoaded) {
            savePending = true
            return
        }
        if (diskFile == null) return
        saveDisk()
    }

    /** #247: o JSON do album para guardar junto do download; null se nao ha nada. */
    fun albumSnapshotJson(albumTitle: String, artist: String): String? {
        val album = albumFor(albumTitle, artist) ?: return null
        return runCatching { albumJson(album).toString() }.getOrNull()
    }

    /**
     * #247: devolve ao cache um album guardado com o download, ja fixado:
     * genero, data, ℗ e creditos das faixas abrem sem rede.
     */
    fun restoreOfflineAlbum(
        albumTitle: String,
        artist: String,
        snapshotJson: String,
        songs: List<Song> = emptyList(),
    ) {
        val title = albumTitle.trim()
        val lead = primaryArtist(artist)
        if (title.isEmpty() || lead.isEmpty() || snapshotJson.isBlank()) return
        val obj = runCatching {
            Json.parseToJsonElement(snapshotJson) as? JsonObject
        }.getOrNull() ?: return
        // Snapshot de formato antigo não guardava a desambiguação das faixas:
        // gênero/data/℗ voltam, os créditos são rebuscados — e nunca
        // regridem um álbum atual que já tem as faixas com versão.
        val parsed = albumCreditsOf(obj)
        val album = if (obj.int("version") == DISK_VERSION) parsed else parsed.withoutTracks()
        val key = albumKey(title, lead)
        val merged = synchronized(albumCache) {
            val current = albumCache[key]
            val next = if (current == null) {
                album
            } else {
                AlbumCredits(
                    artist = album.artist.ifBlank { current.artist },
                    tracks = album.tracks.ifEmpty { current.tracks },
                    genre = album.genre?.takeIf { it.isNotBlank() } ?: current.genre,
                    labels = album.labels.ifEmpty { current.labels },
                    year = album.year ?: current.year,
                    date = completedReleaseDate(album.date, current.date) ?: current.date,
                    copyright = album.copyright?.takeIf { it.isNotBlank() } ?: current.copyright,
                    copyrightYear = album.copyrightYear ?: current.copyrightYear,
                    releaseId = album.releaseId ?: current.releaseId,
                )
            }
            pinned.add(key)
            albumCache[key] = next
            trimAlbumCacheLocked()
            next
        }
        if (songs.isNotEmpty() && merged.tracks.isNotEmpty()) {
            assignFromAlbum(merged, songs.filter { eligible(it) })
        }
        _updates.value = _updates.value + 1
    }

    private fun songCreditsJson(credits: List<SongCredit>): JsonArray = buildJsonArray {
        credits.forEach { credit ->
            add(buildJsonObject {
                put("role", credit.role)
                putJsonArray("names") { credit.names.forEach { add(it) } }
            })
        }
    }

    private fun songCreditsOf(element: JsonElement?): List<SongCredit> =
        (element as? JsonArray)?.mapNotNull { entry ->
            val obj = entry as? JsonObject ?: return@mapNotNull null
            val role = obj.str("role") ?: return@mapNotNull null
            val names = (obj["names"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                .orEmpty()
            SongCredit(role, names)
        }.orEmpty()

    private fun cachedContains(videoId: String): Boolean = cached(videoId) != null

    private fun albumCacheHas(key: String): Boolean =
        synchronized(albumCache) { albumCache[key]?.isComplete() == true }

    /** #247: tira do cache em memoria os mais antigos que nao sao de album baixado. */
    private fun trimAlbumCacheLocked() {
        if (albumCache.size <= ALBUM_CACHE_LIMIT) return
        val iterator = albumCache.entries.iterator()
        while (iterator.hasNext() && albumCache.size > ALBUM_CACHE_LIMIT) {
            val entry = iterator.next()
            if (entry.key in pinned) continue
            iterator.remove()
        }
    }

    /** #163: a chave do álbum é o título dobrado + o artista principal dobrado. */
    private fun albumKey(albumTitle: String, artist: String): String =
        fold(albumTitle) + "|" + fold(primaryArtist(artist))

    // Faixa do aparelho casa por título e artista como qualquer outra:
    // os créditos do Sobre não dependem de id do catálogo.
    private fun eligible(song: Song): Boolean =
        song.videoId.isNotBlank() && song.title.isNotBlank()

    private fun songArtists(song: Song): List<String> =
        (song.artists.map { it.name } + song.artist).map { it.trim() }.filter { it.isNotEmpty() }

    /** Enfileira as faixas na ordem recebida (a tracklist do álbum, as primeiras primeiro). */
    fun prefetch(songs: List<Song>) {
        synchronized(lock) { songs.forEach { enqueueTrackLocked(it) } }
        wake.trySend(Unit)
    }

    private fun enqueueTrackLocked(song: Song) {
        if (!eligible(song)) return
        if (cachedContains(song.videoId)) return
        if (song.videoId == activeId) return
        if (urgent?.videoId == song.videoId) return
        if (!queued.add(song.videoId)) return
        if (queue.size >= MAX_QUEUE) {
            queued.remove(song.videoId)
            return
        }
        queue.addLast(song)
    }

    /** O álbum foi procurado e não está lá, e o "não" ainda vale. */
    private fun albumMissing(key: String): Boolean = synchronized(lock) {
        val at = missingAlbums[key] ?: return@synchronized false
        if (System.currentTimeMillis() - at < MISSING_ALBUM_TTL_MS) {
            true
        } else {
            missingAlbums.remove(key)
            false
        }
    }

    private fun markAlbumMissing(key: String) {
        synchronized(lock) { missingAlbums[key] = System.currentTimeMillis() }
        scheduleDiskSave()
    }

    /**
     * #150: pede o álbum inteiro pelo título e artista — uma release, todas as
     * faixas, com o selo, em duas consultas. [songs] pode vir vazio (o álbum
     * acabou de abrir e a tracklist ainda não chegou): as faixas entram no
     * pedido quando chegarem, e são ligadas aos créditos na hora.
     */
    fun prefetchAlbum(albumTitle: String, artist: String, songs: List<Song> = emptyList()) {
        val title = albumTitle.trim()
        val lead = primaryArtist(artist)
        if (title.isEmpty() || lead.isEmpty()) {
            if (songs.isNotEmpty()) prefetch(songs)
            return
        }
        val key = albumKey(title, lead)
        val album = albumFor(title, lead)
        if (album != null && album.tracks.isNotEmpty()) {
            // Créditos já na mão (memória ou disco): distribui agora, sem
            // rede. Se faltar gênero/data/℗, a completude é re-buscada em
            // segundo plano — pelo MBID guardado, um lookup só — sem segurar
            // a página nem o Sobre atrás dela.
            val unmatched = assignFromAlbum(album, songs.filter { eligible(it) })
            if (unmatched.isNotEmpty()) prefetch(unmatched)
            scheduleItunesFallback(key, title, lead)
            if (!album.isComplete()) enqueueAlbumRefresh(key, title, lead, album.releaseId)
            return
        }
        if (albumMissing(key)) {
            // O MusicBrainz já disse que não tem este álbum: nada de repetir
            // a busca a cada abertura; as faixas vão pela busca individual.
            if (songs.isNotEmpty()) prefetch(songs)
            scheduleItunesFallback(key, title, lead)
            return
        }
        val want = songs.filter { eligible(it) && !cachedContains(it.videoId) }
        synchronized(lock) {
            val existing = albumRequests[key]
            if (existing != null) {
                for (song in want) {
                    if (existing.songs.none { it.videoId == song.videoId }) existing.songs.add(song)
                }
                if (existing.releaseId == null) existing.releaseId = album?.releaseId
                if (activeAlbumKey != key && !existing.fast) {
                    // A pagina sabe o artista certo melhor que o card: corrige antes de rodar.
                    if (want.isNotEmpty()) existing.artist = lead
                    backgroundAlbums.remove(key)
                    foregroundAlbums.remove(key)
                    foregroundAlbums.addFirst(key)
                }
            } else {
                val request = AlbumRequest(key, title, lead)
                request.songs.addAll(want)
                request.releaseId = album?.releaseId
                albumRequests[key] = request
                backgroundAlbums.remove(key)
                foregroundAlbums.remove(key)
                foregroundAlbums.addFirst(key)
            }
        }
        wake.trySend(Unit)
    }

    /** Re-busca de completude em segundo plano: atrás de tudo que é da tela. */
    private fun enqueueAlbumRefresh(key: String, title: String, lead: String, releaseId: String?) {
        var added = false
        synchronized(lock) {
            if (!refreshedAlbums.add(key)) return
            val existing = albumRequests[key]
            if (existing != null) {
                if (existing.releaseId == null) existing.releaseId = releaseId
            } else if (activeAlbumKey != key) {
                val request = AlbumRequest(key, title, lead)
                request.releaseId = releaseId
                albumRequests[key] = request
                backgroundAlbums.addLast(key)
                added = true
            }
        }
        if (added) wake.trySend(Unit)
    }

    /**
     * #150: os álbuns dos cards visíveis da Início e da biblioteca entram numa
     * fila de fundo, atrás de tudo o que é da tela aberta. São pares
     * título → artista; o que já está no cache ou pedido é pulado.
     */
    fun prefetchAlbums(albums: List<Pair<String, String>>) {
        var added = false
        synchronized(lock) {
            for ((rawTitle, rawArtist) in albums) {
                val title = rawTitle.trim()
                val lead = primaryArtist(rawArtist)
                if (title.isEmpty() || lead.isEmpty()) continue
                val key = albumKey(title, lead)
                if (albumRequests.containsKey(key)) continue
                if (albumMissing(key)) continue
                val cachedAlbum = albumFor(title, lead)
                if (cachedAlbum?.isComplete() == true) continue
                // Incompleto com faixas: completude uma vez por sessão,
                // igual ao refresh da página aberta.
                if (cachedAlbum != null && cachedAlbum.tracks.isNotEmpty() &&
                    !refreshedAlbums.add(key)
                ) {
                    continue
                }
                if (activeAlbumKey == key) continue
                if (backgroundAlbums.contains(key) || foregroundAlbums.contains(key)) continue
                if (albumRequests.size >= MAX_BACKGROUND_ALBUMS) break
                val request = AlbumRequest(key, title, lead)
                request.releaseId = cachedAlbum?.releaseId
                albumRequests[key] = request
                backgroundAlbums.addLast(key)
                added = true
            }
        }
        if (added) wake.trySend(Unit)
    }

    /** Põe a faixa na frente da fila (a que está tocando, o menu ou a folha). */
    fun prefetchFirst(song: Song) {
        if (!eligible(song)) return
        if (cachedContains(song.videoId)) return
        // #150: se o álbum desta faixa já foi pré-carregado, ela fica pronta agora,
        // sem nenhuma consulta.
        val albumTitle = song.albumName?.trim().orEmpty()
        var albumTracksCached = false
        if (albumTitle.isNotEmpty()) {
            val album = albumFor(albumTitle, song.artist)?.takeIf { it.tracks.isNotEmpty() }
            if (album != null) {
                albumTracksCached = true
                val track = matchAlbumTrack(song, album)
                if (track != null && track.credits.isNotEmpty()) {
                    publish(song.videoId, track.credits)
                    return
                }
            }
        }
        synchronized(lock) {
            if (cachedContains(song.videoId)) return
            if (urgent?.videoId == song.videoId) return
            if (activeId == song.videoId) return
            // O álbum desta faixa já está sendo buscado (toque no card): a
            // faixa entra nesse pedido e ele sobe para a frente, em vez de
            // uma segunda busca da mesma gravação disputar a fila de
            // 1 consulta/s com o lookup do álbum. Se o álbum não casar a
            // faixa, ela volta como urgente ao terminar (finishAlbum).
            val albumRequest = if (albumTitle.isNotEmpty() && !albumTracksCached) {
                val prefix = fold(albumTitle) + "|"
                albumRequests.entries.firstOrNull {
                    it.key.startsWith(prefix) &&
                        artistMatches(songArtists(song), it.value.artist)
                }?.value
            } else {
                null
            }
            if (albumRequest != null) {
                if (albumRequest.songs.none { it.videoId == song.videoId }) {
                    albumRequest.songs.add(song)
                }
                if (albumRequest.urgentSongs.none { it.videoId == song.videoId }) {
                    albumRequest.urgentSongs.add(song)
                }
                if (activeAlbumKey != albumRequest.key && !albumRequest.fast) {
                    backgroundAlbums.remove(albumRequest.key)
                    foregroundAlbums.remove(albumRequest.key)
                    foregroundAlbums.addFirst(albumRequest.key)
                }
            } else {
                if (queued.remove(song.videoId)) queue.removeAll { it.videoId == song.videoId }
                urgent = song
            }
        }
        wake.trySend(Unit)
    }

    private fun publish(videoId: String, credits: List<SongCredit>) {
        synchronized(cache) { cache[videoId] = credits }
        synchronized(lock) {
            if (credits.isEmpty()) {
                emptyCreditsAt[videoId] = System.currentTimeMillis()
            } else {
                emptyCreditsAt.remove(videoId)
            }
        }
        bump()
    }

    private fun hasHigherPriority(tier: Int): Boolean = synchronized(lock) {
        when (tier) {
            TIER_DOWNLOAD -> false
            // A faixa do Sobre/menu é o que está na tela: o álbum cede entre
            // um pedido e outro (e retoma pelo MBID, sem repetir a busca).
            TIER_ALBUM -> downloadAlbums.isNotEmpty() || urgent != null
            TIER_URGENT -> downloadAlbums.isNotEmpty()
            TIER_TRACK -> downloadAlbums.isNotEmpty() || foregroundAlbums.isNotEmpty() || urgent != null
            else -> downloadAlbums.isNotEmpty() || foregroundAlbums.isNotEmpty() || urgent != null || queue.isNotEmpty()
        }
    }

    /** Pedido de álbum descartado sem rodar: a faixa urgente dele não pode sumir junto. */
    private fun rescueUrgentLocked(request: AlbumRequest) {
        val pending = request.urgentSongs.filter { !cachedContains(it.videoId) }
        if (pending.isEmpty()) return
        val first = pending.first()
        if (urgent == null && activeId != first.videoId) {
            urgent = first
            pending.drop(1).forEach { enqueueTrackLocked(it) }
        } else {
            pending.forEach { enqueueTrackLocked(it) }
        }
    }

    private fun nextJob(): Job? = synchronized(lock) {
        while (downloadAlbums.isNotEmpty()) {
            val downloadKey = downloadAlbums.removeFirst()
            val request = albumRequests[downloadKey] ?: continue
            if (albumCacheHas(downloadKey) && !request.force) {
                albumRequests.remove(downloadKey)
                request.waiters.forEach { it.complete(true) }
                request.waiters.clear()
                rescueUrgentLocked(request)
                continue
            }
            activeAlbumKey = downloadKey
            return@synchronized Job(TIER_DOWNLOAD, null, request)
        }
        val pendingUrgent = urgent
        if (pendingUrgent != null) {
            urgent = null
            activeId = pendingUrgent.videoId
            Job(TIER_URGENT, pendingUrgent, null)
        } else {
            var job: Job? = null
            while (job == null && foregroundAlbums.isNotEmpty()) {
                val key = foregroundAlbums.removeFirst()
                val request = albumRequests[key]
                if (request != null && (!albumCacheHas(key) || request.force)) {
                    activeAlbumKey = key
                    job = Job(TIER_ALBUM, null, request)
                } else if (request != null) {
                    albumRequests.remove(key)
                    request.waiters.forEach { it.complete(true) }
                    request.waiters.clear()
                    rescueUrgentLocked(request)
                }
            }
            if (job == null) {
                val nextSong = queue.removeFirstOrNull()
                if (nextSong != null) {
                    queued.remove(nextSong.videoId)
                    activeId = nextSong.videoId
                    job = Job(TIER_TRACK, nextSong, null)
                }
            }
            if (job == null) {
                while (job == null && backgroundAlbums.isNotEmpty()) {
                    val key = backgroundAlbums.removeFirst()
                    val request = albumRequests[key]
                    if (request != null && (!albumCacheHas(key) || request.force)) {
                        activeAlbumKey = key
                        job = Job(TIER_BACKGROUND, null, request)
                    } else if (request != null) {
                        albumRequests.remove(key)
                        request.waiters.forEach { it.complete(true) }
                        request.waiters.clear()
                        rescueUrgentLocked(request)
                    }
                }
            }
            job
        }
    }

    private suspend fun runWorker() {
        while (true) {
            val job = nextJob()
            if (job == null) {
                wake.receive()
                continue
            }
            var preempted = false
            var outcome: AlbumOutcome? = null
            try {
                val song = job.song
                val album = job.album
                if (song != null) {
                    fetch(song, job.tier)
                } else if (album != null) {
                    outcome = fetchAlbum(album, job.tier)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Preempted) {
                preempted = true
            } catch (e: Exception) {
                outcome = AlbumOutcome.FAILED
            }
            synchronized(lock) {
                val song = job.song
                if (song != null && activeId == song.videoId) activeId = null
                val album = job.album
                if (album != null && activeAlbumKey == album.key) activeAlbumKey = null
            }
            if (preempted) {
                requeue(job)
            } else {
                val album = job.album
                val result = outcome
                if (album != null && result != null) finishAlbum(album, result, job.tier)
            }
        }
    }

    private fun requeue(job: Job) = synchronized(lock) {
        val song = job.song
        val album = job.album
        if (song != null) {
            if (job.tier == TIER_URGENT && urgent == null && activeId != song.videoId &&
                !cachedContains(song.videoId)
            ) {
                // Interrompida por download, a faixa do Sobre volta urgente,
                // não para o fim da fila comum.
                urgent = song
            } else if (!cachedContains(song.videoId) && !queued.contains(song.videoId) &&
                urgent?.videoId != song.videoId
            ) {
                queued.add(song.videoId)
                queue.addFirst(song)
            }
        } else if (album != null) {
            if (albumCacheHas(album.key) && !album.force) {
                // Completou durante a interrupção: o pedido sai de vez, sem
                // ficar órfão contando para os tetos da fila.
                albumRequests.remove(album.key)
                album.waiters.forEach { it.complete(true) }
                album.waiters.clear()
                rescueUrgentLocked(album)
            } else if (albumRequests.containsKey(album.key)) {
                val deque = when (job.tier) {
                    TIER_DOWNLOAD -> downloadAlbums
                    TIER_ALBUM -> foregroundAlbums
                    else -> backgroundAlbums
                }
                deque.remove(album.key)
                deque.addFirst(album.key)
            }
        }
    }

    /**
     * Terminou o pedido do álbum: distribui as faixas que casaram e, nas outras,
     * cai para a busca por faixa. Isso só quando a release não foi achada: com o
     * servidor ocupado ou a rede fora, espalhar dezenas de buscas que vão falhar
     * só atrasaria tudo, então o álbum volta para a fila mais tarde.
     */
    private fun finishAlbum(request: AlbumRequest, outcome: AlbumOutcome, tier: Int) {
        val album = if (outcome == AlbumOutcome.DONE) {
            synchronized(albumCache) { albumCache[request.key]?.takeIf { it.tracks.isNotEmpty() } }
        } else {
            null
        }
        var songs: List<Song> = emptyList()
        var waiters: List<CompletableDeferred<Boolean>> = emptyList()
        synchronized(lock) {
            albumRequests.remove(request.key)
            songs = request.songs.toList()
            waiters = ArrayList(request.waiters)
            request.waiters.clear()
        }
        val answered = outcome != AlbumOutcome.FAILED
        waiters.forEach { it.complete(answered) }
        if (outcome == AlbumOutcome.NOT_FOUND && request.releaseId == null) {
            markAlbumMissing(request.key)
        }
        if (outcome == AlbumOutcome.DONE) {
            synchronized(lock) { missingAlbums.remove(request.key) }
        }
        if (outcome != AlbumOutcome.DONE) {
            scheduleItunesFallback(request.key, request.title, request.artist)
        }
        // Faixa que o Sobre pediu durante a busca do álbum não volta para o
        // fim da fila: sem casamento no álbum, ela é a próxima urgente.
        val urgentIds = request.urgentSongs.map { it.videoId }.toSet()
        fun dispatch(list: List<Song>) {
            val (urgentSongs, rest) = list.partition { it.videoId in urgentIds }
            if (rest.isNotEmpty()) prefetch(rest)
            // Uma vaga urgente só: a primeira fura a fila, as outras entram nela.
            urgentSongs.drop(1).takeIf { it.isNotEmpty() }?.let { prefetch(it) }
            urgentSongs.firstOrNull()?.let { prefetchFirst(it) }
        }
        if (album != null) {
            val unmatched = assignFromAlbum(album, songs.filter { eligible(it) })
            if (unmatched.isNotEmpty()) dispatch(unmatched)
            return
        }
        when (outcome) {
            AlbumOutcome.NOT_FOUND, AlbumOutcome.DONE -> if (songs.isNotEmpty()) dispatch(songs)
            AlbumOutcome.FAILED -> retryAlbumLater(request, tier)
        }
    }

    /** O servidor/rede falhou: o pedido volta para a frente da fila, com teto de tentativas. */
    private fun retryAlbumLater(request: AlbumRequest, tier: Int) {
        synchronized(lock) {
            if (albumCacheHas(request.key) && !request.force) {
                rescueUrgentLocked(request)
                return
            }
            if (request.attempts >= MAX_ALBUM_ATTEMPTS) {
                rescueUrgentLocked(request)
                return
            }
            request.attempts++
            albumRequests[request.key] = request
            val deque = when (tier) {
                TIER_DOWNLOAD -> downloadAlbums
                TIER_ALBUM -> foregroundAlbums
                else -> backgroundAlbums
            }
            deque.remove(request.key)
            deque.addFirst(request.key)
        }
        wake.trySend(Unit)
    }

    /** Casa as faixas do app com as da release e guarda os créditos por videoId. */
    private fun assignFromAlbum(album: AlbumCredits, songs: List<Song>): List<Song> {
        val unmatched = ArrayList<Song>()
        val matched = ArrayList<Pair<String, List<SongCredit>>>()
        for (song in songs) {
            if (cachedContains(song.videoId)) continue
            val track = matchAlbumTrack(song, album)
            if (track == null || track.credits.isEmpty()) {
                unmatched += song
            } else {
                matched += song.videoId to track.credits
            }
        }
        if (matched.isNotEmpty()) {
            synchronized(cache) { for ((videoId, credits) in matched) cache[videoId] = credits }
            synchronized(lock) { matched.forEach { emptyCreditsAt.remove(it.first) } }
            bump()
        }
        return unmatched
    }

    private fun matchAlbumTrack(song: Song, album: AlbumCredits): AlbumTrack? {
        val ours = songArtists(song)
        if (album.artist.isNotBlank() && ours.isNotEmpty() && !artistMatches(ours, album.artist)) return null
        val ourVersion = versionMarkers(song.title)
        // Título casa e a versão é compatível: a faixa variante não recebe os
        // créditos da padrão da mesma release, e a padrão prefere a padrão
        // quando a release traz as duas.
        return album.tracks
            .filter { titleMatches(song.title, it.title) }
            .map { it to versionMarkers(it.title, it.version) }
            .filter { versionCompatible(ourVersion, it.second) }
            .maxByOrNull { (track, theirVersion) ->
                var score = 0
                if (normalizeTitle(track.title) == normalizeTitle(song.title)) score += 20
                score += when {
                    ourVersion.isNotEmpty() && theirVersion == ourVersion -> 60
                    ourVersion.isNotEmpty() && theirVersion.isNotEmpty() -> 30
                    ourVersion.isEmpty() && theirVersion.isNotEmpty() -> -30
                    else -> 0
                }
                score
            }
            ?.first
    }

    /**
     * A vez de um pedido: o segundo desde o início do anterior e o que o
     * servidor ocupado pediu para esperar (503 + Retry-After). Depois da
     * espera, se chegou algo de prioridade maior, o pedido é interrompido.
     */
    private suspend fun awaitTurn(tier: Int) {
        val now = MonotonicClock.nowMs()
        val spacing = if (lastRequestAt > 0L) REQUEST_INTERVAL_MS - (now - lastRequestAt) else 0L
        val wait = maxOf(spacing, busyUntilMs - now)
        if (wait > 0L) delay(wait)
        if (hasHigherPriority(tier)) throw Preempted()
    }

    /** GET no MusicBrainz, um pedido por vez e espaçado para respeitar 1 consulta/s. */
    private suspend fun mbGet(
        tier: Int,
        path: String,
        block: HttpRequestBuilder.() -> Unit,
    ): JsonObject? = requestMutex.withLock {
        if (hasHigherPriority(tier)) throw Preempted()
        awaitTurn(tier)
        suspend fun request() = client.get("$BASE_URL$path") {
            header("User-Agent", USER_AGENT)
            header("Accept", "application/json")
            block()
        }
        try {
            var attempt = 0
            // #150: o segundo do MusicBrainz é contado do INÍCIO do pedido
            // anterior; a resposta já gasta parte dele.
            lastRequestAt = MonotonicClock.nowMs()
            var response = request()
            // 503 = servidor ocupado: o gateway da busca derruba o excesso e
            // manda Retry-After. Espera o que ele pedir (com piso de 1 s) e
            // tenta de novo, sem segurar a vez de um pedido mais prioritário.
            while (response.status.value == 503 && attempt < RETRIES_ON_503) {
                val retryAfterMs = response.headers["Retry-After"]?.toLongOrNull()?.times(1_000L)
                busyUntilMs = maxOf(
                    busyUntilMs,
                    MonotonicClock.nowMs() + maxOf(retryAfterMs ?: 0L, BUSY_FLOOR_MS),
                )
                attempt++
                awaitTurn(tier)
                lastRequestAt = MonotonicClock.nowMs()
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
        } catch (e: Preempted) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /**
     * GET cru no MusicBrainz para quem mora fora daqui (os discos do álbum,
     * no módulo do app) consultar a mesma fonte sem furar o limite de uma
     * consulta por segundo: passa pela mesma fila, pelo mesmo espaçamento e
     * pelo mesmo User-Agent dos créditos, atrás do álbum aberto e da faixa urgente.
     * Devolve o corpo JSON; null é falha de rede/servidor ou interrupção por
     * pedido mais prioritário — quem chama tenta de novo depois, sem guardar
     * "não achei" por causa de uma falha passageira.
     */
    suspend fun musicBrainzGet(
        path: String,
        parameters: Map<String, String>,
        timeoutMs: Long = TIMEOUT_MS,
    ): String? =
        try {
            val json = mbGet(TIER_TRACK, path) {
                parameters.forEach { (name, value) -> parameter(name, value) }
                timeout {
                    requestTimeoutMillis = timeoutMs
                    socketTimeoutMillis = timeoutMs
                }
            }
            if (json == null || json["error"] != null) null else json.toString()
        } catch (e: Preempted) {
            null
        }

    /**
     * Busca a gravação e publica os créditos completos (gravação + selo).
     * true = consultado (publicado no cache, mesmo vazio); false = falha de rede.
     */
    private suspend fun fetch(song: Song, tier: Int): Boolean {
        if (cachedContains(song.videoId)) return true
        val rawTitle = song.title.trim()
        // O título do YouTube vem com "(Official Video)", "Remastered 2011"...
        // O MusicBrainz não acha nada com isso na frase da busca; tira o que a
        // comparação também tira antes de consultar.
        val title = rawTitle.replace(BRACKET_TAG, " ").replace(DASH_SUFFIX, " ").trim()
            .ifEmpty { rawTitle }
        val artist = song.artists.firstOrNull()?.name?.trim()?.takeIf { it.isNotEmpty() }
            ?: song.artist.trim()
        // Faixa variante procura pelo título base (a gravação variante pode
        // estar catalogada com a versão na desambiguação, e o rank prefere o
        // marcador exato) e, sem casamento, com o sufixo ("take 2 on piano"
        // é a identidade dela). O casamento rejeita a padrão nos dois casos.
        val titles = if (versionMarkers(rawTitle).isEmpty()) {
            listOf(title)
        } else {
            listOf(title, rawTitle).distinct()
        }
        var match: JsonObject? = null
        // O artista do YouTube pode não ser o nome do MusicBrainz: sem
        // casamento com artista, tenta de novo só pelo título.
        for (searchArtist in if (artist.isEmpty()) listOf("") else listOf(artist, "")) {
            for (searchTitle in titles) {
                val search = searchRecordings(searchTitle, searchArtist, tier) ?: return false
                if (search["error"] != null) return false
                match = bestMatch(song, search)
                if (match != null) break
            }
            if (match != null) break
        }
        val mbid = match?.str("id") ?: return publishResult(song, emptyList())
        // #150: a release para o selo já vem na busca; quando ela está lá, o
        // lookup da gravação deixa o bloco `releases` de fora (numa faixa
        // popular são dezenas de edições) e fica bem menor.
        val releaseId = match?.let { releaseIdOf(it, song.albumName) }
        val lookup = mbGet(
            tier,
            "/recording/$mbid",
        ) {
            parameter(
                "inc",
                buildString {
                    append("artist-credits+artist-rels+recording-rels+work-rels+work-level-rels+label-rels")
                    if (releaseId == null) append("+releases")
                },
            )
            parameter("fmt", "json")
        } ?: return false
        // Os créditos da gravação já estão na mão: publica agora e o selo
        // (mais um pedido espaçado de 1 s) completa depois, sem segurar a
        // folha do Sobre atrás dele.
        val early = creditsFromRecording(lookup, emptyList())
        if (early.isNotEmpty()) publish(song.videoId, early)
        val labels = try {
            if (releaseId != null) {
                releaseLabelsFor(releaseId, tier)
            } else {
                val fallbackId = releaseIdOf(lookup, song.albumName)
                if (fallbackId != null) releaseLabelsFor(fallbackId, tier) else emptyList()
            }
        } catch (e: Preempted) {
            // Créditos já publicados: o selo não vale segurar a faixa nem
            // repetir a busca inteira por causa dele.
            emptyList()
        }
        val credits = creditsFromRecording(lookup, labels)
        return publishResult(song, credits)
    }

    private fun publishResult(song: Song, credits: List<SongCredit>): Boolean {
        publish(song.videoId, credits)
        return true
    }

    private fun releaseQuery(title: String, artist: String): String {
        val base = "release:\"${sanitizeQuery(title)}\""
        return if (artist.isBlank()) base else base + " AND artist:\"${sanitizeQuery(artist)}\""
    }


    /**
     * #150: o álbum inteiro em duas consultas: a release do álbum na busca e o
     * lookup dela com as gravações, as relações delas e de suas obras, os selos
     * das gravações e o label-info da release.
     *
     * A resposta diz o que fazer com o pedido: [AlbumOutcome.DONE] publicado no
     * cache; [AlbumOutcome.NOT_FOUND] a release não está lá (cai para a busca
     * por faixa); [AlbumOutcome.FAILED] o servidor ou a rede falharam (o
     * pedido tenta de novo mais tarde, sem espalhar buscas condenadas).
     */
    private suspend fun fetchAlbum(request: AlbumRequest, tier: Int): AlbumOutcome {
        // MBID conhecido (cache em disco, ou busca já feita antes de uma
        // interrupção por prioridade): um lookup direto, sem pagar a busca
        // — que é o endpoint que o servidor ocupado derruba primeiro.
        val knownId = request.releaseId
        if (knownId != null) {
            return fetchAlbumDetail(request, tier, knownId)
        }
        val search = mbGet(tier, "/release") {
            parameter("query", releaseQuery(request.title, request.artist))
            parameter("fmt", "json")
            parameter("limit", ALBUM_SEARCH_LIMIT)
        } ?: return AlbumOutcome.FAILED
        // "Busy" do servidor chega como erro no corpo: é falha passageira
        // (volta para a fila e tenta de novo), não "o álbum não existe".
        if (search["error"] != null) return AlbumOutcome.FAILED
        var release = pickAlbumRelease(request.title, request.artist, search)
        if (release == null) {
            val cleaned = request.title
                .replace(BRACKET_TAG, " ")
                .replace(DASH_SUFFIX, " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.isNotEmpty() && cleaned != request.title) {
                val retry = mbGet(tier, "/release") {
                    parameter("query", releaseQuery(cleaned, request.artist))
                    parameter("fmt", "json")
                    parameter("limit", ALBUM_SEARCH_LIMIT)
                } ?: return AlbumOutcome.FAILED
                if (retry["error"] != null) return AlbumOutcome.FAILED
                release = pickAlbumRelease(cleaned, request.artist, retry)
            }
        }
        if (release == null) return AlbumOutcome.NOT_FOUND
        val releaseId = release.str("id") ?: return AlbumOutcome.NOT_FOUND
        // Guarda antes do lookup: se uma faixa urgente interromper entre a
        // busca e o lookup, a retomada vai direto ao lookup.
        request.releaseId = releaseId
        request.searchedAfterKnownId = true
        return fetchAlbumDetail(request, tier, releaseId)
    }

    /** O lookup da release inteira e a publicação dela no cache do álbum. */
    private suspend fun fetchAlbumDetail(
        request: AlbumRequest,
        tier: Int,
        releaseId: String,
    ): AlbumOutcome {
        val detail = mbGet(tier, "/release/$releaseId") {
            parameter(
                "inc",
                "recordings+artist-credits+recording-level-rels+work-rels+work-level-rels" +
                    "+artist-rels+label-rels+labels+release-groups+genres",
            )
            parameter("fmt", "json")
            timeout {
                val limit = if (request.fast) DOWNLOAD_ALBUM_TIMEOUT_MS else ALBUM_TIMEOUT_MS
                requestTimeoutMillis = limit
                socketTimeoutMillis = limit
            }
        }
        if (detail == null || detail["error"] != null) {
            // MBID velho (release fundida/apagada) não pode prender o álbum:
            // limpa e tenta a busca uma vez como plano B.
            if (!request.searchedAfterKnownId) {
                request.searchedAfterKnownId = true
                request.releaseId = null
                return fetchAlbum(request, tier)
            }
            return AlbumOutcome.FAILED
        }
        val labels = labelsOf(detail)
        val phonographic = phonographicCopyrightOf(detail, labels)
        val albumYear = detail.str("date")?.take(4)?.takeIf {
            it.length == 4 && it.all(Char::isDigit)
        }
        // #181: a data do álbum para o pé da tracklist. Prefere a primeira data
        // do release-group, que é a do lançamento original do álbum (numa
        // reedição, a data da release é a da reedição: "Dangerous Woman" tem
        // 2017-02-09 na release e 2016-05-20 no grupo); sem ela, fica a da
        // release. Vem parcial quando o MusicBrainz só sabe parte da data.
        val albumDate = (detail["release-group"] as? JsonObject)
            ?.str("first-release-date")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: detail.str("date")?.trim()?.takeIf { it.isNotEmpty() }
        val albumArtist = artistCreditText(detail).ifEmpty { request.artist }
        val tracks = ArrayList<AlbumTrack>()
        val media = detail["media"] as? JsonArray ?: JsonArray(emptyList())
        for (element in media) {
            val medium = element as? JsonObject ?: continue
            val trackList = medium["tracks"] as? JsonArray ?: continue
            for (item in trackList) {
                val track = item as? JsonObject ?: continue
                val recording = track["recording"] as? JsonObject ?: continue
                val trackTitle = recording.str("title") ?: track.str("title") ?: continue
                val trackArtist = artistCreditText(recording).ifEmpty { artistCreditText(track) }
                // A versão pode estar na tracklist da release ("Song (live)")
                // mesmo com a gravação de título puro e sem desambiguação.
                val version = listOf(
                    recording.str("disambiguation").orEmpty(),
                    versionSegments(track.str("title").orEmpty()),
                ).filter { it.isNotBlank() }.joinToString(" ")
                tracks += AlbumTrack(
                    trackTitle,
                    trackArtist,
                    creditsFromRecording(recording, labels),
                    version,
                )
            }
        }
        if (tracks.isEmpty()) {
            if (!request.searchedAfterKnownId) {
                request.searchedAfterKnownId = true
                request.releaseId = null
                return fetchAlbum(request, tier)
            }
            return AlbumOutcome.NOT_FOUND
        }
        val trackPhono = tracks.asSequence()
            .flatMap { it.credits.asSequence() }
            .filter { it.role == "editora" }
            .flatMap { it.names.asSequence() }
            .firstOrNull { it.startsWith(PHONOGRAPHIC_MARK) }
            ?.removePrefix(PHONOGRAPHIC_MARK)
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !isNoLabelPlaceholder(it) }
        val existing = synchronized(albumCache) { albumCache[request.key] }
        val mb = AlbumCredits(
            artist = albumArtist,
            tracks = tracks,
            genre = genreOf(detail),
            labels = labels.ifEmpty { existing?.labels.orEmpty() },
            copyright = phonographic?.holder ?: trackPhono,
            copyrightYear = phonographic?.year,
            year = albumYear ?: existing?.year,
            date = albumDate,
            releaseId = releaseId,
        )
        val merged = if (existing != null) {
            mergedWithItunes(
                mb,
                ItunesAlbum(existing.genre, existing.date, existing.copyright, existing.copyrightYear),
            ) ?: mb
        } else {
            mb
        }
        synchronized(albumCache) {
            albumCache[request.key] = merged
            trimAlbumCacheLocked()
        }
        bump()
        scheduleItunesFallback(request.key, request.title, request.artist)
        return AlbumOutcome.DONE
    }

    /** O melhor candidato da busca que parece a mesma música, ou null. */
    private fun bestMatch(song: Song, search: JsonObject): JsonObject? =
        (search["recordings"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            ?.filter { plausible(song, it) }
            ?.maxByOrNull { candidateRank(song, it) }


    /**
     * #263: nível da release na escolha do álbum.
     * 0 = principal: oficial, Album/Single/EP sem tipo secundário;
     * 1 = reserva: oficial, Album/Single/EP com qualquer tipo secundário
     *     (Compilation, Live, DJ-mix, Remix, Mixtape, Demo, Soundtrack...);
     * 2 = último recurso: oficial Other, ou primário não principal com secundário;
     * -1 = não serve.
     */
    private fun releaseTier(release: JsonObject): Int {
        if (!isOfficial(release)) return -1
        val group = release["release-group"] as? JsonObject
        val primary = group?.str("primary-type").orEmpty().lowercase(Locale.ROOT)
        val secondaries = (group?.get("secondary-types") as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.lowercase(Locale.ROOT) }
            .orEmpty()
        val main = primary == "album" || primary == "single" || primary == "ep"
        if (main) return if (secondaries.isEmpty()) 0 else 1
        if (secondaries.isNotEmpty() || primary == "other") return 2
        return -1
    }

    /** #263: principal primeiro, secundária como reserva, Other por último; título exato antes do aproximado. */
    private fun pickAlbumRelease(albumTitle: String, artist: String, search: JsonObject): JsonObject? {
        val releases = (search["releases"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            .orEmpty()
        val ours = listOf(artist)
        fun eligible(release: JsonObject): Boolean =
            releaseTier(release) >= 0 &&
                (artist.isBlank() || artistMatches(ours, artistCreditText(release)))
        val title = fold(albumTitle)
        fun exact(release: JsonObject) = fold(release.str("title").orEmpty()) == title
        fun loose(release: JsonObject) = titleMatches(albumTitle, release.str("title").orEmpty())
        fun pick(match: (JsonObject) -> Boolean): JsonObject? {
            for (tier in 0..2) {
                releases.firstOrNull { eligible(it) && match(it) && releaseTier(it) == tier }
                    ?.let { return it }
            }
            return null
        }
        return pick { exact(it) } ?: pick { loose(it) }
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
                releaseTier(release) in 0..1 &&
                    fold(release.str("title").orEmpty()).let { title ->
                        title.isNotEmpty() &&
                            (title == album || title.contains(album) || album.contains(title))
                    }
            }
        ) {
            rank += 80
        }
        if (releases.any { releaseTier(it) in 0..1 }) rank += 30
        if (candidate.str("video").equals("true", ignoreCase = true)) rank -= 50
        // Versão: a nossa variante prefere o marcador exato; a faixa padrão
        // prefere a gravação padrão e só cai numa variante se for a única —
        // a penalidade vence o bônus de álbum, senão o live da release do
        // álbum ganhava do estúdio de uma coletânea.
        val ours = versionMarkers(song.title)
        val theirs = versionMarkers(
            candidate.str("title").orEmpty(),
            candidate.str("disambiguation").orEmpty(),
        )
        rank += when {
            ours.isNotEmpty() && theirs == ours -> 60
            ours.isNotEmpty() && theirs.isNotEmpty() -> 30
            ours.isEmpty() && theirs.isNotEmpty() -> -120
            else -> 0
        }
        return rank
    }

    /** A busca de gravações; [artist] vazio consulta só pelo título. */
    private suspend fun searchRecordings(title: String, artist: String, tier: Int): JsonObject? {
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
        return mbGet(tier, "/recording") {
            parameter("query", query)
            parameter("fmt", "json")
            parameter("limit", SEARCH_LIMIT)
        }
    }

    /** A release a consultar para o selo: a do álbum que está tocando, preferindo a oficial. */
    private fun releaseIdOf(node: JsonObject, albumName: String?): String? {
        val releases = (node["releases"] as? JsonArray)
            ?.mapNotNull { it as? JsonObject }
            .orEmpty()
        if (releases.isEmpty()) return null
        val album = albumName?.let(::fold)?.takeIf { it.isNotEmpty() }
        val release = releases.firstOrNull { r ->
            album != null && isOfficial(r) && fold(r.str("title").orEmpty()) == album
        } ?: releases.firstOrNull { r ->
            val title = fold(r.str("title").orEmpty())
            album != null && title.isNotEmpty() && (title.contains(album) || album.contains(title))
        } ?: releases.firstOrNull { isOfficial(it) } ?: releases.firstOrNull()
        return release?.str("id")
    }

    /** O selo da release [releaseId] (no cache por release: o álbum repete a mesma). */
    private suspend fun releaseLabelsFor(releaseId: String, tier: Int): List<String> {
        synchronized(releaseCache) { releaseCache[releaseId] }?.let { return it }
        val detail = mbGet(tier, "/release/$releaseId") {
            parameter("inc", "labels")
            parameter("fmt", "json")
        } ?: return emptyList()
        val labels = labelsOf(detail)
        synchronized(releaseCache) { releaseCache[releaseId] = labels }
        return labels
    }
    // ---- #237: o iTunes como reserva do MusicBrainz ------------------------

    /**
     * #237: quando o MusicBrainz não trouxe gênero, a data completa ou o ℗,
     * a mesma release é procurada no iTunes Search API (o mesmo endpoint que
     * o AppleArtistPhotos já usa). O que o MusicBrainz deu nunca é
     * sobrescrito: o iTunes só completa o campo que ficou vazio. A consulta
     * roda em segundo plano, uma por vez, e qualquer falha (rede fora, erro
     * do servidor, JSON estranho) termina calada: o álbum fica como veio do
     * MusicBrainz, sem nova tentativa na mesma sessão.
     */
    private class ItunesAlbum(
        val genre: String?,
        val date: String?,
        val copyrightHolder: String?,
        val copyrightYear: String?,
    )

    private class ItunesCopyright(val holder: String?, val year: String?)

    private sealed interface ItunesLookup {
        data class Answer(val album: ItunesAlbum?) : ItunesLookup
        data object Failed : ItunesLookup
    }

    /** Chaves de álbum que já pediram a reserva do iTunes nesta sessão. */
    private val itunesTried = HashSet<String>()
    private val itunesLock = Any()
    private val itunesMutex = Mutex()

    private val itunesClient by lazy {
        Http.transportClient.newBuilder()
            .callTimeout(ITUNES_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .connectTimeout(ITUNES_CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .build()
    }

    /** Dispara a reserva do iTunes se faltar algum campo; uma vez por álbum na sessão. */
    private fun scheduleItunesFallback(key: String, albumTitle: String, artist: String) {
        val title = albumTitle.trim()
        val lead = primaryArtist(artist)
        if (title.isEmpty() || lead.isEmpty()) return
        val album = synchronized(albumCache) { albumCache[key] }
        if (album != null && !needsItunesFallback(album)) return
        synchronized(itunesLock) {
            if (!itunesTried.add(key)) return
        }
        scope.launch {
            val ok = itunesMutex.withLock {
                val current = synchronized(albumCache) { albumCache[key] }
                if (current != null) fillFromItunes(key, title, lead) else fillAlbumFromItunesFast(title, lead, alreadyLocked = true)
            }
            if (!ok) synchronized(itunesLock) { itunesTried.remove(key) }
        }
    }

    /** Completa o album com o iTunes. true = o iTunes respondeu (achou ou nao); false = rede falhou. */
    private fun fillFromItunes(key: String, albumTitle: String, artist: String): Boolean {
        val album = synchronized(albumCache) { albumCache[key] } ?: return true
        if (!needsItunesFallback(album)) return true
        val lookup = itunesAlbum(albumTitle, artist)
        val answer = lookup as? ItunesLookup.Answer ?: return false
        // #275: "não achei" também libera a chave: o iTunes pode não ter
        // respondido o álbum na primeira vez (rede, catálogo mudando) e a
        // sessão inteira ficava sem tentar de novo. Só "já está completo"
        // mantém a chave marcada.
        val itunes = answer.album ?: return false
        var changed = false
        synchronized(albumCache) {
            val current = albumCache[key] ?: return true
            val merged = mergedWithItunes(current, itunes) ?: return true
            albumCache[key] = merged
            trimAlbumCacheLocked()
            changed = true
        }
        if (changed) bump()
        return true
    }

    /**
     * #247: o iTunes ja no instante do toque em BAIXAR, em paralelo com o
     * MusicBrainz. Grava um esqueleto com genero, data e ℗ (que o MusicBrainz
     * completa depois) e devolve true quando o iTunes respondeu, false quando a
     * rede/servidor falhou (para tentar de novo).
     */
    private suspend fun fillAlbumFromItunesFast(
        albumTitle: String,
        artist: String,
        alreadyLocked: Boolean = false,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val title = albumTitle.trim()
            val lead = primaryArtist(artist)
            if (title.isEmpty() || lead.isEmpty()) return@withContext true
            val key = albumKey(title, lead)
            val existing = synchronized(albumCache) { albumCache[key] }
            if (existing != null && !needsItunesFallback(existing)) return@withContext true
            // Mutex de corrotina não é reentrante: quem já segura (o
            // scheduleItunesFallback) entra sem tentar pegar de novo.
            val lookup = if (alreadyLocked) {
                itunesAlbum(title, lead)
            } else {
                itunesMutex.withLock { itunesAlbum(title, lead) }
            }
            val answer = lookup as? ItunesLookup.Answer ?: return@withContext false
            val itunes = answer.album ?: return@withContext true
            var changed = false
            synchronized(albumCache) {
                val base = albumCache[key] ?: AlbumCredits(artist = lead, tracks = emptyList())
                val merged = mergedWithItunes(base, itunes)
                if (merged != null) {
                    albumCache[key] = merged
                    trimAlbumCacheLocked()
                    changed = true
                }
            }
            if (changed) bump()
            true
        }

    /** O que falta no álbum do MusicBrainz e o iTunes pode completar. */
    private fun needsItunesFallback(album: AlbumCredits): Boolean =
        album.genre.isNullOrBlank() ||
            !isFullReleaseDate(album.date) ||
            itunesMissingHolder(album) ||
            itunesMissingYear(album)

    private fun itunesMissingHolder(album: AlbumCredits): Boolean {
        val phono = album.copyright?.trim().orEmpty()
        val hasPhono = phono.isNotEmpty() && !isNoLabelPlaceholder(phono)
        val hasLabel = album.labels.any { it.isNotBlank() && !isNoLabelPlaceholder(it) }
        return !hasPhono && !hasLabel
    }

    private fun itunesMissingYear(album: AlbumCredits): Boolean =
        yearOf(album.copyrightYear) == null && yearOf(album.year) == null

    /** #237: data ISO completa é "AAAA-MM-DD"; "AAAA-MM" e "AAAA" são parciais. */
    private fun isFullReleaseDate(date: String?): Boolean {
        val text = date?.trim().orEmpty()
        return text.length == 10 && ISO_FULL_DATE.matches(text)
    }

    /**
     * Junta as duas fontes com o iTunes na frente: gênero, data completa e ℗
     * do iTunes vencem quando existem, e o MusicBrainz completa o que faltar
     * (as faixas e os créditos nunca vêm daqui). Devolve null quando nada muda.
     */
    private fun mergedWithItunes(album: AlbumCredits, itunes: ItunesAlbum): AlbumCredits? {
        val genre = itunes.genre?.takeIf { it.isNotBlank() } ?: album.genre
        val date = itunes.date?.takeIf { isFullReleaseDate(it) } ?: album.date
        val copyright = itunes.copyrightHolder ?: album.copyright
        val copyrightYear = itunes.copyrightYear ?: album.copyrightYear
        if (genre == album.genre && date == album.date &&
            copyright == album.copyright && copyrightYear == album.copyrightYear
        ) {
            return null
        }
        return AlbumCredits(
            artist = album.artist,
            tracks = album.tracks,
            genre = genre,
            labels = album.labels,
            year = album.year,
            date = date,
            copyright = copyright,
            copyrightYear = copyrightYear,
            releaseId = album.releaseId,
        )
    }

    private fun completedReleaseDate(mbDate: String?, itunesDate: String?): String? {
        val ours = mbDate?.trim()?.takeIf { it.isNotEmpty() }
        if (isFullReleaseDate(ours)) return ours
        val theirs = itunesDate?.trim()?.takeIf { it.isNotEmpty() } ?: return ours
        if (ours == null) return theirs
        return if (theirs.startsWith(ours)) theirs else ours
    }

    /**
     * #237: a release no iTunes pelo nome do artista + título do álbum. Tenta
     * a loja dos EUA (a mesma do AppleArtistPhotos) e, se não achar, a do
     * Brasil; um erro de rede para na primeira. Nunca lança.
     */
    private fun itunesAlbum(albumTitle: String, artist: String): ItunesLookup {
        for (country in ITUNES_COUNTRIES) {
            val found = try {
                itunesSearch(albumTitle, artist, country)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return ItunesLookup.Failed
            }
            if (found != null) return ItunesLookup.Answer(found)
        }
        return ItunesLookup.Answer(null)
    }

    private fun itunesSearch(albumTitle: String, artist: String, country: String): ItunesAlbum? {
        val term = "${artist.trim()} ${albumTitle.trim()}".trim()
        if (term.isEmpty()) return null
        val url = "$ITUNES_SEARCH_URL?term=${URLEncoder.encode(term, "UTF-8")}" +
            "&entity=album&limit=$ITUNES_SEARCH_LIMIT&country=$country"
        val request = Request.Builder().url(url).header("User-Agent", ITUNES_USER_AGENT).build()
        val body = itunesClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("iTunes search HTTP ${response.code}")
            response.body?.string() ?: throw java.io.IOException("iTunes search: empty body")
        }
        val results = runCatching {
            val root = Json.parseToJsonElement(body) as? JsonObject
            root?.get("results") as? JsonArray
        }.getOrNull() ?: return null
        val row = pickItunesAlbum(albumTitle, artist, results) ?: return null
        val genre = row.str("primaryGenreName")?.trim()?.takeIf { it.isNotEmpty() }
        val date = isoDateOfItunes(row.str("releaseDate"))
        val copyright = parseItunesCopyright(row.str("copyright"))
        if (genre == null && date == null && copyright.holder == null && copyright.year == null) {
            return null
        }
        return ItunesAlbum(genre, date, copyright.holder, copyright.year)
    }

    /** O resultado do iTunes que é o mesmo álbum: título e artista batem. */
    private fun pickItunesAlbum(albumTitle: String, artist: String, results: JsonArray): JsonObject? {
        val wantTitle = fold(albumTitle)
        val wantSingle = wantTitle.endsWith("single")
        val matches = results.mapNotNull { it as? JsonObject }.filter { row ->
            val wrapper = row.str("wrapperType").orEmpty()
            val kind = row.str("collectionType").orEmpty()
            val collection = row.str("collectionName").orEmpty()
            (wrapper.isEmpty() || wrapper.equals("collection", ignoreCase = true)) &&
                (kind.isEmpty() || kind.equals("Album", ignoreCase = true)) &&
                (wantSingle || !fold(collection).endsWith("single")) &&
                artistMatches(listOf(artist), row.str("artistName").orEmpty()) &&
                titleMatches(albumTitle, collection)
        }
        return matches.firstOrNull { fold(it.str("collectionName").orEmpty()) == wantTitle }
            ?: matches.firstOrNull()
    }

    /** "2016-05-20T07:00:00Z" -> "2016-05-20" (o formato ISO que albumReleaseDate já usa). */
    private fun isoDateOfItunes(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val head = text.take(10)
        return if (ISO_FULL_DATE.matches(head)) head else null
    }

    /**
     * O copyright do iTunes ("℗ 2026 Interscope Records") vira detentor e ano.
     * Sem ano, só vale quando vem com o ℗; senão ignora o texto.
     */
    private fun parseItunesCopyright(raw: String?): ItunesCopyright {
        val text = raw?.replace('\u00A0', ' ')?.trim().orEmpty()
        if (text.isEmpty()) return ItunesCopyright(null, null)
        val match = PHONO_YEAR.find(text)
        val year = match?.groupValues?.getOrNull(1) ?: ANY_YEAR.find(text)?.value
        if (year == null) {
            if (!text.startsWith("℗")) return ItunesCopyright(null, null)
            val holder = text.removePrefix("℗").trim().takeIf { it.isNotEmpty() }
            return ItunesCopyright(holder, null)
        }
        val yearAt = text.indexOf(year)
        val after = if (yearAt >= 0) text.substring(yearAt + year.length) else ""
        val holder = after.trim().trimStart('℗', '(', ')', '-', ':', ',', ' ').trim()
        return ItunesCopyright(holder.takeIf { it.isNotEmpty() }, year)
    }
    /** #247: resultado de buscar os metadados de um album para o download offline. */
    enum class AlbumFetchOutcome { READY, NOT_FOUND, FAILED }

    /**
     * #247: metadados do album para guardar junto do download, com prioridade
     * maxima e o iTunes em paralelo. Devolve FAILED quando rede/servidor falhou
     * em algo que ainda falta (o chamador mantem pendente e tenta de novo).
     */
    suspend fun fetchAlbumForOffline(
        albumTitle: String,
        artist: String,
        songs: List<Song> = emptyList(),
        timeoutMs: Long = 25_000L,
        force: Boolean = false,
    ): AlbumFetchOutcome {
        val title = albumTitle.trim()
        val lead = primaryArtist(artist)
        if (title.isEmpty() || lead.isEmpty()) return AlbumFetchOutcome.NOT_FOUND
        val key = albumKey(title, lead)
        val itunesJob = scope.async { fillAlbumFromItunesFast(title, lead) }
        val cached = if (force) null else albumFor(title, lead)
        var mbOutcome: AlbumOutcome
        if (cached != null && cached.isComplete()) {
            mbOutcome = AlbumOutcome.DONE
            assignFromAlbum(cached, songs.filter { eligible(it) })
        } else {
            val waiter = CompletableDeferred<Boolean>()
            synchronized(lock) {
                val existingRequest = albumRequests[key]
                if (existingRequest != null) {
                    if (existingRequest.releaseId == null) {
                        existingRequest.releaseId = albumFor(title, lead)?.releaseId
                    }
                    existingRequest.fast = true
                    existingRequest.force = existingRequest.force || force
                    existingRequest.waiters.add(waiter)
                    for (song in songs) {
                        if (eligible(song) && !cachedContains(song.videoId) &&
                            existingRequest.songs.none { it.videoId == song.videoId }
                        ) {
                            existingRequest.songs.add(song)
                        }
                    }
                    if (activeAlbumKey != key) {
                        backgroundAlbums.remove(key)
                        foregroundAlbums.remove(key)
                        downloadAlbums.remove(key)
                        downloadAlbums.addFirst(key)
                    }
                } else {
                    val request = AlbumRequest(key, title, lead)
                    request.releaseId = albumFor(title, lead)?.releaseId
                    request.fast = true
                    request.force = force
                    request.waiters.add(waiter)
                    request.songs.addAll(songs.filter { eligible(it) && !cachedContains(it.videoId) })
                    albumRequests[key] = request
                    backgroundAlbums.remove(key)
                    foregroundAlbums.remove(key)
                    downloadAlbums.remove(key)
                    downloadAlbums.addFirst(key)
                }
            }
            wake.trySend(Unit)
            val finished = withTimeoutOrNull(timeoutMs) { waiter.await() } == true
            val album = albumFor(title, lead)
            mbOutcome = when {
                !finished -> AlbumOutcome.FAILED
                album != null && album.tracks.isNotEmpty() -> AlbumOutcome.DONE
                else -> AlbumOutcome.NOT_FOUND
            }
            if (album != null && album.tracks.isNotEmpty() && songs.isNotEmpty()) {
                assignFromAlbum(album, songs.filter { eligible(it) })
            }
        }
        val itunesAnswered = withTimeoutOrNull(8_000L) { itunesJob.await() } ?: run {
            itunesJob.cancel()
            false
        }
        val album = albumFor(title, lead)
        if (album != null) {
            synchronized(albumCache) {
                pinned.add(key)
                trimAlbumCacheLocked()
            }
            saveDiskNow()
        }
        return when (mbOutcome) {
            AlbumOutcome.FAILED -> AlbumFetchOutcome.FAILED
            AlbumOutcome.NOT_FOUND -> when {
                album == null && itunesAnswered -> AlbumFetchOutcome.READY
                album != null && (itunesAnswered || !needsItunesFallback(album)) -> AlbumFetchOutcome.READY
                else -> AlbumFetchOutcome.FAILED
            }
            AlbumOutcome.DONE -> when {
                album == null -> AlbumFetchOutcome.FAILED
                itunesAnswered || !needsItunesFallback(album) -> AlbumFetchOutcome.READY
                else -> AlbumFetchOutcome.FAILED
            }
        }
    }
}

private fun isOfficial(release: JsonObject): Boolean =
    release.str("status")?.equals("Official", ignoreCase = true) == true
