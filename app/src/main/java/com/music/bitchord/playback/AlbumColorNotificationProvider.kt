package com.music.bitchord.playback

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.music.bitchord.data.metadata.MetadataOverrides
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.ThemeMode
import com.music.bitchord.download.OfflineAlbums
import com.music.bitchord.ui.theme.albumPageBackgroundColor
import com.music.bitchord.ui.theme.cachedAlbumPageBackgroundColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/**
 * A notificação de mídia de sempre — controles, capa e sessão são do
 * [delegate], o [androidx.media3.session.DefaultMediaNotificationProvider]
 * — com uma diferença: a cor é a do fundo da página do álbum, não a que o
 * sistema extrairia da capa por conta própria.
 *
 * Sem cor em mãos ([color] devolve null) a notificação sai exatamente como
 * o delegate a montou, e o sistema coloriza da capa: é a reserva enquanto
 * a cor da faixa ainda está sendo lida, nunca a cor da faixa anterior.
 *
 * [onNotificationCreated] avisa o serviço a cada notificação nova para ele
 * garantir a cor da faixa atual. O argumento diz se o aviso roda antes de
 * tingir — na thread principal, inline, tanto em [createNotification]
 * quanto no callback assíncrono do delegate — para uma cor que saia do
 * cache na hora (ou a ausência dela) já entrar nesta notificação, sem
 * republicar por cima da que está sendo entregue. Fora da thread
 * principal o aviso é postado e só roda depois da entrega: aí o argumento
 * é falso e quem republica é o serviço. Quando a cor chega depois de
 * qualquer jeito, [republish] remonta a última notificação com os mesmos
 * argumentos e a entrega pelo callback guardado.
 */
