package com.secretai.keyboard.keyboard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleSpaceDetectorTest {

    private fun detector(window: Long = 350L, onTrigger: () -> Unit = {}) =
        DoubleSpaceDetector({ window }, onTrigger)

    @Test
    fun `single space commits normally`() {
        val d = detector()
        // First space primes but is NOT consumed → caller commits it.
        assertFalse(d.onSpacePress(1000L))
        assertFalse(d.isTriggered)
    }

    @Test
    fun `two quick spaces trigger and consume the second`() {
        var triggers = 0
        val d = detector(onTrigger = { triggers++ })

        assertFalse(d.onSpacePress(1000L))   // committed
        assertTrue(d.onSpacePress(1100L))    // consumed, triggers
        assertTrue(d.isTriggered)
        assertTrue(triggers == 1)
    }

    @Test
    fun `second space after the window does not trigger`() {
        var triggers = 0
        val d = detector(window = 350L, onTrigger = { triggers++ })

        assertFalse(d.onSpacePress(1000L))
        // 500 ms later: outside the 350 ms window, so this is a fresh first press.
        assertFalse(d.onSpacePress(1500L))
        assertFalse(d.isTriggered)
        assertTrue(triggers == 0)
    }

    @Test
    fun `a non-space key cancels a primed space`() {
        var triggers = 0
        val d = detector(onTrigger = { triggers++ })

        assertFalse(d.onSpacePress(1000L))
        d.onOtherKey()                        // e.g. user typed a letter
        // Next space must prime again, not complete a double-tap.
        assertFalse(d.onSpacePress(1100L))
        assertFalse(d.isTriggered)
        assertTrue(triggers == 0)
    }

    @Test
    fun `three spaces in a row trigger once then start over`() {
        var triggers = 0
        val d = detector(onTrigger = { triggers++ })

        assertFalse(d.onSpacePress(1000L))   // first
        assertTrue(d.onSpacePress(1100L))    // triggers, state reset
        assertFalse(d.onSpacePress(1150L))   // new first space
        assertTrue(triggers == 1)
    }

    @Test
    fun `consumeTrigger clears the flag`() {
        val d = detector()
        d.onSpacePress(1000L)
        d.onSpacePress(1050L)
        assertTrue(d.isTriggered)
        d.consumeTrigger()
        assertFalse(d.isTriggered)
    }
}
