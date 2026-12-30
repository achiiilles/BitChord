package com.music.bitchord.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.Outline
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer

/**
 * Toca a capa animada (um vídeo local) em loop e mudo, recortada no centro como
 * o `ContentScale.Crop` da capa estática e com os mesmos cantos arredondados.
 * Sem controles: é capa, não player. Pausa quando a atividade para e retoma
 * quando ela volta.
 *
 * A estática continua desenhada embaixo; esta cobre por cima quando o vídeo
 * pinta, e some sozinha se o arquivo não puder ser tocado.
 */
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
) {
    val context = LocalContext.current
    val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    val firstFrame = rememberUpdatedState(onFirstFrame)
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_ONE
            setVolume(0f)
            playWhenReady = playing
            prepare()
        }
    }
    val playingNow = rememberUpdatedState(playing)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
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
            player.release()
        }
    }
    LaunchedEffect(player, playing) {
        if (playing) player.play() else player.pause()
    }
    // A mesma view do começo ao fim: o raio do canto é atualizado no lugar
    // (invalidateOutline) em vez de recriar a TextureView no meio da entrada,
    // que soltava a superfície e piscava a capa.
    AndroidView(
        factory = { viewContext ->
            CropTextureView(viewContext).also { texture ->
                texture.cornerRadiusPx = radiusPx
                player.setVideoTextureView(texture)
                player.addListener(
                    object : Player.Listener {
                        override fun onRenderedFirstFrame() {
                            firstFrame.value()
                        }

                        override fun onVideoSizeChanged(videoSize: VideoSize) {
                            texture.videoRatio = videoSize.coverRatio()
                            texture.applyCrop()
                        }
                    },
                )
            }
        },
        update = { texture -> texture.cornerRadiusPx = radiusPx },
        modifier = modifier,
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
