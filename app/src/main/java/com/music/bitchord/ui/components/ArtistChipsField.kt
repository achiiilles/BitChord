package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.HorizontalDivider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.AppleArtistPhotos
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.metadata.EditArtist
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * As cores do campo. O tema do app e o padrao; a pagina de informacoes passa a paleta.
 * #170: chipEdge/chipEdgeWidth sao o fio de 1dp do mini player em volta do
 * preenchimento; com o padrao (Unspecified/0dp) o desenho antigo fica igual.
 */
data class ArtistFieldColors(
    val ink: Color,
    val secondary: Color,
    val chip: Color,
    val accent: Color,
    val chipEdge: Color = Color.Unspecified,
    val chipEdgeWidth: Dp = 0.dp,
)

@Composable
fun themeArtistFieldColors(): ArtistFieldColors = ArtistFieldColors(
    ink = MaterialTheme.colorScheme.onBackground,
    secondary = MaterialTheme.colorScheme.onSurfaceVariant,
    chip = MaterialTheme.colorScheme.surfaceVariant,
    accent = MaterialTheme.colorScheme.primary,
)

private fun Modifier.artistSurface(shape: RoundedCornerShape, colors: ArtistFieldColors): Modifier {
    val edge = if (colors.chipEdgeWidth > 0.dp && colors.chipEdge != Color.Unspecified) {
        Modifier.border(colors.chipEdgeWidth, colors.chipEdge, shape)
    } else {
        Modifier
    }
    return this
        .then(edge)
        .clip(shape)
        .background(colors.chip)
}

private const val ARTIST_SEARCH_DEBOUNCE_MS = 350L

/** #168: tres resultados, e nao quatro: cada linha tem 44dp, entao 132dp no total. */
private const val MAX_ARTIST_RESULTS = 3

// #168: as medidas do bloco, num lugar so.
//
// O campo: corpo 16sp com entrelinha de 20sp, 8dp em cima e 8 embaixo = 36dp;
// pilula inteira (#170: CircleShape, raio = metade da altura, igual as
// capsulas), com o preenchimento e o fio de 1dp do mini player e o fio de foco
// do #163 (1dp do acento a 30%, 160ms) por cima quando ele tem o foco.
private val ARTIST_FIELD_SHAPE = CircleShape
private val ARTIST_FIELD_PAD_H = 12.dp
private val ARTIST_FIELD_PAD_V = 8.dp
private const val ARTIST_FIELD_LINE_ALPHA = 0.30f
private const val ARTIST_FIELD_LINE_MS = 160

// A linha da lista: 44dp, o alvo de toque minimo do HIG; a foto e de 24dp e o
// nome de 16sp, como nos outros campos da pagina.
private val ARTIST_ROW_HEIGHT = 44.dp
private val ARTIST_ROW_SHAPE = RoundedCornerShape(8.dp)
private val ARTIST_ROW_PAD_H = 4.dp
private val ARTIST_FACE_SIDE = 24.dp
private val ARTIST_FACE_GAP = 8.dp

// O aviso: 12sp numa linha, na cor secundaria da paleta.
private const val ARTIST_NOTE_SIZE = 12
private const val ARTIST_NOTE_LINE = 16

// O mesmo par de #163: entra em 180ms, sai em 140ms, na curva do iOS.
private const val ARTIST_FADE_IN_MS = 180
private const val ARTIST_FADE_OUT_MS = 140

