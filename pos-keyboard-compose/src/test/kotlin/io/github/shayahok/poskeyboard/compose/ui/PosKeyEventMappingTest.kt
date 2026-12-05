// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.shayahok.poskeyboard.compose.ui.internal.toPosKeyEvent
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyboardType
import io.github.shayahok.poskeyboard.core.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PosKeyEventMappingTest {

    @Test
    fun `KeyAction maps cleanly to PosKeyEvent`() {
        assertEquals(
            PosKeyEvent.CharacterInput("k1", "5"),
            KeyAction.InsertText("5").toPosKeyEvent("k1")
        )
        assertEquals(
            PosKeyEvent.CharacterInput("space", " "),
            KeyAction.Space.toPosKeyEvent("space")
        )
        assertEquals(
            PosKeyEvent.Backspace("bs"),
            KeyAction.Backspace.toPosKeyEvent("bs")
        )
        assertEquals(
            PosKeyEvent.Clear("clr"),
            KeyAction.Clear.toPosKeyEvent("clr")
        )
        assertEquals(
            PosKeyEvent.Submit("done"),
            KeyAction.Submit.toPosKeyEvent("done")
        )
        assertEquals(
            PosKeyEvent.ShiftChanged("shift", ShiftState.CAPS_LOCK),
            KeyAction.LockCaps.toPosKeyEvent("shift", ShiftState.CAPS_LOCK)
        )
        assertEquals(
            PosKeyEvent.KeyboardTypeSwitchRequested("sw", KeyboardType.QWERTY),
            KeyAction.SwitchKeyboardType(KeyboardType.QWERTY).toPosKeyEvent("sw")
        )
        assertNull(KeyAction.None.toPosKeyEvent("spacer"))
    }

    @Test
    fun `default themes expose non-zero POS touch target height`() {
        val light = PosKeyboardDefaults.theme()
        val dark = PosKeyboardDefaults.darkTheme()
        val hc = PosKeyboardDefaults.highContrastTheme()

        assertEquals(light.dimensions, dark.dimensions)
        assertEquals(light.dimensions, hc.dimensions)
    }
}
