package com.music.bitchord.data.metadata

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * As sobrescritas de metadados em disco: SharedPreferences com um JSON único,
 * o mesmo molde do [com.music.bitchord.data.OfflinePlaylists].
 *
 * Escritas síncronas: cada edição é gravada no disco antes de retornar
 * (commit, não apply). O app é reinstalado a cada build, e uma gravação
 * assíncrona pendente sumia quando o processo morria logo depois de fechar o
 * editor (#250).
 *
 * O bloco "o" de cada entrada guarda o valor original no momento da edição:
 * é ele que faz o "Restaurar" funcionar sem rede e que permite reaplicar a
 * camada várias vezes sem ela "comer" o original.
 */
object MetadataEditStore {
    private const val PREF_NAME = "bitchord_metadata_overrides"
    private const val KEY_JSON = "overrides_json"

    /** Os cortes da aba FONTES antiga e o peso de cada um. Ver o decode. */
    private val LEGACY_FONT_WEIGHTS = mapOf(
        "regular" to 400,
        "medium" to 500,
        "semibold" to 600,
        "bold" to 700,
        "heavy" to 800,
    )

    /**
     * As fontes cortadas na limpa do catálogo (48 → 29 círculos) e a prima
     * que ficou no lugar de cada uma, com a faixa de peso dela. Álbum que
     * já usava uma cortada abre com a prima, nunca volta à Padrão de
     * surpresa, e o próximo salvamento já grava o id novo. Vale para o
     * JSON gravado e para backup antigo, que lê pelo mesmo decode.
     */
    private val CUT_FONT_REMAP = mapOf(
        "bodoni-sc" to ("bodoni-moda" to 400..900),
        "lobster" to ("pacifico" to 400..400),
        "pinyon-script" to ("great-vibes" to 400..400),
        "metal-mania" to ("pirata-one" to 400..400),
        "rubik-glitch" to ("silkscreen" to 700..700),
        "michroma" to ("unbounded" to 200..900),
        "chakra-petch" to ("audiowide" to 400..400),
        "megrim" to ("orbitron" to 400..900),
        "codystar" to ("silkscreen" to 700..700),
        "marcellus" to ("italiana" to 400..400),
        "poiret-one" to ("limelight" to 400..400),
        "fascinate" to ("shrikhand" to 400..400),
        "keania-one" to ("anton" to 400..400),
        "knewave" to ("permanent-marker" to 400..400),
        "monoton" to ("limelight" to 400..400),
        "six-caps" to ("archivo-condensed" to 100..900),
        "vast-shadow" to ("rye" to 400..400),
        "ewert" to ("rye" to 400..400),
        "black-ops" to ("stardos" to 700..700),
    )

    private lateinit var prefs: SharedPreferences
    private val state = MutableStateFlow(MetadataSnapshot())

    /** Lê o disco e publica na camada. Uma vez, no início do processo. */
    fun init(context: Context) {
        if (this::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val loaded = decode(prefs.getString(KEY_JSON, null))
        state.value = loaded
        MetadataOverrides.publish(loaded)
    }

    /** edit null apaga a sobrescrita daquela faixa. */
    fun saveTrack(videoId: String, edit: TrackEdit?) {
        mutate { snap ->
            val tracks = snap.tracks.toMutableMap()
            if (edit == null) tracks.remove(videoId) else tracks[videoId] = edit
            MetadataSnapshot(snap.albums, tracks)
        }
    }

    /** edit null apaga a sobrescrita daquele álbum. */
    fun saveAlbum(browseId: String, edit: AlbumEdit?) {
        mutate { snap ->
            val albums = snap.albums.toMutableMap()
            if (edit == null) albums.remove(browseId) else albums[browseId] = edit
            MetadataSnapshot(albums, snap.tracks)
        }
    }

    /**
     * Fonte importada removida: todo álbum que apontava para ela volta à
     * fonte padrão (sem fonte e sem peso) no disco, na hora. Quem só tem o
     * id órfão vindo de backup não passa por aqui; a resolução do título
     * cai no padrão sozinha nesse caso.
     */
    fun scrubTitleFont(fontId: String) {
        if (!this::prefs.isInitialized) return
        if (state.value.albums.values.none { it.fontFamily == fontId }) return
        mutate { snap ->
            MetadataSnapshot(
                albums = snap.albums.mapNotNull { (id, edit) ->
                    if (edit.fontFamily != fontId) {
                        id to edit
                    } else {
                        // Álbum cuja única edição era a fonte removida não
                        // fica como entrada fantasma só com originais: se
                        // o scrub esvazia a edição (o mesmo teste do
                        // Pronto, AlbumEdit.isEmpty), a entrada sai
                        // inteira.
                        edit.copy(fontFamily = null, fontWeight = null)
                            .takeUnless { it.isEmpty }
                            ?.let { id to it }
                    }
                }.toMap(),
                tracks = snap.tracks,
            )
        }
    }

    /** "Restaurar tudo": o snapshot vazio é o comportamento de hoje. */
    fun clear() {
        mutate { MetadataSnapshot() }
    }

    /**
     * O JSON como está gravado: é ele, e não uma segunda escrita, que vai
     * dentro do pacote de backup. Mesmo formato version 2 que o app grava,
     * então quem lê é o [decode] de sempre.
     */
    fun rawJson(): String? =
        if (this::prefs.isInitialized) prefs.getString(KEY_JSON, null) else null

    /** Lê um JSON de edições; vazio quando não há nada legível. */
    fun load(raw: String?): MetadataSnapshot = decode(raw)

    /**
     * [incoming] por cima do que já existe, ou no lugar dele. A gravação no
     * disco segue o caminho de sempre: o coletor do state persiste o estado
     * novo, e [MetadataOverrides] é publicado aqui dentro do mutate.
     */
    fun restore(incoming: MetadataSnapshot, replace: Boolean) {
        mutate { current ->
            if (replace) {
                incoming
            } else {
                MetadataSnapshot(
                    albums = current.albums + incoming.albums,
                    tracks = current.tracks + incoming.tracks,
                )
            }
        }
    }

    private fun mutate(change: (MetadataSnapshot) -> MetadataSnapshot) {
        synchronized(this) {
            val next = change(state.value)
            state.value = next
            MetadataOverrides.publish(next)
            persist(next)
        }
    }

    private fun persist(snap: MetadataSnapshot) {
        val albums = JSONObject()
        snap.albums.forEach { (id, e) ->
            albums.put(
                id,
                JSONObject().apply {
                    e.title?.let { put("title", it) }
                    e.artist?.let { put("artist", it) }
                    e.cover?.let { put("cover", it) }
                    e.animatedCover?.let { put("animatedCover", it) }
                    if (e.coverPortrait) put("coverPortrait", true)
                    if (e.coverSquare) put("coverSquare", true)
                    if (e.animatedCoverDisabled) put("animatedCoverDisabled", true)
                    if (e.coverFocusX != 0.5f) put("coverFocusX", e.coverFocusX.toDouble())
                    if (e.coverFocusY != 0.5f) put("coverFocusY", e.coverFocusY.toDouble())
                    e.backgroundColor?.let { put("backgroundColor", it) }
                    e.fontFamily?.let { put("fontFamily", it) }
                    e.fontWeight?.let { put("fontWeight", it) }
                    e.fontScale?.let { put("fontScale", it) }
                    e.year?.let { put("year", it) }
                    e.releaseType?.let { put("type", it) }
                    e.explicit?.let { put("explicit", it) }
                    e.description?.let { put("desc", it) }
                    e.artistId?.let { put("artistId", it) }
                    putExtras(this, e.extras)
                    val o = JSONObject()
                    e.originalTitle?.let { o.put("title", it) }
                    e.originalArtist?.let { o.put("artist", it) }
                    e.originalCover?.let { o.put("cover", it) }
                    if (o.length() > 0) put("o", o)
                },
            )
        }
        val tracks = JSONObject()
        snap.tracks.forEach { (id, e) ->
            tracks.put(
                id,
                JSONObject().apply {
                    e.title?.let { put("title", it) }
                    e.artists?.let { putArtists(this, "artists", it) }
                    e.number?.let { put("number", it) }
                    e.disc?.let { put("disc", it) }
                    e.cover?.let { put("cover", it) }
                    e.explicit?.let { put("explicit", it) }
                    e.lyrics?.let { put("lyrics", it) }
                    putExtras(this, e.extras)
                    val o = JSONObject()
                    e.originalTitle?.let { o.put("title", it) }
                    e.originalArtist?.let { o.put("artist", it) }
                    e.originalArtists?.let { putArtists(o, "artists", it) }
                    e.originalNumber?.let { o.put("number", it) }
                    e.originalDisc?.let { o.put("disc", it) }
                    e.originalCover?.let { o.put("cover", it) }
                    if (o.length() > 0) put("o", o)
                },
            )
        }
        val root = JSONObject()
            .put("version", 2)
            .put("albums", albums)
            .put("tracks", tracks)
        prefs.edit().putString(KEY_JSON, root.toString()).commit()
    }

    private fun decode(raw: String?): MetadataSnapshot {
        if (raw.isNullOrBlank()) return MetadataSnapshot()
        return try {
            val root = JSONObject(raw)
            val albums = root.optJSONObject("albums")?.let { obj ->
                buildMap {
                    obj.keys().forEach { id ->
                        val e = obj.getJSONObject(id)
                        val o = e.optJSONObject("o")
                        put(
                            id,
                            AlbumEdit(
                                title = e.optStringOrNull("title"),
                                artist = e.optStringOrNull("artist"),
                                cover = e.optStringOrNull("cover"),
                                animatedCover = e.optStringOrNull("animatedCover"),
                                coverPortrait = e.optBoolean("coverPortrait", false),
                                coverSquare = e.optBoolean("coverSquare", false),
                                animatedCoverDisabled = e.optBoolean(
                                    "animatedCoverDisabled",
                                    false,
                                ),
                                coverFocusX = e.optDouble("coverFocusX", 0.5).toFloat(),
                                coverFocusY = e.optDouble("coverFocusY", 0.5).toFloat(),
                                backgroundColor = e.optIntOrNull("backgroundColor"),
                                // Migração da aba FONTES antiga: o id era
                                // só o peso da fonte do app. Ele vira
                                // fonte padrão (null) com o peso
                                // equivalente, sem perder a escolha.
                                // Fonte cortada na limpa do catálogo vira
                                // a prima que ficou (CUT_FONT_REMAP).
                                fontFamily = e.optStringOrNull("fontFamily")
                                    ?.takeUnless { it in LEGACY_FONT_WEIGHTS }
                                    ?.let { CUT_FONT_REMAP[it]?.first ?: it },
                                fontWeight = (
                                    e.optIntOrNull("fontWeight")
                                        ?: e.optStringOrNull("fontFamily")
                                            ?.let { LEGACY_FONT_WEIGHTS[it] }
                                    )?.let { weight ->
                                    // Peso preso à faixa da prima: o da
                                    // cortada pode nem existir nela.
                                    val range = e.optStringOrNull("fontFamily")
                                        ?.let { CUT_FONT_REMAP[it]?.second }
                                    if (range == null) weight else weight.coerceIn(range)
                                },
                                // Ausente é 100% (null); valor fora da
                                // faixa do arrastador (backup editado à
                                // mão) entra preso nela.
                                fontScale = e.optIntOrNull("fontScale")
                                    ?.coerceIn(70, 160)
                                    ?.takeIf { it != 100 },
                                // O "coverAll" de JSON antigo é ignorado: a
                                // capa do álbum vale sempre para as faixas.
                                year = e.optIntOrNull("year"),
                                releaseType = e.optStringOrNull("type"),
                                extras = e.optExtras(),
                                explicit = if (e.has("explicit")) e.optBoolean("explicit") else null,
                                description = e.optStringOrNull("desc"),
                                artistId = e.optStringOrNull("artistId"),
                                originalTitle = o?.optStringOrNull("title"),
                                originalArtist = o?.optStringOrNull("artist"),
                                originalCover = o?.optStringOrNull("cover"),
                            ),
                        )
                    }
                }
            }.orEmpty()
            val tracks = root.optJSONObject("tracks")?.let { obj ->
                buildMap {
                    obj.keys().forEach { id ->
                        val e = obj.getJSONObject(id)
                        val o = e.optJSONObject("o")
                        put(
                            id,
                            TrackEdit(
                                title = e.optStringOrNull("title"),
                                artists = e.optArtists("artists"),
                                number = e.optIntOrNull("number"),
                                // Ausente no JSON antigo (e no backup dele)
                                // é null: sem disco editado, como sempre.
                                disc = e.optIntOrNull("disc"),
                                cover = e.optStringOrNull("cover"),
                                explicit = if (e.has("explicit")) e.optBoolean("explicit") else null,
                                lyrics = e.optStringOrNull("lyrics"),
                                extras = e.optExtras(),
                                originalTitle = o?.optStringOrNull("title"),
                                originalArtist = o?.optStringOrNull("artist"),
                                originalArtists = o?.optArtists("artists"),
                                originalNumber = o?.optIntOrNull("number"),
                                originalDisc = o?.optIntOrNull("disc"),
                                originalCover = o?.optStringOrNull("cover"),
                            ),
                        )
                    }
                }
            }.orEmpty()
            MetadataSnapshot(albums, tracks)
        } catch (e: Exception) {
            MetadataSnapshot()
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key) else null

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    /**
     * Os artistas nos dois formatos, lado a lado: "artists" continua sendo o
     * array de nomes que já está gravado hoje — um app anterior a esta mudança
     * segue lendo — e "artistList" guarda o nome com o id e a foto.
     */
    private fun putArtists(target: JSONObject, key: String, list: List<EditArtist>) {
        target.put(key, JSONArray(list.map { it.name }))
        val full = JSONArray()
        list.forEach { a ->
            val o = JSONObject()
            o.put("name", a.name)
            a.browseId?.let { o.put("id", it) }
            a.photo?.let { o.put("photo", it) }
            full.put(o)
        }
        target.put(key + "List", full)
    }

    /**
     * Lê "artistList" quando ele existe; quando não existe, lê os nomes de
     * "artists" e devolve cada um sem id — é a migração de quem já editou antes
     * desta mudança: a edição continua, só o link é que não existia.
     */
    private fun JSONObject.optArtists(key: String): List<EditArtist>? {
        optJSONArray(key + "List")?.let { arr ->
            val out = ArrayList<EditArtist>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optStringOrNull("name").orEmpty()
                if (name.isNotEmpty()) {
                    out += EditArtist(name, o.optStringOrNull("id"), o.optStringOrNull("photo"))
                }
            }
            return out
        }
        val names = optJSONArray(key) ?: return null
        val out = ArrayList<EditArtist>(names.length())
        for (i in 0 until names.length()) {
            val name = names.optString(i).trim()
            if (name.isNotEmpty()) out += EditArtist(name)
        }
        return out
    }

    /**
     * Os campos guardados, num objeto "x". Sem nenhum deles, nada é escrito: um
     * álbum editado só no título continua com o mesmo JSON de antes.
     */
    private fun putExtras(target: JSONObject, extras: MetadataExtras?) {
        val x = extras?.normalized() ?: return
        if (x.isEmpty) return
        target.put(
            "x",
            JSONObject().apply {
                x.genre?.let { put("genre", it) }
                x.isrc?.let { put("isrc", it) }
                x.label?.let { put("label", it) }
                x.copyright?.let { put("copyright", it) }
                x.composer?.let { put("composer", it) }
                x.comment?.let { put("comment", it) }
                x.upc?.let { put("upc", it) }
                x.coverMaxSide?.let { put("coverMaxSide", it) }
            },
        )
    }

    /** null quando o objeto "x" não existe ou está vazio. */
    private fun JSONObject.optExtras(): MetadataExtras? {
        val x = optJSONObject("x") ?: return null
        val extras = MetadataExtras(
            genre = x.optStringOrNull("genre"),
            isrc = x.optStringOrNull("isrc"),
            label = x.optStringOrNull("label"),
            copyright = x.optStringOrNull("copyright"),
            composer = x.optStringOrNull("composer"),
            comment = x.optStringOrNull("comment"),
            upc = x.optStringOrNull("upc"),
            coverMaxSide = x.optIntOrNull("coverMaxSide"),
        )
        return extras.takeUnless { it.isEmpty }
    }
}
