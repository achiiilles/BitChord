package com.music.bitchord.ui.components

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.ManualVideoChoices
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.sources.TrackMatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlbumVideoChoiceSheet(
    song: Song,
    albumBackground: Color,
    onDismiss: () -> Unit,
    onAuto: () -> Unit,
    onNone: () -> Unit,
    onPick: (Song) -> Unit,
) {
    val automaticCandidates by produceState<List<Song>?>(null, song.videoId) {
        value = try {
            YtMusicRepository.videoCandidates(song)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
    }
    val hasChoice = ManualVideoChoices.hasChoice(song.videoId)
    val chosenId = ManualVideoChoices.choiceFor(song.videoId)?.videoId
    val onSurface = MaterialTheme.colorScheme.onSurface
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var linkMode by remember(song.videoId) { mutableStateOf(false) }
    var searchText by remember(song.videoId) {
        mutableStateOf(listOf(song.title, song.artist).filter(String::isNotBlank).joinToString(" "))
    }
    var submittedQuery by remember(song.videoId) { mutableStateOf("") }
    var manualRows by remember(song.videoId) { mutableStateOf(emptyList<Song>()) }
    var manualStarted by remember(song.videoId) { mutableStateOf(false) }
    var manualLoading by remember(song.videoId) { mutableStateOf(false) }
    var manualLoadingMore by remember(song.videoId) { mutableStateOf(false) }
    var manualFailed by remember(song.videoId) { mutableStateOf(false) }
    var continuation by remember(song.videoId) { mutableStateOf<String?>(null) }
    var linkPreview by remember(song.videoId) { mutableStateOf<Song?>(null) }
    var linkLoading by remember(song.videoId) { mutableStateOf(false) }
    var linkFailed by remember(song.videoId) { mutableStateOf(false) }

    val runSearchOrLink: () -> Unit = {
        val input = searchText.trim()
        if (input.isNotEmpty() && !manualLoading && !linkLoading) {
            focusManager.clearFocus()
            if (linkMode) {
                linkPreview = null
                linkFailed = false
                linkLoading = true
                scope.launch {
                    try {
                        linkPreview = youtubeVideoPreview(input)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        linkFailed = true
                    } finally {
                        linkLoading = false
                    }
                }
            } else {
                submittedQuery = input
                manualRows = emptyList()
                continuation = null
                manualStarted = true
                manualFailed = false
                manualLoading = true
                scope.launch {
                    try {
                        YtMusicRepository.searchPage(input, SearchFilter.VIDEOS).fold(
                            onSuccess = { page ->
                                manualRows = songsFromVideoSearch(page.rows)
                                continuation = page.continuation
                            },
                            onFailure = { manualFailed = true },
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        manualFailed = true
                    } finally {
                        manualLoading = false
                    }
                }
            }
        }
    }

    val loadMore: () -> Unit = {
        val token = continuation
        if (token != null && !manualLoadingMore) {
            manualLoadingMore = true
            manualFailed = false
            scope.launch {
                try {
                    YtMusicRepository.searchContinuation(token, SearchFilter.VIDEOS).fold(
                        onSuccess = { page ->
                            manualRows = (manualRows + songsFromVideoSearch(page.rows)).distinctBy { it.videoId }
                            continuation = page.continuation
                        },
                        onFailure = { manualFailed = true },
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    manualFailed = true
                } finally {
                    manualLoadingMore = false
                }
            }
        }
    }

    val verifiedAutomatic = automaticCandidates?.let { rows ->
        val target = TrackMatcher.targetOf(song)
        rows.withIndex()
            .mapNotNull { indexed ->
                val candidate = indexed.value
                if (!candidate.isVideo || !sharesLinkedArtistId(song, candidate)) return@mapNotNull null
                val score = TrackMatcher.score(candidate, target) ?: return@mapNotNull null
                Triple(indexed.index, candidate, score)
            }
            .sortedWith(compareByDescending<Triple<Int, Song, Int>> { it.third }.thenBy { it.first })
            .map { it.second }
            .distinctBy { it.videoId }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = albumBackground,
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
                    .padding(horizontal = 18.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.choose_music_video),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.W600),
                    color = onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = song.title,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = onSurface.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                ChoiceTag(
                    label = stringResource(R.string.video_choice_auto),
                    checked = !hasChoice && !linkMode,
                    onSurface = onSurface,
                    modifier = Modifier.weight(1f),
                    onClick = onAuto,
                )
                ChoiceTag(
                    label = stringResource(R.string.video_choice_none),
                    checked = hasChoice && chosenId == null,
                    onSurface = onSurface,
                    modifier = Modifier.weight(1f),
                    onClick = onNone,
                )
                ChoiceTag(
                    label = stringResource(R.string.video_choice_link_tag),
                    checked = linkMode,
                    onSurface = onSurface,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        linkMode = !linkMode
                        linkPreview = null
                        linkFailed = false
                        searchText = if (linkMode) "" else listOf(song.title, song.artist)
                            .filter(String::isNotBlank).joinToString(" ")
                    },
                )
            }

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                shape = RoundedCornerShape(26.dp),
                placeholder = {
                    Text(
                        stringResource(if (linkMode) R.string.video_choice_link_hint else R.string.video_choice_search_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = runSearchOrLink,
                        enabled = searchText.isNotBlank() && !manualLoading && !linkLoading,
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search))
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (linkMode) KeyboardType.Uri else KeyboardType.Text,
                    imeAction = if (linkMode) ImeAction.Go else ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { runSearchOrLink() },
                    onGo = { runSearchOrLink() },
                ),
            )

            HorizontalDivider(color = onSurface.copy(alpha = 0.12f))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
            ) {
                if (manualStarted) {
                    item(key = "manual-heading") {
                        ResultsHeading(
                            stringResource(R.string.video_choice_manual_results, submittedQuery),
                            onSurface,
                        )
                    }
                    when {
                        manualLoading -> item(key = "manual-loading") { LoadingResults(onSurface) }
                        manualFailed && manualRows.isEmpty() -> item(key = "manual-error") {
                            EmptyResults(stringResource(R.string.failed), onSurface)
                        }
                        manualRows.isEmpty() -> item(key = "manual-empty") {
                            EmptyResults(stringResource(R.string.video_choice_no_manual_results), onSurface)
                        }
                        else -> items(manualRows, key = { "manual-${it.videoId}" }) { candidate ->
                            VideoCandidateRow(candidate, candidate.videoId == chosenId) { onPick(candidate) }
                        }
                    }
                    if (manualRows.isNotEmpty() && continuation != null) {
                        item(key = "manual-more") {
                            TextButton(onClick = loadMore, enabled = !manualLoadingMore) {
                                if (manualLoadingMore) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.size(8.dp))
                                }
                                Text(stringResource(R.string.video_choice_more_results))
                            }
                        }
                    }
                    if (manualFailed && manualRows.isNotEmpty()) {
                        item(key = "manual-more-error") {
                            EmptyResults(stringResource(R.string.failed), onSurface)
                        }
                    }
                    item(key = "manual-separator") {
                        HorizontalDivider()
                    }
                }

                if (linkMode) {
                    if (linkLoading) item(key = "link-loading") { LoadingResults(onSurface) }
                    if (linkFailed) item(key = "link-error") {
                        EmptyResults(stringResource(R.string.failed), onSurface)
                    }
                    linkPreview?.let { preview ->
                        item(key = "link-heading") {
                            ResultsHeading(stringResource(R.string.video_choice_link_preview), onSurface)
                        }
                        item(key = "link-preview-${preview.videoId}") {
                            VideoCandidateRow(preview, preview.videoId == chosenId) { onPick(preview) }
                        }
                    }
                }

                item(key = "automatic-heading") {
                    ResultsHeading(stringResource(R.string.video_choice_suggested_results), onSurface)
                }
                when {
                    automaticCandidates == null -> item(key = "automatic-loading") { LoadingResults(onSurface) }
                    verifiedAutomatic.isNullOrEmpty() -> item(key = "automatic-empty") {
                        EmptyResults(stringResource(R.string.no_video_candidates), onSurface)
                    }
                    else -> items(verifiedAutomatic, key = { "automatic-${it.videoId}" }) { candidate ->
                        VideoCandidateRow(candidate, candidate.videoId == chosenId) { onPick(candidate) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceTag(
    label: String,
    checked: Boolean,
    onSurface: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(onSurface.copy(alpha = if (checked) 0.16f else 0.07f))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (checked) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = onSurface, modifier = Modifier.size(15.dp))
            Spacer(Modifier.size(3.dp))
        }
        Text(
            text = label,
            color = onSurface,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ResultsHeading(text: String, onSurface: Color) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W600),
        color = onSurface,
    )
}

