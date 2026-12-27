package com.example.core.input

import android.view.KeyEvent

enum class ConsoleButton(
    val id: String,
    val label: String,
    val shortSymbol: String,
    val group: ButtonGroup,
    val defaultKeyCode: Int
) {
    CROSS("cross", "Cruz (Confirmar)", "✕", ButtonGroup.FACE, KeyEvent.KEYCODE_BUTTON_A),
    CIRCLE("circle", "Círculo (Voltar)", "○", ButtonGroup.FACE, KeyEvent.KEYCODE_BUTTON_B),
    SQUARE("square", "Quadrado", "□", ButtonGroup.FACE, KeyEvent.KEYCODE_BUTTON_X),
    TRIANGLE("triangle", "Triângulo", "△", ButtonGroup.FACE, KeyEvent.KEYCODE_BUTTON_Y),

    DPAD_UP("dpad_up", "Direcional Cima", "↑", ButtonGroup.DPAD, KeyEvent.KEYCODE_DPAD_UP),
    DPAD_DOWN("dpad_down", "Direcional Baixo", "↓", ButtonGroup.DPAD, KeyEvent.KEYCODE_DPAD_DOWN),
    DPAD_LEFT("dpad_left", "Direcional Esquerda", "←", ButtonGroup.DPAD, KeyEvent.KEYCODE_DPAD_LEFT),
    DPAD_RIGHT("dpad_right", "Direcional Direita", "→", ButtonGroup.DPAD, KeyEvent.KEYCODE_DPAD_RIGHT),

    L1("l1", "Ombro L1", "L1", ButtonGroup.SHOULDERS, KeyEvent.KEYCODE_BUTTON_L1),
    R1("r1", "Ombro R1", "R1", ButtonGroup.SHOULDERS, KeyEvent.KEYCODE_BUTTON_R1),
    L2("l2", "Gatilho L2", "L2", ButtonGroup.SHOULDERS, KeyEvent.KEYCODE_BUTTON_L2),
    R2("r2", "Gatilho R2", "R2", ButtonGroup.SHOULDERS, KeyEvent.KEYCODE_BUTTON_R2),
    L3("l3", "Analógico L3", "L3", ButtonGroup.SHOULDERS, KeyEvent.KEYCODE_BUTTON_THUMBL),
    R3("r3", "Analógico R3", "R3", ButtonGroup.SHOULDERS, KeyEvent.KEYCODE_BUTTON_THUMBR),

    OPTIONS("options", "Options / Start", "OPT", ButtonGroup.SYSTEM, KeyEvent.KEYCODE_BUTTON_START),
    SHARE("share", "Share / Create", "SHR", ButtonGroup.SYSTEM, KeyEvent.KEYCODE_BUTTON_SELECT),
    PS("ps", "Botão PS / Home", "PS", ButtonGroup.SYSTEM, KeyEvent.KEYCODE_BUTTON_MODE);

    companion object {
        fun defaultMap(): Map<ConsoleButton, Int> = entries.associateWith { it.defaultKeyCode }
    }
}

enum class ButtonGroup(val title: String) {
    FACE("Botões de Ação"),
    DPAD("Direcional Digital (D-Pad)"),
    SHOULDERS("Gatilhos e Analógicos"),
    SYSTEM("Sistema")
}

enum class ControllerProfile(val id: String, val displayName: String, val description: String) {
    DEFAULT("default", "Padrão", "Layout compatível com controles Bluetooth/USB DualSense e XInput."),
    ACTION("action", "Ação / FPS", "Troca rápida de ombros e gatilhos para resposta curta."),
    RPG("rpg", "RPG / Tático", "Mantém navegação confortável em menus e confirmação direta."),
    CUSTOM("custom", "Personalizado", "Mapeamento editado manualmente pelo usuário.");

    companion object {
        fun fromId(id: String): ControllerProfile = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

data class InputMappingConfig(
    val profile: ControllerProfile = ControllerProfile.DEFAULT,
    val bindings: Map<ConsoleButton, Int> = ConsoleButton.defaultMap(),
    val leftStickDeadzone: Float = 0.12f,
    val rightStickDeadzone: Float = 0.12f,
    val triggerThreshold: Float = 0.15f,
    val vibrationEnabled: Boolean = true,
    val touchOverlayEnabled: Boolean = true
)

fun keyCodeToReadableName(keyCode: Int): String {
    val raw = KeyEvent.keyCodeToString(keyCode)
    return raw
        .removePrefix("KEYCODE_")
        .replace('_', ' ')
        .lowercase()
        .split(' ')
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
}
