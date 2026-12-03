package com.secretai.keyboard.keyboard

/**
 * Detects a quick double-tap of the SPACE key to toggle the AI panel.
 *
 * Why double-space instead of the old A + I multi-touch gesture:
 * - A + I relied on two fingers landing within a few dozen milliseconds, which
 *   many touch panels report too late (or with jitter), so it failed often.
 * - Double-tapping space is a single finger and far more reliable.
 *
 * Behaviour (so normal typing still feels instant):
 * - The FIRST space commits immediately (no added latency).
 * - A SECOND space inside [windowMs] is treated as the trigger: it is NOT
 *   committed, and the previously committed space is removed so no stray
 *   space is left behind.
 * - Any non-space key press, or a second space arriving after the window,
 *   resets the state so regular typing is unaffected.
 *
 * All state is internal and single-threaded (main thread).
 */
class DoubleSpaceDetector(
    private val windowMs: () -> Long,
    private val onTriggered: () -> Unit
) {

    private var lastSpaceAt = -1L
    private var primed = false
    private var triggered = false

    /** True right after a double-space was just recognised. */
    val isTriggered: Boolean get() = triggered

    /**
     * Feed a SPACE press.
     *
     * @return true if this press completes a double-space and must NOT be
     *         committed as a space; false to commit the space normally.
     */
    fun onSpacePress(eventTime: Long): Boolean {
        if (primed && lastSpaceAt >= 0 && (eventTime - lastSpaceAt) <= windowMs()) {
            reset()
            triggered = true
            onTriggered()
            return true
        }
        lastSpaceAt = eventTime
        primed = true
        return false
    }

    /** A non-space key was pressed; cancel any primed first-space. */
    fun onOtherKey() {
        if (primed) reset()
    }

    /** Call after handling a trigger so the flag clears for the next gesture. */
    fun consumeTrigger() {
        triggered = false
    }

    fun reset() {
        lastSpaceAt = -1L
        primed = false
        triggered = false
    }
}
