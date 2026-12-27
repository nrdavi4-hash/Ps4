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

    val metadataReader = PkgMetadataReader(appContext)
    val folderScanner = PkgFolderScanner(appContext, metadataReader)
    val database = PkgDatabase.getInstance(appContext)
    val pkgRepository = PkgRepository(database.pkgDao(), folderScanner, metadataReader)
    val inputMappingRepository = InputMappingRepository(appContext)
    val saveDataManager = SaveDataManager(appContext)
    val executionBridge = BinaryExecutionBridge(appContext, saveDataManager)
}
