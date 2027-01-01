package com.music.bitchord.data.metadata

import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * O que foi editado numa faixa. Cada campo guarda também o que havia antes,
 * para restaurar sem rede e para reaplicar a camada quantas vezes for preciso
 * sem ela "comer" o valor original.
 */
data class TrackEdit(
    val title: String? = null,
    val artists: List<EditArtist>? = null,
    val number: Int? = null,
    /**
     * O disco editado à mão ("Disco 2" num álbum do catálogo, que não traz
     * disco nenhum). Null é "não mexi": vale o [originalDisc] ou o que a
     * faixa já carrega. Apagar o campo numa faixa cuja tag dizia disco 2
     * grava 1 — é o "sem disco" que a página lê, e o único jeito de a
     * sobrescrita dizer isso sem um terceiro estado.
     */
    val disc: Int? = null,
    val cover: String? = null,
    val originalTitle: String? = null,
    val originalArtist: String? = null,
    val originalArtists: List<EditArtist>? = null,
    val originalNumber: Int? = null,
    val originalDisc: Int? = null,
    val originalCover: String? = null,
    /** Conteúdo explícito; null deixa valer o que o catálogo diz. */
    val explicit: Boolean? = null,
    /** As letras editadas, em LRC. Vencem as fontes do player. */
    val lyrics: String? = null,
    /** O que só fica guardado. Ver [MetadataExtras]. */
    val extras: MetadataExtras? = null,
)

/**
 * Um artista dentro de uma edição: o nome que aparece e, quando ele veio da
 * busca do catálogo, a página dele.
 *
 * Com browseId o nome abre a página certa — no cabeçalho do álbum ele só é
 * tocável quando existe (DetailScreen), e no player o crédito sem id cai na
 * procura por nome exato que o app já faz. Sem browseId, o nome é só texto: é
 * o caso do nome digitado à mão, e o editor avisa isso na própria tela.
 *
 * [photo] é a foto da linha do resultado, guardada apenas para desenhar a
 * cápsula na lista; não é identidade de nada.
 */
data class EditArtist(
    val name: String,
    val browseId: String? = null,
    val photo: String? = null,
)