@Composable
private fun LoadingResults(onSurface: Color) {
    Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = onSurface.copy(alpha = 0.7f))
    }
}

@Composable
private fun EmptyResults(text: String, onSurface: Color) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = onSurface.copy(alpha = 0.7f),
    )
}

@Composable
private fun VideoCandidateRow(candidate: Song, selected: Boolean, onPick: () -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = candidate.thumbnailUrl.artworkAt(320),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 112.dp, height = 63.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(onSurface.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.size(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = candidate.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val metadata = listOf(candidate.artist, candidate.durationText)
                .filterNot { it.isNullOrBlank() }
                .joinToString(" • ")
            if (metadata.isNotBlank()) {
                Text(
                    text = metadata,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = onSurface.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = onSurface,
                modifier = Modifier.padding(start = 8.dp).size(20.dp),
            )
        }
    }
}

private fun songsFromVideoSearch(rows: List<SearchResult>): List<Song> = rows.mapNotNull { result ->
    when (result) {
        is SearchResult.TopTrack -> result.song
        is SearchResult.Track -> result.song
        is SearchResult.Browse -> null
    }
}.distinctBy { it.videoId }

private fun sharesLinkedArtistId(track: Song, candidate: Song): Boolean {
    val trackIds = buildSet {
        track.artistId?.takeIf(String::isNotBlank)?.let(::add)
        track.artists.mapNotNullTo(this) { it.browseId?.takeIf(String::isNotBlank) }
    }
    if (trackIds.isEmpty()) return false
    val candidateIds = buildSet {
        candidate.artistId?.takeIf(String::isNotBlank)?.let(::add)
        candidate.artists.mapNotNullTo(this) { it.browseId?.takeIf(String::isNotBlank) }
    }
    return candidateIds.any(trackIds::contains)
}

private suspend fun youtubeVideoPreview(rawUrl: String): Song = withContext(Dispatchers.IO) {
    val id = youtubeVideoId(rawUrl) ?: error("Unsupported YouTube video URL")
    val canonicalUrl = "https://www.youtube.com/watch?v=$id"
    val encodedUrl = URLEncoder.encode(canonicalUrl, Charsets.UTF_8.name())
    val connection = (URL("https://www.youtube.com/oembed?url=$encodedUrl&format=json")
        .openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 10_000
    }
    try {
        if (connection.responseCode !in 200..299) error("YouTube did not return a preview")
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(body)
        val title = json.optString("title").takeIf { it.isNotBlank() }
            ?: error("YouTube preview has no title")
        Song(
            videoId = id,
            title = title,
            artist = json.optString("author_name"),
            thumbnailUrl = json.optString("thumbnail_url").takeIf { it.isNotBlank() },
            isVideo = true,
        )
    } finally {
        connection.disconnect()
    }
}

private fun youtubeVideoId(rawUrl: String): String? {
    val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull() ?: return null
    if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("https", "http")) return null
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    val parts = uri.pathSegments
    val candidate = when (host) {
        "youtu.be", "www.youtu.be" -> parts.firstOrNull()
        "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com" -> when {
            parts.firstOrNull() == "watch" -> uri.getQueryParameter("v")
            parts.size >= 2 && parts[0] in setOf("shorts", "embed", "live") -> parts[1]
            else -> null
        }
        else -> null
    }
    return candidate?.takeIf { YOUTUBE_VIDEO_ID.matches(it) }
}

private val YOUTUBE_VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")
