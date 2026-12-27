package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.pkg.PkgFormat
import com.example.core.pkg.PkgMetadata
import com.example.core.pkg.formatByteSize
import com.example.ui.components.ConsoleCard
import com.example.ui.components.HexDumpView
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily

@Composable
fun PackageDetailScreen(
    pkg: PkgMetadata,
    isLaunching: Boolean,
    onBack: () -> Unit,
    onPlayGame: (PkgMetadata) -> Unit,
    onLaunchBridge: (PkgMetadata) -> Unit,
    onUpdateCoverArt: (String, Uri) -> Unit,
    onCreateSaveSlot: (String) -> Unit,
    onDeleteFromLibrary: (String) -> Unit,
    onOpenBridgeLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateCoverArt(pkg.uriString, uri)
        }
    }
    val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }

    val accent = when (pkg.format) {
        PkgFormat.PS4_CNT -> CobaltPrimary
        PkgFormat.PS3_PKG -> CyanSecondary
        PkgFormat.UNKNOWN -> AmberWarning
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Barra superior do detalhe
        item(key = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar para biblioteca"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pkg.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = pkg.titleId,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanBright
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onDeleteFromLibrary(pkg.uriString)
                        onBack()
                    },
                    modifier = Modifier.testTag("detail_delete_button")
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Remover pacote da lista",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Card da capa reconhecida + seletor via Photo Picker
        item(key = "cover_card") {
            ConsoleCard(borderColor = accent.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.14f)),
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
                                contentDescription = "Sem capa detectada",
                                tint = accent,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = if (coverFile != null) pkg.coverSource.ifBlank { "Capa reconhecida" } else "Sem capa detectada",
                            accentColor = if (coverFile != null) EmeraldSuccess else AmberWarning
                        )
                        Text(
                            text = if (coverFile != null) {
                                "Capa carregada automaticamente ou definida manualmente."
                            } else {
                                "Nenhuma ICON0.PNG ou capa foi encontrada no .pkg ou na pasta. Você pode escolher uma manualmente."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderStrong),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pick_cover_art_button")
                        ) {
                            Icon(
                                Icons.Outlined.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (coverFile != null) "Trocar capa" else "Escolher capa")
                        }
                    }
                }
            }
        }

        // Card de ação principal: Jogar / Ponte de Execução
        item(key = "launch_card") {
            ConsoleCard(borderColor = accent.copy(alpha = 0.55f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(label = pkg.format.label, accentColor = accent)
                    StatusPill(
                        label = if (pkg.isValidHeader) "Assinatura válida" else "Header desconhecido",
                        accentColor = if (pkg.isValidHeader) EmeraldSuccess else AmberWarning
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = pkg.format.architectureHint,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pkg.parseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onPlayGame(pkg) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("play_game_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jogar (Abrir Tela de Execução)")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onLaunchBridge(pkg) },
                    enabled = !isLaunching,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanSecondary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("prepare_bridge_launch_button")
                ) {
                    if (isLaunching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CyanBright,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Executando pré-voo da ponte…")
                    } else {
                        Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Validar Pré-voo da Ponte")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCreateSaveSlot(pkg.titleId) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_create_savedata_button")
                    ) {
                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Criar Save Data", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenBridgeLogs,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_open_logs_button")
                    ) {
                        Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ver Console", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Metadados binários estruturados do cabeçalho .pkg
        item(key = "metadata_table") {
            ConsoleCard {
                SectionHeader(
                    title = "Metadados do Cabeçalho .pkg",
                    subtitle = "Extraídos diretamente do stream binário",
                    icon = Icons.Outlined.DataObject
                )
                Spacer(modifier = Modifier.height(8.dp))
                KeyValueRow("Arquivo", pkg.fileName, monospaceValue = false)
                KeyValueRow("Origem", pkg.folderPath.ifBlank { "SAF Document" }, monospaceValue = false)
                KeyValueRow("Tamanho", "${formatByteSize(pkg.fileSizeBytes)} (${pkg.fileSizeBytes} B)")
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                KeyValueRow("Magic Bytes", pkg.magicBytesHex)
                KeyValueRow("Title ID", pkg.titleId)
                KeyValueRow("Content ID", pkg.contentId)
                KeyValueRow("Versão / Rev.", "${pkg.appVersion} (rev ${pkg.revision})")
                KeyValueRow("Categoria", pkg.category)
                KeyValueRow("PKG Type", pkg.pkgTypeHex)
                KeyValueRow("Entradas", pkg.entryCount.toString())
                KeyValueRow("Table Offset", pkg.entryTableOffsetHex)
                KeyValueRow("Data Offset", pkg.dataOffsetHex)
                KeyValueRow("Data Size", formatByteSize(pkg.dataSizeBytes))
                KeyValueRow("DRM Type", pkg.drmTypeHex)
                KeyValueRow("Content Flags", pkg.contentFlagsHex)
            }
        }

        // Tabela PARAM.SFO se detectada em claro
        if (pkg.sfoEntries.isNotEmpty()) {
            item(key = "sfo_table") {
                ConsoleCard(borderColor = CyanSecondary.copy(alpha = 0.45f)) {
                    SectionHeader(
                        title = "PARAM.SFO Embutido",
                        subtitle = "${pkg.sfoEntries.size} chave(s) legíveis encontradas",
                        icon = Icons.Outlined.Description
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    pkg.sfoEntries.forEach { entry ->
                        KeyValueRow(
                            key = "${entry.key} (${entry.format})",
                            value = entry.value
                        )
                    }
                }
            }
        }

        // Hex Dump dos primeiros 64 bytes
        item(key = "hex_dump") {
            ConsoleCard {
                SectionHeader(
                    title = "Hex Dump (Primeiros 64 bytes)",
                    subtitle = "Inspeção crua de assinatura e flags",
                    icon = Icons.Outlined.Memory
                )
                Spacer(modifier = Modifier.height(10.dp))
                HexDumpView(hexDump = pkg.headerHexDump)
            }
        }

        item(key = "bottom_note") {
            ConsoleCard {
                Text(
                    text = "Acoplamento nativo",
                    style = MaterialTheme.typography.titleSmall,
                    color = CyanBright
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Quando libpkg_cpu_translator.so e libpkg_gpu_translator.so forem empacotadas via NDK/CMake em app/src/main/jniLibs/arm64-v8a/, o botão acima transferirá o descritor e a Surface Vulkan diretamente aos hooks em NativeBridgeBindings.kt.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
