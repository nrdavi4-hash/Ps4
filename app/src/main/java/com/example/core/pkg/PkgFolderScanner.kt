package com.example.core.pkg

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

sealed interface ScanEvent {
    data class Progress(val progress: ScanProgress) : ScanEvent
    data class Found(val metadata: PkgMetadata) : ScanEvent
    data class Completed(val progress: ScanProgress, val packages: List<PkgMetadata>) : ScanEvent
    data class Failed(val message: String) : ScanEvent
}

/**
 * Scanner recursivo compatível com Scoped Storage (Storage Access Framework).
 * Não requer READ_EXTERNAL_STORAGE nem MANAGE_EXTERNAL_STORAGE.
 */
class PkgFolderScanner(
    private val context: Context,
    private val metadataReader: PkgMetadataReader
) {
    fun scanTree(treeUri: Uri): Flow<ScanEvent> = flow {
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (ex: Exception) {
            emit(ScanEvent.Failed("URI de pasta inválida: ${ex.localizedMessage}"))
            return@flow
        }

        val folderLabel = resolveFolderLabel(treeUri, rootDocId)
        val foundPackages = mutableListOf<PkgMetadata>()
        val queue = ArrayDeque<Pair<String, String>>() // (documentId, relativePath)
        queue.add(rootDocId to folderLabel)

        var scannedDirs = 0
        var scannedFiles = 0

        emit(
            ScanEvent.Progress(
                ScanProgress(
                    isScanning = true,
                    activeFolderUri = treeUri.toString(),
                    activeFolderLabel = folderLabel
                )
            )
        )

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        while (queue.isNotEmpty()) {
            val (currentDocId, currentPath) = queue.removeFirst()
            scannedDirs++
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId)

            val cursor = try {
                context.contentResolver.query(childrenUri, projection, null, null, null)
            } catch (ex: SecurityException) {
                emit(ScanEvent.Failed("Permissão SAF revogada para a pasta selecionada."))
                return@flow
            } catch (_: Exception) {
                null
            }

            cursor?.use { c ->
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (c.moveToNext()) {
                    val childId = if (idIdx >= 0 && !c.isNull(idIdx)) c.getString(idIdx) else continue
                    val name = if (nameIdx >= 0 && !c.isNull(nameIdx)) c.getString(nameIdx) else "item"
                    val mime = if (mimeIdx >= 0 && !c.isNull(mimeIdx)) c.getString(mimeIdx) else ""
                    val size = if (sizeIdx >= 0 && !c.isNull(sizeIdx)) c.getLong(sizeIdx) else -1L
                    val lastMod = if (modIdx >= 0 && !c.isNull(modIdx)) c.getLong(modIdx) else 0L

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        queue.add(childId to "$currentPath/$name")
                        continue
                    }

                    scannedFiles++
                    emit(
                        ScanEvent.Progress(
                            ScanProgress(
                                isScanning = true,
                                activeFolderUri = treeUri.toString(),
                                activeFolderLabel = folderLabel,
                                scannedDirectories = scannedDirs,
                                scannedFiles = scannedFiles,
                                foundPkgCount = foundPackages.size,
                                currentItemName = name
                            )
                        )
                    )

                    if (name.endsWith(".pkg", ignoreCase = true)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        val metadata = metadataReader.readMetadata(
                            uri = docUri,
                            fileNameFallback = name,
                            folderPath = currentPath,
                            sizeFallback = size,
                            lastModifiedFallback = lastMod
                        )
                        foundPackages.add(metadata)
                        emit(ScanEvent.Found(metadata))
                    }
                }
            }
        }

        emit(
            ScanEvent.Completed(
                progress = ScanProgress(
                    isScanning = false,
                    activeFolderUri = treeUri.toString(),
                    activeFolderLabel = folderLabel,
                    scannedDirectories = scannedDirs,
                    scannedFiles = scannedFiles,
                    foundPkgCount = foundPackages.size,
                    currentItemName = ""
                ),
                packages = foundPackages
            )
        )
    }.flowOn(Dispatchers.IO)

    fun resolveFolderLabel(treeUri: Uri, docId: String? = null): String {
        return runCatching {
            val id = docId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val cleaned = id.substringAfter(':', id)
            cleaned.ifBlank { "Pasta selecionada" }
        }.getOrDefault("Pasta selecionada")
    }
}
