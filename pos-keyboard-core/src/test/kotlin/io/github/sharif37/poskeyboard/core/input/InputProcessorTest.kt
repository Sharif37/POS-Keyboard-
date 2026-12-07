// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.input

import io.github.sharif37.poskeyboard.core.config.DecimalConfig
import io.github.sharif37.poskeyboard.core.config.InputConstraints
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.state.TextSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class InputProcessorTest {
    private val processor = InputProcessor()
    private fun ins(s: String) = KeyAction.InsertText(s)

    @Test fun `insert at end appends and advances cursor`() {
        assertEquals(TextEditResult.Updated("12", 2), processor.apply(TextSnapshot("1", 1, 1), ins("2")))
    }

    @Test fun `insert mid-string inserts at selectionStart`() {
        assertEquals(TextEditResult.Updated("1X23", 2), processor.apply(TextSnapshot("123", 1, 1), ins("X")))
    }

    @Test fun `insert replaces selected range only`() {
        assertEquals(TextEditResult.Updated("1994", 3), processor.apply(TextSnapshot("1234", 1, 3), ins("99")))
    }

    @Test fun `reversed selection is normalized`() {
        assertEquals(TextEditResult.Updated("1X4", 2), processor.apply(TextSnapshot("1234", 3, 1), ins("X")))
    }

    @Test fun `backspace collapsed deletes previous char`() {
        assertEquals(TextEditResult.Updated("134", 1), processor.apply(TextSnapshot("1234", 2, 2), KeyAction.Backspace))
    }

    @Test fun `backspace at start is no-op`() {
        assertEquals(TextEditResult.NoOp, processor.apply(TextSnapshot("12", 0, 0), KeyAction.Backspace))
    }

    @Test fun `backspace with selection deletes only the range`() {
        assertEquals(TextEditResult.Updated("14", 1), processor.apply(TextSnapshot("1234", 1, 3), KeyAction.Backspace))
    }

    @Test fun `backspace removes whole surrogate pair`() {
        val s = "a😀b"
        assertEquals(TextEditResult.Updated("ab", 1), processor.apply(TextSnapshot(s, 3, 3), KeyAction.Backspace))
    }

    @Test fun `clear empties text and no-ops when empty`() {
        assertEquals(TextEditResult.Updated("", 0), processor.apply(TextSnapshot("12", 1, 1), KeyAction.Clear))
        assertEquals(TextEditResult.NoOp, processor.apply(TextSnapshot(""), KeyAction.Clear))
    }

    @Test fun `non text actions are no-op`() {
        assertEquals(TextEditResult.NoOp, processor.apply(TextSnapshot("1"), KeyAction.Submit))
        assertEquals(TextEditResult.NoOp, processor.apply(TextSnapshot("1"), KeyAction.ToggleShift))
    }

    @Test fun `space inserts a space`() {
        assertEquals(TextEditResult.Updated("a b", 2), processor.apply(TextSnapshot("ab", 1, 1), KeyAction.Space))
    }

    @Test fun `maxLength rejects overflow but allows selection replacement`() {
        val p = InputProcessor(InputConstraints(maxLength = 4))
        assertEquals(TextEditResult.Rejected, p.apply(TextSnapshot("1234"), ins("5")))
        assertEquals(TextEditResult.Updated("1534", 2), p.apply(TextSnapshot("1234", 1, 2), ins("5")))
    }

    @Test fun `custom validator is honored`() {
        val p = InputProcessor(InputConstraints(validator = { it.none { c -> c == '9' } }))
        assertEquals(TextEditResult.Rejected, p.apply(TextSnapshot("1"), ins("9")))
    }

    // --- Decimal ---
    private val dec = DecimalConfig(maxDecimalPlaces = 2)

    @Test fun `decimal blocks duplicate separators`() {
        assertEquals(TextEditResult.Rejected, processor.apply(TextSnapshot("1.5"), ins("."), dec))
    }

    @Test fun `decimal blocks excess decimal places`() {
        assertEquals(TextEditResult.Rejected, processor.apply(TextSnapshot("1.25"), ins("3"), dec))
        assertEquals(TextEditResult.Updated("1.35", 3), processor.apply(TextSnapshot("1.25", 2, 3), ins("3"), dec))
    }

    @Test fun `decimal auto-prefixes leading zero`() {
        assertEquals(TextEditResult.Updated("0.", 2), processor.apply(TextSnapshot(""), ins("."), dec))
        assertEquals(TextEditResult.Updated("-0.", 3), processor.apply(TextSnapshot("-"), ins("."), dec.copy(allowNegative = true)))
    }

    @Test fun `decimal without auto prefix keeps bare separator`() {
        assertEquals(
            TextEditResult.Updated(".", 1),
            processor.apply(TextSnapshot(""), ins("."), dec.copy(autoPrefixLeadingZero = false))
        )
    }

    @Test fun `decimal allows replacing selection containing the separator`() {
        // "1.5" with "." selected, typing "." again keeps a single separator
        assertEquals(TextEditResult.Updated("1.5", 2), processor.apply(TextSnapshot("1.5", 1, 2), ins("."), dec))
        // "1.5" with "." selected, typing a digit removes the separator: "125"
        assertEquals(TextEditResult.Updated("125", 2), processor.apply(TextSnapshot("1.5", 1, 2), ins("2"), dec))
        // whole value selected and replaced by a new decimal
        assertEquals(TextEditResult.Updated("2.5", 3), processor.apply(TextSnapshot("1.5", 0, 3), ins("2.5"), dec))
        // typing "." when a separator exists outside the selection is still rejected
        assertEquals(TextEditResult.Rejected, processor.apply(TextSnapshot("1.5", 2, 3), ins("."), dec))
    }

    @Test fun `decimal maxIntegerDigits and negative`() {
        val c = DecimalConfig(maxIntegerDigits = 3, allowNegative = true)
        assertEquals(TextEditResult.Rejected, processor.apply(TextSnapshot("999"), ins("9"), c))
        assertEquals(TextEditResult.Updated("-", 1), processor.apply(TextSnapshot(""), ins("-"), c))
        assertEquals(TextEditResult.Rejected, processor.apply(TextSnapshot("5", 1, 1), ins("-"), c))
        assertEquals(TextEditResult.Updated("-5", 2), processor.apply(TextSnapshot("-"), ins("5"), c))
        assertEquals(TextEditResult.Rejected, processor.apply(TextSnapshot(""), ins("-"), DecimalConfig()))
    }

    @Test fun `composite and maxLength validators`() {
        val v = CompositeValidator(MaxLengthValidator(3), DecimalValidator(DecimalConfig()))
        org.junit.Assert.assertTrue(v.isValid("1.5"))
        org.junit.Assert.assertFalse(v.isValid("1.55"))
        org.junit.Assert.assertFalse(v.isValid("a"))
        org.junit.Assert.assertTrue(CompositeValidator().isValid("anything"))
    }

    @Test fun `comma separator works`() {
        val c = DecimalConfig(decimalSeparator = ',')
        assertEquals(TextEditResult.Updated("0,", 2), processor.apply(TextSnapshot(""), ins(","), c))
        assertEquals(TextEditResult.Rejected, processor.apply(TextSnapshot("1"), ins("."), c))
    }
}
