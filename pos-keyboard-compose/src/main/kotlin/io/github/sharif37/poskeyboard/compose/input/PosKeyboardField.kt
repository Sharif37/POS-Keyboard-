// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.input

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import io.github.sharif37.poskeyboard.compose.controller.LocalPosKeyboardController
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardTarget
import io.github.sharif37.poskeyboard.compose.controller.TextFieldStateTarget
import io.github.sharif37.poskeyboard.compose.controller.TextFieldValueTarget
import io.github.sharif37.poskeyboard.compose.controller.rememberPosKeyboardController
import io.github.sharif37.poskeyboard.compose.ime.SuppressSoftKeyboard
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.sharif37.poskeyboard.core.config.DecimalConfig
import io.github.sharif37.poskeyboard.core.config.InputConstraints
import io.github.sharif37.poskeyboard.core.config.QwertyConfig
import io.github.sharif37.poskeyboard.core.input.DecimalValidator
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyboardLayout
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import kotlinx.coroutines.flow.collectLatest

/**
 * Text field wired to a [PosKeyboardController]: the Android system keyboard is suppressed
 * (unless [useSystemKeyboard]) while focus, caret and selection keep working.
 */
@Composable
public fun PosKeyboardField(
    state: TextFieldState,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    controller: PosKeyboardController? = LocalPosKeyboardController.current,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    useSystemKeyboard: Boolean = false,
    autoShowOnFocus: Boolean = true,
    autoHideOnSubmit: Boolean = true,
    constraints: InputConstraints = InputConstraints(),
    decimalConfig: DecimalConfig? = null,
    customLayout: KeyboardLayout? = null,
    textStyle: TextStyle = PosKeyboardDefaults.fieldTextStyle(),
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isMasked: Boolean = false,
    maskChar: Char = '•',
    onSubmit: (() -> Unit)? = null,
    onHardwareScan: ((String) -> Unit)? = null,
    hardwareInputConfig: HardwareInputConfig = HardwareInputConfig(),
    decorationBox: (@Composable (innerTextField: @Composable () -> Unit) -> Unit)? = null
) {
    val resolvedController = controller ?: rememberPosKeyboardController()
    val inputTransformation = remember(constraints, decimalConfig, keyboardType) {
        val decimal = decimalConfig ?: DecimalConfig().takeIf { keyboardType == KeyboardType.DECIMAL }
        val validator = decimal?.let(::DecimalValidator)
        InputTransformation {
            val candidate = asCharSequence().toString()
            val tooLong = constraints.maxLength?.let { candidate.length > it } == true
            val invalid = validator?.isValid(candidate) == false ||
                constraints.validator?.isValid(candidate) == false
            if (tooLong || invalid) revertAllChanges()
        }
    }
    val outputTransformation = remember(isMasked, maskChar) {
        if (isMasked) {
            OutputTransformation { replace(0, length, maskChar.toString().repeat(length)) }
        } else {
            null
        }
    }
    val decorator = remember(placeholder, leadingIcon, trailingIcon, decorationBox, state) {
        TextFieldDecorator { inner ->
            val content: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    leadingIcon?.invoke()
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.text.isEmpty()) placeholder?.invoke()
                        inner()
                    }
                    trailingIcon?.invoke()
                }
            }
            if (decorationBox != null) decorationBox(content) else content()
        }
    }

    SuppressSoftKeyboard(suppress = !useSystemKeyboard) {
        BasicTextField(
            state = state,
            modifier = modifier
                .posKeyboardTarget(
                    state = state,
                    keyboardType = keyboardType,
                    controller = resolvedController,
                    constraints = constraints,
                    decimalConfig = decimalConfig,
                    customLayout = customLayout,
                    autoShowOnFocus = autoShowOnFocus,
                    autoHideOnSubmit = autoHideOnSubmit,
                    onSubmit = onSubmit,
                    onHardwareScan = onHardwareScan,
                    useSystemKeyboard = useSystemKeyboard,
                    hardwareInputConfig = hardwareInputConfig,
                    isMasked = isMasked
                )
                .then(if (isMasked) Modifier.semantics { password() } else Modifier),
            enabled = enabled,
            readOnly = readOnly,
            inputTransformation = inputTransformation,
            textStyle = textStyle,
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(textStyle.color.takeIf { it != Color.Unspecified } ?: Color.Black),
            outputTransformation = outputTransformation,
            decorator = decorator
        )
    }
}

