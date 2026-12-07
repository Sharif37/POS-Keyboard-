// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.model

/**
 * Action emitted when a key is triggered.
 */
public sealed interface KeyAction {
    /**
     * Inserts [text] at the current selection or cursor position.
     *
     * @property text The text to insert.
     */
    public data class InsertText(public val text: String) : KeyAction

    /** Deletes the character before the cursor or replaces the active selection. */
    public data object Backspace : KeyAction

    /** Clears the entire input buffer. */
    public data object Clear : KeyAction

    /** Signals input completion (Done / Enter / Pay / Search). */
    public data object Submit : KeyAction

    /** Inserts a single space character. */
    public data object Space : KeyAction

    /** Advances or toggles shift state on alphabetic keyboards. */
    public data object ToggleShift : KeyAction

    /** Locks uppercase input mode on alphabetic keyboards. */
    public data object LockCaps : KeyAction

    /**
     * Switches the active layout page to [pageId].
     *
     * @property pageId Id of the target page.
     */
    public data class SwitchPage(public val pageId: String) : KeyAction

    /**
     * Requests switching the active keyboard to [targetType].
     *
     * @property targetType The requested keyboard type.
     */
    public data class SwitchKeyboardType(public val targetType: KeyboardType) : KeyAction

    /** Requests hiding the active in-app keyboard. */
    public data object HideKeyboard : KeyAction

    /** Emits a host-defined custom action with optional string [payload]. */
    public data class Custom(
        /** Host-defined action id. */
        public val actionId: String,
        /** Optional host-defined payload. */
        public val payload: String? = null
    ) : KeyAction

    /** Non-interactive spacer or disabled placeholder action. */
    public data object None : KeyAction
}
