package com.music.bitchord.download

import java.io.ByteArrayOutputStream

/**
 * Escreve titulo, artistas, album, numero e capa dentro de um MP3, no
 * molde do [FlacTagger]: sem biblioteca, sem dependencia nova, e
 * devolvendo null quando nao ha o que escrever ou quando o arquivo nao
 * tem uma forma que este codigo reconheca — quem chama trata null como
 * "nao toque no arquivo".
 *
 * O formato: tres bytes "ID3", versao, flags, quatro bytes de tamanho, e
 * uma fila de quadros; depois deles os quadros de audio do MPEG, que sao
 * copiados byte por byte. Como o bloco de tags muda de tamanho, o
 * arquivo inteiro e reescrito — nao ha como crescer no lugar.
 *
 * So a versao que o arquivo ja usa e reescrita (2.3 ou 2.4). Bloco com
 * unsynchronisation, cabecalho estendido ou ID3v2.2 e recusado.
 */
object Mp3Tagger {

    /** O que vai ser gravado. Campo nulo e campo que nao se mexe. */
    class Tags(
        val title: String? = null,
        val artists: String? = null,
        val album: String? = null,
        val trackNumber: Int? = null,
        /** JPEG ja reduzido — ver FileTags.jpeg. */
        val cover: ByteArray? = null,
    )

    /** A versao usada quando o arquivo nao tem tag nenhuma. */
    private const val VERSION_WRITTEN = 3

    private const val HEADER = 10
    private const val V1_SIZE = 128
    private const val V1_FIELD = 30

    fun tag(bytes: ByteArray, tags: Tags): ByteArray? = runCatching {
        val head = readHead(bytes) ?: return@runCatching null
        val tagged = head as? Head.Tag
        val major = tagged?.major ?: VERSION_WRITTEN
        val audioStart = tagged?.audioStart ?: 0
        // Sem sincronismo de quadro MPEG onde o bloco de tags termina, isso
        // nao e um MP3 — e o teste que impede gravar ID3 na frente de um
        // FLAC renomeado.
        if (!looksLikeMpegFrame(bytes, audioStart)) return@runCatching null

        val drop = buildSet {
            if (tags.title != null) add("TIT2")
            if (tags.artists != null) add("TPE1")
            if (tags.album != null) add("TALB")
            if (tags.trackNumber != null) add("TRCK")
            if (tags.cover != null) add("APIC")
        }

        val frames = ByteArrayOutputStream()
        tagged?.frames?.forEach { if (it.id !in drop) frames.write(it.bytes) }
        tags.title?.takeIf { it.isNotBlank() }
            ?.let { frames.write(textFrame(major, "TIT2", it)) }
        tags.artists?.takeIf { it.isNotBlank() }
            ?.let { frames.write(textFrame(major, "TPE1", it)) }
        tags.album?.takeIf { it.isNotBlank() }
            ?.let { frames.write(textFrame(major, "TALB", it)) }
        tags.trackNumber?.let { frames.write(textFrame(major, "TRCK", it.toString())) }
        tags.cover?.takeIf { it.isNotEmpty() }
            ?.let { frames.write(pictureFrame(major, it)) }

        val body = frames.toByteArray()
        if (body.isEmpty()) return@runCatching null

        val out = ByteArray(HEADER + body.size + (bytes.size - audioStart))
        out[0] = 'I'.code.toByte()
        out[1] = 'D'.code.toByte()
        out[2] = '3'.code.toByte()
        out[3] = major.toByte()
        // Revisao .0 nas duas versoes, e flags zero: sem unsynchronisation,
        // sem cabecalho estendido, sem footer.
        out[4] = 0
        out[5] = 0
        writeSyncsafe(out, 6, body.size)
        body.copyInto(out, HEADER)
        bytes.copyInto(out, HEADER + body.size, audioStart, bytes.size)
        patchV1(out, tags)
        out
    }.getOrNull()

    // ---- leitura do bloco que ja existe ------------------------------

    private class Frame(val id: String, val bytes: ByteArray)

    private sealed interface Head {
        object None : Head
        class Tag(val major: Int, val frames: List<Frame>, val audioStart: Int) : Head
    }

