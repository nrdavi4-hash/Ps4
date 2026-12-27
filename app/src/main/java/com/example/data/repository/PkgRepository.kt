package com.example.data.repository

import android.net.Uri
import com.example.core.pkg.CoverArtExtractor
import com.example.core.pkg.PkgFolderScanner
import com.example.core.pkg.PkgMetadata
import com.example.core.pkg.PkgMetadataReader
import com.example.core.pkg.ScanEvent
import com.example.core.pkg.SfoEntry
import com.example.data.local.PkgDao
import com.example.data.local.toEntity
import com.example.data.local.toModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext

class PkgRepository(
    private val pkgDao: PkgDao,
    private val scanner: PkgFolderScanner,
    private val metadataReader: PkgMetadataReader,
    private val coverArtExtractor: CoverArtExtractor
) {
    val packagesFlow: Flow<List<PkgMetadata>> = pkgDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    fun scanFolderAndCache(treeUri: Uri): Flow<ScanEvent> {
        return scanner.scanTree(treeUri).onEach { event ->
            if (event is ScanEvent.Found) {
                pkgDao.upsert(event.metadata.toEntity())
            }
        }
    }

    suspend fun importSinglePkg(uri: Uri): PkgMetadata = withContext(Dispatchers.IO) {
        val metadata = metadataReader.readMetadata(
            uri = uri,
            folderPath = "Arquivo importado"
        )
        pkgDao.upsert(metadata.toEntity())
        metadata
    }

    suspend fun readStandaloneSfo(uri: Uri): List<SfoEntry> = withContext(Dispatchers.IO) {
        metadataReader.readStandaloneSfo(uri)
    }

    suspend fun updateCoverFromUri(uriString: String, imageUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val cached = coverArtExtractor.cacheCoverFromUri(
            uri = imageUri,
            cacheKey = uriString,
            sourceLabel = "Galeria (Manual)"
        ) ?: return@withContext false
        pkgDao.updateCoverArt(uriString, cached.localPath, cached.sourceLabel)
        true
    }

    suspend fun removePackage(uriString: String) {
        pkgDao.deleteByUri(uriString)
    }

    suspend fun clearLibrary() {
        pkgDao.clearAll()
    }
}
