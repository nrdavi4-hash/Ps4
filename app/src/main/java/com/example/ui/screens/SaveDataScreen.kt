package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.pkg.formatByteSize
import com.example.core.savedata.SaveDataRootInfo
import com.example.core.savedata.SaveDataSlot
import com.example.ui.components.ConsoleCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily

@Composable
fun SaveDataScreen(
    saveDataInfo: SaveDataRootInfo,
    onRefresh: () -> Unit,
    onLinkExternalFolder: (Uri) -> Unit,
    onUnlinkExternalFolder: () -> Unit,
    onCreateSlot: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onExportSlot: (String, Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newTitleId by remember { mutableStateOf("CUSA00001") }
    var slotToExport by remember { mutableStateOf<String?>(null) }
    var slotToDelete by remember { mutableStateOf<SaveDataSlot?>(null) }

    val externalFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) onLinkExternalFolder(uri) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val titleId = slotToExport
        if (uri != null && titleId != null) {
            onExportSlot(titleId, uri)
        }
        slotToExport = null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Diretório de Save Data",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${saveDataInfo.slots.size} slot(s) • ${formatByteSize(saveDataInfo.totalBytes)} em disco",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("savedata_refresh_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Atualizar diretórios")
                }
            }
        }

        // Configuração dos diretórios raiz (Interno + SAF externo opcional)
        item(key = "root_card") {
            ConsoleCard(borderColor = CyanSecondary.copy(alpha = 0.45f)) {
                SectionHeader(
                    title = "Caminhos de Armazenamento",
                    subtitle = "Estrutura isolada por Title ID",
                    icon = Icons.Outlined.Folder
                )
                Spacer(modifier = Modifier.height(10.dp))
                KeyValueRow("Diretório Interno", saveDataInfo.internalRootPath)
                KeyValueRow("Espelho SAF Externo", saveDataInfo.externalSafLabel, monospaceValue = false)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { externalFolderLauncher.launch(null) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("link_savedata_saf_button")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (saveDataInfo.externalSafUri == null) "Vincular SAF" else "Trocar SAF",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("create_savedata_slot_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Novo Slot", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (saveDataInfo.externalSafUri != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onUnlinkExternalFolder,
                        modifier = Modifier.testTag("unlink_savedata_saf_button")
                    ) {
                        Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Desvincular pasta externa")
                    }
                }
            }
        }

        if (saveDataInfo.slots.isEmpty()) {
            item(key = "empty_slots") {
                ConsoleCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Save,
                            contentDescription = null,
                            tint = CyanBright,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Nenhum slot de Save Data ainda",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Crie um slot por Title ID manualmente ou execute o pré-voo de um pacote .pkg para montar automaticamente sua pasta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(saveDataInfo.slots, key = { it.titleId }) { slot ->
                SaveSlotCard(
                    slot = slot,
                    onExport = {
                        slotToExport = slot.titleId
                        exportLauncher.launch(null)
                    },
                    onDeleteRequest = { slotToDelete = slot }
                )
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Criar Slot de Save Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Informe o Title ID do jogo ou aplicativo (ex.: CUSA00001 ou NPUB30001).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newTitleId,
                        onValueChange = { newTitleId = it.uppercase() },
                        singleLine = true,
                        label = { Text("Title ID") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_slot_title_id_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateSlot(newTitleId)
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_slot_button")
                ) {
                    Text("Criar pasta")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    slotToDelete?.let { slot ->
        AlertDialog(
            onDismissRequest = { slotToDelete = null },
            title = { Text("Excluir ${slot.titleId}?") },
            text = {
                Text("Todos os ${slot.fileCount} arquivo(s) dentro desta pasta local serão apagados permanentemente.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSlot(slot.titleId)
                        slotToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { slotToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SaveSlotCard(
    slot: SaveDataSlot,
    onExport: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    ConsoleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slot.titleId,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = CyanBright
                )
                Text(
                    text = "${slot.fileCount} arquivo(s) • ${formatByteSize(slot.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(label = "Montado", accentColor = EmeraldSuccess)
        }
        if (slot.files.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = BorderSubtle)
            Spacer(modifier = Modifier.height(6.dp))
            slot.files.take(6).forEach { file ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = file.relativePath,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatByteSize(file.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onExport,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderStrong),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("export_slot_${slot.titleId}")
            ) {
                Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Exportar Backup")
            }
            IconButton(
                onClick = onDeleteRequest,
                modifier = Modifier.testTag("delete_slot_${slot.titleId}")
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Excluir slot ${slot.titleId}",
                    tint = CrimsonError
                )
            }
        }
    }
}
