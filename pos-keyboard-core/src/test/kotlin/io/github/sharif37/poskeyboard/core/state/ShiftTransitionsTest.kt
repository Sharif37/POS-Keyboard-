// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.state

import org.junit.Assert.assertEquals
import org.junit.Test

class ShiftTransitionsTest {
    @Test fun `single tap goes OFF to SHIFT_ONCE and back`() {
        assertEquals(ShiftState.SHIFT_ONCE, ShiftTransitions.onShiftTap(ShiftState.OFF))
        assertEquals(ShiftState.OFF, ShiftTransitions.onShiftTap(ShiftState.SHIFT_ONCE, 5000))
    }

    @Test fun `double tap within window locks caps`() {
        assertEquals(ShiftState.CAPS_LOCK, ShiftTransitions.onShiftTap(ShiftState.SHIFT_ONCE, 200))
        assertEquals(ShiftState.CAPS_LOCK, ShiftTransitions.onShiftTap(ShiftState.SHIFT_ONCE, ShiftTransitions.DOUBLE_TAP_WINDOW_MS))
        assertEquals(ShiftState.OFF, ShiftTransitions.onShiftTap(ShiftState.SHIFT_ONCE, ShiftTransitions.DOUBLE_TAP_WINDOW_MS + 1))
    }

    @Test fun `tap while caps locked turns it off`() {
        assertEquals(ShiftState.OFF, ShiftTransitions.onShiftTap(ShiftState.CAPS_LOCK, 10))
    }

    @Test fun `long press locks and unlocks caps`() {
        assertEquals(ShiftState.CAPS_LOCK, ShiftTransitions.onLockCaps(ShiftState.OFF))
        assertEquals(ShiftState.CAPS_LOCK, ShiftTransitions.onLockCaps(ShiftState.SHIFT_ONCE))
        assertEquals(ShiftState.OFF, ShiftTransitions.onLockCaps(ShiftState.CAPS_LOCK))
    }

    @Test fun `shift once resets after one character but caps lock stays`() {
        assertEquals(ShiftState.OFF, ShiftTransitions.afterCharacter(ShiftState.SHIFT_ONCE))
        assertEquals(ShiftState.CAPS_LOCK, ShiftTransitions.afterCharacter(ShiftState.CAPS_LOCK))
        assertEquals(ShiftState.OFF, ShiftTransitions.afterCharacter(ShiftState.OFF))
    }
}
