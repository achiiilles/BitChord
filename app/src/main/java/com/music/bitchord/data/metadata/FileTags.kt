package com.music.bitchord.data.metadata

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.download.FlacTagger
import com.music.bitchord.download.Mp3Tagger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

/**
 * Grava, dentro do arquivo, o que a tela mostra de uma faixa.
 *
 * Ate aqui o app so escrevia tags no arquivo que ele mesmo baixava, na hora
 * do download (ver MediaTagger). Isto aqui e a outra metade: escrever
 * quando o usuario pede, inclusive num arquivo que veio do celular dele.
 *
 * Tres decisoes que valem estarem escritas:
 *
 *  - o formato e lido dos primeiros bytes do arquivo, nunca da extensao. Um
 *    FLAC chamado .mp3 tocaria igual e receberia um ID3 na frente se a
 *    decisao fosse pelo nome;
 *  - M4A e recusado, nao tentado: o Mp4Tagger ACRESCENTA um udta/meta/ilst
 *    novo no fim do moov, e um arquivo que ja tem o seu continuaria com os
 *    valores antigos vencendo — a edicao nao apareceria. Trocar o bloco
 *    existente e outro trabalho, e nao entra neste passo;
 *  - FLAC de fora tambem e recusado: o FlacTagger reescreve o
 *    VORBIS_COMMENT inteiro, entao genero, ano e o que mais o app nao
 *    conhece sumiriam. Num FLAC baixado pelo app so existem os campos dele,
 *    e ai reescrever e exatamente o certo.
 */
object FileTags {

    /** O maior lado é a preferência global, a mesma do CoverStore. */
    private const val JPEG_QUALITY = 92

    /** O que vai ser gravado, ja resolvido. */
    class Values(
        val title: String?,
        val artists: String?,
        val album: String?,
        val number: Int?,
        /** A imagem crua; a reducao para JPEG acontece na gravacao. */
        val cover: ByteArray?,
    )

    /** Uma gravacao pedida, inteira: o que, e de onde a linha veio. */
    class Request(
        val uri: String,
        val values: Values,
        /** A linha do celular (#35), quando o arquivo entrou por ela. */
        val local: LocalTrack? = null,
        /** O arquivo e um download do proprio BitChord. */
        val appOwned: Boolean = false,
    )

    sealed interface Result {
        data class Written(val file: String, val summary: List<String>) : Result
        /** Falta o direito de pasta para escrever neste arquivo. */
        object NeedsFolder : Result
        data class Refused(val why: Why) : Result
    }

    enum class Why { unreadable, notAudio, m4a, wave, flacOutside, unrecognised, writeFailed }

    // ---- o que gravar ------------------------------------------------

    /**
     * De uma faixa do catalogo: o que a linha mostra, que ja e a edicao do
     * #36 por cima do que veio do YouTube.
     *
     * [position] e o numero que a tracklist desenha. Ele vence o
     * [Song.trackNumber] porque numa pagina de album o numero na tela e a
     * posicao, e e esse numero que ele vai procurar no arquivo.
     */
    fun valuesFor(song: Song, albumTitle: String?, position: Int?): Values = Values(
        title = song.title.takeIf { it.isNotBlank() },
        artists = song.artist.takeIf { it.isNotBlank() && !it.equals("Unknown Artist", true) },
        album = song.albumName ?: albumTitle,
        number = position ?: song.trackNumber,
        cover = coverBytes(song.thumbnailUrl),
    )

    /** De uma linha do celular (#35): o registro e a verdade. */
    fun valuesFor(row: LocalTrack, albumTitle: String?, displayedCover: String? = null): Values = Values(
        title = row.title.takeIf { it.isNotBlank() },
        artists = row.artistLine.takeIf { it.isNotBlank() },
        album = albumTitle,
        number = row.number,
        // Com a referência viva, a capa exibida é a do álbum: é ela que a
        // gravação explícita põe no arquivo (quando já está no aparelho;
        // remota continua fora, como sempre, e o APIC fica como está).
        // Nunca a própria escondida por baixo da referência.
        cover = coverBytes(if (row.useAlbumCover) displayedCover else row.cover),
    )

