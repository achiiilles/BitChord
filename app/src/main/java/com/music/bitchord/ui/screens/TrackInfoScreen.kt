package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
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
import com.music.bitchord.ui.components.miniPlayerTone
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
 * créditos agrupados como no Apple Music: "Interpretação", "Composição e letra"
 * e "Produção e engenharia", cada pessoa com a bolinha das iniciais, o nome e os
 * papéis embaixo. O cartão de uma pessoa só é uma pílula com fio; os de várias,
 * um retângulo mais arredondado, os dois no tom do mini player.
 *
 * Nada se repete: título, artista e álbum só no cabeçalho — não existe mais o
 * bloco "METADADOS"; "Explícito" é só o E ao lado do título; e o YouTube Music
 * não é citado no rodapé, que só fala do arquivo local e das edições.
 *
 * É uma página de leitura. O que responde ao toque são três campos que levam a
 * outro lugar: cada nome de artista (quando o YouTube deu o id) e o nome do
 * álbum. Quem edita é o lápis da barra, e a barra é do host (MainActivity).
 *
 * Os rótulos estão em pt-BR, como a especificação pede. Os que ainda não existem
 * em strings.xml, para quando ele quiser traduzir (chave → pt / en):
 *   track_info_information → Informações / Information
 *   track_info_track       → Faixa / Track
 *   track_info_group_performed → Interpretação / Performed by
 *   track_info_group_written   → Composição e letra / Written by
 *   track_info_group_produced  → Produção e engenharia / Produced by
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

/** O último cartão de uma seção → o cabeçalho da seguinte. */
private val BETWEEN_SECTIONS = 32.dp

/** A última linha → a fonte. */
private val BEFORE_SOURCE = 24.dp

/** O pé da página, para o mini player e a barra de baixo não cobrirem nada. */
private val BOTTOM_SPACE = 24.dp

/** O raio dos cartões agrupados. */
private val GROUP_SHAPE = RoundedCornerShape(14.dp)

/** O raio dos cartões de pessoas: mais arredondado que o do cartão de informações. */
private val PEOPLE_SHAPE = RoundedCornerShape(20.dp)

/** Uma pessoa só: o cartão vira pílula, com o fio em volta. */
private val PERSON_PILL_SHAPE = RoundedCornerShape(percent = 50)
private const val PERSON_PILL_EDGE_ALPHA = 0.12f

/** A bolinha das iniciais e o respiro dela até o nome. */
private val AVATAR_SIZE = 36.dp
private val AVATAR_TO_TEXT = 12.dp

/** As duas colunas da linha de informação: o rótulo respira, o valor pode quebrar. */
private const val LABEL_SHARE = 0.42f
private const val VALUE_SHARE = 0.58f
private val COLUMN_GAP = 16.dp

// OS TAMANHOS -------------------------------------------------------------------

private const val SECTION_HEADER_SIZE = 15f
private const val ROW_LABEL_SIZE = 13.5f
private const val ROW_VALUE_SIZE = 13.5f
private const val ALBUM_LINE_SIZE = 13.5f
private const val FOOTER_SIZE = 10.5f

/** Nome e papéis de uma pessoa creditada, e as iniciais da bolinha dela. */
private const val PERSON_NAME_SIZE = 15f
private const val PERSON_ROLE_SIZE = 12f
private const val AVATAR_TEXT_SIZE = 12f

/** O quanto a bolinha das iniciais puxa da tinta da página. */
private const val AVATAR_FILL_ALPHA = 0.12f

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
private const val LABEL_GROUP_PERFORMED = "Interpretação"
private const val LABEL_GROUP_WRITTEN = "Composição e letra"
private const val LABEL_GROUP_PRODUCTION = "Produção e engenharia"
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
 * As funções de crédito do YouTube Music, nas duas línguas que o app fala hoje.
 * O papel vem escrito pela fonte, então é por palavra-chave que se acha cada um.
 */
private val PERFORMER_ROLES = listOf(
    "perform", "interpret", "artist", "artista", "voz", "voice", "vocal", "singer", "cantor",
)
private val COMPOSER_ROLES = listOf(
    "compos", "songwriter", "song writer", "written", "writer", "letra", "lyric",
    "autor", "author", "escrit",
)

/** Os instrumentos também são interpretação: é o que a pessoa tocou. */
private val INSTRUMENT_ROLES = listOf(
    "guitar", "violão", "bass", "baixo", "drum", "bateria", "piano", "keyboard",
    "teclado", "synth", "sintetizador", "program", "string", "corda",
)

/**
 * O papel escrito pela fonte → o nome que a tela usa. A fonte escreve em inglês
 * ou português; a chave é o pedaço em minúsculas que basta para reconhecer o
 * papel, e a ordem importa: o mais específico primeiro ("remix" antes de "mix",
 * "master" e "mix" antes de "engineer"). O que não estiver aqui fica como veio.
 */
