package com.music.bitchord.data.metadata

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.json.JSONArray

/**
 * As faixas ocultas de cada álbum ("Ocultar neste álbum"): albumId (browseId
 * da página do álbum) -> videoIds ocultos.
 *
 * SharedPreferences com um JSON pequeno, no molde do [LocalTrackStore].
 * Fica em arquivo próprio: não é edição de metadados e não vai no backup de
 * edições.
 */
object HiddenTracksStore {
    private const val PREF_NAME = "bitchord_hidden_tracks"
    private const val KEY_JSON = "hidden_json"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _hidden = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val hidden: StateFlow<Map<String, Set<String>>> = _hidden.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = p
        _hidden.value = decode(p.getString(KEY_JSON, null))
    }

    fun hiddenIn(albumId: String?): Set<String> = albumId?.let { _hidden.value[it] }.orEmpty()

    fun isHidden(albumId: String?, videoId: String?): Boolean =
        albumId != null && videoId != null && videoId in hiddenIn(albumId)

    /** Alterna a faixa no álbum e devolve true quando ela ficou oculta. */
    @Synchronized
    fun toggle(albumId: String, videoId: String): Boolean {
        val current = hiddenIn(albumId)
        val nowHidden = videoId !in current
        val next = if (nowHidden) current + videoId else current - videoId
        val map = _hidden.value.toMutableMap()
        if (next.isEmpty()) map.remove(albumId) else map[albumId] = next
        _hidden.value = map
        prefs?.edit()?.putString(KEY_JSON, encode(map))?.apply()
        return nowHidden
    }

    private fun encode(map: Map<String, Set<String>>): String {
        val root = JSONObject()
        map.forEach { (albumId, ids) ->
            val arr = JSONArray()
            ids.sorted().forEach { arr.put(it) }
            root.put(albumId, arr)
        }
        return root.toString()
    }

    private fun decode(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val out = HashMap<String, Set<String>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val albumId = keys.next()
                val arr = root.optJSONArray(albumId) ?: continue
                val ids = HashSet<String>()
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "")
                    if (id.isNotBlank()) ids.add(id)
                }
                if (ids.isNotEmpty()) out[albumId] = ids
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
