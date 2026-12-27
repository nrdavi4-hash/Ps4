package com.example.core.bridge

import com.example.core.pkg.PkgFormat

/**
 * GANCHO 1 (PS4 Only): Tradutor de Instruções Orbis x86_64 -> ARM64.
 * Implementação C++ em `app/src/main/cpp/ps4_cpu_bridge.cpp` (`libps4_cpu_translator.so`).
 */
interface InstructionTranslator {
    val moduleName: String
    val expectedLibraryName: String
    val hookState: HookState

    fun initialize(targetFormat: PkgFormat, memoryBaseAddress: Long = 0x10000000L, saveDataDir: String = ""): Result<String>
    fun prepareExecutableMapping(packageUri: String, entryOffsetHex: String, pkgFd: Int = -1): Result<String>
    fun shutdown()
}

class DiagnosticInstructionTranslator : InstructionTranslator {
    override val moduleName: String = "PS4 CPU Bridge (x86_64 → ARM64)"
    override val expectedLibraryName: String = "libps4_cpu_translator.so"
    override val hookState: HookState
        get() = if (NativeBridgeBindings.isCpuLibraryLoaded) {
            HookState.NATIVE_LINKED
        } else {
            HookState.DIAGNOSTIC_STUB
        }

    override fun initialize(targetFormat: PkgFormat, memoryBaseAddress: Long, saveDataDir: String): Result<String> {
        return NativeBridgeBindings.cpuInitSafe(memoryBaseAddress, saveDataDir)
    }

    override fun prepareExecutableMapping(packageUri: String, entryOffsetHex: String, pkgFd: Int): Result<String> {
        return if (pkgFd >= 0) {
            NativeBridgeBindings.cpuParsePkgFdSafe(pkgFd, entryOffsetHex)
        } else {
            Result.success("Sem descritor FD aberto; pronto para nativeCpuParsePkgFd(fd, $entryOffsetHex).")
        }
    }

    override fun shutdown() {
        NativeBridgeBindings.cpuShutdownSafe()
    }
}
