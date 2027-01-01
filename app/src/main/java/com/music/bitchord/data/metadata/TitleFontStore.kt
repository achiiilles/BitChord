package com.music.bitchord.data.metadata

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Uma fonte importada pelo usuário para o título do álbum.
 *
 * [id] é estável e derivado do conteúdo do arquivo ("imported:" + hash):
 * importar o mesmo arquivo duas vezes cai na mesma fonte, e o álbum guarda
 * só o id em [AlbumEdit.fontFamily]. [familyName] é o nome lido da tabela
 * name do arquivo, não o nome do arquivo escolhido. Fonte variável guarda o
 * intervalo do eixo wght; fonte estática guarda o peso dela em
 * [defaultWeight] e min == max == esse peso.
 */
data class ImportedTitleFont(
    val id: String,
    val familyName: String,
    val fileName: String,
    val weightMin: Int,
    val weightMax: Int,
    val defaultWeight: Int,
    val variable: Boolean,
)

/**
 * As fontes do título do álbum em disco: as embutidas do editor e as
 * importadas pelo usuário, todas em `filesDir/title-fonts/`.
 *
 * As embutidas viajam nos assets codificadas em base64 (texto) e são
 * materializadas uma vez aqui: o Compose carrega fonte de arquivo
 * ([androidx.compose.ui.text.font.Font] com File), e é esse arquivo que
 * também recebe o eixo de peso das fontes variáveis. As licenças OFL de
 * cada uma ficam ao lado, em `assets/title-fonts/licenses/`.
 *
 * Uma fonte importada que some (removida, backup restaurado em outro
 * aparelho) não quebra álbum nenhum: quem resolve o título cai na fonte
 * padrão quando o id não tem arquivo aqui.
 */
object TitleFontStore {
    private const val DIR = "title-fonts"
    private const val ASSET_DIR = "title-fonts"
    private const val PREF_NAME = "bitchord_title_fonts"
    private const val KEY_IMPORTED = "imported_json"
    private const val MAX_FONT_BYTES = 32 * 1024 * 1024

    /** As embutidas: id do catálogo e tamanho do arquivo decodificado. */
    private val BUNDLED = listOf(
        "space-grotesk" to 56696,
        "syne" to 71064,
        "nunito" to 89220,
        "fraunces" to 83192,
        "archivo-condensed" to 107876,
        "caveat" to 98104,
        "jetbrains-mono" to 51016,
        "bodoni-moda" to 58608,
        "anton" to 23452,
        "orbitron" to 24888,
        "unbounded" to 129452,
        "pacifico" to 47136,
        "pirata-one" to 44996,
        "silkscreen" to 12476,
        "rokkitt" to 72748,
        "permanent-marker" to 71076,
        "cinzel" to 112200,
        "limelight" to 49744,
        "bungee" to 82384,
        "alfa-slab" to 32056,
        "audiowide" to 43684,
        "great-vibes" to 87684,
        "creepster" to 59016,
        "rye" to 79476,
        "stardos" to 27512,
        "italiana" to 26708,
        "righteous" to 37392,
        "shrikhand" to 46828,
    )

    private lateinit var appContext: Context
    private val importedState = MutableStateFlow<List<ImportedTitleFont>>(emptyList())

    /** As importadas, na ordem em que entraram. A aba FONTES observa isto. */
    val imported: StateFlow<List<ImportedTitleFont>> = importedState

    /**
     * Lê o registro das importadas e materializa as embutidas que faltam.
     * Uma vez, no início do processo, antes da UI: a página do álbum
     * resolve o título salvo sem precisar de Context.
     */
    fun init(context: Context) {
        if (this::appContext.isInitialized) return
        appContext = context.applicationContext
        importedState.value = loadRegistry()
        extractBundled()
    }

    private fun dir(): File = File(appContext.filesDir, DIR).apply { mkdirs() }

