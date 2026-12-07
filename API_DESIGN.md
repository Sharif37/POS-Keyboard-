# Public API Design: POSKeyBoard

This document specifies the public Kotlin and Jetpack Compose APIs for **`pos-keyboard-core`** and **`pos-keyboard-compose`**. All public APIs will be compiled with `kotlin { explicitApi() }` and tracked via `kotlinx-binary-compatibility-validator`.

---

## 1. API Design Philosophy

1. **Progressive Disclosure:**
   - **5-Line Quick Start:** Wrap screen in `PosKeyboardHost` and use `PosKeyboardField`.
   - **Existing Field Integration:** Attach `Modifier.posKeyboardTarget(controller, KeyboardType.DECIMAL)` to any Compose `BasicTextField` or Material 3 `OutlinedTextField`.
   - **Standalone / Event-Driven:** Render `PosKeyboard(type = ...)` or `NumericKeyboard(...)` directly and observe `onKeyEvent: (PosKeyEvent) -> Unit`.
2. **Modern Compose State First, Legacy Ergonomic Second:**
   - Primary text API uses Compose's `TextFieldState` (`androidx.compose.foundation.text.input.TextFieldState`).
   - Convenience overloads support `value: String` + `onValueChange: (String) -> Unit` for teams not yet migrated to `TextFieldState`.
3. **Unopinionated Styling with Sensible POS Defaults:**
   - `PosKeyboardTheme` follows Compose's `Defaults` + `CompositionLocal` idiom without requiring `MaterialTheme`.
4. **Predictable Naming:** Clear prefixes (`PosKeyboard*`) avoid collisions with `androidx.compose.ui.input.key.KeyEvent` or `androidx.compose.foundation.text.KeyboardOptions`.

---

## 2. `pos-keyboard-core` Public API

### 2.1 Keyboard Types & Actions

```kotlin
package io.github.sharif37.poskeyboard.core.model

public enum class KeyboardType {
    NUMERIC,
    DECIMAL,
    QWERTY,
    CUSTOM
}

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

public sealed interface KeyAction {
    public data class InsertText(public val text: String) : KeyAction
    public data object Backspace : KeyAction
    public data object Clear : KeyAction
    public data object Submit : KeyAction
    public data object Space : KeyAction
    public data object ToggleShift : KeyAction
    public data object LockCaps : KeyAction
    public data class SwitchPage(public val pageId: String) : KeyAction
    public data class SwitchKeyboardType(public val targetType: KeyboardType) : KeyAction
    public data object HideKeyboard : KeyAction
    public data class Custom(
        public val actionId: String,
        public val payload: String? = null
    ) : KeyAction
    public data object None : KeyAction
}
```

### 2.2 Key & Layout Models

```kotlin
package io.github.sharif37.poskeyboard.core.model

public data class KeyDefinition(
    public val id: String,
    public val primaryLabel: String,
    public val action: KeyAction,
    public val role: KeyRole = KeyRole.CHARACTER,
    public val shiftedLabel: String? = null,
    public val shiftedAction: KeyAction? = null,
    public val secondaryLabel: String? = null,
    public val weight: Float = 1f,
    public val isVisible: Boolean = true,
    public val isEnabled: Boolean = true,
    public val repeatable: Boolean = (role == KeyRole.BACKSPACE),
    public val contentDescription: String? = null
)

public data class KeyboardRow(
    public val keys: List<KeyDefinition>
)

public data class KeyboardPage(
    public val id: String,
    public val rows: List<KeyboardRow>
)

public data class KeyboardLayout(
    public val id: String,
    public val pages: List<KeyboardPage>,
    public val initialPageId: String = pages.first().id
)
```

### 2.3 Custom Layout Kotlin DSL

```kotlin
package io.github.sharif37.poskeyboard.core.layout

public fun keyboardLayout(
    id: String = "custom",
    block: KeyboardLayoutBuilder.() -> Unit
): KeyboardLayout

// Example usage by host app:
val cashTenderLayout = keyboardLayout(id = "cash_tender") {
    page(id = "main") {
        row {
            key("1", "1")
            key("2", "2")
            key("3", "3")
            customKey(id = "exact", label = "EXACT", actionId = "EXACT_TENDER", role = KeyRole.CUSTOM)
        }
        row {
            key("4", "4")
            key("5", "5")
            key("6", "6")
            customKey(id = "cash_10", label = "\$10", actionId = "QUICK_CASH", payload = "10")
        }
        row {
            key("7", "7")
            key("8", "8")
            key("9", "9")
            customKey(id = "cash_20", label = "\$20", actionId = "QUICK_CASH", payload = "20")
        }
        row {
            key(".", ".")
            key("0", "0")
            backspaceKey()
            submitKey(label = "PAY")
        }
    }
}
```

