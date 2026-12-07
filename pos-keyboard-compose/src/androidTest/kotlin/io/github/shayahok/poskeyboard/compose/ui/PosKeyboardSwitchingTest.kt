// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.shayahok.poskeyboard.compose.controller.PosKeyboardController
import io.github.shayahok.poskeyboard.compose.input.PosKeyboardField
import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyDefinition
import io.github.shayahok.poskeyboard.core.model.KeyRole
import io.github.shayahok.poskeyboard.core.model.KeyboardLayout
import io.github.shayahok.poskeyboard.core.model.KeyboardPage
import io.github.shayahok.poskeyboard.core.model.KeyboardRow
import io.github.shayahok.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PosKeyboardSwitchingTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val controller = PosKeyboardController()
    private lateinit var pin: TextFieldState
    private val tender = KeyboardLayout(
        "tender",
        listOf(
            KeyboardPage(
                "main",
                listOf(KeyboardRow(listOf(KeyDefinition("exact", "EXACT", KeyAction.Custom("EXACT"), KeyRole.CUSTOM))))
            )
        )
    )

    private fun imeVisible() = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    private fun setForm() {
        rule.setContent {
            pin = rememberTextFieldState()
            Column {
                PosKeyboardField(pin, KeyboardType.NUMERIC, Modifier.testTag("pin"), controller, isMasked = true)
                PosKeyboardField(
                    rememberTextFieldState(),
                    KeyboardType.DECIMAL,
                    Modifier.testTag("price"),
                    controller,
                    decimalConfig = DecimalConfig(decimalSeparator = ',')
                )
                PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.testTag("name"), controller)
                PosKeyboardField(
                    rememberTextFieldState(),
                    KeyboardType.CUSTOM,
                    Modifier.testTag("tender"),
                    controller,
                    customLayout = tender
                )
                if (controller.isVisible) {
                    PosKeyboard(type = KeyboardType.NUMERIC, controller = controller)
                }
            }
        }
    }

    @Test
    fun focusAcrossFields_switchesVisibleLayout_withoutSystemIme() {
        setForm()
        rule.onNodeWithTag("pin").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("DONE").assertIsDisplayed()
        rule.onNodeWithText(",").assertDoesNotExist()
        rule.onNodeWithText("q").assertDoesNotExist()
        assertFalse(imeVisible())

        rule.onNodeWithTag("price").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(",").assertIsDisplayed()

        rule.onNodeWithTag("name").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("q").assertIsDisplayed()
        rule.onNodeWithText("?123").assertIsDisplayed()

        rule.onNodeWithTag("tender").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("EXACT").assertIsDisplayed()
        rule.onNodeWithText("q").assertDoesNotExist()

        rule.onNodeWithTag("pin").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("DONE").assertIsDisplayed()
        assertEquals(KeyboardType.NUMERIC, controller.currentType)
        assertFalse(imeVisible())
    }

    @Test
    fun shiftIsResetWhenFocusMovesToAnotherField() {
        setForm()
        rule.onNodeWithTag("name").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Shift").performClick()
        rule.runOnIdle { assertTrue(controller.shiftState != io.github.shayahok.poskeyboard.core.state.ShiftState.OFF) }
        rule.onNodeWithTag("pin").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("name").performClick()
        rule.waitForIdle()
        rule.runOnIdle {
            assertEquals(io.github.shayahok.poskeyboard.core.state.ShiftState.OFF, controller.shiftState)
        }
    }

    @Test
    fun everyKeyExposesButtonRole_andMinimumTouchTarget() {
        setForm()
        rule.onNodeWithTag("name").performClick()
        rule.waitForIdle()
        val nodes = rule.onAllNodes(
            hasClickAction().and(
                SemanticsMatcher("is key") {
                    it.config.getOrNull(SemanticsProperties.Role) != null ||
                        it.config.getOrNull(SemanticsProperties.ContentDescription) != null
                }
            )
        ).fetchSemanticsNodes()
        val keyNodes = nodes.filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
        assertTrue("expected many keys, got ${keyNodes.size}", keyNodes.size >= 28)
        // Keys are at least 48dp tall; on narrow phones 10-key letter rows are necessarily narrower than 48dp wide.
        val density = rule.activity.resources.displayMetrics.density
        keyNodes.forEach {
            assertTrue("key too short: ${it.size}", it.size.height >= 48f * density - 1)
            assertTrue("key too narrow: ${it.size}", it.size.width >= 20f * density)
        }
    }

    @Test
    fun shiftExposesDynamicStateDescription() {
        setForm()
        rule.onNodeWithTag("name").performClick()
        rule.waitForIdle()
        fun assertState(expected: String) = rule.onNodeWithContentDescription("Shift").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, expected)
        )
        assertState("Off")
        rule.onNodeWithContentDescription("Shift").performClick()
        assertState("Shift enabled")
    }

    @Test
    fun maskedPinField_doesNotLeakDigits() {
        setForm()
        rule.onNodeWithTag("pin").performClick()
        rule.waitForIdle()
        listOf("1", "2", "3", "4").forEach { rule.onNodeWithText(it).performClick() }
        rule.runOnIdle { assertEquals("1234", pin.text.toString()) }

        // Key activation hints do not name the digit while a masked field is active.
        val keyLabels = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsActions.OnClick)?.label }
        assertTrue(keyLabels.any { it == "Enter character" })
        assertTrue("digit leaked in click labels: $keyLabels", keyLabels.none { it in listOf("1", "2", "3", "4") })

        // The field's accessibility text is masked and flagged as a password.
        val field = rule.onNodeWithTag("pin").fetchSemanticsNode().config
        assertTrue(field.getOrNull(SemanticsProperties.Password) != null)
        val exposed = field.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()
        assertFalse("raw digits exposed: $exposed", exposed.contains("1234") || exposed.any { it.isDigit() })
    }

    @Test
    fun unmaskedFields_keepDigitClickLabels() {
        setForm()
        rule.onNodeWithTag("price").performClick()
        rule.waitForIdle()
        val labels = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsActions.OnClick)?.label }
        assertTrue(labels.contains("5"))
    }
}
