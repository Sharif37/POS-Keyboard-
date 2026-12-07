// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PosKeyboardThemeTest {
    @Test fun `light dark and high contrast themes are distinct presets`() {
        val light = PosKeyboardDefaults.lightTheme()
        val dark = PosKeyboardDefaults.darkTheme()
        val hc = PosKeyboardDefaults.highContrastTheme()
        assertNotEquals(light.colors, dark.colors)
        assertNotEquals(light.colors, hc.colors)
        assertNotEquals(dark.colors, hc.colors)
        assertEquals(PosKeyboardDefaults.theme(), light)
    }

    @Test fun `theme parts can be overridden with copy`() {
        val t = PosKeyboardDefaults.theme()
        val custom = t.copy(colors = t.colors.copy(submitKeyBackground = Color.Magenta))
        assertEquals(Color.Magenta, custom.colors.submitKeyBackground)
        assertEquals(t.dimensions, custom.dimensions)
    }
}
