package com.secretai.keyboard.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Non-secret application settings, persisted in DataStore.
 *
 * The Enrai API key is intentionally NOT stored here. It lives in
 * [com.secretai.keyboard.security.SecureStorage] (Keystore-encrypted).
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val KEYBOARD_HEIGHT = intPreferencesKey("keyboard_height")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val SUGGESTIONS = booleanPreferencesKey("suggestions_enabled")
        val AUTOCORRECT = booleanPreferencesKey("autocorrect_enabled")
        val GESTURE = booleanPreferencesKey("gesture_enabled")
        val GESTURE_TIMEOUT = intPreferencesKey("gesture_timeout_ms")
        val LANGUAGE = stringPreferencesKey("language")
        val SELECTED_MODEL = stringPreferencesKey("selected_model")
        val TEMPERATURE = intPreferencesKey("temperature_tenths")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val REQUEST_TIMEOUT = intPreferencesKey("request_timeout_ms")
        val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
        val BUBBLE_SIZE = intPreferencesKey("bubble_size")
        val BUBBLE_OPACITY = intPreferencesKey("bubble_opacity")
        val BUBBLE_POSITION = stringPreferencesKey("bubble_position")
        val BUBBLE_X = intPreferencesKey("bubble_x")
        val BUBBLE_Y = intPreferencesKey("bubble_y")
        val BUBBLE_SNAP = booleanPreferencesKey("bubble_snap_edges")
        val BUBBLE_HAPTICS = booleanPreferencesKey("bubble_haptics")
        val FLOATING_AUTO_START = booleanPreferencesKey("floating_auto_start")
    }

    // ---- Keyboard ----

    suspend fun keyboardHeight(): Int =
        context.dataStore.data.first()[Keys.KEYBOARD_HEIGHT] ?: DEFAULT_KEYBOARD_HEIGHT

    suspend fun setKeyboardHeight(value: Int) = put(Keys.KEYBOARD_HEIGHT, value)

    suspend fun soundEnabled(): Boolean =
        context.dataStore.data.first()[Keys.SOUND] ?: DEFAULT_SOUND

    suspend fun setSoundEnabled(value: Boolean) = put(Keys.SOUND, value)

    suspend fun vibrationEnabled(): Boolean =
        context.dataStore.data.first()[Keys.VIBRATION] ?: DEFAULT_VIBRATION

    suspend fun setVibrationEnabled(value: Boolean) = put(Keys.VIBRATION, value)

    suspend fun suggestionsEnabled(): Boolean =
        context.dataStore.data.first()[Keys.SUGGESTIONS] ?: DEFAULT_SUGGESTIONS

    suspend fun setSuggestionsEnabled(value: Boolean) = put(Keys.SUGGESTIONS, value)

    suspend fun autocorrectEnabled(): Boolean =
        context.dataStore.data.first()[Keys.AUTOCORRECT] ?: DEFAULT_AUTOCORRECT

    suspend fun setAutocorrectEnabled(value: Boolean) = put(Keys.AUTOCORRECT, value)

    suspend fun gestureEnabled(): Boolean =
        context.dataStore.data.first()[Keys.GESTURE] ?: DEFAULT_GESTURE

    suspend fun setGestureEnabled(value: Boolean) = put(Keys.GESTURE, value)

    suspend fun gestureTimeoutMs(): Int =
        context.dataStore.data.first()[Keys.GESTURE_TIMEOUT] ?: DEFAULT_GESTURE_TIMEOUT_MS

    suspend fun setGestureTimeoutMs(value: Int) =
        put(Keys.GESTURE_TIMEOUT, value.coerceIn(MIN_GESTURE_TIMEOUT, MAX_GESTURE_TIMEOUT))

    suspend fun language(): String =
        context.dataStore.data.first()[Keys.LANGUAGE] ?: DEFAULT_LANGUAGE

    suspend fun setLanguage(value: String) = put(Keys.LANGUAGE, value)

    // ---- AI ----

    suspend fun selectedModel(): String? =
        context.dataStore.data.first()[Keys.SELECTED_MODEL]

    suspend fun setSelectedModel(value: String?) = putOrRemove(Keys.SELECTED_MODEL, value)

    /** Temperature stored as tenths to keep it an Int (e.g. 7 == 0.7). -1 = unset. */
    suspend fun temperatureTenths(): Int =
        context.dataStore.data.first()[Keys.TEMPERATURE] ?: DEFAULT_TEMPERATURE_TENTHS

    suspend fun setTemperatureTenths(value: Int) = put(Keys.TEMPERATURE, value)

    suspend fun maxTokens(): Int =
        context.dataStore.data.first()[Keys.MAX_TOKENS] ?: DEFAULT_MAX_TOKENS

    suspend fun setMaxTokens(value: Int) = put(Keys.MAX_TOKENS, value)

    suspend fun requestTimeoutMs(): Int =
        context.dataStore.data.first()[Keys.REQUEST_TIMEOUT] ?: DEFAULT_REQUEST_TIMEOUT_MS

    suspend fun setRequestTimeoutMs(value: Int) =
        put(Keys.REQUEST_TIMEOUT, value.coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS))

    // ---- Floating ----

    suspend fun floatingEnabled(): Boolean =
        context.dataStore.data.first()[Keys.FLOATING_ENABLED] ?: DEFAULT_FLOATING

    suspend fun setFloatingEnabled(value: Boolean) = put(Keys.FLOATING_ENABLED, value)

    suspend fun bubbleSize(): Int =
        context.dataStore.data.first()[Keys.BUBBLE_SIZE] ?: DEFAULT_BUBBLE_SIZE

    suspend fun setBubbleSize(value: Int) = put(Keys.BUBBLE_SIZE, value.coerceIn(0, 2))

    suspend fun bubbleOpacity(): Int =
        context.dataStore.data.first()[Keys.BUBBLE_OPACITY] ?: DEFAULT_BUBBLE_OPACITY

    suspend fun setBubbleOpacity(value: Int) = put(Keys.BUBBLE_OPACITY, value.coerceIn(30, 100))

    suspend fun bubblePosition(): String =
        context.dataStore.data.first()[Keys.BUBBLE_POSITION] ?: DEFAULT_BUBBLE_POSITION

    suspend fun setBubblePosition(value: String) = put(Keys.BUBBLE_POSITION, value)

    suspend fun bubbleX(): Int =
        context.dataStore.data.first()[Keys.BUBBLE_X] ?: Int.MIN_VALUE

    suspend fun bubbleY(): Int =
        context.dataStore.data.first()[Keys.BUBBLE_Y] ?: Int.MIN_VALUE

    suspend fun setBubblePosition(x: Int, y: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUBBLE_X] = x
            prefs[Keys.BUBBLE_Y] = y
        }
    }

    suspend fun clearBubblePosition() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.BUBBLE_X)
            prefs.remove(Keys.BUBBLE_Y)
        }
    }

    suspend fun bubbleSnapToEdge(): Boolean =
        context.dataStore.data.first()[Keys.BUBBLE_SNAP] ?: DEFAULT_BUBBLE_SNAP

    suspend fun setBubbleSnapToEdge(value: Boolean) = put(Keys.BUBBLE_SNAP, value)

    suspend fun bubbleHaptics(): Boolean =
        context.dataStore.data.first()[Keys.BUBBLE_HAPTICS] ?: DEFAULT_BUBBLE_HAPTICS

    suspend fun setBubbleHaptics(value: Boolean) = put(Keys.BUBBLE_HAPTICS, value)

    suspend fun floatingAutoStart(): Boolean =
        context.dataStore.data.first()[Keys.FLOATING_AUTO_START] ?: DEFAULT_AUTO_START

    suspend fun setFloatingAutoStart(value: Boolean) = put(Keys.FLOATING_AUTO_START, value)

    private suspend fun put(key: Preferences.Key<Int>, value: Int) =
        context.dataStore.edit { it[key] = value }

    private suspend fun put(key: Preferences.Key<String>, value: String) =
        context.dataStore.edit { it[key] = value }

    private suspend fun putOrRemove(key: Preferences.Key<String>, value: String?) =
        context.dataStore.edit { prefs ->
            if (value == null) prefs.remove(key) else prefs[key] = value
        }

    private suspend fun put(key: Preferences.Key<Boolean>, value: Boolean) =
        context.dataStore.edit { it[key] = value }

    companion object {
        const val HEIGHT_COMPACT = 0
        const val HEIGHT_NORMAL = 1
        const val HEIGHT_TALL = 2

        const val DEFAULT_KEYBOARD_HEIGHT = HEIGHT_NORMAL
        const val DEFAULT_SOUND = true
        const val DEFAULT_VIBRATION = true
        const val DEFAULT_SUGGESTIONS = true
        const val DEFAULT_AUTOCORRECT = false
        const val DEFAULT_GESTURE = true
        const val DEFAULT_GESTURE_TIMEOUT_MS = 350
        const val MIN_GESTURE_TIMEOUT = 120
        const val MAX_GESTURE_TIMEOUT = 500
        const val DEFAULT_LANGUAGE = "id"

        const val DEFAULT_TEMPERATURE_TENTHS = -1
        const val DEFAULT_MAX_TOKENS = 1024
        const val DEFAULT_REQUEST_TIMEOUT_MS = 30_000
        const val MIN_TIMEOUT_MS = 5_000
        const val MAX_TIMEOUT_MS = 120_000

        const val DEFAULT_FLOATING = false
        const val DEFAULT_BUBBLE_SIZE = 1
        const val DEFAULT_BUBBLE_OPACITY = 90
        const val DEFAULT_BUBBLE_POSITION = "right"
        const val DEFAULT_BUBBLE_SNAP = true
        const val DEFAULT_BUBBLE_HAPTICS = true
        const val DEFAULT_AUTO_START = false
    }
}
