package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.SongCredit
import com.music.bitchord.data.SongInfo
import com.music.bitchord.data.SongInfoRepository
import com.music.bitchord.data.MusicBrainzCredits
import com.music.bitchord.download.OfflineAlbums
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.sheetTopEdge
import com.music.bitchord.ui.components.rememberPageBarColors
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.ArtworkPalette
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.util.Locale
import androidx.compose.ui.draw.clipToBounds

/**
 * "Sobre a música": a folha aberta pelo ⋮ de uma faixa da tracklist do álbum
 * (e, quando o item existir noutra lista, sobre a tela de onde veio).
 *
 * #114: a folha inteira, do topo da tela (logo abaixo da barra de status) até
 * o pé, como a referência do Spotify. Sobe até o topo de uma vez (sem parada
 * parcial: `skipPartiallyExpanded = true` e a altura é a tela menos a barra de
 * status), puxar para baixo acompanha o dedo e ou volta ao topo ou fecha -
 * nunca descansa na metade. O fundo é o da página do álbum (`palette.background`),
 * a única diferença em relação à referência, que é preta.
 *
 * O desenho é o da referência: puxador no topo, cabeçalho CENTRADO com o nome
 * da faixa em negrito (16sp) e o artista embaixo em tamanho menor e apagado
 * (13sp), fio fino, e direto as seções de crédito - Artista, Composição e
 * letra, Produção e engenharia, Intérpretes, Outros, Fontes - na ordem da
 * referência: cabeçalho de seção 20sp em negrito, nome da pessoa 17sp Medium,
 * papel 13sp apagado embaixo, papéis unidos por " • ". O bloco "Informações"
 * (lançamento, duração, faixa) e o cartão tonal saíram: não há cartão nenhum
 * na folha. A fonte fica só na seção "Fontes", como na referência; a linha de
 * "Metadados fornecidos por..." saiu junto.
 *
 * O lápis do canto (quando a faixa pode ser editada) continua, no mesmo alvo
 * de 44dp: fecha a folha e abre o editor da faixa.
 *
 * Os rótulos estão em pt-BR, como as outras telas. Os que ainda não existem
 * em strings.xml, para quando ele quiser traduzir (chave → pt / en):
 *   track_info_group_artist     → Artista / Artist
 *   track_info_group_written    → Composição e letra / Written by
 *   track_info_group_produced   → Produção e engenharia / Produced by
 *   track_info_group_performers → Intérpretes / Performers
 *   track_info_group_other      → Outros / Other
 *   track_info_group_sources    → Fontes / Sources
 *   track_info_main_artist      → Artista principal / Main artist
 *   track_info_follow           → Seguir / Follow (sem uso hoje: falta o estado de inscrição)
 */

// A CASCA DA FOLHA --------------------------------------------------------------
//
// A mesma das folhas que ele já aprovou (#72/#90/#99): barrinha própria, fio
// de 1dp, canto de 28dp, inset de baixo depois do fio. A altura agora é a tela
// toda, respeitando a barra de status no topo (ver `sheetHeight`).

private val SHEET_DRAG_BAND = 24.dp
private val SHEET_DRAG_BAR_WIDTH = 36.dp
private val SHEET_DRAG_BAR_HEIGHT = 4.dp
private const val SHEET_DRAG_BAR_ALPHA = 0.30f

private val SHEET_EDGE_WIDTH = 1.dp
private const val SHEET_EDGE_ALPHA_DARK = 0.14f
private const val SHEET_EDGE_ALPHA_LIGHT = 0.10f

/** O canto da folha (BottomSheetDefaults.ExpandedShape): 28dp em cima. */
private val SHEET_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

// O FECHAR POR ARRASTO ---------------------------------------------------------
//
// A folha não fecha mais por qualquer inércia: com o conteúdo no topo, o dedo
// precisa andar uma zona morta antes de a folha começar a descer, e só um puxão
// firme (arrasto longo ou velocidade alta) derruba a folha. O puxador e o
// cabeçalho continuam arrastando a folha pelo gesto normal do M3.

/** Quanto o dedo anda no topo antes de a folha começar a descer. */
private val SHEET_PULL_DEAD_ZONE = 80.dp

/** Fração do arrasto que a folha acompanha dentro da zona morta (resistência). */
private const val SHEET_PULL_DEAD_FEEDBACK = 0.15f

/** Velocidade (dp/s) de um puxão decidido; abaixo dela a inércia não fecha. */
private val SHEET_DISMISS_FLING = 900.dp

// O CABEÇALHO -------------------------------------------------------------------
//
// Medido na referência: barra a 12dp do topo; título 16sp Bold (linha 20sp); o
// artista 13sp apagado 5dp abaixo; 12dp até o fio.

private const val HEADER_TITLE_SIZE = 16f
private const val HEADER_TITLE_LINE = 20f
private const val HEADER_ARTIST_SIZE = 13f
private const val HEADER_ARTIST_LINE = 17f
private val HEADER_TITLE_TO_ARTIST = 5.dp
private val HEADER_TOP = 5.dp
private val HEADER_BOTTOM = 12.dp
private val HEADER_TEXT_INSET = 56.dp
private val HEADER_SIDE_PADDING = 16.dp

/** O lápis do canto: o alvo, o círculo e o glifo dos botões da barra das telas de arte. */
private val EDIT_TARGET = 48.dp
private val EDIT_CIRCLE = 40.dp
private val EDIT_GLYPH = 24.dp

