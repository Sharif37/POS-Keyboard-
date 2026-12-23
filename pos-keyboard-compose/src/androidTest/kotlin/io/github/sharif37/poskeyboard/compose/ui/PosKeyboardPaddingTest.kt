// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.compose.input.PosKeyboardField
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class PosKeyboardPaddingTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun bounds(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot()

    private fun keyboardShown() = rule.onAllNodesWithTag(KEYBOARD_TAG).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun overlayKeepsTheContentFullSizeAndPadsOnlyWhatTheKeyboardCovers() {
        val controller = PosKeyboardController()
        rule.setContent {
            PosKeyboardHost(
                controller = controller,
                presentationMode = KeyboardPresentationMode.BottomAnchored(overlayContent = true, animateVisibility = false)
            ) {
                Box(Modifier.fillMaxSize().testTag("screen")) {
                    Box(Modifier.fillMaxSize().posKeyboardPadding()) {
                        Box(Modifier.fillMaxSize().testTag("inner")) {
                            PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("f"))
                        }
                    }
                }
            }
        }
        val screenBefore = bounds("screen")
        rule.onNodeWithTag("f").performClick()
        rule.waitUntil(3000) { keyboardShown() }
        rule.waitUntil(3000) { abs(bounds("inner").bottom.value - bounds(KEYBOARD_TAG).top.value) < 1f }
        assertEquals(screenBefore, bounds("screen"))
        rule.runOnIdle { controller.hide() }
        rule.waitUntil(3000) { !keyboardShown() }
        rule.waitUntil(3000) { abs(bounds("inner").bottom.value - screenBefore.bottom.value) < 1f }
    }

    @Test
    fun contentBesideACompactKeypadIsNotPadded() {
        rule.setContent {
            PosKeyboardHost(
                presentationMode = KeyboardPresentationMode.BottomAnchored(
                    overlayContent = true,
                    animateVisibility = false,
                    compactNumericWidth = 200.dp
                )
            ) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(120.dp).fillMaxHeight().posKeyboardPadding()) {
                        Box(Modifier.fillMaxSize().testTag("left"), contentAlignment = Alignment.TopStart) {
                            PosKeyboardField(rememberTextFieldState(), KeyboardType.NUMERIC, Modifier.testTag("f"))
                        }
                    }
                }
            }
        }
        val before = bounds("left")
        rule.onNodeWithTag("f").performClick()
        rule.waitUntil(3000) { keyboardShown() }
        rule.waitForIdle()
        assertEquals(before, bounds("left"))
    }
}
