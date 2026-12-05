// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.state

import io.github.shayahok.poskeyboard.core.model.KeyboardType

/**
 * Uppercase / shift mode for alphabetic keyboard pages.
 */
public enum class ShiftState {
    OFF,
    SHIFT_ONCE,
    CAPS_LOCK
}

/**
 * Immutable snapshot of the keyboard controller state.
 */
public data class KeyboardState(
    public val isVisible: Boolean = false,
    public val keyboardType: KeyboardType = KeyboardType.NUMERIC,
    public val shiftState: ShiftState = ShiftState.OFF,
    public val activePageId: String? = null
) {
    public val isShifted: Boolean
        get() = shiftState != ShiftState.OFF
}

/**
 * Immutable snapshot of text and normalized selection indices (`start <= end`).
 */
public data class TextSnapshot(
    public val text: String,
    public val selectionStart: Int = text.length,
    public val selectionEnd: Int = text.length
) {
    public val minSelection: Int
        get() = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)

    public val maxSelection: Int
        get() = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)

    public val hasSelection: Boolean
        get() = minSelection != maxSelection
}
