package com.example.core.pkg

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class CoverArtResult(
    val localPath: String,
    val sourceLabel: String
)

/**
 * Extrai e armazena em cache local capas de jogos `.pkg`:
 * 1. Varre uma janela binária limitada em busca de PNG embutido não-criptografado (ex.: ICON0.PNG).
 * 2. Copia imagens externas encontradas na pasta SAF (cover.png, ICON0.PNG, <TITLE_ID>.jpg, etc.).
 * 3. Permite vincular manualmente uma imagem escolhida via Android Photo Picker.
 */
class CoverArtExtractor(private val context: Context) {

    private val coversDir: File by lazy {
        File(context.filesDir, "covers").apply { if (!exists()) mkdirs() }
    }

    companion object {
        private const val MAX_SCAN_BYTES = 4 * 1024 * 1024 // Limite seguro de 4 MB para busca de PNG embutido
        private const val MAX_COVER_BYTES = 6 * 1024 * 1024 // Limite para capa individual
        private const val MIN_COVER_WIDTH = 64
        private const val MIN_COVER_HEIGHT = 64

        private val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
        private val PNG_IEND = byteArrayOf(
            0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte()
        )
    }

    /**
     * Tenta localizar e extrair um PNG válido embutido nos primeiros MB do arquivo `.pkg`.
     */
    fun extractEmbeddedPng(pkgUri: Uri, cacheKey: String): CoverArtResult? {
        return try {
            val bytes = context.contentResolver.openInputStream(pkgUri)?.use { raw ->
                BufferedInputStream(raw).use { stream ->
                    readUpTo(stream, MAX_SCAN_BYTES)
                }
            } ?: return null

            var searchFrom = 0
            while (searchFrom < bytes.size - 32) {
                val start = indexOf(bytes, PNG_SIGNATURE, searchFrom)
                if (start < 0) break

                val iendPos = indexOf(bytes, PNG_IEND, start + PNG_SIGNATURE.size)
                if (iendPos > start) {
                    val end = iendPos + PNG_IEND.size
                    val pngLen = end - start
                    if (pngLen in 256..MAX_COVER_BYTES) {
                        val candidate = bytes.copyOfRange(start, end)
                        if (isValidImageDimensions(candidate)) {
                            val outFile = File(coversDir, "${hashKey(cacheKey)}_embedded.png")
                            outFile.writeBytes(candidate)
                            return CoverArtResult(
                                localPath = outFile.absolutePath,
                                sourceLabel = "Embutida no .pkg"
                            )
                        }
                    }
                    searchFrom = end
                } else {
                    break
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Salva em cache local uma capa vinda de um URI SAF (ex.: ICON0.PNG na pasta ou Photo Picker).
     */
    suspend fun cacheCoverFromUri(uri: Uri, cacheKey: String, sourceLabel: String): CoverArtResult? =
        withContext(Dispatchers.IO) {
            try {
                val data = context.contentResolver.openInputStream(uri)?.use { raw ->
                    readUpTo(raw, MAX_COVER_BYTES)
                } ?: return@withContext null

                if (data.size < 128 || !isValidImageDimensions(data)) {
                    return@withContext null
                }

                val ext = if (startsWithPng(data)) "png" else "jpg"
                val outFile = File(coversDir, "${hashKey(cacheKey)}_${sourceLabel.hashCode().toUInt()}.$ext")
                FileOutputStream(outFile).use { it.write(data) }
                CoverArtResult(localPath = outFile.absolutePath, sourceLabel = sourceLabel)
            } catch (_: Exception) {
                null
            }
        }

    fun deleteCachedCover(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.canonicalPath == coversDir.canonicalPath) {
                file.delete()
            }
        }
    }

    private fun isValidImageDimensions(data: ByteArray): Boolean {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, opts)
        return opts.outWidth >= MIN_COVER_WIDTH && opts.outHeight >= MIN_COVER_HEIGHT
    }

    private fun startsWithPng(data: ByteArray): Boolean {
        if (data.size < PNG_SIGNATURE.size) return false
        for (i in PNG_SIGNATURE.indices) {
            if (data[i] != PNG_SIGNATURE[i]) return false
        }
        return true
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray, fromIndex: Int): Int {
        val maxStart = haystack.size - needle.size
        if (fromIndex > maxStart) return -1
        var i = fromIndex.coerceAtLeast(0)
        while (i <= maxStart) {
            if (haystack[i] == needle[0]) {
                var matched = true
                for (j in 1 until needle.size) {
                    if (haystack[i + j] != needle[j]) {
                        matched = false
                        break
                    }
                }
                if (matched) return i
            }
            i++
        }
        return -1
    }

    private fun readUpTo(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val chunk = ByteArray(16 * 1024)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (total < maxBytes) {
            val toRead = (maxBytes - total).coerceAtMost(chunk.size)
            val read = stream.read(chunk, 0, toRead)
            if (read <= 0) break
            out.write(chunk, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun hashKey(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray())
            .take(8)
            .joinToString("") { "%02x".format(it) }
    }
}
