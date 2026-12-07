// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.layout

import io.github.sharif37.poskeyboard.core.config.DecimalConfig
import io.github.sharif37.poskeyboard.core.config.NumericKeyOrder
import io.github.sharif37.poskeyboard.core.model.KeyAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DecimalLayoutFactoryTest {
    private fun keys(c: DecimalConfig) = DecimalLayoutFactory.create(c).pages.single().rows.flatMap { it.keys }

    @Test fun `renders digits separator backspace clear and done`() {
        val k = keys(DecimalConfig())
        ("0123456789".map { it.toString() } + listOf(".", "⌫", "CLR", "DONE")).forEach { label ->
            assertTrue("missing $label", k.any { it.primaryLabel == label })
        }
        assertEquals(KeyAction.InsertText("."), k.first { it.id == DecimalLayoutFactory.KEY_SEPARATOR }.action)
    }

    @Test fun `comma separator is configurable`() {
        val sep = keys(DecimalConfig(decimalSeparator = ',')).first { it.id == DecimalLayoutFactory.KEY_SEPARATOR }
        assertEquals(",", sep.primaryLabel)
        assertEquals(KeyAction.InsertText(","), sep.action)
    }

    @Test fun `calculator order puts 7 8 9 first and double zero optional`() {
        val layout = DecimalLayoutFactory.create(DecimalConfig(keyOrder = NumericKeyOrder.CALCULATOR, showDoubleZeroKey = true))
        assertEquals(listOf("7", "8", "9"), layout.pages.single().rows[0].keys.take(3).map { it.primaryLabel })
        assertTrue(layout.pages.single().rows[3].keys.any { it.primaryLabel == "00" })
    }

    @Test fun `hidden keys become invisible spacers`() {
        val k = keys(DecimalConfig(showClearKey = false, hiddenKeyIds = setOf("key_5")))
        assertFalse(k.first { it.id == "key_5" }.isVisible)
        assertTrue(k.none { it.id == DecimalLayoutFactory.KEY_CLEAR })
    }
}
