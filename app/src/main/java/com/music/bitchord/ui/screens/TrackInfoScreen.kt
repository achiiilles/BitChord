package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.SongCredit
import com.music.bitchord.data.SongInfo
import com.music.bitchord.data.SongInfoRepository
import com.music.bitchord.data.metadata.LocalTrackRows
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.ArtworkPalette
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * "Sobre a música": a folha inferior aberta pelo ⋮ de uma faixa da tracklist
 * do álbum (e, quando o item existir noutra lista, sobre a tela de onde veio).
 *
 * No desenho do vídeo do Spotify: puxador, cabeçalho CENTRADO com o nome da
 * faixa em negrito e o artista embaixo em tamanho menor e apagado, fio fino, e
 * o conteúdo rolando por baixo do cabeçalho fixo. Sem a capa grande (a capa do
 * álbum está na página atrás).
 *
 * O conteúdo é o de antes: o cartão "Informações" (lançamento, duração, faixa)
 * e os créditos em seções (Artista, Composição e letra, Produção e engenharia,
 * Intérpretes, Outros, Fontes), cada pessoa com o nome e o papel embaixo, sem
 * bolinha e sem cartão - agora nos tamanhos do vídeo: cabeçalho de seção 20sp
 * em negrito, nome 17sp, papel 13sp apagado, 28dp entre seções e 18dp entre
 * pessoas. O fundo é o da página (paleta), não o preto do Spotify.
 *
 * A folha é a mesma casca das outras folhas do app (InfoSheet/TrackSheet):
 * ModalBottomSheet, fundo na cor da página, fio de 1dp, canto 28dp, puxador
 * próprio de 12dp e sem "Pronto" - fecha pelo puxador, pelo toque fora, pelo
 * voltar do sistema ou pelo lápis (que abre o editor da faixa).
 *
 * Os rótulos estão em pt-BR, como as outras telas. Os que ainda não existem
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

// A CASCA DA FOLHA --------------------------------------------------------------
//
// A mesma das folhas que ele já aprovou (#72/#90/#99): barrinha própria,
// fio de 1dp, canto de 28dp, inset de baixo depois do fio.

private val SHEET_DRAG_BAND = 12.dp
private val SHEET_DRAG_BAR_WIDTH = 36.dp
private val SHEET_DRAG_BAR_HEIGHT = 3.dp
private const val SHEET_DRAG_BAR_ALPHA = 0.26f

private val SHEET_EDGE_WIDTH = 1.dp
private const val SHEET_EDGE_ALPHA_DARK = 0.14f
private const val SHEET_EDGE_ALPHA_LIGHT = 0.10f

/** O canto da folha (BottomSheetDefaults.ExpandedShape): 28dp em cima. */
private val SHEET_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** A folha ocupa quase a tela toda, como a do vídeo. */
private const val SHEET_HEIGHT_FRACTION = 0.88f

// O CABEÇALHO -------------------------------------------------------------------

private const val HEADER_TITLE_SIZE = 21f
private const val HEADER_TITLE_LINE = 26f
private const val HEADER_ARTIST_SIZE = 15f
private val HEADER_TITLE_TO_ARTIST = 3.dp
private val HEADER_TOP = 2.dp
private val HEADER_BOTTOM = 16.dp
private val HEADER_TEXT_INSET = 56.dp
private val HEADER_SIDE_PADDING = 28.dp

/** O lápis do canto: o glifo e o alvo da barra das telas de arte. */
private val EDIT_TARGET = 44.dp
private val EDIT_GLYPH = 24.dp

// AS FOLGAS DO CONTEÚDO ---------------------------------------------------------
//
// A margem lateral é a ABOUT_GUTTER da página de álbum (22dp). Os espaços
// seguem o vídeo: a primeira seção começa 24dp depois do fio, 28dp entre
// seções e 18dp entre duas pessoas da mesma seção.

