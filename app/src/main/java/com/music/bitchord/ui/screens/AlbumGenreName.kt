package com.music.bitchord.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.music.bitchord.R
import java.text.Normalizer
import java.util.Locale

/**
 * #198: o gênero do álbum no idioma do app.
 *
 * O MusicBrainz entrega o gênero em inglês ("contemporary r&b", "latin") e é
 * esse o texto que fica guardado no cache (#151). A tradução acontece só aqui,
 * na hora de mostrar, e a tabela mora em strings.xml: em values (inglês) e em
 * values-pt (português), no array album_genre_names, cada item "chave|nome".
 *
 * A comparação da chave ignora caixa, acento, espaço, hífen e pontuação, e
 * trata "&" como "and": "hip hop" casa com "hip-hop", "dance-pop" casa com
 * "dance pop", "forró" casa com "forro", "r&b" casa com "r and b".
 *
 * O que não está na tabela volta como veio, em inglês, com a regra do #180:
 * só a primeira letra sobe ("electropop" -> "Electropop", "uk garage" ->
 * "Uk garage"). O que vem da tabela recebe a mesma regra ("latino" ->
 * "Latino", "dance-pop" -> "Dance-pop", "R&B contemporâneo" fica igual).
 */
@Composable
internal fun albumGenreName(raw: String?): String? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val translated = albumGenreTable()[albumGenreKey(text)] ?: text
    return translated.replaceFirstChar { it.titlecase(Locale.ROOT) }
}

/** #198: "chave|nome" -> mapa, montado uma vez por idioma (a configuração muda quando o app troca de língua). */
@Composable
private fun albumGenreTable(): Map<String, String> {
    val resources = LocalContext.current.resources
    val configuration = LocalConfiguration.current
    return remember(configuration) {
        resources.getStringArray(R.array.album_genre_names)
            .mapNotNull { entry ->
                val key = entry.substringBefore('|', "").trim()
                val name = entry.substringAfter('|', "").trim()
                if (key.isEmpty() || name.isEmpty()) null else albumGenreKey(key) to name
            }
            .toMap()
    }
}

/** #198: forma de comparar os nomes de gênero (sem caixa, acento nem pontuação; "&" vale "and"). */
private fun albumGenreKey(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(GENRE_KEY_MARKS, "")
        .lowercase(Locale.ROOT)
        .replace("&", "and")
        .replace(GENRE_KEY_NOISE, "")

private val GENRE_KEY_MARKS = Regex("\\p{M}+")
private val GENRE_KEY_NOISE = Regex("[^a-z0-9]")