@OptIn(UnstableApi::class)
class AlbumColorNotificationProvider(
    private val context: Context,
    private val delegate: MediaNotification.Provider,
    private val color: () -> Int?,
    private val onNotificationCreated: (beforeTint: Boolean) -> Unit,
) : MediaNotification.Provider {

    // Os argumentos da última notificação, para [republish] remontá-la sem
    // esperar o serviço pedir outra. Só a thread principal mexe neles:
    // createNotification é chamado nela e republish se agenda nela.
    private var lastSession: MediaSession? = null
    private var lastButtons: ImmutableList<CommandButton>? = null
    private var lastActionFactory: MediaNotification.ActionFactory? = null
    private var lastCallback: MediaNotification.Provider.Callback? = null

    // A faixa da última montagem, lida na thread principal em
    // [createNotification]: o callback do delegate pode chegar fora dela,
    // e o player não se lê de outra thread.
    private var lastVideoId: String? = null
    private var lastArtworkUri: String? = null

    // Capa local já decodificada (chave: caminho + data do arquivo) e a
    // leitura de cor já tentada para ela, para não decodificar nem
    // republicar em loop a cada notificação da mesma faixa.
    private var localBitmapKey: String? = null
    private var localBitmap: Bitmap? = null
    private var localColorKey: String? = null
    private var localColor: Int? = null
    private val colorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Remontando em [republish]: não avisar de novo, para não loopar. */
    private var republishing = false

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun createNotification(
        mediaSession: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification {
        lastSession = mediaSession
        lastButtons = mediaButtonPreferences
        lastActionFactory = actionFactory
        lastCallback = onNotificationChangedCallback
        val current = runCatching { mediaSession.player.currentMediaItem }.getOrNull()
        lastVideoId = current?.mediaId
        lastArtworkUri = current?.mediaMetadata?.artworkUri?.toString()
        val created = delegate.createNotification(
            mediaSession,
            mediaButtonPreferences,
            actionFactory,
            wrapping(onNotificationChangedCallback),
        )
        notifyCreated()
        return tinted(created)
    }

    /**
     * O delegate também republica sozinho — quando a capa termina de
     * carregar, ele entrega a notificação nova direto pelo callback que
     * recebeu. Sem interceptar, essa republicação perderia a cor; com a
     * interceptação ela é tingida como qualquer outra, e o serviço fica
     * sabendo dela do mesmo jeito.
     */
    private fun wrapping(
        callback: MediaNotification.Provider.Callback,
    ): MediaNotification.Provider.Callback =
        object : MediaNotification.Provider.Callback {
            override fun onNotificationChanged(notification: MediaNotification) {
                notifyCreated()
                callback.onNotificationChanged(tinted(notification))
            }
        }

    private fun tinted(created: MediaNotification): MediaNotification {
        // Faixa baixada tocando de qualquer origem: a arte que o item
        // carrega pode ser a URL remota da busca/página online, que
        // offline não pousa — a notificação saía sem capa e o sistema
        // colorizava do nada. A cópia local do download (ou a capa
        // editada) entra como ícone grande e, sem cor do serviço, a cor
        // é lida dela pela mesma conta da página do álbum.
        val localCover = localCoverForCurrent()
        val argb = color() ?: localCover?.let { localPageColor(it) }
        val bitmap = localCover
            ?.takeIf { lastArtworkUri.isNullOrBlank() || lastArtworkUri!!.startsWith("http") }
            ?.let { localBitmap(it) }
        if (argb == null && bitmap == null) return created
        val builder = NotificationCompat.Builder(context, created.notification)
        if (bitmap != null) builder.setLargeIcon(bitmap)
        if (argb != null) builder.setColor(argb).setColorized(true)
        return MediaNotification(created.notificationId, builder.build())
    }

    /** A capa no disco da faixa atual: editada vence, como na página. */
    private fun localCoverForCurrent(): String? {
        val videoId = lastVideoId ?: return null
        val albumId = OfflineAlbums.albumOf(videoId)
        val cover = MetadataOverrides.trackEdit(videoId)?.cover?.takeIf { it.isNotBlank() }
            ?: albumId?.let { MetadataOverrides.albumEdit(it)?.cover?.takeIf { c -> c.isNotBlank() } }
            ?: albumId?.let { OfflineAlbums.localCoverFor(it) }
            ?: lastArtworkUri?.takeIf { it.startsWith("file:") || it.startsWith("content:") }
            ?: return null
        return cover.takeIf { url ->
            url.startsWith("content:") ||
                (url.startsWith("file:") &&
                    File(url.removePrefix("file://").removePrefix("file:")).isFile)
        }
    }

    /**
     * A cor da página lida da capa local: do cache na hora, senão em
     * segundo plano e republicando quando pousar — uma tentativa por
     * capa/tema, nunca a cor da faixa anterior.
     */
    private fun localPageColor(cover: String): Int? {
        val albumId = lastVideoId?.let { OfflineAlbums.albumOf(it) }
        val seed = albumId?.let { MetadataOverrides.albumEdit(it)?.backgroundColor }
        val dark = when (AppSettings.themeMode.value) {
            ThemeMode.SYSTEM ->
                (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        val key = "$dark|$seed|$cover"
        if (key == localColorKey) return localColor
        localColorKey = key
        localColor = cachedAlbumPageBackgroundColor(cover, seed, dark)
        if (localColor == null) {
            val videoId = lastVideoId
            colorScope.launch {
                val read = albumPageBackgroundColor(context, cover, seed, dark)
                if (read != null && localColorKey == key && lastVideoId == videoId) {
                    localColor = read
                    republish()
                }
            }
        }
        return localColor
    }

    /** A capa local decodificada em tamanho de notificação, uma vez por arquivo. */
    private fun localBitmap(cover: String): Bitmap? {
        val stamp = if (cover.startsWith("file:")) {
            File(cover.removePrefix("file://").removePrefix("file:")).lastModified()
        } else {
            0L
        }
        val key = "$cover|$stamp"
        if (key == localBitmapKey) return localBitmap
        val bitmap = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            decodeCover(cover, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) {
                sample *= 2
            }
            decodeCover(cover, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
        localBitmapKey = key
        localBitmap = bitmap
        return bitmap
    }

    private fun decodeCover(cover: String, options: BitmapFactory.Options): Bitmap? =
        if (cover.startsWith("content:")) {
            context.contentResolver.openInputStream(android.net.Uri.parse(cover))?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } else {
            BitmapFactory.decodeFile(
                cover.removePrefix("file://").removePrefix("file:"),
                options,
            )
        }

    private fun notifyCreated() {
        if (republishing) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            // Inline, antes do tinted() de quem chamou: a cor nova (ou a
            // ausência dela) entra na notificação que está sendo entregue.
            onNotificationCreated(true)
        } else {
            // Postado: quando rodar, esta notificação já foi entregue com
            // a cor que havia — corrigir exige republicar.
            mainHandler.post { if (!republishing) onNotificationCreated(false) }
        }
    }

    /**
     * Remonta a última notificação — já com a cor atual — e a entrega pelo
     * callback guardado. Sem notificação anterior, não há o que remontar:
     * a primeira já nasce tingida em [createNotification].
     */
    fun republish() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { republish() }
            return
        }
        val session = lastSession ?: return
        val buttons = lastButtons ?: return
        val actionFactory = lastActionFactory ?: return
        val callback = lastCallback ?: return
        republishing = true
        try {
            callback.onNotificationChanged(
                createNotification(session, buttons, actionFactory, callback),
            )
        } finally {
            republishing = false
        }
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle,
    ): Boolean = delegate.handleCustomCommand(session, action, extras)

    override fun getNotificationChannelInfo():
        MediaNotification.Provider.NotificationChannelInfo =
        delegate.getNotificationChannelInfo()
}
