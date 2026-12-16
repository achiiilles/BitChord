package com.music.bitchord.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.canvas.AlbumDescriptionRepository
import com.music.bitchord.data.metadata.AlbumEdit
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.metadata.ReleaseTypes
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.components.ALERT_CORNER
import com.music.bitchord.ui.components.ALERT_WIDTH
import com.music.bitchord.ui.components.AlertAction
import com.music.bitchord.ui.components.AlertRule
import com.music.bitchord.ui.components.ArtistResultRow
import com.music.bitchord.ui.components.ArtistSearchNote
import com.music.bitchord.ui.components.ExplicitBadge
import com.music.bitchord.ui.components.SCRIM_COLOR
import com.music.bitchord.ui.components.SongRow
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.ArtworkPalette
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * A página espelhada da página de álbum: as mesmas peças, nas mesmas medidas, com
 * cada informação editável no lugar. Do controle do álbum para baixo ela é a
 * página, apagada a 0.38 e sem toque nenhum.
 */

/** O mesmo alpha que a página usa num controle que não pode ser tocado. */
private const val INERT_ALPHA = 0.38f

/**
 * O valor de tudo o que NÃO é campo — o 0.55 do aleatório apagado. O realce do que
 * se edita é este contraste, e não um enfeite em cima do texto.
 */
private const val FIELD_DIM_ALPHA = 0.55f

private val INFO_TEXT_FIELD_HEIGHT = 160.dp

// O RASCUNHO --------------------------------------------------------------------

/**
 * O que ele mudou desde que a página abriu.
 *
 * Vive fora do composable de propósito: o check mora na barra do topo, que é do
 * host, e os campos moram na página. Com o rascunho num lugar só, os dois leem a
 * mesma verdade, e o "tem alteração" nunca discorda do que está na tela.
 */
@Stable
class AlbumInfoDraft(
    val browseId: String,
    private val initial: AlbumEdit?,
    val originalTitle: String,
    val originalArtist: String,
    val originalArtistId: String?,
    val originalCover: String?,
    val originalYear: Int?,
    val originalType: String,
    val originalDescription: String,
    val originalExplicit: Boolean,
    val maxSide: Int,
) {
    var title by mutableStateOf(initial?.title ?: originalTitle)
    var artist by mutableStateOf(initial?.artist ?: originalArtist)
    var artistId by mutableStateOf(initial?.artistId ?: originalArtistId)
    var year by mutableStateOf((initial?.year ?: originalYear)?.toString().orEmpty())
    var type by mutableStateOf(initial?.releaseType ?: originalType)
    var explicit by mutableStateOf(initial?.explicit ?: originalExplicit)
    var description by mutableStateOf(initial?.description ?: originalDescription)

    /** A foto escolhida nesta sessão, ainda não importada. */
    var picked by mutableStateOf<Uri?>(null)

    /** A capa que já estava salva (a do YouTube não conta como edição). */
    val savedCover: String? = initial?.cover
    private val coverAllSongs: Boolean = initial?.coverAllSongs == true
    private val extras = initial?.extras
    val hasSavedEdit: Boolean = initial != null

    var saving by mutableStateOf(false)

    /** O ano que a linha mostra enquanto o campo está intocado. */
    val shownYear: String get() = year.ifBlank { originalYear?.toString().orEmpty() }

    val dirty: Boolean
        get() =
            picked != null ||
                title.trim() != originalTitle.trim() ||
                artist.trim() != originalArtist.trim() ||
                year.trim() != (originalYear?.toString() ?: "") ||
                type != originalType ||
                explicit != originalExplicit ||
                description.trim() != originalDescription.trim()

    /**
     * O que vai para o disco no check.
     *
     * Trocar o artista troca o subtítulo inteiro na página (remapDetail), e o
     * subtítulo é quem carregava o ano e o tipo: por isso, com o artista mexido,
     * ano e tipo são gravados junto, mesmo sem ele ter tocado nos dois. Sem isso a
     * linha perderia "EP" e "2023" por causa de uma troca de nome.
     */
    fun toEdit(importedCover: String?): AlbumEdit {
        val artistChanged = artist.trim() != originalArtist
        val yearInt = year.trim().toIntOrNull()
        return AlbumEdit(
            title = title.trim().takeIf { it.isNotEmpty() && it != originalTitle },
            artist = artist.trim().takeIf { it.isNotEmpty() && it != originalArtist },
            artistId = if (artistChanged) artistId else null,
            cover = importedCover ?: savedCover,
            coverAllSongs = coverAllSongs,
            originalTitle = originalTitle,
            originalArtist = originalArtist,
            originalCover = originalCover,
            year = if (artistChanged || yearInt != originalYear) yearInt else null,
            releaseType = if (artistChanged || type != originalType) type else null,
            explicit = explicit.takeIf { it != originalExplicit },
            description = description.trim()
                .takeIf { it.isNotEmpty() && it != originalDescription.trim() },
            extras = extras,
        )
    }
}