/** O mesmo para o álbum. A chave é o browseId "MPREb…". */
data class AlbumEdit(
    val title: String? = null,
    val artist: String? = null,
    val cover: String? = null,
    /**
     * A capa animada (vídeo) do álbum, como `file://` do app. A estática em
     * [cover] continua sendo o que o app todo mostra; esta só toca onde há
     * animação (o cabeçalho da página do álbum).
     */
    val animatedCover: String? = null,
    /**
     * A capa estática é retrato: a página do álbum abre o cabeçalho em 3:4 em
     * vez do quadrado. Detectado no editor ao escolher a foto; o resto do app
     * (miniaturas, mini player) continua quadrado.
     */
    val coverPortrait: Boolean = false,
    /**
     * O usuário escolheu a capa quadrada (1:1) mesmo havendo capa animada:
     * a página mostra a estática em 1:1 e a animada (automática ou manual)
     * só volta no retrato 3:4. Sem esta escolha, a animada manda no quadro,
     * como sempre. [coverPortrait] continua guardando o retrato da estática
     * por baixo da escolha, para voltar ao 3:4 ser só desligar isto.
     */
    val coverSquare: Boolean = false,
    /**
     * O usuário desligou a capa animada deste álbum (a automática ou a
     * manual): a página mostra só a estática, no quadro que ela tiver —
     * inclusive 3:4, sem a animada por cima. É uma preferência independente
     * do quadro ([coverSquare]/[coverPortrait] continuam guardando o dele):
     * religar devolve o comportamento automático de sempre. Ausente no JSON
     * antigo é false, ou seja, animada ligada como sempre foi.
     */
    val animatedCoverDisabled: Boolean = false,
    /**
     * O ponto focal da capa estática, 0..1 em cada eixo (0.5 = centro): é o
     * que o arrasto na capa do editor escolhe e o recorte `Crop` usa, para
     * nenhuma parte importante ficar fora do quadro.
     */
    val coverFocusX: Float = 0.5f,
    val coverFocusY: Float = 0.5f,
    /**
     * A cor de fundo personalizada da página (ARGB): quando ela existe, é a
     * cor-semente de que a paleta deriva fundo, textos e botões — a mesma
     * derivação de sempre, só que a partir desta cor em vez da capa. Null é a
     * cor automática que o app gera da capa, que é o que a página abre tendo
     * na primeira vez; quem quer outra entra no editor e escolhe.
     */
    val backgroundColor: Int? = null,
    val originalTitle: String? = null,
    val originalArtist: String? = null,
    val originalCover: String? = null,
    /**
     * O ano que a linha de informações mostra. Null deixa o original
     * valendo; 0 é o ano apagado no editor, e a linha fica sem ano.
     */
    val year: Int? = null,
    /** "album", "single", "ep" ou "compilation"; null deixa o que o subtítulo diz. */
    val releaseType: String? = null,
    /** O que só fica guardado. Ver [MetadataExtras]. */
    val extras: MetadataExtras? = null,
    /**
     * O E do cabeçalho quando ele mexeu; null deixa valer o que as faixas dizem
     * (alguma faixa explícita acende o E). Ver DetailScreen, ReleaseHeader.
     */
    val explicit: Boolean? = null,
    /**
     * ID da fonte do título escolhida na aba FONTES (null = a fonte do app).
     * Os ids embutidos são os do catálogo do editor; fonte importada pelo
     * usuário entra como "imported:" + hash do arquivo. Só tem efeito no
     * título do álbum; o resto do app (player, mini player, notificação)
     * continua com a fonte do sistema. Id sem arquivo neste aparelho
     * (importada removida, backup de outro aparelho) cai na fonte padrão.
     */
    val fontFamily: String? = null,
    /**
     * O peso do título na fonte escolhida (100..1000), do arrastador da aba
     * FONTES: contínuo no eixo wght quando a fonte é variável, encaixado
     * nos cortes quando ela é discreta. Null é o padrão da fonte (na fonte
     * do app, o ExtraBold de sempre). A escolha antiga, que era só peso da
     * fonte do app ("regular".."heavy" em [fontFamily]), migra para cá na
     * leitura do JSON, com [fontFamily] voltando a null.
     */
    val fontWeight: Int? = null,
    /**
     * O tamanho do título em porcentagem do tamanho de sempre (70..160),
     * do arrastador "Tamanho" da aba FONTES, logo abaixo do peso: fonte
     * de glifo pequeno no corpo (manuscrita importada) lia sumida mesmo
     * com a escala óptica por família, e quem decide o quanto ela cresce
     * é o usuário, álbum a álbum. Null é 100%, o tamanho de sempre; a
     * escala óptica continua por baixo e esta multiplica por cima.
     */
    val fontScale: Int? = null,
    /**
     * A descrição editada. Vence a do YouTube e a da Wikipédia na leitura da
     * página do álbum; null deixa as duas valendo e "" é a descrição
     * apagada no editor — a página fica sem descrição.
     */
    val description: String? = null,
    /** O id do artista escolhido na busca, para o crédito abrir a página certa. */
    val artistId: String? = null,
) {
    /**
     * Nenhuma edição de verdade: só originais (e, no máximo, um [artistId]
     * órfão, que só viaja junto do artista editado). É o teste do Pronto
     * para apagar a sobrescrita em vez de gravar uma vazia, e o da limpeza
     * de fonte removida para não deixar entrada fantasma só com originais.
     * Cor, fonte e o liga/desliga da animada contam como edição.
     */
    val isEmpty: Boolean
        get() = title == null && artist == null && cover == null &&
            animatedCover == null && !coverPortrait && !coverSquare &&
            !animatedCoverDisabled &&
            coverFocusX == 0.5f && coverFocusY == 0.5f &&
            backgroundColor == null && fontFamily == null && fontWeight == null &&
            fontScale == null &&
            year == null && releaseType == null &&
            explicit == null && description == null && extras == null
}

class MetadataSnapshot(
    val albums: Map<String, AlbumEdit> = emptyMap(),
    val tracks: Map<String, TrackEdit> = emptyMap(),
) {
    val isEmpty: Boolean get() = albums.isEmpty() && tracks.isEmpty()
}

