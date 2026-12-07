// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.event

import io.github.sharif37.poskeyboard.core.model.KeyboardType
import io.github.sharif37.poskeyboard.core.state.ShiftState

/**
 * High-level events emitted by POSKeyBoard components when a user interacts with keys.
 */
public sealed interface PosKeyEvent {
    /** Id of the key that produced the event. */
    public val keyId: String

    /** Emitted when a character or string key (including Space) is pressed. */
    public data class CharacterInput(
        /** Id of the key that produced the event. */
        override val keyId: String,
        /** The text. */
        public val text: String
    ) : PosKeyEvent

    /** Emitted when Backspace is pressed or auto-repeated. */
    public data class Backspace(override val keyId: String) : PosKeyEvent

    /** Emitted when Clear is pressed. */
    public data class Clear(override val keyId: String) : PosKeyEvent

    /** Emitted when Enter / Done / Submit is pressed. */
    public data class Submit(override val keyId: String) : PosKeyEvent

    /** Emitted when Shift or Caps Lock state changes. */
    public data class ShiftChanged(
        /** Id of the key that produced the event. */
        override val keyId: String,
        /** The new shift state. */
        public val shiftState: ShiftState
    ) : PosKeyEvent

    /** Emitted when switching pages within a multi-page layout (e.g., ABC <-> ?123). */
    public data class PageChanged(
        /** Id of the key that produced the event. */
        override val keyId: String,
        /** Id of the page. */
        public val pageId: String
    ) : PosKeyEvent

    /** Emitted when a key requests switching to a different [KeyboardType]. */
    public data class KeyboardTypeSwitchRequested(
        /** Id of the key that produced the event. */
        override val keyId: String,
        /** The requested keyboard type. */
        public val targetType: KeyboardType
    ) : PosKeyEvent

    /** Emitted when a Hide Keyboard key is pressed. */
    public data class HideRequested(override val keyId: String) : PosKeyEvent

    /** Emitted when a custom key with a domain-specific action is pressed. */
    public data class CustomAction(
        /** Id of the key that produced the event. */
        override val keyId: String,
        /** Host-defined action id. */
        public val actionId: String,
        /** Optional host-defined payload. */
        public val payload: String? = null
    ) : PosKeyEvent
}
