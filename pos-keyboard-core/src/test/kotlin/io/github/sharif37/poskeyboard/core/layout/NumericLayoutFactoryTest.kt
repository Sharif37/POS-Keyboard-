// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.layout

import io.github.sharif37.poskeyboard.core.config.NumericConfig
import io.github.sharif37.poskeyboard.core.config.NumericKeyOrder
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NumericLayoutFactoryTest {

    @Test
    fun `default TELEPHONE order puts 1-2-3 on first row`() {
        val layout = NumericLayoutFactory.create()
        val page = layout.pageOrDefault(null)

        assertEquals(4, page.rows.size)
        assertEquals(listOf("1", "2", "3", "⌫"), page.rows[0].keys.map { it.primaryLabel })
        assertEquals(listOf("4", "5", "6", "CLR"), page.rows[1].keys.map { it.primaryLabel })
        assertEquals(listOf("7", "8", "9", ""), page.rows[2].keys.map { it.primaryLabel })
        assertEquals(listOf("", "0", "DONE"), page.rows[3].keys.map { it.primaryLabel })
    }

    @Test
    fun `CALCULATOR order puts 7-8-9 on first row`() {
        val layout = NumericLayoutFactory.create(
            NumericConfig(keyOrder = NumericKeyOrder.CALCULATOR)
        )
        val page = layout.pageOrDefault(null)

        assertEquals(listOf("7", "8", "9"), page.rows[0].keys.take(3).map { it.primaryLabel })
        assertEquals(listOf("4", "5", "6"), page.rows[1].keys.take(3).map { it.primaryLabel })
        assertEquals(listOf("1", "2", "3"), page.rows[2].keys.take(3).map { it.primaryLabel })
    }

    @Test
    fun `optional 00, hide, and custom submit label are reflected`() {
        val layout = NumericLayoutFactory.create(
            NumericConfig(
                showDoubleZeroKey = true,
                showHideKey = true,
                showClearKey = false,
                submitLabel = "PAY"
            )
        )
        val keys = layout.pageOrDefault(null).rows.flatMap { it.keys }

        assertTrue(keys.any { it.id == NumericLayoutFactory.KEY_DOUBLE_ZERO && it.isVisible })
        assertTrue(keys.any { it.id == NumericLayoutFactory.KEY_HIDE && it.action == KeyAction.HideKeyboard })
        assertFalse(keys.any { it.id == NumericLayoutFactory.KEY_CLEAR })
        assertEquals("PAY", keys.first { it.id == NumericLayoutFactory.KEY_SUBMIT }.primaryLabel)
    }

    @Test
    fun `hiddenKeyIds preserves grid position as invisible spacer`() {
        val layout = NumericLayoutFactory.create(
            NumericConfig(hiddenKeyIds = setOf("key_5", NumericLayoutFactory.KEY_CLEAR))
        )
        val row2 = layout.pageOrDefault(null).rows[1]
        assertEquals(4, row2.keys.size)

        val hiddenDigit5 = row2.keys[1]
        assertEquals("key_5", hiddenDigit5.id)
        assertFalse(hiddenDigit5.isVisible)
        assertFalse(hiddenDigit5.isEnabled)
        assertEquals(KeyRole.SPACER, hiddenDigit5.role)
        assertEquals(KeyAction.None, hiddenDigit5.action)
    }
}
