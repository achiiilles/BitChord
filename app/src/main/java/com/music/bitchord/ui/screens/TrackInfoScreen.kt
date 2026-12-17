package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.SongCredit
import com.music.bitchord.data.SongInfo
import com.music.bitchord.data.SongInfoRepository
import com.music.bitchord.data.metadata.LocalTrackRows
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.ExplicitBadge
import com.music.bitchord.ui.theme.ArtworkPalette
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * "Sobre a faixa": a página de detalhe da música.
 *
 * De cima para baixo: a capa quadrada (a mesma da página de álbum, no mesmo
 * lugar, do mesmo tamanho e com o mesmo raio), o cabeçalho com título, E,
 * artista e álbum, o cartão "Informações" (lançamento, duração, faixa) e os
 * créditos no desenho da folha "Ver créditos da música" do Spotify: seções
 * (Artista, Composição e letra, Produção e engenharia, Intérpretes, Outros,
 * Fontes), cada pessoa numa linha com o nome e o papel em texto menor embaixo,
 * sem bolinha, sem cartão e sem fio entre linhas, fechando com a linha da fonte.
 *
 * O artista do cabeçalho aparece de novo em "Artista" como "Artista principal",
 * como na folha do vídeo, que repete o artista do topo na primeira seção. Título
 * e álbum só no cabeçalho; "Explícito" é só o E ao lado do título; e a
 * procedência fica no rodapé, não nos créditos.
 *
 * É uma página de leitura. O que responde ao toque são três campos que levam a
 * outro lugar: cada nome de artista (quando o YouTube deu o id) e o nome do
 * álbum. Quem edita é o lápis da barra, e a barra é do host (MainActivity).
 *
 * Os rótulos estão em pt-BR, como a especificação pede. Os que ainda não existem
 * em strings.xml, para quando ele quiser traduzir (chave → pt / en):
 *   track_info_information → Informações / Information
 *   track_info_track       → Faixa / Track
 *   track_info_group_artist     → Artista / Artist
 *   track_info_group_written    → Composição e letra / Written by
 *   track_info_group_produced   → Produção e engenharia / Produced by
 *   track_info_group_performers → Intérpretes / Performers
 *   track_info_group_other      → Outros / Other
 *   track_info_group_sources    → Fontes / Sources
 *   track_info_main_artist      → Artista principal / Main artist
 *   track_info_source      → Metadados fornecidos por %1$s / Metadata provided by %1$s
 * "Lançamento" e "Duração" já existem (song_info_release e song_info_duration).
 */

// AS FOLGAS DA ESPECIFICAÇÃO ----------------------------------------------------
//
// A margem lateral não está aqui de propósito: é a ABOUT_GUTTER da página de
// álbum (22dp), para a capa e o texto caírem exatamente na coluna de lá.

/** Pé da capa → título. */
private val COVER_TO_TITLE = 12.dp

/** Título → artista. */
private val TITLE_TO_ARTIST = 8.dp

/** Artista → álbum. */
private val ARTIST_TO_ALBUM = 6.dp

/** Álbum → o primeiro cabeçalho de seção. */
private val ALBUM_TO_SECTION = 36.dp

/** Cabeçalho da seção → o cartão dela. */
private val HEADER_TO_GROUP = 10.dp

/** O respiro de dentro do cartão: nas laterais e entre a linha e o fio. */
private val GROUP_PADDING = 10.dp

/** O respiro de cada linha do cartão de informações; com o fio, dá 20dp entre linhas. */
private val ROW_PADDING = 10.dp

/** O último bloco de uma seção → o cabeçalho da seguinte. */
private val BETWEEN_SECTIONS = 32.dp

/** O respiro entre duas pessoas dentro de uma seção de créditos. */
private val CREDIT_ENTRY_GAP = 20.dp

/** Nome → papel, um embaixo do outro. */
private val CREDIT_NAME_TO_ROLE = 2.dp

/** A última linha → a fonte. */
private val BEFORE_SOURCE = 24.dp

