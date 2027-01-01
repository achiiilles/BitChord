package com.music.bitchord.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.Outline
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.music.bitchord.data.canvas.CanvasRepository
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.player.mimeTypeOf
import com.music.bitchord.ui.player.newCanvasDecoder
import java.io.File
import kotlinx.coroutines.delay

/**
 * Toca a capa animada (um vídeo local) em loop e mudo, recortada no centro como
 * o `ContentScale.Crop` da capa estática e com os mesmos cantos arredondados.
 * Sem controles: é capa, não player. Pausa quando a atividade para e retoma
 * quando ela volta.
 *
 * A estática continua desenhada embaixo; esta cobre por cima quando o vídeo
 * pinta, e some sozinha se o arquivo não puder ser tocado.
 *
 * A animada automática é remota (HLS do Apple, MP4 das outras fontes) e toca
 * pelo mesmo decoder da canvas da página ([newCanvasDecoder]): cache em disco
 * compartilhado e a mesma seleção de faixa. É o que faz o editor abrir com a
 * capa já rodando — a página já baixou aqueles segmentos, então o primeiro
 * quadro vem do disco, não da rede. Com um ExoPlayer cru, como era, cada
 * abertura do editor refazia manifesto, seleção e buffer do zero, e a capa
 * levava segundos para aparecer num cartão cuja página atrás já a mostrava.
 * Arquivo do aparelho (vídeo manual) segue pelo caminho local, sem copiar
 * nada para o cache.
 *
 * Cache não é cópia: a automática que já foi baixada de verdade
 * ([CanvasRepository.persistAnimatedCover], filesDir) toca do arquivo
 * local, sem rede e sem esperar o prazo de desistência — e a que ainda
 * não tem cópia enfileira o download ao tocar, para a próxima abertura
 * (inclusive offline, depois de reiniciar) já nascer local. Sem cópia e
 * sem rede, desiste rápido e a estática manda, em vez de um decoder
 * montado esperando os 8s de antes.
 */
