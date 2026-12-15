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
        }
    }
}

/**
 * Editar os metadados de uma faixa: título, artistas e número.
 *
 * O número é o que o app entende como posição ([com.music.bitchord.data.model.Song.trackNumber]):
 * vazio não é zero, é "não editei", e a posição na tracklist volta a valer.
 */
@Composable
fun TrackMetadataEditor(
    videoId: String,
    initial: TrackEdit?,
    currentTitle: String,
    currentArtist: String,
    currentNumber: Int?,
    onDismiss: () -> Unit,
    onSave: (TrackEdit) -> Unit,
) {
    val originalTitle = initial?.originalTitle ?: currentTitle.takeIf { it.isNotBlank() }
    val originalArtist = initial?.originalArtist ?: currentArtist.takeIf { it.isNotBlank() }
    val originalNumber = initial?.originalNumber ?: currentNumber
    var title by remember(videoId) {
        mutableStateOf(initial?.title ?: originalTitle.orEmpty())
    }
    var artists by remember(videoId) {
        mutableStateOf(
            initial?.artists?.joinToString(", ") ?: originalArtist.orEmpty(),
        )
    }
    var number by remember(videoId) {
        mutableStateOf(initial?.number?.toString() ?: originalNumber?.toString().orEmpty())
    }

    MetadataEditorFrame(
        title = stringResource(R.string.edit_metadata),
        onDismiss = onDismiss,
        onRestore = { onSave(TrackEdit()) },
        onSave = {
            val names = artists.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val originalNames = originalArtist.orEmpty()
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }
            onSave(
                TrackEdit(
                    title = title.trim().takeIf { it.isNotEmpty() && it != originalTitle },
                    artists = names.takeIf { it.isNotEmpty() && it != originalNames },
                    number = number.toIntOrNull()?.takeIf { it in 1..999 && it != originalNumber },
                    originalTitle = originalTitle,
                    originalArtist = originalArtist,
                    originalNumber = originalNumber,
                ),
            )
        },
        showRestore = initial != null,
    ) {
        MetadataField(stringResource(R.string.metadata_title), title, { title = it })
        initial?.originalTitle?.let { MetadataOriginal(it) }
        MetadataField(
            label = stringResource(R.string.metadata_artists),
            value = artists,
            onValueChange = { artists = it },
        )
        initial?.originalArtist?.let { MetadataOriginal(it) }
        MetadataField(
            label = stringResource(R.string.metadata_number),
            value = number,
            onValueChange = { number = it.filter(Char::isDigit).take(3) },
            hint = stringResource(R.string.metadata_number_hint),
            keyboardType = KeyboardType.Number,
        )
        initial?.originalNumber?.let { MetadataOriginal(it.toString()) }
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
