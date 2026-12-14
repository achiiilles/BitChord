package com.music.bitchord.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur

/**
 * O desfoque gaussiano do próprio Android (RenderScript), num arquivo só de
 * propósito: se android.renderscript não existir num aparelho, o erro fica
 * aqui dentro e o fundo dos menus ainda abre — sem desfoque, nunca corrompido.
 *
 * Um RenderScript por processo, reaproveitado entre aberturas: a criação custa
 * um pool de threads, então ela cai no primeiro menu aberto e não nos
 * seguintes. As classes estão depreciadas desde a API 31 e continuam
 * existindo; o plano B cobre o aparelho em que não existirem.
 */
@Suppress("DEPRECATION")
internal object RenderScriptBlur {

    /** Teto do ScriptIntrinsicBlur: raio acima de 25 não é aceito. */
    private const val MAX_RADIUS = 25f

    private var handle: RenderScript? = null

    /** True quando o aparelho não tem RenderScript; não se tenta de novo. */
    private var absent = false

    /** Um RenderScript por processo é um só: duas capturas não entram nele juntas. */
    private val lock = Any()

    /**
     * Devolve um bitmap NOVO e desfocado, do mesmo tamanho de [source], ou null
     * quando não deu. [source] nunca é tocado e nunca sai daqui corrompido.
     */
    fun blur(context: Context, source: Bitmap, radius: Float): Bitmap? =
        synchronized(lock) { blurLocked(context, source, radius) }

    private fun blurLocked(context: Context, source: Bitmap, radius: Float): Bitmap? {
        if (absent) return null
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return null
        if (source.config != Bitmap.Config.ARGB_8888) return null

        var input: Allocation? = null
        var output: Allocation? = null
        var script: ScriptIntrinsicBlur? = null
        try {
            val rs = handle ?: RenderScript.create(context.applicationContext).also { handle = it }

            // A entrada nasce do próprio bitmap: o Allocation já leva a linha em
            // bytes (rowBytes) do bitmap, então não há stride para errar aqui.
            val inAlloc = Allocation.createFromBitmap(
                rs,
                source,
                Allocation.MipmapControl.MIPMAP_NONE,
                Allocation.USAGE_SCRIPT,
            )
            input = inAlloc
            val outAlloc = Allocation.createTyped(rs, inAlloc.type)
            output = outAlloc

            val blur = ScriptIntrinsicBlur.create(rs, Element.U8_4(rs))
            script = blur
            blur.setRadius(radius.coerceIn(0.1f, MAX_RADIUS))
            blur.setInput(inAlloc)
            blur.forEach(outAlloc)

            val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            outAlloc.copyTo(out)
            return out
        } catch (e: Throwable) {
            // LinkageError (as classes não estão no aparelho), UnsatisfiedLinkError
            // (a lib nativa do RenderScript não está) ou o runtime recusando o
            // Allocation: o plano A devolve null e quem chamou vai para o plano B.
            if (e is LinkageError) {
                absent = true
                release()
            }
            return null
        } finally {
            // runCatching em cada um: se o RenderScript já foi destruído no catch,
            // destruir um Allocation dele lançaria, e isso não pode derrubar nada.
            runCatching { script?.destroy() }
            runCatching { output?.destroy() }
            runCatching { input?.destroy() }
        }
    }

    private fun release() {
        handle?.let { rs -> try { rs.destroy() } catch (_: Throwable) { } }
        handle = null
    }
}