### 2.4 Configuration & Validation Models

```kotlin
package io.github.sharif37.poskeyboard.core.config

public enum class KeyTriggerMode {
    ON_PRESS,
    ON_RELEASE
}

public enum class NumericKeyOrder {
    CALCULATOR, // 7-8-9 top row
    TELEPHONE   // 1-2-3 top row (default for POS/PIN)
}

public data class InputConstraints(
    public val maxLength: Int? = null,
    public val validator: InputValidator? = null
)

public data class NumericConfig(
    public val keyOrder: NumericKeyOrder = NumericKeyOrder.TELEPHONE,
    public val showClearKey: Boolean = true,
    public val showDoubleZeroKey: Boolean = false,
    public val showHideKey: Boolean = false,
    public val submitLabel: String = "DONE",
    public val clearLabel: String = "CLR",
    public val hiddenKeyIds: Set<String> = emptySet()
)

public data class DecimalConfig(
    public val decimalSeparator: Char = '.',
    public val maxDecimalPlaces: Int = 2,
    public val maxIntegerDigits: Int? = null,
    public val allowNegative: Boolean = false,
    public val autoPrefixLeadingZero: Boolean = true,
    public val keyOrder: NumericKeyOrder = NumericKeyOrder.TELEPHONE,
    public val showClearKey: Boolean = true,
    public val showHideKey: Boolean = false,
    public val submitLabel: String = "DONE",
    public val clearLabel: String = "CLR"
)

public data class QwertyConfig(
    public val showNumberRow: Boolean = false,
    public val showHideKey: Boolean = true,
    public val submitLabel: String = "ENTER",
    public val resetShiftOnFieldChange: Boolean = true,
    public val layoutProvider: QwertyLayoutProvider = DefaultEnglishQwertyLayoutProvider
)

public data class KeyboardConfig(
    public val triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    public val hapticFeedbackEnabled: Boolean = true,
    public val backspaceRepeatInitialDelayMs: Long = 400L,
    public val backspaceRepeatIntervalMs: Long = 55L,
    public val numeric: NumericConfig = NumericConfig(),
    public val decimal: DecimalConfig = DecimalConfig(),
    public val qwerty: QwertyConfig = QwertyConfig()
)
```

### 2.5 Events, State & Input Processing

```kotlin
package io.github.sharif37.poskeyboard.core.event

public sealed interface PosKeyEvent {
    public val keyId: String

    public data class CharacterInput(
        override val keyId: String,
        public val text: String
    ) : PosKeyEvent

    public data class Backspace(override val keyId: String) : PosKeyEvent
    public data class Clear(override val keyId: String) : PosKeyEvent
    public data class Submit(override val keyId: String) : PosKeyEvent
    public data class ShiftChanged(
        override val keyId: String,
        public val shiftState: ShiftState
    ) : PosKeyEvent
    public data class PageChanged(
        override val keyId: String,
        public val pageId: String
    ) : PosKeyEvent
    public data class KeyboardTypeSwitchRequested(
        override val keyId: String,
        public val targetType: KeyboardType
    ) : PosKeyEvent
    public data class HideRequested(override val keyId: String) : PosKeyEvent
    public data class CustomAction(
        override val keyId: String,
        public val actionId: String,
        public val payload: String? = null
    ) : PosKeyEvent
}
```

```kotlin
package io.github.sharif37.poskeyboard.core.input

public data class TextSnapshot(
    public val text: String,
    public val selectionStart: Int,
    public val selectionEnd: Int
)

public sealed interface TextEditResult {
    public data class Updated(
        public val text: String,
        public val cursorPosition: Int
    ) : TextEditResult
    public data object Rejected : TextEditResult
    public data object NoOp : TextEditResult
}

public fun interface InputValidator {
    public fun isValid(candidateText: String): Boolean
}

public class InputProcessor(
    private val constraints: InputConstraints = InputConstraints()
) {
    public fun apply(
        snapshot: TextSnapshot,
        action: KeyAction,
        decimalConfig: DecimalConfig? = null
    ): TextEditResult
}
```

---

## 3. `pos-keyboard-compose` Public API

### 3.1 Keyboard Controller & State

