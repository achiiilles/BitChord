package com.music.bitchord.data.metadata

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * A capa editada de um álbum, como arquivo do app: ela tem de sobreviver ao
 * link do YouTube, então mora em `filesDir/metadata-artwork/`, e o JSON das
 * sobrescritas guarda só o `file://` dela.
 *
 * Mesmos números do [com.music.bitchord.download.MediaTagger]: no máximo
 * 1000px no lado maior, JPEG 92 — assim a capa editada pesa o mesmo que a
 * baixada.
 */
object CoverStore {
    private const val COVER_MAX_SIDE = 1000
    private const val JPEG_QUALITY = 92
    private const val DIR = "metadata-artwork"

    /**
     * O prefixo que separa a capa da faixa da capa do álbum na mesma pasta.
     * Um browseId de álbum ("MPREb…") nunca começa com "track:", então as duas
     * nunca se cruzam — e as capas de álbum já gravadas continuam com o nome de
     * hoje (sha256 do browseId), sem uma regravação.
     */
    private const val TRACK_KEY_PREFIX = "track:"

    /**
     * O prefixo do vídeo da capa animada na mesma pasta. A capa estática e o
     * vídeo do mesmo álbum convivem: um não apaga o outro.
     */
    private const val VIDEO_KEY_PREFIX = "video:"

    /** O destino da capa daquele álbum, criando a pasta se preciso. */
    fun fileFor(context: Context, albumId: String): File {
        val dir = File(context.filesDir, DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, sha256(albumId) + ".jpg")
    }

    /**
     * Copia [uri] para o arquivo do álbum, reduzida e recomprimida.
     * Devolve o `file://` dela, ou null se a imagem não puder ser lida.
     *
     * [maxSide] é o maior lado que a capa salva pode ter. 1000 é o padrão de sempre;
     * a linha "Resolução da capa" da tela de metadados escolhe entre 1000, 600 e 300.
     */
    suspend fun import(
        context: Context,
        albumId: String,
        uri: Uri,
        maxSide: Int = COVER_MAX_SIDE,
    ): String? =
        withContext(Dispatchers.IO) {
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: return@withContext null
            val scaled = scaleDown(bitmap, maxSide)
            val dest = fileFor(context, albumId)
            val part = File(dest.parentFile, dest.name + ".part")
            try {
                FileOutputStream(part).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                if (dest.exists()) dest.delete()
                if (!part.renameTo(dest)) return@withContext null
                "file://${dest.absolutePath}"
            } catch (e: Exception) {
                part.delete()
                null
            }
        }

    fun delete(context: Context, albumId: String) {
        fileFor(context, albumId).delete()
    }

    /** O destino do vídeo da capa animada daquele álbum. */
    fun videoFileFor(context: Context, albumId: String): File {
        val dir = File(context.filesDir, DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, sha256(VIDEO_KEY_PREFIX + albumId) + ".mp4")
    }

    /**
     * Copia [uri] para o arquivo do vídeo do álbum, sem recodificar (o vídeo
     * é grande; o recorte 3:4 é na hora de desenhar). Devolve o `file://`
     * dele, ou null se o vídeo não puder ser lido.
     */
    suspend fun importVideo(context: Context, albumId: String, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val dest = videoFileFor(context, albumId)
            val part = File(dest.parentFile, dest.name + ".part")
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext null
                input.use { source ->
                    FileOutputStream(part).use { out -> source.copyTo(out) }
                }
                if (dest.exists()) dest.delete()
                if (!part.renameTo(dest)) return@withContext null
                "file://${dest.absolutePath}"
            } catch (e: Exception) {
                part.delete()
                null
            }
        }

    fun deleteVideo(context: Context, albumId: String) {
        videoFileFor(context, albumId).delete()
    }

    /** A capa de uma faixa: mesmo molde da do álbum, com a chave do videoId. */
    suspend fun importTrack(
        context: Context,
        videoId: String,
        uri: Uri,
        maxSide: Int = COVER_MAX_SIDE,
    ): String? =
        CoverStore.import(context, TRACK_KEY_PREFIX + videoId, uri, maxSide)

    fun deleteTrack(context: Context, videoId: String) {
        fileFor(context, TRACK_KEY_PREFIX + videoId).delete()
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int = COVER_MAX_SIDE): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