/** O rascunho de uma abertura da página. Um por entrada na pilha. */
@Composable
fun albumInfoDraftOf(page: DetailPage, songs: List<Song>): AlbumInfoDraft {
    val configuration = LocalConfiguration.current
    val language = (
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.locales[0].language
        } else {
            configuration.locale.language
        }
    ).lowercase(Locale.ROOT)
    // Fora do remember: headerLines é @Composable.
    val credit = page.headerLines(songs.size).first
        .ifBlank { songs.firstOrNull()?.artist.orEmpty() }
    val described = AlbumDescriptionRepository.cached("${page.browseId}|$language")?.text
        ?: page.description.orEmpty()
    return remember(page.browseId) {
        val initial = MetadataOverrides.albumEdit(page.browseId)
        AlbumInfoDraft(
            browseId = page.browseId,
            initial = initial,
            originalTitle = initial?.originalTitle ?: page.title,
            originalArtist = initial?.originalArtist ?: credit,
            originalArtistId = initial?.artistId ?: page.artists.firstOrNull()?.browseId,
            originalCover = initial?.originalCover ?: page.thumbnailUrl,
            originalYear = infoSubtitleYear(page.subtitle),
            originalType = infoSubtitleType(page.subtitle),
            originalDescription = described,
            originalExplicit = songs.any { it.isExplicit == true },
            maxSide = initial?.extras?.coverMaxSide ?: 1000,
        )
    }
}

/** O ano que fecha o subtítulo da página, quando ele está lá ("… · 2024"). */
private fun infoSubtitleYear(subtitle: String): Int? =
    subtitle.split("•", "·")
        .map { it.trim() }
        .lastOrNull { it.length == 4 && it.all(Char::isDigit) }
        ?.toIntOrNull()

/** O tipo que o subtítulo diz ("Single", "EP"), ou "album" quando ele não diz. */
private fun infoSubtitleType(subtitle: String): String {
    val parts = subtitle.split("•", "·").map { it.trim().lowercase() }
    return when {
        parts.any { it == "single" } -> ReleaseTypes.SINGLE
        parts.any { it == "ep" } -> ReleaseTypes.EP
        parts.any { it == "compilation" || it == "compilação" } -> ReleaseTypes.COMPILATION
        else -> ReleaseTypes.ALBUM
    }
}

// A TELA ------------------------------------------------------------------------

private enum class InfoSheetKind { TITLE, ARTIST, DESCRIPTION }

