package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.ManualVideoChoices
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.sources.TrackMatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Seletor de videoclipes usado somente quando a escolha vem da página de álbum.
 * O Dialog genérico do player permanece em VideoChoiceDialog.kt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlbumVideoChoiceSheet(
    song: Song,
    onDismiss: () -> Unit,
    onAuto: () -> Unit,
    onNone: () -> Unit,
    onPick: (Song) -> Unit,
) {
    val candidates by produceState<List<Song>?>(null, song.videoId) {
        value = YtMusicRepository.videoCandidates(song)
    }
    val hasChoice = ManualVideoChoices.hasChoice(song.videoId)
    val chosenId = ManualVideoChoices.choiceFor(song.videoId)?.videoId
    val onSurface = MaterialTheme.colorScheme.onSurface
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    var searchText by remember(song.videoId) {
        mutableStateOf(
            listOf(song.title, song.artist)
                .filter { it.isNotBlank() }
                .joinToString(" "),
        )
    }
    var submittedQuery by remember(song.videoId) { mutableStateOf<String?>(null) }
    var manualCandidates by remember(song.videoId) { mutableStateOf<List<Song>>(emptyList()) }
    var manualSearchStarted by remember(song.videoId) { mutableStateOf(false) }
    var manualSearchLoading by remember(song.videoId) { mutableStateOf(false) }
    var manualSearchFailed by remember(song.videoId) { mutableStateOf(false) }

    val searchScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val submitManualSearch: () -> Unit = {
        val query = searchText.trim()
        if (query.isNotEmpty() && !manualSearchLoading) {
            submittedQuery = query
            manualCandidates = emptyList()
            manualSearchStarted = true
            manualSearchLoading = true
            manualSearchFailed = false

            searchScope.launch {
                try {
                    YtMusicRepository.search(query, SearchFilter.VIDEOS).fold(
                        onSuccess = { rows ->
                            manualCandidates = rows
                                .mapNotNull(::videoSongFromSearchResult)
                                .distinctBy { it.videoId }
                        },
                        onFailure = {
                            manualSearchFailed = true
                        },
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    manualSearchFailed = true
                } finally {
                    manualSearchLoading = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp,
        ),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 440.dp, max = 780.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.choose_music_video),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.W600,
                    ),
                    color = onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = song.title,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                    ),
                    color = onSurface.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            ChoiceLine(
                label = stringResource(R.string.video_choice_auto),
                checked = !hasChoice,
                onClick = onAuto,
            )
            ChoiceLine(
                label = stringResource(R.string.video_choice_none),
                checked = hasChoice && chosenId == null,
                onClick = onNone,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(stringResource(R.string.video_choice_search_hint))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                submitManualSearch()
                                focusManager.clearFocus()
                            },
                        ),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            submitManualSearch()
                            focusManager.clearFocus()
                        },
                        enabled = searchText.isNotBlank() && !manualSearchLoading,
                        modifier = Modifier.height(56.dp),
                    ) {
                        Text(stringResource(R.string.video_choice_search_button))
                    }
                }
                Text(
                    text = stringResource(R.string.video_choice_search_description),
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurface.copy(alpha = 0.62f),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                if (manualSearchStarted) {
                    item(key = "manual-results-title") {
                        ResultsHeading(
                            text = stringResource(
                                R.string.video_choice_manual_results,
                                submittedQuery.orEmpty(),
                            ),
                        )
                    }
                    when {
                        manualSearchLoading -> item(key = "manual-results-loading") {
                            LoadingResults(onSurface = onSurface)
                        }
                        manualSearchFailed -> item(key = "manual-results-error") {
                            EmptyResults(
                                text = stringResource(R.string.video_choice_search_failed),
                                onSurface = onSurface,
                            )
                        }
                        manualCandidates.isEmpty() -> item(key = "manual-results-empty") {
                            EmptyResults(
                                text = stringResource(R.string.video_choice_no_manual_results),
                                onSurface = onSurface,
                            )
                        }
                        else -> items(
                            items = rankVideoCandidates(manualCandidates, song),
                            key = { "manual-${it.videoId}" },
                        ) { candidate ->
                            VideoCandidateRow(
                                candidate = candidate,
                                selected = candidate.videoId == chosenId,
                                onPick = { onPick(candidate) },
                            )
                        }
                    }
                    item(key = "manual-results-divider") {
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }

                item(key = "automatic-results-title") {
                    ResultsHeading(stringResource(R.string.video_choice_suggested_results))
                }
                when (val list = candidates) {
                    null -> item(key = "automatic-results-loading") {
                        LoadingResults(onSurface = onSurface)
                    }
                    else -> {
                        val ranked = rankVideoCandidates(list, song)
                        if (ranked.isEmpty()) {
                            item(key = "automatic-results-empty") {
                                EmptyResults(
                                    text = stringResource(R.string.no_video_candidates),
                                    onSurface = onSurface,
                                )
                            }
                        } else {
                            items(
                                items = ranked,
                                key = { "automatic-${it.videoId}" },
                            ) { candidate ->
                                VideoCandidateRow(
                                    candidate = candidate,
                                    selected = candidate.videoId == chosenId,
                                    onPick = { onPick(candidate) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultsHeading(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W600),
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun LoadingResults(onSurface: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = onSurface.copy(alpha = 0.65f))
    }
}

@Composable
private fun EmptyResults(
    text: String,
    onSurface: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = onSurface.copy(alpha = 0.68f),
    )
}

@Composable
private fun VideoCandidateRow(
    candidate: Song,
    selected: Boolean,
    onPick: () -> Unit,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = candidate.thumbnailUrl.artworkAt(320),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 112.dp, height = 63.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                .background(onSurface.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = candidate.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                ),
                color = onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOf(candidate.artist, candidate.durationText)
                .filter { !it.isNullOrBlank() }
                .joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = onSurface.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Rounded.Check,
                contentDescription = null,
                tint = onSurface,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(20.dp),
            )
        }
    }
}

/**
 * Ordena sem filtrar. O TrackMatcher só coloca as correspondências estritas
 * primeiro; todas as outras continuam visíveis. A pontuação aproximada usa
 * palavras do título e do artista, e a duração só ajuda quando ambos os lados
 * informam esse dado. Empates mantêm a ordem que veio do serviço.
 */
private fun rankVideoCandidates(candidates: List<Song>, targetSong: Song): List<Song> {
    val target = TrackMatcher.targetOf(targetSong)
    val wantedTitle = videoMatchTokens(targetSong.title)
    val wantedArtist = videoMatchTokens(targetSong.artist)
    val normalizedArtist = normalizeVideoMatch(targetSong.artist)
    val wantedSeconds = TrackMatcher.secondsOf(targetSong.durationText)

    return candidates.withIndex()
        .sortedWith(
            compareByDescending<IndexedValue<Song>> { indexed ->
                val candidate = indexed.value
                val strictScore = TrackMatcher.score(candidate, target) ?: 0

                val candidateTitle = videoMatchTokens(candidate.title)
                    .filterNot { it in VIDEO_TITLE_FILLER }
                    .toSet()
                val titleOverlap = wantedTitle.intersect(candidateTitle).size
                val titleCoverage = if (wantedTitle.isEmpty()) {
                    0.0
                } else {
                    titleOverlap.toDouble() / wantedTitle.size
                }
                val titleScore = when {
                    wantedTitle.isEmpty() -> 0
                    candidateTitle == wantedTitle -> 1000
                    candidateTitle.containsAll(wantedTitle) -> 900
                    titleCoverage >= 0.8 -> 700
                    titleCoverage >= 0.5 -> 450
                    titleCoverage > 0.0 -> 180
                    else -> 0
                }

                val candidateArtistText = normalizeVideoMatch(candidate.artist)
                val candidateArtist = videoMatchTokens(candidate.artist).toSet()
                val artistOverlap = wantedArtist.intersect(candidateArtist).size
                val artistCoverage = if (wantedArtist.isEmpty()) {
                    0.0
                } else {
                    artistOverlap.toDouble() / wantedArtist.size
                }
                val artistInTitle = wantedArtist.isNotEmpty() && candidateTitle.containsAll(wantedArtist)
                val artistScore = when {
                    wantedArtist.isEmpty() -> 0
                    candidateArtistText == normalizedArtist -> 300
                    artistInTitle -> 240
                    artistCoverage >= 0.8 -> 200
                    artistCoverage >= 0.5 -> 120
                    artistCoverage > 0.0 -> 40
                    else -> 0
                }

                val candidateSeconds = TrackMatcher.secondsOf(candidate.durationText)
                val durationScore = if (wantedSeconds == null || candidateSeconds == null) {
                    0
                } else {
                    when (abs(wantedSeconds - candidateSeconds)) {
                        in 0..3 -> 40
                        in 4..10 -> 25
                        in 11..30 -> 10
                        else -> 0
                    }
                }

                strictScore * 10_000 + titleScore * 10 + artistScore * 10 + durationScore
            }.thenBy { it.index },
        )
        .map { it.value }
}

private fun videoSongFromSearchResult(result: SearchResult): Song? = when (result) {
    is SearchResult.TopTrack -> result.song
    is SearchResult.Track -> result.song
    is SearchResult.Browse -> null
}

private fun videoMatchTokens(text: String): Set<String> =
    normalizeVideoMatch(text)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotBlank() }
        .toSet()

private fun normalizeVideoMatch(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

private val VIDEO_TITLE_FILLER = setOf(
    "official", "video", "music", "clip", "videoclipe", "mv", "hd", "uhd", "4k",
    "lyrics", "lyric", "letra", "legendado", "subtitle", "subtitles", "audio", "full",
)

@Composable
private fun ChoiceLine(label: String, checked: Boolean, onClick: () -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = onSurface,
            modifier = Modifier.weight(1f),
        )
        if (checked) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Rounded.Check,
                contentDescription = null,
                tint = onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