/** O pé da página, para o mini player e a barra de baixo não cobrirem nada. */
private val BOTTOM_SPACE = 24.dp

/** O raio do cartão de informações. */
private val GROUP_SHAPE = RoundedCornerShape(14.dp)

/** As duas colunas da linha de informação: o rótulo respira, o valor pode quebrar. */
private const val LABEL_SHARE = 0.42f
private const val VALUE_SHARE = 0.58f
private val COLUMN_GAP = 16.dp

// OS TAMANHOS -------------------------------------------------------------------

private const val SECTION_HEADER_SIZE = 14f
private const val ROW_LABEL_SIZE = 13.5f
private const val ROW_VALUE_SIZE = 13.5f
private const val ALBUM_LINE_SIZE = 13.5f
private const val FOOTER_SIZE = 10.5f

/** Nome e papel de uma pessoa creditada: o nome 16sp, o papel 12sp embaixo. */
private const val CREDIT_NAME_SIZE = 16f
private const val CREDIT_ROLE_SIZE = 12f

/** Um degrau abaixo do secundário: é uma nota de rodapé, não um dado. */
private const val FOOTER_ALPHA = 0.72f

/**
 * O E é o da tracklist do álbum, o mesmo ExplicitBadge: a folga é a mesma que
 * ExplicitSongTitle usa (6dp), e o que se reserva no medidor é essa folga mais
 * o selo, que mede ~12,9dp (letra de 9,5sp, altura de maiúscula 0,705 e o
 * quadrado ocupando 0,52 dela, em SongText.kt 186-214).
 */
private const val BADGE_SCALE = 1.4f
private val BADGE_RESERVE = 25.dp
private val BADGE_GAP = 6.dp

/**
 * Onde o E encosta no alto da linha do título.
 *
 * O quadrado é baixo e o título é alto: alinhados pelo topo, o E fica pendurado
 * acima da linha. A folga é uma fração do próprio tamanho do título, então
 * acompanha o medidor sem número chutado.
 */
private const val BADGE_TOP_SHARE = 0.34f

// OS RÓTULOS --------------------------------------------------------------------

private const val LABEL_INFORMATION = "Informações"
private const val LABEL_SECTION_ARTIST = "Artista"
private const val LABEL_SECTION_WRITTEN = "Composição e letra"
private const val LABEL_SECTION_PRODUCTION = "Produção e engenharia"
private const val LABEL_SECTION_PERFORMERS = "Intérpretes"
private const val LABEL_SECTION_OTHER = "Outros"
private const val LABEL_SECTION_SOURCES = "Fontes"
private const val LABEL_MAIN_ARTIST = "Artista principal"
private const val LABEL_RELEASE = "Lançamento"
private const val LABEL_DURATION = "Duração"
private const val LABEL_TRACK = "Faixa"
private const val LABEL_COMPOSED = "Composição"
private const val LABEL_OPEN_ARTIST = "Abrir artista"
private const val LABEL_OPEN_ALBUM = "Abrir álbum"
private const val SOURCE_PREFIX = "Metadados fornecidos por "
private const val SOURCE_FILE_ONLY = "Metadados fornecidos pelo arquivo local"

private val DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d 'de' MMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

/**
 * A ordem das seções de crédito na página, a mesma da folha do Spotify: quem
 * canta, quem escreveu, quem produziu e gravou, quem tocou, o que sobrar e a
 * fonte. Uma seção sem ninguém não é desenhada.
 */
private val CREDIT_SECTION_ORDER = listOf(
    LABEL_SECTION_ARTIST,
    LABEL_SECTION_WRITTEN,
    LABEL_SECTION_PRODUCTION,
    LABEL_SECTION_PERFORMERS,
    LABEL_SECTION_OTHER,
    LABEL_SECTION_SOURCES,
)

/**
 * As funções de crédito do YouTube Music, nas duas línguas que o app fala hoje.
 * O papel vem escrito pela fonte, então é por palavra-chave que se acha cada um.
 * A ordem em que são consultadas é a prioridade: "Produção vocal" é produção
 * antes de vocal, "Gravadora" é fonte antes de produção, "Direitos autorais" é
 * fonte antes de composição. O que não cai em nenhuma delas vai para "Outros".
 */
