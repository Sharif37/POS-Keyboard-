// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.controller

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.github.sharif37.poskeyboard.core.config.QwertyConfig
import io.github.sharif37.poskeyboard.core.config.QwertyVariant
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFieldValueTargetTest {

    private fun target(
        initial: TextFieldValue,
        type: KeyboardType = KeyboardType.QWERTY,
        qwerty: QwertyConfig? = null,
        onSubmit: () -> Unit = {},
        sink: MutableList<TextFieldValue> = mutableListOf()
    ) = TextFieldValueTarget(
        value = initial,
        onValueChange = { sink += it },
        keyboardType = type,
        qwertyConfig = qwerty,
        submitCallback = onSubmit
    )

    @Test
    fun `keys edit at the field caret, not at the end`() {
        val changes = mutableListOf<TextFieldValue>()
        val t = target(TextFieldValue("helo", TextRange(3)), sink = changes)
        val controller = PosKeyboardController(KeyboardType.QWERTY)
        controller.attachTarget(t)

        controller.dispatchAction(KeyAction.InsertText("l"))

        assertEquals(TextFieldValue("hello", TextRange(4)), changes.single())
    }

    @Test
    fun `a selection is replaced by the typed text`() {
        val changes = mutableListOf<TextFieldValue>()
        val t = target(TextFieldValue("cat", TextRange(0, 3)), sink = changes)
        val controller = PosKeyboardController(KeyboardType.QWERTY)
        controller.attachTarget(t)

        controller.dispatchAction(KeyAction.InsertText("d"))

        assertEquals("d", changes.single().text)
    }

    @Test
    fun `a second key before recomposition builds on the first edit`() {
        val changes = mutableListOf<TextFieldValue>()
        val t = target(TextFieldValue(""), sink = changes)
        val controller = PosKeyboardController(KeyboardType.QWERTY)
        controller.attachTarget(t)

        controller.dispatchAction(KeyAction.InsertText("a"))
        controller.dispatchAction(KeyAction.InsertText("b"))

        assertEquals("ab", changes.last().text)
        assertEquals(2, t.commitCount)
    }

    @Test
    fun `a sanitized value from the field replaces the pending edit`() {
        val t = target(TextFieldValue("12"))
        val controller = PosKeyboardController(KeyboardType.QWERTY)
        controller.attachTarget(t)
        controller.dispatchAction(KeyAction.InsertText("x"))

        t.value = TextFieldValue("12", TextRange(2))
        t.value = TextFieldValue("12 ", TextRange(3))

        assertEquals("12 ", t.snapshot().text)
    }

    @Test
    fun `a rejected edit is dropped once pending is cleared`() {
        val t = target(TextFieldValue("123456", TextRange(6)))
        val controller = PosKeyboardController(KeyboardType.QWERTY)
        controller.attachTarget(t)
        controller.dispatchAction(KeyAction.InsertText("7"))
        assertEquals("1234567", t.snapshot().text)

        t.clearPending()

        assertEquals("123456", t.snapshot().text)
    }

    @Test
    fun `submit inserts a line break when the field asks for it`() {
        var submitted = false
        val changes = mutableListOf<TextFieldValue>()
        val t = target(
            TextFieldValue("line", TextRange(4)),
            qwerty = QwertyConfig(submitInsertsNewline = true),
            onSubmit = { submitted = true },
            sink = changes
        )
        val controller = PosKeyboardController(KeyboardType.QWERTY)
        controller.attachTarget(t)

        controller.dispatchAction(KeyAction.Submit)

        assertEquals("line\n", changes.single().text)
        assertFalse(submitted)
        assertTrue(controller.isVisible)
    }

    @Test
    fun `submit still submits and hides for a normal field`() {
        var submitted = false
        val t = target(TextFieldValue("x"), onSubmit = { submitted = true })
        val controller = PosKeyboardController(KeyboardType.QWERTY)
        controller.attachTarget(t)

        controller.dispatchAction(KeyAction.Submit)

        assertTrue(submitted)
        assertFalse(controller.isVisible)
    }

    @Test
    fun `newline option only applies to QWERTY targets`() {
        var submitted = false
        val t = target(
            TextFieldValue("12"),
            type = KeyboardType.NUMERIC,
            qwerty = QwertyConfig(submitInsertsNewline = true),
            onSubmit = { submitted = true }
        )
        val controller = PosKeyboardController(KeyboardType.NUMERIC)
        controller.attachTarget(t)

        controller.dispatchAction(KeyAction.Submit)

        assertTrue(submitted)
    }

    @Test
    fun `target exposes its own QWERTY config`() {
        val t = target(TextFieldValue(""), qwerty = QwertyConfig(variant = QwertyVariant.EMAIL))
        assertEquals(QwertyVariant.EMAIL, t.qwertyConfig?.variant)
    }
}
