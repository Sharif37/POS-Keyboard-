// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.shayahok.poskeyboard.core.config.InputConstraints
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.model.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PosKeyboardViewTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var edit: EditText
    private lateinit var view: PosKeyboardView
    private var editorActions = 0
    private val events = mutableListOf<PosKeyEvent>()

    private fun imeVisible() = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    @Before
    fun setUp() {
        rule.activityRule.scenario.onActivity { act ->
            edit = EditText(act).apply {
                setText("1234")
                setOnEditorActionListener { _, id, _ ->
                    if (id == EditorInfo.IME_ACTION_DONE) editorActions++
                    true
                }
            }
            view = PosKeyboardView(act).apply { onKeyEvent = { events.add(it) } }
            act.setContentView(
                LinearLayout(act).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(edit, LinearLayout.LayoutParams(-1, -2))
                    addView(view, LinearLayout.LayoutParams(-1, -2))
                }
            )
            view.attachTo(edit, KeyboardType.NUMERIC, InputConstraints(maxLength = 6))
            edit.requestFocus()
        }
        rule.waitForIdle()
    }

    @Test
    fun attachTo_editsCursorAndSelection_withoutSystemKeyboard() {
        assertFalse(edit.showSoftInputOnFocus)
        rule.onNodeWithText("DONE").assertIsDisplayed()

        rule.runOnUiThread { edit.setSelection(2) }
        rule.onNodeWithText("9").performClick()
        rule.runOnIdle {
            assertEquals("12934", edit.text.toString())
            assertEquals(3, edit.selectionStart)
            assertEquals(3, edit.selectionEnd)
            edit.setSelection(1, 3)
        }
        rule.onNodeWithText("7").performClick()
        rule.runOnIdle {
            assertEquals("1734", edit.text.toString())
            assertEquals(2, edit.selectionEnd)
        }
        rule.onNodeWithContentDescription("Backspace").performClick()
        rule.runOnIdle { assertEquals("134", edit.text.toString()) }

        // maxLength = 6 constraint enforced
        repeat(5) { rule.onNodeWithText("5").performClick() }
        rule.runOnIdle { assertEquals(6, edit.text.length) }

        rule.onNodeWithText("DONE").performClick()
        rule.runOnIdle {
            assertEquals(1, editorActions)
            assertTrue(events.any { it is PosKeyEvent.Submit })
        }
        val end = System.currentTimeMillis() + 1500
        while (System.currentTimeMillis() < end) {
            rule.waitForIdle()
            assertFalse(imeVisible())
            Thread.sleep(100)
        }
    }

    @Test
    fun detach_restoresEditTextBehavior() {
        rule.runOnUiThread { view.detach() }
        rule.runOnIdle { assertTrue(edit.showSoftInputOnFocus) }
    }
}
