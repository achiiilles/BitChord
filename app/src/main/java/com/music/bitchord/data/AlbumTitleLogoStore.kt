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

    fun stage(context: Context, source: Uri): File {
        val directory = File(context.cacheDir, "album-title-logo-staging")
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Não foi possível criar a pasta temporária da logo.")
        }
        val temporary = File.createTempFile("album-logo-", ".tmp", directory)
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw IOException("Não foi possível abrir a imagem escolhida.")
            input.use { sourceStream ->
                temporary.outputStream().use { target -> sourceStream.copyTo(target) }
            }
            val bounds = android.graphics.BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            android.graphics.BitmapFactory.decodeFile(temporary.absolutePath, bounds)
            val extension = when (bounds.outMimeType?.lowercase()) {
                "image/png" -> ".png"
                "image/jpeg" -> ".jpg"
                "image/webp" -> ".webp"
                else -> throw IOException("Formato de imagem não compatível.")
            }
            val staged = File(directory, "${temporary.nameWithoutExtension}$extension")
            if (!temporary.renameTo(staged)) {
                temporary.copyTo(staged, overwrite = true)
                temporary.delete()
            }
            return staged
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    fun discardStaged(file: File) {
        file.delete()
    }

    /** Copia a seleção para dentro do app; a URI temporária não fica armazenada. */
    fun save(context: Context, browseId: String, source: Uri): File {
        val destination = fileFor(context, browseId)
        val directory = destination.parentFile
            ?: throw IOException("Pasta local do logo inválida.")
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Não foi possível criar a pasta local do logo.")
        }

        val suffix = System.nanoTime()
        val sourceTemp = File(directory, "${destination.name}.$suffix.source.tmp")
        val pngTemp = File(directory, "${destination.name}.$suffix.png.tmp")
        try {
            val stream = context.contentResolver.openInputStream(source)
                ?: throw IOException("Não foi possível abrir a imagem escolhida.")
            stream.use { input -> sourceTemp.outputStream().use { input.copyTo(it) } }

            val bounds = android.graphics.BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            android.graphics.BitmapFactory.decodeFile(sourceTemp.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IOException("Não foi possível ler a imagem escolhida.")
            }
            when (bounds.outMimeType) {
                "image/png" -> sourceTemp.copyTo(pngTemp, overwrite = true)
                "image/jpeg", "image/webp" -> {
                    // Reduz a cópia ao importar imagens muito grandes.
                    var sample = 1
                    val longest = maxOf(bounds.outWidth, bounds.outHeight)
                    while (longest / sample > 2048 && sample <= 1_073_741_823) {
                        sample *= 2
                    }
                    val options = android.graphics.BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                    }
                    val decoded = android.graphics.BitmapFactory.decodeFile(sourceTemp.absolutePath, options)
                        ?: throw IOException("Não foi possível decodificar a imagem escolhida.")
                    val orientation = if (bounds.outMimeType == "image/jpeg") {
                        try {
                            android.media.ExifInterface(sourceTemp.absolutePath).getAttributeInt(
                                android.media.ExifInterface.TAG_ORIENTATION,
                                android.media.ExifInterface.ORIENTATION_NORMAL,
                            )
                        } catch (_: IOException) {
                            android.media.ExifInterface.ORIENTATION_NORMAL
                        }
                    } else {
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    }
                    val matrix = android.graphics.Matrix()
                    when (orientation) {
                        android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
                        android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
                        android.media.ExifInterface.ORIENTATION_TRANSPOSE -> {
                            matrix.setRotate(90f)
                            matrix.postScale(-1f, 1f)
                        }
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
                        android.media.ExifInterface.ORIENTATION_TRANSVERSE -> {
                            matrix.setRotate(-90f)
                            matrix.postScale(-1f, 1f)
                        }
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
                    }
                    val oriented = if (matrix.isIdentity) decoded else {
                        android.graphics.Bitmap.createBitmap(
                            decoded, 0, 0, decoded.width, decoded.height, matrix, true,
                        )
                    }
                    try {
                        pngTemp.outputStream().use { output ->
                            if (!oriented.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                                throw IOException("Não foi possível converter a imagem em PNG.")
                            }
                        }
                    } finally {
                        if (oriented !== decoded) oriented.recycle()
                        decoded.recycle()
                    }
                }
                else -> throw IOException("Formato de imagem não compatível.")
            }

            // A cópia antiga só é substituída depois de a nova estar pronta.
            try {
                java.nio.file.Files.move(
                    pngTemp.toPath(), destination.toPath(),
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                java.nio.file.Files.move(
                    pngTemp.toPath(), destination.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                )
            }
            return destination
        } finally {
            sourceTemp.delete()
            pngTemp.delete()
        }
    }

    fun remove(context: Context, browseId: String): Boolean {
        val file = fileFor(context, browseId)
        return !file.exists() || file.delete()
    }
}
