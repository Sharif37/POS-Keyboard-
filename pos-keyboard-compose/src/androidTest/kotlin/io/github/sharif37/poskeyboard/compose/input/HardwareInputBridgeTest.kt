// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.input

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.text.TextRange
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class HardwareInputBridgeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val digitKeys = listOf(
        Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine
    )
    private val scans = mutableListOf<String>()
    private var submits = 0
    private val controller = PosKeyboardController()
    private lateinit var state: TextFieldState

    @Before
    fun setUp() {
        rule.setContent {
            state = rememberTextFieldState()
            PosKeyboardField(
                state = state,
                keyboardType = KeyboardType.NUMERIC,
                controller = controller,
                modifier = Modifier.testTag("f"),
                onSubmit = { submits++ },
                onHardwareScan = { scans.add(it) }
            )
        }
        rule.onNodeWithTag("f").performClick()
        rule.waitForIdle()
    }

    private fun scan(code: String, gapMs: Long = 5) {
        rule.onNodeWithTag("f").performKeyInput {
            code.forEach { c ->
                val k = digitKeys[c - '0']
                keyDown(k)
                advanceEventTime(1)
                keyUp(k)
                advanceEventTime(gapMs)
            }
            keyDown(Key.Enter)
            advanceEventTime(1)
            keyUp(Key.Enter)
        }
        rule.waitForIdle()
    }

    @Test
    fun rapidBurst13Chars_triggersOnHardwareScanOnce_noNewlineLeak() {
        val code = "4006381333931"
        scan(code)
        assertEquals(listOf(code), scans)
        assertEquals(0, submits)
        assertEquals(code, state.text.toString())
    }

    @Test
    fun rapidBurst24Chars_triggersOnHardwareScanOnce() {
        val code = "123456789012345678901234"
        scan(code)
        assertEquals(listOf(code), scans)
        assertEquals(code, state.text.toString())
    }

    @Test
    fun numpadEnterTerminatesScan() {
        rule.onNodeWithTag("f").performKeyInput {
            "55555".forEach { c ->
                keyDown(digitKeys[c - '0'])
                advanceEventTime(1)
                keyUp(digitKeys[c - '0'])
                advanceEventTime(5)
            }
            keyDown(Key.NumPadEnter)
            advanceEventTime(1)
            keyUp(Key.NumPadEnter)
        }
        rule.waitForIdle()
        assertEquals(listOf("55555"), scans)
    }

    @Test
    fun slowHumanTyping_thenEnter_submitsInsteadOfScan() {
        scan("12345", gapMs = 400)
        assertEquals(emptyList<String>(), scans)
        assertEquals(1, submits)
        assertEquals("12345", state.text.toString())
    }

    @Test
    fun physicalBackspaceAndArrowNavigation_workAlongsideInAppKeys() {
        rule.onNodeWithTag("f").performKeyInput {
            listOf(Key.One, Key.Two, Key.Three).forEach {
                keyDown(it)
                keyUp(it)
                advanceEventTime(300)
            }
            keyDown(Key.DirectionLeft)
            keyUp(Key.DirectionLeft)
            advanceEventTime(300)
            keyDown(Key.Backspace)
            keyUp(Key.Backspace)
        }
        rule.waitForIdle()
        assertEquals("13", state.text.toString())
        assertEquals(TextRange(1), state.selection)

        rule.runOnIdle { controller.dispatchAction(KeyAction.InsertText("9")) }
        rule.runOnIdle {
            assertEquals("193", state.text.toString())
            assertEquals(TextRange(2), state.selection)
        }
        rule.onNodeWithTag("f").performKeyInput {
            keyDown(Key.DirectionRight)
            keyUp(Key.DirectionRight)
        }
        rule.runOnIdle { assertEquals(TextRange(3), state.selection) }
        assertEquals(emptyList<String>(), scans)
    }
}
