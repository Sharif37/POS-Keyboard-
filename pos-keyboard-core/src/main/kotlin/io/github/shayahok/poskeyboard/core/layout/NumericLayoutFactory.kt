// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.layout

import io.github.shayahok.poskeyboard.core.config.NumericConfig
import io.github.shayahok.poskeyboard.core.config.NumericKeyOrder
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyDefinition
import io.github.shayahok.poskeyboard.core.model.KeyRole
import io.github.shayahok.poskeyboard.core.model.KeyboardLayout
import io.github.shayahok.poskeyboard.core.model.KeyboardPage
import io.github.shayahok.poskeyboard.core.model.KeyboardRow

/**
 * Builds the standard 4-column POS [KeyboardLayout] for numeric entry.
 */
public object NumericLayoutFactory {

    /** Id of the single page of this layout. */
    public const val PAGE_ID: String = "numeric_main"
    /** Key id of the Backspace key. */
    public const val KEY_BACKSPACE: String = "key_backspace"
    /** Key id of the Clear key. */
    public const val KEY_CLEAR: String = "key_clear"
    /** Key id of the Hide-keyboard key. */
    public const val KEY_HIDE: String = "key_hide"
    /** Key id of the submit key. */
    public const val KEY_SUBMIT: String = "key_submit"
    /** Key id of the `00` key. */
    public const val KEY_DOUBLE_ZERO: String = "key_00"

    /**
     * Creates a numeric [KeyboardLayout] honoring [config].
     */
    public fun create(config: NumericConfig = NumericConfig()): KeyboardLayout {
        val digitRows = when (config.keyOrder) {
            NumericKeyOrder.TELEPHONE -> listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            NumericKeyOrder.CALCULATOR -> listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3")
            )
        }

        val hidden = config.hiddenKeyIds

        val row1 = KeyboardRow(
            keys = digitRows[0].map { digitKey(it, hidden) } +
                applyVisibility(
                    key = KeyDefinition(
                        id = KEY_BACKSPACE,
                        primaryLabel = "⌫",
                        action = KeyAction.Backspace,
                        role = KeyRole.BACKSPACE,
                        contentDescription = "Backspace"
                    ),
                    hidden = hidden
                )
        )

        val row2Right = if (config.showClearKey) {
            applyVisibility(
                key = KeyDefinition(
                    id = KEY_CLEAR,
                    primaryLabel = config.clearLabel,
                    action = KeyAction.Clear,
                    role = KeyRole.CLEAR,
                    contentDescription = "Clear"
                ),
                hidden = hidden
            )
        } else {
            spacerKey(id = "spacer_clear")
        }

        val row2 = KeyboardRow(
            keys = digitRows[1].map { digitKey(it, hidden) } + row2Right
        )

        val row3Right = if (config.showHideKey) {
            applyVisibility(
                key = KeyDefinition(
                    id = KEY_HIDE,
                    primaryLabel = "⌄",
                    action = KeyAction.HideKeyboard,
                    role = KeyRole.HIDE_KEYBOARD,
                    contentDescription = "Hide keyboard"
                ),
                hidden = hidden
            )
        } else {
            spacerKey(id = "spacer_hide")
        }

        val row3 = KeyboardRow(
            keys = digitRows[2].map { digitKey(it, hidden) } + row3Right
        )

        val leftBottomKey = if (config.showDoubleZeroKey) {
            applyVisibility(
                key = KeyDefinition(
                    id = KEY_DOUBLE_ZERO,
                    primaryLabel = "00",
                    action = KeyAction.InsertText("00"),
                    role = KeyRole.CHARACTER
                ),
                hidden = hidden
            )
        } else {
            spacerKey(id = "spacer_00")
        }

        val row4 = KeyboardRow(
            keys = listOf(
                leftBottomKey,
                digitKey("0", hidden),
                applyVisibility(
                    key = KeyDefinition(
                        id = KEY_SUBMIT,
                        primaryLabel = config.submitLabel,
                        action = KeyAction.Submit,
                        role = KeyRole.SUBMIT,
                        weight = 2f,
                        contentDescription = config.submitLabel
                    ),
                    hidden = hidden
                )
            )
        )

        return KeyboardLayout(
            id = "numeric",
            pages = listOf(
                KeyboardPage(
                    id = PAGE_ID,
                    rows = listOf(row1, row2, row3, row4)
                )
            )
        )
    }

    private fun digitKey(digit: String, hidden: Set<String>): KeyDefinition =
        applyVisibility(
            key = KeyDefinition(
                id = "key_$digit",
                primaryLabel = digit,
                action = KeyAction.InsertText(digit),
                role = KeyRole.CHARACTER
            ),
            hidden = hidden
        )

    private fun spacerKey(id: String, weight: Float = 1f): KeyDefinition =
        KeyDefinition(
            id = id,
            primaryLabel = "",
            action = KeyAction.None,
            role = KeyRole.SPACER,
            weight = weight,
            isVisible = false,
            isEnabled = false
        )

    private fun applyVisibility(key: KeyDefinition, hidden: Set<String>): KeyDefinition =
        if (key.id in hidden) {
            key.copy(
                action = KeyAction.None,
                role = KeyRole.SPACER,
                isVisible = false,
                isEnabled = false
            )
        } else {
            key
        }
}
