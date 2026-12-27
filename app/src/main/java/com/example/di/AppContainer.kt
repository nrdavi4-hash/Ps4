package com.example.di

import android.content.Context
import com.example.core.bridge.BinaryExecutionBridge
import com.example.core.input.InputMappingRepository
import com.example.core.pkg.PkgFolderScanner
import com.example.core.pkg.PkgMetadataReader
import com.example.core.savedata.SaveDataManager
import com.example.data.local.PkgDatabase
import com.example.data.repository.PkgRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val coverArtExtractor = com.example.core.pkg.CoverArtExtractor(appContext)
    val metadataReader = PkgMetadataReader(appContext, coverArtExtractor)
    val folderScanner = PkgFolderScanner(appContext, metadataReader, coverArtExtractor)
    val database = PkgDatabase.getInstance(appContext)
    val pkgRepository = PkgRepository(database.pkgDao(), folderScanner, metadataReader, coverArtExtractor)
    val inputMappingRepository = InputMappingRepository(appContext)
    val saveDataManager = SaveDataManager(appContext)
    val executionBridge = BinaryExecutionBridge(appContext, saveDataManager)
}
