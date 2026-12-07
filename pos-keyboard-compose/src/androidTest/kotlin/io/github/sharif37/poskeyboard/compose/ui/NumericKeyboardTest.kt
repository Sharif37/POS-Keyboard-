// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.sharif37.poskeyboard.core.config.KeyTriggerMode
import io.github.sharif37.poskeyboard.core.config.NumericConfig
import io.github.sharif37.poskeyboard.core.event.PosKeyEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NumericKeyboardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun numericKeyboard_rendersDigitsAndActions_andEmitsEvents() {
        val events = mutableListOf<PosKeyEvent>()

        composeRule.setContent {
            NumericKeyboard(
                config = NumericConfig(showDoubleZeroKey = true),
                onKeyEvent = { events.add(it) }
            )
        }

        listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "DONE").forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
        composeRule.onNodeWithContentDescription("Backspace").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clear").assertIsDisplayed()

        composeRule.onNodeWithText("1").performClick()
        composeRule.onNodeWithText("00").performClick()
        composeRule.onNodeWithContentDescription("Backspace").performClick()
        composeRule.onNodeWithContentDescription("Clear").performClick()
        composeRule.onNodeWithText("DONE").performClick()

        assertEquals(
            listOf(
                PosKeyEvent.CharacterInput("key_1", "1"),
                PosKeyEvent.CharacterInput("key_00", "00"),
                PosKeyEvent.Backspace("key_backspace"),
                PosKeyEvent.Clear("key_clear"),
                PosKeyEvent.Submit("key_submit")
            ),
            events
        )
    }

    @Test
    fun numericKeyboard_supportsMultiFingerRolloverOnPress() {
        val events = mutableListOf<PosKeyEvent>()

        composeRule.setContent {
            NumericKeyboard(
                triggerMode = KeyTriggerMode.ON_PRESS,
                onKeyEvent = { events.add(it) }
            )
        }

        // Press '1' with pointer 0, then press '2' with pointer 1 BEFORE lifting pointer 0
        composeRule.onNodeWithText("1").performTouchInput {
            down(pointerId = 0, position = center)
        }
        composeRule.onNodeWithText("2").performTouchInput {
            down(pointerId = 1, position = center)
        }
        composeRule.onNodeWithText("1").performTouchInput {
            up(pointerId = 0)
        }
        composeRule.onNodeWithText("2").performTouchInput {
            up(pointerId = 1)
        }

        assertEquals(
            listOf(
                PosKeyEvent.CharacterInput("key_1", "1"),
                PosKeyEvent.CharacterInput("key_2", "2")
            ),
            events
        )
    }

    @Test
    fun numericKeyboard_keysExposeButtonRoleSemantics() {
        composeRule.setContent {
            NumericKeyboard(onKeyEvent = {})
        }

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
                .and(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("5")))
        ).assertIsDisplayed()
    }

    @Test
    fun numericKeyboard_defaultKeyHeightIsAtLeast64dp() {
        composeRule.setContent { NumericKeyboard(onKeyEvent = {}) }
        listOf("1", "5", "0", "DONE").forEach {
            composeRule.onNodeWithText(it).assertHeightIsAtLeast(64.dp)
        }
    }

    @Test
    fun numericKeyboard_onRelease_emitsOnlyAfterPointerUp() {
        val events = mutableListOf<PosKeyEvent>()
        composeRule.setContent {
            NumericKeyboard(triggerMode = KeyTriggerMode.ON_RELEASE, onKeyEvent = { events.add(it) })
        }
        composeRule.onNodeWithText("7").performTouchInput { down(center) }
        composeRule.runOnIdle { assertEquals(emptyList<PosKeyEvent>(), events) }
        composeRule.onNodeWithText("7").performTouchInput { up() }
        composeRule.runOnIdle {
            assertEquals(listOf<PosKeyEvent>(PosKeyEvent.CharacterInput("key_7", "7")), events)
        }
    }

    @Test
    fun numericKeyboard_onPress_emitsBeforePointerUp() {
        val events = mutableListOf<PosKeyEvent>()
        composeRule.setContent {
            NumericKeyboard(triggerMode = KeyTriggerMode.ON_PRESS, onKeyEvent = { events.add(it) })
        }
        composeRule.onNodeWithText("7").performTouchInput { down(center) }
        composeRule.runOnIdle {
            assertEquals(listOf<PosKeyEvent>(PosKeyEvent.CharacterInput("key_7", "7")), events)
        }
        composeRule.onNodeWithText("7").performTouchInput { up() }
        composeRule.runOnIdle { assertEquals(1, events.size) }
    }

    @Test
    fun numericKeyboard_hideKeyEmitsHideRequested() {
        val events = mutableListOf<PosKeyEvent>()
        composeRule.setContent {
            NumericKeyboard(config = NumericConfig(showHideKey = true), onKeyEvent = { events.add(it) })
        }
        composeRule.onNodeWithContentDescription("Hide keyboard").performClick()
        assertEquals(listOf<PosKeyEvent>(PosKeyEvent.HideRequested("key_hide")), events)
    }

    @Test
    fun numericKeyboard_holdBackspaceRepeatsAfterDelayAndStopsOnUp() {
        val events = mutableListOf<PosKeyEvent>()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            NumericKeyboard(
                backspaceRepeatInitialDelayMs = 400L,
                backspaceRepeatIntervalMs = 50L,
                onKeyEvent = { events.add(it) }
            )
        }
        composeRule.onNodeWithContentDescription("Backspace").performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(1)
        assertEquals("immediate press emits once", 1, events.size)
        composeRule.mainClock.advanceTimeBy(300)
        assertEquals("no repeat before initial delay", 1, events.size)
        composeRule.mainClock.advanceTimeBy(200)
        val afterDelay = events.size
        assert(afterDelay >= 2) { "expected repeat after delay, got $afterDelay" }
        composeRule.mainClock.advanceTimeBy(500)
        assert(events.size > afterDelay) { "expected continued repeating" }
        assert(events.all { it is PosKeyEvent.Backspace })

        composeRule.onNodeWithContentDescription("Backspace").performTouchInput { up() }
        val atRelease = events.size
        composeRule.mainClock.advanceTimeBy(1000)
        assertEquals("no repeat after pointer up", atRelease, events.size)
    }

    @Test
    fun numericKeyboard_holdBackspaceStopsOnCancel() {
        val events = mutableListOf<PosKeyEvent>()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            NumericKeyboard(
                backspaceRepeatInitialDelayMs = 100L,
                backspaceRepeatIntervalMs = 50L,
                onKeyEvent = { events.add(it) }
            )
        }
        composeRule.onNodeWithContentDescription("Backspace").performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(400)
        assert(events.size >= 3) { "expected repeats, got ${events.size}" }
        composeRule.onNodeWithContentDescription("Backspace").performTouchInput { cancel() }
        val atCancel = events.size
        composeRule.mainClock.advanceTimeBy(1000)
        assertEquals("no repeat after cancel", atCancel, events.size)
    }
}
