package com.music.bitchord.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest

/** Guarda uma cópia privada e local do logo de cada álbum. */
object AlbumTitleLogoStore {
    private const val DIRECTORY = "album-title-logos"
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(),
        0x0D.toByte(), 0x0A.toByte(), 0x1A.toByte(), 0x0A.toByte(),
    )

    fun fileFor(context: Context, browseId: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(browseId.toByteArray(Charsets.UTF_8))
        val fileName = buildString(digest.size * 2 + 4) {
            digest.forEach { byte ->
                append("%02x".format(byte.toInt() and 0xff))
            }
            append(".png")
        }
        return File(File(context.filesDir, DIRECTORY), fileName)
    }

    fun uri(context: Context, browseId: String): Uri? {
        val file = fileFor(context, browseId)
        return file.takeIf { it.isFile && it.length() >= PNG_SIGNATURE.size }
            ?.let { Uri.fromFile(it) }
    }

    /** Copia a seleção para dentro do app; a URI temporária não fica armazenada. */
    fun save(context: Context, browseId: String, source: Uri): File {
        val mimeType = context.contentResolver.getType(source)?.substringBefore(';')?.trim()
        if (mimeType != null && !mimeType.equals("image/png", ignoreCase = true)) {
            throw IOException("A imagem escolhida não é PNG.")
        }

        val destination = fileFor(context, browseId)
        val directory = destination.parentFile
            ?: throw IOException("Pasta local do logo inválida.")
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Não foi possível criar a pasta local do logo.")
        }

        val temporary = File(directory, "${destination.name}.${System.nanoTime()}.tmp")
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw IOException("Não foi possível abrir a imagem escolhida.")
            input.use { sourceStream ->
                temporary.outputStream().use { destinationStream ->
                    sourceStream.copyTo(destinationStream)
                }
            }

            if (temporary.length() < PNG_SIGNATURE.size) {
                throw IOException("O arquivo escolhido não tem uma assinatura PNG válida.")
            }

            val header = ByteArray(PNG_SIGNATURE.size)
            FileInputStream(temporary).use { stream ->
                var totalRead = 0
                while (totalRead < header.size) {
                    val count = stream.read(header, totalRead, header.size - totalRead)
                    if (count < 0) break
                    totalRead += count
                }
                if (totalRead != header.size || !header.contentEquals(PNG_SIGNATURE)) {
                    throw IOException("O arquivo escolhido não tem uma assinatura PNG válida.")
                }
            }

            if (destination.exists() && !destination.delete()) {
                throw IOException("Não foi possível substituir o logo anterior.")
            }
            if (!temporary.renameTo(destination)) {
                temporary.copyTo(destination, overwrite = true)
                temporary.delete()
            }
            return destination
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    fun remove(context: Context, browseId: String): Boolean {
        val file = fileFor(context, browseId)
        return !file.exists() || file.delete()
    }
}
