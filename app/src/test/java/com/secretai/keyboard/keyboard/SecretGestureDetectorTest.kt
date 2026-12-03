package com.secretai.keyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretGestureDetectorTest {

    private fun detector(timeout: Long = 250L, onTrigger: () -> Unit = {}) =
        SecretGestureDetector({ timeout }, onTrigger)

    @Test
    fun `A alone types normally`() {
        val d = detector()
        assertFalse(d.onPointerDown(1, true, false, 1000))
        assertFalse(d.onPointerUp(1, true, false))
        assertFalse(d.isTriggered)
    }

    @Test
    fun `I alone types normally`() {
        val d = detector()
        assertFalse(d.onPointerDown(1, false, true, 1000))
        assertFalse(d.onPointerUp(1, false, true))
        assertFalse(d.isTriggered)
    }

    @Test
    fun `A then I within timeout triggers gesture and consumes both`() {
        var triggered = 0
        val d = detector(onTrigger = { triggered++ })

        assertFalse(d.onPointerDown(1, true, false, 1000))
        assertTrue(d.onPointerDown(2, false, true, 1120))
        assertEquals(1, triggered)
        assertTrue(d.isTriggered)

        assertTrue(d.onPointerUp(1, true, false))
        assertTrue(d.onPointerUp(2, false, true))
        assertFalse(d.isTriggered)
    }

    @Test
    fun `I then A within timeout triggers gesture and consumes both`() {
        var triggered = 0
        val d = detector(onTrigger = { triggered++ })

        assertFalse(d.onPointerDown(1, false, true, 5000))
        assertTrue(d.onPointerDown(2, true, false, 5100))
        assertEquals(1, triggered)

        assertTrue(d.onPointerUp(1, false, true))
        assertTrue(d.onPointerUp(2, true, false))
    }

    @Test
    fun `A then I after timeout does not trigger`() {
        var triggered = 0
        val d = detector(onTrigger = { triggered++ })

        assertFalse(d.onPointerDown(1, true, false, 1000))
        assertFalse(d.onPointerDown(2, false, true, 1000 + 400)) // beyond 250ms
        assertEquals(0, triggered)
        assertFalse(d.onPointerUp(1, true, false))
        assertFalse(d.onPointerUp(2, false, true))
    }

    @Test
    fun `ACTION_CANCEL resets state cleanly`() {
        var triggered = 0
        val d = detector(onTrigger = { triggered++ })

        d.onPointerDown(1, true, false, 1000)
        d.onPointerDown(2, false, true, 1100)
        assertEquals(1, triggered)

        d.onCancel()
        assertFalse(d.isTriggered)

        // Gesture works again after cancel.
        d.onPointerDown(1, true, false, 2000)
        assertTrue(d.onPointerDown(2, false, true, 2100))
        assertEquals(2, triggered)
    }

    @Test
    fun `re-pressing a lifted finger is not consumed while other finger held`() {
        var triggered = 0
        val d = detector(onTrigger = { triggered++ })

        d.onPointerDown(1, true, false, 1000)
        d.onPointerDown(2, false, true, 1100)
        assertEquals(1, triggered)

        // Lift I first.
        assertTrue(d.onPointerUp(2, false, true))
        // Re-press I while A still down -> NOT consumed (it is a fresh press).
        assertFalse(d.onPointerDown(3, false, true, 1200))
        // A release is still consumed.
        assertTrue(d.onPointerUp(1, true, false))
        // The fresh I press releases normally.
        assertFalse(d.onPointerUp(3, false, true))
    }

    @Test
    fun `gesture fires only once per simultaneous press`() {
        var triggered = 0
        val d = detector(onTrigger = { triggered++ })

        d.onPointerDown(1, true, false, 100)
        d.onPointerDown(2, false, true, 150)
        assertEquals(1, triggered)
        // No extra trigger from extra events.
        d.onPointerDown(3, false, false, 160)
        assertEquals(1, triggered)
    }

    @Test
    fun `same pointer pressed as both keys is handled without double consume`() {
        var triggered = 0
        val d = detector(onTrigger = { triggered++ })
        // This should not be possible in practice (one pointer = one key),
        // but the detector must stay safe.
        d.onPointerDown(1, true, false, 100)
        d.onPointerDown(1, true, true, 200)
        assertEquals(1, triggered)
    }
}
