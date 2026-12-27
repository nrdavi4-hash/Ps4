package com.example.core.input

import android.content.Context
import android.view.KeyEvent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pkgBridgeDataStore: DataStore<Preferences> by preferencesDataStore(name = "pkgbridge_prefs")

/**
 * Persistência local de mapeamento de controles, zonas mortas e diretórios SAF
 * utilizando Jetpack DataStore Preferences.
 */
class InputMappingRepository(private val context: Context) {

    private object Keys {
        val PROFILE_ID = stringPreferencesKey("controller_profile_id")
        val LEFT_DEADZONE = floatPreferencesKey("left_stick_deadzone")
        val RIGHT_DEADZONE = floatPreferencesKey("right_stick_deadzone")
        val TRIGGER_THRESHOLD = floatPreferencesKey("trigger_threshold")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val TOUCH_OVERLAY_ENABLED = booleanPreferencesKey("touch_overlay_enabled")
        val TOUCH_STYLE = stringPreferencesKey("touch_overlay_style")
        val TOUCH_OPACITY = floatPreferencesKey("touch_overlay_opacity")
        val TOUCH_SCALE = floatPreferencesKey("touch_overlay_scale")
        val LAST_PKG_FOLDER_URI = stringPreferencesKey("last_pkg_folder_uri")
        val EXTERNAL_SAVEDATA_URI = stringPreferencesKey("external_savedata_uri")

        fun bindingKey(button: ConsoleButton) = intPreferencesKey("bind_${button.id}")
    }

    val configFlow: Flow<InputMappingConfig> = context.pkgBridgeDataStore.data.map { prefs ->
        val profile = ControllerProfile.fromId(prefs[Keys.PROFILE_ID] ?: ControllerProfile.DEFAULT.id)
        val bindings = ConsoleButton.entries.associateWith { btn ->
            prefs[Keys.bindingKey(btn)] ?: btn.defaultKeyCode
        }
        InputMappingConfig(
            profile = profile,
            bindings = bindings,
            leftStickDeadzone = (prefs[Keys.LEFT_DEADZONE] ?: 0.12f).coerceIn(0.0f, 0.45f),
            rightStickDeadzone = (prefs[Keys.RIGHT_DEADZONE] ?: 0.12f).coerceIn(0.0f, 0.45f),
            triggerThreshold = (prefs[Keys.TRIGGER_THRESHOLD] ?: 0.15f).coerceIn(0.05f, 0.6f),
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            touchOverlayEnabled = prefs[Keys.TOUCH_OVERLAY_ENABLED] ?: true,
            touchStyle = TouchOverlayStyle.fromId(prefs[Keys.TOUCH_STYLE] ?: TouchOverlayStyle.DUALSENSE_GLASS.id),
            touchOpacity = (prefs[Keys.TOUCH_OPACITY] ?: 0.82f).coerceIn(0.30f, 1.0f),
            touchScale = (prefs[Keys.TOUCH_SCALE] ?: 1.0f).coerceIn(0.80f, 1.25f)
        )
    }

    val lastPkgFolderUriFlow: Flow<String?> = context.pkgBridgeDataStore.data.map { it[Keys.LAST_PKG_FOLDER_URI] }
    val externalSaveDataUriFlow: Flow<String?> = context.pkgBridgeDataStore.data.map { it[Keys.EXTERNAL_SAVEDATA_URI] }

