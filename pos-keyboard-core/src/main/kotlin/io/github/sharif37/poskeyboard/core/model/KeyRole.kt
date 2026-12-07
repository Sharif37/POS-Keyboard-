// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.model

/**
 * Semantic and visual category of a key, used by renderers and themes to select colors,
 * typography, and accessibility roles.
 */
public enum class KeyRole {
    CHARACTER,
    SPACE,
    BACKSPACE,
    CLEAR,
    SUBMIT,
    SHIFT,
    MODE_SWITCH,
    HIDE_KEYBOARD,
    CUSTOM,
    SPACER
}
