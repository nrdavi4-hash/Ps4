# Compilando o fluxo C++ PS4 (NDK + CMake)

Os arquivos nativos estão prontos em `app/src/main/cpp/`:
- `CMakeLists.txt`
- `ps4_common.h`
- `ps4_cpu_bridge.cpp` → gera **`libps4_cpu_translator.so`** (x86_64/Orbis, leitor CNT via FD, DualShock 4)
- `ps4_gpu_bridge.cpp` → gera **`libps4_gpu_translator.so`** (GNM → Vulkan 1.3, `ANativeWindow`, cache SPIR-V)

## Como ativar no build quando tiver Android NDK + CMake instalados

No `app/build.gradle.kts`, dentro de `android { ... }`, adicione:

```kotlin
defaultConfig {
    ndk {
        abiFilters += listOf("arm64-v8a")
    }
}

externalNativeBuild {
    cmake {
        path = file("src/main/cpp/CMakeLists.txt")
        version = "3.22.1"
    }
}
```

(Ou compile as `.so` externamente para `arm64-v8a` e coloque em `app/src/main/jniLibs/arm64-v8a/`.)

Assim que `libps4_cpu_translator.so` e `libps4_gpu_translator.so` estiverem empacotadas no APK, `NativeBridgeBindings.kt` as detecta e conecta automaticamente sem alterar o código Kotlin.
