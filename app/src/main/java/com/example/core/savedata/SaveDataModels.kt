package com.example.core.savedata

data class SaveDataFileItem(
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val relativePath: String
)

data class SaveDataSlot(
    val titleId: String,
    val absolutePath: String,
    val fileCount: Int,
    val totalSizeBytes: Long,
    val lastModifiedMillis: Long,
    val files: List<SaveDataFileItem>
)

data class SaveDataRootInfo(
    val internalRootPath: String,
    val externalSafUri: String?,
    val externalSafLabel: String,
    val totalBytes: Long,
    val slots: List<SaveDataSlot>
)