// AS FOLGAS DO CONTEÚDO ---------------------------------------------------------
//
// A margem lateral é 16dp, a da referência. Os espaços também saem dela: 15dp
// do fio até o primeiro cabeçalho, 24dp do cabeçalho até a primeira pessoa,
// 7dp do nome para o papel, 16dp entre duas pessoas e 23dp entre seções.

private val CONTENT_GUTTER = 16.dp

/** Do fio até o primeiro cabeçalho de seção. */
private val FIRST_SECTION_TOP = 15.dp

/** Cabeçalho da seção → a primeira pessoa. */
private val HEADER_TO_GROUP = 24.dp

/** O último papel de uma seção → o cabeçalho da seguinte. */
private val BETWEEN_SECTIONS = 23.dp

/** O respiro entre duas pessoas dentro de uma seção de créditos. */
private val CREDIT_ENTRY_GAP = 16.dp

/** Nome → papel, um embaixo do outro. */
private val CREDIT_NAME_TO_ROLE = 7.dp

/** O pé da folha. */
private val BOTTOM_SPACE = 28.dp

// OS TAMANHOS DA REFERÊNCIA ----------------------------------------------------

/** Cabeçalho de seção: 20sp em negrito, como a referência. */
private const val SECTION_HEADER_SIZE = 20f
private const val SECTION_HEADER_LINE = 25f

/** Nome e papel de uma pessoa creditada: o nome 17sp, o papel 13sp embaixo. */
private const val CREDIT_NAME_SIZE = 17f
private const val CREDIT_NAME_LINE = 22f
private const val CREDIT_ROLE_SIZE = 13f
private const val CREDIT_ROLE_LINE = 17f

/** Os papéis de uma mesma pessoa vêm unidos pelo ponto da referência. */
private const val ROLE_SEPARATOR = " • "

/** #158: marca do phonographic copyright e o quanto o símbolo cresce (1,4 × 17sp = 23,8sp). */
private const val PHONOGRAPHIC_PREFIX = "℗ "
private const val PHONOGRAPHIC_SCALE = 1.4f
/** #165: quanto o ℗ desce (sp) para o círculo ficar centrado na altura das maiúsculas. */
private const val PHONOGRAPHIC_DROP = 4.5f
/**
 * #165: o BaselineShift não é em sp, é um multiplicador da ascent da fonte (o
 * span faz baselineShift += ascent × multiplicador). Com a ascent do Roboto em
 * 0,9277 em, este valor desce o ℗ exatamente PHONOGRAPHIC_DROP.
 */
private const val PHONOGRAPHIC_SHIFT =
    -PHONOGRAPHIC_DROP / (0.9277f * CREDIT_NAME_SIZE * PHONOGRAPHIC_SCALE)

// AS ANIMAÇÕES ------------------------------------------------------------------

/** A curva do app: easing padrão e ease-in-out do iOS. */
private val APP_CURVE = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private const val FADE_MS = 200
private const val CONTENT_MS = 220

/** A saída da lista antiga na troca de fonte, antes da entrada da nova. */
private const val SWAP_OUT_MS = 120

// OS RÓTULOS --------------------------------------------------------------------

private const val LABEL_SECTION_ARTIST = "Artista"
private const val LABEL_SECTION_WRITTEN = "Composição e letra"
private const val LABEL_SECTION_PRODUCTION = "Produção e engenharia"
private const val LABEL_SECTION_PERFORMERS = "Intérpretes"
private const val LABEL_SECTION_OTHER = "Outros"
private const val LABEL_SECTION_SOURCES = "Fontes"
private const val LABEL_MAIN_ARTIST = "Artista principal"
private const val LABEL_COMPOSED = "Autores"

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
    "gravadora", "label", "selo", "distribuid", "publish", "editora", "copyright",
    "direitos", "fonograf", "record company", "source", "fonte", "metadado",
    "fornecedor", "fornecid", "provedor", "provided by", "℗", "©",
)
private val PRODUCTION_ROLES = listOf(
    "produc", "produç", "produz", "produtor", "produtora", "producer", "mix", "remix", "master",
    "engenheir", "engineer", "engenharia", "gravaç", "gravac", "record", "recording",
    "ediç", "edicao", "edit",
)
private val COMPOSITION_ROLES = listOf(
    "compos", "composer", "songwriter", "song writer", "written", "writer", "letra",
    "letrista", "lyric", "autor", "author", "escrit", "arranj", "arrang",
)
private val ARTIST_ROLES = listOf("artista", "artist", "participa", "featured", "featuring")
private val PERFORMER_ROLES = listOf(
    "perform", "interpret", "intérprete", "interprete", "voz", "voice", "vocal", "vocais",
    "sing", "singer", "cantor", "cantora", "backing", "coro", "choir", "instrument",
)

/** Os instrumentos também são interpretação: é o que a pessoa tocou. */
private val INSTRUMENT_ROLES = listOf(
    "guitar", "violão", "violao", "bass", "baixo", "drum", "bateria", "piano", "keyboard",
    "teclado", "synth", "sintetizador", "program", "string", "corda", "percuss", "sax",
    "trompete", "trumpet", "flauta", "flute", "cello", "violino", "violin", "viola",
    "harpa", "harp", "harmônica", "harmonica", "mellotron", "órgão", "trombone", "tuba",
    "clarinete", "clarinet", "oboé", "oboe", "fagote", "bassoon", "banjo", "sitar",
    "ukulele", "cavaquinho", "bandolim", "mandolin", "acordeão", "accordion", "gaita",
    "marimba", "xilofone", "vibrafone", "glockenspiel", "celesta", "cravo", "harpsichord",
    "theremin", "tímpano", "timpani", "conga", "shaker", "pandeiro", "tamborim", "pratos",
)

