// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.sample

import android.content.pm.ActivityInfo
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.sharif37.poskeyboard.compose.ui.KEYBOARD_TAG
import io.github.sharif37.poskeyboard.compose.ui.PREVIEW_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class SampleScenariosTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun imeVisible() = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    private fun assertNoImeFor(ms: Long = 800) {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            rule.waitForIdle()
            assertFalse("Unexpected system IME", imeVisible())
            Thread.sleep(100)
        }
    }

    private fun open(s: Scenario) {
        rule.onNodeWithTag("open_${s.name}").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("scenario_${s.name}").assertIsDisplayed()
    }

    private fun key(label: String): SemanticsNodeInteraction = rule.onNode(hasContentDescription(label) and hasClickAction())

    private fun type(text: String) = text.forEach { key(it.toString()).performClick() }

    private fun focus(tag: String) {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    private fun text(tag: String): String = rule.onNodeWithTag(tag).fetchSemanticsNode().config
        .let { c ->
            c.getOrNull(SemanticsProperties.EditableText)?.text
                ?: c.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
        }.orEmpty()

    @Test
    fun s1_login_maskedPin() {
        open(Scenario.LOGIN)
        focus("pin_field")
        type("1234")
        val exposed = rule.onNodeWithTag("pin_field").fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()
        assertFalse("PIN leaked: $exposed", exposed.any { it.isDigit() })
        key("DONE").performClick()
        rule.waitForIdle()
        assertTrue(text("login_status").startsWith("Welcome"))
        assertNoImeFor()
    }

    @Test
    fun s2_search_typingAndScannerBurst() {
        open(Scenario.SEARCH)
        focus("search_field")
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        type("cola")
        rule.onNodeWithText("Cola 330ml", substring = true).assertIsDisplayed()

        val digits = listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
        rule.onNodeWithTag("search_field").performKeyInput {
            "4006381333931".forEach { c ->
                keyDown(digits[c - '0'])
                advanceEventTime(1)
                keyUp(digits[c - '0'])
                advanceEventTime(3)
            }
            keyDown(Key.NumPadEnter)
            advanceEventTime(1)
            keyUp(Key.NumPadEnter)
        }
        rule.waitForIdle()
        assertEquals("Last scan: 4006381333931", text("last_scan"))
        rule.onNodeWithText("Highlighter yellow", substring = true).assertIsDisplayed()
        assertNoImeFor()
    }

    @Test
    fun s3_quantity_numeric() {
        open(Scenario.QUANTITY)
        focus("qty_field")
        key("Clear").performClick()
        type("12")
        key("Backspace").performClick()
        type("5")
        key("DONE").performClick()
        rule.waitForIdle()
        assertEquals("Cart: 15 x Cola 330ml", text("cart_text"))
        assertNoImeFor()
    }

    @Test
    fun s4_price_decimalRules() {
        open(Scenario.PRICE)
        focus("price_field")
        key("Decimal point").performClick()
        type("5")
        key("Decimal point").performClick() // rejected: second separator
        type("555") // rejected beyond 2 decimals after "0.55"
        rule.waitForIdle()
        assertEquals("0.55", text("price_field"))
        key("Clear").performClick()
        type("12")
        key("Decimal point").performClick()
        type("50")
        rule.waitForIdle()
        assertEquals("Total with 8% tax: 13.50", text("price_total"))
        assertNoImeFor()
    }

    @Test
    fun s5_customer_switchesBetweenQwertyAndNumeric() {
        open(Scenario.CUSTOMER)
        focus("name_field")
        key("Shift").performClick()
        type("A")
        type("lex")
        focus("phone_field")
        rule.onNode(hasContentDescription("DONE") and hasClickAction()).assertIsDisplayed()
        type("5550123")
        focus("name_field")
        rule.onNode(hasContentDescription("Shift") and hasClickAction()).assertIsDisplayed()
        rule.onNodeWithTag("save_customer").performClick()
        rule.waitForIdle()
        assertEquals("Saved: Alex / 5550123", text("customer_saved"))
        assertNoImeFor()
    }

    @Test
    fun s6_checkout_quickTenderCustomKeys() {
        open(Scenario.CHECKOUT)
        focus("tender_field")
        key("EXACT").performClick()
        rule.waitForIdle()
        assertEquals("47.35", text("tender_field"))
        key("PAY").performClick()
        rule.waitForIdle()
        assertEquals("Change due: 0.00", text("checkout_message"))

        focus("tender_field")
        key("\$20").performClick()
        key("PAY").performClick()
        rule.waitForIdle()
        assertEquals("Short by 27.35", text("checkout_message"))
        assertNoImeFor()
    }

    @Test
    fun s7_playground_modesAndThemes() {
        open(Scenario.PLAYGROUND)
        listOf("Bottom", "Floating", "Inline", "Full").forEach { mode ->
            rule.onNodeWithTag("mode_$mode").performClick()
            rule.waitForIdle()
            focus("pg_price")
            rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
            if (mode == "Full") rule.onNodeWithTag(PREVIEW_TAG).assertIsDisplayed()
            assertNoImeFor(400)
            if (mode == "Full") key("DONE").performClick() // closes the full-screen keyboard
            rule.waitForIdle()
        }
        listOf("Dark", "Contrast", "Light").forEach {
            rule.onNodeWithTag("mode_Bottom").performClick()
            rule.onNodeWithTag("theme_$it").performClick()
            rule.waitForIdle()
        }
        focus("pg_sku") // Material 3 OutlinedTextField + posKeyboardTarget
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        assertNoImeFor()
    }

    @Test
    fun orientationRecreate_keepsScenarioAndText() {
        open(Scenario.QUANTITY)
        focus("qty_field")
        key("Clear").performClick()
        type("42")
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithTag("scenario_${Scenario.QUANTITY.name}").assertIsDisplayed()
        assertEquals("42", text("qty_field"))

        rule.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        rule.waitUntil(8000) {
            rule.activity.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        }
        rule.waitForIdle()
        assertEquals("42", text("qty_field"))
        focus("qty_field")
        rule.onNodeWithTag(KEYBOARD_TAG).assertIsDisplayed()
        assertNoImeFor(500)
        rule.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        rule.waitUntil(8000) { rule.activity.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT }
        rule.waitForIdle()
        assertEquals("42", text("qty_field"))
    }
}
