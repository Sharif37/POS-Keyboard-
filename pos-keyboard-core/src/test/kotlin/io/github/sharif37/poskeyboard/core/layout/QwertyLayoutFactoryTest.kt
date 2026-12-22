// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.layout

import io.github.sharif37.poskeyboard.core.config.QwertyConfig
import io.github.sharif37.poskeyboard.core.config.QwertyVariant
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QwertyLayoutFactoryTest {
    private val layout = QwertyLayoutFactory.create()

    @Test fun `has alpha and two symbol pages`() {
        assertEquals(
            listOf("alpha", "symbols_primary", "symbols_secondary"),
            layout.pages.map { it.id }
        )
        assertEquals("alpha", layout.initialPageId)
    }

    @Test fun `alpha letters have uppercase shifted label and action`() {
        val q = layout.pageOrDefault("alpha").rows.flatMap { it.keys }.first { it.id == "key_q" }
        assertEquals("Q", q.resolveLabel(shifted = true))
        assertEquals(KeyAction.InsertText("Q"), q.resolveAction(shifted = true))
        assertEquals(KeyAction.InsertText("q"), q.resolveAction(shifted = false))
    }

    @Test fun `alpha contains shift space backspace and page switch`() {
        val keys = layout.pageOrDefault("alpha").rows.flatMap { it.keys }
        assertTrue(keys.any { it.role == KeyRole.SHIFT && it.action == KeyAction.ToggleShift })
        assertTrue(keys.any { it.role == KeyRole.SPACE && it.weight > 3f })
        assertTrue(keys.any { it.role == KeyRole.BACKSPACE })
        assertEquals(KeyAction.SwitchPage("symbols_primary"), keys.first { it.id == "key_to_symbols" }.action)
    }

    @Test fun `symbol pages navigate to each other and back to alpha`() {
        val primary = layout.pageOrDefault("symbols_primary").rows.flatMap { it.keys }
        val secondary = layout.pageOrDefault("symbols_secondary").rows.flatMap { it.keys }
        assertEquals(KeyAction.SwitchPage("symbols_secondary"), primary.first { it.id == "key_to_secondary" }.action)
        assertEquals(KeyAction.SwitchPage("alpha"), primary.first { it.id == "key_to_alpha" }.action)
        assertEquals(KeyAction.SwitchPage("symbols_primary"), secondary.first { it.id == "key_to_primary" }.action)
        assertEquals(KeyAction.SwitchPage("alpha"), secondary.first { it.id == "key_to_alpha" }.action)
        assertTrue(primary.none { it.shiftedLabel != null })
    }

    @Test fun `number row optional and has digits 1 to 0`() {
        val without = layout.pageOrDefault("alpha").rows
        val with = QwertyLayoutFactory.create(QwertyConfig(showNumberRow = true)).pageOrDefault("alpha").rows
        assertEquals(without.size + 1, with.size)
        assertEquals("1234567890".map { it.toString() }, with.first().keys.map { it.primaryLabel })
    }

    @Test fun `hide key and hidden ids are honored`() {
        fun ids(c: QwertyConfig) = QwertyLayoutFactory.create(c).pageOrDefault("alpha").rows.flatMap { it.keys }
        assertTrue(ids(QwertyConfig(showHideKey = true)).any { it.id == "key_hide" })
        assertFalse(ids(QwertyConfig(showHideKey = false)).any { it.id == "key_hide" })
        assertFalse(ids(QwertyConfig(hiddenKeyIds = setOf("key_x"))).first { it.id == "key_x" }.isVisible)
    }

    @Test fun `email variant puts at sign and dot com on the letters bottom row`() {
        val email = QwertyLayoutFactory.create(QwertyConfig(variant = QwertyVariant.EMAIL))
        val bottom = email.pageOrDefault("alpha").rows.last().keys
        assertEquals(KeyAction.InsertText("@"), bottom.first { it.id == QwertyLayoutFactory.KEY_AT }.action)
        assertEquals(KeyAction.InsertText(".com"), bottom.first { it.id == QwertyLayoutFactory.KEY_DOT_COM }.action)
        assertTrue(bottom.any { it.id == "key_period" })
        assertFalse(bottom.any { it.id == "key_comma" })
        assertEquals(3f, bottom.first { it.role == KeyRole.SPACE }.weight)
    }

    @Test fun `email variant keeps the symbol pages unchanged`() {
        val email = QwertyLayoutFactory.create(QwertyConfig(variant = QwertyVariant.EMAIL))
        assertEquals(layout.pageOrDefault("symbols_primary"), email.pageOrDefault("symbols_primary"))
        assertTrue(email.pageOrDefault("symbols_primary").rows.last().keys.any { it.id == "key_comma" })
    }

    @Test fun `text variant has no email keys`() {
        val keys = layout.pageOrDefault("alpha").rows.flatMap { it.keys }
        assertFalse(keys.any { it.id == QwertyLayoutFactory.KEY_AT || it.id == QwertyLayoutFactory.KEY_DOT_COM })
    }

    @Test fun `custom layout provider overrides default`() {
        val custom = QwertyConfig(layoutProvider = { QwertyLayoutFactory.create().copy(id = "custom") })
        assertEquals("custom", QwertyLayoutFactory.create(custom).id)
    }
}
