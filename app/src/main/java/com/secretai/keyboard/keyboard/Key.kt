package com.secretai.keyboard.keyboard

/** What a key does when pressed. */
enum class KeyType {
    LETTER,
    NUMBER,
    SPECIAL,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    MODE_SYMBOLS,
    MODE_ABC,
    MODE_EMOJI,
    AT,
    DOT,
    COMMA,
    EMOJI
}

enum class ShiftState { OFF, ON, CAPS }

enum class LayoutType { LETTERS, SYMBOLS, SYMBOLS_2, NUMBERS, PHONE, EMOJI }

/**
 * A single key definition.
 *
 * [output] is the text committed to the InputConnection. [code] is the
 * KeyEvent code used by special keys (enter, backspace). [iconRes] is a
 * drawable rendered instead of [label] when non-zero.
 */
data class Key(
    val label: String,
    val output: String = "",
    val code: Int = 0,
    val type: KeyType = KeyType.LETTER,
    val widthWeight: Float = 1f,
    val iconRes: Int = 0
)

data class KeyboardState(
    val layout: LayoutType = LayoutType.LETTERS,
    val shiftState: ShiftState = ShiftState.OFF
)

/** Snapshot of non-secret settings consumed by the keyboard. */
data class KeyboardPrefs(
    val height: Int = 1,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val suggestions: Boolean = true,
    val autocorrect: Boolean = false,
    val gestureEnabled: Boolean = true,
    val gestureTimeoutMs: Int = 250
)
