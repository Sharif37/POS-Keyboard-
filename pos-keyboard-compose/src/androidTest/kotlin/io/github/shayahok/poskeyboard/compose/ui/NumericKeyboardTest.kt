// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.shayahok.poskeyboard.core.config.KeyTriggerMode
import io.github.shayahok.poskeyboard.core.config.NumericConfig
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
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
}