    /** O arquivo da fonte embutida [id], ou null se ela não materializou. */
    fun bundledFile(id: String): File? {
        if (!this::appContext.isInitialized) return null
        return File(dir(), "bundled-$id.ttf").takeIf { it.isFile && it.length() > 0 }
    }

    /** A importada [id] registrada, ou null. */
    fun importedFont(id: String?): ImportedTitleFont? =
        importedState.value.firstOrNull { it.id == id }

    /** O arquivo da importada [id], ou null se ela não existe mais. */
    fun importedFile(id: String?): File? {
        if (!this::appContext.isInitialized) return null
        val font = importedFont(id) ?: return null
        return File(dir(), font.fileName).takeIf { it.isFile && it.length() > 0 }
    }

    private fun extractBundled() {
        BUNDLED.forEach { (id, size) ->
            val target = File(dir(), "bundled-$id.ttf")
            if (target.isFile && target.length() == size.toLong()) return@forEach
            runCatching {
                val encoded = appContext.assets.open("$ASSET_DIR/$id.b64")
                    .bufferedReader().use { it.readText() }
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                if (bytes.size == size) {
                    val temp = File(dir(), "bundled-$id.tmp")
                    temp.writeBytes(bytes)
                    if (!temp.renameTo(target)) {
                        target.writeBytes(bytes)
                        temp.delete()
                    }
                }
            }
        }
    }

    /**
     * Importa o arquivo escolhido: copia para o armazenamento do app, lê o
     * nome da família e o eixo de peso dele e registra. Arquivo que não é
     * fonte sfnt utilizável (TTF, OTF ou TTC) devolve falha sem tocar no
     * que já existe. WOFF/WOFF2 o Android não carrega como Typeface, então
     * caem no mesmo erro claro.
     *
     * Importa cooperando com o cancelamento: cancelar pelo chip do
     * editor não deixa arquivo nem registro para trás, e o
     * [CancellationException] sobe como cancelamento — nunca vira
     * "arquivo inválido" no alerta.
     */
    suspend fun importFont(context: Context, uri: Uri): Result<ImportedTitleFont> {
        init(context)
        return try {
            Result.success(importFontChecked(context, uri))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            Result.failure(failure)
        }
    }

