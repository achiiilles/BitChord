package com.music.bitchord.ui.screens

import android.net.Uri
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.SongInfo
import com.music.bitchord.data.SongInfoRepository
import com.music.bitchord.data.metadata.LocalTrackRows
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.ui.components.ExplicitBadge
import com.music.bitchord.ui.components.SourceQuality
import com.music.bitchord.ui.components.SourceQualityBadge
import com.music.bitchord.ui.components.sourceQualityBadge
import com.music.bitchord.ui.components.topBarContentPadding
import com.music.bitchord.ui.theme.ArtworkPalette
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A página de informações de uma faixa: o retrato dela nas medidas da página de
 * álbum — capa quadrada, título, artista, álbum — e, embaixo, o que o app sabe
 * dela em quatro seções.
 *
 * É uma página só de leitura. Quem edita é o lápis da barra, que abre o editor
 * da faixa; nada aqui é campo, e por isso nada aqui acende nem responde ao toque,
 * com duas exceções que levam a outro lugar: o nome de cada artista e o nome do
 * álbum.
 */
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
    var info by remember(song.videoId) { mutableStateOf<SongInfo?>(null) }
    LaunchedEffect(song.videoId) { info = SongInfoRepository.load(song) }

    val edit = remember(song.videoId) { MetadataOverrides.trackEdit(song.videoId) }
    val extras = edit?.extras
    val albumId = album?.browseId ?: song.albumId
    val albumTitle = song.albumName?.takeIf { it.isNotBlank() } ?: album?.title
    val albumYear = remember(albumId) { MetadataOverrides.albumEdit(albumId)?.year }
    // O mesmo número que a tracklist mostra: edição, tag do arquivo, posição no
    // álbum, ou a posição guardada da linha do celular.
    val number = song.trackNumber
        ?: LocalTrackRows.row(song.videoId)?.number
        ?: (album?.songs as? UiState.Success)?.data
            ?.indexOfFirst { it.videoId == song.videoId }
            ?.plus(1)
            ?.takeIf { it > 0 }
    val released = info?.releaseDate ?: info?.releaseYear ?: albumYear?.toString()
    val quality = song.sourceQualityBadge()

    val metadata = buildList {
        add(InfoEntry(stringResource(R.string.metadata_title), song.title))
        if (song.artist.isNotBlank()) {
            add(InfoEntry(stringResource(R.string.metadata_artists), song.artist))
        }
        albumTitle?.let { add(InfoEntry(stringResource(R.string.metadata_album_name), it)) }
        number?.let { add(InfoEntry(stringResource(R.string.metadata_number), it.toString())) }
        if (song.isExplicit == true) {
            add(InfoEntry(stringResource(R.string.metadata_explicit), explicit = true))
        }
        extras?.genre?.let { add(InfoEntry(stringResource(R.string.metadata_genre), it)) }
        extras?.composer?.let { add(InfoEntry(stringResource(R.string.metadata_composer), it)) }
        extras?.isrc?.let { add(InfoEntry(stringResource(R.string.metadata_isrc), it)) }
    }
    val release = buildList {
        released?.let { add(InfoEntry(stringResource(R.string.song_info_release_date), it)) }
        extras?.label?.let { add(InfoEntry(stringResource(R.string.metadata_label), it)) }
        extras?.copyright?.let { add(InfoEntry(stringResource(R.string.metadata_copyright), it)) }
    }
    val audio = buildList {
        song.durationText?.takeIf { it.isNotBlank() }
            ?.let { add(InfoEntry(stringResource(R.string.song_info_duration), it)) }
        quality?.let { add(InfoEntry(stringResource(R.string.audio_quality), quality = it)) }
    }
    // ARQUIVO: só existe quando há arquivo (linha do celular ou download).
    val path = song.localPath
    val fileName = path?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: song.localUri
            ?.substringAfterLast('/')
            ?.substringBefore('?')
            ?.takeIf { it.isNotBlank() }
            ?.let { Uri.decode(it) }
    val format = fileName
        ?.substringAfterLast('.', "")
        ?.takeIf { it.length in 2..5 }
        ?.uppercase(Locale.getDefault())
        ?: song.downloadFormat?.uppercase(Locale.getDefault())
    var size by remember(path) { mutableStateOf<String?>(null) }
    LaunchedEffect(path) {
        size = withContext(Dispatchers.IO) {
            path?.let { p -> runCatching { File(p).length() }.getOrNull() }
        }?.takeIf { it > 0L }?.let { sizeText(it) }
    }
    val file = buildList {
        if (song.localUri == null) return@buildList
        fileName?.let { add(InfoEntry(stringResource(R.string.song_info_file_name), it)) }
        format?.let { add(InfoEntry(stringResource(R.string.song_info_format), it)) }
        size?.let { add(InfoEntry(stringResource(R.string.song_info_size), it)) }
    }
    val credits = info?.credits.orEmpty().map { InfoEntry(it.role, it.text) }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().background(palette.background),
    ) {
        item(key = "track-info-header") {
            TrackInfoHeader(
                song = song,
                albumTitle = albumTitle,
                palette = palette,
                onOpenArtist = onOpenArtist,
                onOpenAlbum = onOpenAlbum,
            )
        }
        item(key = "track-info-sections") {
            Column(Modifier.fillMaxWidth().padding(horizontal = ABOUT_GUTTER)) {
                Spacer(Modifier.height(22.dp))
                InfoSection(stringResource(R.string.metadata_section), palette, metadata)
                InfoSection(stringResource(R.string.song_info_release), palette, release)
                InfoSection(stringResource(R.string.song_info_audio), palette, audio)
                InfoSection(stringResource(R.string.song_info_file), palette, file)
                InfoSection(stringResource(R.string.song_info_credits), palette, credits)
            }
        }
        item(key = "track-info-end") { Spacer(Modifier.height(30.dp)) }
    }
}

