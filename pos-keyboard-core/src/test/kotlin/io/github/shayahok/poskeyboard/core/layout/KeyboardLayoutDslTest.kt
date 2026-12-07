// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.layout

import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutDslTest {

    // The documented cash-tender example, written in well under 25 lines.
    private val cashTender = keyboardLayout(id = "cash_tender") {
        page(id = "main") {
            row {
                key("1")
                key("2")
                key("3")
                customKey("exact", "EXACT", "EXACT_TENDER")
            }
            row {
                key("4")
                key("5")
                key("6")
                customKey("cash_10", "$10", "QUICK_CASH", "10")
            }
            row {
                key("7")
                key("8")
                key("9")
                customKey("cash_20", "$20", "QUICK_CASH", "20")
            }
            row {
                key(".", ".")
                key("0")
                backspaceKey()
                submitKey("PAY")
            }
        }
    }

    @Test fun `cash tender layout builds with custom actions`() {
        val keys = cashTender.pages.single().rows.flatMap { it.keys }
        assertEquals(16, keys.size)
        assertEquals(KeyAction.Custom("QUICK_CASH", "10"), keys.first { it.id == "cash_10" }.action)
        assertEquals(KeyRole.CUSTOM, keys.first { it.id == "exact" }.role)
        assertEquals(KeyAction.InsertText("5"), keys.first { it.id == "5" }.action)
        assertEquals(KeyAction.Submit, keys.last().action)
        assertEquals("PAY", keys.last().primaryLabel)
    }

    @Test fun `multi page layout and initial page`() {
        val l = keyboardLayout("multi") {
            page("a") {
                row {
                    key("x")
                    pageKey("go_b", "B", "b")
                }
            }
            page("b", initial = true) {
                row {
                    key("y")
                    pageKey("go_a", "A", "a")
                }
            }
        }
        assertEquals(listOf("a", "b"), l.pages.map { it.id })
        assertEquals("b", l.initialPageId)
    }

    @Test fun `weight visibility and enabled flow through`() {
        val l =
            keyboardLayout {
                page {
                    row {
                        key("a", weight = 2f)
                        key("b", isVisible = false)
                        key("c", isEnabled = false)
                        spacer(0.5f)
                    }
                }
            }
        val k = l.pages.single().rows.single().keys
        assertEquals(2f, k[0].weight, 0f)
        assertFalse(k[1].isVisible)
        assertFalse(k[2].isEnabled)
        assertEquals(KeyRole.SPACER, k[3].role)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `duplicate key ids are rejected`() {
        keyboardLayout {
            page {
                row {
                    key("a")
                    key("a")
                }
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `duplicate page ids are rejected`() {
        keyboardLayout {
            page("p") { row { key("a") } }
            page("p") { row { key("b") } }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty layout is rejected`() {
        keyboardLayout { }
    }

    @Test fun `custom key keeps payload null by default`() {
        val l = keyboardLayout { page { row { customKey("x", "X", "ACT") } } }
        assertTrue(l.pages.single().rows.single().keys.single().action == KeyAction.Custom("ACT", null))
    }
}
