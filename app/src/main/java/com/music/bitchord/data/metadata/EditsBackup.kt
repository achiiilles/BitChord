package com.music.bitchord.data.metadata

import android.content.Context
import android.net.Uri
import com.music.bitchord.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backup só das edições da biblioteca: as de álbum e de faixa (o JSON que a
 * camada de leitura aplica), as capas editadas e as linhas de arquivo local,
 * num .zip próprio que ele salva onde quiser e leva para outro aparelho.
 *
 * Separado de propósito de [com.music.bitchord.data.stats.Backup] e do
 * DriveBackup: aquele é "os dados do app" (preferências e escuta) e este é só a
 * biblioteca editada. Nenhum dos dois é chamado daqui e nada daqui encosta
 * neles.
 *
 * O áudio NÃO vai no pacote. O que vai é a linha (o caminho antigo fica como
 * texto, para ele saber qual arquivo reescolher na outra ponta).
 */
object EditsBackup {

    private const val FORMAT = "bitchord-library-edits"
    private const val FORMAT_VERSION = 1

    private const val ENTRY_MANIFEST = "manifest.json"
    private const val ENTRY_OVERRIDES = "overrides.json"
    private const val ENTRY_LOCAL = "local-tracks.json"
    private const val COVERS = "covers/"

    /** A versão do JSON de edições que este build sabe ler (MetadataEditStore). */
    private const val OVERRIDES_SCHEMA = 2

    /** Teto do que sai do zip para a memória. Um pacote real tem poucos MB. */
    private const val MAX_UNZIPPED = 200L * 1024 * 1024

    private val KNOWN = setOf(ENTRY_MANIFEST, ENTRY_OVERRIDES, ENTRY_LOCAL)

    enum class Mode { MERGE, REPLACE }

    data class Summary(
        val albums: Int,
        val tracks: Int,
        val local: Int,
        val covers: Int,
    )

    /** Nome sugerido, datado para dois exports não se atropelarem. */
    fun suggestedName(): String =
        "bitchord-edicoes-" + DateTimeFormatter.ofPattern("yyyy-MM-dd").format(
            Instant.now().atZone(ZoneId.systemDefault()),
        ) + ".zip"

    // ---- salvar ---------------------------------------------------------

