// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardConfigTest {

    @Test
    fun `default KeyboardConfig enforces POS haptic and silent audio defaults`() {
        val config = KeyboardConfig()
        assertTrue(config.hapticFeedbackEnabled)
        assertFalse(config.audioFeedbackEnabled)
        assertFalse(config.numeric.showDoubleZeroKey)
        assertFalse(config.decimal.showDoubleZeroKey)
        assertTrue(config.decimal.autoPrefixLeadingZero)
        assertFalse(config.qwerty.showNumberRow)
        assertEquals(QwertyVariant.TEXT, config.qwerty.variant)
        assertFalse(config.qwerty.submitInsertsNewline)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative maxLength is rejected`() {
        InputConstraints(maxLength = -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative maxDecimalPlaces is rejected`() {
        DecimalConfig(maxDecimalPlaces = -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `zero backspaceRepeatIntervalMs is rejected`() {
        KeyboardConfig(backspaceRepeatIntervalMs = 0L)
    }
}