/**
 * Os campos que o BitChord guarda mas ainda não mostra em lugar nenhum.
 *
 * Ficam juntos, e não espalhados pelo TrackEdit/AlbumEdit, para a tela poder dizer
 * uma vez só, no pé do "Avançado", que nada ali é lido ainda. [coverMaxSide] é
 * legado: a resolução da capa virou preferência global
 * (AppSettings.coverMaxSide, semeada uma vez daqui), e o campo fica só para
 * backup antigo continuar legível — nenhum caminho novo o lê como fonte.
 */
data class MetadataExtras(
    val genre: String? = null,
    val isrc: String? = null,
    val label: String? = null,
    val copyright: String? = null,
    val composer: String? = null,
    val comment: String? = null,
    val upc: String? = null,
    val coverMaxSide: Int? = null,
) {
    val isEmpty: Boolean
        get() = genre == null && isrc == null && label == null && copyright == null &&
            composer == null && comment == null && upc == null && coverMaxSide == null

    /** Sem espaço nas pontas, e vazio vira nulo: é o que o editor grava. */
    fun normalized(): MetadataExtras = MetadataExtras(
        genre = genre?.trim()?.takeIf { it.isNotEmpty() },
        isrc = isrc?.trim()?.takeIf { it.isNotEmpty() },
        label = label?.trim()?.takeIf { it.isNotEmpty() },
        copyright = copyright?.trim()?.takeIf { it.isNotEmpty() },
        composer = composer?.trim()?.takeIf { it.isNotEmpty() },
        comment = comment?.trim()?.takeIf { it.isNotEmpty() },
        upc = upc?.trim()?.takeIf { it.isNotEmpty() },
        coverMaxSide = coverMaxSide,
    )
}

/** Os quatro tipos que a linha de informações sabe nomear. */
object ReleaseTypes {
    const val ALBUM = "album"
    const val SINGLE = "single"
    const val EP = "ep"
    const val COMPILATION = "compilation"
    val all = listOf(ALBUM, SINGLE, EP, COMPILATION)
}

/**
 * A camada de sobrescritas na leitura: aplicada no ponto único por onde toda
 * leitura do app passa (ver [com.music.bitchord.data.YtMusicRepository]), ela
 * vale para qualquer tela, para a fila e para o player sem que nenhum ponto de
 * chamada saiba que ela existe.
 *
 * Com o snapshot vazio, [apply] devolve o próprio valor recebido: o
 * comportamento é o de hoje, sem cópia e sem custo.
 */
object MetadataOverrides {

    @Volatile
    var snapshot: MetadataSnapshot = MetadataSnapshot()
        private set

    /** Sobe a cada publicação; a tela usa como chave de remember. */
    @Volatile
    var version: Int = 0
        private set

    private val mutableVersionFlow = MutableStateFlow(0)

    /**
     * A mesma [version], como fluxo: quem vive fora da composição — o
     * serviço de reprodução tingindo a notificação — fica sabendo de uma
     * edição na hora, em vez de só na próxima faixa.
     */
    val versionFlow: StateFlow<Int> = mutableVersionFlow

    fun publish(next: MetadataSnapshot) {
        snapshot = next
        version++
        mutableVersionFlow.value = version
    }

    fun albumEdit(browseId: String?): AlbumEdit? = browseId?.let { snapshot.albums[it] }

    /**
     * Quem sabe a que álbum pertence uma faixa. O app instala com os registros
     * de download: uma linha do feed chega só com o videoId, e sem o álbum a
     * capa editada dele não teria a quem perguntar.
     */
    @Volatile private var trackAlbum: ((String) -> String?)? = null

    fun installTrackAlbumResolver(resolver: (String) -> String?) {
        trackAlbum = resolver
    }

    /** O álbum desta faixa pelo resolvedor instalado, se ele souber. */
    fun albumIdForTrack(videoId: String?): String? =
        videoId?.let { trackAlbum?.invoke(it) }

