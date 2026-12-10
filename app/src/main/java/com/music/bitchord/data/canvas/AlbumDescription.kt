package com.music.bitchord.data.canvas

import com.music.bitchord.data.Http
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

/** Texto da descrição e endereço da fonte mostrada junto dele. */
data class AlbumDescription(
    val text: String,
    val source: String,
    val url: String,
)

sealed class AlbumDescriptionLookup {
    data class Found(val description: AlbumDescription) : AlbumDescriptionLookup()
    object Missing : AlbumDescriptionLookup()
    object Unavailable : AlbumDescriptionLookup()
}

object AlbumDescriptionRepository {
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124.0 Safari/537.36"

    private val cache = object : LinkedHashMap<String, AlbumDescription>(64, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, AlbumDescription>,
        ): Boolean = size > 64
    }

    fun cached(key: String): AlbumDescription? = synchronized(cache) { cache[key] }

    suspend fun resolve(
        key: String,
        album: String,
        artist: String,
        tracks: List<String>,
        language: String,
    ): AlbumDescriptionLookup = withContext(Dispatchers.IO) {
        if (album.isBlank() || artist.isBlank() || tracks.isEmpty()) {
            return@withContext AlbumDescriptionLookup.Unavailable
        }

        try {
            val lang = language.substringBefore('-').lowercase(Locale.ROOT)

            val wikiText = wikipedia(album, artist, lang)
            if (wikiText != null) {
                synchronized(cache) { cache[key] = wikiText }
                AlbumDescriptionLookup.Found(wikiText)
            } else {
                AlbumDescriptionLookup.Missing
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Falha de rede ou formato inesperado não prova que o texto inexiste.
            AlbumDescriptionLookup.Unavailable
        }
    }

    private fun get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()
        return Http.client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            response.body?.string() ?: error("Resposta vazia")
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    // Não remove Deluxe, Remix ou outras palavras que distinguem uma edição.
    private fun matchKey(value: String): String = value.trim()
        .replace(Regex("\\s+"), " ")
        .lowercase(Locale.ROOT)

    private fun wikipedia(
        album: String,
        artist: String,
        lang: String,
    ): AlbumDescription? {
        // Não permite que um valor de idioma arbitrário vire um domínio.
        if (!lang.matches(Regex("[a-z]{2,3}"))) return null

        val base = "https://$lang.wikipedia.org/w/api.php"
        val search = JSONObject(
            get(
                "$base?action=query&list=search&srsearch=${enc("$album $artist")}" +
                    "&srlimit=10&format=json",
            ),
        )
        val hits = search.optJSONObject("query")?.optJSONArray("search")
            ?: error("Busca Wikipedia inválida")
        val ids = mutableListOf<String>()
        for (index in 0 until hits.length()) {
            val id = hits.optJSONObject(index)?.optLong("pageid", 0L) ?: 0L
            if (id > 0L) ids.add(id.toString())
        }
        if (ids.isEmpty()) return null

        val pagesResponse = JSONObject(
            get(
                "$base?action=query&prop=extracts%7Cinfo&exintro=1&explaintext=1" +
                    "&inprop=url&pageids=${ids.joinToString("%7C")}&format=json",
            ),
        )
        val pages = pagesResponse.optJSONObject("query")?.optJSONObject("pages")
            ?: error("Artigos Wikipedia inválidos")
        val valid = mutableListOf<AlbumDescription>()

        for (id in ids) {
            val page = pages.optJSONObject(id) ?: continue
            val title = page.optString("title").replace(
                Regex("\\s*\\((?:album|álbum|mixtape|EP)\\)$", RegexOption.IGNORE_CASE),
                "",
            )
            if (matchKey(title) != matchKey(album)) continue

            val extract = page.optString("extract").trim()
            if (extract.isBlank() || !matchKey(extract).contains(matchKey(artist))) continue
            val url = page.optString("fullurl")
            if (!url.startsWith("https://$lang.wikipedia.org/")) continue
            valid.add(AlbumDescription(extract, "Wikipedia", url))
        }

        // Se houver mais de um artigo possível, não associar texto ao álbum errado.
        return valid.singleOrNull()
    }
}