```kotlin
package io.github.sharif37.poskeyboard.compose.controller

@Stable
public class PosKeyboardController(
    initialType: KeyboardType = KeyboardType.NUMERIC,
    initialVisible: Boolean = false,
    initialConfig: KeyboardConfig = KeyboardConfig(),
    initialCustomLayout: KeyboardLayout? = null
) {
    public val state: State<KeyboardState>
    public val isVisible: Boolean
    public val currentType: KeyboardType
    public val shiftState: ShiftState
    public val activePageId: String?
    public val config: KeyboardConfig
    public val customLayout: KeyboardLayout?

    public fun show(
        type: KeyboardType = currentType,
        customLayout: KeyboardLayout? = this.customLayout
    )
    public fun hide()
    public fun toggle(type: KeyboardType = currentType)
    public fun switchType(
        type: KeyboardType,
        customLayout: KeyboardLayout? = null
    )
    public fun updateConfig(config: KeyboardConfig)
    public fun dispatchAction(action: KeyAction, keyId: String = "programmatic")
}

@Composable
public fun rememberPosKeyboardController(
    initialType: KeyboardType = KeyboardType.NUMERIC,
    initialVisible: Boolean = false,
    config: KeyboardConfig = KeyboardConfig(),
    customLayout: KeyboardLayout? = null
): PosKeyboardController
```

### 3.2 Presentation Modes & Host Container

```kotlin
package io.github.sharif37.poskeyboard.compose.ui

public sealed interface KeyboardPresentationMode {
    public data class BottomAnchored(
        public val overlayContent: Boolean = false,
        public val animateVisibility: Boolean = true
    ) : KeyboardPresentationMode

    public data class Floating(
        public val initialOffset: IntOffset = IntOffset.Zero,
        public val width: Dp = 420.dp,
        public val draggable: Boolean = true,
        public val showDragHandle: Boolean = true
    ) : KeyboardPresentationMode

    public data object Inline : KeyboardPresentationMode

    public data class FullScreen(
        public val showPreviewHeader: Boolean = true
    ) : KeyboardPresentationMode
}

@Composable
public fun PosKeyboardHost(
    controller: PosKeyboardController = rememberPosKeyboardController(),
    modifier: Modifier = Modifier,
    presentationMode: KeyboardPresentationMode = KeyboardPresentationMode.BottomAnchored(),
    theme: PosKeyboardTheme = PosKeyboardDefaults.theme(),
    keyboardHeight: Dp = Dp.Unspecified,
    maxKeyboardWidth: Dp = Dp.Unspecified,
    onKeyEvent: ((PosKeyEvent) -> Unit)? = null,
    content: @Composable () -> Unit
): Unit
```

### 3.3 Standalone & Specialized Keyboard Composables

```kotlin
package io.github.sharif37.poskeyboard.compose.ui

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
): Unit

@Composable
public fun NumericKeyboard(
    modifier: Modifier = Modifier,
    config: NumericConfig = NumericConfig(),
    triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    onKeyEvent: (PosKeyEvent) -> Unit
): Unit

@Composable
public fun DecimalKeyboard(
    modifier: Modifier = Modifier,
    config: DecimalConfig = DecimalConfig(),
    triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    onKeyEvent: (PosKeyEvent) -> Unit
): Unit

@Composable
public fun QwertyKeyboard(
    modifier: Modifier = Modifier,
    config: QwertyConfig = QwertyConfig(),
    triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    onKeyEvent: (PosKeyEvent) -> Unit
): Unit

@Composable
public fun CustomKeyboard(
    layout: KeyboardLayout,
    modifier: Modifier = Modifier,
    triggerMode: KeyTriggerMode = KeyTriggerMode.ON_PRESS,
    theme: PosKeyboardTheme = PosKeyboardTheme.current,
    keyboardHeight: Dp = Dp.Unspecified,
    keyContent: (@Composable (KeyDefinition, KeyVisualState, defaultContent: @Composable () -> Unit) -> Unit)? = null,
    onKeyEvent: (PosKeyEvent) -> Unit
): Unit
```

### 3.4 Input Field Integration & IME Suppression

```kotlin
package io.github.sharif37.poskeyboard.compose.ime

@Composable
public fun SuppressSoftKeyboard(
    suppress: Boolean = true,
    content: @Composable () -> Unit
): Unit
```

```kotlin
package io.github.sharif37.poskeyboard.compose.input

// 1. Primary modern overload (TextFieldState)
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
    maskChar: Char = '\u2022',
    onSubmit: (() -> Unit)? = null,
    onHardwareScan: ((String) -> Unit)? = null,
    decorationBox: (@Composable (innerTextField: @Composable () -> Unit) -> Unit)? = null
): Unit

// 2. Convenience overload (String + onValueChange)
@Composable
public fun PosKeyboardField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    controller: PosKeyboardController? = LocalPosKeyboardController.current,
    // ...matching parameters...
): Unit

// 3. Modifier for hooking ANY existing BasicTextField or Material 3 OutlinedTextField(state = ...)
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
    onHardwareScan: ((String) -> Unit)? = null
): Modifier
```

### 3.5 Theming API