private val SOURCE_ROLES = listOf(
    "gravadora", "label", "selo", "distribuid", "publisher", "editora", "copyright",
    "direitos", "fonograf", "record company", "source", "fonte", "℗", "©",
)
private val PRODUCTION_ROLES = listOf(
    "produc", "produç", "produtor", "produtora", "producer", "mix", "remix", "master",
    "engenheir", "engineer", "gravaç", "gravac", "record", "recording",
)
private val COMPOSITION_ROLES = listOf(
    "compos", "composer", "songwriter", "song writer", "written", "writer", "letra",
    "letrista", "lyric", "autor", "author", "escrit",
)
private val ARTIST_ROLES = listOf("artista", "artist")
private val PERFORMER_ROLES = listOf(
    "perform", "interpret", "intérprete", "interprete", "voz", "voice", "vocal", "vocais",
    "sing", "singer", "cantor", "cantora", "backing", "coro", "choir", "instrument",
)

/** Os instrumentos também são interpretação: é o que a pessoa tocou. */
private val INSTRUMENT_ROLES = listOf(
    "guitar", "violão", "violao", "bass", "baixo", "drum", "bateria", "piano", "keyboard",
    "teclado", "synth", "sintetizador", "program", "string", "corda", "percuss", "sax",
    "trompete", "trumpet", "flauta", "flute", "cello", "violino", "violin", "viola",
    "harpa", "harp", "harmônica", "harmonica",
)

/**
 * O papel escrito pela fonte → o nome que a tela usa. A fonte escreve em inglês
 * ou português; a chave é o pedaço em minúsculas que basta para reconhecer o
 * papel, e a ordem importa: o mais específico primeiro ("artista principal"
 * antes de "artista", "produção vocal" antes de "produção" e de "vocal",
 * "remix" antes de "mix", "master" e "mix" antes de "engineer"). O que não
 * estiver aqui fica como veio, com a primeira letra maiúscula.
 */
private val ROLE_LABELS = listOf(
    "artista principal" to "Artista principal",
    "main artist" to "Artista principal",
    "primary artist" to "Artista principal",
    "artista convidado" to "Artista convidado",
    "featured artist" to "Artista convidado",
    "featuring" to "Artista convidado",
    "produtor executivo" to "Produção executiva",
    "produção executiva" to "Produção executiva",
    "executive producer" to "Produção executiva",
    "produtor vocal" to "Produção vocal",
    "produção vocal" to "Produção vocal",
    "vocal producer" to "Produção vocal",
    "master" to "Masterização",
    "remix" to "Remix",
    "mix" to "Mixagem",
    "gravaç" to "Gravação",
    "gravac" to "Gravação",
    "recording" to "Gravação",
    "engenheir" to "Engenharia",
    "engineer" to "Engenharia",
    "produc" to "Produção",
    "produç" to "Produção",
    "produtor" to "Produção",
    "produtora" to "Produção",
    "compos" to "Composição",
    "composer" to "Composição",
    "songwriter" to "Composição",
    "song writer" to "Composição",
    "written" to "Composição",
    "writer" to "Composição",
    "autor" to "Composição",
    "author" to "Composição",
    "escrit" to "Composição",
    "letrista" to "Letra",
    "letra" to "Letra",
    "lyric" to "Letra",
    "vocais de apoio" to "Vocais de apoio",
    "backing vocal" to "Vocais de apoio",
    "vocais" to "Vocais",
    "vocal" to "Vocais",
    "voz" to "Vocais",
    "voice" to "Vocais",
    "singer" to "Voz",
    "cantor" to "Voz",
    "cantora" to "Voz",
    "perform" to "Interpretação",
    "interpret" to "Interpretação",
    "intérprete" to "Interpretação",
    "artista" to "Artista",
    "artist" to "Artista",
    "guitarra" to "Guitarra",
    "guitar" to "Guitarra",
    "violão" to "Violão",
    "violao" to "Violão",
    "baixo" to "Baixo",
    "bass" to "Baixo",
    "bateria" to "Bateria",
    "drum" to "Bateria",
    "piano" to "Piano",
    "teclados" to "Teclados",
    "teclado" to "Teclados",
    "keyboard" to "Teclados",
    "sintetizador" to "Sintetizador",
    "synth" to "Sintetizador",
    "program" to "Programação",
    "cordas" to "Cordas",
    "corda" to "Cordas",
    "string" to "Cordas",
)

