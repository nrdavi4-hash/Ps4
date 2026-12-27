package com.example.core.bridge

enum class BridgeLogLevel {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class BridgeLogEntry(
    val id: Long,
    val timestamp: String,
    val tag: String,
    val message: String,
    val level: BridgeLogLevel
)

enum class HookState(val label: String) {
    NATIVE_LINKED("Nativo acoplado (.so)"),
    DIAGNOSTIC_STUB("Aguardando biblioteca nativa"),
    ERROR("Falha na inicialização")
}

data class BridgeModuleStatus(
    val name: String,
    val libraryTarget: String,
    val roleDescription: String,
    val integrationPoint: String,
    val state: HookState
)

enum class BridgeStage(val label: String) {
    IDLE("Inativo"),
    VALIDATING_PACKAGE("Validando cabeçalho .pkg"),
    MOUNTING_SAVEDATA("Montando diretório Save Data"),
    BINDING_INPUT("Aplicando perfil de controles"),
    INIT_CPU_HOOK("Inicializando tradutor de instruções"),
    INIT_GPU_HOOK("Inicializando tradutor gráfico"),
    READY_AWAITING_NATIVE("Pré-voo concluído — aguardando libs nativas"),
    FAILED("Falha no pré-voo")
}

data class BridgeLaunchReport(
    val stage: BridgeStage,
    val packageTitle: String,
    val titleId: String,
    val saveDirMountedPath: String,
    val boundButtonsCount: Int,
    val cpuHookReady: Boolean,
    val gpuHookReady: Boolean,
    val summary: String
)
