// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.input.TextFieldValue
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.compose.input.posKeyboardTarget
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** A focused field that leaves the screen (its sheet or dialog closed) must take the keyboard with it. */
class PosKeyboardFieldRemovedTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val controller = PosKeyboardController()
    private val first = mutableStateOf(true)
    private val second = mutableStateOf(true)

    private fun keyboardGone() = rule.onAllNodesWithTag(KEYBOARD_TAG).fetchSemanticsNodes().isEmpty()

    @Composable
    private fun Field(tag: String) {
        var value by remember { mutableStateOf(TextFieldValue("")) }
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
                .posKeyboardTarget(value, { value = it }, KeyboardType.QWERTY)
        )
    }

    private fun setContent() {
        rule.setContent {
            PosKeyboardHost(Modifier.fillMaxSize(), controller = controller) {
                Column(Modifier.fillMaxSize()) {
                    Text("screen")
                    if (first.value) Field("first")
                    if (second.value) Field("second")
                }
            }
        }
    }

    @Test
    fun removingTheFocusedFieldHidesTheKeyboard() {
        // One field only: before API 28 Android moves focus to the next focusable view, which would reopen the keyboard.
        second.value = false
        setContent()
        rule.onNodeWithTag("first").performClick()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()

        rule.runOnIdle { first.value = false }

        rule.waitUntil(3_000) { keyboardGone() }
        rule.runOnIdle { assertNull(controller.activeTarget) }
    }

    @Test
    fun removingAnotherFieldKeepsTheKeyboardOpen() {
        setContent()
        rule.onNodeWithTag("first").performClick()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()

        rule.runOnIdle { second.value = false }

        rule.waitForIdle()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        rule.runOnIdle { assertTrue(controller.isVisible) }
    }
}