// A TELA ------------------------------------------------------------------------

@Composable
fun TrackInfoScreen(
    song: Song,
    album: DetailPage?,
    palette: ArtworkPalette,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: () -> Unit,
) {
    var info by remember(song.videoId) {
        mutableStateOf<SongInfo?>(SongInfoRepository.cached(song.videoId))
    }
    LaunchedEffect(song.videoId) {
        if (info == null) info = SongInfoRepository.cachedOrLoad(song)
    }

    val edit = remember(song.videoId) { MetadataOverrides.trackEdit(song.videoId) }
    val extras = edit?.extras
    val albumId = album?.browseId ?: song.albumId
    val albumTitle = song.albumName?.takeIf { it.isNotBlank() } ?: album?.title
    val albumEdit = remember(albumId) {
        albumId?.let { MetadataOverrides.albumEdit(it) }
    }

    // A posição e o total são os da tracklist: o número da edição, o da linha do
    // celular, ou o lugar da faixa na lista do álbum.
    val songs = (album?.songs as? UiState.Success)?.data.orEmpty()
    val number = song.trackNumber
        ?: LocalTrackRows.row(song.videoId)?.number
        ?: songs.indexOfFirst { it.videoId == song.videoId }
            .takeIf { it >= 0 }
            ?.plus(1)
    val total = songs.size.takeIf { it > 0 }

    val release = releaseText(
        date = info?.releaseDate,
        year = info?.releaseYear,
        editedYear = albumEdit?.year?.toString(),
    )
    val duration = song.durationText?.trim()?.takeIf { it.isNotEmpty() }
    val track = number?.let { position ->
        total?.let { "$position de $it" } ?: position.toString()
    }

    // CRÉDITOS. O papel de cada nome vem do YouTube Music; a composição também
    // pode vir da edição dele, e aí ela vence. Cada pessoa entra na seção do
    // papel que tem (Artista, Composição e letra, Produção e engenharia,
    // Intérpretes, Outros, Fontes), com o nome e o papel embaixo. O artista do
    // cabeçalho entra em "Artista" como "Artista principal", como na folha do
    // vídeo, mesmo quando a fonte não repete isso.
    val credits = info?.credits.orEmpty()
    val headerArtists = song.artists.map { it.name }
        .ifEmpty { listOf(song.artist) }
        .filter { it.isNotBlank() }
    val sections = creditSections(credits, extras?.composer, headerArtists)

    val information = buildList {
        release?.let { add(InfoLine(LABEL_RELEASE, it)) }
        duration?.let { add(InfoLine(LABEL_DURATION, it)) }
        track?.let { add(InfoLine(LABEL_TRACK, it)) }
    }
    val source = sourceLine(
        youtube = info?.let { it.releaseDate != null || it.credits.isNotEmpty() } == true,
        file = song.localUri != null,
        edited = extras?.composer != null || albumEdit?.year != null,
    )

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().background(palette.background),
    ) {
        item(key = "track-info-head") {
            TrackHeader(
                song = song,
                albumCover = album?.thumbnailUrl,
                albumTitle = albumTitle,
                explicit = song.isExplicit == true,
                palette = palette,
                onOpenArtist = onOpenArtist,
                onOpenAlbum = onOpenAlbum,
            )
        }
        item(key = "track-info-body") {
            Column(Modifier.fillMaxWidth().padding(horizontal = ABOUT_GUTTER)) {
                val hasInfo = information.isNotEmpty()
                if (hasInfo) {
                    Spacer(Modifier.height(ALBUM_TO_SECTION))
                    GroupTitle(LABEL_INFORMATION, palette)
                    Spacer(Modifier.height(HEADER_TO_GROUP))
                    InfoCard(information, palette)
                }
                sections.forEachIndexed { index, section ->
                    Spacer(
                        Modifier.height(
                            if (hasInfo || index > 0) BETWEEN_SECTIONS else ALBUM_TO_SECTION,
                        ),
                    )
                    GroupTitle(section.title, palette)
                    Spacer(Modifier.height(HEADER_TO_GROUP))
                    CreditSectionList(section.people, palette)
                }
                if (source != null) {
                    Spacer(Modifier.height(BEFORE_SOURCE))
                    Text(
                        text = source,
                        fontSize = FOOTER_SIZE.sp,
                        color = palette.onBackgroundVariant.copy(alpha = FOOTER_ALPHA),
                    )
                }
                Spacer(Modifier.height(BOTTOM_SPACE))
            }
        }
    }
}

