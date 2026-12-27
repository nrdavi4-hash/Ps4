package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.input.ConsoleButton
import com.example.core.input.InputMappingConfig
import com.example.core.input.TouchOverlayStyle
import com.example.ui.theme.ButtonCircleCoral
import com.example.ui.theme.ButtonCrossBlue
import com.example.ui.theme.ButtonSquareViolet
import com.example.ui.theme.ButtonTriangleMint
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CobaltPrimaryBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceHigh
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Novo overlay de controles virtuais v2.7 (landscape) com 3 estilos:
 * - DUALSENSE_GLASS: translúcido glassmórfico com Touchpad DualSense central e analógicos duplos (L3/R3)
 * - PRO_MINIMAL: contornos ultra-leves para máxima área de vídeo
 * - CLASSIC_ARCADE: botões maiores de alto contraste
 */
@Composable
fun VirtualTouchOverlay(
    inputConfig: InputMappingConfig,
    pressedButtons: Set<ConsoleButton>,
    onButtonChanged: (ConsoleButton, Boolean) -> Unit,
    onAnalogChanged: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val style = inputConfig.touchStyle
    val scale = inputConfig.touchScale.coerceIn(0.80f, 1.25f)

    val triggerPress: (ConsoleButton, Boolean, Boolean) -> Unit = { btn, pressed, strong ->
        if (pressed && inputConfig.vibrationEnabled) {
            haptics.performHapticFeedback(
                if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
        onButtonChanged(btn, pressed)
    }

    val faceSize = (if (style == TouchOverlayStyle.CLASSIC_ARCADE) 56f else 50f) * scale
    val dpadArm = (if (style == TouchOverlayStyle.CLASSIC_ARCADE) 48f else 44f) * scale
    val stickOuter = (if (style == TouchOverlayStyle.CLASSIC_ARCADE) 88f else 78f) * scale

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(inputConfig.touchOpacity.coerceIn(0.30f, 1.0f))
            .displayCutoutPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        // Faixa superior de gatilhos curvos + Touchpad DualSense
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurvedShoulderTrigger(
                    label = "L2",
                    style = style,
                    pressed = ConsoleButton.L2 in pressedButtons,
                    width = (74f * scale).dp,
                    onPressChanged = { triggerPress(ConsoleButton.L2, it, false) }
                )
                CurvedShoulderTrigger(
                    label = "L1",
                    style = style,
                    pressed = ConsoleButton.L1 in pressedButtons,
                    width = (68f * scale).dp,
                    onPressChanged = { triggerPress(ConsoleButton.L1, it, false) }
                )
            }

            // Touchpad central exclusivo PS4 / DualSense
            DualSenseTouchpadKey(
                style = style,
                pressed = ConsoleButton.TOUCHPAD in pressedButtons,
                onPressChanged = { triggerPress(ConsoleButton.TOUCHPAD, it, true) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurvedShoulderTrigger(
                    label = "R1",
                    style = style,
                    pressed = ConsoleButton.R1 in pressedButtons,
                    width = (68f * scale).dp,
                    onPressChanged = { triggerPress(ConsoleButton.R1, it, false) }
                )
                CurvedShoulderTrigger(
                    label = "R2",
                    style = style,
                    pressed = ConsoleButton.R2 in pressedButtons,
                    width = (74f * scale).dp,
                    onPressChanged = { triggerPress(ConsoleButton.R2, it, false) }
                )
            }
        }

        // Zona inferior ergonômica: [D-Pad + L3]  [SHR / PS / OPT]  [R3 + ✕○□△]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                UnifiedDPadCross(
                    style = style,
                    armSize = dpadArm.dp,
                    pressedButtons = pressedButtons,
                    onButtonChanged = { btn, down -> triggerPress(btn, down, false) }
                )
                FloatingAnalogStick(
                    label = "L3",
                    style = style,
                    outerSize = stickOuter.dp,
                    deadzone = inputConfig.leftStickDeadzone,
                    onMoved = { x, y -> onAnalogChanged("left", x, y) }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                CompactSystemPill(
                    label = "SHR",
                    style = style,
                    pressed = ConsoleButton.SHARE in pressedButtons,
                    onPressChanged = { triggerPress(ConsoleButton.SHARE, it, false) }
                )
                CompactSystemPill(
                    label = "PS",
                    style = style,
                    pressed = ConsoleButton.PS in pressedButtons,
                    accent = CobaltPrimaryBright,
                    onPressChanged = { triggerPress(ConsoleButton.PS, it, true) }
                )
                CompactSystemPill(
                    label = "OPT",
                    style = style,
                    pressed = ConsoleButton.OPTIONS in pressedButtons,
                    onPressChanged = { triggerPress(ConsoleButton.OPTIONS, it, false) }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                FloatingAnalogStick(
                    label = "R3",
                    style = style,
                    outerSize = stickOuter.dp,
                    deadzone = inputConfig.rightStickDeadzone,
                    onMoved = { x, y -> onAnalogChanged("right", x, y) }
                )
                DiamondFaceCluster(
                    style = style,
                    buttonSize = faceSize.dp,
                    pressedButtons = pressedButtons,
                    onButtonChanged = { btn, down -> triggerPress(btn, down, true) }
                )
            }
        }
    }
}

