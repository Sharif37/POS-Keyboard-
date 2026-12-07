// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.input

import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.config.InputValidator

/**
 * Accepts candidate text whose UTF-16 length is at most [maxLength].
 * @property maxLength Maximum allowed length.
 */
public class MaxLengthValidator(public val maxLength: Int) : InputValidator {
    init {
        require(maxLength >= 0) { "maxLength must be >= 0, was $maxLength." }
    }

    override fun isValid(candidateText: String): Boolean = candidateText.length <= maxLength
}

/**
 * Accepts candidate text only when **all** [validators] accept it.
 * An empty composite accepts everything.
 * @property validators Validators that must all accept a candidate.
 */
public class CompositeValidator(public val validators: List<InputValidator>) : InputValidator {
    public constructor(vararg validators: InputValidator) : this(validators.toList())

    override fun isValid(candidateText: String): Boolean = validators.all { it.isValid(candidateText) }
}

/**
 * Validates in-progress decimal numbers according to a [DecimalConfig].
 *
 * Accepted shape: optional leading `-` (only if [DecimalConfig.allowNegative]), digits, at most one
 * [DecimalConfig.decimalSeparator], then at most [DecimalConfig.maxDecimalPlaces] digits. The empty
 * string, a lone `-`, and a lone/trailing separator are valid intermediate states while typing
 * (a trailing separator is rejected when `maxDecimalPlaces == 0`).
 * Integer digits are limited to [DecimalConfig.maxIntegerDigits] when set.
 * @property config Decimal rules to enforce.
 */
public class DecimalValidator(public val config: DecimalConfig) : InputValidator {

    override fun isValid(candidateText: String): Boolean {
        var body = candidateText
        if (body.startsWith('-')) {
            if (!config.allowNegative) return false
            body = body.substring(1)
        }
        val separator = config.decimalSeparator
        val sepIndex = body.indexOf(separator)
        val integerPart = if (sepIndex < 0) body else body.substring(0, sepIndex)
        val fractionPart = if (sepIndex < 0) "" else body.substring(sepIndex + 1)

        if (sepIndex >= 0 && config.maxDecimalPlaces == 0) return false
        if (!integerPart.all { it in '0'..'9' } || !fractionPart.all { it in '0'..'9' }) return false
        val maxInt = config.maxIntegerDigits
        if (maxInt != null && integerPart.length > maxInt) return false
        return fractionPart.length <= config.maxDecimalPlaces
    }
}
