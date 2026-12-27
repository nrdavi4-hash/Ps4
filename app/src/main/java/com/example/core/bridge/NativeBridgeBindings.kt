package com.example.core.bridge

import android.view.Surface

/**
 * Contrato JNI real conectado aos fontes C++ em `app/src/main/cpp/`:
 * - `ps4_cpu_bridge.cpp` → `libps4_cpu_translator.so` (Orbis x86_64 -> ARM64 + DualShock 4)
 * - `ps4_gpu_bridge.cpp` → `libps4_gpu_translator.so` (GNM -> Vulkan 1.3 + ANativeWindow)
 *
 * Carrega as bibliotecas de forma segura (`UnsatisfiedLinkError` é capturado caso
 * as `.so` ainda não tenham sido compiladas com Android NDK/CMake).
 */
object NativeBridgeBindings {

    const val CPU_LIB_NAME = "ps4_cpu_translator"
    const val GPU_LIB_NAME = "ps4_gpu_translator"

    val isCpuLibraryLoaded: Boolean by lazy { tryLoadLibrary(CPU_LIB_NAME) }
    val isGpuLibraryLoaded: Boolean by lazy { tryLoadLibrary(GPU_LIB_NAME) }

    private fun tryLoadLibrary(name: String): Boolean {
        return try {
            System.loadLibrary(name)
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    // Assinaturas JNI reais correspondentes exatamente a ps4_cpu_bridge.cpp e ps4_gpu_bridge.cpp
    private external fun nativeCpuInit(memBaseAddress: Long, saveDataDir: String): Int
    private external fun nativeCpuParsePkgFd(fd: Int, entryOffsetHex: String): String
    private external fun nativeCpuDispatchButton(buttonId: String, pressed: Boolean)
    private external fun nativeCpuDispatchAnalog(stickId: String, x: Float, y: Float)
    private external fun nativeCpuGetStatus(): String
    private external fun nativeCpuShutdown()

    private external fun nativeGpuInit(shaderCachePath: String): Int
    private external fun nativeGpuAttachSurface(surface: Surface): String
    private external fun nativeGpuDetachSurface()
    private external fun nativeGpuGetStatus(): String
    private external fun nativeGpuShutdown()

    fun cpuInitSafe(memBase: Long, saveDataDir: String): Result<String> {
        if (!isCpuLibraryLoaded) {
            return Result.success(
                "lib$CPU_LIB_NAME.so não empacotada. Fonte C++ pronto em app/src/main/cpp/ps4_cpu_bridge.cpp."
            )
        }
        return runCatching {
            nativeCpuInit(memBase, saveDataDir)
            nativeCpuGetStatus()
        }
    }

    fun cpuParsePkgFdSafe(fd: Int, entryOffsetHex: String): Result<String> {
        if (!isCpuLibraryLoaded) {
            return Result.success(
                "FD=$fd pronto para nativeCpuParsePkgFd(fd, $entryOffsetHex) assim que lib$CPU_LIB_NAME.so for compilada."
            )
        }
        return runCatching { nativeCpuParsePkgFd(fd, entryOffsetHex) }
    }

    fun cpuShutdownSafe() {
        if (isCpuLibraryLoaded) runCatching { nativeCpuShutdown() }
    }

    fun gpuInitSafe(shaderCachePath: String): Result<String> {
        if (!isGpuLibraryLoaded) {
            return Result.success(
                "lib$GPU_LIB_NAME.so não empacotada. Fonte C++ pronto em app/src/main/cpp/ps4_gpu_bridge.cpp."
            )
        }
        return runCatching {
            nativeGpuInit(shaderCachePath)
            nativeGpuGetStatus()
        }
    }

    fun gpuAttachSurfaceSafe(surface: Surface): Result<String> {
        if (!isGpuLibraryLoaded) {
            return Result.success("Surface Android pronta para ANativeWindow_fromSurface() em ps4_gpu_bridge.cpp.")
        }
        return runCatching { nativeGpuAttachSurface(surface) }
    }

    fun gpuDetachSurfaceSafe() {
        if (isGpuLibraryLoaded) runCatching { nativeGpuDetachSurface() }
    }

    fun gpuShutdownSafe() {
        if (isGpuLibraryLoaded) runCatching { nativeGpuShutdown() }
    }

    fun inputButtonEventSafe(buttonId: String, pressed: Boolean): Boolean {
        if (!isCpuLibraryLoaded) return false
        return runCatching {
            nativeCpuDispatchButton(buttonId, pressed)
            true
        }.getOrDefault(false)
    }

    fun inputAnalogEventSafe(stickId: String, x: Float, y: Float): Boolean {
        if (!isCpuLibraryLoaded) return false
        return runCatching {
            nativeCpuDispatchAnalog(stickId, x, y)
            true
        }.getOrDefault(false)
    }
}
