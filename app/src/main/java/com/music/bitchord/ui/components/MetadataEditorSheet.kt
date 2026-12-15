package com.music.bitchord.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.metadata.AlbumEdit
import com.music.bitchord.data.metadata.CoverStore
import com.music.bitchord.data.metadata.TrackEdit
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.LocalMediaRepository
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.metadata.LocalTrack
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.BrowseItem
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Editar os metadados de um álbum: título, artista e capa.
 *
 * Levantado pelo host numa folha própria, como o rename de playlist: um campo
 * de texto e o teclado não têm lugar num menu flutuante.
 *
 * [initial] é a sobrescrita que já existe, se existe; os valores nela são os
 * que abrem nos campos, e os originais aparecem em cinza por baixo ("Hoje: …").
 * Um edit vazio (AlbumEdit() sem nenhum campo) é o "Restaurar": o host apaga a
 * sobrescrita e fecha.
 */
@Composable
fun AlbumMetadataEditor(
    browseId: String,
    initial: AlbumEdit?,
    currentTitle: String,
    currentArtist: String,
    currentCover: String?,
    onDismiss: () -> Unit,
    onSave: (AlbumEdit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // O que a tela mostra hoje: a edição, se existe; senão o original.
    val originalTitle = initial?.originalTitle ?: currentTitle.takeIf { it.isNotBlank() }
    val originalArtist = initial?.originalArtist ?: currentArtist.takeIf { it.isNotBlank() }
    val originalCover = initial?.originalCover ?: currentCover
    var title by remember { mutableStateOf(initial?.title ?: originalTitle.orEmpty()) }
    var artist by remember { mutableStateOf(initial?.artist ?: originalArtist.orEmpty()) }
    var picked by remember { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    // A capa deste álbum também nas músicas dele.
    var coverAll by remember { mutableStateOf(initial?.coverAllSongs ?: false) }
    val cover = picked?.toString() ?: initial?.cover ?: originalCover
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) picked = uri
    }

    MetadataEditorFrame(
        title = stringResource(R.string.edit_metadata),
        onDismiss = onDismiss,
        onRestore = { onSave(AlbumEdit()) },
        onSave = {
            val uri = picked
            val edit = AlbumEdit(
                title = title.trim().takeIf { it.isNotEmpty() && it != originalTitle },
                artist = artist.trim().takeIf { it.isNotEmpty() && it != originalArtist },
                cover = initial?.cover,
                coverAllSongs = coverAll,
                originalTitle = originalTitle,
                originalArtist = originalArtist,
                originalCover = originalCover,
            )
            if (uri == null) {
                onSave(edit)
            } else {
                saving = true
                scope.launch {
                    val file = CoverStore.import(context, browseId, uri)
                    saving = false
                    onSave(if (file != null) edit.copy(cover = file) else edit)
                }
            }
        },
        saveEnabled = !saving,
        showRestore = initial != null,
    ) {
        MetadataField(stringResource(R.string.metadata_title), title, { title = it })
        initial?.originalTitle?.let { MetadataOriginal(it) }
        MetadataField(stringResource(R.string.metadata_artist), artist, { artist = it })
        initial?.originalArtist?.let { MetadataOriginal(it) }
        Text(
            text = stringResource(R.string.metadata_cover),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (cover != null) {
                    AsyncImage(
                        model = cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
            TextButton(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            ) {
                Text(stringResource(R.string.metadata_choose_cover))
            }
            // A caixinha ao lado da capa.
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = coverAll,
                        onCheckedChange = { coverAll = it },
                        enabled = !saving,
                    )
                    Text(
                        text = stringResource(R.string.metadata_cover_all),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.metadata_cover_all_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
}

/**
 * Editar os metadados de uma faixa: título, artistas e número.
 *
 * O número é o que o app entende como posição ([com.music.bitchord.data.model.Song.trackNumber]):
 * vazio não é zero, é "não editei", e a posição na tracklist volta a valer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackMetadataEditor(
    videoId: String,
    initial: TrackEdit?,
    currentTitle: String,
    currentArtist: String,
    currentArtists: List<ArtistRef>,
    currentNumber: Int?,
    currentCover: String?,
    onDismiss: () -> Unit,
    onSave: (TrackEdit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val originalTitle = initial?.originalTitle ?: currentTitle.takeIf { it.isNotBlank() }
    val originalNumber = initial?.originalNumber ?: currentNumber
    val originalCover = initial?.originalCover ?: currentCover
    // O crédito que a tela mostra hoje, com as páginas que a linha trouxe: os
    // ids vêm de song.artists; um card sem crédito por artista cai no texto,
    // separado por vírgula, que é o que o campo antigo lia.
    val originalArtists = remember(videoId, currentArtists, currentArtist) {
        initial?.originalArtists
            ?: currentArtists
                .map { EditArtist(it.name, it.browseId) }
                .takeIf { it.isNotEmpty() }
            ?: (initial?.originalArtist ?: currentArtist)
                .split(",")
                .map { EditArtist(it.trim()) }
                .filter { it.name.isNotEmpty() }
    }
    val originalNames = originalArtists.map { it.name }
    var title by remember(videoId) {
        mutableStateOf(initial?.title ?: originalTitle.orEmpty())
    }
    var artists by remember(videoId) { mutableStateOf(initial?.artists ?: originalArtists) }
    var number by remember(videoId) {
        mutableStateOf(initial?.number?.toString() ?: originalNumber?.toString().orEmpty())
    }
    var picked by remember(videoId) { mutableStateOf<Uri?>(null) }
    var saving by remember(videoId) { mutableStateOf(false) }
    val cover = picked?.toString() ?: initial?.cover ?: originalCover
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) picked = uri
    }
    var query by remember(videoId) { mutableStateOf("") }
    var results by remember(videoId) { mutableStateOf<List<BrowseItem>>(emptyList()) }
    var searching by remember(videoId) { mutableStateOf(false) }
    var answered by remember(videoId) { mutableStateOf(false) }
    // A foto de quem está na lista: a do resultado escolhido veio junto; a de
    // uma edição antiga (só com o nome) é buscada uma vez, só para desenhar.
    var photos by remember(videoId) {
        mutableStateOf(
            (initial?.artists.orEmpty() + originalArtists)
                .mapNotNull { a -> a.photo?.let { a.name to it } }
                .toMap(),
        )
    }
    LaunchedEffect(videoId) {
        (initial?.artists.orEmpty() + originalArtists).forEach { a ->
            if (photos[a.name] != null) return@forEach
            val url = YtMusicRepository.searchArtists(a.name).getOrNull().orEmpty()
                .firstOrNull { it.title.equals(a.name, ignoreCase = true) }
                ?.thumbnailUrl
            if (url != null) photos = photos + (a.name to url)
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

    MetadataEditorFrame(
        title = stringResource(R.string.edit_metadata),
        onDismiss = onDismiss,
        onRestore = { onSave(TrackEdit()) },
        onSave = {
            val edit = TrackEdit(
                title = title.trim().takeIf { it.isNotEmpty() && it != originalTitle },
                artists = artists.takeIf {
                    it.isNotEmpty() && it.map { a -> a.name } != originalNames
                },
                number = number.toIntOrNull()?.takeIf { it in 1..999 && it != originalNumber },
                cover = initial?.cover,
                originalTitle = originalTitle,
                originalArtist = initial?.originalArtist ?: currentArtist.takeIf { it.isNotBlank() },
                originalArtists = originalArtists,
                originalNumber = originalNumber,
            )
            val uri = picked
            if (uri == null) {
                onSave(edit)
            } else {
                saving = true
                scope.launch {
                    val file = CoverStore.importTrack(context, videoId, uri)
                    saving = false
                    onSave(if (file != null) edit.copy(cover = file) else edit)
                }
            }
        },
        saveEnabled = !saving,
        showRestore = initial != null,
    ) {
        MetadataField(stringResource(R.string.metadata_title), title, { title = it })
        initial?.originalTitle?.let { MetadataOriginal(it) }

        Text(
            text = stringResource(R.string.metadata_artists),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (artists.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                artists.forEachIndexed { index, artist ->
                    ArtistChip(
                        artist = artist,
                        photo = artist.photo ?: photos[artist.name],
                        onRemove = { artists = artists.filterIndexed { i, _ -> i != index } },
                    )
                }
            }
        }
        MetadataField(
            label = stringResource(R.string.metadata_artist_search),
            value = query,
            onValueChange = { query = it },
        )
        val options = results.filter { row -> artists.none { it.browseId == row.browseId } }
        if (searching) {
            ArtistSearchNote(stringResource(R.string.metadata_artist_searching))
        } else if (answered && options.isEmpty()) {
            ArtistSearchNote(stringResource(R.string.metadata_artist_none))
        }
        options.take(MAX_ARTIST_RESULTS).forEach { item ->
            ArtistResultRow(item = item) {
                artists = artists + EditArtist(item.title, item.browseId, item.thumbnailUrl)
                query = ""
                results = emptyList()
                answered = false
            }
        }
        if (query.isNotBlank()) {
            TextButton(
                onClick = {
                    artists = artists + EditArtist(query.trim())
                    query = ""
                    results = emptyList()
                    answered = false
                },
            ) {
                Text(stringResource(R.string.metadata_artist_free, query.trim()))
            }
            ArtistSearchNote(stringResource(R.string.metadata_artist_plain_hint))
        }
        initial?.originalArtist?.let { MetadataOriginal(it) }

        MetadataField(
            label = stringResource(R.string.metadata_number),
            value = number,
            onValueChange = { number = it.filter(Char::isDigit).take(3) },
            hint = stringResource(R.string.metadata_number_hint),
            keyboardType = KeyboardType.Number,
        )
        initial?.originalNumber?.let { MetadataOriginal(it.toString()) }

        Text(
            text = stringResource(R.string.metadata_cover),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (cover != null) {
                    AsyncImage(
                        model = cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
            TextButton(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            ) {
                Text(stringResource(R.string.metadata_choose_cover))
            }
        }
    }
}

/**
 * O corpo comum das duas telas: cabeçalho com voltar e título, a divisória, os
 * campos e o rodapé com Restaurar e Salvar.
 */
@Composable
private fun MetadataEditorFrame(
    title: String,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean = true,
    /** "Restaurar" só existe quando há uma versão sua para apagar. */
    showRestore: Boolean = true,
    content: @Composable () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Column(
        Modifier
            .fillMaxWidth()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 22.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    SfIcons.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
        ) {
            content()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showRestore) {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onRestore()
                    },
                ) {
                    Text(stringResource(R.string.metadata_restore))
                }
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSave()
                },
                enabled = saveEnabled,
            ) {
                Text(stringResource(R.string.metadata_save))
            }
        }
    }
}

