package com.example.core.savedata

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Gerenciador real do diretório de dados salvos (Save Data).
 * - Diretório interno padrão: context.filesDir/savedata/<TITLE_ID>/
 * - Diretório externo opcional vinculado via SAF (OpenDocumentTree).
 */
class SaveDataManager(private val context: Context) {

    val internalRootDir: File by lazy {
        File(context.filesDir, "savedata").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun loadRootInfo(externalSafUri: String?): SaveDataRootInfo = withContext(Dispatchers.IO) {
        if (!externalSafUri.isNullOrBlank()) {
            // Verifica que a pasta interna base exista sempre como fallback seguro
            internalRootDir.mkdirs()
        }
        val slots = internalRootDir.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedBy { it.name.uppercase(Locale.ROOT) }
            ?.map { dir -> inspectSlotDir(dir) }
            ?: emptyList()

        val totalBytes = slots.sumOf { it.totalSizeBytes }
        val safLabel = externalSafUri?.let { uriStr ->
            runCatching {
                val uri = Uri.parse(uriStr)
                val docId = DocumentsContract.getTreeDocumentId(uri)
                docId.substringAfter(':', docId).ifBlank { "Pasta SAF vinculada" }
            }.getOrDefault("Pasta SAF vinculada")
        } ?: "Não vinculado (usando armazenamento interno)"

        SaveDataRootInfo(
            internalRootPath = internalRootDir.absolutePath,
            externalSafUri = externalSafUri,
            externalSafLabel = safLabel,
            totalBytes = totalBytes,
            slots = slots
        )
    }

    suspend fun ensureSlotForTitle(titleId: String): SaveDataSlot = withContext(Dispatchers.IO) {
        val sanitized = sanitizeTitleId(titleId)
        val slotDir = File(internalRootDir, sanitized)
        if (!slotDir.exists()) {
            slotDir.mkdirs()
        }
        val manifest = File(slotDir, "slot_info.txt")
        if (!manifest.exists()) {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            manifest.writeText(
                buildString {
                    appendLine("TITLE_ID=$sanitized")
                    appendLine("CREATED_AT=$timestamp")
                    appendLine("FORMAT=PKGBRIDGE_SAVEDATA_V1")
                }
            )
        }
        inspectSlotDir(slotDir)
    }

    suspend fun deleteSlot(titleId: String): Boolean = withContext(Dispatchers.IO) {
        val sanitized = sanitizeTitleId(titleId)
        val slotDir = File(internalRootDir, sanitized)
        if (!slotDir.exists()) return@withContext false
        slotDir.deleteRecursively()
    }

    /**
     * Exporta os arquivos reais de um slot para uma pasta SAF escolhida pelo usuário.
     */
    suspend fun exportSlotToSaf(titleId: String, destinationTreeUri: Uri): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sanitized = sanitizeTitleId(titleId)
                val slotDir = File(internalRootDir, sanitized)
                require(slotDir.exists() && slotDir.isDirectory) {
                    "Diretório de Save Data não encontrado para $sanitized"
                }

                val rootDocId = DocumentsContract.getTreeDocumentId(destinationTreeUri)
                val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(destinationTreeUri, rootDocId)
                val targetFolderUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    rootDocUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    "savedata_${sanitized}"
                ) ?: error("Não foi possível criar pasta de backup no destino SAF.")

                var copied = 0
                slotDir.walkTopDown().filter { it.isFile }.forEach { file ->
                    val newDocUri = DocumentsContract.createDocument(
                        context.contentResolver,
                        targetFolderUri,
                        "application/octet-stream",
                        file.name
                    ) ?: return@forEach

                    context.contentResolver.openOutputStream(newDocUri)?.use { out ->
                        FileInputStream(file).use { input ->
                            input.copyTo(out)
                        }
                        copied++
                    }
                }
                copied
            }
        }

    fun getSlotDirectory(titleId: String): File {
        val sanitized = sanitizeTitleId(titleId)
        return File(internalRootDir, sanitized)
    }

    private fun inspectSlotDir(dir: File): SaveDataSlot {
        val files = dir.walkTopDown()
            .filter { it.isFile }
            .map { f ->
                SaveDataFileItem(
                    name = f.name,
                    sizeBytes = f.length(),
                    lastModifiedMillis = f.lastModified(),
                    relativePath = f.relativeTo(dir).path
                )
            }
            .sortedBy { it.relativePath }
            .toList()

        return SaveDataSlot(
            titleId = dir.name,
            absolutePath = dir.absolutePath,
            fileCount = files.size,
            totalSizeBytes = files.sumOf { it.sizeBytes },
            lastModifiedMillis = files.maxOfOrNull { it.lastModifiedMillis } ?: dir.lastModified(),
            files = files
        )
    }

    fun sanitizeTitleId(raw: String): String {
        val cleaned = raw.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_-]"), "")
        return cleaned.ifBlank { "DEFAULT_SLOT" }.take(32)
    }
}
