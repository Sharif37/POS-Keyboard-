// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardOverlapTest {
    private val screen = Rect(0f, 0f, 1000f, 800f)

    @Test
    fun fullWidthKeyboardCoversTheBottomOfTheScreen() {
        assertEquals(300f, keyboardOverlap(screen, Rect(0f, 500f, 1000f, 800f)), 0f)
    }

    @Test
    fun elementBesideACompactKeypadIsNotPadded() {
        assertEquals(0f, keyboardOverlap(Rect(0f, 0f, 600f, 800f), Rect(640f, 500f, 1000f, 800f)), 0f)
    }

    @Test
    fun elementAboveTheKeyboardIsNotPadded() {
        assertEquals(0f, keyboardOverlap(Rect(0f, 0f, 1000f, 400f), Rect(0f, 500f, 1000f, 800f)), 0f)
    }

    @Test
    fun overlapNeverExceedsTheElementHeight() {
        assertEquals(100f, keyboardOverlap(Rect(0f, 600f, 1000f, 700f), Rect(0f, 500f, 1000f, 800f)), 0f)
    }

    @Test
    fun noKeyboardOrNoElementMeansNoPadding() {
        assertEquals(0f, keyboardOverlap(screen, null), 0f)
        assertEquals(0f, keyboardOverlap(null, Rect(0f, 500f, 1000f, 800f)), 0f)
        assertEquals(0f, keyboardOverlap(screen, Rect(0f, 800f, 1000f, 800f)), 0f)
    }
}