/**
 * Os artistas de um album ou de uma faixa: as capsulas com foto e o x, a busca
 * com espera e os resultados, escrita no lugar do credito na pagina
 * "Informacoes do album" (#155).
 *
 * #168: o bloco inline ficou compacto. O campo de busca e uma pilula de 36dp
 * que so se acende no foco; cada resultado e uma linha de 44dp com foto de
 * 24dp, sem caixa e sem divisoria, no maximo tres; "Usar … sem pagina" e uma
 * linha da mesma lista, com o + no lugar da foto; e o aviso e uma frase de
 * 12sp apagada, que so aparece depois de digitar.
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
    /** #170: quantos artistas do comeco ficam na linha normal (foto + nome), sem capsula. */
    pinnedCount: Int = 0,
    modifier: Modifier = Modifier,
    /** #178: a foto ja carregada do primeiro artista (a da pagina), para a capsula dele nao buscar outra nem piscar. */
    leadPhoto: String? = null,
    /** #178: o minimo de artistas; quando a lista esta nesse numero, o x some porque nao teria efeito. */
    minArtists: Int = 0,
    /** Desligado (salvando/saindo), busca e capsulas nao respondem. */
    enabled: Boolean = true,
    /** Quantos resultados mostrar; o painel do editor reserva menos altura. */
    maxResults: Int = MAX_ARTIST_RESULTS,
    /**
     * Pedir o foco (e o teclado) ao compor. O painel do editor do álbum abre
     * já escrevendo; a página de tags abre em repouso, sem teclado.
     */
    autoFocus: Boolean = true,
    /** Rolar até o campo quando ele ganha foco (página rolável das tags). */
    bringIntoViewOnFocus: Boolean = false,
    /**
     * Respiro interno da cápsula de busca. O padrão é o bloco inline
     * compacto (36dp); os editores passam o respiro dos outros campos
     * deles, na altura comum das cápsulas.
     */
    searchFieldPadH: Dp = ARTIST_FIELD_PAD_H,
    searchFieldPadV: Dp = ARTIST_FIELD_PAD_V,
    /**
     * Modo editor: busca na cápsula comum dos editores (com lupa) e
     * resultados como linhas direto na superfície que chama, com
     * divisórias recuadas — sem contêiner aninhado. O padrão é a lista
     * solta do bloco inline.
     */
    groupedResults: Boolean = false,
    /**
     * Dentro de um grupo (lista agrupada das tags): o escolhido vive
     * na linha principal do grupo; aqui dentro, só chips compactos
     * nome + × para remover ao toque (sem foto, sem pilha de linhas
     * repetindo o nome), a pílula de busca com a lupa dentro, à
     * direita, e os resultados como linhas, como no modo editor.
     * O painel do álbum não usa este modo e mantém as cápsulas dele.
     */
    inlineInGroup: Boolean = false,
) {
    // A busca guarda a própria seleção: é ela que diz qual ponta da
    // cápsula esconde texto (dissolve) e qual guarda o cursor (nunca).
    var queryValue by remember { mutableStateOf(TextFieldValue("")) }
    val query = queryValue.text
    var results by remember { mutableStateOf<List<BrowseItem>>(emptyList()) }
    // De qual busca os resultados são: resultado de nome anterior não
    // aparece (nem é tocável) enquanto o nome novo ainda busca.
    var resultsFor by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var answered by remember { mutableStateOf(false) }
    var searchFailed by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    // #168: o ultimo nome buscado com texto. Fica guardado para a linha
    // "Usar … sem pagina" sair desbotando com o nome ainda escrito, em vez de
    // esvaziar no mesmo quadro em que o campo e apagado.
    var freeName by remember { mutableStateOf("") }
    // #178: com pinnedCount = 0 (a pagina de informacoes) todos os artistas,
    // inclusive o primeiro, sao capsulas na mesma FlowRow; o modo antigo do
    // #170 (principal na linha normal) continua valendo para quem passa > 0.
    val pinned = pinnedCount.coerceIn(0, artists.size)
    val extraArtists = artists.drop(pinned)
    // A foto de quem esta na lista: a do resultado escolhido veio junto; a de
    // uma edicao antiga (so com o nome) e buscada uma vez, so para desenhar.
    // #170: o principal nao e buscado, porque a foto dele e a da propria pagina.
    LaunchedEffect(artists.map { it.name }, pinned, leadPhoto) {
        // Nas tags o escolhido não desenha foto aqui dentro: buscar
        // seria rede à toa.
        if (inlineInGroup) return@LaunchedEffect
        extraArtists.forEachIndexed { index, artist ->
            if (artist.photo != null || photos[artist.name] != null) return@forEachIndexed
            // #178: o primeiro ja chega com a foto da pagina (leadPhoto).
            if (index == 0 && leadPhoto != null) return@forEachIndexed
            val url = YtMusicRepository.searchArtists(artist.name).getOrNull().orEmpty()
                .firstOrNull { it.title.equals(artist.name, ignoreCase = true) }
                ?.thumbnailUrl
            if (url != null) photos = photos + (artist.name to url)
        }
    }
    LaunchedEffect(query) {
        val text = query.trim()
        // Resultados anteriores ficam até a nova resposta: limpar a
        // cada tecla colapsava e reexpandia a lista (bounce por tecla).
        answered = false
        if (text.isEmpty()) {
            searching = false
            results = emptyList()
            resultsFor = ""
            return@LaunchedEffect
        }
        freeName = text
        searching = true
        delay(ARTIST_SEARCH_DEBOUNCE_MS)
        val found = YtMusicRepository.searchArtists(text)
        searchFailed = found.isFailure
        results = found.getOrNull().orEmpty()
        resultsFor = text
        searching = false
        answered = true
    }
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    // As cápsulas que já estavam não crescem na abertura (o slot nomes<->editor
    // já faz o movimento); só a recém-adicionada nasce com escala.
    val initialArtistNames = remember { artists.map { it.name }.toSet() }
    val searchFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(autoFocus) {
        // Foco junto com a abertura do painel: teclado e painel sobem como um só.
        // Nas tags o campo nasce dentro da expansão da linha: o foco
        // espera a mola assentar (500ms) antes de subir o teclado —
        // aos 260ms de antes o teclado e a rolagem brigavam com a
        // altura ainda animando e as linhas de baixo duplicavam.
        // Fechar antes disso cancela o pedido (o efeito relança com
        // autoFocus=false) e solta o foco: teclado desce junto com
        // o recolhimento, sem estado preso em toques repetidos.
        if (enabled && autoFocus) {
            if (inlineInGroup && !reduceMotion) delay(500)
            runCatching { searchFocus.requestFocus() }
        } else if (inlineInGroup && !autoFocus) {
            focusManager.clearFocus()
        }
    }
    val bringIntoView = remember { BringIntoViewRequester() }
    val bringScope = rememberCoroutineScope()
    val ease = remember { CubicBezierEasing(0.42f, 0f, 0.58f, 1f) }
    val enterMs = if (reduceMotion) 0 else ARTIST_FADE_IN_MS
    val exitMs = if (reduceMotion) 0 else ARTIST_FADE_OUT_MS
    Column(modifier.fillMaxWidth()) {
        if (!inlineInGroup && extraArtists.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    // #170: com o principal na linha acima, as capsulas ganham os
                    // mesmos 6dp que o campo tem embaixo delas.
                    .padding(top = if (pinned > 0) 6.dp else 0.dp),
                // Sem animateContentSize aninhado: o SizeTransform
                // do slot nomes<->editor já anima esta altura; duas
                // molas na mesma altura davam atraso e balanço.
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                // 8dp: o alvo de 44dp do x passa 7dp de cada lado da
                // cápsula de 30dp e não alcança a fileira vizinha.
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                extraArtists.forEachIndexed { index, artist ->
                    // Nome repetido existe (dois artistas homonimos): a chave
                    // leva o indice junto, senao a segunda capsula derruba a
                    // composicao com chave duplicada.
                    key(index + pinned, artist.browseId ?: artist.name) {
                        AnimatedVisibility(
                            visibleState = remember {
                                MutableTransitionState(false).apply { targetState = true }
                            },
                            enter = if (artist.name in initialArtistNames) {
                                fadeIn(tween(enterMs, easing = ease))
                            } else {
                                fadeIn(tween(enterMs, easing = ease)) +
                                    scaleIn(
                                        initialScale = 0.9f,
                                        animationSpec = spring(
                                            dampingRatio = 0.92f,
                                            stiffness = 300f,
                                        ),
                                    )
                            },
                        ) {
                            ArtistPill(
                                artist = artist,
                                // #178: no primeiro artista a foto da pagina vem pronta.
                                photo = artist.photo
                                    ?: if (index == 0 && leadPhoto != null) {
                                        leadPhoto
                                    } else {
                                        photos[artist.name]
                                    },
                                colors = colors,
                                // #178: o x tira o artista da lista inteira, no
                                // indice dele; com o minimo atingido ele some.
                                onRemove = if (enabled && artists.size > minArtists) {
                                    {
                                        onChange(
                                            artists.filterIndexed { i, _ -> i != index + pinned },
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
        if (inlineInGroup && artists.isNotEmpty()) {
            // Remover ao toque, descobrível: chips compactos nome + ×
            // dentro da expansão, sem foto e sem pilha de linhas —
            // o nome continua morando na linha principal do grupo.
            // O toque longo de antes ninguém achava.
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                artists.forEachIndexed { index, artist ->
                    key(index, artist.browseId ?: artist.name) {
                        ArtistRemoveChip(
                            artist = artist,
                            colors = colors,
                            onRemove = if (enabled && artists.size > minArtists) {
                                {
                                    onChange(
                                        artists.filterIndexed { i, _ -> i != index },
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
        // O campo: a cor da capsula o segura na linha da pagina, e o fio de foco
        // do #163 (1dp do acento a 30%, 160ms) so acende quando ele tem o foco.
        var fieldFocused by remember { mutableStateOf(false) }
        val searchOverflow = rememberCapsuleTextOverflow()
        val focusLine by animateFloatAsState(
            targetValue = if (fieldFocused) 1f else 0f,
            animationSpec = tween(if (reduceMotion) 0 else ARTIST_FIELD_LINE_MS),
            label = "artistFieldFocus",
        )
        BasicTextField(
            value = queryValue,
            onValueChange = { queryValue = it },
            onTextLayout = { searchOverflow.textWidthPx = it.size.width },
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colors.ink,
                lineHeight = 20.sp,
            ),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { focusManager.clearFocus() },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = when {
                        // Nas tags a pílula é o primeiro item da
                        // expansão: respiro fixo sob a divisória.
                        inlineInGroup -> 6.dp
                        artists.isNotEmpty() -> 6.dp
                        else -> 0.dp
                    },
                )
                // Nos editores a busca é a mesma
                // cápsula dos outros campos: mesma altura mínima, e fonte
                // grande faz crescer em vez de cortar.
                .heightIn(
                    min = if (groupedResults) EDITOR_CAPSULE_HEIGHT else 0.dp,
                )
                .then(
                    // Nas tags a busca é uma pílula própria dentro do
                    // grupo, com a lupa dentro dela à direita — a
                    // mesma superfície e o mesmo fio de foco dos
                    // outros modos.
                    Modifier
                        .artistSurface(ARTIST_FIELD_SHAPE, colors)
                        .border(
                            width = 1.dp,
                            color = colors.accent.copy(
                                alpha = ARTIST_FIELD_LINE_ALPHA * focusLine,
                            ),
                            shape = ARTIST_FIELD_SHAPE,
                        ),
                )
                .then(
                    if (bringIntoViewOnFocus) {
                        Modifier.bringIntoViewRequester(bringIntoView)
                    } else {
                        Modifier
                    },
                )
                .focusRequester(searchFocus)
                .onFocusChanged { state ->
                    fieldFocused = state.isFocused
                    if (bringIntoViewOnFocus && state.isFocused) {
                        // Uma rolagem só, depois que o teclado assenta:
                        // duas chamadas durante a subida do IME mudavam
                        // o deslocamento no meio da animação e as linhas
                        // de baixo apareciam duplicadas.
                        bringScope.launch {
                            if (!reduceMotion) delay(320)
                            if (fieldFocused) bringIntoView.bringIntoView()
                        }
                    }
                }
                .padding(
                    // Nos editores o texto começa um respiro mais à
                    // frente e a lupa mora no fim do campo; o respiro
                    // vertical some porque a fileira de decoração centra
                    // na altura da cápsula.
                    start = when {
                        groupedResults -> 20.dp
                        else -> searchFieldPadH
                    },
                    end = if (inlineInGroup) 16.dp else searchFieldPadH,
                    top = if (groupedResults) 0.dp else searchFieldPadV,
                    bottom = if (groupedResults) 0.dp else searchFieldPadV,
                ),
            decorationBox = { inner ->
                // Nome maior que a cápsula dissolve na ponta que esconde
                // texto, em vez de cortar reto na curva. A ponta do
                // cursor nunca dissolve.
                Row(
                    Modifier.heightIn(
                        min = if (groupedResults) {
                            EDITOR_CAPSULE_HEIGHT
                        } else {
                            0.dp
                        },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .capsuleTextInnerWidth(searchOverflow)
                            .capsuleTextEdgeFade(
                                startFade = searchOverflow.overflows &&
                                    queryValue.selection.start > 0,
                                endFade = searchOverflow.overflows &&
                                    queryValue.selection.end < queryValue.text.length,
                                overflowPx = searchOverflow.textWidthPx -
                                    searchOverflow.innerWidthPx,
                            ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.metadata_artist_search),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 20.sp,
                                ),
                                color = colors.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                    if (groupedResults) {
                        Spacer(Modifier.width(8.dp))
                        // 20dp na cápsula de 44: a 16 a lupa lia
                        // pequena demais para o espaço da pílula e
                        // para o texto ao lado. Vale painel do
                        // editor e tags, mesmo campo.
                        Icon(
                            BitChordIcons.Search,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
        )
        val options = results.filter { row ->
            artists.none { chosen ->
                (chosen.browseId != null && chosen.browseId == row.browseId) ||
                    chosen.name.equals(row.title, ignoreCase = true)
            }
        }
        AnimatedVisibility(
            visible = searching || (answered && options.isEmpty()),
            enter = fadeIn(tween(enterMs, easing = ease)) + expandVertically(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
                expandFrom = Alignment.Top,
                clip = true,
            ),
            exit = fadeOut(tween(exitMs, easing = ease)) + shrinkVertically(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
                shrinkTowards = Alignment.Top,
                clip = true,
            ),
        ) {
            if (searching) {
                ArtistNote(
                    stringResource(R.string.metadata_artist_searching),
                    colors.secondary,
                    startPad = if (groupedResults) {
                        if (inlineInGroup) 32.dp else 36.dp
                    } else {
                        ARTIST_ROW_PAD_H
                    },
                    topPad = if (groupedResults) 6.dp else 4.dp,
                )
            } else if (answered && options.isEmpty()) {
                ArtistNote(
                    stringResource(
                        if (searchFailed) R.string.no_internet_connection
                        else R.string.metadata_artist_none,
                    ),
                    colors.secondary,
                    startPad = if (groupedResults) {
                        if (inlineInGroup) 32.dp else 36.dp
                    } else {
                        ARTIST_ROW_PAD_H
                    },
                    topPad = if (groupedResults) 6.dp else 4.dp,
                )
            }
        }
        val shownOptions = if (answered && resultsFor == query.trim()) {
            options.take(maxResults)
        } else {
            emptyList()
        }
        AnimatedVisibility(
            visible = shownOptions.isNotEmpty(),
            enter = fadeIn(tween(enterMs, easing = ease)) + expandVertically(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
                expandFrom = Alignment.Top,
                clip = true,
            ),
            exit = fadeOut(tween(exitMs, easing = ease)) + shrinkVertically(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
                shrinkTowards = Alignment.Top,
                clip = true,
            ),
        ) {
            // Linhas direto na superfície: nada de caixa dentro da caixa.
            Column(Modifier.padding(top = if (groupedResults) 6.dp else 2.dp)) {
                shownOptions.forEachIndexed { index, item ->
                    if (groupedResults && index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(
                                start = if (inlineInGroup) 32.dp else 36.dp,
                            ),
                            thickness = 0.5.dp,
                            color = colors.ink.copy(alpha = 0.14f),
                        )
                    }
                    ArtistPickRow(
                        item = item,
                        colors = colors,
                        enabled = enabled,
                        padH = if (inlineInGroup) 0.dp else if (groupedResults) 4.dp else ARTIST_ROW_PAD_H,
                        faceBackground = if (groupedResults) {
                            colors.ink.copy(alpha = 0.14f)
                        } else {
                            null
                        },
                    ) {
                        onChange(artists + EditArtist(item.title, item.browseId, item.thumbnailUrl))
                        queryValue = TextFieldValue("")
                        results = emptyList()
                        answered = false
                    }
                }
            }
        }
        // "Usar … sem pagina" e o aviso entram na mesma lista, no mesmo fade.
        // Nome ja escolhido nao entra de novo pela linha livre: duplicar o
        // credito nao e uma escolha, e era o caminho do nome repetido.
        val freeNameTaken = artists.any { it.name.equals(freeName, ignoreCase = true) }
        AnimatedVisibility(
            visible = query.isNotBlank() && !freeNameTaken,
            enter = fadeIn(tween(enterMs, easing = ease)) + expandVertically(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
                expandFrom = Alignment.Top,
                clip = true,
            ),
            exit = fadeOut(tween(exitMs, easing = ease)) + shrinkVertically(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.92f, stiffness = 300f)
                },
                shrinkTowards = Alignment.Top,
                clip = true,
            ),
        ) {
            // Linhas direto na superfície: nada de caixa dentro da caixa.
            // Com resultados acima, a linha livre continua a mesma lista:
            // divisória recuada e sem vão extra.
            Column(
                Modifier.padding(
                    top = when {
                        groupedResults && shownOptions.isNotEmpty() -> 0.dp
                        groupedResults -> 6.dp
                        else -> 2.dp
                    },
                ),
            ) {
                if (groupedResults && shownOptions.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(
                                start = if (inlineInGroup) 32.dp else 36.dp,
                            ),
                        thickness = 0.5.dp,
                        color = colors.ink.copy(alpha = 0.14f),
                    )
                }
                ArtistFreeRow(
                    name = freeName,
                    colors = colors,
                    enabled = enabled,
                    padH = if (inlineInGroup) 0.dp else if (groupedResults) 4.dp else ARTIST_ROW_PAD_H,
                ) {
                    if (artists.none { it.name.equals(query.trim(), ignoreCase = true) }) {
                        onChange(artists + EditArtist(query.trim()))
                    }
                    queryValue = TextFieldValue("")
                    results = emptyList()
                    answered = false
                }
                ArtistNote(
                    text = stringResource(R.string.metadata_artist_plain_hint),
                    color = colors.secondary,
                    startPad = if (groupedResults) {
                        if (inlineInGroup) 32.dp else 36.dp
                    } else {
                        ARTIST_ROW_PAD_H
                    },
                    topPad = if (groupedResults) 2.dp else 0.dp,
                    bottomPad = if (groupedResults) 0.dp else 2.dp,
                )
            }
        }
    }
}

/**
 * A capsula de um artista ja escolhido: foto, nome e o x que o tira (#163).
 *
 * Fina como um chip do iOS: 30dp de altura (era 34: x de 28dp mais os
 * respiros), foto de 22dp concêntrica (4dp de cada lado) e x de 11dp.
 * O alvo do x continua 44x44dp — uma caixa invisível por cima da ponta
 * direita, fora do clip da cápsula, que passa 7dp acima e abaixo sem
 * alcançar a fileira vizinha (o espaçamento vertical é 8dp).
 */
@Composable
private fun ArtistPill(
    artist: EditArtist,
    photo: String?,
    colors: ArtistFieldColors,
    onRemove: (() -> Unit)?,
) {
    // Altura fixa nos 30dp da cápsula: sem ela o Box mediria os 44dp do
    // alvo do x, a fileira inflava e o x descia do centro.
    Box(
        Modifier
            .widthIn(max = 220.dp)
            .height(30.dp),
    ) {
        Row(
            modifier = Modifier
                .artistSurface(CircleShape, colors)
                .height(30.dp)
                .padding(start = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ArtistFace(
                name = artist.name,
                photo = photo,
                side = 22.dp,
                colors = colors,
            )
            Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 18.sp,
                ),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
            if (onRemove != null) {
                // Só reserva o lugar do x; o desenho e o toque moram na
                // caixa de 44dp por cima, fora do clip da cápsula.
                Box(Modifier.size(18.dp))
            }
        }
        if (onRemove != null) {
            // Em RTL a ponta do x é a esquerda: CenterEnd é físico.
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Box(
                Modifier
                    .align(if (rtl) Alignment.CenterStart else Alignment.CenterEnd)
                    .requiredSize(44.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onRemove,
                    ),
            ) {
                Icon(
                    SfIcons.Close,
                    contentDescription = stringResource(
                        R.string.metadata_artist_remove,
                        artist.name,
                    ),
                    tint = colors.secondary,
                    // Centro do x a 15dp da ponta direita da cápsula:
                    // 6dp de respiro + metade da reserva de 18dp.
                    modifier = Modifier
                        .align(if (rtl) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(
                            start = if (rtl) 9.5.dp else 0.dp,
                            end = if (rtl) 0.dp else 9.5.dp,
                        )
                        .size(11.dp),
                )
            }
        }
    }
}

/**
 * O chip de remoção das tags: só nome e ×, sem foto — a versão
 * compacta da cápsula, para a expansão do grupo não virar pilha.
 * Mesma altura (30dp), mesmo alvo de 44dp no × e mesmo rótulo
 * "Remover <nome>" no TalkBack.
 */
@Composable
private fun ArtistRemoveChip(
    artist: EditArtist,
    colors: ArtistFieldColors,
    onRemove: (() -> Unit)?,
) {
    Box(
        Modifier
            .widthIn(max = 220.dp)
            .height(30.dp),
    ) {
        Row(
            modifier = Modifier
                .artistSurface(CircleShape, colors)
                .height(30.dp)
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 18.sp,
                ),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
            if (onRemove != null) {
                Box(Modifier.size(18.dp))
            }
        }
        if (onRemove != null) {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Box(
                Modifier
                    .align(if (rtl) Alignment.CenterStart else Alignment.CenterEnd)
                    .requiredSize(44.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onRemove,
                    ),
            ) {
                Icon(
                    SfIcons.Close,
                    contentDescription = stringResource(
                        R.string.metadata_artist_remove,
                        artist.name,
                    ),
                    tint = colors.secondary,
                    modifier = Modifier
                        .align(if (rtl) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(
                            start = if (rtl) 9.5.dp else 0.dp,
                            end = if (rtl) 0.dp else 9.5.dp,
                        )
                        .size(11.dp),
                )
            }
        }
    }
}

/** Uma linha da busca: 24dp de foto, o nome em 16sp numa linha, 44dp de toque. */
@Composable
private fun ArtistPickRow(
    item: BrowseItem,
    colors: ArtistFieldColors,
    enabled: Boolean = true,
    padH: Dp = ARTIST_ROW_PAD_H,
    faceBackground: Color? = null,
    onPick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ARTIST_ROW_HEIGHT)
            .clip(ARTIST_ROW_SHAPE)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onPick,
            )
            .padding(horizontal = padH),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ARTIST_FACE_GAP),
    ) {
        ArtistFace(
            name = item.title,
            photo = item.thumbnailUrl,
            side = ARTIST_FACE_SIDE,
            colors = colors,
            background = faceBackground,
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * "Usar … sem pagina" como uma linha leve da mesma lista: o + discreto no lugar
 * da foto e o nome na coluna dos resultados. Um toque usa o nome assim mesmo.
 */
@Composable
private fun ArtistFreeRow(
    name: String,
    colors: ArtistFieldColors,
    enabled: Boolean = true,
    padH: Dp = ARTIST_ROW_PAD_H,
    onPick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ARTIST_ROW_HEIGHT)
            .clip(ARTIST_ROW_SHAPE)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onPick,
            )
            .padding(horizontal = padH),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ARTIST_FACE_GAP),
    ) {
        Box(Modifier.size(ARTIST_FACE_SIDE), contentAlignment = Alignment.Center) {
            Icon(
                SfIcons.Add,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = stringResource(R.string.metadata_artist_free, name),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A foto do artista, ou a inicial do nome quando nao ha foto nenhuma. */
@Composable
private fun ArtistFace(
    name: String,
    photo: String?,
    side: Dp,
    colors: ArtistFieldColors,
    background: Color? = null,
) {
    Box(
        Modifier
            .size(side)
            .clip(CircleShape)
            .background(background ?: colors.chip),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                model = AppleArtistPhotos.portraitUrl(photo),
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
private fun ArtistNote(
    text: String,
    color: Color,
    startPad: Dp = ARTIST_ROW_PAD_H,
    topPad: Dp = 4.dp,
    bottomPad: Dp = 0.dp,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = ARTIST_NOTE_SIZE.sp,
            lineHeight = ARTIST_NOTE_LINE.sp,
        ),
        color = color,
        modifier = Modifier.padding(start = startPad, top = topPad, bottom = bottomPad),
    )
}