private val FIRST_SECTION_TOP = 24.dp

/** Cabeçalho da seção → o cartão ou a primeira pessoa. */
private val HEADER_TO_GROUP = 12.dp

/** O respiro de dentro do cartão de informações. */
private val GROUP_PADDING = 12.dp

/** O respiro de cada linha do cartão; com o fio, dá 25dp entre linhas. */
private val ROW_PADDING = 12.dp

/** O último bloco de uma seção → o cabeçalho da seguinte. */
private val BETWEEN_SECTIONS = 28.dp

/** O respiro entre duas pessoas dentro de uma seção de créditos. */
private val CREDIT_ENTRY_GAP = 18.dp

/** Nome → papel, um embaixo do outro. */
private val CREDIT_NAME_TO_ROLE = 2.dp

/** A última linha → a fonte. */
private val BEFORE_SOURCE = 24.dp

/** O pé da folha. */
private val BOTTOM_SPACE = 28.dp

/** O raio do cartão de informações. */
private val GROUP_SHAPE = RoundedCornerShape(14.dp)

/** As duas colunas da linha de informação: o rótulo respira, o valor pode quebrar. */
private const val LABEL_SHARE = 0.42f
private const val VALUE_SHARE = 0.58f
private val COLUMN_GAP = 16.dp

// OS TAMANHOS DO VÍDEO ----------------------------------------------------------

/** Cabeçalho de seção: 20sp em negrito, como a referência. */
private const val SECTION_HEADER_SIZE = 20f

/** Linha do cartão de informações. */
private const val ROW_LABEL_SIZE = 15f
private const val ROW_VALUE_SIZE = 15f

/** Nome e papel de uma pessoa creditada: o nome 17sp, o papel 13sp embaixo. */
private const val CREDIT_NAME_SIZE = 17f
private const val CREDIT_ROLE_SIZE = 13f

/** A linha da fonte é nota de rodapé, não dado. */
private const val FOOTER_SIZE = 12f
private const val FOOTER_ALPHA = 0.72f

// AS ANIMAÇÕES ------------------------------------------------------------------

/** A curva do app: easing padrão e ease-in-out do iOS. */
private val APP_CURVE = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private const val FADE_MS = 200
private const val CONTENT_MS = 220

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
private const val SOURCE_PREFIX = "Metadados fornecidos por "
private const val SOURCE_FILE_ONLY = "Metadados fornecidos pelo arquivo local"

private val DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d 'de' MMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