    fun trackEdit(videoId: String?): TrackEdit? = videoId?.let { snapshot.tracks[it] }
    fun numberFor(videoId: String?): Int? = trackEdit(videoId)?.number
    fun discFor(videoId: String?): Int? = trackEdit(videoId)?.disc

    // ---- os aplicadores ------------------------------------------------

    fun song(s: Song, albumId: String? = null): Song {
        val e = snapshot.tracks[s.videoId]
        // [albumId] é o dono da página de onde a linha veio: a linha de uma
        // página de álbum não traz sempre o próprio álbum no crédito, e sem ele
        // a capa editada do álbum não teria a quem perguntar. O id que a linha
        // já tiver continua vencendo.
        val album = albumEdit(s.albumId ?: albumId ?: trackAlbum?.invoke(s.videoId))
        if (e == null && album == null) return s
        val edited = e?.artists
        // A capa editada do álbum vale para todas as faixas dele; a capa
        // própria da faixa, quando existe, vence a do álbum.
        val albumCover = album?.cover
        return s.copy(
            title = e?.title ?: e?.originalTitle ?: s.title,
            artist = edited?.joinToString(", ") { it.name } ?: e?.originalArtist ?: s.artist,
            // A lista editada carrega o id de cada um: o crédito passa a abrir
            // a página certa, e o artistId volta a ser o do primeiro.
            artists = edited?.map { ArtistRef(it.name, it.browseId) } ?: s.artists,
            artistId = if (edited != null) edited.firstOrNull()?.browseId else s.artistId,
            trackNumber = e?.number ?: e?.originalNumber ?: s.trackNumber,
            discNumber = e?.disc ?: e?.originalDisc ?: s.discNumber,
            // O explícito editado vale nas telas; o E do cabeçalho do álbum é
            // "alguma faixa explícita" (DetailScreen.kt:1698), então marcar uma
            // faixa acende o E do álbum dela.
            isExplicit = e?.explicit ?: s.isExplicit,
            albumName = album?.let { it.title ?: it.originalTitle } ?: s.albumName,
            // A capa da faixa vence a do álbum; sem nenhuma das duas, fica a
            // miniatura original da linha.
            thumbnailUrl = e?.cover ?: albumCover ?: s.thumbnailUrl,
        )
    }

    fun songs(list: List<Song>, albumId: String? = null): List<Song> =
        if (snapshot.isEmpty) list else list.map { song(it, albumId) }

    fun shelfItem(item: ShelfItem): ShelfItem {
        // Card de faixa: "Recentes", Quick picks e Listen again chegam aqui com
        // videoId e sem browseId, um por linha de música. O card de álbum tem
        // browseId e nenhum videoId, então os dois caminhos não se atropelam.
        if (item.browseId == null) {
            val e = trackEdit(item.videoId)
            // A capa editada do álbum vale para as linhas de faixa também.
            val album = albumEdit(item.videoId?.let { trackAlbum?.invoke(it) })
            if (e == null && album == null) return item
            return item.copy(
                title = e?.title ?: e?.originalTitle ?: item.title,
                subtitle = e?.let { trackCreditReplaced(item.subtitle, it) } ?: item.subtitle,
                thumbnailUrl = e?.cover ?: album?.cover ?: e?.originalCover ?: item.thumbnailUrl,
            )
        }
        val a = albumEdit(item.browseId) ?: return item
        return item.copy(
            title = a.title ?: a.originalTitle ?: item.title,
            subtitle = creditReplaced(item.subtitle, a),
            // Editada vence; sem edição de capa, a cópia local do download
            // (file:/content:) vence o original remoto guardado.
            thumbnailUrl = a.cover
                ?: item.thumbnailUrl?.takeIf {
                    it.startsWith("file:") || it.startsWith("content:")
                }
                ?: a.originalCover ?: item.thumbnailUrl,
        )
    }

    fun browseItem(item: BrowseItem): BrowseItem {
        val a = albumEdit(item.browseId) ?: return item
        return item.copy(
            title = a.title ?: a.originalTitle ?: item.title,
            subtitle = creditReplaced(item.subtitle, a),
            thumbnailUrl = a.cover
                ?: item.thumbnailUrl?.takeIf {
                    it.startsWith("file:") || it.startsWith("content:")
                }
                ?: a.originalCover ?: item.thumbnailUrl,
        )
    }

