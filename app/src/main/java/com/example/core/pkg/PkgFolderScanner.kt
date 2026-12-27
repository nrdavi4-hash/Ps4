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
 * Descobre arquivos .pkg e também reconhece capas na mesma pasta/subpasta
 * (ICON0.PNG, PIC0.PNG, PIC1.PNG, cover.png/jpg, <nome>.png/jpg ou <TITLE_ID>.png/jpg).
 */
class PkgFolderScanner(
    private val context: Context,
    private val metadataReader: PkgMetadataReader,
    private val coverArtExtractor: CoverArtExtractor
) {
    private data class ImageCandidate(
        val docUri: Uri,
        val fileName: String,
        val folderPath: String
    )

    fun scanTree(treeUri: Uri): Flow<ScanEvent> = flow {
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (ex: Exception) {
            emit(ScanEvent.Failed("URI de pasta inválida: ${ex.localizedMessage}"))
            return@flow
        }

        val folderLabel = resolveFolderLabel(treeUri, rootDocId)
        val rawFound = mutableListOf<PkgMetadata>()
        val imageCandidates = mutableListOf<ImageCandidate>()
        val queue = ArrayDeque<Pair<String, String>>()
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
            } catch (_: SecurityException) {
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
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)

                    when {
                        name.endsWith(".pkg", ignoreCase = true) -> {
                            val metadata = metadataReader.readMetadata(
                                uri = docUri,
                                fileNameFallback = name,
                                folderPath = currentPath,
                                sizeFallback = size,
                                lastModifiedFallback = lastMod
                            )
                            rawFound.add(metadata)
                        }
                        isImageFile(name, mime) -> {
                            imageCandidates.add(
                                ImageCandidate(
                                    docUri = docUri,
                                    fileName = name,
                                    folderPath = currentPath
                                )
                            )
                        }
                    }

                    emit(
                        ScanEvent.Progress(
                            ScanProgress(
                                isScanning = true,
                                activeFolderUri = treeUri.toString(),
                                activeFolderLabel = folderLabel,
                                scannedDirectories = scannedDirs,
                                scannedFiles = scannedFiles,
                                foundPkgCount = rawFound.size,
                                currentItemName = name
                            )
                        )
                    )
                }
            }
        }

        // Associa capas externas aos pacotes que ainda não têm capa embutida (ou prioriza capa com mesmo nome/Title ID)
        val enrichedPackages = mutableListOf<PkgMetadata>()
        for (pkg in rawFound) {
            val matchedImage = findBestCoverMatch(pkg, imageCandidates)
            val finalPkg = if (matchedImage != null) {
                val cached = coverArtExtractor.cacheCoverFromUri(
                    uri = matchedImage.docUri,
                    cacheKey = pkg.uriString,
                    sourceLabel = "Pasta (${matchedImage.fileName})"
                )
                if (cached != null) {
                    pkg.copy(coverArtPath = cached.localPath, coverSource = cached.sourceLabel)
                } else {
                    pkg
                }
            } else {
                pkg
            }
            enrichedPackages.add(finalPkg)
            emit(ScanEvent.Found(finalPkg))
        }

        emit(
            ScanEvent.Completed(
                progress = ScanProgress(
                    isScanning = false,
                    activeFolderUri = treeUri.toString(),
                    activeFolderLabel = folderLabel,
                    scannedDirectories = scannedDirs,
                    scannedFiles = scannedFiles,
                    foundPkgCount = enrichedPackages.size,
                    currentItemName = ""
                ),
                packages = enrichedPackages
            )
        )
    }.flowOn(Dispatchers.IO)

    private fun isImageFile(name: String, mime: String): Boolean {
        if (mime.startsWith("image/")) return true
        return name.endsWith(".png", ignoreCase = true) ||
            name.endsWith(".jpg", ignoreCase = true) ||
            name.endsWith(".jpeg", ignoreCase = true) ||
            name.endsWith(".webp", ignoreCase = true)
    }

    private fun findBestCoverMatch(
        pkg: PkgMetadata,
        candidates: List<ImageCandidate>
    ): ImageCandidate? {
        if (candidates.isEmpty()) return null
        val pkgBase = pkg.fileName.substringBeforeLast('.').lowercase()
        val titleIdLower = pkg.titleId.lowercase()
        val preferredNames = setOf("icon0", "pic0", "pic1", "cover", "poster", "boxart", "folder")

        // 1. Mesmo nome do arquivo .pkg (em qualquer pasta escaneada)
        candidates.firstOrNull {
            it.fileName.substringBeforeLast('.').equals(pkgBase, ignoreCase = true)
        }?.let { return it }

        // 2. Nome contendo o Title ID (ex.: CUSA00001.png)
        if (titleIdLower.length >= 8 && titleIdLower != "desconhecido") {
            candidates.firstOrNull {
                it.fileName.lowercase().contains(titleIdLower)
            }?.let { return it }
        }

        // 3. Mesmo diretório ou subpasta direta (ex.: sce_sys/icon0.png) com nome padrão de capa
        val sameOrChild = candidates.filter {
            it.folderPath == pkg.folderPath || it.folderPath.startsWith("${pkg.folderPath}/")
        }
        sameOrChild.firstOrNull {
            it.fileName.substringBeforeLast('.').lowercase() in preferredNames
        }?.let { return it }

        // 4. Se não houver capa embutida e existir apenas uma imagem na mesma pasta do .pkg, usa ela
        if (pkg.coverArtPath.isNullOrBlank()) {
            val exactSameFolder = candidates.filter { it.folderPath == pkg.folderPath }
            if (exactSameFolder.isNotEmpty()) return exactSameFolder.first()
        }

        return null
    }

    fun resolveFolderLabel(treeUri: Uri, docId: String? = null): String {
        return runCatching {
            val id = docId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val cleaned = id.substringAfter(':', id)
            cleaned.ifBlank { "Pasta selecionada" }
        }.getOrDefault("Pasta selecionada")
    }
}