/**
 * O papel escrito pela fonte → o nome que a tela usa, com as palavras da
 * referência ("Autores", "Letrista", "Engenharia de gravação", "Engenharia de
 * mixagem", "Engenharia de masterização"). A chave é o pedaço em minúsculas que
 * basta para reconhecer o papel, e a ordem importa: o mais específico primeiro
 * ("artista principal" antes de "artista", "produção vocal" antes de "produção"
 * e de "vocal", "remix" antes de "mix", "engenheiro de mixagem" antes de "mix").
 * O que não estiver aqui fica como veio, com a primeira letra maiúscula.
 */
private val ROLE_LABELS = listOf(
    "programação de bateria eletrônica" to "Programação de bateria eletrônica",
    "programacao de bateria eletronica" to "Programação de bateria eletrônica",
    "arranjo de cordas" to "Arranjo de cordas",
    "arranjo vocal" to "Arranjo vocal",
    "artista principal" to "Artista principal",
    "main artist" to "Artista principal",
    "primary artist" to "Artista principal",
    "artista convidado" to "Participação especial",
    "participação especial" to "Participação especial",
    "participacao especial" to "Participação especial",
    "featured artist" to "Participação especial",
    "featuring" to "Participação especial",
    "produtor executivo" to "Produção executiva",
    "produtora executiva" to "Produção executiva",
    "produção executiva" to "Produção executiva",
    "producao executiva" to "Produção executiva",
    "executive producer" to "Produção executiva",
    "produtor vocal" to "Produção vocal",
    "produtora vocal" to "Produção vocal",
    "produção vocal" to "Produção vocal",
    "producao vocal" to "Produção vocal",
    "vocal producer" to "Produção vocal",
    "assistente de engenharia" to "Assistente de engenharia",
    "assistente de mixagem" to "Assistente de engenharia",
    "assistente de gravação" to "Assistente de engenharia",
    "assistente de gravacao" to "Assistente de engenharia",
    "assistente de masterização" to "Assistente de engenharia",
    "assistente de masterizacao" to "Assistente de engenharia",
    "engenheiro assistente" to "Assistente de engenharia",
    "assistant mixing engineer" to "Assistente de engenharia",
    "assistant mastering engineer" to "Assistente de engenharia",
    "assistant recording engineer" to "Assistente de engenharia",
    "assistant engineer" to "Assistente de engenharia",
    "co-produção" to "Produção conjunta",
    "co-producao" to "Produção conjunta",
    "coprodução" to "Produção conjunta",
    "coproducao" to "Produção conjunta",
    "produção conjunta" to "Produção conjunta",
    "producao conjunta" to "Produção conjunta",
    "co-producer" to "Produção conjunta",
    "co producer" to "Produção conjunta",
    "coprodutor" to "Produção conjunta",
    "coprodutora" to "Produção conjunta",
    "engenheiro de masterização" to "Engenharia de masterização",
    "engenheiro de masterizacao" to "Engenharia de masterização",
    "mastering engineer" to "Engenharia de masterização",
    "engenharia de masterização" to "Engenharia de masterização",
    "engenharia de masterizacao" to "Engenharia de masterização",
    "masterizaç" to "Engenharia de masterização",
    "masterizac" to "Engenharia de masterização",
    "master" to "Engenharia de masterização",
    "engenheiro de mixagem" to "Engenharia de mixagem",
    "mixing engineer" to "Engenharia de mixagem",
    "mix engineer" to "Engenharia de mixagem",
    "engenharia de mixagem" to "Engenharia de mixagem",
    "remix" to "Remix",
    "mix" to "Engenharia de mixagem",
    "engenheiro de gravação" to "Engenharia de gravação",
    "engenheiro de gravacao" to "Engenharia de gravação",
    "recording engineer" to "Engenharia de gravação",
    "engenharia de gravação" to "Engenharia de gravação",
    "engenharia de gravacao" to "Engenharia de gravação",
    "gravaç" to "Engenharia de gravação",
    "gravac" to "Engenharia de gravação",
    "recording" to "Engenharia de gravação",
    "edição" to "Edição",
    "edicao" to "Edição",
    "edit" to "Edição",
    "engenharia" to "Engenharia",
    "engenheir" to "Engenharia",
    "engineer" to "Engenharia",
    "produzido" to "Produção",
    "produzida" to "Produção",
    "produzir" to "Produção",
    "produz" to "Produção",
    "produc" to "Produção",
    "produç" to "Produção",
    "produtor" to "Produção",
    "produtora" to "Produção",
    "compositor" to "Composição",
    "compositora" to "Composição",
    "composição" to "Composição",
    "composicao" to "Composição",
    "composition" to "Composição",
    "composer" to "Composição",
    "compos" to "Composição",
    "songwriter" to "Autores",
    "song writer" to "Autores",
    "written" to "Autores",
    "writer" to "Autores",
    "autor" to "Autores",
    "author" to "Autores",
    "escrit" to "Autores",
    "letrista" to "Letrista",
    "letra" to "Letrista",
    "lyric" to "Letrista",
    "arranj" to "Arranjos",
    "arrang" to "Arranjos",
    "vocais de apoio" to "Vocal de fundo",
    "vocais de fundo" to "Vocal de fundo",
    "vocal de fundo" to "Vocal de fundo",
    "backing vocal" to "Vocal de fundo",
    "backing vocals" to "Vocal de fundo",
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
    "guitarras" to "Guitarras",
    "guitarra" to "Guitarras",
    "guitar" to "Guitarras",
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

/**
 * #152: a ordem dos papéis dentro de cada seção, do trabalho mais principal
 * ao de apoio. O que não estiver na lista vai para o fim, na ordem da fonte.
 */
private val CREDIT_ROLE_ORDER: Map<String, List<String>> = mapOf(
    LABEL_SECTION_ARTIST to listOf(
        "Artista principal",
        "Artista",
        "Participação especial",
    ),
    LABEL_SECTION_WRITTEN to listOf(
        "Composição",
        "Letrista",
        "Autores",
        "Arranjo de cordas",
        "Arranjo vocal",
        "Arranjos",
    ),
    LABEL_SECTION_PRODUCTION to listOf(
        "Produção",
        "Produção conjunta",
        "Produção executiva",
        "Produção vocal",
        "Engenharia de gravação",
        "Engenharia de mixagem",
        "Engenharia de masterização",
        "Edição",
        "Engenharia",
        "Assistente de engenharia",
        "Remix",
    ),
    LABEL_SECTION_PERFORMERS to listOf(
        "Vocais",
        "Voz",
        "Interpretação",
        "Vocal de fundo",
        "Guitarras",
        "Violão",
        "Baixo",
        "Piano",
        "Teclados",
        "Sintetizador",
        "Mellotron",
        "Bateria",
        "Percussão",
        "Cordas",
        "Viola",
        "Violino",
        "Programação de bateria eletrônica",
        "Programação",
    ),
)

// A FOLHA -----------------------------------------------------------------------

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackInfoSheet(
    song: Song,
    album: DetailPage?,
    palette: ArtworkPalette,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onOpenArtist: (id: String?, name: String) -> Unit,
    /** Gravar as tags dentro do arquivo, discreto no fim. Só faixa local. */
    onWriteFileTags: (() -> Unit)? = null,
) {
    // Só dois estados (Hidden e Expanded): a folha nunca para na metade.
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

    val mbVersion by MusicBrainzCredits.updates.collectAsStateWithLifecycle()
    val mbCredits = remember(song.videoId, mbVersion) {
        MusicBrainzCredits.cached(song.videoId)
    }
    var info by remember(song.videoId) {
        mutableStateOf<SongInfo?>(SongInfoRepository.cached(song.videoId))
    }
    // #122: com os créditos do MusicBrainz já no cache, a folha abre completa
    // sem esperar o YouTube. Sem eles, busca a ficha do YouTube como antes e,
    // se o MusicBrainz chegar depois, troca sem fechar a folha.
    // #163 (item 3): o corpo nunca espera o carregamento — a seção Artista já
    // está na mão pelo song.artists e aparece no primeiro quadro.
    // Sem rede, a folha vive do guardado: snapshot do download e caches.
    // Buscar mesmo assim só devolvia falha — e a folha dizia "não há mais
    // dados" como se tivesse perguntado e a resposta fosse vazia.
    val offline = remember(song.videoId) { AudioCache.isOffline() }
    var artistOfflineNotice by remember(song.videoId) { mutableStateOf(false) }
    LaunchedEffect(song.videoId) {
        if (!offline && info == null && mbCredits.isNullOrEmpty()) {
            info = SongInfoRepository.cachedOrLoad(song)
        }
    }
    // Se a faixa não veio da fila do álbum nem do player, entra agora, na
    // frente da fila.
    LaunchedEffect(song.videoId) {
        // Faixa baixada: o snapshot guardado no download é atribuído com as
        // faixas da coleção, não só com as do registro (que podem estar
        // vazias), antes de qualquer busca nova.
        OfflineAlbums.restoreForTrack(song.videoId)
        if (!offline) MusicBrainzCredits.prefetchFirst(song)
    }

    val edit = remember(song.videoId) { MetadataOverrides.trackEdit(song.videoId) }
    // #250: o cabeçalho usa a faixa com a edição por cima, como o resto do app.
    val shownSong = remember(song, album?.browseId, MetadataOverrides.version) {
        MetadataOverrides.song(song, album?.browseId)
    }
    val extras = edit?.extras

    // CRÉDITOS. Quando o MusicBrainz tem créditos para a faixa, eles substituem
    // os do YouTube Music; senão fica o do YouTube, como antes. A seção
    // "Artista" continua vindo do cabeçalho (álbum/YouTube): o artista da
    // página entra como "Artista principal", e o convidado que o MusicBrainz
    // marcar como "guest" entra aqui como "Participação especial". A
    // composição editada à mão continua vencendo a fonte.
    val ytCredits = info?.credits.orEmpty()
    val fromMusicBrainz = !mbCredits.isNullOrEmpty()
    val credits = if (fromMusicBrainz) mbCredits.orEmpty() else ytCredits
    val headerArtists = shownSong.artists.map { it.name }
        .ifEmpty { listOf(shownSong.artist) }
        .filter { it.isNotBlank() }
    val sections = creditSections(credits, extras?.composer, headerArtists)
    val artistLine = headerArtists.joinToString(", ")
    // #205: material das cápsulas do chrome da página (container + fio 1dp).
    val capsuleColor = rememberPageBarColors(palette = palette, active = true).container
    val artistIds = remember(shownSong.videoId, shownSong.artists, shownSong.artistId) {
        buildMap<String, String> {
            shownSong.artists.forEach { ref ->
                ref.browseId?.takeIf { it.isNotBlank() }?.let {
                    put(ref.name.trim().lowercase(Locale.ROOT), it)
                }
            }
            shownSong.artistId?.takeIf { it.isNotBlank() }?.let {
                put(shownSong.artist.trim().lowercase(Locale.ROOT), it)
            }
        }
    }
    // Sem rede a página do artista não abre (nem a busca pelo nome, quando
    // não há canal): avisar aqui, na folha, em vez de fechar e deixar o
    // toque morrer numa exceção ou num "não encontrei" que não perguntou.
    val openArtist: (String?, String) -> Unit = { id, name ->
        if (AudioCache.isOffline()) {
            artistOfflineNotice = true
        } else {
            closeThen { onOpenArtist(id, name) }
        }
    }

    val dark = palette.background.luminance() < 0.5f
    val edge = if (dark) {
        Color.White.copy(alpha = SHEET_EDGE_ALPHA_DARK)
    } else {
        palette.onBackground.copy(alpha = SHEET_EDGE_ALPHA_LIGHT)
    }
    // #203: o círculo do lápis usa o chrome da página (container + fio),
    // o mesmo do mini player, da barra e dos botões do topo do álbum.
    val editBarColors = rememberPageBarColors(palette = palette, active = true)

    // A altura da folha é a tela menos a barra de status: a folha encosta no
    // topo (logo abaixo da barra) e o canto arredondado fica visível, como na
    // referência. A barra de status fica por fora da folha.
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // O conteúdo rola por baixo do cabeçalho fixo. O gate fica entre a lista e
    // a folha do M3: vê o arrasto que sobra da lista antes de o sheetState ver.
    // No topo, consome a zona morta (deixando passar só uma fração, para a folha
    // responder de leve) e só depois entrega o arrasto à folha; na soltura,
    // engole a velocidade leve que antes fechava a folha por qualquer toque.
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val pullDeadZone = with(density) { SHEET_PULL_DEAD_ZONE.toPx() }
    val dismissFling = with(density) { SHEET_DISMISS_FLING.toPx() }
    val sheetPullGate = remember(scrollState, pullDeadZone, dismissFling) {
        object : NestedScrollConnection {
            var travel = 0f
            var engaged = false

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f) {
                    travel = 0f
                    engaged = false
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val dy = available.y
                if (dy <= 0f || scrollState.value != 0) return Offset.Zero
                val before = travel
                val after = before + dy
                travel = after
                val forwarded = when {
                    before >= pullDeadZone -> dy
                    after <= pullDeadZone -> dy * SHEET_PULL_DEAD_FEEDBACK
                    else -> {
                        val inDead = pullDeadZone - before
                        inDead * SHEET_PULL_DEAD_FEEDBACK + (dy - inDead)
                    }
                }
                if (after >= pullDeadZone) engaged = true
                val consumedY = (dy - forwarded).coerceAtLeast(0f)
                return Offset(0f, consumedY)
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                val wasEngaged = engaged
                travel = 0f
                engaged = false
                // Velocidade para baixo só passa para a folha se o dedo já tinha
                // vencido a zona morta e se foi um puxão de verdade (bem acima do
                // limite de 125dp/s do M3). O resto é engolido: a folha só volta
                // ao lugar pela posição, sem fechar por inércia leve.
                return if (available.y > 0f && (!wasEngaged || available.y < dismissFling)) {
                    available
                } else {
                    Velocity.Zero
                }
            }
        }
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
        // O inset de baixo entra no Column, depois da altura. O fio fica só
        // na volta de cima. O topo é resolvido pela altura (statusTop), não
        // por padding.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        // Sem a barrinha do Material: ela desce para dentro do Column, e o
        // fio passa a começar no topo da folha. Quem arrasta é a folha.
        dragHandle = null,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val sheetHeight = (maxHeight - statusTop).coerceAtLeast(0.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .sheetTopEdge(SHEET_EDGE_WIDTH, edge, SHEET_SHAPE)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
            ) {
                // A barrinha: a faixa de 24dp com a barra de 4dp no meio.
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
                // #209: clipToBounds() garante que nenhum filho do cabeçalho pinte
                // fora dele (não há imagem na folha; é só a trava).
                Box(Modifier.fillMaxWidth().clipToBounds()) {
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
                            text = shownSong.title,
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
                            lineHeight = HEADER_ARTIST_LINE.sp,
                            color = palette.onBackgroundVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (canEdit) {
                        // #203: o lápis no círculo de 40dp dos botões do topo
                        // da página do álbum (container + fio de 1dp do
                        // rememberPageBarColors), no alvo de 48dp. A folha é
                        // opaca, então o desenho é o do modo Solid.
                        IconButton(
                            onClick = { closeThen(onEdit) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 6.dp, top = HEADER_TOP)
                                .size(EDIT_TARGET),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(EDIT_CIRCLE)
                                    .clip(CircleShape)
                                    .background(editBarColors.container)
                                    .border(editBarColors.edgeWidth, editBarColors.edge, CircleShape),
                            )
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
                    visible = true,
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
                    // O gate fica acima da lista e abaixo da folha do M3: vê o
                    // arrasto que sobra da rolagem antes de o sheetState ver.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(sheetPullGate),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                // Sem o overscroll da raiz nesta folha: no topo,
                                // o arrasto para baixo desce a folha, não o texto.
                                .verticalScroll(scrollState, overscrollEffect = null),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(tween(CONTENT_MS, easing = APP_CURVE))
                                    .padding(horizontal = CONTENT_GUTTER),
                            ) {
                                if (artistOfflineNotice) {
                                    Text(
                                        text = stringResource(R.string.no_internet_connection),
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        color = palette.onBackgroundVariant,
                                        modifier = Modifier.padding(top = 12.dp),
                                    )
                                }
                                CreditSections(
                                    sections = sections,
                                    sourceKey = if (fromMusicBrainz) "mb" else "yt",
                                    reduceMotion = reduceMotion,
                                    palette = palette,
                                    artistIds = artistIds,
                                    capsuleColor = capsuleColor,
                                    capsuleEdge = edge,
                                    onOpenArtist = openArtist,
                                )
                                // #163 (item 25): sem créditos do MusicBrainz e
                                // sem nada do YouTube, a folha diz de onde vem o
                                // que está mostrado e que não há mais dados.
                                // Offline e sem nada guardado é outra frase:
                                // não é "não há dados", é "não deu para buscar".
                                if (
                                    !fromMusicBrainz &&
                                    credits.isEmpty() &&
                                    extras?.composer.isNullOrBlank()
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (offline && info == null) {
                                                R.string.track_info_no_credits_offline
                                            } else {
                                                R.string.track_info_no_credits
                                            },
                                        ),
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        color = palette.onBackgroundVariant,
                                        modifier = Modifier.padding(top = 12.dp),
                                    )
                                }
                                onWriteFileTags?.let { writeTags ->
                                    Spacer(Modifier.height(28.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { closeThen(writeTags) }
                                            .padding(vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = SfIcons.Storage,
                                            contentDescription = null,
                                            tint = palette.onBackgroundVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.tags_write),
                                            fontSize = 15.sp,
                                            color = palette.onBackgroundVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(BOTTOM_SPACE))
                            }
                        }
                    }
                }
            }
        }
    }
}