    private fun readHead(bytes: ByteArray): Head? {
        if (bytes.size < HEADER ||
            bytes[0] != 'I'.code.toByte() ||
            bytes[1] != 'D'.code.toByte() ||
            bytes[2] != '3'.code.toByte()
        ) {
            return Head.None
        }
        val major = bytes[3].toInt() and 0xFF
        val flags = bytes[5].toInt() and 0xFF
        // v2.2 tem cabecalho de quadro de seis bytes e nomes de tres letras:
        // converter nao vale o risco. Unsynchronisation (0x80) e cabecalho
        // estendido (0x40) mudam a leitura dos quadros. Nos tres casos a
        // resposta e nao escrever.
        if (major != 3 && major != 4) return null
        if ((flags and 0x80) != 0 || (flags and 0x40) != 0) return null
        val size = readSyncsafe(bytes, 6) ?: return null
        val footer = if (major == 4 && (flags and 0x10) != 0) HEADER else 0
        val audioStart = HEADER + size + footer
        if (audioStart > bytes.size) return null
        return Head.Tag(major, readFrames(bytes, HEADER, HEADER + size, major), audioStart)
    }

    /** Os quadros crus, com o cabecalho de 10 bytes de cada um. */
    private fun readFrames(bytes: ByteArray, from: Int, to: Int, major: Int): List<Frame> {
        val out = mutableListOf<Frame>()
        var at = from
        while (at + HEADER <= to) {
            // Padding: o resto do bloco e zero ate o fim.
            if (bytes[at] == 0.toByte()) break
            val id = String(bytes, at, 4, Charsets.US_ASCII)
            if (!id.all { it in 'A'..'Z' || it in '0'..'9' }) break
            val size = if (major >= 4) {
                readSyncsafe(bytes, at + 4) ?: break
            } else {
                ((bytes[at + 4].toInt() and 0xFF) shl 24) or
                    ((bytes[at + 5].toInt() and 0xFF) shl 16) or
                    ((bytes[at + 6].toInt() and 0xFF) shl 8) or
                    (bytes[at + 7].toInt() and 0xFF)
            }
            if (size <= 0 || at + HEADER + size > to) break
            out += Frame(id, bytes.copyOfRange(at, at + HEADER + size))
            at += HEADER + size
        }
        return out
    }

    // ---- quadros novos ----------------------------------------------

    private fun textFrame(major: Int, id: String, value: String): ByteArray {
        // A 2.3 nao conhece UTF-8: so Latin-1 e UTF-16. O texto vai em
        // UTF-16 com BOM nas duas versoes, que e o que todo leitor aceita;
        // a 2.4 usa UTF-8, que e menor e o que o proprio padrao recomenda.
        val payload = if (major >= 4) {
            byteArrayOf(3) + value.toByteArray(Charsets.UTF_8)
        } else {
            byteArrayOf(1, 0xFF.toByte(), 0xFE.toByte()) +
                value.toByteArray(Charsets.UTF_16LE)
        }
        return frame(id, payload, syncsafe = major >= 4)
    }

    private fun pictureFrame(major: Int, jpeg: ByteArray): ByteArray {
        val mime = "image/jpeg".toByteArray(Charsets.US_ASCII)
        val out = ByteArrayOutputStream(1 + mime.size + 1 + 1 + 1 + jpeg.size)
        out.write(0x00)      // Latin-1: mime e descricao sao texto ASCII
        out.write(mime)
        out.write(0x00)
        out.write(0x03)      // capa da frente
        out.write(0x00)      // descricao vazia: o tipo ja diz o que e
        out.write(jpeg)
        return frame("APIC", out.toByteArray(), syncsafe = major >= 4)
    }

