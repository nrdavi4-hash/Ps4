package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import java.io.File
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.pkg.PkgFormat
import com.example.core.pkg.PkgMetadata
import com.example.core.pkg.ScanProgress
import com.example.core.pkg.SfoEntry
import com.example.core.pkg.formatByteSize
import com.example.ui.components.ConsoleCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.LibraryFilter
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated

@Composable
fun LibraryScreen(
    packages: List<PkgMetadata>,
    totalCount: Int,
    validCount: Int,
    saveSlotCount: Int,
    scanProgress: ScanProgress,
    searchQuery: String,
    activeFilter: LibraryFilter,
    hasLastFolder: Boolean,
    standaloneSfoEntries: List<SfoEntry>,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onFolderPicked: (Uri) -> Unit,
    onSinglePkgPicked: (Uri) -> Unit,
    onStandaloneSfoPicked: (Uri) -> Unit,
    onClearStandaloneSfo: () -> Unit,
    onRescanLastFolder: () -> Unit,
    onPackageClick: (PkgMetadata) -> Unit,
    onPlayPackage: (PkgMetadata) -> Unit,
    onClearLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) onFolderPicked(uri) }

    val singlePkgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onSinglePkgPicked(uri) }

    val sfoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onStandaloneSfoPicked(uri) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner com imagem gerada e ações rápidas SAF
        item(key = "hero") {
            LibraryHeroCard(
                totalCount = totalCount,
                validCount = validCount,
                saveSlotCount = saveSlotCount,
                onScanFolder = { folderLauncher.launch(null) },
                onImportPkg = { singlePkgLauncher.launch(arrayOf("*/*")) }
            )
        }

        // Indicador de progresso real do scanner SAF
        item(key = "scan_progress") {
            AnimatedVisibility(visible = scanProgress.isScanning) {
                ConsoleCard(borderColor = CyanSecondary.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Escaneando ${scanProgress.activeFolderLabel}…",
                            style = MaterialTheme.typography.titleSmall,
                            color = CyanBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = "${scanProgress.foundPkgCount} .pkg",
                            accentColor = EmeraldSuccess
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = CyanSecondary,
                        trackColor = SurfaceDark
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${scanProgress.scannedDirectories} pastas • ${scanProgress.scannedFiles} arquivos • ${scanProgress.currentItemName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Barra de busca e ações utilitárias (SFO avulso / Reescanear)
        item(key = "search_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Buscar por título, Title ID ou arquivo…") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Buscar")
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = CobaltPrimary,
                        unfocusedBorderColor = BorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibraryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltContainer,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { sfoLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inspect_sfo_button")
                    ) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ler PARAM.SFO", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    if (hasLastFolder) {
                        OutlinedButton(
                            onClick = onRescanLastFolder,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderStrong),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("rescan_folder_button")
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Reescanear última pasta",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reescanear")
                        }
                    }

                    if (totalCount > 0) {
                        IconButton(
                            onClick = onClearLibrary,
                            modifier = Modifier.testTag("clear_library_button")
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "Limpar biblioteca local",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Resultado de leitura avulsa de PARAM.SFO
        if (standaloneSfoEntries.isNotEmpty()) {
            item(key = "standalone_sfo") {
                ConsoleCard(borderColor = CyanSecondary.copy(alpha = 0.45f)) {
                    SectionHeader(
                        title = "PARAM.SFO Avulso",
                        subtitle = "${standaloneSfoEntries.size} chave(s) decodificadas",
                        icon = Icons.Outlined.Description,
                        trailing = {
                            TextButton(onClick = onClearStandaloneSfo) {
                                Text("Fechar")
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    standaloneSfoEntries.take(16).forEach { entry ->
                        KeyValueRow(key = entry.key, value = entry.value)
                    }
                }
            }
        }

        // Cabeçalho da lista ou estado vazio
        if (packages.isEmpty()) {
            item(key = "empty_state") {
                EmptyLibraryCard(
                    hasSearchOrFilter = searchQuery.isNotBlank() || activeFilter != LibraryFilter.ALL,
                    onScanFolder = { folderLauncher.launch(null) },
                    onImportPkg = { singlePkgLauncher.launch(arrayOf("*/*")) }
                )
            }
        } else {
            item(key = "list_header") {
                SectionHeader(
                    title = "Pacotes Indexados",
                    subtitle = "${packages.size} item(ns) exibidos • toque para inspecionar e preparar a ponte",
                    icon = Icons.Outlined.SdStorage
                )
            }
            items(packages, key = { it.uriString }) { pkg ->
                PackageListItemCard(
                    pkg = pkg,
                    onClick = { onPackageClick(pkg) },
                    onPlayClick = { onPlayPackage(pkg) }
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LibraryHeroCard(
    totalCount: Int,
    validCount: Int,
    saveSlotCount: Int,
    onScanFolder: () -> Unit,
    onImportPkg: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_pkg_hero)
    } else null

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderStrong.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_pkg_hero,
                contentDescription = "Arte de fundo da biblioteca PkgBridge",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBackground.copy(alpha = 0.94f),
                                ObsidianBackground.copy(alpha = 0.80f),
                                ObsidianBackground.copy(alpha = 0.45f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(label = "SAF • ZERO PERMISSÕES", accentColor = CyanBright)
                    StatusPill(label = "CNT / PKG / SFO", accentColor = CobaltPrimary, showDot = false)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "PkgBridge",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Text(
                        text = "Escaneie pastas locais, extraia metadados binários .pkg e prepare a ponte de execução com Save Data e controles mapeados.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScanFolder,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("scan_folder_button")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Escanear pasta", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = onImportPkg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyanSecondary.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanBright),
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = 48.dp)
                            .testTag("import_pkg_button")
                    ) {
                        Icon(Icons.Default.InsertDriveFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir .pkg", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Métricas rápidas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniMetricTile(
                        label = "Pacotes",
                        value = totalCount.toString(),
                        accent = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    MiniMetricTile(
                        label = "Válidos",
                        value = validCount.toString(),
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    MiniMetricTile(
                        label = "Slots Save",
                        value = saveSlotCount.toString(),
                        accent = CyanBright,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBackground.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PackageListItemCard(
    pkg: PkgMetadata,
    onClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    val badgeColor = when (pkg.format) {
        PkgFormat.PS4_CNT -> CobaltPrimary
        PkgFormat.PS3_PKG -> CyanSecondary
        PkgFormat.UNKNOWN -> AmberWarning
    }
    val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("pkg_item_${pkg.titleId}"),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                if (coverFile != null) {
                    AsyncImage(
                        model = coverFile,
                        contentDescription = "Capa de ${pkg.displayTitle}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = pkg.format.label,
                        tint = badgeColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = pkg.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pkg.titleId,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanBright
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatByteSize(pkg.fileSizeBytes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(label = pkg.format.label, accentColor = badgeColor, showDot = false)
                    StatusPill(
                        label = if (coverFile != null) "Capa OK" else if (pkg.isValidHeader) "Header OK" else "Verificar",
                        accentColor = if (coverFile != null || pkg.isValidHeader) EmeraldSuccess else AmberWarning
                    )
                }
            }

            IconButton(
                onClick = onPlayClick,
                modifier = Modifier.testTag("play_item_${pkg.titleId}")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Jogar ${pkg.displayTitle}",
                    tint = CobaltPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    hasSearchOrFilter: Boolean,
    onScanFolder: () -> Unit,
    onImportPkg: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_library)
    } else null

    ConsoleCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_library,
                contentDescription = "Ilustração de biblioteca vazia",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
            )

            Text(
                text = if (hasSearchOrFilter) "Nenhum pacote corresponde ao filtro" else "Nenhum pacote .pkg indexado",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasSearchOrFilter) {
                    "Limpe a busca ou troque o filtro de formato para exibir todos os pacotes encontrados."
                } else {
                    "Selecione uma pasta do aparelho via Storage Access Framework para localizar arquivos .pkg e ler cabeçalhos CNT/PKG e PARAM.SFO."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasSearchOrFilter) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onScanFolder,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Selecionar pasta")
                    }
                    OutlinedButton(
                        onClick = onImportPkg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Escolher arquivo")
                    }
                }
            }
        }
    }
}