// AS SEÇÕES ---------------------------------------------------------------------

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
        lineHeight = SECTION_HEADER_LINE.sp,
        fontWeight = FontWeight.Bold,
        color = palette.onBackground,
    )
}

/**
 * As pessoas de uma seção de créditos, uma embaixo da outra, sem cartão e sem
 * fio: o nome em 17sp e o papel em 13sp embaixo, no mesmo x do cabeçalho da
 * seção. "Fontes" vem sem papel e assim fica só o nome, como na referência; em
 * "Outros" o papel é o nome que a fonte deu. Nomes e papéis longos quebram a
 * linha, sem reticências.
 */
@Composable
private fun CreditSectionList(
    people: List<CreditPerson>,
    palette: ArtworkPalette,
    artistSection: Boolean,
    artistIds: Map<String, String>,
    capsuleColor: Color,
    capsuleEdge: Color,
    onOpenArtist: (String?, String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CREDIT_ENTRY_GAP),
    ) {
        people.forEach { person ->
            val key = person.name.trim().lowercase(Locale.ROOT)
            CreditEntry(
                person = person,
                palette = palette,
                action = if (artistSection) CreditAction.Pill else CreditAction.None,
                onClick = { onOpenArtist(artistIds[key], person.name.trim()) },
                capsuleColor = capsuleColor,
                capsuleEdge = capsuleEdge,
            )
        }
    }
}

