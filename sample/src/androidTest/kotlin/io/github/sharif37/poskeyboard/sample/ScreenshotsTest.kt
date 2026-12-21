// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.sample

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Generates the README screenshots. Opt in with
 * `-Pandroid.testInstrumentationRunnerArguments.screenshots=true`; files land in the app's `files/screenshots`.
 */
class ScreenshotsTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val dir by lazy {
        File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "screenshots").apply { mkdirs() }
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(400)
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun open(s: Scenario) {
        rule.onNodeWithTag("open_${s.name}").performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun back() {
        rule.onNodeWithTag("back").performClick()
        rule.waitForIdle()
    }

    private fun key(label: String): SemanticsNodeInteraction = rule.onNode(hasContentDescription(label) and hasClickAction())

    private fun type(text: String) = text.forEach { key(it.toString()).performClick() }

    private fun focus(tag: String) {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    @Test
    fun capture() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("screenshots") == "true")

        shot("00-sample-home")

        open(Scenario.LOGIN)
        focus("pin_field")
        type("1234")
        shot("01-numeric-masked-pin")
        back()

        open(Scenario.PRICE)
        focus("price_field")
        type("12")
        key("Decimal point").performClick()
        type("50")
        shot("02-decimal-price")
        back()

        open(Scenario.SEARCH)
        focus("search_field")
        key("Shift").performClick()
        type("Co")
        type("la")
        shot("03-qwerty-search")
        key("Symbols").performClick()
        shot("04-qwerty-symbols")
        back()

        open(Scenario.CHECKOUT)
        focus("tender_field")
        key("\$20").performClick()
        shot("05-custom-quick-tender")
        back()

        open(Scenario.PLAYGROUND)
        rule.onNodeWithTag("mode_Floating").performClick()
        focus("pg_note")
        shot("06-floating-keyboard")
        rule.onNodeWithTag("mode_Full").performClick()
        focus("pg_price")
        type("42")
        key("Decimal point").performClick()
        type("5")
        shot("07-fullscreen-preview")
        key("DONE").performClick()
        rule.onNodeWithTag("mode_Bottom").performClick()
        rule.onNodeWithTag("theme_Dark").performClick()
        focus("pg_price")
        shot("08-dark-theme")
        rule.onNodeWithTag("theme_Contrast").performClick()
        focus("pg_price")
        shot("09-high-contrast-theme")
        rule.onNodeWithTag("theme_Gboard").performClick()
        focus("pg_price")
        shot("10-gboard-like-theme")
        rule.onNodeWithTag("theme_GboardDark").performClick()
        focus("pg_price")
        shot("11-gboard-like-dark-theme")
    }
}
