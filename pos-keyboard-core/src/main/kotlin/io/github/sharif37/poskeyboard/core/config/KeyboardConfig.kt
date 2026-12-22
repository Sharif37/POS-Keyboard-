// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.config

import io.github.sharif37.poskeyboard.core.model.KeyboardLayout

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
 * Constraints applied by [io.github.sharif37.poskeyboard.core.input.InputProcessor]
 * before mutating text state.
 */
public data class InputConstraints(
    /** Maximum allowed text length in UTF-16 units, or `null` for no limit. */
    public val maxLength: Int? = null,
    /** Optional extra validator applied to every candidate text. */
    public val validator: InputValidator? = null
) {
    init {
        if (maxLength != null) {
            require(maxLength >= 0) { "maxLength must be >= 0, was $maxLength." }
        }
    }
}

/**
 * Configuration for [io.github.sharif37.poskeyboard.core.model.KeyboardType.NUMERIC].
 */
public data class NumericConfig(
    /** Digit row ordering (telephone or calculator). */
    public val keyOrder: NumericKeyOrder = NumericKeyOrder.TELEPHONE,
    /** Whether the Clear key is shown. */
    public val showClearKey: Boolean = true,
    /** Whether a `00` key is shown. */
    public val showDoubleZeroKey: Boolean = false,
    /** Whether a Hide-keyboard key is shown. */
    public val showHideKey: Boolean = false,
    /** Label of the submit (Done / Enter / Pay) key. */
    public val submitLabel: String = "DONE",
    /** Label of the Clear key. */
    public val clearLabel: String = "CLR",
    /** Ids of keys that are hidden (replaced by an invisible spacer). */
    public val hiddenKeyIds: Set<String> = emptySet()
)

/**
 * Configuration for [io.github.sharif37.poskeyboard.core.model.KeyboardType.DECIMAL].
 */
public data class DecimalConfig(
    /** Decimal separator character, `.` or `,`. */
    public val decimalSeparator: Char = '.',
    /** Maximum number of digits after the separator (`0` disallows a separator). */
    public val maxDecimalPlaces: Int = 2,
    /** Maximum number of digits before the separator, or `null` for no limit. */
    public val maxIntegerDigits: Int? = null,
    /** Whether a leading minus sign is accepted. */
    public val allowNegative: Boolean = false,
    /** Whether a leading separator is automatically prefixed with `0`. */
    public val autoPrefixLeadingZero: Boolean = true,
    /** Digit row ordering (telephone or calculator). */
    public val keyOrder: NumericKeyOrder = NumericKeyOrder.TELEPHONE,
    /** Whether the Clear key is shown. */
    public val showClearKey: Boolean = true,
    /** Whether a `00` key is shown. */
    public val showDoubleZeroKey: Boolean = false,
    /** Whether a Hide-keyboard key is shown. */
    public val showHideKey: Boolean = false,
    /** Label of the submit (Done / Enter / Pay) key. */
    public val submitLabel: String = "DONE",
    /** Label of the Clear key. */
    public val clearLabel: String = "CLR",
    /** Ids of keys that are hidden (replaced by an invisible spacer). */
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
    /** Builds the layout for [config]. */
    public fun createLayout(config: QwertyConfig): KeyboardLayout
}

/**
 * Content-specific variant of the QWERTY letters page.
 */
public enum class QwertyVariant {
    /** General text: the bottom row has `,` and `.` next to Space. */
    TEXT,

    /** Email addresses: the bottom row has `@`, `.` and `.com` next to a narrower Space. */
    EMAIL
}

/**
 * Configuration for [io.github.sharif37.poskeyboard.core.model.KeyboardType.QWERTY].
 */
public data class QwertyConfig(
    /** Whether a `1`-`0` number row is shown above the letters. */
    public val showNumberRow: Boolean = false,
    /** Whether a Hide-keyboard key is shown. */
    public val showHideKey: Boolean = true,
    /** Label of the submit (Done / Enter / Pay) key. */
    public val submitLabel: String = "ENTER",
    /** Whether Shift / Caps Lock resets when focus moves to another field. */
    public val resetShiftOnFieldChange: Boolean = true,
    /** Ids of keys that are hidden (replaced by an invisible spacer). */
    public val hiddenKeyIds: Set<String> = emptySet(),
    /** Optional custom [QwertyLayoutProvider]; the English default is used when `null`. */
    public val layoutProvider: QwertyLayoutProvider? = null,
    /** Bottom-row variant of the letters page (text or email). */
    public val variant: QwertyVariant = QwertyVariant.TEXT,
    /**
     * When `true` the submit key inserts a line break instead of submitting, for multi-line fields
     * such as notes. The submit callback is not invoked and the keyboard stays open.
     */
    public val submitInsertsNewline: Boolean = false
)

/**
 * Top-level behavior and layout configuration for POSKeyBoard.
 */
public data class KeyboardConfig(
    /** Whether keys fire on press or on release. */
    public val triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    /** Whether keys perform haptic feedback. */
    public val hapticFeedbackEnabled: Boolean = true,
    /** Whether keys play click sounds. */
    public val audioFeedbackEnabled: Boolean = false,
    /** Delay before holding Backspace starts repeating, in milliseconds. */
    public val backspaceRepeatInitialDelayMs: Long = 400L,
    /** Interval between repeated Backspace events, in milliseconds. */
    public val backspaceRepeatIntervalMs: Long = 55L,
    /** Configuration of the numeric keyboard. */
    public val numeric: NumericConfig = NumericConfig(),
    /** Configuration of the decimal keyboard. */
    public val decimal: DecimalConfig = DecimalConfig(),
    /** Configuration of the QWERTY keyboard. */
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
