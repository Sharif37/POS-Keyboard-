// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui.internal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.shayahok.poskeyboard.compose.ui.KeyVisualState
import io.github.shayahok.poskeyboard.core.config.KeyTriggerMode
import io.github.shayahok.poskeyboard.core.model.KeyAction
import io.github.shayahok.poskeyboard.core.model.KeyDefinition
import io.github.shayahok.poskeyboard.core.model.KeyRole
import io.github.shayahok.poskeyboard.core.state.ShiftState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
@Suppress("CyclomaticComplexMethod", "LongMethod", "ComplexCondition")
internal fun PosKeyButton(
    key: KeyDefinition,
    theme: PosKeyboardTheme,
    triggerMode: KeyTriggerMode,
    hapticFeedbackEnabled: Boolean,
    repeatInitialDelayMs: Long,
    repeatIntervalMs: Long,
    shiftState: ShiftState,
    isNumericStyle: Boolean,
    modifier: Modifier = Modifier,
    keyContent: (@Composable (KeyDefinition, KeyVisualState, defaultContent: @Composable () -> Unit) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    maskCharacterAnnouncements: Boolean = false,
    onTrigger: () -> Unit
) {
    var isPressed by remember(key.id) { mutableStateOf(false) }
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val isShifted = shiftState != ShiftState.OFF
    val isToggled = key.role == KeyRole.SHIFT && isShifted
    val visualState = KeyVisualState(
        isPressed = isPressed,
        isToggled = isToggled,
        isEnabled = key.isEnabled
    )

    val backgroundColor = resolveKeyBackgroundColor(
        role = key.role,
        isEnabled = key.isEnabled,
        isPressed = isPressed,
        isToggled = isToggled,
        theme = theme
    )
    val contentColor = resolveKeyContentColor(
        role = key.role,
        isEnabled = key.isEnabled,
        isToggled = isToggled,
        theme = theme
    )
    val label = key.resolveLabel(shifted = isShifted)
    val semanticLabel = key.contentDescription ?: label

    val pointerModifier = if (key.isEnabled) {
        Modifier.pointerInput(
            key.id,
            triggerMode,
            key.repeatable,
            repeatInitialDelayMs,
            repeatIntervalMs
        ) {
            val activePointers = mutableSetOf<PointerId>()
            var repeatJob: Job? = null
            var longClickJob: Job? = null
            var didRepeatOrLongClick = false

            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val boundsWidth = size.width.toFloat()
                    val boundsHeight = size.height.toFloat()

                    when (event.type) {
                        PointerEventType.Press -> {
                            val wasEmpty = activePointers.isEmpty()
                            event.changes.forEach { change ->
                                if (change.pressed) {
                                    activePointers.add(change.id)
                                }
                            }
                            if (wasEmpty && activePointers.isNotEmpty()) {
                                isPressed = true
                                didRepeatOrLongClick = false
                                if (currentHapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (triggerMode == KeyTriggerMode.ON_PRESS) {
                                    currentOnTrigger()
                                }
                                if (key.repeatable) {
                                    repeatJob?.cancel()
                                    repeatJob = coroutineScope.launch {
                                        delay(repeatInitialDelayMs)
                                        while (isActive && isPressed) {
                                            didRepeatOrLongClick = true
                                            currentOnTrigger()
                                            delay(repeatIntervalMs)
                                        }
                                    }
                                } else if (currentOnLongClick != null) {
                                    longClickJob?.cancel()
                                    longClickJob = coroutineScope.launch {
                                        delay(repeatInitialDelayMs)
                                        if (isActive && isPressed) {
                                            didRepeatOrLongClick = true
                                            currentOnLongClick?.invoke()
                                        }
                                    }
                                }
                            }
                        }

                        PointerEventType.Move -> {
                            val anyInside = event.changes.any { change ->
                                change.pressed &&
                                    change.position.x in 0f..boundsWidth &&
                                    change.position.y in 0f..boundsHeight
                            }
                            if (!anyInside) {
                                isPressed = false
                                repeatJob?.cancel()
                                longClickJob?.cancel()
                            }
                        }

                        PointerEventType.Release -> {
                            var releasedInside = false
                            event.changes.forEach { change ->
                                if (!change.pressed) {
                                    activePointers.remove(change.id)
                                    if (change.position.x in 0f..boundsWidth &&
                                        change.position.y in 0f..boundsHeight
                                    ) {
                                        releasedInside = true
                                    }
                                }
                            }
                            if (activePointers.isEmpty()) {
                                repeatJob?.cancel()
                                longClickJob?.cancel()
                                if (isPressed &&
                                    triggerMode == KeyTriggerMode.ON_RELEASE &&
                                    releasedInside &&
                                    !didRepeatOrLongClick
                                ) {
                                    currentOnTrigger()
                                }
                                isPressed = false
                            }
                        }

                        PointerEventType.Exit -> {
                            activePointers.clear()
                            repeatJob?.cancel()
                            longClickJob?.cancel()
                            isPressed = false
                        }

                        else -> Unit
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val semanticsModifier = Modifier.semantics(mergeDescendants = true) {
        role = Role.Button
        if (semanticLabel.isNotBlank()) {
            contentDescription = semanticLabel
        }
        if (key.role == KeyRole.SHIFT) {
            stateDescription = when (shiftState) {
                ShiftState.OFF -> "Off"
                ShiftState.SHIFT_ONCE -> "Shift enabled"
                ShiftState.CAPS_LOCK -> "Caps lock enabled"
            }
        }
        if (!key.isEnabled) {
            disabled()
        } else {
            onClick(
                label = if (maskCharacterAnnouncements && key.role == KeyRole.CHARACTER) "Enter character" else semanticLabel
            ) {
                currentOnTrigger()
                true
            }
        }
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .shadow(
                elevation = if (isPressed || !key.isEnabled) 0.dp else theme.dimensions.keyElevation,
                shape = theme.shapes.keyShape,
                clip = false
            )
            .clip(theme.shapes.keyShape)
            .background(backgroundColor)
            .then(pointerModifier)
            .then(semanticsModifier)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val defaultContent: @Composable () -> Unit = {
            DefaultKeyContent(
                key = key,
                label = label,
                contentColor = contentColor,
                shiftState = shiftState,
                isNumericStyle = isNumericStyle,
                theme = theme
            )
        }
        if (keyContent != null) {
            keyContent(key, visualState, defaultContent)
        } else {
            defaultContent()
        }
    }
}

@Composable
private fun DefaultKeyContent(
    key: KeyDefinition,
    label: String,
    contentColor: Color,
    shiftState: ShiftState,
    isNumericStyle: Boolean,
    theme: PosKeyboardTheme
) {
    val icon: ImageVector? = when (key.role) {
        KeyRole.BACKSPACE -> theme.icons.backspace
        KeyRole.SHIFT -> if (shiftState == ShiftState.CAPS_LOCK) theme.icons.capsLock else theme.icons.shift
        KeyRole.HIDE_KEYBOARD -> theme.icons.hideKeyboard
        else -> null
    }

    if (icon != null) {
        Image(
            painter = rememberVectorPainter(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(contentColor),
            modifier = Modifier.size(24.dp)
        )
    } else {
        val baseStyle = resolveKeyTextStyle(key.role, isNumericStyle, theme)
        val mergedStyle: TextStyle = baseStyle.copy(color = contentColor)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            if (key.secondaryLabel != null) {
                BasicText(
                    text = key.secondaryLabel.orEmpty(),
                    style = theme.typography.secondaryLabel.copy(color = contentColor.copy(alpha = 0.7f)),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            BasicText(
                text = label,
                style = mergedStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun resolveKeyBackgroundColor(
    role: KeyRole,
    isEnabled: Boolean,
    isPressed: Boolean,
    isToggled: Boolean,
    theme: PosKeyboardTheme
): Color {
    if (!isEnabled) return theme.colors.disabledKeyBackground
    if (isToggled) return theme.colors.shiftActiveBackground
    return when (role) {
        KeyRole.CHARACTER, KeyRole.SPACE -> {
            if (isPressed) {
                theme.colors.characterKeyPressedBackground
            } else {
                theme.colors.characterKeyBackground
            }
        }
        KeyRole.SUBMIT -> {
            if (isPressed) {
                theme.colors.submitKeyPressedBackground
            } else {
                theme.colors.submitKeyBackground
            }
        }
        KeyRole.CLEAR -> {
            if (isPressed) {
                theme.colors.clearKeyPressedBackground
            } else {
                theme.colors.clearKeyBackground
            }
        }
        KeyRole.BACKSPACE,
        KeyRole.SHIFT,
        KeyRole.MODE_SWITCH,
        KeyRole.HIDE_KEYBOARD,
        KeyRole.CUSTOM,
        KeyRole.SPACER -> {
            if (isPressed) {
                theme.colors.functionKeyPressedBackground
            } else {
                theme.colors.functionKeyBackground
            }
        }
    }
}

private fun resolveKeyContentColor(role: KeyRole, isEnabled: Boolean, isToggled: Boolean, theme: PosKeyboardTheme): Color {
    if (!isEnabled) return theme.colors.disabledKeyContent
    if (isToggled) return theme.colors.shiftActiveContent
    return when (role) {
        KeyRole.CHARACTER, KeyRole.SPACE -> theme.colors.characterKeyContent
        KeyRole.SUBMIT -> theme.colors.submitKeyContent
        KeyRole.CLEAR -> theme.colors.clearKeyContent
        KeyRole.BACKSPACE,
        KeyRole.SHIFT,
        KeyRole.MODE_SWITCH,
        KeyRole.HIDE_KEYBOARD,
        KeyRole.CUSTOM,
        KeyRole.SPACER -> theme.colors.functionKeyContent
    }
}

private fun resolveKeyTextStyle(role: KeyRole, isNumericStyle: Boolean, theme: PosKeyboardTheme): TextStyle = when (role) {
    KeyRole.CHARACTER -> if (isNumericStyle) theme.typography.numericKey else theme.typography.characterKey
    KeyRole.SUBMIT -> theme.typography.submitKey
    KeyRole.SPACE,
    KeyRole.BACKSPACE,
    KeyRole.CLEAR,
    KeyRole.SHIFT,
    KeyRole.MODE_SWITCH,
    KeyRole.HIDE_KEYBOARD,
    KeyRole.CUSTOM,
    KeyRole.SPACER -> theme.typography.functionKey
}

internal fun KeyAction.toPosKeyEvent(
    keyId: String,
    nextShiftState: ShiftState? = null
): io.github.shayahok.poskeyboard.core.event.PosKeyEvent? = when (this) {
    is KeyAction.InsertText -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.CharacterInput(keyId, text)
    KeyAction.Space -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.CharacterInput(keyId, " ")
    KeyAction.Backspace -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.Backspace(keyId)
    KeyAction.Clear -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.Clear(keyId)
    KeyAction.Submit -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.Submit(keyId)
    KeyAction.ToggleShift, KeyAction.LockCaps -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.ShiftChanged(
        keyId = keyId,
        shiftState = nextShiftState ?: ShiftState.OFF
    )
    is KeyAction.SwitchPage -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.PageChanged(keyId, pageId)
    is KeyAction.SwitchKeyboardType -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.KeyboardTypeSwitchRequested(
        keyId = keyId,
        targetType = targetType
    )
    KeyAction.HideKeyboard -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.HideRequested(keyId)
    is KeyAction.Custom -> io.github.shayahok.poskeyboard.core.event.PosKeyEvent.CustomAction(
        keyId = keyId,
        actionId = actionId,
        payload = payload
    )
    KeyAction.None -> null
}