    suspend fun saveLastPkgFolderUri(uri: String?) {
        context.pkgBridgeDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.LAST_PKG_FOLDER_URI)
            else prefs[Keys.LAST_PKG_FOLDER_URI] = uri
        }
    }

    suspend fun saveExternalSaveDataUri(uri: String?) {
        context.pkgBridgeDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.EXTERNAL_SAVEDATA_URI)
            else prefs[Keys.EXTERNAL_SAVEDATA_URI] = uri
        }
    }

    suspend fun updateBinding(button: ConsoleButton, keyCode: Int) {
        context.pkgBridgeDataStore.edit { prefs ->
            prefs[Keys.bindingKey(button)] = keyCode
            prefs[Keys.PROFILE_ID] = ControllerProfile.CUSTOM.id
        }
    }

    suspend fun applyProfile(profile: ControllerProfile) {
        context.pkgBridgeDataStore.edit { prefs ->
            prefs[Keys.PROFILE_ID] = profile.id
            when (profile) {
                ControllerProfile.DEFAULT -> {
                    ConsoleButton.entries.forEach { prefs[Keys.bindingKey(it)] = it.defaultKeyCode }
                    prefs[Keys.LEFT_DEADZONE] = 0.12f
                    prefs[Keys.RIGHT_DEADZONE] = 0.12f
                    prefs[Keys.TRIGGER_THRESHOLD] = 0.15f
                }
                ControllerProfile.ACTION -> {
                    ConsoleButton.entries.forEach { prefs[Keys.bindingKey(it)] = it.defaultKeyCode }
                    // Troca L1/L2 e R1/R2 para resposta rápida de disparo
                    prefs[Keys.bindingKey(ConsoleButton.L1)] = KeyEvent.KEYCODE_BUTTON_L2
                    prefs[Keys.bindingKey(ConsoleButton.L2)] = KeyEvent.KEYCODE_BUTTON_L1
                    prefs[Keys.bindingKey(ConsoleButton.R1)] = KeyEvent.KEYCODE_BUTTON_R2
                    prefs[Keys.bindingKey(ConsoleButton.R2)] = KeyEvent.KEYCODE_BUTTON_R1
                    prefs[Keys.LEFT_DEADZONE] = 0.08f
                    prefs[Keys.RIGHT_DEADZONE] = 0.08f
                    prefs[Keys.TRIGGER_THRESHOLD] = 0.08f
                }
                ControllerProfile.RPG -> {
                    ConsoleButton.entries.forEach { prefs[Keys.bindingKey(it)] = it.defaultKeyCode }
                    prefs[Keys.bindingKey(ConsoleButton.CROSS)] = KeyEvent.KEYCODE_BUTTON_B
                    prefs[Keys.bindingKey(ConsoleButton.CIRCLE)] = KeyEvent.KEYCODE_BUTTON_A
                    prefs[Keys.LEFT_DEADZONE] = 0.18f
                    prefs[Keys.RIGHT_DEADZONE] = 0.18f
                    prefs[Keys.TRIGGER_THRESHOLD] = 0.25f
                }
                ControllerProfile.CUSTOM -> Unit
            }
        }
    }

    suspend fun updateDeadzones(left: Float, right: Float, trigger: Float) {
        context.pkgBridgeDataStore.edit { prefs ->
            prefs[Keys.LEFT_DEADZONE] = left.coerceIn(0.0f, 0.45f)
            prefs[Keys.RIGHT_DEADZONE] = right.coerceIn(0.0f, 0.45f)
            prefs[Keys.TRIGGER_THRESHOLD] = trigger.coerceIn(0.05f, 0.6f)
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.pkgBridgeDataStore.edit { prefs -> prefs[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setTouchOverlayEnabled(enabled: Boolean) {
        context.pkgBridgeDataStore.edit { prefs -> prefs[Keys.TOUCH_OVERLAY_ENABLED] = enabled }
    }

    suspend fun setTouchStyle(style: TouchOverlayStyle) {
        context.pkgBridgeDataStore.edit { prefs -> prefs[Keys.TOUCH_STYLE] = style.id }
    }

    suspend fun updateTouchAppearance(opacity: Float, scale: Float) {
        context.pkgBridgeDataStore.edit { prefs ->
            prefs[Keys.TOUCH_OPACITY] = opacity.coerceIn(0.30f, 1.0f)
            prefs[Keys.TOUCH_SCALE] = scale.coerceIn(0.80f, 1.25f)
        }
    }

    suspend fun resetDefaults() {
        applyProfile(ControllerProfile.DEFAULT)
        context.pkgBridgeDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = true
            prefs[Keys.TOUCH_OVERLAY_ENABLED] = true
            prefs[Keys.TOUCH_STYLE] = TouchOverlayStyle.DUALSENSE_GLASS.id
            prefs[Keys.TOUCH_OPACITY] = 0.82f
            prefs[Keys.TOUCH_SCALE] = 1.0f
        }
    }
}