@Composable
fun AlbumInfoScreen(
    page: DetailPage,
    songs: List<Song>,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onRestore: () -> Unit,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) draft.picked = it
    }
    var sheet by remember { mutableStateOf<InfoSheetKind?>(null) }
    var typeOpen by remember { mutableStateOf(false) }
    var editingYear by remember { mutableStateOf(false) }
    val cover = draft.picked?.toString() ?: draft.savedCover ?: draft.originalCover

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().background(palette.background),
    ) {
        item(key = "info-header") {
            InfoHeader(
                page = page,
                songs = songs,
                draft = draft,
                palette = palette,
                cover = cover,
                typeOpen = typeOpen,
                editingYear = editingYear,
                onCover = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onTitle = { sheet = InfoSheetKind.TITLE },
                onArtist = { sheet = InfoSheetKind.ARTIST },
                onType = { typeOpen = !typeOpen },
                onPickType = { picked ->
                    draft.type = picked
                    typeOpen = false
                },
                onYear = { editingYear = true },
                onYearDone = { editingYear = false },
                onExplicit = { draft.explicit = !draft.explicit },
            )
        }

        item(key = "info-description") {
            InfoDescription(
                text = draft.description,
                palette = palette,
                onEdit = { sheet = InfoSheetKind.DESCRIPTION },
            )
        }

        item(key = "info-controls") {
            Spacer(Modifier.height(22.dp))
            InfoInertControls(
                palette = palette,
                saved = page.library?.saved == true,
            )
        }

        itemsIndexed(songs, key = { _, song -> "info-row-${song.videoId}" }) { index, song ->
            SongRow(
                song = song,
                onClick = {},
                modifier = Modifier
                    .alpha(INERT_ALPHA)
                    .clearAndSetSemantics { },
                trackNumber = song.trackNumber ?: (index + 1),
                subtitleColor = palette.onBackgroundVariant,
                rowBackground = palette.background,
                downloadedTint = null,
                isCurrent = false,
                isPlaying = false,
                activeTint = palette.accent,
            )
        }

        item(key = "info-foot") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (draft.hasSavedEdit) {
                    TextButton(onClick = onRestore) {
                        Text(
                            text = stringResource(R.string.metadata_restore),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    when (sheet) {
        InfoSheetKind.TITLE -> {
            var text by remember { mutableStateOf(draft.title) }
            InfoSheet(
                title = stringResource(R.string.metadata_title),
                onDone = {
                    draft.title = text.trim().ifEmpty { draft.originalTitle }
                    sheet = null
                },
                onDismiss = { sheet = null },
                palette = palette,
            ) {
                InfoTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = false,
                    keyboardType = KeyboardType.Text,
                )
            }
        }
        InfoSheetKind.ARTIST -> {
            var name by remember { mutableStateOf(draft.artist) }
            var pickedId by remember { mutableStateOf(draft.artistId) }
            InfoSheet(
                title = stringResource(R.string.metadata_artist),
                onDone = {
                    val clean = name.trim()
                    draft.artist = clean.ifEmpty { draft.originalArtist }
                    draft.artistId = if (clean == draft.originalArtist) {
                        draft.originalArtistId
                    } else {
                        pickedId
                    }
                    sheet = null
                },
                onDismiss = { sheet = null },
                palette = palette,
            ) {
                InfoArtistSearch(
                    name = name,
                    onName = {
                        name = it
                        pickedId = null
                    },
                    onPick = { item ->
                        name = item.title
                        pickedId = item.browseId
                    },
                )
            }
        }
        InfoSheetKind.DESCRIPTION -> {
            var text by remember { mutableStateOf(draft.description) }
            InfoSheet(
                title = stringResource(R.string.album_info_description),
                onDone = {
                    draft.description = text
                    sheet = null
                },
                onDismiss = { sheet = null },
                palette = palette,
            ) {
                InfoTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = false,
                    keyboardType = KeyboardType.Text,
                    minHeight = INFO_TEXT_FIELD_HEIGHT,
                )
            }
        }
        null -> Unit
    }
}

// O CABEÇALHO -------------------------------------------------------------------

@Composable
private fun InfoHeader(
    page: DetailPage,
    songs: List<Song>,
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    cover: String?,
    typeOpen: Boolean,
    editingYear: Boolean,
    onCover: () -> Unit,
    onTitle: () -> Unit,
    onArtist: () -> Unit,
    onType: () -> Unit,
    onPickType: (String) -> Unit,
    onYear: () -> Unit,
    onYearDone: () -> Unit,
    onExplicit: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // A capa, nas medidas da página: margem do texto, quadrada, canto de 10dp,
        // fundo da página atrás. Sem sombra, como na página.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ABOUT_GUTTER)
                .aspectRatio(1f)
                .clip(SLEEVE_SHAPE)
                .background(palette.elevated)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCover,
                ),
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover?.artworkAt(HEADER_ART_PX),
                    contentDescription = stringResource(R.string.metadata_cover),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Spacer(Modifier.height(GAP_CAPA_TITULO))
        InfoTitle(
            title = draft.title.ifBlank { draft.originalTitle },
            palette = palette,
            onClick = onTitle,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 8.dp)
                .padding(horizontal = ABOUT_GUTTER),
        ) {
            InfoCredit(
                artist = draft.artist.ifBlank { draft.originalArtist },
                palette = palette,
                onClick = onArtist,
            )
            Spacer(Modifier.height(6.dp))
            InfoMetaLine(
                draft = draft,
                palette = palette,
                trackCount = songs.size,
                playtime = songs.playtime(),
                onType = onType,
                onYear = onYear,
                onYearDone = onYearDone,
                editingYear = editingYear,
                onExplicit = onExplicit,
            )
            if (typeOpen) {
                InfoTypeList(
                    current = draft.type,
                    palette = palette,
                    onPick = onPickType,
                )
            }
        }
    }
}

