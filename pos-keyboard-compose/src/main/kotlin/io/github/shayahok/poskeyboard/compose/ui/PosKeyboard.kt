// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.shayahok.poskeyboard.compose.controller.PosKeyboardController
import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.shayahok.poskeyboard.compose.ui.internal.KeyboardGridRenderer
import io.github.shayahok.poskeyboard.compose.ui.internal.toPosKeyEvent
import io.github.shayahok.poskeyboard.core.config.KeyboardConfig
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.layout.DecimalLayoutFactory
import io.github.shayahok.poskeyboard.core.layout.NumericLayoutFactory
import io.github.shayahok.poskeyboard.core.layout.QwertyLayoutFactory
import io.github.shayahok.poskeyboard.core.model.KeyDefinition
import io.github.shayahok.poskeyboard.core.model.KeyboardLayout
import io.github.shayahok.poskeyboard.core.model.KeyboardType

/**
 * Unified keyboard dispatcher.
 *
 * * With a [controller]: renders whatever the controller currently wants ([PosKeyboardController.currentType],
 *   shift state, active page, active field's decimal rules), applies key actions to the focused field
 *   and keeps shift/page state. [type] and [config] are only used when no controller is given.
 * * Without a controller: renders the keyboard for [type] and reports interactions via [onKeyEvent].
 *
 * [onKeyEvent] is invoked in both modes.
 */
@Composable
public fun PosKeyboard(
    type: KeyboardType,
    modifier: Modifier = Modifier,
    controller: PosKeyboardController? = null,
    config: KeyboardConfig = KeyboardConfig(),
    customLayout: KeyboardLayout? = null,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    maxKeyboardWidth: Dp = Dp.Unspecified,
    keyContent: (@Composable (KeyDefinition, KeyVisualState, defaultContent: @Composable () -> Unit) -> Unit)? = null,
    onKeyEvent: (PosKeyEvent) -> Unit = {}
) {
    if (controller == null) {
        StandaloneKeyboard(type, modifier, config, customLayout, theme, keyboardHeight, maxKeyboardWidth, keyContent, onKeyEvent)
        return
    }
    val state by controller.state
    val cfg = controller.config
    val target = controller.activeTarget
    val activeType = state.keyboardType
    val layout = when (activeType) {
        KeyboardType.NUMERIC -> remember(cfg.numeric) { NumericLayoutFactory.create(cfg.numeric) }
        KeyboardType.DECIMAL -> {
            val decimal = target?.decimalConfig ?: cfg.decimal
            remember(decimal) { DecimalLayoutFactory.create(decimal) }
        }
        KeyboardType.QWERTY -> remember(cfg.qwerty) { QwertyLayoutFactory.create(cfg.qwerty) }
        KeyboardType.CUSTOM -> controller.customLayout ?: customLayout
            ?: remember { NumericLayoutFactory.create() }
    }
    val page = remember(layout, state.activePageId) { layout.pageOrDefault(state.activePageId) }

    KeyboardGridRenderer(
        page = page,
        theme = theme,
        triggerMode = cfg.triggerMode,
        hapticFeedbackEnabled = cfg.hapticFeedbackEnabled,
        repeatInitialDelayMs = cfg.backspaceRepeatInitialDelayMs,
        repeatIntervalMs = cfg.backspaceRepeatIntervalMs,
        shiftState = state.shiftState,
        isNumericStyle = activeType != KeyboardType.QWERTY,
        keyboardHeight = keyboardHeight,
        maxKeyboardWidth = maxKeyboardWidth,
        modifier = modifier,
        keyContent = keyContent,
        maskCharacterAnnouncements = target?.isMasked == true
    ) { key, action, _ ->
        controller.dispatchAction(action, key.id)
        action.toPosKeyEvent(key.id, controller.shiftState)?.let(onKeyEvent)
    }
}

@Composable
private fun StandaloneKeyboard(
    type: KeyboardType,
    modifier: Modifier,
    config: KeyboardConfig,
    customLayout: KeyboardLayout?,
    theme: PosKeyboardTheme,
    keyboardHeight: Dp,
    maxKeyboardWidth: Dp,
    keyContent: (@Composable (KeyDefinition, KeyVisualState, defaultContent: @Composable () -> Unit) -> Unit)?,
    onKeyEvent: (PosKeyEvent) -> Unit
) {
    when (type) {
        KeyboardType.NUMERIC -> NumericKeyboard(
            modifier, config.numeric, config.triggerMode, config.hapticFeedbackEnabled,
            config.backspaceRepeatInitialDelayMs, config.backspaceRepeatIntervalMs,
            theme, keyboardHeight, maxKeyboardWidth, onKeyEvent
        )
        KeyboardType.DECIMAL -> DecimalKeyboard(
            modifier, config.decimal, config.triggerMode, config.hapticFeedbackEnabled,
            config.backspaceRepeatInitialDelayMs, config.backspaceRepeatIntervalMs,
            theme, keyboardHeight, maxKeyboardWidth, onKeyEvent
        )
        KeyboardType.QWERTY -> QwertyKeyboard(
            modifier, config.qwerty, config.triggerMode, config.hapticFeedbackEnabled,
            config.backspaceRepeatInitialDelayMs, config.backspaceRepeatIntervalMs,
            theme, keyboardHeight, maxKeyboardWidth, onKeyEvent
        )
        KeyboardType.CUSTOM -> {
            require(customLayout != null) { "KeyboardType.CUSTOM requires a customLayout." }
            // Public CustomKeyboard is introduced with the layout DSL; reuse the renderer here.
            StandaloneCustom(customLayout, modifier, config, theme, keyboardHeight, maxKeyboardWidth, keyContent, onKeyEvent)
        }
    }
}

@Composable
private fun StandaloneCustom(
    layout: KeyboardLayout,
    modifier: Modifier,
    config: KeyboardConfig,
    theme: PosKeyboardTheme,
    keyboardHeight: Dp,
    maxKeyboardWidth: Dp,
    keyContent: (@Composable (KeyDefinition, KeyVisualState, defaultContent: @Composable () -> Unit) -> Unit)?,
    onKeyEvent: (PosKeyEvent) -> Unit
) {
    androidx.compose.runtime.key(layout) {
        var pageId by rememberSaveable { mutableStateOf(layout.initialPageId) }
        KeyboardGridRenderer(
            page = layout.pageOrDefault(pageId),
            theme = theme,
            triggerMode = config.triggerMode,
            hapticFeedbackEnabled = config.hapticFeedbackEnabled,
            repeatInitialDelayMs = config.backspaceRepeatInitialDelayMs,
            repeatIntervalMs = config.backspaceRepeatIntervalMs,
            shiftState = io.github.shayahok.poskeyboard.core.state.ShiftState.OFF,
            isNumericStyle = true,
            keyboardHeight = keyboardHeight,
            maxKeyboardWidth = maxKeyboardWidth,
            modifier = modifier,
            keyContent = keyContent
        ) { key, action, _ ->
            if (action is io.github.shayahok.poskeyboard.core.model.KeyAction.SwitchPage) pageId = action.pageId
            action.toPosKeyEvent(key.id)?.let(onKeyEvent)
        }
    }
}
