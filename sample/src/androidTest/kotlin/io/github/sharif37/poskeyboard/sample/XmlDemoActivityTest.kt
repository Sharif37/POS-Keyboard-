// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.sample

import android.widget.EditText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class XmlDemoActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<XmlDemoActivity>()

    private fun imeVisible() = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    private fun key(label: String) = rule.onNode(hasContentDescription(label) and hasClickAction())

    @Test
    fun xmlEditTexts_areDrivenByPosKeyboardView_withoutSystemIme() {
        val quantity = rule.activity.findViewById<EditText>(R.id.xml_quantity)
        val price = rule.activity.findViewById<EditText>(R.id.xml_price)
        rule.runOnUiThread { quantity.requestFocus() }
        rule.waitForIdle()
        key("DONE").assertIsDisplayed()
        key("4").performClick()
        key("2").performClick()
        rule.runOnIdle { assertEquals("42", quantity.text.toString()) }

        rule.runOnUiThread { price.requestFocus() }
        rule.waitForIdle()
        key("Decimal point").assertIsDisplayed()
        key("9").performClick()
        key("Decimal point").performClick()
        key("5").performClick()
        key("Decimal point").performClick()
        rule.runOnIdle { assertEquals("9.5", price.text.toString()) }

        val end = System.currentTimeMillis() + 1000
        while (System.currentTimeMillis() < end) {
            rule.waitForIdle()
            assertFalse(imeVisible())
            Thread.sleep(100)
        }
    }
}