/**
 * O título com o medidor da página de álbum: o maior tamanho em que o nome fecha em
 * no máximo duas linhas, com a última passando de metade da largura.
 */
@Composable
private fun InfoTitle(title: String, palette: ArtworkPalette, onClick: () -> Unit) {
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
            modifier = Modifier
                .fillMaxWidth()
                .infoField(onClick)
                .alpha(fieldReveal(0)),
        )
    }
}

@Composable
private fun InfoCredit(
    artist: String,
    palette: ArtworkPalette,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = artist,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onBackgroundVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .infoField(onClick)
                .alpha(fieldReveal(1)),
        )
    }
}

/**
 * "E  EP · 2023 · 6 Faixas · 12 min".
 *
 * As duas espaços em volta do ponto da página viraram 7dp aqui, porque a linha é
 * feita de pedaços tocáveis; o desenho é o mesmo. Os pontos, o número de faixas e a
 * duração ficam a 55%: o que está cheio se edita, o que está apagado não. O E
 * desligado fica no lugar, apagado — senão não haveria o que tocar para ligar.
 */
@Composable
private fun InfoMetaLine(
    draft: AlbumInfoDraft,
    palette: ArtworkPalette,
    trackCount: Int,
    playtime: String?,
    onType: () -> Unit,
    onYear: () -> Unit,
    onYearDone: () -> Unit,
    editingYear: Boolean,
    onExplicit: () -> Unit,
) {
    val metaStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val dim = palette.onBackgroundVariant.copy(alpha = FIELD_DIM_ALPHA)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .alpha(if (draft.explicit) fieldReveal(4) else FIELD_DIM_ALPHA)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onExplicit,
                )
                .padding(horizontal = 4.dp, vertical = 5.dp),
        ) {
            ExplicitBadge(
                color = if (draft.explicit) {
                    palette.onBackgroundVariant
                } else {
                    palette.onBackgroundVariant.copy(alpha = FIELD_DIM_ALPHA)
                },
            )
        }
        Spacer(Modifier.width(2.dp))

        Text(
            text = releaseTypeLabel(draft.type) ?: stringResource(R.string.release_type_album),
            style = metaStyle,
            color = palette.onBackgroundVariant,
            modifier = Modifier.infoField(onType).alpha(fieldReveal(2)),
        )

        if (draft.shownYear.isNotEmpty()) {
            InfoDot(metaStyle, dim)
            if (editingYear) {
                val yearFocus = remember { FocusRequester() }
                LaunchedEffect(Unit) { yearFocus.requestFocus() }
                BasicTextField(
                    value = draft.year,
                    onValueChange = { raw -> draft.year = raw.filter(Char::isDigit).take(4) },
                    singleLine = true,
                    textStyle = metaStyle.copy(color = palette.onBackgroundVariant),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onYearDone() }),
                    modifier = Modifier
                        .width(46.dp)
                        .focusRequester(yearFocus),
                )
            } else {
                Text(
                    text = draft.shownYear,
                    style = metaStyle,
                    color = palette.onBackgroundVariant,
                    modifier = Modifier.infoField(onYear).alpha(fieldReveal(3)),
                )
            }
        }

        if (trackCount > 0) {
            InfoDot(metaStyle, dim)
            Text(
                text = pluralStringResource(R.plurals.track_count_plural, trackCount, trackCount)
                    .capitalizeWords(),
                style = metaStyle,
                color = dim,
            )
        }
        if (!playtime.isNullOrEmpty()) {
            InfoDot(metaStyle, dim)
            Text(text = playtime, style = metaStyle, color = dim)
        }
    }
}

