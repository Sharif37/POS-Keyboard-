// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.controller

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.config.InputConstraints
import io.github.shayahok.poskeyboard.core.model.KeyboardLayout
import io.github.shayahok.poskeyboard.core.model.KeyboardType
import io.github.shayahok.poskeyboard.core.state.TextSnapshot

/**
 * A text destination that [PosKeyboardController] edits when keys are pressed.
 */
public interface PosKeyboardTarget {
    /** Keyboard type this target wants while focused. */
    public val keyboardType: KeyboardType

    /** Custom layout used when [keyboardType] is [KeyboardType.CUSTOM]. */
    public val customLayout: KeyboardLayout? get() = null

    /** Constraints enforced on every edit. */
    public val constraints: InputConstraints get() = InputConstraints()

    /** Decimal rules; when `null` the controller config is used for [KeyboardType.DECIMAL]. */
    public val decimalConfig: DecimalConfig? get() = null

    /** Show the in-app keyboard when this target gains focus. */
    public val autoShowOnFocus: Boolean get() = true

    /** Hide the in-app keyboard after Submit. */
    public val autoHideOnSubmit: Boolean get() = true

    /** When `true` the Android system keyboard is used instead of the in-app keyboard. */
    public val useSystemKeyboard: Boolean get() = false

    /** `true` for secret entry (PIN / password): key announcements avoid echoing entered characters. */
    public val isMasked: Boolean get() = false

    /** Current text and selection. */
    public fun snapshot(): TextSnapshot

    /** Replaces the whole text with [text] and collapses the caret to [cursorPosition]. */
    public fun commit(text: String, cursorPosition: Int)

    /** Invoked when Submit / Done is pressed. */
    public fun onSubmit() {}
}

/**
 * [PosKeyboardTarget] backed by a Compose [TextFieldState].
 */
public class TextFieldStateTarget(
    /** The edited [TextFieldState]. */
    public val state: TextFieldState,
    override val keyboardType: KeyboardType,
    override val constraints: InputConstraints = InputConstraints(),
    override val decimalConfig: DecimalConfig? = null,
    override val customLayout: KeyboardLayout? = null,
    override val autoShowOnFocus: Boolean = true,
    override val autoHideOnSubmit: Boolean = true,
    override val useSystemKeyboard: Boolean = false,
    override val isMasked: Boolean = false,
    private val submitCallback: (() -> Unit)? = null
) : PosKeyboardTarget {

    override fun snapshot(): TextSnapshot {
        val selection = state.selection
        return TextSnapshot(state.text.toString(), selection.start, selection.end)
    }

    override fun commit(text: String, cursorPosition: Int) {
        state.edit {
            replace(0, length, text)
            selection = TextRange(cursorPosition.coerceIn(0, length))
        }
    }

    override fun onSubmit() {
        submitCallback?.invoke()
    }
}
