// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.espresso.Espresso
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.compose.input.PosKeyboardField
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class PosKeyboardDismissTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun keyboardGone() = rule.onAllNodesWithTag(KEYBOARD_TAG).fetchSemanticsNodes().isEmpty()

    private fun imeVisible() = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    private fun assertImeStaysHidden(durationMs: Long = 1000) {
        val end = System.currentTimeMillis() + durationMs
        while (System.currentTimeMillis() < end) {
            rule.waitForIdle()
            assertFalse("system IME became visible", imeVisible())
            Thread.sleep(100)
        }
    }

    /** After a dismiss, tapping the field again brings back the in-app keyboard, never the system one. */
    private fun assertRetapReopensInAppKeyboard(tag: String = "f") {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        assertImeStaysHidden()
    }

    private fun openKeyboard(tag: String = "f") {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
    }

    @Test
    fun back_hidesKeyboardAndClearsFocus_beforeTheScreensOwnBackHandler() {
        val screenBacks = mutableIntStateOf(0)
        rule.setContent {
            PosKeyboardHost(controller = PosKeyboardController()) {
                BackHandler { screenBacks.intValue++ }
                PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("f"))
            }
        }
        openKeyboard()

        Espresso.pressBack()
        rule.waitUntil(3000) { keyboardGone() }
        rule.onNodeWithTag("f").assertIsNotFocused()
        assertEquals(0, screenBacks.intValue)
        assertImeStaysHidden()
        assertRetapReopensInAppKeyboard()
        Espresso.pressBack()
        rule.waitUntil(3000) { keyboardGone() }

        Espresso.pressBack()
        rule.waitForIdle()
        assertEquals(1, screenBacks.intValue)
    }

    @Test
    fun back_inAKeyboardDialog_hidesKeyboardBeforeClosingTheDialog() {
        val dismissed = mutableIntStateOf(0)
        rule.setContent {
            if (dismissed.intValue == 0) {
                PosKeyboardDialogHost(onDismissRequest = { dismissed.intValue++ }) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.NUMERIC, Modifier.testTag("f"))
                }
            }
        }
        openKeyboard()

        Espresso.pressBack()
        rule.waitUntil(3000) { keyboardGone() }
        assertEquals(0, dismissed.intValue)
        assertImeStaysHidden()

        Espresso.pressBack()
        rule.waitUntil(3000) { dismissed.intValue == 1 }
    }

    @Test
    fun tapOnEmptyContent_hidesKeyboardAndClearsFocus() {
        rule.setContent {
            PosKeyboardHost(controller = PosKeyboardController()) {
                Column(Modifier.fillMaxSize().testTag("content")) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("f"))
                    Box(Modifier.fillMaxWidth().height(200.dp).testTag("empty"))
                }
            }
        }
        openKeyboard()

        rule.onNodeWithTag("empty").performClick()

        rule.waitUntil(3000) { keyboardGone() }
        rule.onNodeWithTag("f").assertIsNotFocused()
        assertImeStaysHidden()
        assertRetapReopensInAppKeyboard()
    }

    @Test
    fun tapOnAButton_runsItAndKeepsTheKeyboard() {
        val clicks = mutableIntStateOf(0)
        rule.setContent {
            PosKeyboardHost(controller = PosKeyboardController()) {
                Column(Modifier.fillMaxSize()) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("f"))
                    Box(Modifier.size(120.dp, 48.dp).clickable { clicks.intValue++ }.testTag("button"))
                }
            }
        }
        openKeyboard()

        rule.onNodeWithTag("button").performClick()
        rule.waitForIdle()

        assertEquals(1, clicks.intValue)
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        assertImeStaysHidden()
    }

    @Test
    fun tapOnAnotherField_switchesKeyboardWithoutDismissing() {
        val controller = PosKeyboardController()
        rule.setContent {
            PosKeyboardHost(controller = controller) {
                Column(Modifier.fillMaxSize()) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.NUMERIC, Modifier.testTag("f"))
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("g"))
                }
            }
        }
        openKeyboard()

        rule.onNodeWithTag("g").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        rule.onNodeWithTag("g").assertIsFocused()
        rule.runOnIdle { assertEquals(KeyboardType.QWERTY, controller.currentType) }
        assertImeStaysHidden()
    }

    @Test
    fun scrollingTheContent_keepsTheKeyboard() {
        rule.setContent {
            PosKeyboardHost(controller = PosKeyboardController()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("scroll")) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("f"))
                    Box(Modifier.fillMaxWidth().height(3000.dp))
                }
            }
        }
        openKeyboard()

        rule.onNodeWithTag("scroll").performTouchInput { swipeUp() }
        rule.waitForIdle()

        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
    }

    @Test
    fun outsideTapDismissCanBeTurnedOff() {
        rule.setContent {
            PosKeyboardHost(controller = PosKeyboardController(), dismissOnOutsideTap = false) {
                Column(Modifier.fillMaxSize()) {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("f"))
                    Box(Modifier.fillMaxWidth().height(200.dp).testTag("empty"))
                }
            }
        }
        openKeyboard()

        rule.onNodeWithTag("empty").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
    }

    @Test
    fun compactNumericWidth_docksNumpadAtTheEnd_andKeepsQwertyFullWidth() {
        rule.setContent {
            PosKeyboardHost(
                controller = PosKeyboardController(),
                modifier = Modifier.size(900.dp, 700.dp).testTag("host"),
                presentationMode = KeyboardPresentationMode.BottomAnchored(
                    animateVisibility = false,
                    compactNumericWidth = 360.dp
                )
            ) {
                Column {
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.DECIMAL, Modifier.testTag("f"))
                    PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("g"))
                }
            }
        }
        openKeyboard("f")
        val host = rule.onNodeWithTag("host").getBoundsInRoot()
        val pad = rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot()
        // 360dp, or the whole host on a screen narrower than that.
        val expectedWidth = minOf(360.dp, host.width)
        assertTrue("numpad width ${pad.width}, expected $expectedWidth", abs((pad.width - expectedWidth).value) < 1f)
        assertTrue("numpad right ${pad.right} host right ${host.right}", abs((pad.right - host.right).value) < 1f)

        rule.onNodeWithTag("g").performClick()
        rule.waitForIdle()
        val qwerty = rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot()
        assertTrue("qwerty width ${qwerty.width}", abs((qwerty.width - host.width).value) < 1f)
    }

    @Test
    fun maxHeightFraction_capsTheKeyboardHeight() {
        rule.setContent {
            PosKeyboardHost(
                controller = PosKeyboardController(),
                // 400dp tall fits the smallest CI phone screen; a 0.5 cap is 200dp.
                modifier = Modifier.fillMaxWidth().height(400.dp).testTag("host"),
                presentationMode = KeyboardPresentationMode.BottomAnchored(
                    animateVisibility = false,
                    maxHeightFraction = 0.5f
                )
            ) {
                PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("f"))
            }
        }
        openKeyboard()

        val host = rule.onNodeWithTag("host").getBoundsInRoot()
        val kb = rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot()
        val cap = host.height * 0.5f
        val density = rule.activity.resources.displayMetrics.density
        assertTrue(
            "keyboard height ${kb.height}, cap $cap (host ${host.height}, density $density)",
            kb.height.value <= cap.value + 1f
        )
    }
}
