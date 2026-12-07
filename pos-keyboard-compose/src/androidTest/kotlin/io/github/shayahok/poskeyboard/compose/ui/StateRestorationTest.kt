// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.shayahok.poskeyboard.compose.controller.PosKeyboardController
import io.github.shayahok.poskeyboard.compose.controller.rememberPosKeyboardController
import io.github.shayahok.poskeyboard.core.config.QwertyConfig
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyboardType
import io.github.shayahok.poskeyboard.core.state.ShiftState
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Emulates activity recreation (rotation / window resize) via saved instance state. */
class StateRestorationTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun controller_keepsTypeShiftAndPage_afterRecreation() {
        val restorer = StateRestorationTester(rule)
        lateinit var controller: PosKeyboardController
        restorer.setContent { controller = rememberPosKeyboardController() }
        rule.runOnIdle {
            controller.switchType(KeyboardType.QWERTY)
            controller.dispatchAction(KeyAction.ToggleShift)
            controller.dispatchAction(KeyAction.SwitchPage("symbols_primary"))
        }
        restorer.emulateSavedInstanceStateRestore()
        rule.runOnIdle {
            assertEquals(KeyboardType.QWERTY, controller.currentType)
            assertEquals(ShiftState.SHIFT_ONCE, controller.shiftState)
            assertEquals("symbols_primary", controller.activePageId)
        }
    }

    @Test
    fun qwertyKeyboard_keepsPageAndShift_afterRecreation() {
        val restorer = StateRestorationTester(rule)
        restorer.setContent { QwertyKeyboard(config = QwertyConfig(), onKeyEvent = {}) }
        rule.onNodeWithText("?123").performClick()
        rule.onNodeWithText("#+=").performClick()
        restorer.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("\u20ac").assertIsDisplayed()
    }

    @Test
    fun floatingKeyboard_keepsDraggedOffset_afterRecreation() {
        val restorer = StateRestorationTester(rule)
        lateinit var controller: PosKeyboardController
        restorer.setContent {
            controller = rememberPosKeyboardController(initialVisible = true)
            PosKeyboardHost(
                controller = controller,
                modifier = Modifier.size(700.dp, 900.dp),
                presentationMode = KeyboardPresentationMode.Floating(width = 300.dp)
            ) { rememberTextFieldState() }
        }
        rule.runOnIdle { controller.show() }
        rule.onNodeWithTag(DRAG_HANDLE_TAG).performTouchInput { down(center); moveBy(Offset(150f, 220f)); up() }
        rule.waitForIdle()
        val before = rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot()
        restorer.emulateSavedInstanceStateRestore()
        rule.runOnIdle { controller.show() }
        rule.waitForIdle()
        val after = rule.onNodeWithTag(KEYBOARD_TAG).getBoundsInRoot()
        assertEquals(before.left.value, after.left.value, 1f)
        assertEquals(before.top.value, after.top.value, 1f)
    }
}