/**
 * Convenience overload using `value` / `onValueChange` instead of [TextFieldState].
 */
@Composable
public fun PosKeyboardField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    controller: PosKeyboardController? = LocalPosKeyboardController.current,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    useSystemKeyboard: Boolean = false,
    autoShowOnFocus: Boolean = true,
    autoHideOnSubmit: Boolean = true,
    constraints: InputConstraints = InputConstraints(),
    decimalConfig: DecimalConfig? = null,
    customLayout: KeyboardLayout? = null,
    textStyle: TextStyle = PosKeyboardDefaults.fieldTextStyle(),
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isMasked: Boolean = false,
    maskChar: Char = '•',
    onSubmit: (() -> Unit)? = null,
    onHardwareScan: ((String) -> Unit)? = null,
    hardwareInputConfig: HardwareInputConfig = HardwareInputConfig(),
    decorationBox: (@Composable (innerTextField: @Composable () -> Unit) -> Unit)? = null
) {
    val state = rememberTextFieldState(initialText = value, initialSelection = TextRange(value.length))
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)

    // External -> internal (keep caret when only text differs).
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.edit {
                replace(0, length, value)
                selection = TextRange(minOf(selection.end, length))
            }
        }
    }
    // Internal -> external.
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) currentOnValueChange(text)
        }
    }

    PosKeyboardField(
        state = state,
        keyboardType = keyboardType,
        modifier = modifier,
        controller = controller,
        enabled = enabled,
        readOnly = readOnly,
        useSystemKeyboard = useSystemKeyboard,
        autoShowOnFocus = autoShowOnFocus,
        autoHideOnSubmit = autoHideOnSubmit,
        constraints = constraints,
        decimalConfig = decimalConfig,
        customLayout = customLayout,
        textStyle = textStyle,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isMasked = isMasked,
        maskChar = maskChar,
        onSubmit = onSubmit,
        onHardwareScan = onHardwareScan,
        hardwareInputConfig = hardwareInputConfig,
        decorationBox = decorationBox
    )
}

/**
 * Turns any existing text field backed by [state] (for example a Material 3 `OutlinedTextField`)
 * into a keyboard target. The system keyboard is suppressed by the surrounding keyboard host.
 *
 * [qwertyConfig] sets per-field QWERTY rules, such as the email variant or a submit key that inserts
 * a line break in a multi-line field.
 */
public fun Modifier.posKeyboardTarget(
    state: TextFieldState,
    keyboardType: KeyboardType,
    controller: PosKeyboardController? = null,
    constraints: InputConstraints = InputConstraints(),
    decimalConfig: DecimalConfig? = null,
    customLayout: KeyboardLayout? = null,
    autoShowOnFocus: Boolean = true,
    autoHideOnSubmit: Boolean = true,
    onSubmit: (() -> Unit)? = null,
    onHardwareScan: ((String) -> Unit)? = null,
    useSystemKeyboard: Boolean = false,
    hardwareInputConfig: HardwareInputConfig = HardwareInputConfig(),
    isMasked: Boolean = false,
    qwertyConfig: QwertyConfig? = null
): Modifier = composed {
    val resolved = resolveController(controller)
    val currentSubmit by rememberUpdatedState(onSubmit)
    val target = remember(
        state, keyboardType, constraints, decimalConfig, customLayout, qwertyConfig,
        autoShowOnFocus, autoHideOnSubmit, useSystemKeyboard, isMasked
    ) {
        TextFieldStateTarget(
            state = state,
            keyboardType = keyboardType,
            constraints = constraints,
            decimalConfig = decimalConfig,
            customLayout = customLayout,
            autoShowOnFocus = autoShowOnFocus,
            autoHideOnSubmit = autoHideOnSubmit,
            useSystemKeyboard = useSystemKeyboard,
            isMasked = isMasked,
            submitCallback = { currentSubmit?.invoke() },
            qwertyConfig = qwertyConfig
        )
    }
    keyboardTargetNode(resolved, target, onHardwareScan, hardwareInputConfig)
}

