package com.music.bitchord.data.metadata

import android.content.Context
import android.content.SharedPreferences
import com.music.bitchord.data.model.LibraryState

/**
 * O último "salvo na biblioteca" visto para cada álbum, guardado entre
 * aberturas. O estado de verdade só vem com a página do YouTube; este é o que
 * faz o ícone nascer certo quando o álbum é reaberto, em vez de aparecer
 * "adicionar" e trocar depois. Dado velho é seguro: a página corrige em
 * seguida.
 */
object SavedAlbumHints {
    private const val PREFS = "saved_album_hints"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    /** O último estado conhecido, ou null se este álbum nunca abriu. */
    fun get(browseId: String): LibraryState? {
        val raw = prefs?.getString(browseId, null) ?: return null
        val playlistId = raw.substringBefore('|')
        if (playlistId.isEmpty()) return null
        return LibraryState(
            playlistId = playlistId,
            saved = raw.substringAfter('|') == "1",
        )
    }

    fun put(browseId: String, state: LibraryState) {
        if (state.playlistId.isEmpty()) return
        prefs?.edit()
            ?.putString(browseId, state.playlistId + "|" + if (state.saved) "1" else "0")
            ?.apply()
    }
}
