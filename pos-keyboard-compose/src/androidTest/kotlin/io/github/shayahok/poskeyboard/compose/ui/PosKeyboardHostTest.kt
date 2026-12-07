// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.shayahok.poskeyboard.compose.controller.PosKeyboardController
import io.github.shayahok.poskeyboard.compose.input.PosKeyboardField
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PosKeyboardHostTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun imeVisible() = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    @Test
    fun bottomAnchored_pushesContentAboveKeyboard_andHidesAgain() {
        val controller = PosKeyboardController()
        rule.setContent {
            PosKeyboardHost(controller = controller, modifier = Modifier.testTag("host")) {
                Column { PosKeyboardField(rememberTextFieldState(), KeyboardType.NUMERIC, Modifier.testTag("f")) }
            }
        }
        rule.onNodeWithTag("f").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        rule.waitUntil(3000) { rule.onNodeWithTag("f").getBoundsInRoot().bottom <= rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot().top }
        assertFalse(imeVisible())
        rule.runOnIdle { controller.hide() }
        rule.waitUntil(3000) { rule.onAllNodesWithTag(KEYBOARD_TAG).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun inline_rendersDirectlyBelowContent() {
        val controller = PosKeyboardController()
        rule.setContent {
            PosKeyboardHost(controller = controller, presentationMode = KeyboardPresentationMode.Inline) {
                PosKeyboardField(rememberTextFieldState(), KeyboardType.NUMERIC, Modifier.testTag("f"))
            }
        }
        rule.onNodeWithTag("f").performClick()
        rule.waitForIdle()
        val field = rule.onNodeWithTag("f").getBoundsInRoot()
        val kb = rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot()
        assertTrue(kb.top >= field.bottom)
    }

    @Test
    fun floating_dragStaysClamped_andSurvivesParentResize() {
        val controller = PosKeyboardController()
        val size = mutableStateOf(600 to 800)
        rule.setContent {
            Box(Modifier.size(size.value.first.dp, size.value.second.dp).testTag("parent")) {
                PosKeyboardHost(
                    controller = controller,
                    modifier = Modifier.size(size.value.first.dp, size.value.second.dp),
                    presentationMode = KeyboardPresentationMode.Floating(width = 360.dp)
                ) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.NUMERIC, Modifier.testTag("f"))
                }
            }
        }
        rule.onNodeWithTag("f").performClick()
        rule.waitForIdle()

        fun assertInside() {
            val p = rule.onNodeWithTag("parent").getBoundsInRoot()
            val k = rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot()
            assertTrue("left ${k.left} < ${p.left}", k.left >= p.left - 0.5.dp)
            assertTrue("top ${k.top} < ${p.top}", k.top >= p.top - 0.5.dp)
            assertTrue("right ${k.right} > ${p.right}", k.right <= p.right + 0.5.dp)
            assertTrue("bottom ${k.bottom} > ${p.bottom}", k.bottom <= p.bottom + 0.5.dp)
        }
        assertInside()
        rule.onNodeWithTag(DRAG_HANDLE_TAG).performTouchInput {
            down(center)
            moveBy(Offset(6000f, 6000f))
            up()
        }
        rule.waitForIdle()
        assertInside()
        rule.onNodeWithTag(DRAG_HANDLE_TAG).performTouchInput {
            down(center)
            moveBy(Offset(-12000f, -12000f))
            up()
        }
        rule.waitForIdle()
        assertInside()
        rule.onNodeWithTag(DRAG_HANDLE_TAG).performTouchInput {
            down(center)
            moveBy(Offset(6000f, 6000f))
            up()
        }
        rule.waitForIdle()
        size.value = 420 to 520 // window shrinks (e.g. split-screen / rotation)
        rule.waitForIdle()
        rule.waitForIdle()
        assertInside()
    }

    @Test
    fun fullScreen_showsPreviewHeader_andMasksSecrets() {
        val controller = PosKeyboardController()
        lateinit var plain: TextFieldState
        rule.setContent {
            plain = rememberTextFieldState()
            PosKeyboardHost(controller = controller, presentationMode = KeyboardPresentationMode.FullScreen()) {
                Column {
                    PosKeyboardField(plain, KeyboardType.NUMERIC, Modifier.testTag("plain"))
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.NUMERIC, Modifier.testTag("pin"), isMasked = true)
                }
            }
        }
        rule.onNodeWithTag("plain").performClick()
        rule.waitForIdle()
        rule.runOnIdle {
            controller.dispatchAction(KeyAction.InsertText("1"))
            controller.dispatchAction(KeyAction.InsertText("2"))
        }
        rule.waitForIdle()
        rule.onNodeWithTag(PREVIEW_TAG).assertTextEquals("12")
        // full-screen keyboard covers the fields: dismiss then focus the PIN via the controller-independent path
        rule.runOnIdle { controller.hide() }
        rule.waitForIdle()
        rule.onNodeWithTag("pin").performClick()
        rule.waitForIdle()
        rule.runOnIdle {
            controller.dispatchAction(KeyAction.InsertText("7"))
            controller.dispatchAction(KeyAction.InsertText("8"))
        }
        rule.waitForIdle()
        rule.onNodeWithTag(PREVIEW_TAG).assertTextEquals("••")
    }

    @Test
    fun dialogHost_suppressesSystemIme_whilePlainDialogFieldOpensIt() {
        val controller = PosKeyboardController()
        val showPos = mutableStateOf(true)
        rule.setContent {
            if (showPos.value) {
                PosKeyboardDialogHost(onDismissRequest = {}, controller = controller) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("dlg"))
                }
            } else {
                Dialog(onDismissRequest = {}) {
                    BasicTextField(rememberTextFieldState(), Modifier.testTag("plainDlg"))
                }
            }
        }
        rule.onNodeWithTag("dlg").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        val end = System.currentTimeMillis() + 2000
        while (System.currentTimeMillis() <
            end
        ) {
            rule.waitForIdle()
            assertFalse("IME appeared in dialog", imeVisible())
            Thread.sleep(100)
        }

        // Control: an unprotected field inside a Dialog does open the system IME on this device.
        showPos.value = false
        rule.waitForIdle()
        rule.onNodeWithTag("plainDlg").performClick()
        rule.waitUntil(15000) { imeVisible() }
    }
}