/**
 * Turns an existing text field driven by [value] / [onValueChange] (for example
 * `BasicTextField(value: TextFieldValue, …)`, which supports a `VisualTransformation`) into a keyboard
 * target. Keys edit at the field's caret and selection. The system keyboard is suppressed by the
 * surrounding keyboard host.
 *
 * The field stays the owner of the text: whatever [onValueChange] accepts (or sanitizes) is what the
 * next key press edits.
 */
public fun Modifier.posKeyboardTarget(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    keyboardType: KeyboardType,
    controller: PosKeyboardController? = null,
    constraints: InputConstraints = InputConstraints(),
    decimalConfig: DecimalConfig? = null,
    customLayout: KeyboardLayout? = null,
    qwertyConfig: QwertyConfig? = null,
    autoShowOnFocus: Boolean = true,
    autoHideOnSubmit: Boolean = true,
    onSubmit: (() -> Unit)? = null,
    onHardwareScan: ((String) -> Unit)? = null,
    useSystemKeyboard: Boolean = false,
    hardwareInputConfig: HardwareInputConfig = HardwareInputConfig(),
    isMasked: Boolean = false
): Modifier = composed {
    val resolved = resolveController(controller)
    val currentSubmit by rememberUpdatedState(onSubmit)
    val target = remember(
        keyboardType, constraints, decimalConfig, customLayout, qwertyConfig,
        autoShowOnFocus, autoHideOnSubmit, useSystemKeyboard, isMasked
    ) {
        TextFieldValueTarget(
            value = value,
            onValueChange = onValueChange,
            keyboardType = keyboardType,
            constraints = constraints,
            decimalConfig = decimalConfig,
            customLayout = customLayout,
            qwertyConfig = qwertyConfig,
            autoShowOnFocus = autoShowOnFocus,
            autoHideOnSubmit = autoHideOnSubmit,
            useSystemKeyboard = useSystemKeyboard,
            isMasked = isMasked,
            submitCallback = { currentSubmit?.invoke() }
        )
    }
    target.value = value
    target.onValueChange = onValueChange
    LaunchedEffect(target) {
        snapshotFlow { target.commitCount }.collectLatest {
            // Two frames give the field a chance to recompose with the accepted value.
            withFrameNanos { }
            withFrameNanos { }
            target.clearPending()
        }
    }
    keyboardTargetNode(resolved, target, onHardwareScan, hardwareInputConfig)
}

@Composable
private fun resolveController(controller: PosKeyboardController?): PosKeyboardController = controller ?: LocalPosKeyboardController.current
    ?: error("posKeyboardTarget requires a PosKeyboardController (pass one or wrap in a keyboard host).")

@Composable
private fun keyboardTargetNode(
    resolved: PosKeyboardController,
    target: PosKeyboardTarget,
    onHardwareScan: ((String) -> Unit)?,
    hardwareInputConfig: HardwareInputConfig
): Modifier {
    val currentScan by rememberUpdatedState(onHardwareScan)
    val systemKeyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    DisposableEffect(resolved, target, focused) {
        // Read once: when a focused field leaves composition, focus is cleared before onDispose runs.
        val attached = focused
        if (attached) {
            resolved.attachTarget(target)
            if (!target.useSystemKeyboard) systemKeyboard?.hide()
        }
        onDispose { if (attached) resolved.detachTarget(target) }
    }
    return Modifier
        .hardwareInputBridge(
            config = hardwareInputConfig,
            onHardwareScan = { code -> currentScan?.invoke(code) ?: resolved.dispatchAction(KeyAction.Submit, "hardware") },
            onSubmit = { resolved.dispatchAction(KeyAction.Submit, "hardware") }
        )
        .onFocusChanged { focused = it.isFocused }
        .pointerInput(resolved, target) {
            // Re-show the in-app keyboard when an already-focused field is tapped again.
            awaitPointerEventScopeObserveDown {
                if (focused && target.autoShowOnFocus && !target.useSystemKeyboard) {
                    resolved.show(target.keyboardType, target.customLayout)
                }
            }
        }
}

private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.awaitPointerEventScopeObserveDown(onDown: () -> Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Press) onDown()
        }
    }
}