    private suspend fun importFontChecked(
        context: Context,
        uri: Uri,
    ): ImportedTitleFont {
        return run {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(MAX_FONT_BYTES + 1)
                var total = 0
                while (total < buffer.size) {
                    val read = input.read(buffer, total, buffer.size - total)
                    if (read < 0) break
                    total += read
                }
                if (total > MAX_FONT_BYTES) error("font file too large")
                buffer.copyOf(total)
            } ?: error("font file unreadable")
            currentCoroutineContext().ensureActive()
            val parsed = parseFont(bytes) ?: error("not a usable font")
            currentCoroutineContext().ensureActive()
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
                .take(24)
            val id = "imported:$hash"
            importedFont(id)?.let { existing ->
                if (importedFile(id) != null) return existing
            }
            val fileName = "$hash.${parsed.extension}"
            val target = File(dir(), fileName)
            target.writeBytes(bytes)
            try {
                currentCoroutineContext().ensureActive()
                // O parser garante a estrutura; quem garante que o Android
                // desenha com ela é o próprio Typeface.
                val typeface = runCatching { Typeface.createFromFile(target) }.getOrNull()
                if (typeface == null) {
                    target.delete()
                    error("not a usable font")
                }
                val font = ImportedTitleFont(
                    id = id,
                    familyName = parsed.familyName,
                    fileName = fileName,
                    weightMin = parsed.weightMin,
                    weightMax = parsed.weightMax,
                    defaultWeight = parsed.defaultWeight,
                    variable = parsed.variable,
                )
                currentCoroutineContext().ensureActive()
                val next = importedState.value.filter { it.id != id } + font
                importedState.value = next
                saveRegistry(next)
                font
            } catch (cancelled: CancellationException) {
                // Cancelou depois de gravar e antes de registrar:
                // o arquivo não fica órfão no disco.
                if (importedFont(id) == null) target.delete()
                throw cancelled
            }
        }
    }

    /**
     * Remove a importada [id]: o arquivo some, o registro some e todo álbum
     * que apontava para ela volta à fonte padrão no disco, sem esperar o
     * editor abrir. A resolução do título também cai no padrão sozinha,
     * para id órfão vindo de backup.
     */
    fun removeFont(id: String) {
        if (!this::appContext.isInitialized) return
        val font = importedFont(id) ?: return
        File(dir(), font.fileName).delete()
        val next = importedState.value.filter { it.id != id }
        importedState.value = next
        saveRegistry(next)
        MetadataEditStore.scrubTitleFont(id)
    }

    private fun loadRegistry(): List<ImportedTitleFont> {
        val raw = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_IMPORTED, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val fileName = o.optString("file")
                    if (id.isEmpty() || fileName.isEmpty()) continue
                    add(
                        ImportedTitleFont(
                            id = id,
                            familyName = o.optString("name").ifEmpty { id },
                            fileName = fileName,
                            weightMin = o.optInt("min", 400),
                            weightMax = o.optInt("max", 400),
                            defaultWeight = o.optInt("weight", 400),
                            variable = o.optBoolean("variable", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveRegistry(fonts: List<ImportedTitleFont>) {
        val array = JSONArray()
        fonts.forEach { font ->
            array.put(
                JSONObject()
                    .put("id", font.id)
                    .put("name", font.familyName)
                    .put("file", font.fileName)
                    .put("min", font.weightMin)
                    .put("max", font.weightMax)
                    .put("weight", font.defaultWeight)
                    .put("variable", font.variable),
            )
        }
        appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_IMPORTED, array.toString())
            .commit()
    }

    private class ParsedFont(
        val familyName: String,
        val extension: String,
        val weightMin: Int,
        val weightMax: Int,
        val defaultWeight: Int,
        val variable: Boolean,
    )

    /**
     * Lê o mínimo de um sfnt para importar sem chute: magia, tabelas
     * essenciais, nome da família (name ID 16, senão 1), eixo wght do fvar
     * quando variável e usWeightClass do OS/2 quando estática. Qualquer
     * leitura fora do arquivo devolve null.
     */
    private fun parseFont(bytes: ByteArray): ParsedFont? {
        if (bytes.size < 12) return null
        fun u16(at: Int): Int? =
            if (at < 0 || at + 2 > bytes.size) null
            else ((bytes[at].toInt() and 0xFF) shl 8) or (bytes[at + 1].toInt() and 0xFF)
        fun u32(at: Int): Long? =
            if (at < 0 || at + 4 > bytes.size) null
            else ((bytes[at].toLong() and 0xFF) shl 24) or
                ((bytes[at + 1].toLong() and 0xFF) shl 16) or
                ((bytes[at + 2].toLong() and 0xFF) shl 8) or
                (bytes[at + 3].toLong() and 0xFF)
        fun tag(at: Int): String? =
            if (at < 0 || at + 4 > bytes.size) null
            else String(bytes, at, 4, Charsets.US_ASCII)
        fun fixed(at: Int): Float? = u32(at)?.let { it.toInt() / 65536f }

        var base = 0
        var extension = "ttf"
        when (tag(0)) {
            "OTTO" -> extension = "otf"
            "true", "typ1" -> extension = "ttf"
            "ttcf" -> {
                extension = "ttc"
                val count = u32(8) ?: return null
                if (count < 1) return null
                base = (u32(12) ?: return null).toInt()
            }
            else -> {
                if (u32(0) != 0x00010000L) return null
            }
        }
        val numTables = u16(base + 4) ?: return null
        if (numTables < 1 || numTables > 512) return null
        val tables = HashMap<String, Pair<Int, Int>>()
        for (i in 0 until numTables) {
            val record = base + 12 + i * 16
            val name = tag(record) ?: return null
            val offset = (u32(record + 8) ?: return null).toInt()
            val length = (u32(record + 12) ?: return null).toInt()
            if (offset < 0 || length < 0 || offset + length > bytes.size) return null
            tables[name] = offset to length
        }
        // Sem cmap/head/maxp/hhea/name não há fonte desenhável aqui.
        for (essential in listOf("cmap", "head", "maxp", "hhea", "name")) {
            if (essential !in tables) return null
        }

        val familyName = readFamilyName(bytes, tables.getValue("name")) ?: return null

        var weightMin = 400
        var weightMax = 400
        var defaultWeight = 400
        var variable = false
        tables["OS/2"]?.let { (offset, _) ->
            u16(offset + 4)?.takeIf { it in 1..1000 }?.let { weight ->
                weightMin = weight
                weightMax = weight
                defaultWeight = weight
            }
        }
        tables["fvar"]?.let { (offset, _) ->
            val axesAt = u16(offset + 4) ?: 0
            val axisCount = u16(offset + 8) ?: 0
            val axisSize = u16(offset + 10) ?: 0
            if (axesAt > 0 && axisCount in 1..64 && axisSize >= 20) {
                for (i in 0 until axisCount) {
                    val axis = offset + axesAt + i * axisSize
                    if (tag(axis) != "wght") continue
                    val min = fixed(axis + 4)?.toInt() ?: continue
                    val def = fixed(axis + 8)?.toInt() ?: continue
                    val max = fixed(axis + 12)?.toInt() ?: continue
                    if (min in 1..1000 && max in min..1000) {
                        weightMin = min
                        weightMax = max
                        defaultWeight = def.coerceIn(min, max)
                        variable = max > min
                    }
                }
            }
        }
        return ParsedFont(
            familyName = familyName,
            extension = extension,
            weightMin = weightMin,
            weightMax = weightMax,
            defaultWeight = defaultWeight,
            variable = variable,
        )
    }

    /**
     * O nome da família da tabela name: ID 16 (família tipográfica) vence o
     * 1 (família legada, que às vezes carrega o peso junto). Registro
     * Windows UTF-16BE primeiro; Mac como reserva.
     */
    private fun readFamilyName(bytes: ByteArray, table: Pair<Int, Int>): String? {
        val (offset, length) = table
        fun u16(at: Int): Int? =
            if (at < offset || at + 2 > offset + length || at + 2 > bytes.size) null
            else ((bytes[at].toInt() and 0xFF) shl 8) or (bytes[at + 1].toInt() and 0xFF)
        val count = u16(offset + 2) ?: return null
        val storage = u16(offset + 4) ?: return null
        var best: Pair<Int, String>? = null
        for (i in 0 until count) {
            val record = offset + 6 + i * 12
            val platform = u16(record) ?: continue
            val encoding = u16(record + 2) ?: continue
            val nameId = u16(record + 6) ?: continue
            if (nameId != 16 && nameId != 1) continue
            val size = u16(record + 8) ?: continue
            val at = offset + storage + (u16(record + 10) ?: continue)
            if (size <= 0 || at < 0 || at + size > bytes.size) continue
            val text = when {
                platform == 3 || platform == 0 ->
                    String(bytes, at, size, Charsets.UTF_16BE)
                platform == 1 && encoding == 0 ->
                    String(bytes, at, size, Charsets.ISO_8859_1)
                else -> continue
            }.trim().trimEnd('\u0000').trim()
            if (text.isEmpty()) continue
            // ID 16 e Windows valem mais; o primeiro nesse nível fica.
            val score = (if (nameId == 16) 2 else 0) + (if (platform == 3) 1 else 0)
            if (best == null || score > best.first) best = score to text
        }
        return best?.second?.take(64)
    }
}