    /**
     * A capa que ja esta no aparelho, crua. Capa remota (http) nao e
     * baixada aqui: a gravacao nao faz rede. Se ele quer a capa dentro do
     * arquivo, ela esta a um toque no editor ("Escolher capa"), que a
     * transforma em arquivo do app — e ai ela esta aqui.
     */
    private fun coverBytes(url: String?): ByteArray? {
        if (url.isNullOrBlank() || !url.startsWith("file://")) return null
        val path = runCatching { Uri.parse(url).path }.getOrNull() ?: return null
        return runCatching { File(path).takeIf { it.isFile }?.readBytes() }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
    }

    // ---- a gravacao --------------------------------------------------

    suspend fun write(context: Context, request: Request): Result = withContext(Dispatchers.IO) {
        val target = Uri.parse(request.uri)
        val original = readAll(context, target)
            ?: return@withContext Result.Refused(Why.unreadable)
        val form = formOf(original)
        val cover = request.values.cover?.let(::jpeg)
        val tagged = when (form) {
            Form.Mp3 -> Mp3Tagger.tag(
                original,
                Mp3Tagger.Tags(
                    title = request.values.title,
                    artists = request.values.artists,
                    album = request.values.album,
                    trackNumber = request.values.number,
                    cover = cover,
                ),
            )
            Form.Flac -> {
                if (!request.appOwned) return@withContext Result.Refused(Why.flacOutside)
                FlacTagger.tag(
                    original,
                    request.values.title.orEmpty(),
                    request.values.artists.orEmpty(),
                    request.values.album,
                    null,
                    cover,
                    "image/jpeg",
                )
            }
            Form.M4a -> return@withContext Result.Refused(Why.m4a)
            Form.Wave -> return@withContext Result.Refused(Why.wave)
            Form.Unknown -> return@withContext Result.Refused(Why.notAudio)
        }
        // Mesma referencia significa "o escritor nao reconheceu o arquivo"
        // (a convencao dos tres escritores que ja existem) ou "nao havia o
        // que escrever". Gravar de novo as mesmas tags devolve bytes
        // iguais, e isso nao e erro: por isso a comparacao e por referencia
        // e nunca por conteudo.
        if (tagged == null || tagged === original) {
            return@withContext Result.Refused(Why.unrecognised)
        }

        when (writeAll(context, target, tagged)) {
            Write.Ok -> Result.Written(
                file = displayName(context, target),
                summary = summary(request.values, cover != null),
            )
            // A escrita pode ter ficado pela metade: devolve o arquivo ao
            // que era antes de dizer que nao deu.
            Write.Failed -> {
                writeAll(context, target, original)
                Result.Refused(Why.writeFailed)
            }
            Write.NoAccess -> Result.NeedsFolder
        }
    }

    /**
     * O nome que aparece no aviso. Sem nome — um provedor que nao responde —
     * fica o ultimo pedaco do caminho.
     */
    fun displayName(context: Context, uri: Uri): String {
        val queried = runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull()
        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: uri.toString()
    }

    // ---- onde escrever ----------------------------------------------

    private sealed interface Write {
        object Ok : Write
        /** O documento em si nao aceita escrita, e nao ha pasta para ele. */
        object NoAccess : Write
        object Failed : Write
    }

    private fun writeAll(context: Context, target: Uri, bytes: ByteArray): Write {
        if (target.scheme == "file") {
            val path = target.path ?: return Write.Failed
            return try {
                File(path).writeBytes(bytes)
                Write.Ok
            } catch (e: Exception) {
                Write.Failed
            }
        }
        // Direto no documento: e o caminho do arquivo que o proprio app
        // baixou (a linha do MediaStore e dele) e do documento que veio com
        // direito de escrita.
        direct(context, target, bytes)?.let { return it }
        // Sem direito no documento: a pasta que o usuario deu cobre os
        // arquivos dentro dela, e e por ela que a escrita passa — mesmo
        // arquivo, outro endereco.
        val tree = FolderGrants.treeFor(context, target) ?: return Write.NoAccess
        val document = FolderGrants.documentIn(context, tree, target) ?: return Write.NoAccess
        if (!FolderGrants.canWrite(context, document)) return Write.NoAccess
        return direct(context, document, bytes) ?: Write.Failed
    }