private enum class CreditAction { None, Pill }

@Composable
private fun CreditEntry(
    person: CreditPerson,
    palette: ArtworkPalette,
    action: CreditAction,
    onClick: () -> Unit,
    capsuleColor: Color,
    capsuleEdge: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = creditNameText(person.name),
                fontSize = CREDIT_NAME_SIZE.sp,
                lineHeight = CREDIT_NAME_LINE.sp,
                fontWeight = FontWeight.Medium,
                color = palette.onBackground,
            )
            if (person.roles.isNotEmpty()) {
                Spacer(Modifier.height(CREDIT_NAME_TO_ROLE))
                val roleLabels = person.roles.map { localizedRoleLabel(it) }
                Text(
                    text = roleLabels.joinToString(ROLE_SEPARATOR),
                    fontSize = CREDIT_ROLE_SIZE.sp,
                    lineHeight = CREDIT_ROLE_LINE.sp,
                    color = palette.onBackgroundVariant,
                )
            }
        }
        when (action) {
            CreditAction.Pill -> {
                Spacer(Modifier.width(12.dp))
                CreditCapsule(onClick, capsuleColor, capsuleEdge, palette)
            }
            CreditAction.None -> Unit
        }
    }
}

@Composable
private fun CreditCapsule(
    onClick: () -> Unit,
    capsuleColor: Color,
    capsuleEdge: Color,
    palette: ArtworkPalette,
) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(shape)
            .background(capsuleColor)
            .border(1.dp, capsuleEdge, shape)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.track_info_open_artist),
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onBackground,
            maxLines = 1,
        )
        Spacer(Modifier.width(2.dp))
        Icon(
            imageVector = SfIcons.ChevronRight,
            contentDescription = null,
            tint = palette.onBackgroundVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * #163 (item 23): os rótulos das seções e dos papéis saem das strings do app.
 * As chaves internas (LABEL_*, CREDIT_ROLE_ORDER) continuam em português, sem
 * mudar a ordenação; só o que é desenhado passa pelo recurso.
 */
@Composable
private fun localizedSectionTitle(title: String): String = when (title) {
    LABEL_SECTION_ARTIST -> stringResource(R.string.track_info_group_artist)
    LABEL_SECTION_WRITTEN -> stringResource(R.string.track_info_group_written)
    LABEL_SECTION_PRODUCTION -> stringResource(R.string.track_info_group_produced)
    LABEL_SECTION_PERFORMERS -> stringResource(R.string.track_info_group_performers)
    LABEL_SECTION_OTHER -> stringResource(R.string.track_info_group_other)
    LABEL_SECTION_SOURCES -> stringResource(R.string.track_info_group_sources)
    else -> title
}

@Composable
private fun localizedRoleLabel(label: String): String = when (label) {
    "Arranjo de cordas" -> stringResource(R.string.track_info_role_string_arrangement)
    "Arranjo vocal" -> stringResource(R.string.track_info_role_vocal_arrangement)
    "Arranjos" -> stringResource(R.string.track_info_role_arrangements)
    "Artista" -> stringResource(R.string.track_info_role_artist)
    "Artista principal", "Artista principal " -> stringResource(R.string.track_info_main_artist)
    "Assistente de engenharia" -> stringResource(R.string.track_info_role_assistant_engineer)
    "Autores" -> stringResource(R.string.track_info_role_writers)
    "Baixo" -> stringResource(R.string.track_info_role_bass)
    "Bateria" -> stringResource(R.string.track_info_role_drums)
    "Composição" -> stringResource(R.string.track_info_role_composition)
    "Cordas" -> stringResource(R.string.track_info_role_strings)
    "Edição" -> stringResource(R.string.track_info_role_editing)
    "Engenharia" -> stringResource(R.string.track_info_role_engineering)
    "Engenharia de gravação" -> stringResource(R.string.track_info_role_recording_engineering)
    "Engenharia de masterização" -> stringResource(R.string.track_info_role_mastering_engineering)
    "Engenharia de mixagem" -> stringResource(R.string.track_info_role_mixing_engineering)
    "Guitarras" -> stringResource(R.string.track_info_role_guitars)
    "Interpretação" -> stringResource(R.string.track_info_role_performance)
    "Letrista" -> stringResource(R.string.track_info_role_lyricist)
    "Participação especial" -> stringResource(R.string.track_info_role_featured)
    "Percussão" -> stringResource(R.string.track_info_role_percussion)
    "Piano" -> stringResource(R.string.track_info_role_piano)
    "Produção" -> stringResource(R.string.track_info_role_production)
    "Produção conjunta" -> stringResource(R.string.track_info_role_co_production)
    "Produção executiva" -> stringResource(R.string.track_info_role_executive_production)
    "Produção vocal" -> stringResource(R.string.track_info_role_vocal_production)
    "Programação" -> stringResource(R.string.track_info_role_programming)
    "Programação de bateria eletrônica" -> stringResource(R.string.track_info_role_drum_programming)
    "Remix" -> stringResource(R.string.track_info_role_remix)
    "Sintetizador" -> stringResource(R.string.track_info_role_synthesizer)
    "Teclados" -> stringResource(R.string.track_info_role_keyboards)
    "Viola" -> stringResource(R.string.track_info_role_viola)
    "Violão" -> stringResource(R.string.track_info_role_acoustic_guitar)
    "Violino" -> stringResource(R.string.track_info_role_violin)
    "Vocais" -> stringResource(R.string.track_info_role_vocals)
    "Vocal de fundo" -> stringResource(R.string.track_info_role_backing_vocals)
    "Voz" -> stringResource(R.string.track_info_role_voice)
    else -> label
}

/** #158: no "℗ Nome" de Fontes, só o ℗ cresce (1,4× = 23,8sp); o nome fica em 17sp. */
private fun creditNameText(name: String): AnnotatedString {
    if (!name.startsWith(PHONOGRAPHIC_PREFIX)) return AnnotatedString(name)
    val markEnd = PHONOGRAPHIC_PREFIX.length - 1
    return buildAnnotatedString {
        withStyle(
            SpanStyle(
                fontSize = (CREDIT_NAME_SIZE * PHONOGRAPHIC_SCALE).sp,
                baselineShift = BaselineShift(PHONOGRAPHIC_SHIFT),
            )
        ) {
            append(name.substring(0, markEnd))
        }
        append(name.substring(markEnd))
    }
}

/**
 * As seções de crédito, uma embaixo da outra, com a cascata do #121 e a troca
 * do #122. [sourceKey] muda quando os créditos do MusicBrainz chegam e
 * substituem os do YouTube.
 *
 * #127: as seções vão dentro de uma Column (no #122 eram filhas diretas do
 * Box do Crossfade e ficavam todas empilhadas no mesmo canto). E a troca é
 * sequencial, não em fade cruzado: a lista antiga sai sozinha em 120 ms na
 * curva do app, e só depois de sumir a nova é adotada e entra na cascata do
 * #121 (35 ms entre uma seção e a seguinte, teto de 140 ms, fade mais 1/16 de
 * subida em 200 ms na mesma curva). Em nenhum quadro há dois textos legíveis:
 * quem sai termina antes de quem entra. A altura acompanha pelo
 * animateContentSize da coluna de cima (220 ms, mesma curva). Com "Reduzir
 * animação" ligado, tudo aparece direto, sem animação.
 */
@Composable
private fun CreditSections(
    sections: List<CreditSection>,
    sourceKey: String,
    reduceMotion: Boolean,
    palette: ArtworkPalette,
    artistIds: Map<String, String>,
    capsuleColor: Color,
    capsuleEdge: Color,
    onOpenArtist: (String?, String) -> Unit,
) {
    if (reduceMotion) {
        Column {
            sections.forEachIndexed { index, section ->
                CreditSectionBlock(
                    section = section,
                    index = index,
                    palette = palette,
                    artistIds = artistIds,
                    capsuleColor = capsuleColor,
                    capsuleEdge = capsuleEdge,
                    onOpenArtist = onOpenArtist,
                )
            }
        }
        return
    }
    val target = sourceKey to sections
    var shown by remember { mutableStateOf(target) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (target != shown) {
            fade.animateTo(0f, tween(SWAP_OUT_MS, easing = APP_CURVE))
            shown = target
            fade.snapTo(1f)
        }
    }
    Column(Modifier.graphicsLayer { alpha = fade.value }) {
        shown.second.forEachIndexed { index, section ->
            val enter = remember(shown, section.title) {
                MutableTransitionState(false).apply { targetState = true }
            }
            AnimatedVisibility(
                visibleState = enter,
                enter = run {
                    val delay = (index * 35).coerceAtMost(140)
                    fadeIn(
                        tween(FADE_MS, delayMillis = delay, easing = APP_CURVE),
                    ) + slideInVertically(
                        tween(FADE_MS, delayMillis = delay, easing = APP_CURVE),
                    ) { height -> height / 16 }
                },
            ) {
                CreditSectionBlock(
                    section = section,
                    index = index,
                    palette = palette,
                    artistIds = artistIds,
                    capsuleColor = capsuleColor,
                    capsuleEdge = capsuleEdge,
                    onOpenArtist = onOpenArtist,
                )
            }
        }
    }
}

@Composable
private fun CreditSectionBlock(
    section: CreditSection,
    index: Int,
    palette: ArtworkPalette,
    artistIds: Map<String, String>,
    capsuleColor: Color,
    capsuleEdge: Color,
    onOpenArtist: (String?, String) -> Unit,
) {
    Column {
        Spacer(
            Modifier.height(
                if (index > 0) BETWEEN_SECTIONS else FIRST_SECTION_TOP,
            ),
        )
        GroupTitle(localizedSectionTitle(section.title), palette)
        Spacer(Modifier.height(HEADER_TO_GROUP))
        CreditSectionList(
            people = section.people,
            palette = palette,
            artistSection = section.title == LABEL_SECTION_ARTIST,
            artistIds = artistIds,
            capsuleColor = capsuleColor,
            capsuleEdge = capsuleEdge,
            onOpenArtist = onOpenArtist,
        )
    }
}

// OS DADOS ----------------------------------------------------------------------

/**
 * Os créditos da fonte nas seis seções da folha "Ver créditos da música" do
 * Spotify, na ordem de [CREDIT_SECTION_ORDER]. Cada pessoa aparece uma vez por
 * seção, com todos os papéis que ela tem ali, na ordem em que a fonte deu,
 * unidos por " • " na tela; nomes múltiplos de um mesmo crédito viram uma linha
 * cada, porque o parser já os separa em [SongCredit.names]. Uma seção sem gente
 * não aparece.
 *
 * [editedComposer], quando existe, vence a composição da fonte, como antes.
 * [headerArtists] entram em "Artista" como "Artista principal" mesmo sem a
 * fonte repetir: eles são os intérpretes da faixa. Em "Fontes" fica só o nome
 * (a gravadora, o selo, a editora), sem papel embaixo, como na referência.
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
        CreditSection(title, buckets.getValue(title).toPeople(title))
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

private fun Map<String, CreditBucket>.toPeople(section: String): List<CreditPerson> {
    val people = values.map { bucket ->
        CreditPerson(
            bucket.name,
            bucket.roles.sortedBy { roleRank(section, it) },
        )
    }
    val tokens = people.map { nameTokens(it.name) }
    return people.filterIndexed { index, person ->
        val mine = tokens[index]
        if (mine.isEmpty() || person.roles.isEmpty()) return@filterIndexed true
        people.indices.none { other ->
            other != index &&
                people[other].roles == person.roles &&
                tokens[other].size > mine.size &&
                tokens[other].containsAll(mine)
        }
    }.sortedBy { person ->
        person.roles.minOfOrNull { roleRank(section, it) } ?: Int.MAX_VALUE
    }
}

/** #204: palavras do nome sem caixa/acento, para achar um crédito contido no outro. */
private val NAME_MARKS = Regex("\\p{M}+")
private val NAME_NOISE = Regex("[^\\p{L}\\p{N}]+")

private fun nameTokens(name: String): Set<String> =
    Normalizer.normalize(name.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(NAME_MARKS, "")
        .replace(NAME_NOISE, " ")
        .trim()
        .split(' ')
        .filter { it.isNotEmpty() }
        .toSet()

/** #152: a posição do papel na hierarquia da seção; fora da lista vai para o fim. */
private fun roleRank(section: String, role: String): Int {
    val order = CREDIT_ROLE_ORDER[section] ?: return Int.MAX_VALUE
    val index = order.indexOf(role)
    return if (index >= 0) index else Int.MAX_VALUE
}

/**
 * Um papel pode vir composto ("Composição, Letra"): cada pedaço vale sozinho.
 * O "&" só separa quando tem espaço dos dois lados, para "A&R" e "R&B" ficarem
 * inteiros; o ponto "•" também separa, caso uma fonte já mande os papéis assim.
 */
private fun roleParts(role: String): List<String> =
    role.split(',', '/', '•').flatMap { it.split(" & ") }.map { it.trim() }.filter { it.isNotEmpty() }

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
