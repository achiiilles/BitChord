package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
 * "Sobre a faixa": a página de detalhe da música, na estrutura da especificação
 * de 16/12.
 *
 * De cima para baixo: a capa quadrada (a mesma da página de álbum, no mesmo
 * lugar, do mesmo tamanho e com o mesmo raio), o cabeçalho com título, E,
 * artista e álbum, a seção "Informações" (lançamento, duração, faixa) e a seção
 * "Créditos" inteira à vista, fechando com a linha da fonte.
 *
 * Nada se repete: título, artista e álbum só no cabeçalho — não existe mais o
 * bloco "METADADOS"; "Explícito" é só o E ao lado do título; e a procedência fica
 * no rodapé, não nos créditos.
 *
 * É uma página de leitura. O que responde ao toque são três campos que levam a
 * outro lugar: cada nome de artista (quando o YouTube deu o id) e o nome do
 * álbum. Quem edita é o lápis da barra, e a barra é do host (MainActivity).
 *
 * Os rótulos estão em pt-BR, como a especificação pede. Os que ainda não existem
 * em strings.xml, para quando ele quiser traduzir (chave → pt / en):
 *   track_info_information → Informações / Information
 *   track_info_track       → Faixa / Track
 *   track_info_performed   → Interpretação / Performed by
 *   track_info_composed    → Composição / Written by
 *   track_info_produced    → Produção / Produced by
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

/** Cabeçalho da seção → a primeira linha. */
private val HEADER_TO_FIRST_ROW = 0.dp

/** O respiro de cada linha; com o fio de 1dp no meio, dá os 20dp entre linhas. */
private val ROW_PADDING = 10.dp

/** O último valor de uma seção → o cabeçalho da seguinte. */
private val BETWEEN_SECTIONS = 32.dp

/** A última linha → a fonte. */
private val BEFORE_SOURCE = 24.dp

/** O pé da página, para o mini player e a barra de baixo não cobrirem nada. */
private val BOTTOM_SPACE = 24.dp

/** As duas colunas da linha: o rótulo respira, o valor pode quebrar. */
private const val LABEL_SHARE = 0.42f
private const val VALUE_SHARE = 0.58f
private val COLUMN_GAP = 16.dp

// OS TAMANHOS -------------------------------------------------------------------

private const val SECTION_HEADER_SIZE = 14f
private const val ROW_LABEL_SIZE = 13.5f
private const val ROW_VALUE_SIZE = 13.5f
private const val ALBUM_LINE_SIZE = 13.5f
private const val FOOTER_SIZE = 10.5f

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
private const val LABEL_CREDITS = "Créditos"
private const val LABEL_RELEASE = "Lançamento"
private const val LABEL_DURATION = "Duração"
private const val LABEL_TRACK = "Faixa"
private const val LABEL_PERFORMED = "Interpretação"
private const val LABEL_COMPOSED = "Composição"
private const val LABEL_PRODUCED = "Produção"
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
    "perform", "interpret", "artist", "artista", "voz", "voice", "singer", "cantor",
)
private val COMPOSER_ROLES = listOf(
    "compos", "songwriter", "song writer", "written", "writer", "letra", "lyric",
    "autor", "author", "escrit",
)
private val PRODUCER_ROLES = listOf("produc", "produ", "produtor")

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
    // pode vir da edição dele, e aí ela vence. "Interpretação" só entra quando
    // acrescenta algo: se o nome é o mesmo do cabeçalho, seria o artista duas
    // vezes, que é justamente o que a tela não faz.
    val credits = info?.credits.orEmpty()
    val headerCredit = song.artist.ifBlank { song.artists.joinToString(", ") { it.name } }
    val performed = creditText(credits, PERFORMER_ROLES)
        ?.takeIf { it.trim().equals(headerCredit.trim(), ignoreCase = true).not() }
    val composed = extras?.composer ?: creditText(credits, COMPOSER_ROLES)
    val produced = creditText(credits, PRODUCER_ROLES)

    val information = buildList {
        release?.let { add(InfoLine(LABEL_RELEASE, it)) }
        duration?.let { add(InfoLine(LABEL_DURATION, it)) }
        track?.let { add(InfoLine(LABEL_TRACK, it)) }
    }
    val creditLines = buildList {
        performed?.let { add(InfoLine(LABEL_PERFORMED, it)) }
        composed?.let { add(InfoLine(LABEL_COMPOSED, it)) }
        produced?.let { add(InfoLine(LABEL_PRODUCED, it)) }
    }
    val sections = buildList {
        if (information.isNotEmpty()) add(Section(LABEL_INFORMATION, information))
        if (creditLines.isNotEmpty()) add(Section(LABEL_CREDITS, creditLines))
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
                sections.forEachIndexed { index, section ->
                    Spacer(
                        Modifier.height(
                            if (index == 0) ALBUM_TO_SECTION else BETWEEN_SECTIONS,
                        ),
                    )
                    SectionBlock(section, palette)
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

/** Uma linha da seção, na ordem em que aparece. */
private data class InfoLine(val label: String, val value: String)

/** Uma seção inteira: o cabeçalho e as linhas dele. */
private data class Section(val title: String, val rows: List<InfoLine>)

@Composable
private fun SectionBlock(section: Section, palette: ArtworkPalette) {
    Text(
        text = section.title.uppercase(),
        fontSize = SECTION_HEADER_SIZE.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.onBackground,
    )
    Spacer(Modifier.height(HEADER_TO_FIRST_ROW))
    section.rows.forEachIndexed { index, row ->
        if (index > 0) {
            HorizontalDivider(thickness = 1.dp, color = palette.divider)
        }
        InfoRow(row, palette)
    }
}

/** Label à esquerda, valor à direita, os dois podendo quebrar. */
@Composable
private fun InfoRow(row: InfoLine, palette: ArtworkPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = ROW_PADDING),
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

/** O valor do primeiro crédito cujo papel é um dos procurados. */
private fun creditText(credits: List<SongCredit>, roles: List<String>): String? =
    credits.firstOrNull { credit ->
        val role = credit.role.lowercase(Locale.ROOT)
        roles.any { role.contains(it) }
    }?.text?.takeIf { it.isNotBlank() }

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