@Composable
private fun CurvedShoulderTrigger(
    label: String,
    style: TouchOverlayStyle,
    pressed: Boolean,
    width: Dp,
    onPressChanged: (Boolean) -> Unit
) {
    val bg = when {
        pressed -> CobaltPrimary.copy(alpha = 0.85f)
        style == TouchOverlayStyle.PRO_MINIMAL -> Color.Transparent
        style == TouchOverlayStyle.CLASSIC_ARCADE -> SurfaceHigh.copy(alpha = 0.92f)
        else -> Color(0xFF0A1630).copy(alpha = 0.52f)
    }
    val border = when {
        pressed -> CyanBright
        style == TouchOverlayStyle.PRO_MINIMAL -> Color.White.copy(alpha = 0.35f)
        else -> CobaltPrimaryBright.copy(alpha = 0.48f)
    }

    Surface(
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
        color = bg,
        border = BorderStroke(if (pressed) 2.dp else 1.dp, border),
        modifier = Modifier
            .width(width)
            .height(48.dp)
            .pointerInput(label) {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        tryAwaitRelease()
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (pressed) Color.White else Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun DualSenseTouchpadKey(
    style: TouchOverlayStyle,
    pressed: Boolean,
    onPressChanged: (Boolean) -> Unit
) {
    val bg = when {
        pressed -> CobaltPrimary.copy(alpha = 0.55f)
        style == TouchOverlayStyle.PRO_MINIMAL -> Color.Transparent
        else -> ObsidianBackground.copy(alpha = 0.42f)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = if (pressed) 1.5.dp else 1.dp,
            color = if (pressed) CyanBright else Color.White.copy(alpha = 0.25f)
        ),
        modifier = Modifier
            .width(126.dp)
            .height(44.dp)
            .pointerInput("touchpad") {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        tryAwaitRelease()
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (pressed) CyanBright else CobaltPrimaryBright.copy(alpha = 0.65f))
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "TOUCHPAD",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun UnifiedDPadCross(
    style: TouchOverlayStyle,
    armSize: Dp,
    pressedButtons: Set<ConsoleButton>,
    onButtonChanged: (ConsoleButton, Boolean) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DPadSegment("▲", style, armSize, ConsoleButton.DPAD_UP in pressedButtons) {
            onButtonChanged(ConsoleButton.DPAD_UP, it)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            DPadSegment("◀", style, armSize, ConsoleButton.DPAD_LEFT in pressedButtons) {
                onButtonChanged(ConsoleButton.DPAD_LEFT, it)
            }
            Box(
                modifier = Modifier
                    .size(armSize * 0.72f)
                    .clip(CircleShape)
                    .background(
                        if (style == TouchOverlayStyle.PRO_MINIMAL) Color.Transparent
                        else ObsidianBackground.copy(alpha = 0.48f)
                    )
            )
            DPadSegment("▶", style, armSize, ConsoleButton.DPAD_RIGHT in pressedButtons) {
                onButtonChanged(ConsoleButton.DPAD_RIGHT, it)
            }
        }
        DPadSegment("▼", style, armSize, ConsoleButton.DPAD_DOWN in pressedButtons) {
            onButtonChanged(ConsoleButton.DPAD_DOWN, it)
        }
    }
}

@Composable
private fun DPadSegment(
    symbol: String,
    style: TouchOverlayStyle,
    size: Dp,
    pressed: Boolean,
    onPressChanged: (Boolean) -> Unit
) {
    val bg = when {
        pressed -> CobaltPrimaryBright.copy(alpha = 0.55f)
        style == TouchOverlayStyle.PRO_MINIMAL -> Color.Transparent
        style == TouchOverlayStyle.CLASSIC_ARCADE -> SurfaceHigh.copy(alpha = 0.90f)
        else -> Color(0xFF0A1630).copy(alpha = 0.50f)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, if (pressed) Color.White else Color.White.copy(alpha = 0.28f)),
        modifier = Modifier
            .size(size)
            .pointerInput(symbol) {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        tryAwaitRelease()
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.labelLarge,
                color = if (pressed) Color.White else Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun DiamondFaceCluster(
    style: TouchOverlayStyle,
    buttonSize: Dp,
    pressedButtons: Set<ConsoleButton>,
    onButtonChanged: (ConsoleButton, Boolean) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassFaceButton("△", ButtonTriangleMint, style, buttonSize, ConsoleButton.TRIANGLE in pressedButtons) {
            onButtonChanged(ConsoleButton.TRIANGLE, it)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSize * 0.55f)) {
            GlassFaceButton("□", ButtonSquareViolet, style, buttonSize, ConsoleButton.SQUARE in pressedButtons) {
                onButtonChanged(ConsoleButton.SQUARE, it)
            }
            GlassFaceButton("○", ButtonCircleCoral, style, buttonSize, ConsoleButton.CIRCLE in pressedButtons) {
                onButtonChanged(ConsoleButton.CIRCLE, it)
            }
        }
        GlassFaceButton("✕", ButtonCrossBlue, style, buttonSize, ConsoleButton.CROSS in pressedButtons) {
            onButtonChanged(ConsoleButton.CROSS, it)
        }
    }
}

@Composable
private fun GlassFaceButton(
    symbol: String,
    accent: Color,
    style: TouchOverlayStyle,
    size: Dp,
    pressed: Boolean,
    onPressChanged: (Boolean) -> Unit
) {
    val bg = when {
        pressed -> accent.copy(alpha = 0.62f)
        style == TouchOverlayStyle.PRO_MINIMAL -> Color.Transparent
        style == TouchOverlayStyle.CLASSIC_ARCADE -> SurfaceHigh.copy(alpha = 0.90f)
        else -> Color(0xFF0A1630).copy(alpha = 0.52f)
    }
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(if (pressed) 2.dp else 1.25.dp, if (pressed) Color.White else accent.copy(alpha = 0.72f)),
        modifier = Modifier
            .size(size)
            .pointerInput(symbol) {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        tryAwaitRelease()
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (pressed) Color.White else accent
            )
        }
    }
}

@Composable
private fun CompactSystemPill(
    label: String,
    style: TouchOverlayStyle,
    pressed: Boolean,
    accent: Color = CyanBright,
    onPressChanged: (Boolean) -> Unit
) {
    val bg = when {
        pressed -> accent.copy(alpha = 0.45f)
        style == TouchOverlayStyle.PRO_MINIMAL -> Color.Transparent
        else -> ObsidianBackground.copy(alpha = 0.62f)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, if (pressed) Color.White else accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .height(48.dp)
            .width(56.dp)
            .pointerInput(label) {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        tryAwaitRelease()
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (pressed) Color.White else accent
            )
        }
    }
}