@OptIn(UnstableApi::class)
@Composable
fun AnimatedCover(
    uri: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 0.dp,
    /** Chamado quando o primeiro quadro do vídeo está pintado na tela. */
    onFirstFrame: () -> Unit = {},
    /**
     * False pausa montado, com o quadro parado na tela: é o 1:1 da página
     * do álbum, onde a estática manda e a animada espera o 3:4 voltar.
     */
    playing: Boolean = true,
    /**
     * Teto da faixa remota, na mesma régua da página: escolher a mesma
     * variante HLS que ela escolheu é o que acerta o cache em disco.
     */
    maxVideoWidthPx: Int? = null,
    maxVideoHeightPx: Int? = null,
    minPortraitHeightPx: Int = 1080,
    requirePortrait3x4: Boolean = false,
    /** Reduzir animação: o primeiro quadro entra seco, sem dissolver. */
    revealInstantly: Boolean = false,
) {
    val context = LocalContext.current
    val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    val firstFrame = rememberUpdatedState(onFirstFrame)
    val remote = uri.startsWith("http://") || uri.startsWith("https://")
    // A cópia guardada vence a URL: ela toca sem rede e o primeiro quadro
    // vem do disco. Se ela não tocar (arquivo quebrado), cai para a
    // remota nesta sessão e a cópia é esquecida, para não falhar de novo
    // na próxima abertura.
    val localCopy = remember(uri) {
        if (remote) CanvasRepository.localAnimatedCover(context, uri) else null
    }
    var localCopyFailed by remember(uri) { mutableStateOf(false) }
    val effectiveUri = if (localCopy != null && !localCopyFailed) {
        localCopy
    } else {
        uri
    }
    val effectiveRemote = effectiveUri.startsWith("http://") ||
        effectiveUri.startsWith("https://")
    // Sem cópia, tocar a remota enfileira o download de verdade (fora do
    // cache apagável): a próxima abertura já nasce local. O download é do
    // repositório, então fechar a tela no meio não o cancela.
    LaunchedEffect(uri, effectiveRemote) {
        if (remote && localCopy == null) {
            CanvasRepository.enqueuePersistAnimatedCover(
                context = context,
                remoteUrl = uri,
                portraitHeightRange = maxVideoHeightPx?.let { ceiling ->
                    minPortraitHeightPx..ceiling
                },
            )
        }
    }
    // O vídeo manual mora num caminho determinístico por álbum: trocar o
    // vídeo sobrescreve o mesmo arquivo e a URI não muda. O carimbo do
    // arquivo entra na chave para a página atrás do editor não seguir
    // tocando o conteúdo antigo depois de salvar.
    val localStamp = if (effectiveRemote) {
        0L
    } else {
        runCatching {
            File(Uri.parse(effectiveUri).path ?: effectiveUri).lastModified()
        }.getOrDefault(0L)
    }
    // Geração do player: religar a animada depois de uma falha (erro ou
    // primeiro quadro que nunca veio) monta um decoder novo em vez de
    // insistir no que já morreu.
    var generation by remember(uri) { mutableIntStateOf(0) }
    val player = remember(
        effectiveUri,
        localStamp,
        maxVideoWidthPx,
        maxVideoHeightPx,
        minPortraitHeightPx,
        requirePortrait3x4,
        generation,
    ) {
        val built = if (effectiveRemote) {
            newCanvasDecoder(
                context = context,
                maxVideoWidthPx = maxVideoWidthPx,
                maxVideoHeightPx = maxVideoHeightPx,
                requirePortrait3x4 = requirePortrait3x4,
                minPortraitHeightPx = minPortraitHeightPx,
            )
        } else {
            val trackSelector = DefaultTrackSelector(context)
            trackSelector.setParameters(
                trackSelector.buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .build(),
            )
            ExoPlayer.Builder(context).setTrackSelector(trackSelector).build()
        }
        built.apply {
            val item = MediaItem.Builder().setUri(effectiveUri)
            mimeTypeOf(effectiveUri)?.let { item.setMimeType(it) }
            setMediaItem(item.build())
            repeatMode = Player.REPEAT_MODE_ONE
            setVolume(0f)
            playWhenReady = playing
            prepare()
        }
    }
    // O vídeo dissolve sobre a estática quando o primeiro quadro pinta, em
    // vez de cortar para ele: a estática é o pôster, e a troca de um pelo
    // outro sem transição lia como piscada, ainda mais com a capa já
    // rodando na página atrás do cartão.
    var frameReady by remember(player) { mutableStateOf(false) }
    var failed by remember(player) { mutableStateOf(false) }
    val reveal by animateFloatAsState(
        targetValue = if (frameReady) 1f else 0f,
        animationSpec = tween(durationMillis = if (revealInstantly) 0 else 220),
        label = "animated cover first frame",
    )
    val playingNow = rememberUpdatedState(playing)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // A view a que o player está ligado, para o desmonte saber se ainda é
    // dele antes de soltar a superfície.
    val boundTexture = remember { arrayOfNulls<CropTextureView>(1) }
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> if (playingNow.value) player.play()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            // release() bloqueia a main por dezenas de ms derrubando o
            // decoder: na saída do editor isso caía no meio do morph de
            // volta. Para já, solta a superfície se ela ainda é deste
            // player e libera adiado, como a canvas da página. Na troca
            // de vídeo, em que a view já foi religada ao player novo,
            // libera na hora para o release tardio não derrubar o
            // listener de superfície do novo.
            player.stop()
            val texture = boundTexture[0]
            if (texture == null || texture.tag === player) {
                if (texture != null) player.clearVideoTextureView(texture)
                Handler(Looper.getMainLooper()).postDelayed(
                    { player.release() },
                    1_000L,
                )
            } else {
                player.release()
            }
        }
    }
    LaunchedEffect(player, playing) {
        if (playing) {
            // Religar depois de falhar monta decoder novo: sem isto, um
            // erro ou uma faixa rejeitada pelo filtro deixava o cartão
            // preso na estática até sair do editor.
            if (failed) {
                generation++
            } else {
                player.play()
            }
        } else {
            player.pause()
        }
    }
    // Primeiro quadro que nunca vem (faixa rejeitada em silêncio pelo
    // filtro, rede morta, decoder sem instância): desiste e deixa a
    // estática mandar, em vez de um decoder montado esperando para
    // sempre. O prazo só corre tocando; pausado no 1:1 não é falha.
    // Cópia local pinta do disco: prazo curto, sem a espera de rede de
    // antes. Remota sem cópia e sem rede desiste quase na hora — ela não
    // vai chegar, e a estática não fica refém de um decoder esperando.
    // Remota com rede ganha um prazo de buffer honesto, ainda bem menor
    // que os 8s que seguravam a capa quando a rede morria no meio.
    LaunchedEffect(player, playing, frameReady) {
        if (!playing || frameReady) return@LaunchedEffect
        val timeoutMs = when {
            localCopy != null && !localCopyFailed -> 2_500L
            effectiveRemote && AppSettings.meteredConnection.value == null -> 700L
            effectiveRemote -> 4_000L
            else -> 4_000L
        }
        delay(timeoutMs)
        if (!frameReady) {
            if (localCopy != null && !localCopyFailed) {
                // A cópia não pintou: ela está quebrada. Esquece e tenta
                // a remota (que, sem rede, desiste no prazo curto acima).
                CanvasRepository.forgetLocalAnimatedCover(context, uri)
                localCopyFailed = true
            } else {
                failed = true
                player.pause()
            }
        }
    }
    // A mesma view do começo ao fim: o raio do canto é atualizado no lugar
    // (invalidateOutline) em vez de recriar a TextureView no meio da entrada,
    // que soltava a superfície e piscava a capa. Trocar o vídeo (manual,
    // automática, foto nova) troca o player por baixo da mesma view: quem
    // liga a superfície é o update, conferindo a quem ela está ligada —
    // ligar só no factory deixava o player novo sem superfície e a capa
    // nunca pintava depois da troca.
    AndroidView(
        factory = { viewContext -> CropTextureView(viewContext) },
        update = { texture ->
            texture.cornerRadiusPx = radiusPx
            boundTexture[0] = texture
            if (texture.tag !== player) {
                texture.tag = player
                texture.videoRatio = 0f
                player.setVideoTextureView(texture)
                player.addListener(
                    object : Player.Listener {
                        override fun onRenderedFirstFrame() {
                            if (texture.tag !== player) return
                            frameReady = true
                            firstFrame.value()
                        }

                        override fun onVideoSizeChanged(videoSize: VideoSize) {
                            if (texture.tag !== player) return
                            texture.videoRatio = videoSize.coverRatio()
                            texture.applyCrop()
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            if (texture.tag !== player) return
                            frameReady = false
                            if (localCopy != null && !localCopyFailed &&
                                effectiveUri == localCopy
                            ) {
                                // Cópia quebrada não fica para a próxima
                                // abertura: esquece e a remota assume.
                                CanvasRepository.forgetLocalAnimatedCover(
                                    context,
                                    uri,
                                )
                                localCopyFailed = true
                            } else {
                                failed = true
                            }
                        }
                    },
                )
            }
        },
        modifier = modifier.graphicsLayer { alpha = reveal },
    )
}

private fun VideoSize.coverRatio(): Float =
    if (height <= 0) 0f else width * pixelWidthHeightRatio / height

/** TextureView que recorta o vídeo no centro em vez de esticá-lo. */
private class CropTextureView(context: Context) : TextureView(context) {
    var videoRatio: Float = 0f

    var cornerRadiusPx: Float = 0f
        set(value) {
            if (field == value) return
            field = value
            invalidateOutline()
        }

    init {
        // O recorte dos cantos é da própria view: o clip do Compose não alcança
        // uma view de interop com segurança.
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
            }
        }
    }

    fun applyCrop() {
        if (videoRatio <= 0f || width == 0 || height == 0) return
        val viewRatio = width.toFloat() / height
        val wider = videoRatio > viewRatio
        setTransform(
            Matrix().apply {
                setScale(
                    if (wider) videoRatio / viewRatio else 1f,
                    if (wider) 1f else viewRatio / videoRatio,
                    width / 2f,
                    height / 2f,
                )
            },
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyCrop()
        invalidateOutline()
    }
}
