package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.core.bridge.NativeBridgeBindings
import com.example.core.input.ConsoleButton
import com.example.core.input.InputMappingConfig
import com.example.core.pkg.PkgMetadata
import com.example.ui.components.ConsoleCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldSuccess
import com.example.core.input.TouchOverlayStyle
import com.example.ui.components.VirtualTouchOverlay
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBackground
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import java.io.File

/**
 * Tela de execução de jogo com SurfaceView real (ANativeWindow/Vulkan-ready),
 * overlay de controles virtuais sensíveis ao toque + vibração háptica,
 * leitura simultânea de gamepad Bluetooth/USB e HUD de diagnóstico honesto.
 */
@Composable
fun GamePlayScreen(
    pkg: PkgMetadata,
    inputConfig: InputMappingConfig,
    pressedButtons: Set<ConsoleButton>,
    lastInputLabel: String,
    surfaceStatus: String,
    onSurfaceCreated: (Surface) -> Unit,
    onSurfaceDestroyed: () -> Unit,
    onVirtualButtonChanged: (ConsoleButton, Boolean) -> Unit,
    onVirtualAnalogChanged: (String, Float, Float) -> Unit,
    onToggleTouchOverlay: () -> Unit,
    onChangeTouchStyle: (TouchOverlayStyle) -> Unit,
    onOpenLogs: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPaused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val nativeLinked = NativeBridgeBindings.isCpuLibraryLoaded && NativeBridgeBindings.isGpuLibraryLoaded

    BackHandler {
        if (!isPaused) isPaused = true else onExit()
    }

    // Trava a tela deitada (landscape) e oculta barras do sistema ao iniciar o jogo; restaura ao sair
    DisposableEffect(context) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            onSurfaceDestroyed()
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = previousOrientation
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        // 1. SurfaceView real onde o renderer Vulkan nativo (libpkg_gpu_translator.so) apresentará frames
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            onSurfaceCreated(holder.surface)
                        }

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                            // O renderer nativo pode recalcular swapchain ao redimensionar
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            onSurfaceDestroyed()
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Plano de fundo com capa (exibido enquanto as libs nativas de vídeo não estão acopladas)
        if (!nativeLinked) {
            Box(modifier = Modifier.fillMaxSize()) {
                val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }
                if (coverFile != null) {
                    AsyncImage(
                        model = coverFile,
                        contentDescription = "Capa de ${pkg.displayTitle}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.28f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBackground.copy(alpha = 0.88f),
                                    ObsidianBackground.copy(alpha = 0.65f),
                                    ObsidianBackground.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
            }
        }

        // 3. HUD superior discreto
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .displayCutoutPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianBackground.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BorderStrong)
                ) {
                    IconButton(
                        onClick = { isPaused = true },
                        modifier = Modifier.testTag("gameplay_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Pausar e opções",
                            tint = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pkg.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pkg.titleId} • ${if (nativeLinked) "Nativo ativo" else "Surface pronta (aguardando .so)"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (nativeLinked) EmeraldSuccess else AmberWarning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianBackground.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BorderStrong)
                ) {
                    IconButton(
                        onClick = onToggleTouchOverlay,
                        modifier = Modifier.testTag("gameplay_toggle_overlay_button")
                    ) {
                        Icon(
                            imageVector = if (inputConfig.touchOverlayEnabled) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = "Alternar controles virtuais",
                            tint = CyanBright
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = ObsidianBackground.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BorderStrong)
                ) {
                    IconButton(
                        onClick = { isPaused = !isPaused },
                        modifier = Modifier.testTag("gameplay_menu_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Menu rápido",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // 4. Painel central de estado (honesto: mostra capa, Surface pronta e último input)
        if (!nativeLinked) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .offset(y = (-42).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val coverFile = pkg.coverArtPath?.let { File(it) }?.takeIf { it.exists() }
                if (coverFile != null) {
                    AsyncImage(
                        model = coverFile,
                        contentDescription = "Capa do jogo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.5.dp, CyanSecondary.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    )
                }

                StatusPill(
                    label = "PONTE EM MODO DIAGNÓSTICO",
                    accentColor = AmberWarning
                )

                Text(
                    text = "SurfaceView anexada e DualShock 4 ativo. Compile app/src/main/cpp/ (libps4_cpu_translator.so e libps4_gpu_translator.so) para arm64-v8a para executar o pipeline PS4 real.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBackground.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, BorderStrong)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = surfaceStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanBright,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Última entrada: $lastInputLabel",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = EmeraldSuccess
                        )
                    }
                }
            }
        }

        // 5. Novo Overlay de Controles Virtuais v2.7 (DualSense Glass / Pro Minimal / Clássico)
        AnimatedVisibility(
            visible = inputConfig.touchOverlayEnabled,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            VirtualTouchOverlay(
                inputConfig = inputConfig,
                pressedButtons = pressedButtons,
                onButtonChanged = onVirtualButtonChanged,
                onAnalogChanged = onVirtualAnalogChanged
            )
        }

        // 6. Menu de pausa na mesma Window
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBackground.copy(alpha = 0.82f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ConsoleCard(borderColor = CyanSecondary.copy(alpha = 0.6f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Gamepad, contentDescription = null, tint = CyanBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sessão Pausada", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        }
                        IconButton(onClick = { isPaused = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar pausa")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${pkg.displayTitle} (${pkg.titleId})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Estilo do Touch",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TouchOverlayStyle.entries.forEach { st ->
                            FilterChip(
                                selected = inputConfig.touchStyle == st,
                                onClick = { onChangeTouchStyle(st) },
                                label = { Text(st.displayName, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CobaltPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { isPaused = false },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("gameplay_resume_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retomar Sessão")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                isPaused = false
                                onOpenLogs()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderStrong),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Console")
                        }
                        OutlinedButton(
                            onClick = onExit,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderStrong),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gameplay_exit_button")
                        ) {
                            Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sair")
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