    private fun direct(context: Context, uri: Uri, bytes: ByteArray): Write? = try {
        val sink = context.contentResolver.openOutputStream(uri, "wt")
        if (sink == null) {
            Write.Failed
        } else {
            sink.use { it.write(bytes) }
            Write.Ok
        }
    } catch (e: SecurityException) {
        null
    } catch (e: Exception) {
        Write.Failed
    }

    private fun readAll(context: Context, uri: Uri): ByteArray? = try {
        if (uri.scheme == "file") {
            uri.path?.let { File(it).readBytes() }
        } else {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }
    } catch (e: Exception) {
        null
    }

    // ---- a copia para dentro do app ---------------------------------

    class Copy(val uri: String, val path: String, val name: String)

    /**
     * Traz o arquivo para dentro do app, quando a pasta nao foi dada ou o
     * arquivo esta fora dela. E o unico caminho em que o original no celular
     * nao e tocado: ele e lido, copiado, e a linha passa a apontar para a
     * copia.
     */
    suspend fun copyIn(context: Context, uri: String): Copy? = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        val folder = File(context.filesDir, "local-media").apply { mkdirs() }
        val name = displayName(context, source)
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .ifBlank { "audio" }
        val target = uniqueFile(folder, name)
        try {
            val input = context.contentResolver.openInputStream(source) ?: return@withContext null
            input.use { from -> target.outputStream().use { to -> from.copyTo(to) } }
            Copy(Uri.fromFile(target).toString(), target.absolutePath, target.name)
        } catch (e: Exception) {
            target.delete()
            null
        }
    }

    private fun uniqueFile(folder: File, name: String): File {
        var target = File(folder, name)
        if (!target.exists()) return target
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 2
        while (target.exists() && n < 100) {
            target = File(folder, "$base-$n$ext")
            n++
        }
        return target
    }

    // ---- formato, capa e resumo -------------------------------------

    private enum class Form { Mp3, Flac, M4a, Wave, Unknown }

    private fun formOf(bytes: ByteArray): Form {
        if (bytes.size < 12) return Form.Unknown
        fun at(i: Int) = bytes[i].toInt() and 0xFF
        return when {
            at(0) == 0x49 && at(1) == 0x44 && at(2) == 0x33 -> Form.Mp3      // "ID3"
            at(0) == 0xFF && (at(1) and 0xE0) == 0xE0 -> Form.Mp3            // quadro MPEG
            at(0) == 0x66 && at(1) == 0x4C && at(2) == 0x61 && at(3) == 0x43 -> Form.Flac
            at(4) == 0x66 && at(5) == 0x74 && at(6) == 0x79 && at(7) == 0x70 -> Form.M4a
            at(0) == 0x52 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x46 -> Form.Wave
            else -> Form.Unknown
        }
    }

    /**
     * Sempre decodifica e recomprime, mesmo que a imagem ja venha do
     * CoverStore: e o que garante que uma capa em PNG, ou uma embutida de
     * 3000 px vinda de outro app, entre como JPEG no tamanho certo em vez de
     * inchar o arquivo.
     */
    private fun jpeg(raw: ByteArray): ByteArray? = runCatching {
        val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@runCatching null
        val coverMaxSide = AppSettings.coverMaxSide.value
        val longest = max(bitmap.width, bitmap.height)
        val scaled = if (longest <= coverMaxSide) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width.toFloat() * coverMaxSide / longest).toInt().coerceAtLeast(1),
                (bitmap.height.toFloat() * coverMaxSide / longest).toInt().coerceAtLeast(1),
                true,
            )
        }
        ByteArrayOutputStream()
            .also { scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            .toByteArray()
    }.getOrNull()

    private fun summary(values: Values, hasCover: Boolean): List<String> = buildList {
        if (!values.title.isNullOrBlank()) add("titulo")
        if (!values.artists.isNullOrBlank()) add("artistas")
        if (!values.album.isNullOrBlank()) add("album")
        values.number?.let { add("numero $it") }
        if (hasCover) add("capa")
    }
}