// O CABEÇALHO -------------------------------------------------------------------

@Composable
private fun TrackHeader(
    song: Song,
    albumCover: String?,
    albumTitle: String?,
    explicit: Boolean,
    palette: ArtworkPalette,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        // A MESMA capa da página de álbum, na mesma geometria: o topo já vem
        // do contentPadding da rota (listPadding, MainActivity.kt 2806), que é
        // o topBarContentPadding(); aqui não se reserva nada, senão o espaço da
        // barra conta duas vezes. A margem é a ABOUT_GUTTER, o lado é a largura
        // da janela menos as duas margens e o raio é o SLEEVE_SHAPE. É o
        // desenho de AlbumArtworkBackground (DetailScreen.kt 2509-2516).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ABOUT_GUTTER)
                .aspectRatio(1f)
                .clip(SLEEVE_SHAPE)
                .background(palette.elevated),
        ) {
            // A capa do álbum, não a da faixa: a página de álbum desenha
            // page.thumbnailUrl, e a capa editada do álbum vale para as faixas.
            (albumCover ?: song.thumbnailUrl)?.let { cover ->
                AsyncImage(
                    model = cover.artworkAt(HEADER_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Spacer(Modifier.height(COVER_TO_TITLE))
        TrackTitleLine(song.title, explicit, palette)
        Spacer(Modifier.height(TITLE_TO_ARTIST))
        Column(Modifier.fillMaxWidth().padding(horizontal = ABOUT_GUTTER)) {
            TrackArtistLine(song, palette, onOpenArtist)
            if (!albumTitle.isNullOrBlank()) {
                Spacer(Modifier.height(ARTIST_TO_ALBUM))
                val interaction = remember { MutableInteractionSource() }
                Text(
                    text = albumTitle,
                    fontSize = ALBUM_LINE_SIZE.sp,
                    color = palette.onBackgroundVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClickLabel = LABEL_OPEN_ALBUM,
                            role = Role.Button,
                            onClick = onOpenAlbum,
                        ),
                )
            }
        }
    }
}

/**
 * O título com o medidor da página de álbum — o maior tamanho em que o nome fecha
 * em no máximo duas linhas, com a última passando de metade da largura — e o E ao
 * lado direito do texto quando a faixa é explícita.
 *
 * O medidor recebe a largura já sem o que o E ocupa: sem isso um título de uma
 * linha quebraria ao ganhar o selo. Título longo quebra em duas linhas e nada é
 * cortado com reticências.
 */
@Composable
private fun TrackTitleLine(title: String, explicit: Boolean, palette: ArtworkPalette) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = ABOUT_GUTTER)) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val titleStyle = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            lineBreak = LineBreak.Heading,
        )
        val badgeReservePx = with(density) {
            if (explicit) BADGE_RESERVE.roundToPx() else 0
        }
        val availableWidthPx = (with(density) { maxWidth.roundToPx() } - badgeReservePx)
            .coerceAtLeast(1)
        val size = remember(title, availableWidthPx, density, titleStyle) {
            val minimumSp = 16f
            val maximumSp = 36f
            fun breaksWell(sizeSp: Float): Boolean {
                val result = measurer.measure(
                    text = title,
                    style = titleStyle.copy(fontSize = sizeSp.sp),
                    overflow = TextOverflow.Clip,
                    softWrap = true,
                    constraints = Constraints(maxWidth = availableWidthPx),
                )
                if (result.lineCount > 2) return false
                if (result.lineCount == 1) return true
                val used = result.getLineRight(result.lineCount - 1)
                return used >= availableWidthPx * 0.55f
            }
            var candidate = maximumSp
            while (candidate >= minimumSp) {
                if (breaksWell(candidate)) break
                candidate -= 1f
            }
            candidate.coerceAtLeast(minimumSp).sp
        }
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = title,
                style = titleStyle.copy(fontSize = size),
                color = palette.onBackground,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (explicit) {
                Spacer(Modifier.width(BADGE_GAP))
                // O E do app, o mesmo da tracklist e do cabeçalho do álbum, na
                // cor da linha secundária, que é como ExplicitSongTitle o
                // desenha ao lado do nome da faixa.
                ExplicitBadge(
                    color = palette.onBackgroundVariant,
                    modifier = Modifier.padding(top = (size.value * BADGE_TOP_SHARE).dp),
                    scale = BADGE_SCALE,
                )
            }
        }
    }
}

