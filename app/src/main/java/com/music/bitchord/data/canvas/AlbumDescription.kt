package com.music.bitchord.data.canvas

import android.text.Html
import com.music.bitchord.data.Http
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import org.json.JSONTokener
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

            // A Apple é consultada nas línguas verificadas neste fluxo.
            // Nas demais, a busca começa diretamente na Wikipedia do idioma do app.
            if (lang == "pt" || lang == "en") {
                val appleText = apple(album, artist, tracks, lang)
                if (appleText != null) {
                    synchronized(cache) { cache[key] = appleText }
                    return@withContext AlbumDescriptionLookup.Found(appleText)
                }
            }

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

    private fun apple(
        album: String,
        artist: String,
        tracks: List<String>,
        lang: String,
    ): AlbumDescription? {
        val country = if (lang == "pt") "br" else "us"
        val locale = if (lang == "pt") "pt-BR" else "en-US"
        val search = JSONObject(
            get(
                "https://itunes.apple.com/search?term=${enc("$artist $album")}" +
                    "&entity=album&country=$country&limit=50",
            ),
        )
        val results = search.optJSONArray("results") ?: error("Busca Apple inválida")
        val candidateIds = mutableListOf<Long>()

        for (index in 0 until results.length()) {
            val item = results.optJSONObject(index) ?: continue
            if (item.optString("wrapperType") != "collection") continue
            if (matchKey(item.optString("collectionName")) != matchKey(album)) continue
            if (matchKey(item.optString("artistName")) != matchKey(artist)) continue
            if (item.optInt("trackCount", -1) != tracks.size) continue
            val id = item.optLong("collectionId", 0L)
            if (id > 0L) candidateIds.add(id)
        }
        if (candidateIds.isEmpty()) return null

        val matchingIds = mutableListOf<Long>()
        for (id in candidateIds.distinct()) {
            val lookup = JSONObject(
                get(
                    "https://itunes.apple.com/lookup?id=$id&entity=song" +
                        "&country=$country&limit=200",
                ),
            )
            val rows = lookup.optJSONArray("results") ?: error("Faixas Apple inválidas")
            val names = mutableListOf<String>()
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("wrapperType") == "track") {
                    names.add(row.optString("trackName"))
                }
            }
            if (names.map(::matchKey) == tracks.map(::matchKey)) matchingIds.add(id)
        }

        // Edições indistinguíveis são ambíguas; não escolher uma ao acaso.
        if (matchingIds.size != 1) return null

        val pageUrl =
            "https://music.apple.com/$country/album/${matchingIds.single()}?l=$locale"
        val html = get(pageUrl)
        val script = Regex(
            "<script\\b[^>]*\\bid=[\"']serialized-server-data[\"'][^>]*>(.*?)</script>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        ).find(html)?.groupValues?.get(1) ?: error("Script da Apple não encontrado")

        val page = JSONTokener(script).nextValue() as? JSONObject
            ?: error("JSON inicial da Apple mudou")
        val data = page.optJSONArray("data") ?: error("Estrutura Apple mudou")
        val sections = data.optJSONObject(0)
            ?.optJSONObject("data")
            ?.optJSONArray("sections")
            ?: error("Seções Apple não reconhecidas")
        val firstSection = sections.optJSONObject(0)
            ?: error("Primeira seção Apple ausente")
        val firstItems = firstSection.optJSONArray("items")
            ?: error("Itens da seção Apple não reconhecidos")
        val albumItem = firstItems.optJSONObject(0)
            ?: error("Primeiro item Apple ausente")

        // Usa somente o item do álbum validado, nunca o primeiro texto editorial
        // de uma seção de recomendações ou de outro lançamento.
        val descriptor = albumItem.optJSONObject("modalPresentationDescriptor")
            ?: return null
        val rawText = descriptor.optString("paragraphText").trim()
        if (rawText.isBlank()) return null
        val cleanText = Html.fromHtml(rawText, Html.FROM_HTML_MODE_LEGACY).toString().trim()
        if (cleanText.isBlank()) return null

        return AlbumDescription(cleanText, "Apple Music", pageUrl)
    }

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
