// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.controller

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import io.github.sharif37.poskeyboard.compose.ui.internal.toPosKeyEvent
import io.github.sharif37.poskeyboard.core.config.KeyboardConfig
import io.github.sharif37.poskeyboard.core.event.PosKeyEvent
import io.github.sharif37.poskeyboard.core.input.InputProcessor
import io.github.sharif37.poskeyboard.core.input.TextEditResult
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyboardLayout
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import io.github.sharif37.poskeyboard.core.state.KeyboardState
import io.github.sharif37.poskeyboard.core.state.ShiftState
import io.github.sharif37.poskeyboard.core.state.ShiftTransitions
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Central state holder for the in-app keyboard: visibility, active type, shift/page state and the
 * currently focused [PosKeyboardTarget]. Key actions are applied to the active target.
 */
@Stable
public class PosKeyboardController(
    initialType: KeyboardType = KeyboardType.NUMERIC,
    initialVisible: Boolean = false,
    initialConfig: KeyboardConfig = KeyboardConfig(),
    initialCustomLayout: KeyboardLayout? = null,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val _state = mutableStateOf(
        KeyboardState(isVisible = initialVisible, keyboardType = initialType)
    )
    private var lastShiftTapAt: Long? = null
    private val _events = MutableSharedFlow<PosKeyEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** Observable keyboard state. */
    public val state: State<KeyboardState> get() = _state

    /** Every [PosKeyEvent] produced by [dispatchAction] (used by hosts for `onKeyEvent`). */
    public val events: SharedFlow<PosKeyEvent> get() = _events

    /** Current keyboard configuration. */
    public var config: KeyboardConfig by mutableStateOf(initialConfig)
        private set

    /** Layout used for [KeyboardType.CUSTOM]. */
    public var customLayout: KeyboardLayout? by mutableStateOf(initialCustomLayout)
        private set

    /** The focused target receiving key actions, if any. */
    public var activeTarget: PosKeyboardTarget? by mutableStateOf(null)
        private set

    /**
     * Where the docked keyboard is drawn, in window coordinates, or `null` while it is not on screen.
     * Read it through `Modifier.posKeyboardPadding()` to keep content clear of an overlaid keyboard.
     */
    public var keyboardBounds: Rect? by mutableStateOf(null)
        internal set

    /** Whether the keyboard is visible. */
    public val isVisible: Boolean get() = _state.value.isVisible

    /** Currently active keyboard type. */
    public val currentType: KeyboardType get() = _state.value.keyboardType

    /** Current Shift / Caps Lock state. */
    public val shiftState: ShiftState get() = _state.value.shiftState

    /** Id of the active layout page, or `null` for the default page. */
    public val activePageId: String? get() = _state.value.activePageId

    /** `true` while the focused target opted into the Android system keyboard. */
    public val systemKeyboardRequested: Boolean get() = activeTarget?.useSystemKeyboard == true

    /** Shows the keyboard, optionally switching to [type] (and [customLayout] for custom keyboards). */
    public fun show(type: KeyboardType = currentType, customLayout: KeyboardLayout? = this.customLayout) {
        this.customLayout = customLayout
        _state.value = _state.value.copy(
            isVisible = true,
            keyboardType = type,
            activePageId = if (type == _state.value.keyboardType) _state.value.activePageId else null
        )
    }

    /** Hides the keyboard. */
    public fun hide() {
        _state.value = _state.value.copy(isVisible = false)
    }

    /** Hides the keyboard if [type] is showing, otherwise shows [type]. */
    public fun toggle(type: KeyboardType = currentType) {
        if (isVisible && currentType == type) hide() else show(type)
    }

    /** Switches the active keyboard [type] (resetting page and, if configured, Shift). */
    public fun switchType(type: KeyboardType, customLayout: KeyboardLayout? = null) {
        if (customLayout != null || type != KeyboardType.CUSTOM) this.customLayout = customLayout ?: this.customLayout
        val changed = type != currentType
        _state.value = _state.value.copy(
            keyboardType = type,
            activePageId = if (changed) null else _state.value.activePageId,
            shiftState = if (changed && config.qwerty.resetShiftOnFieldChange) ShiftState.OFF else shiftState
        )
    }

    internal fun restoreUiState(shift: ShiftState, pageId: String?) {
        _state.value = _state.value.copy(shiftState = shift, activePageId = pageId)
    }

    /** Replaces the keyboard [config]. */
    public fun updateConfig(config: KeyboardConfig) {
        this.config = config
    }

    /** Registers [target] as the focused field and shows/hides the in-app keyboard accordingly. */
    public fun attachTarget(target: PosKeyboardTarget) {
        val previous = activeTarget
        activeTarget = target
        val typeChanged = target.keyboardType != currentType
        switchType(target.keyboardType, target.customLayout)
        if (previous !== target && !typeChanged && config.qwerty.resetShiftOnFieldChange) {
            _state.value = _state.value.copy(shiftState = ShiftState.OFF)
        }
        if (target.useSystemKeyboard) {
            hide()
        } else if (target.autoShowOnFocus) {
            show(target.keyboardType, target.customLayout)
        }
    }

    /** Unregisters [target] (focus lost). Hides the keyboard if it was auto-shown. */
    public fun detachTarget(target: PosKeyboardTarget) {
        if (activeTarget === target) {
            activeTarget = null
            if (target.autoShowOnFocus) hide()
        }
    }

    /** Applies [action] as if the matching key was pressed. */
    public fun dispatchAction(action: KeyAction, keyId: String = "programmatic") {
        when (action) {
            is KeyAction.InsertText, KeyAction.Space, KeyAction.Backspace, KeyAction.Clear -> applyEdit(action)
            KeyAction.Submit -> {
                val target = activeTarget
                if (target != null && insertsNewlineOnSubmit(target)) {
                    applyEdit(KeyAction.InsertText("\n"))
                } else {
                    target?.onSubmit()
                    if (target?.autoHideOnSubmit == true) hide()
                }
            }
            KeyAction.ToggleShift -> {
                val now = clock()
                val since = lastShiftTapAt?.let { now - it }
                lastShiftTapAt = now
                setShift(ShiftTransitions.onShiftTap(shiftState, since))
            }
            KeyAction.LockCaps -> setShift(ShiftTransitions.onLockCaps(shiftState))
            is KeyAction.SwitchPage -> _state.value = _state.value.copy(activePageId = action.pageId)
            is KeyAction.SwitchKeyboardType -> show(action.targetType)
            KeyAction.HideKeyboard -> hide()
            is KeyAction.Custom, KeyAction.None -> Unit
        }
        action.toPosKeyEvent(keyId, shiftState)?.let { _events.tryEmit(it) }
    }

    private fun insertsNewlineOnSubmit(target: PosKeyboardTarget): Boolean =
        target.keyboardType == KeyboardType.QWERTY && (target.qwertyConfig ?: config.qwerty).submitInsertsNewline

    private fun setShift(next: ShiftState) {
        _state.value = _state.value.copy(shiftState = next)
    }

    private fun applyEdit(action: KeyAction) {
        val target = activeTarget ?: return
        val decimal = target.decimalConfig
            ?: if (target.keyboardType == KeyboardType.DECIMAL) config.decimal else null
        val result = InputProcessor(target.constraints).apply(target.snapshot(), action, decimal)
        if (result is TextEditResult.Updated) {
            target.commit(result.text, result.cursorPosition)
            if (action is KeyAction.InsertText || action == KeyAction.Space) {
                setShift(ShiftTransitions.afterCharacter(shiftState))
            }
        }
    }
}

/**
 * Remembers a [PosKeyboardController] across recompositions **and** configuration changes
 * (keyboard type, shift state and active page survive; visibility resets because focus is lost on
 * recreation).
 */
@Composable
public fun rememberPosKeyboardController(
    initialType: KeyboardType = KeyboardType.NUMERIC,
    initialVisible: Boolean = false,
    config: KeyboardConfig = KeyboardConfig(),
    customLayout: KeyboardLayout? = null
): PosKeyboardController = rememberSaveable(
    saver = listSaver(
        save = { c -> listOf(c.currentType.name, c.shiftState.name, c.activePageId.orEmpty()) },
        restore = { saved ->
            PosKeyboardController(KeyboardType.valueOf(saved[0]), false, config, customLayout).also {
                it.restoreUiState(ShiftState.valueOf(saved[1]), saved[2].ifEmpty { null })
            }
        }
    )
) {
    PosKeyboardController(initialType, initialVisible, config, customLayout)
}

/** Controller provided by the nearest keyboard host, or `null`. */
public val LocalPosKeyboardController: androidx.compose.runtime.ProvidableCompositionLocal<PosKeyboardController?> =
    staticCompositionLocalOf { null }