    private fun frame(id: String, payload: ByteArray, syncsafe: Boolean): ByteArray {
        val out = ByteArray(HEADER + payload.size)
        id.toByteArray(Charsets.US_ASCII).copyInto(out, 0)
        if (syncsafe) {
            // Na 2.4 o tamanho do quadro tambem e "syncsafe", sete bits por
            // byte. Na 2.3 e um inteiro de 32 bits comum.
            out[4] = ((payload.size ushr 21) and 0x7F).toByte()
            out[5] = ((payload.size ushr 14) and 0x7F).toByte()
            out[6] = ((payload.size ushr 7) and 0x7F).toByte()
            out[7] = (payload.size and 0x7F).toByte()
        } else {
            out[4] = ((payload.size ushr 24) and 0xFF).toByte()
            out[5] = ((payload.size ushr 16) and 0xFF).toByte()
            out[6] = ((payload.size ushr 8) and 0xFF).toByte()
            out[7] = (payload.size and 0xFF).toByte()
        }
        // Flags do quadro: zero nos dois bytes, que e o "sem compressao,
        // sem criptografia, sem grupo de identidade".
        payload.copyInto(out, HEADER)
        return out
    }

    // ---- o ID3v1 do fim ---------------------------------------------

    /**
     * O bloco de 128 bytes que alguns arquivos tem no fim. Ele nunca e
     * criado aqui — so corrigido quando ja existe, senao o mesmo arquivo
     * diria o titulo antigo para os leitores que leem v1 e o novo para os
     * que leem v2.
     */
    private fun patchV1(out: ByteArray, tags: Tags) {
        val at = out.size - V1_SIZE
        if (at <= 0) return
        if (out[at] != 'T'.code.toByte() ||
            out[at + 1] != 'A'.code.toByte() ||
            out[at + 2] != 'G'.code.toByte()
        ) {
            return
        }
        tags.title?.let { writeLatin(out, at + 3, V1_FIELD, it) }
        tags.artists?.let { writeLatin(out, at + 33, V1_FIELD, it) }
        tags.album?.let { writeLatin(out, at + 63, V1_FIELD, it) }
        // v1.1 guarda a faixa em dois bytes do campo de comentario: o
        // primeiro zerado e o segundo com o numero.
        tags.trackNumber?.let { number ->
            if (out[at + 125] == 0.toByte()) out[at + 126] = number.coerceIn(1, 255).toByte()
        }
    }

    private fun writeLatin(out: ByteArray, at: Int, size: Int, value: String) {
        for (i in 0 until size) out[at + i] = 0
        val bytes = value.toByteArray(Charsets.ISO_8859_1)
        bytes.copyInto(out, at, 0, minOf(bytes.size, size))
    }

    // ---- utilidades -------------------------------------------------

    private fun readSyncsafe(bytes: ByteArray, at: Int): Int? {
        if (at + 4 > bytes.size) return null
        var value = 0
        for (i in 0 until 4) {
            val b = bytes[at + i].toInt() and 0xFF
            // Bit alto ligado num campo syncsafe e um bloco que este codigo
            // nao sabe ler.
            if ((b and 0x80) != 0) return null
            value = (value shl 7) or b
        }
        return value
    }

    private fun writeSyncsafe(out: ByteArray, at: Int, value: Int) {
        out[at] = ((value ushr 21) and 0x7F).toByte()
        out[at + 1] = ((value ushr 14) and 0x7F).toByte()
        out[at + 2] = ((value ushr 7) and 0x7F).toByte()
        out[at + 3] = (value and 0x7F).toByte()
    }

    /**
     * O primeiro sincronismo de quadro MPEG a partir de [from]. Onze bits de
     * sincronismo, versao e camada diferentes de "reservada", bitrate e
     * taxa de amostragem diferentes de "invalido".
     */
    private fun looksLikeMpegFrame(bytes: ByteArray, from: Int): Boolean {
        var at = from
        val limit = minOf(bytes.size - 4, from + 4096)
        while (at <= limit) {
            val b1 = bytes[at + 1].toInt() and 0xFF
            val b2 = bytes[at + 2].toInt() and 0xFF
            if (bytes[at] == 0xFF.toByte() &&
                (b1 and 0xE0) == 0xE0 &&
                ((b1 ushr 3) and 0x03) != 0x01 &&
                ((b1 ushr 1) and 0x03) != 0x00 &&
                (b2 and 0xF0) != 0xF0 &&
                (b2 and 0x0C) != 0x0C
            ) {
                return true
            }
            at++
        }
        return false
    }
}
