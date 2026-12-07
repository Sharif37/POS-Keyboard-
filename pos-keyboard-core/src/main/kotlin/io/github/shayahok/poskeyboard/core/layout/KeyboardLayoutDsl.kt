// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.layout

import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyDefinition
import io.github.shayahok.poskeyboard.core.model.KeyRole
import io.github.shayahok.poskeyboard.core.model.KeyboardLayout
import io.github.shayahok.poskeyboard.core.model.KeyboardPage
import io.github.shayahok.poskeyboard.core.model.KeyboardRow

/** DSL marker preventing accidental access to outer builders inside `keyboardLayout { }`. */
@DslMarker
public annotation class KeyboardLayoutDsl

/**
 * Declares a custom [KeyboardLayout]:
 *
 * ```
 * val layout = keyboardLayout("tender") {
 *     page {
 *         row { key("1"); key("2"); customKey("ten", "$10", "QUICK_CASH", "10") }
 *         row { key("0"); backspaceKey(); submitKey("PAY") }
 *     }
 * }
 * ```
 */
public fun keyboardLayout(id: String = "custom", block: KeyboardLayoutBuilder.() -> Unit): KeyboardLayout =
    KeyboardLayoutBuilder(id).apply(block).build()

/** Builder for [keyboardLayout]. */
@KeyboardLayoutDsl
public class KeyboardLayoutBuilder internal constructor(private val id: String) {
    private val pages = mutableListOf<KeyboardPage>()
    private var initialPageId: String? = null

    /** Adds a page. The first page is the initial page unless [initial] is set on another. */
    public fun page(id: String = "main", initial: Boolean = false, block: PageBuilder.() -> Unit) {
        require(pages.none { it.id == id }) { "Duplicate page id '$id' in layout '${this.id}'." }
        pages += KeyboardPage(id, PageBuilder().apply(block).rows)
        if (initial) initialPageId = id
    }

    internal fun build(): KeyboardLayout {
        require(pages.isNotEmpty()) { "keyboardLayout '$id' must declare at least one page." }
        val ids = pages.flatMap { p -> p.rows.flatMap { r -> r.keys.map { it.id } } }
        require(ids.size == ids.toSet().size) {
            "Duplicate key ids in layout '$id': ${ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys}"
        }
        return KeyboardLayout(id, pages.toList(), initialPageId ?: pages.first().id)
    }
}

/** Builder for the rows of a page. */
@KeyboardLayoutDsl
public class PageBuilder internal constructor() {
    internal val rows = mutableListOf<KeyboardRow>()

    /** Adds a row of keys. */
    public fun row(block: RowBuilder.() -> Unit) {
        rows += KeyboardRow(RowBuilder().apply(block).keys)
    }
}

/** Builder for the keys of a row. */
@KeyboardLayoutDsl
public class RowBuilder internal constructor() {
    internal val keys = mutableListOf<KeyDefinition>()

    /** Adds a fully specified [KeyDefinition]. */
    public fun key(definition: KeyDefinition) {
        keys += definition
    }

    /** Character key inserting [text] (defaults to [label]). */
    public fun key(
        id: String,
        label: String = id,
        text: String = label,
        weight: Float = 1f,
        isVisible: Boolean = true,
        isEnabled: Boolean = true,
        shiftedLabel: String? = null,
        secondaryLabel: String? = null,
        contentDescription: String? = null
    ) {
        keys += KeyDefinition(
            id = id,
            primaryLabel = label,
            action = KeyAction.InsertText(text),
            role = KeyRole.CHARACTER,
            shiftedLabel = shiftedLabel,
            shiftedAction = shiftedLabel?.let { KeyAction.InsertText(it) },
            secondaryLabel = secondaryLabel,
            weight = weight,
            isVisible = isVisible,
            isEnabled = isEnabled,
            contentDescription = contentDescription
        )
    }

    /** Key emitting `PosKeyEvent.CustomAction(actionId, payload)`. */
    public fun customKey(
        id: String,
        label: String,
        actionId: String,
        payload: String? = null,
        role: KeyRole = KeyRole.CUSTOM,
        weight: Float = 1f,
        isVisible: Boolean = true,
        isEnabled: Boolean = true,
        secondaryLabel: String? = null,
        contentDescription: String? = null
    ) {
        keys += KeyDefinition(
            id = id,
            primaryLabel = label,
            action = KeyAction.Custom(actionId, payload),
            role = role,
            secondaryLabel = secondaryLabel,
            weight = weight,
            isVisible = isVisible,
            isEnabled = isEnabled,
            contentDescription = contentDescription
        )
    }

    /** Backspace key (repeats while held). */
    public fun backspaceKey(id: String = "key_backspace", weight: Float = 1f) {
        keys += KeyDefinition(id, "⌫", KeyAction.Backspace, KeyRole.BACKSPACE, weight = weight, contentDescription = "Backspace")
    }

    /** Clear key. */
    public fun clearKey(id: String = "key_clear", label: String = "CLR", weight: Float = 1f) {
        keys += KeyDefinition(id, label, KeyAction.Clear, KeyRole.CLEAR, weight = weight, contentDescription = "Clear")
    }

    /** Submit / Done / Pay key. */
    public fun submitKey(label: String = "DONE", id: String = "key_submit", weight: Float = 1f) {
        keys += KeyDefinition(id, label, KeyAction.Submit, KeyRole.SUBMIT, weight = weight, contentDescription = label)
    }

    /** Space bar. */
    public fun spaceKey(id: String = "key_space", label: String = "space", weight: Float = 4f) {
        keys += KeyDefinition(id, label, KeyAction.Space, KeyRole.SPACE, weight = weight, contentDescription = "Space")
    }

    /** Hide-keyboard key. */
    public fun hideKey(id: String = "key_hide", weight: Float = 1f) {
        keys += KeyDefinition(id, "⌄", KeyAction.HideKeyboard, KeyRole.HIDE_KEYBOARD, weight = weight, contentDescription = "Hide keyboard")
    }

    /** Key switching to another page of this layout. */
    public fun pageKey(id: String, label: String, pageId: String, weight: Float = 1f) {
        keys += KeyDefinition(id, label, KeyAction.SwitchPage(pageId), KeyRole.MODE_SWITCH, weight = weight, contentDescription = label)
    }

    /** Invisible gap taking [weight] of the row. */
    public fun spacer(weight: Float = 1f, id: String = "spacer_${keys.size}") {
        keys += KeyDefinition(id, "", KeyAction.None, KeyRole.SPACER, weight = weight, isVisible = false, isEnabled = false)
    }
}