    fun searchResult(row: SearchResult): SearchResult = when (row) {
        is SearchResult.TopTrack -> SearchResult.TopTrack(song(row.song))
        is SearchResult.Track -> SearchResult.Track(song(row.song))
        is SearchResult.Browse -> SearchResult.Browse(browseItem(row.item))
    }

    /**
     * O crédito num card vem numa linha composta pelo parser
     * ("Artista · Álbum · 2024"). Só o primeiro pedaço é trocado, e só quando
     * ele é mesmo o artista antigo — assim um card de playlist, que não casa
     * com nada, sai idêntico.
     */
    private fun creditReplaced(subtitle: String, a: AlbumEdit): String {
        val old = a.originalArtist ?: return subtitle
        val new = a.artist ?: old
        if (new == old) return subtitle
        val cut = subtitle.indexOfAny(charArrayOf('\u2022', '\u00B7'))   // • e ·
        if (cut < 0) return if (subtitle.trim() == old) new else subtitle
        val head = subtitle.substring(0, cut).trim()
        if (head != old) return subtitle
        return new + subtitle.substring(cut)
    }

    /**
     * O crédito de um card de faixa. O título editado não encosta nele; o artista
     * editado troca só o pedaço que é o artista. A linha de Recentes vem só com o
     * nome ("Nicki Minaj") e a de um card de duas linhas vem composta
     * ("Música • Nicki Minaj"), e as duas caem na mesma regra.
     */
    private fun trackCreditReplaced(subtitle: String, e: TrackEdit): String {
        val old = e.originalArtist ?: return subtitle
        val new = e.artists?.joinToString(", ") { it.name } ?: return subtitle
        if (new == old) return subtitle
        val cut = subtitle.indexOfAny(charArrayOf('\u2022', '\u00B7'))   // • e ·
        if (cut < 0) return if (subtitle.trim() == old) new else subtitle
        val head = subtitle.substring(0, cut).trim()
        if (head == old) return new + subtitle.substring(cut)
        val tail = subtitle.substring(cut + 1).trim()
        if (tail == old) return subtitle.substring(0, cut + 1) + " " + new
        return subtitle
    }

    /**
     * O despacho por tipo. Chamado uma vez por leitura, então tudo o que sai
     * do repositório sai já editado — inclusive o que entra na fila do
     * player, que é montado a partir dessas mesmas linhas.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> apply(value: T, albumId: String? = null): T {
        if (snapshot.isEmpty) return value          // caminho de hoje, sem custo
        return when (value) {
            is Song -> song(value, albumId)
            is HomeShelf -> value.copy(items = value.items.map(::shelfItem))
            is KeyedMix -> value.copy(item = shelfItem(value.item))
            is YtMusicRepository.SongPage -> value.copy(
                songs = songs(value.songs, albumId),
                suggested = songs(value.suggested),
                sections = value.sections.map { it.copy(items = it.items.map(::shelfItem)) },
            )
            is YtMusicRepository.SearchPage -> value.copy(rows = value.rows.map(::searchResult))
            is HomeFeed -> value.copy(
                shelves = value.shelves.map { s -> s.copy(items = s.items.map(::shelfItem)) },
            )
            is LibraryPage -> value.copy(
                likedSongs = songs(value.likedSongs),
                librarySongs = songs(value.librarySongs),
                shelves = value.shelves.map { s -> s.copy(items = s.items.map(::shelfItem)) },
            )
            is ArtistPage -> value.copy(
                songs = songs(value.songs),
                sections = value.sections.map { s -> s.copy(items = s.items.map(::shelfItem)) },
            )
            is List<*> -> when (value.firstOrNull()) {
                is Song, is ShelfItem, is SearchResult, is KeyedMix, is HomeShelf ->
                    value.map { apply(it) }
                else -> value                        // List<String> de sugestões, ids, etc.
            }
            else -> value                            // Unit, Map, Boolean, String…
        } as T
    }
}