/** O crédito: cada nome abre a página dele quando o YouTube deu o id. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackArtistLine(
    song: Song,
    palette: ArtworkPalette,
    onOpenArtist: (String, String) -> Unit,
) {
    val artists = song.artists
    if (artists.isEmpty()) {
        if (song.artist.isBlank()) return
        Text(
            text = song.artist,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    FlowRow(modifier = Modifier.fillMaxWidth()) {
        artists.forEachIndexed { index, artist ->
            val id = artist.browseId?.takeIf { it.isNotBlank() }
            val interaction = remember(artist.browseId) { MutableInteractionSource() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = artist.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onBackground,
                    modifier = if (id != null) {
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClickLabel = LABEL_OPEN_ARTIST,
                                role = Role.Button,
                            ) { onOpenArtist(id, artist.name) }
                    } else {
                        Modifier
                    },
                )
                if (index < artists.lastIndex) {
                    Text(
                        text = ", ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.onBackground,
                    )
                }
            }
        }
    }
}

// AS SEÇÕES ---------------------------------------------------------------------

/** Uma linha do cartão de informações, na ordem em que aparece. */
private data class InfoLine(val label: String, val value: String)

/** Uma pessoa creditada e os papéis dela dentro da seção. */
private data class CreditPerson(val name: String, val roles: List<String>)

/** Uma seção de créditos: o título e as pessoas, na ordem em que a fonte deu. */
private data class CreditSection(val title: String, val people: List<CreditPerson>)

/** Os papéis de uma pessoa enquanto os créditos são ajuntados, sem repetir. */
private class CreditBucket(val name: String) {
    val roles = linkedSetOf<String>()
}

@Composable
private fun GroupTitle(title: String, palette: ArtworkPalette) {
    Text(
        text = title,
        fontSize = SECTION_HEADER_SIZE.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.onBackground,
        modifier = Modifier.padding(start = 4.dp),
    )
}

/** O cartão da seção de informações: o fundo agrupado, com um fio entre as linhas. */
@Composable
private fun GroupCard(palette: ArtworkPalette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GROUP_SHAPE)
            .background(palette.elevated),
        content = content,
    )
}

