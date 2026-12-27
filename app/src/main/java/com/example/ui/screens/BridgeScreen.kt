package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Code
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.bridge.BridgeLaunchReport
import com.example.core.bridge.BridgeLogEntry
import com.example.core.bridge.BridgeLogLevel
import com.example.core.bridge.BridgeModuleStatus
import com.example.core.bridge.HookState
import com.example.core.bridge.NativeBridgeBindings
import com.example.ui.components.ConsoleCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CobaltPrimaryBright
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceHigh

@Composable
fun BridgeScreen(
    modules: List<BridgeModuleStatus>,
    lastReport: BridgeLaunchReport?,
    logs: List<BridgeLogEntry>,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF091530), ObsidianBackground, ObsidianBackground)
                )
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pipeline C++ PS4",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    StatusPill(label = "ORBIS • NDK", accentColor = CobaltPrimaryBright, showDot = false)
                }
                Text(
                    text = "Fluxo nativo exclusivo para PS4 CNT (x86_64 → ARM64 / GNM → Vulkan 1.3)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Diagrama visual do fluxo C++
        item(key = "pipeline_diagram") {
            ConsoleCard(borderColor = CobaltPrimaryBright.copy(alpha = 0.45f)) {
                Text(
                    text = "Fluxo de Execução Nativo",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PipelineNode("PS4 .pkg", "POSIX FD", EmeraldSuccess)
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    PipelineNode(
                        "ps4_cpu.so",
                        if (NativeBridgeBindings.isCpuLibraryLoaded) "Ativo" else "NDK Ready",
                        if (NativeBridgeBindings.isCpuLibraryLoaded) EmeraldSuccess else AmberWarning
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    PipelineNode(
                        "ps4_gpu.so",
                        if (NativeBridgeBindings.isGpuLibraryLoaded) "Ativo" else "NDK Ready",
                        if (NativeBridgeBindings.isGpuLibraryLoaded) EmeraldSuccess else AmberWarning
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    PipelineNode("Vulkan 1.3", "SurfaceView", CobaltPrimaryBright)
                }
            }
        }

        // Fontes C++ gerados no projeto
        item(key = "cpp_files") {
            ConsoleCard {
                SectionHeader(
                    title = "Fontes C++ Gerados (app/src/main/cpp/)",
                    subtitle = "Prontos para compilar com Android NDK + CMake 3.22+",
                    icon = Icons.Outlined.Code
                )
                Spacer(modifier = Modifier.height(8.dp))
                KeyValueRow("CMakeLists.txt", "Gera ps4_cpu_translator + ps4_gpu_translator")
                KeyValueRow("ps4_common.h", "Magic CNT, Big-Endian e DualShock4State")
                KeyValueRow("ps4_cpu_bridge.cpp", "JNI Init, ParsePkgFd, Input DS4, Syscalls")
                KeyValueRow("ps4_gpu_bridge.cpp", "ANativeWindow, SPIR-V cache e GNM→Vulkan")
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
                    KeyValueRow("Botões DS4", "${lastReport.boundButtonsCount}")
                    KeyValueRow("Hook CPU", if (lastReport.cpuHookReady) "Pronto" else "Erro", monospaceValue = false)
                    KeyValueRow("Hook GPU", if (lastReport.gpuHookReady) "Pronto" else "Erro", monospaceValue = false)
                }
            }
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
                KeyValueRow("Biblioteca", mod.libraryTarget)
                KeyValueRow("Ponto JNI", mod.integrationPoint)
            }
        }

        // Console de diagnóstico
        item(key = "console_header") {
            SectionHeader(
                title = "Console JNI / Orbis",
                subtitle = "${logs.size} evento(s) nesta sessão",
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

@Composable
private fun PipelineNode(
    title: String,
    subtitle: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}
