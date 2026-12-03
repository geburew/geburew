package com.secretai.keyboard.keyboard

import kotlin.math.abs

/**
 * Detects the secret A + I simultaneous multi-touch gesture.
 *
 * Design notes:
 * - Each finger is tracked by its pointer id, not by pointer count.
 * - A + I is only recognised when both are down within [timeoutMs] of each
 *   other. If the window is exceeded the keys behave normally.
 * - Once recognised, BOTH characters are consumed so no stray "a" or "i" is
 *   committed. [onTriggered] fires exactly once per gesture.
 * - ACTION_CANCEL resets everything cleanly.
 *
 * All state is internal and single-threaded (main thread).
 */
class SecretGestureDetector(
    private val timeoutMs: () -> Long,
    private val onTriggered: () -> Unit
) {

    private var aDownAt = -1L
    private var iDownAt = -1L
    private var aPointerId = -1
    private var iPointerId = -1

    private var triggered = false
    private var consumedA = false
    private var consumedI = false

    val isTriggered: Boolean get() = triggered

    /**
     * Called when a pointer goes down on a key.
     *
     * @return true if this press is part of a triggered gesture and must NOT
     *         be committed.
     */
    fun onPointerDown(pointerId: Int, isA: Boolean, isI: Boolean, eventTime: Long): Boolean {
        if (isA) {
            aDownAt = eventTime
            aPointerId = pointerId
        }
        if (isI) {
            iDownAt = eventTime
            iPointerId = pointerId
        }

        if (!triggered && aDownAt >= 0 && iDownAt >= 0) {
            val diff = abs(aDownAt - iDownAt)
            if (diff <= timeoutMs()) {
                triggered = true
                consumedA = true
                consumedI = true
                onTriggered()
                return true
            }
        }

        // After a trigger, any already-consumed key that is re-pressed while
        // the other finger is still down must NOT be consumed again (it was
        // released first, so its consumed flag was cleared).
        return false
    }

    /**
     * Called when a pointer lifts.
     *
     * @return true if this release belongs to a consumed gesture key and the
     *         key must NOT commit its character.
     */
    fun onPointerUp(pointerId: Int, isA: Boolean, isI: Boolean): Boolean {
        val wasConsumed =
            triggered && ((isA && consumedA) || (isI && consumedI))

        if (isA && aPointerId == pointerId) {
            aDownAt = -1
            aPointerId = -1
            consumedA = false
        }
        if (isI && iPointerId == pointerId) {
            iDownAt = -1
            iPointerId = -1
            consumedI = false
        }

        // Once both fingers are up, fully reset so the next A + I can toggle again.
        if (aDownAt < 0 && iDownAt < 0) reset()
        return wasConsumed
    }

    fun onCancel() {
        reset()
    }

    fun reset() {
        aDownAt = -1
        iDownAt = -1
        aPointerId = -1
        iPointerId = -1
        triggered = false
        consumedA = false
        consumedI = false
    }
}
