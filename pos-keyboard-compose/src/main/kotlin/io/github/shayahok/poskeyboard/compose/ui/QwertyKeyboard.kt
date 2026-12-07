// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.shayahok.poskeyboard.compose.ui.internal.KeyboardGridRenderer
import io.github.shayahok.poskeyboard.compose.ui.internal.toPosKeyEvent
import io.github.shayahok.poskeyboard.core.config.KeyTriggerMode
import io.github.shayahok.poskeyboard.core.config.QwertyConfig
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.layout.QwertyLayoutFactory
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.state.ShiftState
import io.github.shayahok.poskeyboard.core.state.ShiftTransitions

/**
 * Standalone QWERTY keyboard with Shift / Caps Lock, `?123` / `#+=` symbol pages, Space, Backspace
 * (hold to repeat) and an optional number row. It owns its own shift/page state and reports every
 * interaction through [onKeyEvent].
 *
 * Shift: one tap = one uppercase character; a double tap or long press = Caps Lock.
 */
@Composable
public fun QwertyKeyboard(
    modifier: Modifier = Modifier,
    config: QwertyConfig = QwertyConfig(),
    triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    hapticFeedbackEnabled: Boolean = true,
    backspaceRepeatInitialDelayMs: Long = 400L,
    backspaceRepeatIntervalMs: Long = 55L,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    maxKeyboardWidth: Dp = Dp.Unspecified,
    onKeyEvent: (PosKeyEvent) -> Unit
) {
    val layout = remember(config) { QwertyLayoutFactory.create(config) }
    var pageId by rememberSaveable(layout.id) { mutableStateOf(layout.initialPageId) }
    var shiftState by rememberSaveable { mutableStateOf(ShiftState.OFF) }
    var lastShiftTapAt by remember { mutableStateOf<Long?>(null) }
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)
    val page = remember(layout, pageId) { layout.pageOrDefault(pageId) }

    fun updateShift(keyId: String, next: ShiftState) {
        if (next != shiftState) {
            shiftState = next
            currentOnKeyEvent(PosKeyEvent.ShiftChanged(keyId, next))
        }
    }

    KeyboardGridRenderer(
        page = page,
        theme = theme,
        triggerMode = triggerMode,
        hapticFeedbackEnabled = hapticFeedbackEnabled,
        repeatInitialDelayMs = backspaceRepeatInitialDelayMs,
        repeatIntervalMs = backspaceRepeatIntervalMs,
        shiftState = shiftState,
        isNumericStyle = false,
        keyboardHeight = keyboardHeight,
        maxKeyboardWidth = maxKeyboardWidth,
        modifier = modifier
    ) { key, action, _ ->
        when (action) {
            KeyAction.ToggleShift -> {
                val now = System.currentTimeMillis()
                val since = lastShiftTapAt?.let { now - it }
                lastShiftTapAt = now
                updateShift(key.id, ShiftTransitions.onShiftTap(shiftState, since))
            }
            KeyAction.LockCaps -> updateShift(key.id, ShiftTransitions.onLockCaps(shiftState))
            is KeyAction.SwitchPage -> {
                pageId = action.pageId
                currentOnKeyEvent(PosKeyEvent.PageChanged(key.id, action.pageId))
            }
            else -> {
                action.toPosKeyEvent(key.id)?.let(currentOnKeyEvent)
                if (action is KeyAction.InsertText || action == KeyAction.Space) {
                    updateShift(key.id, ShiftTransitions.afterCharacter(shiftState))
                }
            }
        }
    }
}
