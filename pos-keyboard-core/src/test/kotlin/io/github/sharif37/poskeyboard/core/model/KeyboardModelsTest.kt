// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.model

import io.github.sharif37.poskeyboard.core.state.KeyboardState
import io.github.sharif37.poskeyboard.core.state.ShiftState
import io.github.sharif37.poskeyboard.core.state.TextSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardModelsTest {

    @Test
    fun `KeyDefinition resolves shifted label and action when shifted`() {
        val key = KeyDefinition(
            id = "key_a",
            primaryLabel = "a",
            action = KeyAction.InsertText("a"),
            shiftedLabel = "A",
            shiftedAction = KeyAction.InsertText("A")
        )

        assertEquals("a", key.resolveLabel(shifted = false))
        assertEquals("A", key.resolveLabel(shifted = true))
        assertEquals(KeyAction.InsertText("a"), key.resolveAction(shifted = false))
        assertEquals(KeyAction.InsertText("A"), key.resolveAction(shifted = true))
    }

    @Test
    fun `KeyboardLayout pageOrDefault returns matching page or initial page`() {
        val mainPage = KeyboardPage(
            id = "alpha",
            rows = listOf(KeyboardRow(listOf(KeyDefinition("q", "q", KeyAction.InsertText("q")))))
        )
        val symPage = KeyboardPage(
            id = "sym",
            rows = listOf(KeyboardRow(listOf(KeyDefinition("at", "@", KeyAction.InsertText("@")))))
        )
        val layout = KeyboardLayout(id = "qwerty", pages = listOf(mainPage, symPage))

        assertEquals(symPage, layout.pageOrDefault("sym"))
        assertEquals(mainPage, layout.pageOrDefault("missing"))
        assertEquals(mainPage, layout.pageOrDefault(null))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `KeyboardLayout rejects invalid initialPageId`() {
        val page = KeyboardPage(
            id = "main",
            rows = listOf(KeyboardRow(listOf(KeyDefinition("1", "1", KeyAction.InsertText("1")))))
        )
        KeyboardLayout(id = "bad", pages = listOf(page), initialPageId = "nonexistent")
    }

    @Test
    fun `TextSnapshot normalizes reversed selection bounds`() {
        val snapshot = TextSnapshot(text = "12345", selectionStart = 4, selectionEnd = 1)
        assertEquals(1, snapshot.minSelection)
        assertEquals(4, snapshot.maxSelection)
        assertTrue(snapshot.hasSelection)

        val collapsed = TextSnapshot(text = "12345", selectionStart = 99, selectionEnd = 99)
        assertEquals(5, collapsed.minSelection)
        assertFalse(collapsed.hasSelection)
    }

    @Test
    fun `KeyboardState reports isShifted accurately`() {
        assertFalse(KeyboardState(shiftState = ShiftState.OFF).isShifted)
        assertTrue(KeyboardState(shiftState = ShiftState.SHIFT_ONCE).isShifted)
        assertTrue(KeyboardState(shiftState = ShiftState.CAPS_LOCK).isShifted)
    }
}
