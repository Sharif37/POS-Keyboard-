// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.input

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.compose.ui.KEYBOARD_TAG
import io.github.sharif37.poskeyboard.compose.ui.PosKeyboardHost
import io.github.sharif37.poskeyboard.core.config.QwertyConfig
import io.github.sharif37.poskeyboard.core.config.QwertyVariant
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class TextFieldValueTargetUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun imeVisible() = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    @Test
    fun basicTextFieldWithValue_editsAtTheCaret_andNeverShowsTheSystemIme() {
        val controller = PosKeyboardController()
        var value by mutableStateOf(TextFieldValue("helo", TextRange(3)))
        val focus = FocusRequester()
        rule.setContent {
            PosKeyboardHost(controller = controller) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier
                        .focusRequester(focus)
                        .posKeyboardTarget(value, { value = it }, KeyboardType.QWERTY)
                        .testTag("f")
                )
            }
        }
        rule.runOnIdle { focus.requestFocus() }
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()

        rule.runOnIdle { controller.dispatchAction(KeyAction.InsertText("l")) }
        rule.waitForIdle()

        assertEquals("hello", value.text)
        assertEquals(TextRange(4), value.selection)
        assertFalse(imeVisible())
    }

    @Test
    fun fieldThatSanitizesInput_staysTheOwnerOfTheText() {
        val controller = PosKeyboardController()
        var value by mutableStateOf(TextFieldValue(""))
        val accept: (TextFieldValue) -> Unit = { next -> value = next.copy(text = next.text.filter(Char::isDigit)) }
        rule.setContent {
            PosKeyboardHost(controller = controller) {
                BasicTextField(
                    value = value,
                    onValueChange = accept,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.posKeyboardTarget(value, accept, KeyboardType.NUMERIC, isMasked = true).testTag("f")
                )
            }
        }
        rule.onNodeWithTag("f").performClick()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()

        rule.runOnIdle { controller.dispatchAction(KeyAction.InsertText("x")) }
        rule.waitForIdle()
        rule.runOnIdle { controller.dispatchAction(KeyAction.InsertText("4")) }
        rule.waitForIdle()

        assertEquals("4", value.text)
    }

    @Test
    fun emailField_showsTheAtAndDotComKeys() {
        var value by mutableStateOf(TextFieldValue(""))
        rule.setContent {
            PosKeyboardHost(controller = PosKeyboardController()) {
                val email = remember { QwertyConfig(variant = QwertyVariant.EMAIL) }
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.posKeyboardTarget(value, { value = it }, KeyboardType.QWERTY, qwertyConfig = email).testTag("f")
                )
            }
        }
        rule.onNodeWithTag("f").performClick()
        rule.waitForIdle()

        rule.onNodeWithContentDescription("dot com", useUnmergedTree = true).performClick()
        rule.waitForIdle()

        assertEquals(".com", value.text)
    }
}
