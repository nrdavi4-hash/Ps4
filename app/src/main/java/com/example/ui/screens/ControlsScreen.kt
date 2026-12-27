package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.input.ButtonGroup
import com.example.core.input.ConsoleButton
import com.example.core.input.ControllerProfile
import com.example.core.input.InputMappingConfig
import com.example.core.input.TouchOverlayStyle
import com.example.core.input.keyCodeToReadableName
import com.example.ui.components.ConsoleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ButtonCircleCoral
import com.example.ui.theme.ButtonCrossBlue
import com.example.ui.theme.ButtonSquareViolet
import com.example.ui.theme.ButtonTriangleMint
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceHigh

@Composable
fun ControlsScreen(
    config: InputMappingConfig,
    capturingButton: ConsoleButton?,
    lastCapturedKey: String?,
    onSelectProfile: (ControllerProfile) -> Unit,
    onStartCapture: (ConsoleButton) -> Unit,
    onCancelCapture: () -> Unit,
    onAssignManualKey: (ConsoleButton, Int) -> Unit,
    onUpdateDeadzones: (Float, Float, Float) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onTouchOverlayChange: (Boolean) -> Unit,
    onTouchStyleChange: (TouchOverlayStyle) -> Unit,
    onTouchAppearanceChange: (Float, Float) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                        text = "Mapeamento de Controles",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Salvo localmente via DataStore • pronto para controles Bluetooth/USB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onResetDefaults,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderStrong),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("controls_reset_button")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Padrão")
                }
            }
        }

        // Visualização compacta do gamepad com botões táteis para remapear
        item(key = "gamepad_preview") {
            ConsoleCard(borderColor = CobaltPrimary.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Layout Interativo",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    StatusPill(
                        label = config.profile.displayName,
                        accentColor = if (lastCapturedKey != null) EmeraldSuccess else CyanBright
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Ombros e D-Pad esquerdo
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniShoulderPad("L1", onClick = { onStartCapture(ConsoleButton.L1) })
                            MiniShoulderPad("L2", onClick = { onStartCapture(ConsoleButton.L2) })
                        }
                        DPadCluster(onSelect = onStartCapture)
                    }

                    // Centro: Share / PS / Options
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSystemButton("SHR", onClick = { onStartCapture(ConsoleButton.SHARE) })
                            MiniSystemButton("OPT", onClick = { onStartCapture(ConsoleButton.OPTIONS) })
                        }
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { onStartCapture(ConsoleButton.PS) },
                            shape = CircleShape,
                            color = CobaltContainer,
                            border = BorderStroke(1.dp, CobaltPrimary)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Gamepad,
                                    contentDescription = "Mapear botão PS",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Ombros e botões de ação direito
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniShoulderPad("R1", onClick = { onStartCapture(ConsoleButton.R1) })
                            MiniShoulderPad("R2", onClick = { onStartCapture(ConsoleButton.R2) })
                        }
                        FaceButtonsCluster(onSelect = onStartCapture)
                    }
                }
                if (lastCapturedKey != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Última tecla capturada: $lastCapturedKey",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldSuccess
                    )
                }
            }
        }

        // Seletor de perfis
        item(key = "profiles") {
            ConsoleCard {
                SectionHeader(
                    title = "Perfis Rápidos",
                    subtitle = config.profile.description,
                    icon = Icons.Default.Tune
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ControllerProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = config.profile == profile,
                            onClick = { onSelectProfile(profile) },
                            label = { Text(profile.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltContainer,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_chip_${profile.id}")
                        )
                    }
                }
            }
        }

        // Zonas mortas e opções táteis
        item(key = "deadzones") {
            ConsoleCard {
                SectionHeader(
                    title = "Sensibilidade e Feedback",
                    subtitle = "Ajuste de zonas mortas para analógicos e gatilhos",
                    icon = Icons.Outlined.Vibration
                )
                Spacer(modifier = Modifier.height(10.dp))
                DeadzoneSliderRow(
                    label = "Zona morta — Analógico Esquerdo",
                    value = config.leftStickDeadzone,
                    valueRange = 0.0f..0.45f,
                    onValueChange = { onUpdateDeadzones(it, config.rightStickDeadzone, config.triggerThreshold) }
                )
                DeadzoneSliderRow(
                    label = "Zona morta — Analógico Direito",
                    value = config.rightStickDeadzone,
                    valueRange = 0.0f..0.45f,
                    onValueChange = { onUpdateDeadzones(config.leftStickDeadzone, it, config.triggerThreshold) }
                )
                DeadzoneSliderRow(
                    label = "Limiar de disparo — Gatilhos L2/R2",
                    value = config.triggerThreshold,
                    valueRange = 0.05f..0.60f,
                    onValueChange = { onUpdateDeadzones(config.leftStickDeadzone, config.rightStickDeadzone, it) }
                )
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Vibração / Háptica", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Encaminha eventos de rumble quando suportado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.vibrationEnabled,
                        onCheckedChange = onVibrationChange,
                        modifier = Modifier.testTag("switch_vibration")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Overlay Touch na Tela", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Exibe controles virtuais quando nenhum gamepad estiver conectado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.touchOverlayEnabled,
                        onCheckedChange = onTouchOverlayChange,
                        modifier = Modifier.testTag("switch_touch_overlay")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                Text(
                    text = "Estilo do Touch na Tela (v2.7)",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Text(
                    text = config.touchStyle.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TouchOverlayStyle.entries.forEach { style ->
                        FilterChip(
                            selected = config.touchStyle == style,
                            onClick = { onTouchStyleChange(style) },
                            label = { Text(style.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("touch_style_${style.id}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                DeadzoneSliderRow(
                    label = "Opacidade do Touch",
                    value = config.touchOpacity,
                    valueRange = 0.30f..1.0f,
                    onValueChange = { onTouchAppearanceChange(it, config.touchScale) }
                )
                DeadzoneSliderRow(
                    label = "Escala dos Botões",
                    value = config.touchScale,
                    valueRange = 0.80f..1.25f,
                    onValueChange = { onTouchAppearanceChange(config.touchOpacity, it) }
                )
            }
        }

        // Lista agrupada de mapeamentos
        ButtonGroup.entries.forEach { group ->
            val groupButtons = ConsoleButton.entries.filter { it.group == group }
            item(key = "group_${group.name}") {
                ConsoleCard {
                    SectionHeader(title = group.title)
                    Spacer(modifier = Modifier.height(8.dp))
                    groupButtons.forEachIndexed { idx, btn ->
                        val boundCode = config.bindings[btn] ?: btn.defaultKeyCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onStartCapture(btn) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("bind_row_${btn.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SurfaceHigh,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = btn.shortSymbol,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = buttonTint(btn)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = btn.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianBackground,
                                border = BorderStroke(1.dp, BorderStrong)
                            ) {
                                Text(
                                    text = keyCodeToReadableName(boundCode),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (idx < groupButtons.lastIndex) {
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }

    // Overlay na mesma Window para que MainActivity.dispatchKeyEvent capture botões físicos de controles Bluetooth/USB
    if (capturingButton != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancelCapture
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ConsoleCard(
                borderColor = CyanBright.copy(alpha = 0.7f),
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                StatusPill(label = "AGUARDANDO ENTRADA", accentColor = CyanBright)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Mapear ${capturingButton.label}",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Pressione qualquer botão no controle Bluetooth/USB (ou tecla física) para vincular agora.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Ou escolha um atalho manual:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        KeyEvent.KEYCODE_BUTTON_A to "Btn A",
                        KeyEvent.KEYCODE_BUTTON_B to "Btn B",
                        KeyEvent.KEYCODE_BUTTON_X to "Btn X",
                        KeyEvent.KEYCODE_BUTTON_Y to "Btn Y",
                        KeyEvent.KEYCODE_BUTTON_L1 to "L1",
                        KeyEvent.KEYCODE_BUTTON_R1 to "R1",
                        KeyEvent.KEYCODE_SPACE to "Espaço"
                    ).forEach { (code, label) ->
                        Button(
                            onClick = { onAssignManualKey(capturingButton, code) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(label)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onCancelCapture,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun DeadzoneSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = CyanBright
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = CyanBright,
                activeTrackColor = CobaltPrimary,
                inactiveTrackColor = ObsidianBackground
            )
        )
    }
}

@Composable
private fun MiniShoulderPad(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = SurfaceHigh,
        border = BorderStroke(1.dp, BorderStrong)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}

@Composable
private fun MiniSystemButton(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBackground,
        border = BorderStroke(1.dp, BorderStrong)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = CyanBright)
        }
    }
}

@Composable
private fun DPadCluster(onSelect: (ConsoleButton) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PadCircle("↑", Color.White) { onSelect(ConsoleButton.DPAD_UP) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            PadCircle("←", Color.White) { onSelect(ConsoleButton.DPAD_LEFT) }
            PadCircle("→", Color.White) { onSelect(ConsoleButton.DPAD_RIGHT) }
        }
        PadCircle("↓", Color.White) { onSelect(ConsoleButton.DPAD_DOWN) }
    }
}

@Composable
private fun FaceButtonsCluster(onSelect: (ConsoleButton) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PadCircle("△", ButtonTriangleMint) { onSelect(ConsoleButton.TRIANGLE) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            PadCircle("□", ButtonSquareViolet) { onSelect(ConsoleButton.SQUARE) }
            PadCircle("○", ButtonCircleCoral) { onSelect(ConsoleButton.CIRCLE) }
        }
        PadCircle("✕", ButtonCrossBlue) { onSelect(ConsoleButton.CROSS) }
    }
}

@Composable
private fun PadCircle(symbol: String, tint: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = SurfaceHigh,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
        }
    }
}

private fun buttonTint(button: ConsoleButton): Color = when (button) {
    ConsoleButton.CROSS -> ButtonCrossBlue
    ConsoleButton.CIRCLE -> ButtonCircleCoral
    ConsoleButton.SQUARE -> ButtonSquareViolet
    ConsoleButton.TRIANGLE -> ButtonTriangleMint
    ConsoleButton.L1, ConsoleButton.R1, ConsoleButton.L2, ConsoleButton.R2 -> CyanSecondary
    else -> Color.White
}
