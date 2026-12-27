package com.example.core.bridge

import android.content.Context
import android.net.Uri
import android.os.Build
import android.view.Surface
import com.example.core.input.InputMappingConfig
import com.example.core.pkg.PkgMetadata
import com.example.core.savedata.SaveDataManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Orquestrador da ponte de execução do binário (.pkg).
 * Conecta validação real do arquivo via SAF, montagem do diretório Save Data,
 * perfil de mapeamento de controles e inicialização dos ganchos CPU/GPU.
 */
class BinaryExecutionBridge(
    private val context: Context,
    private val saveDataManager: SaveDataManager,
    val instructionTranslator: InstructionTranslator = DiagnosticInstructionTranslator(),
    val graphicsTranslator: GraphicsTranslator = DiagnosticGraphicsTranslator()
) {
    private val nextLogId = AtomicLong(1L)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    private val _logs = MutableStateFlow<List<BridgeLogEntry>>(emptyList())
    val logs: StateFlow<List<BridgeLogEntry>> = _logs.asStateFlow()

    private val _lastReport = MutableStateFlow<BridgeLaunchReport?>(null)
    val lastReport: StateFlow<BridgeLaunchReport?> = _lastReport.asStateFlow()

    init {
        appendLog(
            tag = "BRIDGE",
            message = "Ponte inicializada em ${Build.SUPPORTED_ABIS.firstOrNull() ?: "ABI desconhecida"} (Android API ${Build.VERSION.SDK_INT}).",
            level = BridgeLogLevel.INFO
        )
        appendLog(
            tag = "CPU",
            message = "${instructionTranslator.expectedLibraryName}: ${instructionTranslator.hookState.label}.",
            level = if (instructionTranslator.hookState == HookState.NATIVE_LINKED) BridgeLogLevel.SUCCESS else BridgeLogLevel.WARNING
        )
        appendLog(
            tag = "GPU",
            message = "${graphicsTranslator.expectedLibraryName}: ${graphicsTranslator.hookState.label}.",
            level = if (graphicsTranslator.hookState == HookState.NATIVE_LINKED) BridgeLogLevel.SUCCESS else BridgeLogLevel.WARNING
        )
    }

    fun getModuleStatuses(inputConfig: InputMappingConfig, saveRootPath: String): List<BridgeModuleStatus> {
        return listOf(
            BridgeModuleStatus(
                name = instructionTranslator.moduleName,
                libraryTarget = instructionTranslator.expectedLibraryName,
                roleDescription = "Valida PS4 CNT (7F 43 4E 54) via POSIX FD, mantém estado DualShock 4 e expõe hooks para recompilador x86_64 → ARM64.",
                integrationPoint = "app/src/main/cpp/ps4_cpu_bridge.cpp → nativeCpuParsePkgFd()",
                state = instructionTranslator.hookState
            ),
            BridgeModuleStatus(
                name = graphicsTranslator.moduleName,
                libraryTarget = graphicsTranslator.expectedLibraryName,
                roleDescription = "Converte Surface Android em ANativeWindow*, gerencia cache SPIR-V e prepara o pipeline GNM → Vulkan 1.3.",
                integrationPoint = "app/src/main/cpp/ps4_gpu_bridge.cpp → nativeGpuAttachSurface()",
                state = graphicsTranslator.hookState
            ),
            BridgeModuleStatus(
                name = "DualShock 4 Input Bridge",
                libraryTarget = "DataStore + JNI Atomics",
                roleDescription = "Perfil '${inputConfig.profile.displayName}' (${inputConfig.bindings.size} botões) sincronizado com gPadState em C++.",
                integrationPoint = "app/src/main/cpp/ps4_common.h (DualShock4State)",
                state = HookState.NATIVE_LINKED
            ),
            BridgeModuleStatus(
                name = "PS4 VFS & Save Data",
                libraryTarget = "SAF + FileSystem",
                roleDescription = "Diretório raiz ativo: $saveRootPath",
                integrationPoint = "core/savedata/SaveDataManager.kt",
                state = HookState.NATIVE_LINKED
            )
        )
    }

    fun appendLog(tag: String, message: String, level: BridgeLogLevel = BridgeLogLevel.INFO) {
        val entry = BridgeLogEntry(
            id = nextLogId.getAndIncrement(),
            timestamp = timeFormatter.format(Date()),
            tag = tag,
            message = message,
            level = level
        )
        _logs.value = (_logs.value + entry).takeLast(120)
    }

    fun clearLogs() {
        _logs.value = emptyList()
        appendLog("BRIDGE", "Console de diagnóstico limpo.", BridgeLogLevel.INFO)
    }

    suspend fun prepareExecution(
        pkg: PkgMetadata,
        inputConfig: InputMappingConfig,
        surface: Surface? = null
    ): BridgeLaunchReport = withContext(Dispatchers.IO) {
        appendLog("LAUNCH", "Iniciando pré-voo para '${pkg.displayTitle}' (${pkg.titleId}).", BridgeLogLevel.INFO)

        // 1. Verifica se o URI do pacote ainda está legível
        val uriAccessible = runCatching {
            val uri = Uri.parse(pkg.uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val test = ByteArray(4)
                stream.read(test) >= 0
            } ?: false
        }.getOrDefault(false)

        if (!uriAccessible) {
            appendLog(
                "PKG",
                "Falha ao acessar '${pkg.fileName}'. Reimporte a pasta para renovar a permissão SAF.",
                BridgeLogLevel.ERROR
            )
            return@withContext BridgeLaunchReport(
                stage = BridgeStage.FAILED,
                packageTitle = pkg.displayTitle,
                titleId = pkg.titleId,
                saveDirMountedPath = "",
                boundButtonsCount = inputConfig.bindings.size,
                cpuHookReady = false,
                gpuHookReady = false,
                summary = "Arquivo .pkg inacessível pela permissão SAF atual."
            ).also { _lastReport.value = it }
        }

        appendLog(
            "PKG",
            "Assinatura verificada: ${pkg.magicBytesHex} (${pkg.format.label}), entradas=${pkg.entryCount}, offset=${pkg.entryTableOffsetHex}.",
            if (pkg.isValidHeader) BridgeLogLevel.SUCCESS else BridgeLogLevel.WARNING
        )

        // 2. Garante e monta diretório de Save Data para o Title ID
        val slot = saveDataManager.ensureSlotForTitle(pkg.titleId)
        appendLog(
            "SAVEDATA",
            "Diretório montado: ${slot.absolutePath} (${slot.fileCount} arquivo(s)).",
            BridgeLogLevel.SUCCESS
        )

        // 3. Vincula perfil de controles atual
        appendLog(
            "INPUT",
            "Perfil '${inputConfig.profile.displayName}' aplicado (${inputConfig.bindings.size} teclas, deadzone L=${(inputConfig.leftStickDeadzone * 100).toInt()}% R=${(inputConfig.rightStickDeadzone * 100).toInt()}%).",
            BridgeLogLevel.SUCCESS
        )

        // 4. Inicializa gancho C++ PS4 (CPU / Orbis x86_64 -> ARM64)
        val cpuInit = instructionTranslator.initialize(
            targetFormat = pkg.format,
            saveDataDir = slot.absolutePath
        )
        cpuInit.onSuccess { msg ->
            appendLog(
                "PS4-CPU",
                msg,
                if (instructionTranslator.hookState == HookState.NATIVE_LINKED) BridgeLogLevel.SUCCESS else BridgeLogLevel.WARNING
            )
        }.onFailure { err ->
            appendLog("PS4-CPU", err.localizedMessage ?: "Erro ao iniciar tradutor CPU.", BridgeLogLevel.ERROR)
        }

        // Abre descritor real do .pkg para o lado C++ ler via pread(fd, ...)
        val fdResult = runCatching {
            val uri = Uri.parse(pkg.uriString)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                instructionTranslator.prepareExecutableMapping(pkg.uriString, pkg.entryTableOffsetHex, pfd.fd)
            } ?: instructionTranslator.prepareExecutableMapping(pkg.uriString, pkg.entryTableOffsetHex, -1)
        }.getOrElse { err ->
            Result.failure(err)
        }

        fdResult.onSuccess { msg ->
            appendLog("PS4-FD", msg, BridgeLogLevel.INFO)
        }.onFailure { err ->
            appendLog("PS4-FD", err.localizedMessage ?: "Falha ao abrir FD do pacote .pkg", BridgeLogLevel.ERROR)
        }

        // 5. Inicializa gancho de tradução gráfica (GPU / Shaders)
        val shaderCacheDir = File(context.cacheDir, "shader_cache/${saveDataManager.sanitizeTitleId(pkg.titleId)}").apply {
            if (!exists()) mkdirs()
        }
        val gpuInit = graphicsTranslator.initialize(pkg.format, shaderCacheDir.absolutePath)
        gpuInit.onSuccess { msg ->
            appendLog(
                "GPU",
                msg,
                if (graphicsTranslator.hookState == HookState.NATIVE_LINKED) BridgeLogLevel.SUCCESS else BridgeLogLevel.WARNING
            )
        }.onFailure { err ->
            appendLog("GPU", err.localizedMessage ?: "Erro ao iniciar tradutor GPU.", BridgeLogLevel.ERROR)
        }

        val surfaceRes = graphicsTranslator.attachSurface(surface)
        surfaceRes.onSuccess { msg -> appendLog("GPU", msg, BridgeLogLevel.INFO) }

        val bothLinked = instructionTranslator.hookState == HookState.NATIVE_LINKED &&
            graphicsTranslator.hookState == HookState.NATIVE_LINKED
        val finalStage = if (bothLinked) BridgeStage.INIT_GPU_HOOK else BridgeStage.READY_AWAITING_NATIVE

        val summary = if (bothLinked) {
            "Ambiente pronto e bibliotecas nativas acopladas."
        } else {
            "Pré-voo concluído! Save Data e Controles prontos. Para executar o binário real, acople " +
                "${instructionTranslator.expectedLibraryName} e ${graphicsTranslator.expectedLibraryName} via NDK/CMake."
        }

        appendLog("BRIDGE", summary, BridgeLogLevel.SUCCESS)

        BridgeLaunchReport(
            stage = finalStage,
            packageTitle = pkg.displayTitle,
            titleId = pkg.titleId,
            saveDirMountedPath = slot.absolutePath,
            boundButtonsCount = inputConfig.bindings.size,
            cpuHookReady = cpuInit.isSuccess,
            gpuHookReady = gpuInit.isSuccess,
            summary = summary
        ).also { _lastReport.value = it }
    }

    fun attachVideoSurface(surface: Surface): String {
        val result = graphicsTranslator.attachSurface(surface)
        val msg = result.getOrElse { it.localizedMessage ?: "Falha ao anexar Surface." }
        appendLog("SURFACE", msg, if (result.isSuccess) BridgeLogLevel.SUCCESS else BridgeLogLevel.ERROR)
        return msg
    }

    fun detachVideoSurface() {
        graphicsTranslator.detachSurface()
        appendLog("SURFACE", "Surface de vídeo desanexada.", BridgeLogLevel.INFO)
    }

    fun dispatchButtonInput(buttonId: String, pressed: Boolean) {
        NativeBridgeBindings.inputButtonEventSafe(buttonId, pressed)
    }

    fun dispatchAnalogInput(stickId: String, x: Float, y: Float) {
        NativeBridgeBindings.inputAnalogEventSafe(stickId, x, y)
    }
}