@Composable
private fun InfoCard(rows: List<InfoLine>, palette: ArtworkPalette) {
    GroupCard(palette) {
        rows.forEachIndexed { index, row ->
            if (index > 0) {
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
            InfoRow(row, palette)
        }
    }
}

/** Label à esquerda, valor à direita, os dois podendo quebrar. */
@Composable
private fun InfoRow(row: InfoLine, palette: ArtworkPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_PADDING, vertical = ROW_PADDING),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Start,
    ) {
        Text(
            text = row.label,
            fontSize = ROW_LABEL_SIZE.sp,
            color = palette.onBackgroundVariant,
            modifier = Modifier.weight(LABEL_SHARE),
        )
        Spacer(Modifier.width(COLUMN_GAP))
        Text(
            text = row.value,
            fontSize = ROW_VALUE_SIZE.sp,
            color = palette.onBackground,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(VALUE_SHARE),
        )
    }
}

/**
 * As pessoas de uma seção de créditos, uma embaixo da outra, sem cartão e sem
 * fio: o nome em 16sp e o papel em 12sp embaixo, no mesmo x do cabeçalho.
 * "Fontes" vem sem papel e assim fica só o nome, como na folha do vídeo; em
 * "Outros" o papel é o nome que a fonte deu. Nomes e papéis longos quebram a
 * linha, sem reticências.
 */
@Composable
private fun CreditSectionList(people: List<CreditPerson>, palette: ArtworkPalette) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
        verticalArrangement = Arrangement.spacedBy(CREDIT_ENTRY_GAP),
    ) {
        people.forEach { person -> CreditEntry(person, palette) }
    }
}

@Composable
private fun CreditEntry(person: CreditPerson, palette: ArtworkPalette) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = person.name,
            fontSize = CREDIT_NAME_SIZE.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onBackground,
        )
        if (person.roles.isNotEmpty()) {
            Spacer(Modifier.height(CREDIT_NAME_TO_ROLE))
            Text(
                text = person.roles.joinToString(", "),
                fontSize = CREDIT_ROLE_SIZE.sp,
                color = palette.onBackgroundVariant,
            )
        }
    }
}

// OS DADOS ----------------------------------------------------------------------

/**
 * O lançamento: a data completa em pt-BR quando o YouTube diz o dia ("4 de dez.
 * de 2026", nunca ISO), o ano quando só o ano existe, e nada quando não há nem um
 * nem outro. O ano da edição do álbum entra por último, que é o único caso em que
 * ele é o que o app sabe.
 */
private fun releaseText(date: String?, year: String?, editedYear: String?): String? {
    date?.takeIf { it.isNotBlank() }?.let { iso ->
        runCatching { LocalDate.parse(iso) }.getOrNull()
            ?.let { return it.format(DATE_FORMAT) }
    }
    return year?.takeIf { it.isNotBlank() }
        ?: editedYear?.takeIf { it.isNotBlank() }
}

/**
 * Os créditos da fonte nas seis seções da folha "Ver créditos da música" do
 * Spotify, na ordem de [CREDIT_SECTION_ORDER]. Cada pessoa aparece uma vez por
 * seção, com todos os papéis que ela tem ali, na ordem em que a fonte deu;
 * nomes múltiplos de um mesmo crédito viram uma linha cada, porque o parser já
 * os separa em [SongCredit.names]. Uma seção sem gente não aparece.
 *
 * [editedComposer], quando existe, vence a composição da fonte, como antes.
 * [headerArtists] entram em "Artista" como "Artista principal" mesmo sem a
 * fonte repetir: eles são os intérpretes da faixa. Em "Fontes" fica só o nome
 * (a gravadora, o selo, a editora), sem papel embaixo, como na folha do vídeo.
 */
