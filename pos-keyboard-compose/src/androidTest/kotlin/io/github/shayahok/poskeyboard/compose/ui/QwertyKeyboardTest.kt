// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.shayahok.poskeyboard.core.config.QwertyConfig
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class QwertyKeyboardTest {
    @get:Rule
    val rule = createComposeRule()

    private val events = mutableListOf<PosKeyEvent>()
    private fun chars() = events.filterIsInstance<PosKeyEvent.CharacterInput>().map { it.text }
    private fun shifts() = events.filterIsInstance<PosKeyEvent.ShiftChanged>().map { it.shiftState }

    private fun show(config: QwertyConfig = QwertyConfig()) {
        events.clear()
        rule.setContent { QwertyKeyboard(config = config, onKeyEvent = { events.add(it) }) }
    }

    @Test
    fun singleTapShift_uppercasesOneCharacter_thenReturnsToOff() {
        show()
        rule.onNodeWithContentDescription("Shift").performClick()
        rule.onNodeWithText("Q").assertIsDisplayed()
        rule.onNodeWithText("Q").performClick()
        rule.onNodeWithText("q").assertIsDisplayed() // auto-reset
        rule.onNodeWithText("q").performClick()
        assertEquals(listOf("Q", "q"), chars())
        assertEquals(listOf(ShiftState.SHIFT_ONCE, ShiftState.OFF), shifts())
    }

    @Test
    fun doubleTapShift_activatesCapsLock_andStaysAcrossCharacters() {
        show()
        rule.onNodeWithContentDescription("Shift").performTouchInput { doubleClick(delayMillis = 50) }
        rule.onNodeWithText("A").performClick()
        rule.onNodeWithText("B").performClick()
        assertEquals(listOf("A", "B"), chars())
        assertEquals(listOf(ShiftState.SHIFT_ONCE, ShiftState.CAPS_LOCK), shifts())
        rule.onNodeWithContentDescription("Shift").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Caps lock enabled")
        )
    }

    @Test
    fun longPressShift_activatesCapsLock() {
        show()
        rule.onNodeWithContentDescription("Shift").performTouchInput { longClick(durationMillis = 700) }
        rule.onNodeWithText("Z").performClick()
        rule.onNodeWithText("Z").assertIsDisplayed() // still upper case
        assertEquals(ShiftState.CAPS_LOCK, shifts().last())
        assertEquals(listOf("Z"), chars())
    }

    @Test
    fun symbolPages_switchLabelsAndActions() {
        show()
        rule.onNodeWithText("q").assertIsDisplayed()
        rule.onNodeWithText("?123").performClick()
        rule.onNodeWithText("q").assertDoesNotExist()
        rule.onNodeWithText("@").performClick()
        rule.onNodeWithText("#+=").performClick()
        rule.onNodeWithText("€").performClick()
        rule.onNodeWithText("?123").performClick()
        rule.onNodeWithText("ABC").performClick()
        rule.onNodeWithText("q").assertIsDisplayed()
        assertEquals(listOf("@", "€"), chars())
        assertEquals(
            listOf("symbols_primary", "symbols_secondary", "symbols_primary", "alpha"),
            events.filterIsInstance<PosKeyEvent.PageChanged>().map { it.pageId }
        )
    }

    @Test
    fun spaceAndBackspaceAndEnter_emitEvents() {
        show()
        rule.onNodeWithText("space").performClick()
        rule.onNodeWithContentDescription("Backspace").performClick()
        rule.onNodeWithText("ENTER").performClick()
        assertEquals(PosKeyEvent.CharacterInput("key_space", " "), events[0])
        assertEquals(PosKeyEvent.Backspace("key_backspace"), events[1])
        assertEquals(PosKeyEvent.Submit("key_submit"), events[2])
    }

    @Test
    fun numberRow_rendersDigits1To0_whenEnabled() {
        show(QwertyConfig(showNumberRow = true))
        "1234567890".forEach { rule.onNodeWithText(it.toString()).assertIsDisplayed() }
    }

    @Test
    fun numberRow_absentByDefault() {
        show()
        rule.onNodeWithText("1").assertDoesNotExist()
    }
}
