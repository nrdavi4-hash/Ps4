package com.example.core.bridge

import android.view.Surface
import com.example.core.pkg.PkgFormat

/**
 * PONTO DE ACOPLAMENTO 2: Tradução Gráfica (GPU / Command Buffer / Shaders).
 *
 * Para acoplar uma biblioteca nativa real (ex.: tradutor GNM/RSX -> Vulkan 1.3,
 * compilador de shaders SPIR-V, ou camada DXVK/Turnip empacotada via NDK):
 * 1. Compile o backend gráfico com NDK + Vulkan SDK em `app/src/main/cpp/`.
 * 2. Empacote `libpkg_gpu_translator.so` no APK (nunca baixe .so dinamicamente!).
 * 3. Ligue a [Surface] Android (ex.: `SurfaceView.holder.surface`) e o diretório de
 *    cache de shaders em [initialize] / [attachSurface].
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
    override val moduleName: String = "Tradutor Gráfico (GPU / Vulkan)"
    override val expectedLibraryName: String = "libpkg_gpu_translator.so"
    override val hookState: HookState
        get() = if (NativeBridgeBindings.isGpuLibraryLoaded) {
            HookState.NATIVE_LINKED
        } else {
            HookState.DIAGNOSTIC_STUB
        }

    override fun initialize(targetFormat: PkgFormat, shaderCachePath: String): Result<String> {
        if (NativeBridgeBindings.isGpuLibraryLoaded) {
            return NativeBridgeBindings.gpuInitSafe(targetFormat.name, shaderCachePath)
        }
        return Result.success(
            "Hook Vulkan/Shader preparado (cache: $shaderCachePath). " +
                "Acople $expectedLibraryName para tradução de command buffers e apresentação de frames."
        )
    }

    override fun attachSurface(surface: Surface?): Result<String> {
        if (NativeBridgeBindings.isGpuLibraryLoaded && surface != null) {
            return NativeBridgeBindings.gpuAttachSurfaceSafe(surface)
        }
        return Result.success(
            if (surface != null) "Surface recebida e pronta para ANativeWindow_fromSurface()."
            else "Nenhuma Surface de vídeo anexada nesta etapa de pré-voo."
        )
    }

    override fun detachSurface() {
        if (NativeBridgeBindings.isGpuLibraryLoaded) {
            NativeBridgeBindings.gpuDetachSurfaceSafe()
        }
    }

    override fun shutdown() {
        if (NativeBridgeBindings.isGpuLibraryLoaded) {
            NativeBridgeBindings.gpuShutdownSafe()
        }
    }
}
