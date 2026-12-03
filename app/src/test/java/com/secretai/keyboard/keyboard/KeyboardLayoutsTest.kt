package com.secretai.keyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutsTest {

    @Test
    fun `letters layout has four rows and qwerty keys`() {
        val rows = KeyboardLayouts.letters()
        assertEquals(4, rows.size)
        assertEquals(10, rows[0].size)
        assertEquals(9, rows[1].size)
        assertEquals(9, rows[2].size)
        assertTrue(rows[0].any { it.output == "Q" })
        assertTrue(rows[0].any { it.output == "P" })
        assertTrue(rows[0].any { it.output == "I" })
        assertTrue(rows[1].any { it.output == "A" })
    }

    @Test
    fun `bottom row contains space enter and mode keys`() {
        val bottom = KeyboardLayouts.letters()[3]
        assertTrue(bottom.any { it.type == KeyType.SPACE })
        assertTrue(bottom.any { it.type == KeyType.ENTER })
        assertTrue(bottom.any { it.type == KeyType.MODE_SYMBOLS })
    }

    @Test
    fun `symbols layout has digit row`() {
        val rows = KeyboardLayouts.symbols()
        assertTrue(rows[0].any { it.output == "1" })
        assertTrue(rows[0].any { it.output == "0" })
    }

    @Test
    fun `number and phone layouts exist`() {
        assertEquals(3, KeyboardLayouts.numbers().size)
        assertEquals(5, KeyboardLayouts.phone().size)
    }

    @Test
    fun `emoji layout returns to abc`() {
        assertTrue(KeyboardLayouts.emojis().any { row -> row.any { it.type == KeyType.MODE_ABC } })
    }
}