private fun creditSections(
    credits: List<SongCredit>,
    editedComposer: String?,
    headerArtists: List<String>,
): List<CreditSection> {
    val buckets = CREDIT_SECTION_ORDER.associateWith { linkedMapOf<String, CreditBucket>() }

    credits.forEach { credit ->
        val section = sectionOf(credit.role)
        val bucket = buckets.getValue(section)
        val labels = roleParts(credit.role)
            .map(::roleLabel)
            .filter { it.isNotBlank() }
            .distinct()
        credit.names.forEach { raw ->
            val name = raw.trim()
            if (name.isEmpty()) return@forEach
            val entry = bucket.getOrPut(name.lowercase(Locale.ROOT)) { CreditBucket(name) }
            if (section != LABEL_SECTION_SOURCES) entry.roles.addAll(labels)
        }
    }

    headerArtists.forEach { raw ->
        val name = raw.trim()
        if (name.isEmpty()) return@forEach
        val bucket = buckets.getValue(LABEL_SECTION_ARTIST)
        val entry = bucket.getOrPut(name.lowercase(Locale.ROOT)) { CreditBucket(name) }
        if (entry.roles.isEmpty()) entry.roles.add(LABEL_MAIN_ARTIST)
    }

    if (!editedComposer.isNullOrBlank()) {
        val written = buckets.getValue(LABEL_SECTION_WRITTEN)
        written.clear()
        editedComposer.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { name ->
                written[name.lowercase(Locale.ROOT)] =
                    CreditBucket(name).apply { roles.add(LABEL_COMPOSED) }
            }
    }

    return CREDIT_SECTION_ORDER.map { title ->
        CreditSection(title, buckets.getValue(title).toPeople())
    }.filter { it.people.isNotEmpty() }
}

/** Em que seção o papel cai: a primeira família que casa, na ordem acima. */
private fun sectionOf(role: String): String {
    val parts = roleParts(role)
    return when {
        parts.any { matchesRole(it, SOURCE_ROLES) } -> LABEL_SECTION_SOURCES
        parts.any { matchesRole(it, PRODUCTION_ROLES) } -> LABEL_SECTION_PRODUCTION
        parts.any { matchesRole(it, COMPOSITION_ROLES) } -> LABEL_SECTION_WRITTEN
        parts.any { matchesRole(it, ARTIST_ROLES) } -> LABEL_SECTION_ARTIST
        parts.any { part ->
            matchesRole(part, PERFORMER_ROLES) || matchesRole(part, INSTRUMENT_ROLES)
        } -> LABEL_SECTION_PERFORMERS
        else -> LABEL_SECTION_OTHER
    }
}

private fun Map<String, CreditBucket>.toPeople(): List<CreditPerson> =
    values.map { CreditPerson(it.name, it.roles.toList()) }

/**
 * Um papel pode vir composto ("Composição, Letra"): cada pedaço vale sozinho.
 * O "&" só separa quando tem espaço dos dois lados, para "A&R" e "R&B" ficarem
 * inteiros.
 */
private fun roleParts(role: String): List<String> =
    role.split(',', '/').flatMap { it.split(" & ") }.map { it.trim() }.filter { it.isNotEmpty() }

private fun matchesRole(part: String, roles: List<String>): Boolean {
    val lower = part.lowercase(Locale.ROOT)
    return roles.any { lower.contains(it) }
}

/** O papel da fonte no nome que a tela usa; o desconhecido fica como veio. */
private fun roleLabel(role: String): String {
    val trimmed = role.trim()
    val lower = trimmed.lowercase(Locale.ROOT)
    ROLE_LABELS.firstOrNull { lower.contains(it.first) }?.let { return it.second }
    return trimmed.replaceFirstChar { it.uppercaseChar().toString() }
}

/**
 * De onde veio o que está na tela: o YouTube Music (lançamento e créditos), o
 * arquivo local (título, artista e duração de uma faixa do celular) e as edições
 * dele. A fonte só aparece quando há alguma.
 *
 * O selo e a gravadora que o editor guarda são outra coisa: um dado do disco, não
 * quem forneceu o texto desta página. Ver a nota no arquivo entregue.
 */
private fun sourceLine(youtube: Boolean, file: Boolean, edited: Boolean): String? {
    val parts = buildList {
        if (youtube) add("YouTube Music")
        if (file) add("arquivo local")
        if (edited) add("suas edições")
    }
    return when {
        parts.isEmpty() -> null
        parts.size == 1 && file && !youtube && !edited -> SOURCE_FILE_ONLY
        else -> SOURCE_PREFIX + parts.joinToString(" e ")
    }
}
