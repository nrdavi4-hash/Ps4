package com.example.core.bridge

import android.view.Surface
import com.example.core.pkg.PkgFormat

/**
 * GANCHO 2 (PS4 Only): Tradutor Gráfico GNM -> Vulkan 1.3 + SPIR-V.
 * Implementação C++ em `app/src/main/cpp/ps4_gpu_bridge.cpp` (`libps4_gpu_translator.so`).
 */
interface GraphicsTranslator {
    val moduleName: String
    val expectedLibraryName: String
    val hookState: HookState

    fun initialize(targetFormat: PkgFormat, shaderCachePath: String): Result<String>
    fun attachSurface(surface: Surface?): Result<String>
    fun detachSurface()
    fun shutdown()
}

class DiagnosticGraphicsTranslator : GraphicsTranslator {
    override val moduleName: String = "PS4 GPU Bridge (GNM → Vulkan 1.3)"
    override val expectedLibraryName: String = "libps4_gpu_translator.so"
    override val hookState: HookState
        get() = if (NativeBridgeBindings.isGpuLibraryLoaded) {
            HookState.NATIVE_LINKED
        } else {
            HookState.DIAGNOSTIC_STUB
        }

    override fun initialize(targetFormat: PkgFormat, shaderCachePath: String): Result<String> {
        return NativeBridgeBindings.gpuInitSafe(shaderCachePath)
    }

    override fun attachSurface(surface: Surface?): Result<String> {
        return if (surface != null) {
            NativeBridgeBindings.gpuAttachSurfaceSafe(surface)
        } else {
            Result.success("Nenhuma Surface de vídeo anexada nesta etapa de pré-voo.")
        }
    }

    override fun detachSurface() {
        NativeBridgeBindings.gpuDetachSurfaceSafe()
    }

    override fun shutdown() {
        NativeBridgeBindings.gpuShutdownSafe()
    }
}