/**
 * A ordem das seções de crédito na folha, a mesma do Spotify: quem canta, quem
 * escreveu, quem produziu e gravou, quem tocou, o que sobrar e a fonte. Uma
 * seção sem ninguém não é desenhada.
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

// A FOLHA -----------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackInfoSheet(
    song: Song,
    album: DetailPage?,
    palette: ArtworkPalette,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    // Fecha pelo caminho normal do ModalBottomSheet (a folha desce) e só então
    // segue em frente e sai da composição - sem corte.
    fun closeThen(next: () -> Unit) {
        scope.launch {
            runCatching { sheetState.hide() }
            next()
            onDismiss()
        }
    }

    var info by remember(song.videoId) {
        mutableStateOf<SongInfo?>(SongInfoRepository.cached(song.videoId))
    }
    var loaded by remember(song.videoId) { mutableStateOf(info != null) }
    LaunchedEffect(song.videoId) {
        if (info == null) info = SongInfoRepository.cachedOrLoad(song)
        loaded = true
    }

    val edit = remember(song.videoId) { MetadataOverrides.trackEdit(song.videoId) }
    val extras = edit?.extras
    val albumId = album?.browseId ?: song.albumId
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
    val hasInfo = information.isNotEmpty()
    val artistLine = headerArtists.joinToString(", ")

    val dark = palette.background.luminance() < 0.5f
    val edge = if (dark) {
        Color.White.copy(alpha = SHEET_EDGE_ALPHA_DARK)
    } else {
        palette.onBackground.copy(alpha = SHEET_EDGE_ALPHA_LIGHT)
    }

    ModalBottomSheet(
        onDismissRequest = {
            scope.launch {
                runCatching { sheetState.hide() }
                onDismiss()
            }
        },
        sheetState = sheetState,
        shape = SHEET_SHAPE,
        containerColor = palette.background,
        // O inset de baixo entra depois do fio, no Column, para o fio
        // fechar o contorno da folha até o pé da tela.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        // Sem a barrinha do Material: ela desce para dentro do Column, e o
        // fio passa a começar no topo da folha. Quem arrasta é a folha.
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(SHEET_HEIGHT_FRACTION)
                .border(SHEET_EDGE_WIDTH, edge, SHEET_SHAPE)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        ) {
            // A barrinha: 12dp de faixa, a mesma das outras folhas.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SHEET_DRAG_BAND),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(width = SHEET_DRAG_BAR_WIDTH, height = SHEET_DRAG_BAR_HEIGHT)
                        .clip(CircleShape)
                        .background(
                            palette.onBackground.copy(alpha = SHEET_DRAG_BAR_ALPHA),
                        ),
                )
            }
            // O cabeçalho fixo: título centrado em negrito, artista embaixo
            // apagado, e o lápis no canto quando a faixa pode ser editada.
            Box(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (canEdit) HEADER_TEXT_INSET else HEADER_SIDE_PADDING,
                        )
                        .padding(top = HEADER_TOP, bottom = HEADER_BOTTOM),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = song.title,
                        fontSize = HEADER_TITLE_SIZE.sp,
                        lineHeight = HEADER_TITLE_LINE.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(HEADER_TITLE_TO_ARTIST))
                    Text(
                        text = artistLine,
                        fontSize = HEADER_ARTIST_SIZE.sp,
                        color = palette.onBackgroundVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (canEdit) {
                    IconButton(
                        onClick = { closeThen(onEdit) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp, top = 2.dp)
                            .size(EDIT_TARGET),
                    ) {
                        Icon(
                            imageVector = SfIcons.AlbumPencil,
                            contentDescription = stringResource(R.string.edit_metadata),
                            tint = palette.onBackground,
                            modifier = Modifier.size(EDIT_GLYPH),
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.divider)

            // O conteúdo rola por baixo do cabeçalho fixo.
            AnimatedVisibility(
                visible = loaded,
                enter = if (reduceMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(FADE_MS, easing = APP_CURVE)) +
                        slideInVertically(tween(FADE_MS, easing = APP_CURVE)) { height ->
                            height / 12
                        }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(tween(CONTENT_MS, easing = APP_CURVE))
                            .padding(horizontal = ABOUT_GUTTER),
                    ) {
                        if (hasInfo) {
                            Spacer(Modifier.height(FIRST_SECTION_TOP))
                            GroupTitle(LABEL_INFORMATION, palette)
                            Spacer(Modifier.height(HEADER_TO_GROUP))
                            InfoCard(information, palette)
                        }
                        sections.forEachIndexed { index, section ->
                            Spacer(
                                Modifier.height(
                                    if (hasInfo || index > 0) {
                                        BETWEEN_SECTIONS
                                    } else {
                                        FIRST_SECTION_TOP
                                    },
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
        fontWeight = FontWeight.Bold,
        color = palette.onBackground,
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
 * fio: o nome em 17sp e o papel em 13sp embaixo, no mesmo x do cabeçalho da
 * seção. "Fontes" vem sem papel e assim fica só o nome, como no vídeo; em
 * "Outros" o papel é o nome que a fonte deu. Nomes e papéis longos quebram a
 * linha, sem reticências.
 */
@Composable
private fun CreditSectionList(people: List<CreditPerson>, palette: ArtworkPalette) {
    Column(
        modifier = Modifier.fillMaxWidth(),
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