```kotlin
package io.github.sharif37.poskeyboard.compose.theme

@Immutable
public data class PosKeyboardColors(
    public val containerBackground: Color,
    public val containerBorder: Color,
    public val characterKeyBackground: Color,
    public val characterKeyPressedBackground: Color,
    public val characterKeyContent: Color,
    public val functionKeyBackground: Color,
    public val functionKeyPressedBackground: Color,
    public val functionKeyContent: Color,
    public val submitKeyBackground: Color,
    public val submitKeyPressedBackground: Color,
    public val submitKeyContent: Color,
    public val clearKeyBackground: Color,
    public val clearKeyContent: Color,
    public val shiftActiveBackground: Color,
    public val shiftActiveContent: Color,
    public val disabledKeyBackground: Color,
    public val disabledKeyContent: Color
)

@Immutable
public data class PosKeyboardDimensions(
    public val numericKeyHeight: Dp = 64.dp,
    public val qwertyKeyHeight: Dp = 54.dp,
    public val horizontalSpacing: Dp = 6.dp,
    public val verticalSpacing: Dp = 6.dp,
    public val containerPadding: PaddingValues = PaddingValues(8.dp),
    public val keyElevation: Dp = 1.dp,
    public val containerElevation: Dp = 8.dp
)

@Immutable
public data class PosKeyboardShapes(
    public val containerShape: Shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
    public val keyShape: Shape = RoundedCornerShape(8.dp)
)

@Immutable
public data class PosKeyboardTypography(
    public val characterKey: TextStyle,
    public val numericKey: TextStyle,
    public val functionKey: TextStyle,
    public val submitKey: TextStyle,
    public val secondaryLabel: TextStyle
)

@Immutable
public data class PosKeyboardTheme(
    public val colors: PosKeyboardColors,
    public val dimensions: PosKeyboardDimensions,
    public val shapes: PosKeyboardShapes,
    public val typography: PosKeyboardTypography,
    public val icons: PosKeyboardIcons = PosKeyboardDefaults.icons()
)
```

### 3.6 XML / View-System Interop (`PosKeyboardView`)

```kotlin
package io.github.sharif37.poskeyboard.compose.ui

public class PosKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AbstractComposeView(context, attrs, defStyleAttr) {
    public var keyboardType: KeyboardType
    public var config: KeyboardConfig
    public var customLayout: KeyboardLayout?
    public var theme: PosKeyboardTheme?
    public var onKeyEvent: ((PosKeyEvent) -> Unit)?

    public fun attachTo(
        editText: EditText,
        keyboardType: KeyboardType = this.keyboardType,
        constraints: InputConstraints = InputConstraints(),
        decimalConfig: DecimalConfig? = null,
        autoShowOnFocus: Boolean = true
    )
}
```

---

## 4. Usage Examples (Developer Ergonomics Verification)

### Example A: Minimal POS Screen (Integrated Fields + Host)
```kotlin
@Composable
fun CheckoutScreen() {
    val controller = rememberPosKeyboardController()
    val amountState = rememberTextFieldState()
    val noteState = rememberTextFieldState()

    PosKeyboardHost(
        controller = controller,
        presentationMode = KeyboardPresentationMode.BottomAnchored()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            PosKeyboardField(
                state = amountState,
                keyboardType = KeyboardType.DECIMAL,
                decimalConfig = DecimalConfig(decimalSeparator = '.', maxDecimalPlaces = 2),
                placeholder = { Text("0.00") }
            )
            Spacer(Modifier.height(12.dp))
            PosKeyboardField(
                state = noteState,
                keyboardType = KeyboardType.QWERTY,
                placeholder = { Text("Order note") }
            )
        }
    }
}
```

### Example B: Existing Material 3 `OutlinedTextField` in Host App
```kotlin
PosKeyboardHost(controller = controller) {
    val skuState = rememberTextFieldState()
    OutlinedTextField(
        state = skuState,
        label = { Text("SKU / Barcode") },
        modifier = Modifier.posKeyboardTarget(
            state = skuState,
            keyboardType = KeyboardType.NUMERIC,
            onHardwareScan = { scanned -> lookupProduct(scanned) }
        )
    )
}
```

### Example C: Standalone Inline Numpad (Event-Driven)
```kotlin
NumericKeyboard(
    config = NumericConfig(showDoubleZeroKey = true, submitLabel = "ADD"),
    onKeyEvent = { event ->
        when (event) {
            is PosKeyEvent.CharacterInput -> appendDigit(event.text)
            is PosKeyEvent.Backspace -> deleteLastDigit()
            is PosKeyEvent.Clear -> resetQuantity()
            is PosKeyEvent.Submit -> commitQuantity()
            else -> Unit
        }
    }
)
```
