package com.music.bitchord.playback

import android.content.Context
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
        val argb = color() ?: return created
        val notification = NotificationCompat.Builder(context, created.notification)
            .setColor(argb)
            .setColorized(true)
            .build()
        return MediaNotification(created.notificationId, notification)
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
