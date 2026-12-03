package com.secretai.keyboard.keyboard

import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

/**
 * Owns the keyboard's logical state and translates key presses into
 * [InputConnection] operations. All state lives here; the view only renders.
 */
class KeyboardController(
    private val inputConnectionProvider: () -> InputConnection?,
    private val editorInfoProvider: () -> EditorInfo?,
    private val onUiChanged: () -> Unit
) {

    var prefs = KeyboardPrefs()

    var state: KeyboardState = KeyboardState()
        private set

    fun setLayoutForEditor() {
        state = state.copy(layout = layoutFor(editorInfoProvider()), shiftState = ShiftState.OFF)
        onUiChanged()
    }

    fun isPasswordField(): Boolean {
        val editor = editorInfoProvider() ?: return false
        val variation = editor.inputType and InputType.TYPE_MASK_VARIATION
        return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
    }

    fun isEmailOrUri(): Boolean {
        val editor = editorInfoProvider() ?: return false
        val variation = editor.inputType and InputType.TYPE_MASK_VARIATION
        return variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_SUBJECT ||
            variation == InputType.TYPE_TEXT_VARIATION_URI
    }

    fun aiAllowed(): Boolean = !isPasswordField()

    /** Rows to render, with shift applied and email-specific keys inserted. */
    fun currentRows(): List<List<Key>> {
        val base = when (state.layout) {
            LayoutType.LETTERS -> KeyboardLayouts.letters()
            LayoutType.SYMBOLS -> KeyboardLayouts.symbols()
            LayoutType.SYMBOLS_2 -> KeyboardLayouts.symbols2()
            LayoutType.NUMBERS -> KeyboardLayouts.numbers()
            LayoutType.PHONE -> KeyboardLayouts.phone()
            LayoutType.EMOJI -> KeyboardLayouts.emojis()
        }

        var rows = base
        if (state.layout == LayoutType.LETTERS) {
            val upper = state.shiftState != ShiftState.OFF
            rows = base.map { row ->
                row.map { k ->
                    if (k.type == KeyType.LETTER) {
                        val transformed = if (upper) k.label.uppercase() else k.label.lowercase()
                        k.copy(label = transformed, output = transformed)
                    } else k
                }
            }
            if (isEmailOrUri()) {
                rows = rows.map { row ->
                    row.map { k ->
                        if (k.type == KeyType.DOT) {
                            Key("@", output = "@", type = KeyType.AT, widthWeight = k.widthWeight)
                        } else k
                    }
                }
            }
        }
        return rows
    }

    fun handleKey(key: Key) {
        when (key.type) {
            KeyType.LETTER, KeyType.NUMBER, KeyType.SPECIAL,
            KeyType.SPACE, KeyType.COMMA, KeyType.DOT, KeyType.AT, KeyType.EMOJI ->
                commit(key)
            KeyType.SHIFT -> handleShift()
            KeyType.BACKSPACE -> backspace()
            KeyType.ENTER -> enter()
            KeyType.MODE_SYMBOLS -> toggleSymbolPage()
            KeyType.MODE_ABC -> setLayout(LayoutType.LETTERS)
            KeyType.MODE_EMOJI -> setLayout(LayoutType.EMOJI)
        }
    }

    private fun commit(key: Key) {
        val text = if (key.output.isNotEmpty()) key.output else key.label
        val ic = inputConnectionProvider() ?: return
        ic.commitText(text, 1)
        if (key.type == KeyType.LETTER && state.shiftState == ShiftState.ON) {
            state = state.copy(shiftState = ShiftState.OFF)
            onUiChanged()
        }
    }

    private fun handleShift() {
        state = when (state.shiftState) {
            ShiftState.OFF -> state.copy(shiftState = ShiftState.ON)
            ShiftState.ON -> state.copy(shiftState = ShiftState.CAPS)
            ShiftState.CAPS -> state.copy(shiftState = ShiftState.OFF)
        }
        onUiChanged()
    }

    private fun backspace() {
        val ic = inputConnectionProvider() ?: return
        val deleted = ic.deleteSurroundingText(1, 0)
        if (!deleted) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        }
    }

    private fun enter() {
        val editor = editorInfoProvider()
        val action = editor?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_UNSPECIFIED
        val ic = inputConnectionProvider() ?: return

        when {
            action != EditorInfo.IME_ACTION_UNSPECIFIED &&
                action != EditorInfo.IME_ACTION_NONE -> ic.performEditorAction(action)
            else -> {
                val multiline =
                    editor?.inputType?.and(InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
                if (multiline) {
                    ic.commitText("\n", 1)
                } else {
                    ic.performEditorAction(EditorInfo.IME_ACTION_DONE)
                }
            }
        }
    }

    private fun toggleSymbolPage() {
        state = when (state.layout) {
            LayoutType.LETTERS, LayoutType.NUMBERS -> state.copy(layout = LayoutType.SYMBOLS, shiftState = ShiftState.OFF)
            LayoutType.SYMBOLS -> state.copy(layout = LayoutType.SYMBOLS_2, shiftState = ShiftState.OFF)
            LayoutType.SYMBOLS_2 -> state.copy(layout = LayoutType.SYMBOLS, shiftState = ShiftState.OFF)
            else -> state
        }
        onUiChanged()
    }

    private fun setLayout(layout: LayoutType) {
        if (state.layout == layout) return
        state = state.copy(layout = layout, shiftState = ShiftState.OFF)
        onUiChanged()
    }

    private fun layoutFor(editor: EditorInfo?): LayoutType {
        val info = editor ?: return LayoutType.LETTERS
        return when (info.inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_NUMBER -> LayoutType.NUMBERS
            InputType.TYPE_CLASS_PHONE -> LayoutType.PHONE
            InputType.TYPE_CLASS_DATETIME -> LayoutType.NUMBERS
            else -> LayoutType.LETTERS
        }
    }
}
