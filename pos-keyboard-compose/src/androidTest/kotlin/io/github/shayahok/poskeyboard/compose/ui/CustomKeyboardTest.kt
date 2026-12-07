// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.filters.SdkSuppress
import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.layout.keyboardLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CustomKeyboardTest {
    @get:Rule
    val rule = createComposeRule()

    private val events = mutableListOf<PosKeyEvent>()

    private val tender = keyboardLayout("cash_tender") {
        page("main") {
            row {
                key("1")
                key("2")
                customKey("exact", "EXACT", "EXACT_TENDER", weight = 2f)
            }
            row {
                key("4")
                key("5", isEnabled = false)
                customKey("cash_10", "$10", "QUICK_CASH", "10")
            }
            row {
                key("7")
                key("8", isVisible = false)
                submitKey("PAY")
            }
        }
    }

    @Test
    fun customKeys_emitCustomActionWithPayload_andSubmit() {
        rule.setContent { CustomKeyboard(tender, onKeyEvent = { events.add(it) }) }
        rule.onNodeWithText("$10").performClick()
        rule.onNodeWithText("EXACT").performClick()
        rule.onNodeWithText("1").performClick()
        rule.onNodeWithText("PAY").performClick()
        assertEquals(
            listOf(
                PosKeyEvent.CustomAction("cash_10", "QUICK_CASH", "10"),
                PosKeyEvent.CustomAction("exact", "EXACT_TENDER", null),
                PosKeyEvent.CharacterInput("1", "1"),
                PosKeyEvent.Submit("key_submit")
            ),
            events
        )
    }

    @Test
    fun weight_isDisabled_isVisible_areRespected() {
        rule.setContent { CustomKeyboard(tender, onKeyEvent = { events.add(it) }) }
        val one = rule.onNodeWithText("1").getUnclippedBoundsInRoot()
        val exact = rule.onNodeWithText("EXACT").getUnclippedBoundsInRoot()
        val ratio = (exact.right - exact.left) / (one.right - one.left)
        assertTrue("weight 2 key should be ~2x wider, was $ratio", ratio in 1.8f..2.3f)

        rule.onNodeWithText("5").performClick() // disabled: no event
        rule.onNodeWithText("8").assertDoesNotExistCompat()
        assertEquals(emptyList<PosKeyEvent>(), events)
    }

    @Test
    fun keyContentSlot_replacesKeyContent_andCanDelegateToDefault() {
        rule.setContent {
            CustomKeyboard(
                tender,
                keyContent = { key, _, default ->
                    if (key.id == "cash_10") BasicText("TEN DOLLARS") else default()
                },
                onKeyEvent = { events.add(it) }
            )
        }
        rule.onNodeWithText("TEN DOLLARS").assertIsDisplayed().performClick()
        rule.onNodeWithText("1").assertIsDisplayed()
        assertEquals(PosKeyEvent.CustomAction("cash_10", "QUICK_CASH", "10"), events.single())
    }

    @Test
    @SdkSuppress(minSdkVersion = 26) // captureToImage needs API 26+
    fun theme_colorsDimensionsAreCustomizableWithoutLibraryChanges() {
        val base = PosKeyboardDefaults.theme()
        val red = Color(0xFFFF0000)
        val theme = base.copy(
            colors = base.colors.copy(characterKeyBackground = red),
            dimensions = base.dimensions.copy(numericKeyHeight = 90.dp),
            shapes = base.shapes.copy(keyShape = RoundedCornerShape(2.dp))
        )
        rule.setContent { CustomKeyboard(tender, theme = theme, onKeyEvent = {}) }
        rule.onNodeWithText("1").assertHeightIsAtLeast(90.dp)
        val img = rule.onNodeWithText("1").captureToImage()
        val px = img.toPixelMapCompat(3, img.height / 2)
        assertEquals(red.toArgb(), px)
    }

    @Test
    fun pageKey_switchesPages() {
        val layout = keyboardLayout("pages") {
            page("a") {
                row {
                    key("x")
                    pageKey("go", "NEXT", "b")
                }
            }
            page("b") {
                row {
                    key("y")
                    pageKey("back", "PREV", "a")
                }
            }
        }
        rule.setContent { CustomKeyboard(layout, onKeyEvent = { events.add(it) }) }
        rule.onNodeWithText("x").assertIsDisplayed()
        rule.onNodeWithText("NEXT").performClick()
        rule.onNodeWithText("y").assertIsDisplayed()
        rule.onNodeWithText("PREV").performClick()
        rule.onNodeWithText("x").assertIsDisplayed()
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertDoesNotExistCompat() = assertDoesNotExist()

private fun androidx.compose.ui.graphics.ImageBitmap.toPixelMapCompat(x: Int, y: Int): Int {
    val px = IntArray(width * height)
    readPixels(px, 0, 0, width, height)
    return px[y * width + x]
}