@Composable
private fun InfoDot(style: TextStyle, color: Color) {
    Spacer(Modifier.width(7.dp))
    Text(text = "·", style = style.copy(fontWeight = FontWeight.Black), color = color)
    Spacer(Modifier.width(7.dp))
}

/** A lista do tipo de mídia, aberta ali embaixo da linha, com o check no atual. */
@Composable
private fun InfoTypeList(
    current: String,
    palette: ArtworkPalette,
    onPick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        ReleaseTypes.all.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onPick(option) }
                    .padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = releaseTypeLabel(option) ?: option,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.onBackground,
                    modifier = Modifier.weight(1f),
                )
                if (option == current) {
                    Icon(
                        SfIcons.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

// A DESCRIÇÃO -------------------------------------------------------------------

@Composable
private fun InfoDescription(text: String, palette: ArtworkPalette, onEdit: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
            thickness = 0.5.dp,
            color = palette.divider,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .infoField(onEdit)
                .alpha(fieldReveal(5))
                .padding(horizontal = ABOUT_GUTTER)
                .padding(top = 8.dp, bottom = 8.dp),
        ) {
            Text(
                text = text.ifBlank { stringResource(R.string.album_info_add_description) },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.onBackgroundVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = ABOUT_GUTTER),
            thickness = 0.5.dp,
            color = palette.divider,
        )
    }
}

// O QUE NÃO É CAMPO: OS CONTROLES E A TRACKLIST, APAGADOS -------------------------

/**
 * A fileira de controles da página, desenhada e não respondida.
 *
 * Ícones puros, sem clickable nenhum: não são botões desabilitados, são desenho. O
 * alpha é o mesmo 0.38 que a página usa num controle que não pode ser tocado; a
 * tracklist logo abaixo leva o mesmo.
 */
@Composable
private fun InfoInertControls(palette: ArtworkPalette, saved: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(INERT_ALPHA)
            .clearAndSetSemantics { }
            .padding(horizontal = ABOUT_GUTTER),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (saved) SfIcons.StarFill else SfIcons.Star,
            contentDescription = null,
            tint = palette.onBackground,
            modifier = Modifier.offset(x = (-7).dp).size(44.dp).padding(10.dp),
        )
        Icon(
            imageVector = SfIcons.Download,
            contentDescription = null,
            tint = palette.onBackground,
            modifier = Modifier.offset(x = (-7).dp).size(44.dp).padding(10.dp),
        )
        Icon(
            imageVector = BitChordIcons.Shuffle,
            contentDescription = null,
            tint = palette.onBackground,
            modifier = Modifier.offset(x = (-7).dp).size(44.dp).padding(10.dp),
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(palette.onBackground),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = BitChordIcons.Play,
                contentDescription = null,
                tint = palette.background,
                modifier = Modifier.size(34.dp),
            )
        }
    }
    Spacer(Modifier.height(10.dp))
}