private val ROLE_LABELS = listOf(
    "master" to "Masterização",
    "remix" to "Remix",
    "mix" to "Mixagem",
    "engenheir" to "Engenharia",
    "engineer" to "Engenharia",
    "produc" to "Produção",
    "produtor" to "Produção",
    "compos" to "Composição",
    "songwriter" to "Composição",
    "written" to "Composição",
    "writer" to "Composição",
    "autor" to "Composição",
    "letra" to "Letra",
    "lyric" to "Letra",
    "vocal" to "Voz",
    "voz" to "Voz",
    "voice" to "Voz",
    "singer" to "Voz",
    "cantor" to "Voz",
    "perform" to "Interpretação",
    "interpret" to "Interpretação",
    "artista" to "Interpretação",
    "artist" to "Interpretação",
    "guitar" to "Guitarra",
    "violão" to "Violão",
    "bass" to "Baixo",
    "baixo" to "Baixo",
    "drum" to "Bateria",
    "bateria" to "Bateria",
    "piano" to "Piano",
    "keyboard" to "Teclados",
    "teclado" to "Teclados",
    "synth" to "Sintetizador",
    "sintetizador" to "Sintetizador",
    "program" to "Programação",
    "string" to "Cordas",
    "corda" to "Cordas",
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
    // pode vir da edição dele, e aí ela vence. Cada pessoa entra no grupo do
    // papel que tem: quem interpretou, quem escreveu, quem produziu ou gravou.
    // O artista do cabeçalho é o intérprete da faixa: entra em "Interpretação"
    // mesmo quando a fonte não repete isso.
    val credits = info?.credits.orEmpty()
    val headerArtists = song.artists.map { it.name }
        .ifEmpty { listOf(song.artist) }
        .filter { it.isNotBlank() }
    val groups = creditGroups(credits, extras?.composer, headerArtists)

    val information = buildList {
        release?.let { add(InfoLine(LABEL_RELEASE, it)) }
        duration?.let { add(InfoLine(LABEL_DURATION, it)) }
        track?.let { add(InfoLine(LABEL_TRACK, it)) }
    }
    val source = sourceLine(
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
                groups.forEachIndexed { index, group ->
                    Spacer(
                        Modifier.height(
                            if (hasInfo || index > 0) BETWEEN_SECTIONS else ALBUM_TO_SECTION,
                        ),
                    )
                    GroupTitle(group.title, palette)
                    Spacer(Modifier.height(HEADER_TO_GROUP))
                    PeopleCard(group.people, palette)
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

/** Uma pessoa creditada e os papéis dela dentro do grupo. */
private data class CreditPerson(val name: String, val roles: List<String>)

/** Um grupo de créditos: o título e as pessoas, na ordem em que a fonte deu. */
private data class CreditGroup(val title: String, val people: List<CreditPerson>)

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

/** O cartão da seção: o fundo agrupado, com um fio entre as linhas. */
@Composable
private fun GroupCard(
    shape: RoundedCornerShape = GROUP_SHAPE,
    fill: Color,
    edge: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .then(if (edge != null) Modifier.border(1.dp, edge, shape) else Modifier),
        content = content,
    )
}

@Composable
private fun InfoCard(rows: List<InfoLine>, palette: ArtworkPalette) {
    GroupCard(fill = palette.elevated) {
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

@Composable
private fun PeopleCard(people: List<CreditPerson>, palette: ArtworkPalette) {
    // Uma pessoa só: o cartão é uma pílula com fio, do tom do mini player. Várias:
    // o retângulo arredondado com o fio entre as linhas.
    val single = people.size == 1
    GroupCard(
        shape = if (single) PERSON_PILL_SHAPE else PEOPLE_SHAPE,
        fill = miniPlayerTone(palette),
        edge = if (single) palette.onBackground.copy(alpha = PERSON_PILL_EDGE_ALPHA) else null,
    ) {
        people.forEachIndexed { index, person ->
            if (index > 0) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.divider,
                    modifier = Modifier.padding(start = GROUP_PADDING + AVATAR_SIZE + AVATAR_TO_TEXT),
                )
            }
            PersonRow(person, palette)
        }
    }
}

/** A linha de uma pessoa: as iniciais, o nome, e os papéis embaixo. */
@Composable
private fun PersonRow(person: CreditPerson, palette: ArtworkPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_PADDING, vertical = GROUP_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(AVATAR_SIZE)
                .clip(CircleShape)
                .background(palette.onBackground.copy(alpha = AVATAR_FILL_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials(person.name),
                fontSize = AVATAR_TEXT_SIZE.sp,
                fontWeight = FontWeight.Medium,
                color = palette.onBackground,
            )
        }
        Spacer(Modifier.width(AVATAR_TO_TEXT))
        Column(Modifier.weight(1f)) {
            Text(
                text = person.name,
                fontSize = PERSON_NAME_SIZE.sp,
                color = palette.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (person.roles.isNotEmpty()) {
                Text(
                    text = person.roles.joinToString(", "),
                    fontSize = PERSON_ROLE_SIZE.sp,
                    color = palette.onBackgroundVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
 * Os créditos da fonte em três grupos, como na tela de créditos do Apple Music:
 * quem interpretou, quem escreveu e quem produziu ou gravou. Cada pessoa
 * aparece uma vez por grupo, com todos os papéis que ela tem ali, na ordem em
 * que a fonte deu.
 *
 * [editedComposer], quando existe, vence a composição da fonte, como antes.
 * [headerArtists] entram em "Interpretação" mesmo sem a fonte repetir: eles são
 * os intérpretes da faixa.
 */
private fun creditGroups(
    credits: List<SongCredit>,
    editedComposer: String?,
    headerArtists: List<String>,
): List<CreditGroup> {
    val performed = linkedMapOf<String, CreditBucket>()
    val written = linkedMapOf<String, CreditBucket>()
    val produced = linkedMapOf<String, CreditBucket>()

    credits.forEach { credit ->
        val parts = roleParts(credit.role)
        val bucket = when {
            parts.any { part ->
                matchesRole(part, PERFORMER_ROLES) || matchesRole(part, INSTRUMENT_ROLES)
            } -> performed
            parts.any { part -> matchesRole(part, COMPOSER_ROLES) } -> written
            else -> produced
        }
        val labels = parts.map(::roleLabel)
            .ifEmpty { listOf(roleLabel(credit.role)) }
            .distinct()
        credit.names.forEach { name ->
            val key = name.trim().lowercase(Locale.ROOT)
            if (key.isEmpty()) return@forEach
            bucket.getOrPut(key) { CreditBucket(name.trim()) }.roles.addAll(labels)
        }
    }

    headerArtists.forEach { artist ->
        val key = artist.trim().lowercase(Locale.ROOT)
        val bucket = performed.getOrPut(key) { CreditBucket(artist.trim()) }
        if (bucket.roles.isEmpty()) bucket.roles.add(LABEL_GROUP_PERFORMED)
    }

    if (editedComposer != null) {
        written.clear()
        editedComposer.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { name ->
                written[name.lowercase(Locale.ROOT)] =
                    CreditBucket(name).apply { roles.add(LABEL_COMPOSED) }
            }
    }

    return listOf(
        CreditGroup(LABEL_GROUP_PERFORMED, performed.toPeople()),
        CreditGroup(LABEL_GROUP_WRITTEN, written.toPeople()),
        CreditGroup(LABEL_GROUP_PRODUCTION, produced.toPeople()),
    ).filter { it.people.isNotEmpty() }
}

private fun Map<String, CreditBucket>.toPeople(): List<CreditPerson> =
    values.map { CreditPerson(it.name, it.roles.toList()) }

/** Um papel pode vir composto ("Composição, Letra"): cada pedaço vale sozinho. */
private fun roleParts(role: String): List<String> =
    role.split(',', '/', '&').map { it.trim() }.filter { it.isNotEmpty() }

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

/** As iniciais da bolinha: a primeira e a última palavra do nome ("AC"). */
private fun initials(name: String): String {
    val words = name.split(' ', '\u00A0')
        .map { it.trim().trim('.', ',', '\'', '"') }
        .filter { word -> word.any { it.isLetterOrDigit() } }
    val first = words.firstOrNull()?.firstOrNull { it.isLetterOrDigit() } ?: return "?"
    val last = words.lastOrNull()?.firstOrNull { it.isLetterOrDigit() }
    return if (words.size == 1 || last == null) {
        first.uppercaseChar().toString()
    } else {
        "${first.uppercaseChar()}${last.uppercaseChar()}"
    }
}

/**
 * De onde veio o que está na tela: o arquivo local (título, artista e duração de
 * uma faixa do celular) e as edições dele. O YouTube Music não é mais citado no
 * rodapé; a fonte só aparece quando há arquivo ou edição.
 *
 * O selo e a gravadora que o editor guarda são outra coisa: um dado do disco, não
 * quem forneceu o texto desta página. Ver a nota no arquivo entregue.
 */
private fun sourceLine(file: Boolean, edited: Boolean): String? {
    val parts = buildList {
        if (file) add("arquivo local")
        if (edited) add("suas edições")
    }
    return when {
        parts.isEmpty() -> null
        parts.size == 1 && file && !edited -> SOURCE_FILE_ONLY
        else -> SOURCE_PREFIX + parts.joinToString(" e ")
    }
}
