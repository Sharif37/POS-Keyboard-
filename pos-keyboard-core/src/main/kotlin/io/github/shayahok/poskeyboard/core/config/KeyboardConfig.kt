// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.config

import io.github.shayahok.poskeyboard.core.model.KeyboardLayout

/**
 * Controls whether key events fire immediately on finger down or on release inside key bounds.
 */
public enum class KeyTriggerMode {
    /** Triggers immediately on pointer press (recommended for high-speed POS entry). */
    ON_PRESS,

    /** Triggers on pointer release inside the key bounds. */
    ON_RELEASE
}

/**
 * Ordering of digit rows `1`–`9` on numeric and decimal keypads.
 */
public enum class NumericKeyOrder {
    /** `1 2 3` on top row (standard POS / telephone keypad). */
    TELEPHONE,

    /** `7 8 9` on top row (standard calculator / numpad). */
    CALCULATOR
}

/**
 * Predicate used to validate candidate text values before committing edits.
 */
public fun interface InputValidator {
    /** Returns `true` if [candidateText] satisfies validation constraints. */
    public fun isValid(candidateText: String): Boolean
}

/**
 * Constraints applied by [io.github.shayahok.poskeyboard.core.input.InputProcessor]
 * before mutating text state.
 */
public data class InputConstraints(
    public val maxLength: Int? = null,
    public val validator: InputValidator? = null
) {
    init {
        if (maxLength != null) {
            require(maxLength >= 0) { "maxLength must be >= 0, was $maxLength." }
        }
    }
}

/**
 * Configuration for [io.github.shayahok.poskeyboard.core.model.KeyboardType.NUMERIC].
 */
public data class NumericConfig(
    public val keyOrder: NumericKeyOrder = NumericKeyOrder.TELEPHONE,
    public val showClearKey: Boolean = true,
    public val showDoubleZeroKey: Boolean = false,
    public val showHideKey: Boolean = false,
    public val submitLabel: String = "DONE",
    public val clearLabel: String = "CLR",
    public val hiddenKeyIds: Set<String> = emptySet()
)

/**
 * Configuration for [io.github.shayahok.poskeyboard.core.model.KeyboardType.DECIMAL].
 */
public data class DecimalConfig(
    public val decimalSeparator: Char = '.',
    public val maxDecimalPlaces: Int = 2,
    public val maxIntegerDigits: Int? = null,
    public val allowNegative: Boolean = false,
    public val autoPrefixLeadingZero: Boolean = true,
    public val keyOrder: NumericKeyOrder = NumericKeyOrder.TELEPHONE,
    public val showClearKey: Boolean = true,
    public val showDoubleZeroKey: Boolean = false,
    public val showHideKey: Boolean = false,
    public val submitLabel: String = "DONE",
    public val clearLabel: String = "CLR",
    public val hiddenKeyIds: Set<String> = emptySet()
) {
    init {
        require(maxDecimalPlaces >= 0) {
            "maxDecimalPlaces must be >= 0, was $maxDecimalPlaces."
        }
        if (maxIntegerDigits != null) {
            require(maxIntegerDigits > 0) {
                "maxIntegerDigits must be > 0, was $maxIntegerDigits."
            }
        }
    }
}

/**
 * Provides a [KeyboardLayout] for a QWERTY keyboard given a [QwertyConfig].
 */
public fun interface QwertyLayoutProvider {
    public fun createLayout(config: QwertyConfig): KeyboardLayout
}

/**
 * Configuration for [io.github.shayahok.poskeyboard.core.model.KeyboardType.QWERTY].
 */
public data class QwertyConfig(
    public val showNumberRow: Boolean = false,
    public val showHideKey: Boolean = true,
    public val submitLabel: String = "ENTER",
    public val resetShiftOnFieldChange: Boolean = true,
    public val hiddenKeyIds: Set<String> = emptySet(),
    public val layoutProvider: QwertyLayoutProvider? = null
)

/**
 * Top-level behavior and layout configuration for POSKeyBoard.
 */
public data class KeyboardConfig(
    public val triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    public val hapticFeedbackEnabled: Boolean = true,
    public val audioFeedbackEnabled: Boolean = false,
    public val backspaceRepeatInitialDelayMs: Long = 400L,
    public val backspaceRepeatIntervalMs: Long = 55L,
    public val numeric: NumericConfig = NumericConfig(),
    public val decimal: DecimalConfig = DecimalConfig(),
    public val qwerty: QwertyConfig = QwertyConfig()
) {
    init {
        require(backspaceRepeatInitialDelayMs >= 0L) {
            "backspaceRepeatInitialDelayMs must be >= 0."
        }
        require(backspaceRepeatIntervalMs > 0L) {
            "backspaceRepeatIntervalMs must be > 0."
        }
    }
}