/** O cabeçalho: capa, título, artista e álbum, nas medidas da página de álbum. */
@Composable
private fun TrackInfoHeader(
    song: Song,
    albumTitle: String?,
    palette: ArtworkPalette,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(topBarContentPadding()))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ABOUT_GUTTER)
                .aspectRatio(1f)
                .clip(SLEEVE_SHAPE)
                .background(palette.elevated),
        ) {
            song.thumbnailUrl?.let { cover ->
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Spacer(Modifier.height(GAP_CAPA_TITULO))
        TrackTitle(song.title, palette)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 8.dp)
                .padding(horizontal = ABOUT_GUTTER),
        ) {
            TrackCredit(song, palette, onOpenArtist)
            if (!albumTitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = albumTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onBackgroundVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenAlbum,
                        ),
                )
            }
        }
    }
}

/**
 * O título com o medidor da página de álbum: o maior tamanho em que o nome fecha
 * em no máximo duas linhas, com a última passando de metade da largura.
 */
@Composable
private fun TrackTitle(title: String, palette: ArtworkPalette) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(horizontal = ABOUT_GUTTER),
    ) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val availableWidthPx = with(density) { maxWidth.roundToPx() }
        val titleStyle = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            lineBreak = LineBreak.Heading,
        )
        val size = remember(title, availableWidthPx, density, titleStyle) {
            val minimumSp = 16f
            val maximumSp = 36f
            fun breaksWell(sizeSp: Float): Boolean {
                val result = textMeasurer.measure(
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
        Text(
            text = title,
            style = titleStyle.copy(fontSize = size),
            color = palette.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** O crédito: cada nome abre a página dele quando o YouTube deu o id. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackCredit(
    song: Song,
    palette: ArtworkPalette,
    onOpenArtist: (String, String) -> Unit,
) {
    val artists = song.artists
    if (artists.isEmpty()) {
        Text(
            text = song.artist,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onBackgroundVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    FlowRow(modifier = Modifier.fillMaxWidth()) {
        artists.forEachIndexed { index, artist ->
            val id = artist.browseId?.takeIf { it.isNotBlank() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = artist.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onBackgroundVariant,
                    modifier = if (id != null) {
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onOpenArtist(id, artist.name) }
                    } else {
                        Modifier
                    },
                )
                if (index < artists.lastIndex) {
                    Text(
                        text = ", ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onBackgroundVariant,
                    )
                }
            }
        }
    }
}

// AS SEÇÕES ---------------------------------------------------------------------

/**
 * Uma linha da página. [value] é o texto; [explicit] desenha o E do app no lugar
 * do valor; [quality] desenha o selo de qualidade da fonte. As três alternativas
 * existem para a seção poder ser uma lista de dados, sem lambda de composição.
 */
private data class InfoEntry(
    val label: String,
    val value: String? = null,
    val explicit: Boolean = false,
    val quality: SourceQuality? = null,
)

/**
 * Uma seção: o cabeçalho em maiúsculas pequenas do editor e as linhas com fio
 * entre elas. Seção sem linha não é desenhada.
 */
@Composable
private fun InfoSection(title: String, palette: ArtworkPalette, entries: List<InfoEntry>) {
    if (entries.isEmpty()) return
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = palette.onBackgroundVariant,
        modifier = Modifier.padding(top = 26.dp, bottom = 4.dp),
    )
    entries.forEachIndexed { index, entry ->
        if (index > 0) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 12.dp),
        ) {
            Text(
                text = entry.label,
                style = MaterialTheme.typography.bodySmall,
                color = palette.onBackgroundVariant,
            )
            Spacer(Modifier.height(3.dp))
            when {
                entry.explicit -> ExplicitBadge(color = palette.onBackground)
                entry.quality != null -> SourceQualityBadge(
                    quality = entry.quality,
                    color = palette.onBackground,
                    style = MaterialTheme.typography.bodyLarge,
                )
                else -> Text(
                    text = entry.value.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.onBackground,
                )
            }
        }
    }
}

/** "12,4 MB" / "840 KB", com o separador do idioma do aparelho. */
private fun sizeText(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.getDefault(), "%.1f MB", mb)
    } else {
        String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    }
}
