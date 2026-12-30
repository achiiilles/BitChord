package com.music.bitchord.data.metadata

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * A capa editada de um álbum, como arquivo do app: ela tem de sobreviver ao
 * link do YouTube, então mora em `filesDir/metadata-artwork/`, e o JSON das
 * sobrescritas guarda só o `file://` dela.
 *
 * Mesmos números do [com.music.bitchord.download.MediaTagger]: JPEG 92 e
 * o maior lado da preferência global (AppSettings.coverMaxSide, padrão
 * 2000) nas capas de faixa — assim a capa editada pesa o mesmo que a
 * baixada. A exceção é a foto personalizada do álbum ([preserveOriginal]):
 * ela é copiada intacta, sem reduzir nem recomprimir, porque quem escolheu
 * a foto quer ela em alta — a redução era a capa pixelizada no 3:4. Sem
 * teto de propósito: a preferência de resolução é das faixas.
 */
object CoverStore {
    /** Reserva de quem não passa a preferência: o mesmo padrão dela, 2000. */
    private const val COVER_MAX_SIDE = 2000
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
    fun fileFor(context: Context, albumId: String): File =
        fileFor(context, albumId, "jpg")

    private fun fileFor(context: Context, albumId: String, extension: String): File {
        val dir = File(context.filesDir, DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, sha256(albumId) + "." + extension)
    }

    /** Apaga a capa de [albumId] em qualquer formato salvo (jpg antigo ou o original). */
    private fun deleteCoverFiles(context: Context, albumId: String, except: File? = null) {
        val dir = File(context.filesDir, DIR)
        val prefix = sha256(albumId) + "."
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith(prefix) && file != except) file.delete()
        }
    }

    /**
     * Copia [uri] para o arquivo do álbum, reduzida e recomprimida.
     * Devolve o `file://` dela, ou null se a imagem não puder ser lida.
     *
     * [maxSide] é o maior lado que a capa salva pode ter: a preferência
     * global (AppSettings.coverMaxSide, padrão 2000), escolhida na linha
     * "Resolução da capa" da tela de metadados entre 2000, 1000, 600 e 300.
     *
     * Com [preserveOriginal] a foto entra intacta: sem decodificar, sem reduzir
     * e sem recomprimir — o arquivo escolhido vira o arquivo da capa, na
     * extensão do formato dele. É o caminho da foto personalizada do álbum.
     */
    suspend fun import(
        context: Context,
        albumId: String,
        uri: Uri,
        maxSide: Int = COVER_MAX_SIDE,
        preserveOriginal: Boolean = false,
    ): String? =
        withContext(Dispatchers.IO) {
            if (preserveOriginal) return@withContext importPreserved(context, albumId, uri)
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
                deleteCoverFiles(context, albumId, except = part)
                if (!part.renameTo(dest)) return@withContext null
                "file://${dest.absolutePath}"
            } catch (e: Exception) {
                part.delete()
                null
            }
        }

    /** A foto personalizada do álbum, byte a byte: nada de escala, nada de JPEG. */
    private fun importPreserved(context: Context, albumId: String, uri: Uri): String? {
        val stream = BufferedInputStream(
            context.contentResolver.openInputStream(uri) ?: return null,
        )
        val header = ByteArray(12)
        var read = 0
        try {
            stream.mark(header.size)
            while (read < header.size) {
                val n = stream.read(header, read, header.size - read)
                if (n < 0) break
                read += n
            }
            val extension = sniffExtension(header, read)
                ?: mimeExtension(context, uri)
                ?: "jpg"
            stream.reset()
            val dest = fileFor(context, albumId, extension)
            val part = File(dest.parentFile, dest.name + ".part")
            try {
                val copied = stream.use { input ->
                    FileOutputStream(part).use { out -> input.copyTo(out) }
                }
                if (copied == 0L) {
                    part.delete()
                    return null
                }
                // A capa anterior pode estar em outro formato (.jpg das versoes
                // antigas): sem esta limpeza ela ficaria orfa para sempre.
                deleteCoverFiles(context, albumId, except = part)
                if (!part.renameTo(dest)) {
                    part.delete()
                    return null
                }
                return "file://${dest.absolutePath}"
            } catch (e: Exception) {
                part.delete()
                return null
            }
        } catch (e: Exception) {
            stream.close()
            return null
        }
    }

    /** O formato pelos primeiros bytes; null quando a assinatura nao diz. */
    private fun sniffExtension(header: ByteArray, read: Int): String? {
        fun ascii(offset: Int, text: String): Boolean {
            if (read < offset + text.length) return false
            return text.indices.all { header[offset + it] == text[it].code.toByte() }
        }
        return when {
            read >= 2 && header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() -> "jpg"
            ascii(0, "\u0089PNG") -> "png"
            ascii(0, "RIFF") && ascii(8, "WEBP") -> "webp"
            ascii(4, "ftyp") && ascii(8, "avif") -> "avif"
            ascii(4, "ftyp") && listOf(
                "heic", "heix", "hevc", "heim", "heis", "hevm", "hevs", "mif1", "msf1",
            ).any { ascii(8, it) } -> "heic"
            else -> null
        }
    }

    private fun mimeExtension(context: Context, uri: Uri): String? {
        val mime = context.contentResolver.getType(uri) ?: return null
        val extension = android.webkit.MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mime)?.lowercase() ?: return null
        return extension.takeIf { it.length in 1..5 && it.all { c -> c in 'a'..'z' || c in '0'..'9' } }
    }

    fun delete(context: Context, albumId: String) {
        deleteCoverFiles(context, albumId)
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

    /**
     * A capa já salva da faixa, encolhida para [maxSide] se ela passar
     * dele: baixar a resolução na folha e salvar sem foto nova reduz a
     * capa que já existe, em vez de a escolha só valer para a próxima.
     * Devolve o `file://` novo, ou null quando ela já cabe (nada a fazer,
     * sem recomprimir à toa) ou não pôde ser lida. Subir a resolução não
     * inventa detalhe: capa menor que o teto fica como está.
     */
    suspend fun shrinkTrackCover(
        context: Context,
        videoId: String,
        cover: String,
        maxSide: Int,
    ): String? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(cover)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
        }
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0 || longest <= maxSide) {
            null
        } else {
            importTrack(context, videoId, uri, maxSide)
        }
    }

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
