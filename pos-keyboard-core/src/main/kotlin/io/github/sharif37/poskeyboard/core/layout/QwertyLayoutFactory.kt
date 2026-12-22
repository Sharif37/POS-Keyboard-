// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.layout

import io.github.sharif37.poskeyboard.core.config.QwertyConfig
import io.github.sharif37.poskeyboard.core.config.QwertyLayoutProvider
import io.github.sharif37.poskeyboard.core.config.QwertyVariant
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyDefinition
import io.github.sharif37.poskeyboard.core.model.KeyRole
import io.github.sharif37.poskeyboard.core.model.KeyboardLayout
import io.github.sharif37.poskeyboard.core.model.KeyboardPage
import io.github.sharif37.poskeyboard.core.model.KeyboardRow

/** Builds QWERTY [KeyboardLayout]s with `ALPHA`, `SYMBOLS_PRIMARY` and `SYMBOLS_SECONDARY` pages. */
public object QwertyLayoutFactory {

    /** Page id of the letters page. */
    public const val PAGE_ALPHA: String = "alpha"

    /** Page id of the primary symbols page (`?123`). */
    public const val PAGE_SYMBOLS_PRIMARY: String = "symbols_primary"

    /** Page id of the secondary symbols page (`#+=`). */
    public const val PAGE_SYMBOLS_SECONDARY: String = "symbols_secondary"

    /** Key id of the Shift key. */
    public const val KEY_SHIFT: String = "key_shift"

    /** Key id of the Space bar. */
    public const val KEY_SPACE: String = "key_space"

    /** Key id of the Backspace key. */
    public const val KEY_BACKSPACE: String = NumericLayoutFactory.KEY_BACKSPACE

    /** Key id of the submit key. */
    public const val KEY_SUBMIT: String = NumericLayoutFactory.KEY_SUBMIT

    /** Key id of the Hide-keyboard key. */
    public const val KEY_HIDE: String = NumericLayoutFactory.KEY_HIDE

    /** Key id of the key switching to the primary symbols page. */
    public const val KEY_TO_SYMBOLS: String = "key_to_symbols"

    /** Key id of the key switching to the secondary symbols page. */
    public const val KEY_TO_SECONDARY: String = "key_to_secondary"

    /** Key id of the key switching back to letters. */
    public const val KEY_TO_ALPHA: String = "key_to_alpha"

    /** Key id of the key switching to the primary symbols page. */
    public const val KEY_TO_PRIMARY: String = "key_to_primary"

    /** Key id of the `@` key on the [QwertyVariant.EMAIL] bottom row. */
    public const val KEY_AT: String = "key_at"

    /** Key id of the `.com` key on the [QwertyVariant.EMAIL] bottom row. */
    public const val KEY_DOT_COM: String = "key_dot_com"

    /** Creates the layout using [QwertyConfig.layoutProvider] or [DefaultEnglishQwertyLayoutProvider]. */
    public fun create(config: QwertyConfig = QwertyConfig()): KeyboardLayout =
        (config.layoutProvider ?: DefaultEnglishQwertyLayoutProvider).createLayout(config)
}

/** Built-in English QWERTY [QwertyLayoutProvider]. */
public object DefaultEnglishQwertyLayoutProvider : QwertyLayoutProvider {

