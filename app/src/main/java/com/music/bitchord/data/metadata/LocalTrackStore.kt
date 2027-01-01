package com.music.bitchord.data.metadata

import android.content.Context
import android.content.SharedPreferences
import com.music.bitchord.data.OfflinePlaylists
import com.music.bitchord.data.model.ArtistRef
import org.json.JSONArray
import org.json.JSONObject

/**
 * Uma faixa que está no celular e foi encaixada num álbum do YouTube.
 *
 * O [id] é a chave do registro e o videoId da linha, e não muda nunca: o
 * [uri] muda quando o arquivo é reapontado (ver "Escolher arquivo de novo"),
 * e se a chave fosse o caminho a posição e as tags iriam junto.
 */
data class LocalTrack(
    val id: String,
    val albumId: String,
    val uri: String,
    val path: String? = null,
    val title: String,
    val artists: List<ArtistRef> = emptyList(),
    val number: Int = 1,
    /**
     * O disco da linha neste álbum, da tag do arquivo ou do campo Disco
     * do editor. Null é sem disco (a página lê como disco 1). Não muda o
     * [number], que continua sendo a posição global na lista: é ele que
     * encaixa a linha, e o disco só agrupa a exibição.
     */
    val disc: Int? = null,
    val durationText: String? = null,
    val cover: String? = null,
    val addedAt: Long = 0L,
    /**
     * O nome do album em que a linha entrou, guardado no dia em que ela
     * entrou. E o que faz a escuta desta faixa contar para o album (ver
     * ListeningRecorder.enriched): sem ele a linha local nao tem album
     * nenhum, porque a faixa em si nao carrega esse dado.
     *
     * Fica ao lado do albumId e nao dentro dele: o id diz QUAL album, o
     * nome diz como ele se chamava. Renomear o album depois nao reescreve
     * o que ja foi contado, e a tela mostra o nome de agora pela camada.
     */
    val albumTitle: String? = null,
    /**
     * O selo de explícito, como o interruptor do editor de tags o grava.
     * Ausente no JSON antigo = desligado, como nas edições de faixa.
     */
    val explicit: Boolean = false,
    /**
     * A capa é a do álbum, por referência viva: nada de imagem copiada na
     * linha — quem desenha resolve a capa atual do álbum na hora (ver
     * LocalTrackRows.withRows), então trocar a capa do álbum depois troca
     * a desta faixa junto. [cover] continua guardando a capa própria por
     * baixo, para desligar a referência voltar a ela. Ausente no JSON
     * antigo = capa própria, como sempre foi.
     */
    val useAlbumCover: Boolean = false,
) {
    /** A linha de crédito que a lista e o player desenham. */
    val artistLine: String get() = artists.joinToString(", ") { it.name }
}

/**
 * O registro das linhas locais, no MESMO arquivo de preferências do
 * MetadataEditStore (e por isso no backup junto com as edições), numa chave
 * própria ao lado.
 */
object LocalTrackStore {
    private const val PREF_NAME = "bitchord_metadata_overrides"
    private const val KEY = "local_tracks_json"

    @Volatile
    private var prefs: SharedPreferences? = null

    /** Sobe a cada publicação; a página usa como chave de remember. */
    @Volatile
    var version: Int = 0
        private set

    @Volatile
    private var rows: List<LocalTrack> = emptyList()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = p
        rows = decode(p.getString(KEY, null))
    }

    fun all(): List<LocalTrack> = rows

    fun forAlbum(albumId: String): List<LocalTrack> =
        rows.filter { it.albumId == albumId }.sortedBy { it.number }

    fun find(id: String?): LocalTrack? = id?.let { key -> rows.firstOrNull { it.id == key } }

    /** Grava (ou substitui, pelo id) e devolve o que ficou. */
    fun save(row: LocalTrack) {
        val next = rows.filterNot { it.id == row.id } + row
        publish(next)
        // Playlists e Curtidas do aparelho guardam cópia da linha: ela
        // acompanha tags, capa e reapontamento em vez de congelar.
        with(LocalTrackRows) {
            OfflinePlaylists.refresh(
                row.toSong(LocalTrackRows.albumCoverFor(row))
                    .copy(albumName = row.albumTitle),
            )
        }
    }

    fun remove(id: String) {
        if (rows.none { it.id == id }) return
        publish(rows.filterNot { it.id == id })
        OfflinePlaylists.detach(id)
    }

    fun rawJson(): String? = prefs?.getString(KEY, null)

    fun exportRows(): List<LocalTrack> = rows

    fun load(raw: String?): List<LocalTrack> = decode(raw)

    /** Mescla pelo id da linha; [replace] deixa só o que veio. */
    fun restore(incoming: List<LocalTrack>, replace: Boolean) {
        val next = if (replace) {
            incoming
        } else {
            val byId = LinkedHashMap<String, LocalTrack>()
            rows.forEach { byId[it.id] = it }
            incoming.forEach { byId[it.id] = it }
            byId.values.toList()
        }
        publish(next)
    }

    private fun publish(next: List<LocalTrack>) {
        rows = next.sortedWith(compareBy({ it.albumId }, { it.number }, { it.addedAt }))
        version++
        prefs?.edit()?.putString(KEY, encode(rows))?.apply()
    }

    private fun encode(list: List<LocalTrack>): String {
        val arr = JSONArray()
        list.forEach { row ->
            arr.put(
                JSONObject().apply {
                    put("id", row.id)
                    put("albumId", row.albumId)
                    row.albumTitle?.let { put("album", it) }
                    put("uri", row.uri)
                    row.path?.let { put("path", it) }
                    put("title", row.title)
                    put("number", row.number)
                    row.disc?.let { put("disc", it) }
                    row.durationText?.let { put("duration", it) }
                    row.cover?.let { put("cover", it) }
                    put("addedAt", row.addedAt)
                    if (row.explicit) put("explicit", true)
                    if (row.useAlbumCover) put("useAlbumCover", true)
                    val artists = JSONArray()
                    row.artists.forEach { artist ->
                        artists.put(
                            JSONObject().apply {
                                put("name", artist.name)
                                artist.browseId?.let { put("id", it) }
                            },
                        )
                    }
                    put("artists", artists)
                },
            )
        }
        return JSONObject().put("version", 1).put("rows", arr).toString()
    }

    private fun decode(raw: String?): List<LocalTrack> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONObject(raw).optJSONArray("rows") ?: return emptyList()
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val artists = o.optJSONArray("artists")?.let { a ->
                    List(a.length()) { j ->
                        val e = a.getJSONObject(j)
                        ArtistRef(
                            name = e.optString("name"),
                            browseId = e.optString("id").takeIf { it.isNotBlank() },
                        )
                    }
                }.orEmpty()
                LocalTrack(
                    id = o.getString("id"),
                    albumId = o.getString("albumId"),
                    albumTitle = o.optString("album").takeIf { it.isNotBlank() },
                    uri = o.getString("uri"),
                    path = o.optString("path").takeIf { it.isNotBlank() },
                    title = o.optString("title"),
                    artists = artists,
                    number = o.optInt("number", 1),
                    // Ausente no JSON antigo é sem disco, como sempre.
                    disc = if (o.has("disc") && !o.isNull("disc")) o.optInt("disc") else null,
                    durationText = o.optString("duration").takeIf { it.isNotBlank() },
                    cover = o.optString("cover").takeIf { it.isNotBlank() },
                    addedAt = o.optLong("addedAt"),
                    explicit = o.optBoolean("explicit"),
                    useAlbumCover = o.optBoolean("useAlbumCover"),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
