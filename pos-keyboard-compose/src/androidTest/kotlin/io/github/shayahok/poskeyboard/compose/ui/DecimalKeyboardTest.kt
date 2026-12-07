// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DecimalKeyboardTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun rendersDigitsSeparatorBackspaceClearDone_andEmitsEvents() {
        val events = mutableListOf<PosKeyEvent>()
        rule.setContent { DecimalKeyboard(onKeyEvent = { events.add(it) }) }
        (0..9).forEach { rule.onNodeWithText("$it").assertIsDisplayed() }
        rule.onNodeWithText(".").assertIsDisplayed()
        rule.onNodeWithText("DONE").assertIsDisplayed()
        rule.onNodeWithContentDescription("Backspace").assertIsDisplayed()
        rule.onNodeWithContentDescription("Clear").assertIsDisplayed()

        rule.onNodeWithText("1").performClick()
        rule.onNodeWithText(".").performClick()
        rule.onNodeWithContentDescription("Backspace").performClick()
        rule.onNodeWithContentDescription("Clear").performClick()
        rule.onNodeWithText("DONE").performClick()
        assertEquals(
            listOf(
                PosKeyEvent.CharacterInput("key_1", "1"),
                PosKeyEvent.CharacterInput("key_decimal", "."),
                PosKeyEvent.Backspace("key_backspace"),
                PosKeyEvent.Clear("key_clear"),
                PosKeyEvent.Submit("key_submit")
            ),
            events
        )
    }

    @Test
    fun commaSeparatorIsConfigurable() {
        val events = mutableListOf<PosKeyEvent>()
        rule.setContent {
            DecimalKeyboard(config = DecimalConfig(decimalSeparator = ','), onKeyEvent = { events.add(it) })
        }
        rule.onNodeWithText(",").performClick()
        assertEquals(listOf<PosKeyEvent>(PosKeyEvent.CharacterInput("key_decimal", ",")), events)
    }
}
