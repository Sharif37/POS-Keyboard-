// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.layout

import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.config.NumericKeyOrder
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyDefinition
import io.github.shayahok.poskeyboard.core.model.KeyRole
import io.github.shayahok.poskeyboard.core.model.KeyboardLayout
import io.github.shayahok.poskeyboard.core.model.KeyboardPage
import io.github.shayahok.poskeyboard.core.model.KeyboardRow

/**
 * Builds the standard 4-column POS [KeyboardLayout] for decimal (price / weight) entry.
 */
public object DecimalLayoutFactory {

    /** Id of the single page of this layout. */
    public const val PAGE_ID: String = "decimal_main"
    /** Key id of the decimal separator key. */
    public const val KEY_SEPARATOR: String = "key_decimal"
    /** Key id of the Backspace key. */
    public const val KEY_BACKSPACE: String = NumericLayoutFactory.KEY_BACKSPACE
    /** Key id of the Clear key. */
    public const val KEY_CLEAR: String = NumericLayoutFactory.KEY_CLEAR
    /** Key id of the Hide-keyboard key. */
    public const val KEY_HIDE: String = NumericLayoutFactory.KEY_HIDE
    /** Key id of the submit key. */
    public const val KEY_SUBMIT: String = NumericLayoutFactory.KEY_SUBMIT
    /** Key id of the `00` key. */
    public const val KEY_DOUBLE_ZERO: String = NumericLayoutFactory.KEY_DOUBLE_ZERO

    /** Creates a decimal [KeyboardLayout] honoring [config]. */
    public fun create(config: DecimalConfig = DecimalConfig()): KeyboardLayout {
        val hidden = config.hiddenKeyIds
        val digitRows = when (config.keyOrder) {
            NumericKeyOrder.TELEPHONE -> listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
            NumericKeyOrder.CALCULATOR -> listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"))
        }

        val backspace = key(
            hidden,
            KeyDefinition(
                id = KEY_BACKSPACE,
                primaryLabel = "⌫",
                action = KeyAction.Backspace,
                role = KeyRole.BACKSPACE,
                contentDescription = "Backspace"
            )
        )
        val clear = if (config.showClearKey) {
            key(
                hidden,
                KeyDefinition(
                    id = KEY_CLEAR,
                    primaryLabel = config.clearLabel,
                    action = KeyAction.Clear,
                    role = KeyRole.CLEAR,
                    contentDescription = "Clear"
                )
            )
        } else {
            spacer("spacer_clear")
        }
        val hide = if (config.showHideKey) {
            key(
                hidden,
                KeyDefinition(
                    id = KEY_HIDE,
                    primaryLabel = "⌄",
                    action = KeyAction.HideKeyboard,
                    role = KeyRole.HIDE_KEYBOARD,
                    contentDescription = "Hide keyboard"
                )
            )
        } else {
            spacer("spacer_hide")
        }

        val separatorLabel = config.decimalSeparator.toString()
        val separator = key(
            hidden,
            KeyDefinition(
                id = KEY_SEPARATOR,
                primaryLabel = separatorLabel,
                action = KeyAction.InsertText(separatorLabel),
                role = KeyRole.CHARACTER,
                contentDescription = if (config.decimalSeparator == ',') "Decimal comma" else "Decimal point"
            )
        )
        val doubleZero = if (config.showDoubleZeroKey) {
            listOf(
                key(
                    hidden,
                    KeyDefinition(
                        id = KEY_DOUBLE_ZERO,
                        primaryLabel = "00",
                        action = KeyAction.InsertText("00"),
                        role = KeyRole.CHARACTER
                    )
                )
            )
        } else {
            emptyList()
        }
        val submit = key(
            hidden,
            KeyDefinition(
                id = KEY_SUBMIT,
                primaryLabel = config.submitLabel,
                action = KeyAction.Submit,
                role = KeyRole.SUBMIT,
                weight = if (config.showDoubleZeroKey) 1f else 2f,
                contentDescription = config.submitLabel
            )
        )

        val rows = listOf(
            KeyboardRow(digitRows[0].map { digit(it, hidden) } + backspace),
            KeyboardRow(digitRows[1].map { digit(it, hidden) } + clear),
            KeyboardRow(digitRows[2].map { digit(it, hidden) } + hide),
            KeyboardRow(listOf(separator, digit("0", hidden)) + doubleZero + submit)
        )
        return KeyboardLayout(id = "decimal", pages = listOf(KeyboardPage(PAGE_ID, rows)))
    }

    private fun digit(d: String, hidden: Set<String>) =
        key(hidden, KeyDefinition("key_$d", d, KeyAction.InsertText(d), KeyRole.CHARACTER))

    private fun spacer(id: String) = KeyDefinition(
        id = id,
        primaryLabel = "",
        action = KeyAction.None,
        role = KeyRole.SPACER,
        isVisible = false,
        isEnabled = false
    )

    private fun key(hidden: Set<String>, key: KeyDefinition): KeyDefinition =
        if (key.id in hidden) {
            key.copy(action = KeyAction.None, role = KeyRole.SPACER, isVisible = false, isEnabled = false)
        } else {
            key
        }
}
