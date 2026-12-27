package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.pkg.PkgFormat
import com.example.core.pkg.PkgMetadata
import com.example.core.pkg.SfoEntry

@Entity(tableName = "pkg_packages")
data class PkgEntity(
    @PrimaryKey val uriString: String,
    val fileName: String,
    val folderPath: String,
    val fileSizeBytes: Long,
    val lastModifiedMillis: Long,
    val formatName: String,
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
    val sfoSerialized: String,
    val parseNotes: String,
    val coverArtPath: String? = null,
    val coverSource: String = ""
)

fun PkgMetadata.toEntity(): PkgEntity = PkgEntity(
    uriString = uriString,
    fileName = fileName,
    folderPath = folderPath,
    fileSizeBytes = fileSizeBytes,
    lastModifiedMillis = lastModifiedMillis,
    formatName = format.name,
    isValidHeader = isValidHeader,
    magicBytesHex = magicBytesHex,
    contentId = contentId,
    titleId = titleId,
    displayTitle = displayTitle,
    appVersion = appVersion,
    category = category,
    pkgTypeHex = pkgTypeHex,
    revision = revision,
    entryCount = entryCount,
    entryTableOffsetHex = entryTableOffsetHex,
    dataOffsetHex = dataOffsetHex,
    dataSizeBytes = dataSizeBytes,
    drmTypeHex = drmTypeHex,
    contentFlagsHex = contentFlagsHex,
    headerHexDump = headerHexDump,
    sfoSerialized = sfoEntries.joinToString("\n") { "${it.key}\t${it.format}\t${it.value}" },
    parseNotes = parseNotes,
    coverArtPath = coverArtPath,
    coverSource = coverSource
)

fun PkgEntity.toModel(): PkgMetadata {
    val parsedFormat = runCatching { PkgFormat.valueOf(formatName) }.getOrDefault(PkgFormat.UNKNOWN)
    val parsedSfo = if (sfoSerialized.isBlank()) {
        emptyList()
    } else {
        sfoSerialized.lineSequence().mapNotNull { line ->
            val parts = line.split('\t', limit = 3)
            if (parts.size == 3) SfoEntry(key = parts[0], format = parts[1], value = parts[2]) else null
        }.toList()
    }
    return PkgMetadata(
        uriString = uriString,
        fileName = fileName,
        folderPath = folderPath,
        fileSizeBytes = fileSizeBytes,
        lastModifiedMillis = lastModifiedMillis,
        format = parsedFormat,
        isValidHeader = isValidHeader,
        magicBytesHex = magicBytesHex,
        contentId = contentId,
        titleId = titleId,
        displayTitle = displayTitle,
        appVersion = appVersion,
        category = category,
        pkgTypeHex = pkgTypeHex,
        revision = revision,
        entryCount = entryCount,
        entryTableOffsetHex = entryTableOffsetHex,
        dataOffsetHex = dataOffsetHex,
        dataSizeBytes = dataSizeBytes,
        drmTypeHex = drmTypeHex,
        contentFlagsHex = contentFlagsHex,
        headerHexDump = headerHexDump,
        sfoEntries = parsedSfo,
        parseNotes = parseNotes,
        coverArtPath = coverArtPath,
        coverSource = coverSource
    )
}
