// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.controller

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.github.sharif37.poskeyboard.core.config.DecimalConfig
import io.github.sharif37.poskeyboard.core.config.InputConstraints
import io.github.sharif37.poskeyboard.core.config.QwertyConfig
import io.github.sharif37.poskeyboard.core.model.KeyboardLayout
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import io.github.sharif37.poskeyboard.core.state.TextSnapshot

/**
 * A text destination that [PosKeyboardController] edits when keys are pressed.
 */
public interface PosKeyboardTarget {
    /** Keyboard type this target wants while focused. */
    public val keyboardType: KeyboardType

    /** Custom layout used when [keyboardType] is [KeyboardType.CUSTOM]. */
    public val customLayout: KeyboardLayout? get() = null

    /**
     * QWERTY rules for this field (for example [io.github.sharif37.poskeyboard.core.config.QwertyVariant.EMAIL]
     * or [QwertyConfig.submitInsertsNewline]); when `null` the controller config is used.
     */
    public val qwertyConfig: QwertyConfig? get() = null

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
    private val submitCallback: (() -> Unit)? = null,
    override val qwertyConfig: QwertyConfig? = null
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

/**
 * [PosKeyboardTarget] for a field driven by `value` / `onValueChange` with a [TextFieldValue], such as
 * an existing `BasicTextField(value: TextFieldValue, …)`. Caret and selection come from the field.
 *
 * Update [value] with every new value the field is composed with. Edits made by the keyboard are
 * reported through [onValueChange] and stay visible to the next key press until the field is composed
 * again, so fast typing does not lose characters.
 */
public class TextFieldValueTarget(
    value: TextFieldValue,
    /** Receives every edit made by the keyboard. */
    public var onValueChange: (TextFieldValue) -> Unit,
    override val keyboardType: KeyboardType,
    override val constraints: InputConstraints = InputConstraints(),
    override val decimalConfig: DecimalConfig? = null,
    override val customLayout: KeyboardLayout? = null,
    override val qwertyConfig: QwertyConfig? = null,
    override val autoShowOnFocus: Boolean = true,
    override val autoHideOnSubmit: Boolean = true,
    override val useSystemKeyboard: Boolean = false,
    override val isMasked: Boolean = false,
    private val submitCallback: (() -> Unit)? = null
) : PosKeyboardTarget {

    private var composed: TextFieldValue = value
    private var pending: TextFieldValue? = null

    /** Number of edits committed by the keyboard; observable, so callers can react after each one. */
    public var commitCount: Int by mutableIntStateOf(0)
        private set

    /** The value the field was last composed with; setting it drops any keyboard edit not yet composed. */
    public var value: TextFieldValue
        get() = pending ?: composed
        set(next) {
            if (next != composed) pending = null
            composed = next
        }

    /** Forgets keyboard edits the field did not accept (call once the field had a chance to recompose). */
    public fun clearPending() {
        pending = null
    }

    override fun snapshot(): TextSnapshot {
        val current = value
        return TextSnapshot(current.text, current.selection.start, current.selection.end)
    }

    override fun commit(text: String, cursorPosition: Int) {
        val next = TextFieldValue(text, TextRange(cursorPosition.coerceIn(0, text.length)))
        pending = next
        commitCount++
        onValueChange(next)
    }

    override fun onSubmit() {
        submitCallback?.invoke()
    }
}
