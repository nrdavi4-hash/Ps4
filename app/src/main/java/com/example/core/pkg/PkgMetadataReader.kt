package com.example.core.pkg

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.BufferedInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * Leitor binário de metadados para arquivos .pkg (PS4/CNT e PS3/PKG).
 * Lê apenas os blocos iniciais via ContentResolver (sem carregar GBs em RAM)
 * e tenta extrair uma tabela PARAM.SFO embutida caso esteja não-criptografada.
 */
class PkgMetadataReader(
    private val context: Context,
    private val coverArtExtractor: CoverArtExtractor = CoverArtExtractor(context)
) {

    companion object {
        private const val HEADER_SAMPLE_BYTES = 16 * 1024 // 16 KB iniciais para cabeçalho e busca rápida de SFO
        private const val SFO_SCAN_WINDOW_BYTES = 256 * 1024 // Janela limitada (256 KB) para evitar uso excessivo de RAM
        private const val HEX_DUMP_BYTES = 64

        private val TITLE_ID_REGEX = Regex("([A-Z]{4}\\d{5})")
        private val CONTENT_ID_REGEX = Regex("[A-Z]{2}\\d{4}-[A-Z]{4}\\d{5}_\\d{2}-[A-Z0-9]{16}")
    }

    fun readMetadata(
        uri: Uri,
        fileNameFallback: String? = null,
        folderPath: String = "",
        sizeFallback: Long = -1L,
        lastModifiedFallback: Long = 0L
    ): PkgMetadata {
        val docInfo = queryDocumentInfo(uri)
        val fileName = fileNameFallback?.takeIf { it.isNotBlank() }
            ?: docInfo.displayName
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "pacote.pkg"
        val fileSize = when {
            docInfo.size > 0L -> docInfo.size
            sizeFallback > 0L -> sizeFallback
            else -> 0L
        }
        val lastModified = if (docInfo.lastModified > 0L) docInfo.lastModified else lastModifiedFallback

        return try {
            context.contentResolver.openInputStream(uri)?.use { rawStream ->
                BufferedInputStream(rawStream).use { stream ->
                    val sample = readUpTo(stream, HEADER_SAMPLE_BYTES)
                    if (sample.isEmpty()) {
                        return buildFallbackMetadata(
                            uri, fileName, folderPath, fileSize, lastModified,
                            note = "Arquivo vazio ou sem permissão de leitura."
                        )
                    }

                    // Lê janela adicional limitada apenas se necessário para procurar PARAM.SFO em claro
                    val scanBuffer = if (sample.size == HEADER_SAMPLE_BYTES) {
                        val extra = readUpTo(stream, SFO_SCAN_WINDOW_BYTES - HEADER_SAMPLE_BYTES)
                        if (extra.isNotEmpty()) sample + extra else sample
                    } else {
                        sample
                    }

                    parseFromBuffer(
                        uri = uri,
                        fileName = fileName,
                        folderPath = folderPath,
                        fileSize = fileSize,
                        lastModified = lastModified,
                        header = sample,
                        scanWindow = scanBuffer
                    )
                }
            } ?: buildFallbackMetadata(
                uri, fileName, folderPath, fileSize, lastModified,
                note = "Não foi possível abrir o stream do documento via ContentResolver."
            )
        } catch (ex: Exception) {
            buildFallbackMetadata(
                uri, fileName, folderPath, fileSize, lastModified,
                note = "Falha de leitura: ${ex.localizedMessage ?: ex.javaClass.simpleName}"
            )
        }
    }

    /**
     * Também permite ler um arquivo PARAM.SFO avulso via SAF.
     */
    fun readStandaloneSfo(uri: Uri): List<SfoEntry> {
        return try {
            context.contentResolver.openInputStream(uri)?.use { raw ->
                val data = readUpTo(raw, 512 * 1024)
                ParamSfoParser.parse(data)
            } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseFromBuffer(
        uri: Uri,
        fileName: String,
        folderPath: String,
        fileSize: Long,
        lastModified: Long,
        header: ByteArray,
        scanWindow: ByteArray
    ): PkgMetadata {
        val hexDump = formatHexDump(header, HEX_DUMP_BYTES)
        val magicBytes = header.copyOfRange(0, header.size.coerceAtMost(4))
        val magicHex = magicBytes.joinToString(" ") { "%02X".format(it) }

        val format = detectFormat(magicBytes)
        val sfoOffset = ParamSfoParser.findMagicOffset(scanWindow)
        val sfoEntries = if (sfoOffset >= 0) {
            ParamSfoParser.parse(scanWindow, sfoOffset)
        } else {
            emptyList()
        }

        val sfoMap = sfoEntries.associate { it.key to it.value }
        val embeddedCover = coverArtExtractor.extractEmbeddedPng(uri, uri.toString())

        val parsed = when (format) {
            PkgFormat.PS4_CNT -> parsePs4Cnt(
                uri, fileName, folderPath, fileSize, lastModified,
                header, magicHex, hexDump, sfoEntries, sfoMap
            )
            PkgFormat.PS3_PKG -> parsePs3Pkg(
                uri, fileName, folderPath, fileSize, lastModified,
                header, magicHex, hexDump, sfoEntries, sfoMap
            )
            PkgFormat.UNKNOWN -> {
                val baseTitle = fileName.substringBeforeLast('.')
                val guessedId = TITLE_ID_REGEX.find(fileName.uppercase())?.value ?: "DESCONHECIDO"
                PkgMetadata(
                    uriString = uri.toString(),
                    fileName = fileName,
                    folderPath = folderPath,
                    fileSizeBytes = fileSize,
                    lastModifiedMillis = lastModified,
                    format = PkgFormat.UNKNOWN,
                    isValidHeader = false,
                    magicBytesHex = magicHex,
                    contentId = sfoMap["CONTENT_ID"] ?: "—",
                    titleId = sfoMap["TITLE_ID"] ?: guessedId,
                    displayTitle = sfoMap["TITLE"] ?: baseTitle,
                    appVersion = sfoMap["APP_VER"] ?: sfoMap["VERSION"] ?: "—",
                    category = sfoMap["CATEGORY"] ?: "Desconhecido",
                    pkgTypeHex = "—",
                    revision = 0,
                    entryCount = 0,
                    entryTableOffsetHex = "—",
                    dataOffsetHex = "—",
                    dataSizeBytes = 0L,
                    drmTypeHex = "—",
                    contentFlagsHex = "—",
                    headerHexDump = hexDump,
                    sfoEntries = sfoEntries,
                    parseNotes = if (sfoEntries.isNotEmpty()) {
                        "Assinatura mágica não é CNT/PKG padrão, mas uma tabela PARAM.SFO foi extraída."
                    } else {
                        "Assinatura mágica ($magicHex) não corresponde a PS4/CNT (7F 43 4E 54) nem PS3/PKG (7F 50 4B 47)."
                    }
                )
            }
        }

        return if (embeddedCover != null) {
            parsed.copy(
                coverArtPath = embeddedCover.localPath,
                coverSource = embeddedCover.sourceLabel
            )
        } else {
            parsed
        }
    }

    private fun parsePs4Cnt(
        uri: Uri,
        fileName: String,
        folderPath: String,
        fileSize: Long,
        lastModified: Long,
        header: ByteArray,
        magicHex: String,
        hexDump: String,
        sfoEntries: List<SfoEntry>,
        sfoMap: Map<String, String>
    ): PkgMetadata {
        val bb = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
        val pkgType = readUInt32(bb, 0x04)
        val entryCount = readUInt32(bb, 0x10).toInt().coerceAtLeast(0)
        val entryTableOffset = readUInt32(bb, 0x18)
        val bodyOffset = readUInt64(bb, 0x20)
        val bodySize = readUInt64(bb, 0x28)
        val revision = if (header.size >= 0x0C) (header[0x0A].toInt() and 0xFF shl 8) or (header[0x0B].toInt() and 0xFF) else 0
        val contentIdRaw = readAsciiRange(header, 0x40, 36)
        val contentId = CONTENT_ID_REGEX.find(contentIdRaw)?.value
            ?: contentIdRaw.ifBlank { sfoMap["CONTENT_ID"] ?: "—" }
        val drmType = readUInt32(bb, 0x6C)
        val contentFlags = readUInt32(bb, 0x74)
        val headerPkgSize = readUInt64(bb, 0x418)

        val effectiveSize = if (fileSize > 0L) fileSize else headerPkgSize
        val titleId = sfoMap["TITLE_ID"]
            ?: TITLE_ID_REGEX.find(contentId)?.value
            ?: TITLE_ID_REGEX.find(fileName.uppercase())?.value
            ?: "CUSA00000"
        val displayTitle = sfoMap["TITLE"]
            ?: cleanTitleFromFilename(fileName)
        val appVersion = sfoMap["APP_VER"] ?: sfoMap["VERSION"] ?: "—"
        val category = sfoMap["CATEGORY"] ?: "Orbis PKG"

        val note = if (sfoEntries.isNotEmpty()) {
            "Cabeçalho CNT válido e ${sfoEntries.size} chave(s) PARAM.SFO extraídas."
        } else {
            "Cabeçalho CNT válido. Entradas internas podem estar cifradas (necessita chave/módulo nativo para descriptografar PARAM.SFO completo)."
        }

        return PkgMetadata(
            uriString = uri.toString(),
            fileName = fileName,
            folderPath = folderPath,
            fileSizeBytes = effectiveSize,
            lastModifiedMillis = lastModified,
            format = PkgFormat.PS4_CNT,
            isValidHeader = true,
            magicBytesHex = magicHex,
            contentId = contentId,
            titleId = titleId,
            displayTitle = displayTitle,
            appVersion = appVersion,
            category = category,
            pkgTypeHex = String.format("0x%08X", pkgType),
            revision = revision,
            entryCount = entryCount,
            entryTableOffsetHex = String.format("0x%08X", entryTableOffset),
            dataOffsetHex = String.format("0x%X", bodyOffset),
            dataSizeBytes = bodySize.coerceAtLeast(0L),
            drmTypeHex = String.format("0x%08X", drmType),
            contentFlagsHex = String.format("0x%08X", contentFlags),
            headerHexDump = hexDump,
            sfoEntries = sfoEntries,
            parseNotes = note
        )
    }

    private fun parsePs3Pkg(
        uri: Uri,
        fileName: String,
        folderPath: String,
        fileSize: Long,
        lastModified: Long,
        header: ByteArray,
        magicHex: String,
        hexDump: String,
        sfoEntries: List<SfoEntry>,
        sfoMap: Map<String, String>
    ): PkgMetadata {
        val bb = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
        val revision = readUInt16(bb, 0x04)
        val pkgType = readUInt16(bb, 0x06)
        val metadataOffset = readUInt32(bb, 0x08)
        val itemCount = readUInt32(bb, 0x14).toInt().coerceAtLeast(0)
        val totalSize = readUInt64(bb, 0x18)
        val dataOffset = readUInt64(bb, 0x20)
        val dataSize = readUInt64(bb, 0x28)
        val contentIdRaw = readAsciiRange(header, 0x30, 48)
        val contentId = CONTENT_ID_REGEX.find(contentIdRaw)?.value
            ?: contentIdRaw.ifBlank { sfoMap["CONTENT_ID"] ?: "—" }

        val effectiveSize = if (fileSize > 0L) fileSize else totalSize
        val titleId = sfoMap["TITLE_ID"]
            ?: TITLE_ID_REGEX.find(contentId)?.value
            ?: TITLE_ID_REGEX.find(fileName.uppercase())?.value
            ?: "NPUB00000"
        val displayTitle = sfoMap["TITLE"] ?: cleanTitleFromFilename(fileName)
        val appVersion = sfoMap["APP_VER"] ?: sfoMap["VERSION"] ?: "—"
        val category = sfoMap["CATEGORY"] ?: "PS3 PKG"

        val note = if (sfoEntries.isNotEmpty()) {
            "Cabeçalho PS3 PKG válido e ${sfoEntries.size} chave(s) PARAM.SFO extraídas."
        } else {
            "Cabeçalho PS3 PKG válido. Conteúdo criptografado requer biblioteca nativa de decriptografia/extração."
        }

        return PkgMetadata(
            uriString = uri.toString(),
            fileName = fileName,
            folderPath = folderPath,
            fileSizeBytes = effectiveSize,
            lastModifiedMillis = lastModified,
            format = PkgFormat.PS3_PKG,
            isValidHeader = true,
            magicBytesHex = magicHex,
            contentId = contentId,
            titleId = titleId,
            displayTitle = displayTitle,
            appVersion = appVersion,
            category = category,
            pkgTypeHex = String.format("0x%04X", pkgType),
            revision = revision,
            entryCount = itemCount,
            entryTableOffsetHex = String.format("0x%08X", metadataOffset),
            dataOffsetHex = String.format("0x%X", dataOffset),
            dataSizeBytes = dataSize.coerceAtLeast(0L),
            drmTypeHex = "0x00000000",
            contentFlagsHex = "—",
            headerHexDump = hexDump,
            sfoEntries = sfoEntries,
            parseNotes = note
        )
    }

    private fun detectFormat(magic: ByteArray): PkgFormat {
        if (magic.size < 4) return PkgFormat.UNKNOWN
        return when {
            magic[0] == 0x7F.toByte() && magic[1] == 0x43.toByte() &&
                magic[2] == 0x4E.toByte() && magic[3] == 0x54.toByte() -> PkgFormat.PS4_CNT
            magic[0] == 0x7F.toByte() && magic[1] == 0x50.toByte() &&
                magic[2] == 0x4B.toByte() && magic[3] == 0x47.toByte() -> PkgFormat.PS3_PKG
            else -> PkgFormat.UNKNOWN
        }
    }

    private fun buildFallbackMetadata(
        uri: Uri,
        fileName: String,
        folderPath: String,
        fileSize: Long,
        lastModified: Long,
        note: String
    ): PkgMetadata = PkgMetadata(
        uriString = uri.toString(),
        fileName = fileName,
        folderPath = folderPath,
        fileSizeBytes = fileSize,
        lastModifiedMillis = lastModified,
        format = PkgFormat.UNKNOWN,
        isValidHeader = false,
        magicBytesHex = "—",
        contentId = "—",
        titleId = TITLE_ID_REGEX.find(fileName.uppercase())?.value ?: "DESCONHECIDO",
        displayTitle = cleanTitleFromFilename(fileName),
        appVersion = "—",
        category = "Inválido",
        pkgTypeHex = "—",
        revision = 0,
        entryCount = 0,
        entryTableOffsetHex = "—",
        dataOffsetHex = "—",
        dataSizeBytes = 0L,
        drmTypeHex = "—",
        contentFlagsHex = "—",
        headerHexDump = "",
        sfoEntries = emptyList(),
        parseNotes = note
    )

    private data class DocumentInfo(
        val displayName: String?,
        val size: Long,
        val lastModified: Long
    )

    private fun queryDocumentInfo(uri: Uri): DocumentInfo {
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        return runCatching {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    DocumentInfo(
                        displayName = if (nameIdx >= 0 && !cursor.isNull(nameIdx)) cursor.getString(nameIdx) else null,
                        size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else -1L,
                        lastModified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                    )
                } else {
                    DocumentInfo(null, -1L, 0L)
                }
            } ?: DocumentInfo(null, -1L, 0L)
        }.getOrDefault(DocumentInfo(null, -1L, 0L))
    }

    private fun readUpTo(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(maxBytes)
        var offset = 0
        while (offset < maxBytes) {
            val read = stream.read(buffer, offset, maxBytes - offset)
            if (read <= 0) break
            offset += read
        }
        return if (offset == maxBytes) buffer else buffer.copyOf(offset)
    }

    private fun readUInt16(bb: ByteBuffer, offset: Int): Int {
        if (offset + 2 > bb.limit()) return 0
        return bb.getShort(offset).toInt() and 0xFFFF
    }

    private fun readUInt32(bb: ByteBuffer, offset: Int): Long {
        if (offset + 4 > bb.limit()) return 0L
        return bb.getInt(offset).toLong() and 0xFFFFFFFFL
    }

    private fun readUInt64(bb: ByteBuffer, offset: Int): Long {
        if (offset + 8 > bb.limit()) return 0L
        return bb.getLong(offset)
    }

    private fun readAsciiRange(bytes: ByteArray, offset: Int, maxLen: Int): String {
        if (offset >= bytes.size) return ""
        val endLimit = (offset + maxLen).coerceAtMost(bytes.size)
        var end = offset
        while (end < endLimit && bytes[end].toInt() != 0) {
            end++
        }
        val slice = bytes.copyOfRange(offset, end)
        return String(slice, StandardCharsets.US_ASCII)
            .filter { it.code in 32..126 }
            .trim()
    }

    private fun cleanTitleFromFilename(fileName: String): String {
        return fileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { fileName }
    }

    private fun formatHexDump(bytes: ByteArray, limit: Int): String {
        val len = bytes.size.coerceAtMost(limit)
        if (len == 0) return ""
        val sb = StringBuilder()
        var i = 0
        while (i < len) {
            sb.append(String.format("%04X  ", i))
            val rowEnd = (i + 8).coerceAtMost(len)
            for (j in i until i + 8) {
                if (j < rowEnd) {
                    sb.append(String.format("%02X ", bytes[j]))
                } else {
                    sb.append("   ")
                }
            }
            sb.append(" ")
            for (j in i until rowEnd) {
                val c = bytes[j].toInt() and 0xFF
                sb.append(if (c in 32..126) c.toChar() else '.')
            }
            if (rowEnd < len) sb.append('\n')
            i += 8
        }
        return sb.toString()
    }
}