@Composable
private fun FloatingAnalogStick(
    label: String,
    style: TouchOverlayStyle,
    outerSize: Dp,
    deadzone: Float,
    onMoved: (Float, Float) -> Unit
) {
    val maxOffsetPx = with(LocalDensity.current) { (outerSize * 0.30f).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(outerSize)
            .clip(CircleShape)
            .background(
                if (style == TouchOverlayStyle.PRO_MINIMAL) {
                    Brush.radialGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.08f)))
                } else {
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF0A1630).copy(alpha = 0.25f),
                            Color(0xFF0A1630).copy(alpha = 0.68f)
                        )
                    )
                }
            )
            .border(
                width = if (isActive) 1.75.dp else 1.dp,
                color = if (isActive) CyanBright else Color.White.copy(alpha = 0.32f),
                shape = CircleShape
            )
            .pointerInput(maxOffsetPx, deadzone) {
                detectDragGestures(
                    onDragStart = { isActive = true },
                    onDragEnd = {
                        isActive = false
                        knobOffset = Offset.Zero
                        onMoved(0f, 0f)
                    },
                    onDragCancel = {
                        isActive = false
                        knobOffset = Offset.Zero
                        onMoved(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        knobOffset = if (dist > maxOffsetPx) {
                            Offset(raw.x / dist * maxOffsetPx, raw.y / dist * maxOffsetPx)
                        } else {
                            raw
                        }
                        val nx = (knobOffset.x / maxOffsetPx).coerceIn(-1f, 1f)
                        val ny = (knobOffset.y / maxOffsetPx).coerceIn(-1f, 1f)
                        val mag = hypot(nx, ny)
                        onMoved(if (mag < deadzone) 0f else nx, if (mag < deadzone) 0f else ny)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(outerSize * 0.48f),
            shape = CircleShape,
            color = if (isActive) CobaltPrimary.copy(alpha = 0.80f) else SurfaceHigh.copy(alpha = 0.78f),
            border = BorderStroke(1.25.dp, if (isActive) Color.White else CyanBright.copy(alpha = 0.65f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}
