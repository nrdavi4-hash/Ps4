package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.bridge.NativeBridgeBindings
import com.example.core.input.InputMappingConfig
import com.example.core.pkg.PkgMetadata
import com.example.core.pkg.formatByteSize
import com.example.ui.components.ConsoleCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBackground
import java.io.File

/**
 * Menu de Play intermediário: exibe a capa em destaque, checklist rápido
 * de Save Data / Controles / Ponte e o botão explícito "Iniciar Jogo"
 * que aciona o modo deitado (landscape) em tela cheia.
 */
@Composable
fun PlayMenuScreen(
    pkg: PkgMetadata,
    inputConfig: InputMappingConfig,
    hasSaveSlot: Boolean,
    onBack: () -> Unit,
    onStartGame: () -> Unit,
    onToggleTouchOverlay: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onOpenControls: () -> Unit,
    onOpenBridgeLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }
    val nativeLinked = NativeBridgeBindings.isCpuLibraryLoaded && NativeBridgeBindings.isGpuLibraryLoaded

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        if (coverFile != null) {
            AsyncImage(
                model = coverFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.22f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBackground.copy(alpha = 0.72f),
                            ObsidianBackground.copy(alpha = 0.90f),
                            ObsidianBackground
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Topo com voltar
            item(key = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("play_menu_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Menu de Play",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Ao iniciar, a tela ficará deitada em tela cheia",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanBright
                        )
                    }
                }
            }

            // Capa e resumo do jogo
            item(key = "hero_cover") {
                ConsoleCard(borderColor = CobaltPrimary.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(CobaltPrimary.copy(alpha = 0.14f))
                                .border(1.dp, CyanSecondary.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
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
                                    contentDescription = "Sem capa",
                                    tint = CyanBright,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = pkg.displayTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pkg.titleId} • ${formatByteSize(pkg.fileSizeBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanBright
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(label = pkg.format.label, accentColor = CobaltPrimary, showDot = false)
                                StatusPill(
                                    label = "Modo Paisagem",
                                    accentColor = EmeraldSuccess,
                                    showDot = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onStartGame,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("start_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Iniciar Jogo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = "Rotação horizontal automática",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Checklist pré-execução
            item(key = "checklist") {
                ConsoleCard {
                    Text(
                        text = "Verificação antes de iniciar",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CheckRow(
                        label = "Cabeçalho .pkg",
                        detail = if (pkg.isValidHeader) "${pkg.magicBytesHex} (${pkg.format.label})" else "Assinatura não padrão (${pkg.magicBytesHex})",
                        ok = pkg.isValidHeader
                    )
                    CheckRow(
                        label = "Diretório Save Data",
                        detail = if (hasSaveSlot) "Slot ${pkg.titleId} pronto" else "Será criado automaticamente ao iniciar",
                        ok = true
                    )
                    CheckRow(
                        label = "Perfil de Controles",
                        detail = "${inputConfig.profile.displayName} (${inputConfig.bindings.size} botões)",
                        ok = true
                    )
                    CheckRow(
                        label = "Bibliotecas Nativas CPU/GPU",
                        detail = if (nativeLinked) "Acopladas (.so carregadas)" else "Modo diagnóstico (Surface + controles prontos)",
                        ok = nativeLinked
                    )
                }
            }

            // Opções rápidas da sessão
            item(key = "session_opts") {
                ConsoleCard {
                    Text(
                        text = "Configurações rápidas da partida",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Controles virtuais na tela", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text(
                                "Exibe D-Pad, analógico e botões ✕ ○ □ △ ao iniciar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = inputConfig.touchOverlayEnabled,
                            onCheckedChange = onToggleTouchOverlay,
                            modifier = Modifier.testTag("play_menu_touch_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Vibração háptica", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text(
                                "Resposta tátil ao pressionar os controles virtuais",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = inputConfig.vibrationEnabled,
                            onCheckedChange = onToggleVibration,
                            modifier = Modifier.testTag("play_menu_vibration_switch")
                        )
                    }
                }
            }

            // Atalhos auxiliares
            item(key = "shortcuts") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenControls,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Gamepad, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Controles")
                    }
                    OutlinedButton(
                        onClick = onOpenBridgeLogs,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ponte / Logs")
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(
    label: String,
    detail: String,
    ok: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (ok) EmeraldSuccess else AmberWarning,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
