// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.sharif37.poskeyboard.compose.ui.internal.MIN_CAPPED_ROW_HEIGHT
import io.github.sharif37.poskeyboard.compose.ui.internal.cappedRowHeight
import org.junit.Assert.assertEquals
import org.junit.Test

class CappedRowHeightTest {
    // Default theme: 6dp row spacing, 8dp container padding (16dp vertical in total).
    private val theme = PosKeyboardDefaults.theme()

    @Test
    fun `no cap keeps the row height`() {
        assertEquals(54.dp, cappedRowHeight(54.dp, 4, theme, Dp.Unspecified))
    }

    @Test
    fun `keyboard that fits keeps the row height`() {
        // 4 x 54 + 3 x 6 + 16 = 250
        assertEquals(54.dp, cappedRowHeight(54.dp, 4, theme, 250.dp))
    }

    @Test
    fun `keyboard taller than the cap shrinks its rows to fit`() {
        // (200 - 18 - 16) / 4 = 41.5
        assertEquals(41.5.dp, cappedRowHeight(54.dp, 4, theme, 200.dp))
    }

    @Test
    fun `rows never shrink below the minimum`() {
        assertEquals(MIN_CAPPED_ROW_HEIGHT, cappedRowHeight(54.dp, 4, theme, 60.dp))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `bottom anchored rejects a zero height fraction`() {
        KeyboardPresentationMode.BottomAnchored(maxHeightFraction = 0f)
    }
}
