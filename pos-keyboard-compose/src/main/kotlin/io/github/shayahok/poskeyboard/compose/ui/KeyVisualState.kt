// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.runtime.Immutable

/**
 * Visual interaction state passed to custom key content slots.
 */
@Immutable
public data class KeyVisualState(
    /** Whether the key is currently pressed. */
    public val isPressed: Boolean,
    /** Whether the key is toggled on (for example Shift or Caps Lock). */
    public val isToggled: Boolean,
    /** Whether the key accepts input. */
    public val isEnabled: Boolean
)
