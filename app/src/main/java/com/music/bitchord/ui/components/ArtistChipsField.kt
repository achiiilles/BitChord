package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.delay

/** As quatro cores do campo. O tema do app e o padrao; a folha do album passa a paleta. */
data class ArtistFieldColors(
    val ink: Color,
    val secondary: Color,
    val chip: Color,
    val accent: Color,
)

@Composable
fun themeArtistFieldColors(): ArtistFieldColors = ArtistFieldColors(
    ink = MaterialTheme.colorScheme.onBackground,
    secondary = MaterialTheme.colorScheme.onSurfaceVariant,
    chip = MaterialTheme.colorScheme.surfaceVariant,
    accent = MaterialTheme.colorScheme.primary,
)

private const val ARTIST_SEARCH_DEBOUNCE_MS = 350L
private const val MAX_ARTIST_RESULTS = 4

/**
 * Os artistas de um album ou de uma faixa: as capsulas com foto e o x, a busca
 * com espera e os resultados, no desenho do editor da faixa.
 *
 * O valor atual aparece UMA vez: nas capsulas. O campo embaixo e so busca, e
 * vem vazio com a dica, entao o nome nao se repete na lista.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtistChipsField(
    artists: List<EditArtist>,
    onChange: (List<EditArtist>) -> Unit,
    colors: ArtistFieldColors = themeArtistFieldColors(),
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<BrowseItem>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var answered by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    // A foto de quem esta na lista: a do resultado escolhido veio junto; a de
    // uma edicao antiga (so com o nome) e buscada uma vez, so para desenhar.
    LaunchedEffect(artists.map { it.name }) {
        artists.forEach { artist ->
            if (artist.photo != null || photos[artist.name] != null) return@forEach
            val url = YtMusicRepository.searchArtists(artist.name).getOrNull().orEmpty()
                .firstOrNull { it.title.equals(artist.name, ignoreCase = true) }
                ?.thumbnailUrl
            if (url != null) photos = photos + (artist.name to url)
        }
    }
    LaunchedEffect(query) {
        val text = query.trim()
        results = emptyList()
        answered = false
        if (text.isEmpty()) {
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(ARTIST_SEARCH_DEBOUNCE_MS)
        results = YtMusicRepository.searchArtists(text).getOrNull().orEmpty()
        searching = false
        answered = true
    }
    val ease = remember { androidx.compose.animation.core.CubicBezierEasing(0.42f, 0f, 0.58f, 1f) }
    Column(modifier.fillMaxWidth()) {
        if (artists.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                    ),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                artists.forEachIndexed { index, artist ->
                    key(artist.name) {
                        AnimatedVisibility(
                            visibleState = remember {
                                MutableTransitionState(false).apply { targetState = true }
                            },
                            enter = fadeIn(tween(180, easing = ease)) +
                                scaleIn(
                                    initialScale = 0.9f,
                                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                                ),
                        ) {
                            ArtistPill(
                                artist = artist,
                                photo = artist.photo ?: photos[artist.name],
                                colors = colors,
                                onRemove = { onChange(artists.filterIndexed { i, _ -> i != index }) },
                            )
                        }
                    }
                }
            }
        }
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.metadata_artist_search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.secondary,
                    )
                }
                inner()
            },
        )
        val options = results.filter { row -> artists.none { it.browseId == row.browseId } }
        AnimatedVisibility(
            visible = searching || (answered && options.isEmpty()),
            enter = fadeIn(tween(180, easing = ease)),
            exit = fadeOut(tween(140, easing = ease)),
        ) {
            if (searching) {
                ArtistNote(stringResource(R.string.metadata_artist_searching), colors.secondary)
            } else if (answered && options.isEmpty()) {
                ArtistNote(stringResource(R.string.metadata_artist_none), colors.secondary)
            }
        }
        val shownOptions = options.take(MAX_ARTIST_RESULTS)
        AnimatedVisibility(
            visible = shownOptions.isNotEmpty(),
            enter = fadeIn(tween(180, easing = ease)),
            exit = fadeOut(tween(140, easing = ease)),
        ) {
            Column {
                shownOptions.forEach { item ->
                    ArtistPickRow(item = item, colors = colors) {
                        onChange(artists + EditArtist(item.title, item.browseId, item.thumbnailUrl))
                        query = ""
                        results = emptyList()
                        answered = false
                    }
                }
            }
        }
        if (query.isNotBlank()) {
            TextButton(
                onClick = {
                    onChange(artists + EditArtist(query.trim()))
                    query = ""
                    results = emptyList()
                    answered = false
                },
            ) {
                Text(
                    text = stringResource(R.string.metadata_artist_free, query.trim()),
                    color = colors.accent,
                )
            }
            ArtistNote(stringResource(R.string.metadata_artist_plain_hint), colors.secondary)
        }
    }
}

/** A capsula de um artista ja escolhido: foto, nome e o x que o tira. */
@Composable
private fun ArtistPill(
    artist: EditArtist,
    photo: String?,
    colors: ArtistFieldColors,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.chip)
            .padding(start = 5.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ArtistFace(name = artist.name, photo = photo, side = 24.dp, colors = colors)
        Text(
            text = artist.name,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp),
        )
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SfIcons.Close,
                contentDescription = stringResource(R.string.metadata_artist_remove, artist.name),
                tint = colors.secondary,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/** Uma linha da busca: a foto do artista e o nome; o toque escolhe. */
@Composable
private fun ArtistPickRow(item: BrowseItem, colors: ArtistFieldColors, onPick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onPick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArtistFace(name = item.title, photo = item.thumbnailUrl, side = 36.dp, colors = colors)
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A foto do artista, ou a inicial do nome quando nao ha foto nenhuma. */
@Composable
private fun ArtistFace(name: String, photo: String?, side: Dp, colors: ArtistFieldColors) {
    Box(
        Modifier
            .size(side)
            .clip(CircleShape)
            .background(colors.chip),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondary,
            )
        }
    }
}

/** As linhas cinzas da busca: buscando, nenhum resultado, nome sem pagina. */
@Composable
private fun ArtistNote(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = Modifier.padding(top = 4.dp),
    )
}
