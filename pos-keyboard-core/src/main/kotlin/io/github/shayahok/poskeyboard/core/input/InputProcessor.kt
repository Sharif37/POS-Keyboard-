// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.input

import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.config.InputConstraints
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.state.TextSnapshot

/**
 * Outcome of applying a [KeyAction] to a [TextSnapshot].
 */
public sealed interface TextEditResult {
    /**
     * The edit succeeded; the new [text] has the caret collapsed at [cursorPosition].
     *
     * @property text The resulting text.
     * @property cursorPosition Caret position after the edit.
     */
    public data class Updated(public val text: String, public val cursorPosition: Int) : TextEditResult

    /** The edit would violate constraints or validation and was not applied. */
    public data object Rejected : TextEditResult

    /** The action does not change the text (for example Backspace on empty text or Shift). */
    public data object NoOp : TextEditResult
}

/**
 * Deterministic, cursor- and selection-aware text editing engine, free of Android dependencies.
 *
 * Supports insertion at the caret, selection replacement, Backspace (collapsed and ranged,
 * surrogate-pair safe) and Clear, enforcing [InputConstraints] and an optional [DecimalConfig].
 */
public class InputProcessor(
    private val constraints: InputConstraints = InputConstraints()
) {

    /**
     * Applies [action] to [snapshot]. When [decimalConfig] is non-null the candidate text is also
     * validated with a [DecimalValidator] and a leading separator is prefixed with `0` if
     * [DecimalConfig.autoPrefixLeadingZero] is enabled.
     */
    public fun apply(
        snapshot: TextSnapshot,
        action: KeyAction,
        decimalConfig: DecimalConfig? = null
    ): TextEditResult = when (action) {
        is KeyAction.InsertText -> insert(snapshot, action.text, decimalConfig)
        KeyAction.Space -> insert(snapshot, " ", decimalConfig)
        KeyAction.Backspace -> backspace(snapshot)
        KeyAction.Clear ->
            if (snapshot.text.isEmpty()) TextEditResult.NoOp else TextEditResult.Updated("", 0)
        else -> TextEditResult.NoOp
    }

    private fun insert(snapshot: TextSnapshot, input: String, decimalConfig: DecimalConfig?): TextEditResult {
        if (input.isEmpty()) return TextEditResult.NoOp
        val start = snapshot.minSelection
        val end = snapshot.maxSelection
        var text = snapshot.text.substring(0, start) + input + snapshot.text.substring(end)
        var cursor = start + input.length

        if (decimalConfig != null && decimalConfig.autoPrefixLeadingZero) {
            val sep = decimalConfig.decimalSeparator
            val signLen = if (text.startsWith('-')) 1 else 0
            if (text.length > signLen && text[signLen] == sep) {
                text = text.substring(0, signLen) + "0" + text.substring(signLen)
                if (cursor > signLen) cursor += 1
            }
        }

        val maxLength = constraints.maxLength
        if (maxLength != null && text.length > maxLength) return TextEditResult.Rejected
        if (decimalConfig != null && !DecimalValidator(decimalConfig).isValid(text)) {
            return TextEditResult.Rejected
        }
        if (constraints.validator?.isValid(text) == false) return TextEditResult.Rejected
        return TextEditResult.Updated(text, cursor)
    }

    private fun backspace(snapshot: TextSnapshot): TextEditResult {
        val start = snapshot.minSelection
        val end = snapshot.maxSelection
        if (start != end) {
            return TextEditResult.Updated(
                snapshot.text.removeRange(start, end),
                start
            )
        }
        if (start == 0) return TextEditResult.NoOp
        /** The text. */
        val text = snapshot.text
        val removeFrom =
            if (start >= 2 && text[start - 1].isLowSurrogate() && text[start - 2].isHighSurrogate()) {
                start - 2
            } else {
                start - 1
            }
        return TextEditResult.Updated(text.removeRange(removeFrom, start), removeFrom)
    }
}
