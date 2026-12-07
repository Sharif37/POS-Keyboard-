// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.shayahok.poskeyboard.compose.ui.internal.KeyboardGridRenderer
import io.github.shayahok.poskeyboard.compose.ui.internal.toPosKeyEvent
import io.github.shayahok.poskeyboard.core.config.KeyTriggerMode
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyDefinition
import io.github.shayahok.poskeyboard.core.model.KeyboardLayout
import io.github.shayahok.poskeyboard.core.state.ShiftState

/**
 * Keyboard rendering a developer-defined [layout] (see `keyboardLayout { }`).
 *
 * Keys honor `weight`, `isVisible` and `isEnabled`; custom keys emit [PosKeyEvent.CustomAction].
 * [keyContent] lets you replace the content of any key; call `defaultContent()` to keep the default.
 */
@Composable
public fun CustomKeyboard(
    layout: KeyboardLayout,
    modifier: Modifier = Modifier,
    triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    hapticFeedbackEnabled: Boolean = true,
    backspaceRepeatInitialDelayMs: Long = 400L,
    backspaceRepeatIntervalMs: Long = 55L,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    maxKeyboardWidth: Dp = Dp.Unspecified,
    keyContent: (@Composable (KeyDefinition, KeyVisualState, defaultContent: @Composable () -> Unit) -> Unit)? = null,
    onKeyEvent: (PosKeyEvent) -> Unit
) {
    key(layout) {
        var pageId by rememberSaveable { mutableStateOf(layout.initialPageId) }
        KeyboardGridRenderer(
            page = layout.pageOrDefault(pageId),
            theme = theme,
            triggerMode = triggerMode,
            hapticFeedbackEnabled = hapticFeedbackEnabled,
            repeatInitialDelayMs = backspaceRepeatInitialDelayMs,
            repeatIntervalMs = backspaceRepeatIntervalMs,
            shiftState = ShiftState.OFF,
            isNumericStyle = true,
            keyboardHeight = keyboardHeight,
            maxKeyboardWidth = maxKeyboardWidth,
            modifier = modifier,
            keyContent = keyContent
        ) { key, action, _ ->
            if (action is KeyAction.SwitchPage) pageId = action.pageId
            action.toPosKeyEvent(key.id)?.let(onKeyEvent)
        }
    }
}
