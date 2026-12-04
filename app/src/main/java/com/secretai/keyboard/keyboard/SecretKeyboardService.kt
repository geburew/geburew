package com.secretai.keyboard.keyboard

import android.annotation.SuppressLint
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.LinearLayout
import com.secretai.keyboard.R
import com.secretai.keyboard.ai.AIController
import com.secretai.keyboard.ai.AIPanelView
import com.secretai.keyboard.ai.PanelStatus
import com.secretai.keyboard.store.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The Secret AI Keyboard input method service.
 *
 * Uses the real Android Input Method Framework (InputConnection, EditorInfo,
 * InputMethodService). This is not a mock/demo keyboard.
 */
class SecretKeyboardService : InputMethodService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val settings by lazy { SettingsRepository(this) }

    private lateinit var controller: KeyboardController
    private lateinit var aiController: AIController
    private lateinit var rootView: LinearLayout
    private var keyboardView: KeyboardView? = null
    private var panelView: AIPanelView? = null
    private var prefs = KeyboardPrefs()

    override fun onCreate() {
        super.onCreate()
        controller = KeyboardController(
            inputConnectionProvider = { currentInputConnection },
            editorInfoProvider = { currentInputEditorInfo },
            onUiChanged = { render() }
        )
        aiController = AIController(this)
    }

    override fun onDestroy() {
        aiController.release()
        scope.cancel()
        super.onDestroy()
    }

    @SuppressLint("InflateParams")
    override fun onCreateInputView(): View {
        rootView = LinearLayout(this)
        rootView.orientation = LinearLayout.VERTICAL
        rootView.setBackgroundColor(0xFF101114.toInt())

        val panel = try {
            AIPanelView(this)
        } catch (e: Exception) {
            // The AI panel layout uses Material theme attributes. If anything about
            // the host context/theme breaks inflation, fall back to a hidden stub
            // rather than crashing the whole keyboard.
            android.util.Log.e("SecretAIKeyboard", "AI panel inflate failed", e)
            AIPanelView(android.view.ContextThemeWrapper(this, R.style.Theme_SecretAIKeyboard))
        }
        panel.visibility = View.GONE
        panelView = panel
        rootView.addView(panel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val kb = KeyboardView(this)
        kb.prefs = prefs
        kb.onKey = ::onKeyPressed
        kb.onGestureTriggered = ::onGestureTriggered
        keyboardView = kb
        rootView.addView(kb, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        panel.attach(aiController, onCloseRequested = {
            aiController.close()
            updatePanelVisibility()
        })

        loadPrefs()
        render()
        return rootView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // A password/PIN field: AI must be fully off.
        val allowed = controller.aiAllowed()
        aiController.setAllowed(allowed)
        if (!allowed) {
            aiController.close()
            updatePanelVisibility()
        }
        controller.setLayoutForEditor()
        loadPrefs()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        aiController.close()
        updatePanelVisibility()
    }

    // ---- Key handling -----------------------------------------------------

    private fun onKeyPressed(key: Key) {
        controller.handleKey(key)

        if (prefs.sound) {
            val am = getSystemService(AUDIO_SERVICE) as AudioManager
            am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
        }
        if (prefs.vibration) {
            keyboardView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    /** Quick double-tap of SPACE. This is the primary AI toggle. */
    private fun onGestureTriggered() {
        if (!prefs.gestureEnabled) return
        if (!controller.aiAllowed()) return
        aiController.toggle()
        updatePanelVisibility()
    }

    private fun updatePanelVisibility() {
        val panel = panelView ?: return
        val open = aiController.isOpen()
        panel.visibility = if (open) View.VISIBLE else View.GONE
        if (open) {
            val screenH = resources.displayMetrics.heightPixels
            val height = minOf((screenH * 0.3f).toInt(), dp(230))
            panel.setPanelHeightPx(height)
        }
        // Force a relayout so the IME height tracks the panel.
        keyboardView?.requestLayout()
        rootView.requestLayout()
    }

    // ---- Rendering --------------------------------------------------------

    private fun render() {
        val kb = keyboardView ?: return
        val rows = controller.currentRows()
        kb.setContent(rows, controller.state.shiftState)
    }

    private fun loadPrefs() {
        scope.launch {
            val newPrefs = KeyboardPrefs(
                height = settings.keyboardHeight(),
                sound = settings.soundEnabled(),
                vibration = settings.vibrationEnabled(),
                suggestions = settings.suggestionsEnabled(),
                autocorrect = settings.autocorrectEnabled(),
                gestureEnabled = settings.gestureEnabled(),
                gestureTimeoutMs = settings.gestureTimeoutMs()
            )
            prefs = newPrefs
            controller.prefs = newPrefs
            keyboardView?.prefs = newPrefs
            keyboardView?.setGestureEnabled(newPrefs.gestureEnabled)
            render()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
