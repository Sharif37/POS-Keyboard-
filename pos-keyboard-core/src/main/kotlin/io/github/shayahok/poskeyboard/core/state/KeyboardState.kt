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
    /** Whether the keyboard is currently shown. */
    public val isVisible: Boolean = false,
    /** Active keyboard type. */
    public val keyboardType: KeyboardType = KeyboardType.NUMERIC,
    /** Current shift state. */
    public val shiftState: ShiftState = ShiftState.OFF,
    /** Id of the active layout page, or `null` for the default. */
    public val activePageId: String? = null
) {
    /** `true` when Shift or Caps Lock is active. */
    public val isShifted: Boolean
        get() = shiftState != ShiftState.OFF
}

/**
 * Immutable snapshot of text and normalized selection indices (`start <= end`).
 */
public data class TextSnapshot(
    /** The text. */
    public val text: String,
    /** Selection anchor index (may be greater than [selectionEnd]). */
    public val selectionStart: Int = text.length,
    /** Selection focus index. */
    public val selectionEnd: Int = text.length
) {
    /** Lower selection bound, clamped to the text. */
    public val minSelection: Int
        get() = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)

    /** Upper selection bound, clamped to the text. */
    public val maxSelection: Int
        get() = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)

    /** `true` when a non-empty range is selected. */
    public val hasSelection: Boolean
        get() = minSelection != maxSelection
}
