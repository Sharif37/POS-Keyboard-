// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.state

/**
 * Pure transition rules for the Shift / Caps Lock state machine
 * (`OFF -> SHIFT_ONCE -> CAPS_LOCK`).
 */
public object ShiftTransitions {

    /** Two Shift taps within this window activate [ShiftState.CAPS_LOCK]. */
    public const val DOUBLE_TAP_WINDOW_MS: Long = 350L

    /**
     * Next state after a Shift tap. [msSinceLastShiftTap] is the time since the previous
     * Shift tap, or `null` if there was none.
     */
    public fun onShiftTap(current: ShiftState, msSinceLastShiftTap: Long? = null): ShiftState = when (current) {
        ShiftState.OFF -> ShiftState.SHIFT_ONCE
        ShiftState.SHIFT_ONCE ->
            if (msSinceLastShiftTap != null && msSinceLastShiftTap <= DOUBLE_TAP_WINDOW_MS) {
                ShiftState.CAPS_LOCK
            } else {
                ShiftState.OFF
            }
        ShiftState.CAPS_LOCK -> ShiftState.OFF
    }

    /** Next state after a long-press / explicit Caps Lock request. */
    public fun onLockCaps(current: ShiftState): ShiftState =
        if (current == ShiftState.CAPS_LOCK) ShiftState.OFF else ShiftState.CAPS_LOCK

    /** Next state after one character was typed ([ShiftState.SHIFT_ONCE] auto-resets). */
    public fun afterCharacter(current: ShiftState): ShiftState =
        if (current == ShiftState.SHIFT_ONCE) ShiftState.OFF else current
}
