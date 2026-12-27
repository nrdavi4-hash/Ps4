package com.example.core.bridge

import android.view.Surface

/**
 * Contrato JNI centralizado para as bibliotecas nativas compiladas com o app (NDK/CMake).
 *
 * IMPORTANTE (Política Google Play / Segurança):
 * As bibliotecas `.so` devem ser compiladas junto ao APK/AAB em `jniLibs/<abi>/`.
 * Nunca faça download dinâmico de binários executáveis em tempo de execução.
 *
 * Quando `libpkg_cpu_translator.so` e `libpkg_gpu_translator.so` ainda não estiverem
 * empacotadas, este wrapper captura [UnsatisfiedLinkError] de forma segura e mantém
 * o app em modo diagnóstico estável.
 */
object NativeBridgeBindings {

    const val CPU_LIB_NAME = "pkg_cpu_translator"
    const val GPU_LIB_NAME = "pkg_gpu_translator"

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

    // ---- Declarações JNI de referência (descomentar/exportar no lado C++ com extern "C") ----
    // private external fun nativeCpuInit(arch: String, memBase: Long): Int
    // private external fun nativeCpuMapPackage(uri: String, entryOffsetHex: String): Int
    // private external fun nativeCpuShutdown()
    //
    // private external fun nativeGpuInit(arch: String, shaderCachePath: String): Int
    // private external fun nativeGpuAttachSurface(surface: Surface): Int
    // private external fun nativeGpuDetachSurface()
    // private external fun nativeGpuShutdown()

    fun cpuInitSafe(arch: String, memBase: Long): Result<String> =
        Result.failure(IllegalStateException("JNI nativeCpuInit($arch, 0x${memBase.toString(16)}) não vinculado."))

    fun cpuMapPackageSafe(uri: String, entryOffsetHex: String): Result<String> =
        Result.failure(IllegalStateException("JNI nativeCpuMapPackage($uri, $entryOffsetHex) não vinculado."))

    fun cpuShutdownSafe() = Unit

    fun gpuInitSafe(arch: String, shaderCachePath: String): Result<String> =
        Result.failure(IllegalStateException("JNI nativeGpuInit($arch, $shaderCachePath) não vinculado."))

    fun gpuAttachSurfaceSafe(surface: Surface): Result<String> =
        Result.failure(IllegalStateException("JNI nativeGpuAttachSurface(${surface.isValid}) não vinculado."))

    fun gpuDetachSurfaceSafe() = Unit

    fun gpuShutdownSafe() = Unit

    fun inputButtonEventSafe(buttonId: String, pressed: Boolean): Boolean {
        // Quando libpkg_cpu_translator.so estiver carregada, encaminhar ao JNI nativo de controle.
        return isCpuLibraryLoaded
    }

    fun inputAnalogEventSafe(stickId: String, x: Float, y: Float): Boolean {
        return isCpuLibraryLoaded
    }
}
