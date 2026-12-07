// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.sharif37.poskeyboard.compose.ui.internal.KeyboardGridRenderer
import io.github.sharif37.poskeyboard.compose.ui.internal.toPosKeyEvent
import io.github.sharif37.poskeyboard.core.config.DecimalConfig
import io.github.sharif37.poskeyboard.core.config.KeyTriggerMode
import io.github.sharif37.poskeyboard.core.event.PosKeyEvent
import io.github.sharif37.poskeyboard.core.layout.DecimalLayoutFactory
import io.github.sharif37.poskeyboard.core.state.ShiftState

/**
 * Standalone POS decimal keyboard (`0`–`9`, configurable `.` / `,`, Backspace, Clear, Done).
 */
@Composable
public fun DecimalKeyboard(
    modifier: Modifier = Modifier,
    config: DecimalConfig = DecimalConfig(),
    triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    hapticFeedbackEnabled: Boolean = true,
    backspaceRepeatInitialDelayMs: Long = 400L,
    backspaceRepeatIntervalMs: Long = 55L,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    maxKeyboardWidth: Dp = Dp.Unspecified,
    onKeyEvent: (PosKeyEvent) -> Unit
) {
    val layout = remember(config) { DecimalLayoutFactory.create(config) }
    val page = remember(layout) { layout.pageOrDefault(null) }
    KeyboardGridRenderer(
        page = page,
        theme = theme,
        triggerMode = triggerMode,
        hapticFeedbackEnabled = hapticFeedbackEnabled,
        repeatInitialDelayMs = backspaceRepeatInitialDelayMs,
        repeatIntervalMs = backspaceRepeatIntervalMs,
        shiftState = ShiftState.OFF,
        isNumericStyle = true,
        keyboardHeight = keyboardHeight,
        maxKeyboardWidth = maxKeyboardWidth,
        modifier = modifier
    ) { key, action, _ ->
        action.toPosKeyEvent(key.id)?.let(onKeyEvent)
    }
}