    /** Builds the English QWERTY layout with letters, `?123` and `#+=` pages for [config]. */
    override fun createLayout(config: QwertyConfig): KeyboardLayout {
        val hidden = config.hiddenKeyIds
        fun vis(k: KeyDefinition) =
            if (k.id in hidden) k.copy(action = KeyAction.None, role = KeyRole.SPACER, isVisible = false, isEnabled = false) else k

        fun letter(c: Char) = vis(
            KeyDefinition(
                id = "key_$c",
                primaryLabel = c.toString(),
                action = KeyAction.InsertText(c.toString()),
                shiftedLabel = c.uppercaseChar().toString(),
                shiftedAction = KeyAction.InsertText(c.uppercaseChar().toString())
            )
        )
        fun symbol(s: String) = vis(KeyDefinition("key_sym_$s", s, KeyAction.InsertText(s)))
        fun digit(d: Char) = vis(KeyDefinition("key_$d", d.toString(), KeyAction.InsertText(d.toString())))
        fun spacer(id: String, w: Float) =
            KeyDefinition(id, "", KeyAction.None, KeyRole.SPACER, weight = w, isVisible = false, isEnabled = false)

        val backspace = vis(
            KeyDefinition(
                QwertyLayoutFactory.KEY_BACKSPACE,
                "⌫",
                KeyAction.Backspace,
                KeyRole.BACKSPACE,
                weight = 1.5f,
                contentDescription = "Backspace"
            )
        )
        fun switchKey(id: String, label: String, page: String, desc: String, weight: Float = 1.5f) = vis(
            KeyDefinition(id, label, KeyAction.SwitchPage(page), KeyRole.MODE_SWITCH, weight = weight, contentDescription = desc)
        )
        val comma = vis(KeyDefinition("key_comma", ",", KeyAction.InsertText(","), contentDescription = "Comma"))
        val period = vis(KeyDefinition("key_period", ".", KeyAction.InsertText("."), contentDescription = "Period"))
        val space = vis(
            KeyDefinition(
                QwertyLayoutFactory.KEY_SPACE,
                "space",
                KeyAction.Space,
                KeyRole.SPACE,
                weight = 4f,
                contentDescription = "Space"
            )
        )
        val submit = vis(
            KeyDefinition(
                QwertyLayoutFactory.KEY_SUBMIT,
                config.submitLabel,
                KeyAction.Submit,
                KeyRole.SUBMIT,
                weight = 1.8f,
                contentDescription = config.submitLabel
            )
        )
        val hideKey = if (config.showHideKey) {
            listOf(
                vis(
                    KeyDefinition(
                        QwertyLayoutFactory.KEY_HIDE,
                        "⌄",
                        KeyAction.HideKeyboard,
                        KeyRole.HIDE_KEYBOARD,
                        contentDescription = "Hide keyboard"
                    )
                )
            )
        } else {
            emptyList()
        }

        val at = vis(KeyDefinition(QwertyLayoutFactory.KEY_AT, "@", KeyAction.InsertText("@"), contentDescription = "At sign"))
        val dotCom = vis(
            KeyDefinition(
                QwertyLayoutFactory.KEY_DOT_COM,
                ".com",
                KeyAction.InsertText(".com"),
                weight = 1.5f,
                contentDescription = "dot com"
            )
        )

        fun bottomRow(modeKey: KeyDefinition) = KeyboardRow(listOf(modeKey) + hideKey + listOf(comma, space, period, submit))

        fun alphaBottomRow(modeKey: KeyDefinition) = when (config.variant) {
            QwertyVariant.TEXT -> bottomRow(modeKey)
            QwertyVariant.EMAIL ->
                KeyboardRow(listOf(modeKey) + hideKey + listOf(at, space.copy(weight = 3f), period, dotCom, submit))
        }

        val numberRow = KeyboardRow("1234567890".map(::digit))
        val alphaRows = buildList {
            if (config.showNumberRow) add(numberRow)
            add(KeyboardRow("qwertyuiop".map(::letter)))
            add(KeyboardRow(listOf(spacer("spacer_l", 0.5f)) + "asdfghjkl".map(::letter) + spacer("spacer_r", 0.5f)))
            add(
                KeyboardRow(
                    listOf(
                        vis(
                            KeyDefinition(
                                QwertyLayoutFactory.KEY_SHIFT,
                                "⇧",
                                KeyAction.ToggleShift,
                                KeyRole.SHIFT,
                                weight = 1.5f,
                                contentDescription = "Shift"
                            )
                        )
                    ) + "zxcvbnm".map(::letter) + backspace
                )
            )
            add(alphaBottomRow(switchKey(QwertyLayoutFactory.KEY_TO_SYMBOLS, "?123", QwertyLayoutFactory.PAGE_SYMBOLS_PRIMARY, "Symbols")))
        }

        val primaryRows = listOf(
            numberRow,
            KeyboardRow(listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/").map(::symbol)),
            KeyboardRow(
                listOf(switchKey(QwertyLayoutFactory.KEY_TO_SECONDARY, "#+=", QwertyLayoutFactory.PAGE_SYMBOLS_SECONDARY, "More symbols")) +
                    listOf("*", "\"", "'", ":", ";", "!", "?").map(::symbol) + backspace
            ),
            bottomRow(switchKey(QwertyLayoutFactory.KEY_TO_ALPHA, "ABC", QwertyLayoutFactory.PAGE_ALPHA, "Letters"))
        )
        val secondaryRows = listOf(
            KeyboardRow(listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=").map(::symbol)),
            KeyboardRow(listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•").map(::symbol)),
            KeyboardRow(
                listOf(switchKey(QwertyLayoutFactory.KEY_TO_PRIMARY, "?123", QwertyLayoutFactory.PAGE_SYMBOLS_PRIMARY, "Symbols")) +
                    listOf(".", ",", "?", "!", "'").map(::symbol) + backspace
            ),
            bottomRow(switchKey(QwertyLayoutFactory.KEY_TO_ALPHA, "ABC", QwertyLayoutFactory.PAGE_ALPHA, "Letters"))
        )
        return KeyboardLayout(
            id = "qwerty",
            pages = listOf(
                KeyboardPage(QwertyLayoutFactory.PAGE_ALPHA, alphaRows),
                KeyboardPage(QwertyLayoutFactory.PAGE_SYMBOLS_PRIMARY, primaryRows),
                KeyboardPage(QwertyLayoutFactory.PAGE_SYMBOLS_SECONDARY, secondaryRows)
            ),
            initialPageId = QwertyLayoutFactory.PAGE_ALPHA
        )
    }
}
