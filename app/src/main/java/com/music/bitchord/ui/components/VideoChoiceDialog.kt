package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.ManualVideoChoices
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt

/**
 * The listener picking which video is [song]'s clip — or refusing one, or
 * handing the choice back to the automatic pairing. Candidates are asked
 * for once, when the dialog opens; the listener judges them by thumbnail,
 * channel credit and runtime, which is exactly the judgment no title rule
 * can make reliably on old catalogue.
 *
 * Kept in a window [Dialog] like the song-info card, so it opens cleanly
 * from the held menu and from the player's own window alike.
 */
@Composable
internal fun VideoChoiceDialog(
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

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .widthIn(min = 270.dp, max = 340.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 19.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.choose_music_video),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600),
                    color = onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(
                    text = song.title,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    color = onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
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

                when (val list = candidates) {
                    null -> Box(
                        Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = onSurface.copy(alpha = 0.6f))
                    }
                    else -> if (list.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_video_candidates),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = onSurface.copy(alpha = 0.6f),
                        )
                    } else {
                        list.forEach { candidate ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(candidate) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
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
                                            color = onSurface.copy(alpha = 0.6f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (candidate.videoId == chosenId) {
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
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceLine(label: String, checked: Boolean, onClick: () -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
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
