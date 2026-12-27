package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.bridge.BridgeLaunchReport
import com.example.core.bridge.BridgeLogEntry
import com.example.core.bridge.BridgeLogLevel
import com.example.core.bridge.BridgeModuleStatus
import com.example.core.bridge.HookState
import com.example.ui.components.ConsoleCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBackground

@Composable
fun BridgeScreen(
    modules: List<BridgeModuleStatus>,
    lastReport: BridgeLaunchReport?,
    logs: List<BridgeLogEntry>,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "Ponte de Execução",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Arquitetura modular para tradução de instruções (CPU/JIT) e gráficos (Vulkan)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Último relatório de pré-voo
        if (lastReport != null) {
            item(key = "last_report") {
                ConsoleCard(borderColor = CobaltPrimary.copy(alpha = 0.55f)) {
                    SectionHeader(
                        title = "Último Pré-voo Executado",
                        subtitle = lastReport.packageTitle,
                        icon = Icons.Outlined.DeveloperBoard,
                        trailing = {
                            StatusPill(
                                label = lastReport.titleId,
                                accentColor = CyanBright,
                                showDot = false
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KeyValueRow("Estágio", lastReport.stage.label, monospaceValue = false)
                    KeyValueRow("Save Data", lastReport.saveDirMountedPath)
                    KeyValueRow("Botões mapeados", "${lastReport.boundButtonsCount}")
                    KeyValueRow("Hook CPU", if (lastReport.cpuHookReady) "Inicializado" else "Falhou", monospaceValue = false)
                    KeyValueRow("Hook GPU", if (lastReport.gpuHookReady) "Inicializado" else "Falhou", monospaceValue = false)
                }
            }
        }

        // Módulos e pontos exatos de acoplamento
        item(key = "modules_header") {
            SectionHeader(
                title = "Camadas e Pontos de Acoplamento",
                subtitle = "Bibliotecas nativas devem ser empacotadas via NDK/CMake no APK",
                icon = Icons.Outlined.DeveloperBoard
            )
        }

        items(modules, key = { it.name }) { mod ->
            val stateColor = when (mod.state) {
                HookState.NATIVE_LINKED -> EmeraldSuccess
                HookState.DIAGNOSTIC_STUB -> AmberWarning
                HookState.ERROR -> CrimsonError
            }
            ConsoleCard(borderColor = stateColor.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = mod.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(label = mod.state.label, accentColor = stateColor)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = mod.roleDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                KeyValueRow("Biblioteca alvo", mod.libraryTarget)
                KeyValueRow("Ponto JNI / Kotlin", mod.integrationPoint)
            }
        }

        // Console de logs em tempo real
        item(key = "console_header") {
            SectionHeader(
                title = "Console de Diagnóstico",
                subtitle = "${logs.size} evento(s) registrados nesta sessão",
                icon = Icons.Outlined.Terminal,
                trailing = {
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("clear_logs_button")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Limpar console de diagnóstico"
                        )
                    }
                }
            )
        }

        item(key = "console_box") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBackground,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (logs.isEmpty()) {
                        Text(
                            text = "Nenhum evento registrado.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        logs.asReversed().forEach { entry ->
                            val color = when (entry.level) {
                                BridgeLogLevel.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                                BridgeLogLevel.SUCCESS -> EmeraldSuccess
                                BridgeLogLevel.WARNING -> AmberWarning
                                BridgeLogLevel.ERROR -> CrimsonError
                            }
                            Text(
                                text = "[${entry.timestamp}] [${entry.tag}] ${entry.message}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                ),
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}
