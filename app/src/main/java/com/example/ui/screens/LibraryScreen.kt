package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.ui.theme.CobaltPrimaryBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import java.io.File

/**
 * Novo layout PS5 / Orbis Horizon (somente PS4):
 * - Barra superior minimalista com ações SAF
 * - Spotlight cinematográfico dinâmico reagindo ao jogo focado
 * - Carrossel horizontal de capas grandes estilo Media Bar
 * - Lista indexada compacta com busca e filtros PS4
 */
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

    var spotlightUri by remember(packages) {
        mutableStateOf(packages.firstOrNull()?.uriString)
    }
    val focusedPkg = packages.firstOrNull { it.uriString == spotlightUri } ?: packages.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1633),
                        ObsidianBackground,
                        ObsidianBackground
                    )
                )
            ),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Barra superior estilo PS5 Horizon
        item(key = "top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "PkgBridge",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        StatusPill(
                            label = "PS4 v2.7",
                            accentColor = CobaltPrimaryBright,
                            showDot = false
                        )
                    }
                    Text(
                        text = "$totalCount jogos • $validCount CNT válidos • $saveSlotCount saves",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = SurfaceElevated.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        IconButton(
                            onClick = { folderLauncher.launch(null) },
                            modifier = Modifier.testTag("scan_folder_button")
                        ) {
                            Icon(
                                Icons.Default.FolderOpen,
                                contentDescription = "Escanear pasta PS4",
                                tint = CobaltPrimaryBright
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = SurfaceElevated.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        IconButton(
                            onClick = { singlePkgLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.testTag("import_pkg_button")
                        ) {
                            Icon(
                                Icons.Default.InsertDriveFile,
                                contentDescription = "Abrir arquivo .pkg PS4",
                                tint = Color.White
                            )
                        }
                    }
                    if (hasLastFolder) {
                        Surface(
                            shape = CircleShape,
                            color = SurfaceElevated.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            IconButton(
                                onClick = onRescanLastFolder,
                                modifier = Modifier.testTag("rescan_folder_button")
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Reescanear pasta",
                                    tint = CyanBright
                                )
                            }
                        }
                    }
                }
            }
        }

        // Progresso do scanner SAF
        item(key = "scan_progress") {
            AnimatedVisibility(visible = scanProgress.isScanning) {
                ConsoleCard(
                    borderColor = CobaltPrimaryBright.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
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
                        StatusPill(label = "${scanProgress.foundPkgCount} .pkg", accentColor = EmeraldSuccess)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = CobaltPrimaryBright,
                        trackColor = SurfaceDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))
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

        // Spotlight Cinematográfico do jogo focado (ou Hero PS4 quando vazio)
        item(key = "spotlight") {
            if (focusedPkg != null) {
                Ps5SpotlightBanner(
                    pkg = focusedPkg,
                    onPlay = { onPlayPackage(focusedPkg) },
                    onDetails = { onPackageClick(focusedPkg) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                EmptyPs4HorizonHero(
                    hasSearchOrFilter = searchQuery.isNotBlank() || activeFilter != LibraryFilter.ALL,
                    onScanFolder = { folderLauncher.launch(null) },
                    onImportPkg = { singlePkgLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Carrossel Horizontal de Capas (estilo PS5 Media Bar)
        if (packages.isNotEmpty()) {
            item(key = "media_bar_carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(packages, key = { "tile_${it.uriString}" }) { pkg ->
                        val isFocused = pkg.uriString == focusedPkg?.uriString
                        Ps5CoverTile(
                            pkg = pkg,
                            isFocused = isFocused,
                            onClick = { spotlightUri = pkg.uriString }
                        )
                    }
                    item(key = "add_folder_tile") {
                        Surface(
                            modifier = Modifier
                                .size(110.dp)
                                .clickable { folderLauncher.launch(null) },
                            shape = RoundedCornerShape(22.dp),
                            color = SurfaceElevated.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, BorderStrong)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Adicionar pasta PS4",
                                    tint = CobaltPrimaryBright,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Pasta",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Busca + filtros PS4 + leitor SFO
        item(key = "search_filters") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Buscar jogo PS4, CUSAxxxxx ou arquivo…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = CobaltPrimaryBright,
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
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }

                    OutlinedButton(
                        onClick = { sfoLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BorderStrong),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("inspect_sfo_button")
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PARAM.SFO")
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

        // Leitor PARAM.SFO avulso
        if (standaloneSfoEntries.isNotEmpty()) {
            item(key = "standalone_sfo") {
                ConsoleCard(
                    borderColor = CobaltPrimaryBright.copy(alpha = 0.45f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    SectionHeader(
                        title = "PARAM.SFO Avulso",
                        subtitle = "${standaloneSfoEntries.size} chave(s) decodificadas",
                        icon = Icons.Outlined.Description,
                        trailing = {
                            TextButton(onClick = onClearStandaloneSfo) { Text("Fechar") }
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    standaloneSfoEntries.take(16).forEach { entry ->
                        KeyValueRow(key = entry.key, value = entry.value)
                    }
                }
            }
        }

        // Lista compacta de pacotes abaixo do carrossel
        if (packages.isNotEmpty()) {
            item(key = "list_header") {
                SectionHeader(
                    title = "Catálogo PS4",
                    subtitle = "Pacotes Orbis (.pkg / CNT 7F 43 4E 54)",
                    icon = Icons.Outlined.SdStorage,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(packages, key = { it.uriString }) { pkg ->
                CompactPs4Row(
                    pkg = pkg,
                    onClick = { onPackageClick(pkg) },
                    onPlayClick = { onPlayPackage(pkg) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun Ps5SpotlightBanner(
    pkg: PkgMetadata,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_pkg_hero) else null
    val isPs4Valid = pkg.format == PkgFormat.PS4_CNT && pkg.isValidHeader

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, CobaltPrimaryBright.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (coverFile != null) {
                AsyncImage(
                    model = coverFile,
                    contentDescription = "Fundo de ${pkg.displayTitle}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.5f)
                )
            } else {
                AsyncImage(
                    model = R.drawable.img_pkg_hero,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.55f)
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBackground.copy(alpha = 0.35f),
                                ObsidianBackground.copy(alpha = 0.80f),
                                ObsidianBackground.copy(alpha = 0.96f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = pkg.format.label,
                        accentColor = if (isPs4Valid) CobaltPrimaryBright else AmberWarning
                    )
                    StatusPill(
                        label = pkg.titleId,
                        accentColor = CyanBright,
                        showDot = false
                    )
                    if (coverFile != null) {
                        StatusPill(label = "Capa OK", accentColor = EmeraldSuccess, showDot = false)
                    }
                }

                Text(
                    text = pkg.displayTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${formatByteSize(pkg.fileSizeBytes)} • ${pkg.format.architectureHint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPlay,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF040711)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("spotlight_play_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Jogar",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedButton(
                        onClick = onDetails,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("spotlight_details_button")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Detalhes")
                    }
                }
            }
        }
    }
}

@Composable
private fun Ps5CoverTile(
    pkg: PkgMetadata,
    isFocused: Boolean,
    onClick: () -> Unit
) {
    val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }
    val borderColor = if (isFocused) Color.White else BorderSubtle
    val size = if (isFocused) 114.dp else 102.dp

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(22.dp))
            .background(SurfaceElevated)
            .border(if (isFocused) 2.5.dp else 1.dp, borderColor, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("carousel_tile_${pkg.titleId}"),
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Memory,
                    contentDescription = pkg.displayTitle,
                    tint = if (isFocused) CobaltPrimaryBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pkg.titleId,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactPs4Row(
    pkg: PkgMetadata,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }
    val isPs4Valid = pkg.format == PkgFormat.PS4_CNT && pkg.isValidHeader
    val accent = if (isPs4Valid) CobaltPrimary else AmberWarning

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("pkg_item_${pkg.titleId}"),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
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
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = pkg.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pkg.titleId} • ${formatByteSize(pkg.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onPlayClick,
                modifier = Modifier.testTag("play_item_${pkg.titleId}")
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "Abrir Menu de Play para ${pkg.displayTitle}",
                    tint = CobaltPrimaryBright,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyPs4HorizonHero(
    hasSearchOrFilter: Boolean,
    onScanFolder: () -> Unit,
    onImportPkg: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_library)
    } else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_library,
                contentDescription = "Ilustração de biblioteca PS4 vazia",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(18.dp))
            )
            StatusPill(label = "MODO EXCLUSIVO PS4 (CNT 7F 43 4E 54)", accentColor = CobaltPrimaryBright)
            Text(
                text = if (hasSearchOrFilter) "Nenhum jogo PS4 encontrado" else "Sua coleção PS4 começa aqui",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = if (hasSearchOrFilter) {
                    "Limpe a busca ou ajuste o filtro acima."
                } else {
                    "Selecione uma pasta com arquivos .pkg de PS4 para reconhecer capas, metadados Orbis e preparar a ponte C++ (x86_64 → ARM64 / Vulkan)."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasSearchOrFilter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScanFolder,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF040711)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Escanear pasta", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onImportPkg,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CobaltPrimaryBright.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CobaltPrimaryBright),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Abrir .pkg")
                    }
                }
            }
        }
    }
}
