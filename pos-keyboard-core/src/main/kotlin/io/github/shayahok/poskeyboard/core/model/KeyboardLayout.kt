// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.model

/**
 * Immutable definition of an individual key inside a [KeyboardRow].
 *
 * @property id Stable identifier used for key visibility overrides, event reporting, and tests.
 * @property primaryLabel Text label displayed in the default (unshifted) state.
 * @property action Action dispatched when triggered in the default state.
 * @property role Visual/semantic role for styling and accessibility.
 * @property shiftedLabel Optional label displayed when Shift or Caps Lock is active.
 * @property shiftedAction Optional action dispatched when Shift or Caps Lock is active.
 * @property secondaryLabel Optional smaller hint/sub-label rendered alongside [primaryLabel].
 * @property weight Relative horizontal weight within its row (must be greater than 0).
 * @property isVisible Whether the key participates in interaction (invisible keys reserve space).
 * @property isEnabled Whether the key accepts pointer/accessibility activation.
 * @property repeatable Whether holding the key repeats [action] (default true for Backspace).
 * @property contentDescription Optional accessibility label overriding [primaryLabel].
 */
public data class KeyDefinition(
    public val id: String,
    public val primaryLabel: String,
    public val action: KeyAction,
    public val role: KeyRole = KeyRole.CHARACTER,
    public val shiftedLabel: String? = null,
    public val shiftedAction: KeyAction? = null,
    public val secondaryLabel: String? = null,
    public val weight: Float = 1f,
    public val isVisible: Boolean = true,
    public val isEnabled: Boolean = true,
    public val repeatable: Boolean = (role == KeyRole.BACKSPACE),
    public val contentDescription: String? = null
) {
    init {
        require(id.isNotBlank()) { "KeyDefinition id must not be blank." }
        require(weight > 0f) { "KeyDefinition weight must be > 0, was $weight." }
    }

    /**
     * Resolves the display label for the given [shifted] state.
     */
    public fun resolveLabel(shifted: Boolean): String =
        if (shifted && shiftedLabel != null) shiftedLabel else primaryLabel

    /**
     * Resolves the action for the given [shifted] state.
     */
    public fun resolveAction(shifted: Boolean): KeyAction =
        if (shifted && shiftedAction != null) shiftedAction else action
}

/**
 * Horizontal row of keys inside a [KeyboardPage].
 */
public data class KeyboardRow(
    /** Keys of the row, left to right. */
    public val keys: List<KeyDefinition>
) {
    init {
        require(keys.isNotEmpty()) { "KeyboardRow must contain at least one key." }
    }
}

/**
 * A single page of rows (for example, alphabetic, primary symbols, or secondary symbols).
 */
public data class KeyboardPage(
    /** Unique identifier. */
    public val id: String,
    /** Rows of the page, top to bottom. */
    public val rows: List<KeyboardRow>
) {
    init {
        require(id.isNotBlank()) { "KeyboardPage id must not be blank." }
        require(rows.isNotEmpty()) { "KeyboardPage must contain at least one row." }
    }
}

/**
 * Complete declarative keyboard layout containing one or more [KeyboardPage]s.
 */
public data class KeyboardLayout(
    /** Unique identifier. */
    public val id: String,
    /** Pages of the layout. */
    public val pages: List<KeyboardPage>,
    /** Id of the page shown first. */
    public val initialPageId: String = pages.first().id
) {
    init {
        require(id.isNotBlank()) { "KeyboardLayout id must not be blank." }
        require(pages.isNotEmpty()) { "KeyboardLayout must contain at least one page." }
        require(pages.any { it.id == initialPageId }) {
            "initialPageId '$initialPageId' does not match any page in KeyboardLayout '$id'."
        }
    }

    /**
     * Returns the [KeyboardPage] matching [pageId], or the initial page if not found.
     */
    public fun pageOrDefault(pageId: String?): KeyboardPage =
        pages.firstOrNull { it.id == pageId }
            ?: pages.first { it.id == initialPageId }
}