    suspend fun exportTo(context: Context, target: Uri): Result<Summary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val snapshot = MetadataEditStore.load(MetadataEditStore.rawJson())
                val rows = LocalTrackStore.exportRows()
                val covers = coverFiles(snapshot, rows)
                if (snapshot.isEmpty && rows.isEmpty()) {
                    error("Não há nenhuma edição nem faixa local para salvar")
                }
                context.contentResolver.openOutputStream(target, "wt")?.use { out ->
                    writeZip(out, snapshot, rows, covers)
                } ?: error("Não consegui abrir o arquivo para escrever")
                Summary(snapshot.albums.size, snapshot.tracks.size, rows.size, covers.size)
            }
        }

    private fun writeZip(
        out: OutputStream,
        snapshot: MetadataSnapshot,
        rows: List<LocalTrack>,
        covers: List<File>,
    ) {
        ZipOutputStream(out.buffered()).use { zip ->
            val manifest = JSONObject()
                .put("format", FORMAT)
                .put("formatVersion", FORMAT_VERSION)
                .put("app", "bitchord")
                .put("appVersion", BuildConfig.VERSION_NAME)
                .put("exportedAt", Instant.now().toString())
                .put("albums", snapshot.albums.size)
                .put("tracks", snapshot.tracks.size)
                .put("localTracks", rows.size)
                .put("covers", covers.size)
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            MetadataEditStore.rawJson()?.let { raw ->
                zip.putNextEntry(ZipEntry(ENTRY_OVERRIDES))
                zip.write(raw.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            LocalTrackStore.rawJson()?.let { raw ->
                zip.putNextEntry(ZipEntry(ENTRY_LOCAL))
                zip.write(raw.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            covers.forEach { file ->
                zip.putNextEntry(ZipEntry(COVERS + file.name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** As capas editadas que o JSON menciona e que ainda existem no disco. */
    private fun coverFiles(snapshot: MetadataSnapshot, rows: List<LocalTrack>): List<File> {
        val paths = buildList {
            snapshot.albums.values.forEach { e -> addAll(listOfNotNull(e.cover, e.originalCover)) }
            snapshot.tracks.values.forEach { e -> addAll(listOfNotNull(e.cover, e.originalCover)) }
            rows.forEach { addAll(listOfNotNull(it.cover)) }
        }
        return paths
            .filter { it.startsWith("file://") }
            .map { File(Uri.parse(it).path.orEmpty()) }
            .filter { it.isFile }
            .distinctBy { it.name }
    }

    // ---- restaurar ------------------------------------------------------

    suspend fun importFrom(
        context: Context,
        source: Uri,
        mode: Mode,
    ): Result<Summary> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = context.contentResolver.openInputStream(source)?.use { readZip(it) }
                ?: error("Não consegui abrir o arquivo")

            // Tudo lido e conferido antes de tocar em qualquer coisa do aparelho.
            val overrides = parseOverrides(entries[ENTRY_OVERRIDES]?.toString(Charsets.UTF_8))
            val rows = parseRows(entries[ENTRY_LOCAL]?.toString(Charsets.UTF_8))
            val rebound = writeCovers(context, entries)

            MetadataEditStore.restore(overrides.rebind(rebound), replace = mode == Mode.REPLACE)
            LocalTrackStore.restore(rows.map { it.rebind(rebound) }, replace = mode == Mode.REPLACE)

            Summary(
                albums = overrides.albums.size,
                tracks = overrides.tracks.size,
                local = rows.size,
                covers = rebound.size,
            )
        }
    }

    private fun readZip(input: InputStream): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                val bytes = zip.readBytes()
                total += bytes.size
                require(total <= MAX_UNZIPPED) { "Esse pacote é grande demais" }
                if (entry.name in KNOWN || entry.name.startsWith(COVERS)) out[entry.name] = bytes
            }
        }
        val manifest = out[ENTRY_MANIFEST]?.toString(Charsets.UTF_8)
            ?: error("Esse arquivo não é um backup de edições do BitChord")
        val json = runCatching { JSONObject(manifest) }
            .getOrElse { error("Esse arquivo não é um backup de edições do BitChord") }
        require(json.optString("format") == FORMAT) {
            "Esse arquivo não é um backup de edições do BitChord"
        }
        require(json.optInt("formatVersion", 0) <= FORMAT_VERSION) {
            "Esse backup foi escrito por uma versão mais nova do BitChord"
        }
        return out
    }

    private fun parseOverrides(raw: String?): MetadataSnapshot {
        if (raw.isNullOrBlank()) return MetadataSnapshot()
        val json = runCatching { JSONObject(raw) }
            .getOrElse { error("As edições do pacote estão corrompidas") }
        require(json.optInt("version", 1) <= OVERRIDES_SCHEMA) {
            "As edições do pacote são de uma versão mais nova do BitChord"
        }
        return MetadataEditStore.load(raw)
    }

    private fun parseRows(raw: String?): List<LocalTrack> {
        if (raw.isNullOrBlank()) return emptyList()
        runCatching { JSONObject(raw) }
            .getOrElse { error("As faixas locais do pacote estão corrompidas") }
        return LocalTrackStore.load(raw)
    }

    /**
     * Grava as capas do pacote na pasta do app e devolve nome -> file:// novo.
     * Nome que não é nome de arquivo simples é ignorado (nada de ".." nem "/").
     */
    private fun writeCovers(context: Context, entries: Map<String, ByteArray>): Map<String, String> {
        val dir = File(context.filesDir, "metadata-artwork")
        if (!dir.exists()) dir.mkdirs()
        val rebound = HashMap<String, String>()
        entries.forEach { (name, bytes) ->
            if (!name.startsWith(COVERS)) return@forEach
            val fileName = name.removePrefix(COVERS)
            if (fileName.isBlank() || fileName.contains('/') || fileName.contains("..")) return@forEach
            val dest = File(dir, fileName)
            val part = File(dir, fileName + ".part")
            runCatching {
                part.writeBytes(bytes)
                if (dest.exists()) dest.delete()
                if (part.renameTo(dest)) rebound[fileName] = "file://" + dest.absolutePath
            }.onFailure { part.delete() }
        }
        return rebound
    }

    private fun String?.rebound(byName: Map<String, String>): String? {
        if (this == null || !startsWith("file://")) return this
        return byName[substringAfterLast('/')] ?: this
    }

    private fun MetadataSnapshot.rebind(byName: Map<String, String>) = MetadataSnapshot(
        albums = albums.mapValues { (_, e) ->
            e.copy(
                cover = e.cover.rebound(byName),
                originalCover = e.originalCover.rebound(byName),
            )
        },
        tracks = tracks.mapValues { (_, e) ->
            e.copy(
                cover = e.cover.rebound(byName),
                originalCover = e.originalCover.rebound(byName),
            )
        },
    )

    private fun LocalTrack.rebind(byName: Map<String, String>) =
        copy(cover = cover.rebound(byName))
}