/** Um campo de texto com rótulo em cima, no molde do rename de playlist. */
@Composable
private fun MetadataField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(11.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = keyboardType),
            keyboardActions = KeyboardActions(onDone = { }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (hint != null) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Hoje: …" — o valor original por baixo do campo, em cinza. */
@Composable
private fun MetadataOriginal(value: String) {
    Text(
        text = stringResource(R.string.metadata_today, value),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** O tempo entre a última tecla e a busca no catálogo. */
private const val ARTIST_SEARCH_DEBOUNCE_MS = 350L

/** Quantos resultados da busca cabem na folha; a função devolve até 8. */
private const val MAX_ARTIST_RESULTS = 4

/** A cápsula de um artista já na faixa: foto, nome e o x que o tira. */
@Composable
private fun ArtistChip(artist: EditArtist, photo: String?, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(start = 5.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ArtistAvatar(name = artist.name, photo = photo, side = 24.dp)
        Text(
            text = artist.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp),
        )
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SfIcons.Close,
                contentDescription = stringResource(R.string.metadata_artist_remove, artist.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/** Uma linha da busca: a foto do artista e o nome; o toque escolhe. */
@Composable
private fun ArtistResultRow(item: BrowseItem, onPick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onPick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArtistAvatar(name = item.title, photo = item.thumbnailUrl, side = 36.dp)
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A foto do artista, ou a inicial do nome quando não há foto nenhuma. */
@Composable
private fun ArtistAvatar(name: String, photo: String?, side: Dp) {
    Box(
        Modifier
            .size(side)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface),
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** As linhas cinzas da busca: buscando, nenhum resultado, nome sem página. */
@Composable
private fun ArtistSearchNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** Posição em que a linha entra; é o número que ele digita. */
private fun Int.clampPosition(): Int = coerceIn(1, 999)

/**
 * Encaixar um arquivo do celular num álbum do YouTube.
 *
 * As tags vêm do próprio arquivo na abertura, o mesmo leitor que a Música
 * local usa -, então o que ele vê no formulário é o que o arquivo diz de
 * si, e não um palpite. O álbum de destino não está aqui: é o álbum de
 * onde a folha foi aberta.
 */
@Composable
fun LocalTrackEditor(
    albumId: String,
    position: Int,
    uri: Uri,
    onDismiss: () -> Unit,
    onSave: (LocalTrack) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // A chave nasce aqui e não muda mais, nem quando ele troca o arquivo:
    // é o id do registro e o videoId da linha.
    val id = remember(uri) { "lt_" + UUID.randomUUID() }
    var title by remember(uri) { mutableStateOf("") }
    var artists by remember(uri) { mutableStateOf("") }
    var number by remember(uri) { mutableStateOf(position.toString()) }
    var duration by remember(uri) { mutableStateOf<String?>(null) }
    var cover by remember(uri) { mutableStateOf<String?>(null) }
    var pickedCover by remember(uri) { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(uri) {
        val song = LocalMediaRepository.songFromUri(context, uri)
        title = song.title
        artists = song.artist
            .takeUnless { it.isBlank() || it.equals("Unknown Artist", true) }
            .orEmpty()
        duration = song.durationText
        cover = song.thumbnailUrl
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) pickedCover = it
    }

    MetadataEditorFrame(
        title = stringResource(R.string.add_local_file),
        onDismiss = onDismiss,
        // Não há versão sua para restaurar: é a primeira vez desta linha.
        onRestore = {},
        showRestore = false,
        saveEnabled = !saving,
        onSave = {
            val names = artists.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (title.isBlank()) return@MetadataEditorFrame
            saving = true
            scope.launch {
                // A capa escolhida (ou a embutida) vira arquivo do app,
                // no mesmo canto e no mesmo tamanho da capa de álbum.
                val source = pickedCover ?: cover?.let(Uri::parse)
                val saved = source?.let { CoverStore.import(context, "local:$id", it) }
                saving = false
                onSave(
                    LocalTrack(
                        id = id,
                        albumId = albumId,
                        uri = uri.toString(),
                        path = null,
                        title = title.trim(),
                        artists = names.map { ArtistRef(it) },
                        number = number.toIntOrNull()?.clampPosition() ?: position,
                        durationText = duration,
                        cover = saved ?: cover,
                        addedAt = System.currentTimeMillis(),
                    ),
                )
            }
        },
    ) {
        MetadataField(stringResource(R.string.metadata_title), title, { title = it })
        MetadataField(
            label = stringResource(R.string.metadata_artists),
            value = artists,
            onValueChange = { artists = it },
        )
        MetadataField(
            label = stringResource(R.string.local_track_position),
            value = number,
            onValueChange = { number = it.filter(Char::isDigit).take(3) },
            hint = stringResource(R.string.metadata_number_hint),
            keyboardType = KeyboardType.Number,
        )
        Text(
            text = stringResource(R.string.metadata_cover),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val shown = pickedCover?.toString() ?: cover
                if (shown != null) {
                    AsyncImage(
                        model = shown,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
            TextButton(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            ) {
                Text(stringResource(R.string.metadata_choose_cover))
            }
        }
    }
}