// AS FOLHAS ---------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfoSheet(
    title: String,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
    palette: ArtworkPalette,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 26.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDone) {
                    Text(
                        text = stringResource(R.string.album_info_done),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun InfoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean,
    keyboardType: KeyboardType,
    minHeight: Dp = 0.dp,
) {
    val focus = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onBackground,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(top = 12.dp, bottom = 12.dp),
    )
}

/** O nome do artista e a busca do catálogo embaixo, para escolher o que tem página. */
@Composable
private fun InfoArtistSearch(
    name: String,
    onName: (String) -> Unit,
    onPick: (BrowseItem) -> Unit,
) {
    var results by remember { mutableStateOf<List<BrowseItem>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var answered by remember { mutableStateOf(false) }
    LaunchedEffect(name) {
        val text = name.trim()
        results = emptyList()
        answered = false
        if (text.isEmpty()) {
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(350)
        results = YtMusicRepository.searchArtists(text).getOrNull().orEmpty()
        searching = false
        answered = true
    }
    Column(Modifier.fillMaxWidth()) {
        InfoTextField(
            value = name,
            onValueChange = onName,
            singleLine = true,
            keyboardType = KeyboardType.Text,
        )
        if (searching) {
            ArtistSearchNote(stringResource(R.string.metadata_artist_searching))
        } else if (answered && results.isEmpty()) {
            ArtistSearchNote(stringResource(R.string.metadata_artist_none))
        }
        results.take(4).forEach { item ->
            ArtistResultRow(item = item) { onPick(item) }
        }
        if (name.isNotBlank()) {
            ArtistSearchNote(stringResource(R.string.metadata_artist_plain_hint))
        }
    }
}

// O ALERTA DE DESCARTAR ---------------------------------------------------------

/**
 * "Tem certeza que quer descartar a edição?" — o alerta do app, não o do Android.
 * Fica no MainActivity, no Box de sobreposição, para o véu cobrir a tela toda.
 */
@Composable
fun DiscardEditsAlert(onDiscard: () -> Unit, onKeep: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SCRIM_COLOR)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onKeep,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(ALERT_WIDTH)
                .clip(RoundedCornerShape(ALERT_CORNER))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.album_info_discard),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.W600,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 19.dp),
            )
            AlertRule()
            AlertAction(
                label = stringResource(R.string.album_info_discard_action),
                emphasised = false,
                destructive = true,
                onClick = onDiscard,
            )
            AlertRule()
            AlertAction(
                label = stringResource(R.string.cancel),
                emphasised = true,
                onClick = onKeep,
            )
        }
    }
}

// O REALCE ----------------------------------------------------------------------

/**
 * A entrada de um campo: uma passagem de 0.55 para o valor cheio ao abrir a página,
 * com 40ms entre um campo e o seguinte. É a única animação da página, e é o que diz
 * uma vez, sem enfeite nenhum, quais peças respondem ao toque.
 */
@Composable
private fun fieldReveal(index: Int): Float {
    var lit by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { lit = true }
    val value by animateFloatAsState(
        targetValue = if (lit) 1f else FIELD_DIM_ALPHA,
        animationSpec = tween(durationMillis = 180, delayMillis = index * 40),
        label = "infoFieldReveal$index",
    )
    return value
}

/** O campo no toque: sem ripple, e caindo para 0.60 enquanto o dedo está nele. */
@Composable
private fun Modifier.infoField(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    return this
        .clip(RoundedCornerShape(6.dp))
        .clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
        .alpha(if (pressed) 0.60f else 1f)
}

/** "10 faixas" → "10 Faixas", como a página desenha. */
private fun String.capitalizeWords(): String =
    split(' ').joinToString(" ") { word ->
        word.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }
