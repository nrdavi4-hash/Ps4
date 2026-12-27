package com.example.core.pkg

enum class PkgFormat(val label: String, val magicHex: String, val architectureHint: String) {
    PS4_CNT(
        label = "PS4 / CNT",
        magicHex = "7F 43 4E 54",
        architectureHint = "x86_64 (Orbis / AMD64)"
    ),
    PS3_PKG(
        label = "PS3 / PKG",
        magicHex = "7F 50 4B 47",
        architectureHint = "Cell BE (PPU/SPU)"
    ),
    UNKNOWN(
        label = "Desconhecido",
        magicHex = "—",
        architectureHint = "Binário não identificado"
    )
}

data class SfoEntry(
    val key: String,
    val value: String,
    val format: String
)

data class PkgMetadata(
    val uriString: String,
    val fileName: String,
    val folderPath: String,
    val fileSizeBytes: Long,
    val lastModifiedMillis: Long,
    val format: PkgFormat,
    val isValidHeader: Boolean,
    val magicBytesHex: String,
    val contentId: String,
    val titleId: String,
    val displayTitle: String,
    val appVersion: String,
    val category: String,
    val pkgTypeHex: String,
    val revision: Int,
    val entryCount: Int,
    val entryTableOffsetHex: String,
    val dataOffsetHex: String,
    val dataSizeBytes: Long,
    val drmTypeHex: String,
    val contentFlagsHex: String,
    val headerHexDump: String,
    val sfoEntries: List<SfoEntry>,
    val parseNotes: String,
    val coverArtPath: String? = null,
    val coverSource: String = ""
)

data class ScanProgress(
    val isScanning: Boolean = false,
    val activeFolderUri: String? = null,
    val activeFolderLabel: String = "",
    val scannedDirectories: Int = 0,
    val scannedFiles: Int = 0,
    val foundPkgCount: Int = 0,
    val currentItemName: String = "",
    val errorMessage: String? = null
)

fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format("%.2f GB", bytes / gb)
        bytes >= mb -> String.format("%.1f MB", bytes / mb)
        bytes >= kb -> String.format("%.1f KB", bytes / kb)
        else -> "$bytes B"
    }
}
