// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.runtime.Immutable

/**
 * Visual interaction state passed to custom key content slots.
 */
@Immutable
public data class KeyVisualState(
    public val isPressed: Boolean,
    public val isToggled: Boolean,
    public val isEnabled: Boolean
)
