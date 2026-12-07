// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ime

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextRange
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.shayahok.poskeyboard.compose.controller.PosKeyboardController
import io.github.shayahok.poskeyboard.compose.input.PosKeyboardField
import io.github.shayahok.poskeyboard.compose.input.posKeyboardTarget
import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ImeSuppressionTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun imeVisible(): Boolean {
        val view = rule.activity.window.decorView
        return ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true
    }

    private fun assertImeStaysHidden(durationMs: Long = 2000) {
        val end = System.currentTimeMillis() + durationMs
        while (System.currentTimeMillis() < end) {
            rule.waitForIdle()
            assertFalse("System IME appeared", imeVisible())
            Thread.sleep(100)
        }
    }

    @Test
    fun posKeyboardField_focus_neverShowsSystemIme() {
        val controller = PosKeyboardController()
        rule.setContent {
            PosKeyboardField(
                state = rememberTextFieldState(),
                keyboardType = KeyboardType.NUMERIC,
                controller = controller,
                modifier = Modifier.testTag("f")
            )
        }
        rule.onNodeWithTag("f").performClick()
        rule.waitForIdle()
        assertTrue("in-app keyboard should show", controller.isVisible)
        assertImeStaysHidden()
    }

    @Test
    fun outlinedTextField_withPosKeyboardTarget_neverShowsSystemIme() {
        val controller = PosKeyboardController()
        rule.setContent {
            val state = rememberTextFieldState()
            ControllerSoftKeyboardGuard(controller) {
                OutlinedTextField(
                    state = state,
                    modifier = Modifier
                        .testTag("o")
                        .posKeyboardTarget(state, KeyboardType.QWERTY, controller)
                )
            }
        }
        rule.onNodeWithTag("o").performClick()
        rule.waitForIdle()
        assertTrue(controller.isVisible)
        assertEquals(KeyboardType.QWERTY, controller.currentType)
        assertImeStaysHidden()
    }

    @Test
    fun useSystemKeyboard_optOut_showsImeAndHidesInApp_thenSuppressedFieldHidesIme() {
        val controller = PosKeyboardController()
        rule.setContent {
            ControllerSoftKeyboardGuard(controller) {
                Column {
                    PosKeyboardField(
                        state = rememberTextFieldState(),
                        keyboardType = KeyboardType.QWERTY,
                        controller = controller,
                        useSystemKeyboard = true,
                        modifier = Modifier.testTag("sys")
                    )
                    PosKeyboardField(
                        state = rememberTextFieldState(),
                        keyboardType = KeyboardType.NUMERIC,
                        controller = controller,
                        modifier = Modifier.testTag("pos")
                    )
                }
            }
        }
        rule.onNodeWithTag("sys").performClick()
        rule.waitUntil(timeoutMillis = 15000) { imeVisible() }
        assertFalse("in-app keyboard must be hidden for system-keyboard field", controller.isVisible)

        rule.onNodeWithTag("pos").performClick()
        rule.waitUntil(timeoutMillis = 15000) { !imeVisible() }
        rule.waitForIdle()
        assertTrue(
            "visible=${controller.isVisible} type=${controller.currentType} target=${controller.activeTarget}",
            controller.isVisible
        )
        assertEquals(KeyboardType.NUMERIC, controller.currentType)
    }

    @Test
    fun textFieldState_insertAtCursor_replaceSelection_backspace_clear() {
        val controller = PosKeyboardController()
        lateinit var state: TextFieldState
        rule.setContent {
            state = rememberTextFieldState("1234", TextRange(2))
            PosKeyboardField(state, KeyboardType.NUMERIC, Modifier.testTag("f"), controller)
        }
        rule.onNodeWithTag("f").performClick()
        rule.runOnIdle { state.edit { selection = TextRange(2) } }

        rule.runOnIdle { controller.dispatchAction(KeyAction.InsertText("9")) }
        rule.runOnIdle {
            assertEquals("12934", state.text.toString())
            assertEquals(TextRange(3), state.selection)
            state.edit { selection = TextRange(1, 3) }
            controller.dispatchAction(KeyAction.InsertText("7"))
        }
        rule.runOnIdle {
            assertEquals("1734", state.text.toString())
            assertEquals(TextRange(2), state.selection)
            controller.dispatchAction(KeyAction.Backspace)
        }
        rule.runOnIdle {
            assertEquals("134", state.text.toString())
            assertEquals(TextRange(1), state.selection)
            controller.dispatchAction(KeyAction.Clear)
        }
        rule.runOnIdle { assertEquals("", state.text.toString()) }
    }

    @Test
    fun stringOverload_updatesTextBothWays() {
        val controller = PosKeyboardController()
        val value = mutableStateOf("")
        rule.setContent {
            PosKeyboardField(
                value = value.value,
                onValueChange = { value.value = it },
                keyboardType = KeyboardType.DECIMAL,
                decimalConfig = DecimalConfig(maxDecimalPlaces = 2),
                controller = controller,
                modifier = Modifier.testTag("s")
            )
        }
        rule.onNodeWithTag("s").performClick()
        rule.runOnIdle {
            controller.dispatchAction(KeyAction.InsertText("."))
            controller.dispatchAction(KeyAction.InsertText("5"))
        }
        rule.waitUntil(3000) { value.value == "0.5" }
        rule.runOnIdle { value.value = "42" } // external change flows in
        rule.runOnIdle { controller.dispatchAction(KeyAction.InsertText("1")) }
        rule.waitUntil(3000) { value.value == "421" }
    }
}
