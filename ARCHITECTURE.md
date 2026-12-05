# Architecture Specification: POSKeyBoard

This document details the modular architecture, internal data flows, system IME suppression mechanism, text-editing bridge, and layout/theming architecture for **POSKeyBoard**.

---

## 1. Architectural Principles

1. **Strict UI / Domain Separation:** `pos-keyboard-core` contains zero Android UI or Jetpack Compose dependencies. All layout definitions, key models, state machines, input validation, and text-editing math run in pure Kotlin.
2. **Compose Foundation-First UI:** `pos-keyboard-compose` depends on `androidx.compose.foundation` and `androidx.compose.ui` (not `material3`), ensuring host apps can use Material 2, Material 3, or custom POS design systems without dependency conflicts or theme leakage.
3. **Unidirectional Data Flow (UDF):** User taps or hardware scans produce `PosKeyEvent` / `KeyAction` intents, which flow through `PosKeyboardController` and `InputProcessor` into the active `PosKeyboardTarget` (`TextFieldState` or `String` adapter).
4. **Zero System IME Dependency:** No `InputMethodService`, no `InputMethodManager` hacks. System software keyboard suppression uses Compose's official `InterceptPlatformTextInput` pipeline.
5. **Minimal Module Count:** Three Gradle modules (`pos-keyboard-core`, `pos-keyboard-compose`, `sample`) provide clean boundaries without overengineering.

---

## 2. Module Structure & Dependency Graph

```mermaid
flowchart TD
    Sample["sample (Android Application AAR/APK Host)"] --> Compose["pos-keyboard-compose (Android Library AAR)"]
    Sample --> Core["pos-keyboard-core (Pure Kotlin JVM JAR)"]
    Compose --> Core
    Compose --> Foundation["androidx.compose.foundation + ui"]
    Core --> Stdlib["kotlin-stdlib (Zero Android/Compose deps)"]
```

### Module Responsibilities

| Module | Artifact Type | Package Root | Responsibilities |
| :--- | :--- | :--- | :--- |
| **`pos-keyboard-core`** | Pure Kotlin JVM JAR (`kotlin("jvm")`) | `io.github.shayahok.poskeyboard.core` | `KeyboardType`, `KeyDefinition`, `KeyAction`, `KeyboardLayout`, `KeyboardState`, `ShiftState`, `PosKeyEvent`, `KeyboardConfig`, `InputProcessor`, `InputValidator`, `DecimalValidator`, `DefaultLayouts`, Layout DSL. |
| **`pos-keyboard-compose`** | Android Library AAR (`com.android.library`) | `io.github.shayahok.poskeyboard.compose` | `PosKeyboard`, `NumericKeyboard`, `DecimalKeyboard`, `QwertyKeyboard`, `CustomKeyboard`, `PosKeyboardHost`, `PosKeyboardView`, `PosKeyboardController`, `PosKeyboardField`, `Modifier.posKeyboardTarget`, `SuppressSoftKeyboard`, `PosKeyboardTheme`, pointer-level `PosKeyButton`, accessibility semantics, hardware/scanner key bridge. |
| **`sample`** | Android Application APK (`com.android.application`) | `io.github.shayahok.poskeyboard.sample` | Reference POS screens covering all 7 required POS workflows, positioning modes, custom layouts, themes, and hardware barcode scanner testing. |

### Evaluation of Additional Modules
We explicitly evaluated and **rejected** adding extra modules for v0.1.0:
- `pos-keyboard-material3`: Unnecessary; `PosKeyboardField` uses `BasicTextField` with decoration slots, and developers using Material 3 `OutlinedTextField(state = ...)` can attach `Modifier.posKeyboardTarget()` directly inside `PosKeyboardHost` / `SuppressSoftKeyboard`.
- `pos-keyboard-view` (XML interop): A dedicated separate Gradle module is unnecessary because a lightweight `PosKeyboardView` (`AbstractComposeView`) and `EditText` binding helper fit cleanly inside `pos-keyboard-compose` without adding extra dependencies or module overhead.
- `pos-keyboard-testing`: Test fakes (`FakePosKeyboardTarget`) are compact enough to be evaluated for v0.2.0 once public APIs stabilize.

---

## 3. Core Architecture & Package Layout

### 3.1 `pos-keyboard-core` Packages

```text
io.github.shayahok.poskeyboard.core
├── config
│   ├── KeyboardConfig.kt          (NumericConfig, DecimalConfig, QwertyConfig, InputConstraints)
│   └── KeyTriggerMode.kt          (ON_PRESS, ON_RELEASE)
├── event
│   └── PosKeyEvent.kt             (Sealed hierarchy emitted to host & processor)
├── input
│   ├── InputProcessor.kt          (Applies KeyAction to TextSnapshot + Selection)
│   ├── InputValidator.kt          (Validator interface, MaxLengthValidator, Regex/Composite)
│   └── DecimalValidator.kt        (Separator uniqueness, max decimals, leading-zero rules)
├── layout
│   ├── KeyboardLayoutBuilder.kt   (Kotlin DSL for custom layouts)
│   ├── NumericLayoutFactory.kt    (3x4 numeric + optional 00 / Clear / Done)
│   ├── DecimalLayoutFactory.kt    (Decimal separator + configurable numeric rules)
│   └── QwertyLayoutFactory.kt     (Alpha, Shift/Caps, ?123, #+=, optional number row)
├── model
│   ├── KeyAction.kt               (InsertText, Backspace, Clear, Submit, Shift, SwitchPage, etc.)
│   ├── KeyDefinition.kt           (id, primaryLabel, secondaryLabel, action, role, weight, visible)
│   ├── KeyboardLayout.kt          (id, pages, rows)
│   └── KeyboardType.kt            (NUMERIC, DECIMAL, QWERTY, CUSTOM)
└── state
    ├── KeyboardState.kt           (isVisible, keyboardType, shiftState, activePageIndex)
    ├── ShiftState.kt              (OFF, SHIFT_ONCE, CAPS_LOCK)
    └── TextSnapshot.kt            (text, selectionStart, selectionEnd)
```

### 3.2 `pos-keyboard-compose` Packages

```text
io.github.shayahok.poskeyboard.compose
├── controller
│   ├── PosKeyboardController.kt   (State holder + show/hide/switch/dispatch + target binding)
│   └── PosKeyboardTarget.kt       (Abstraction over TextFieldState vs String callback fields)
├── ime
│   ├── SuppressSoftKeyboard.kt    (InterceptPlatformTextInput wrapper)
│   └── HardwareInputBridge.kt     (onPreviewKeyEvent barcode scanner & physical Enter support)
├── input
│   ├── PosKeyboardField.kt        (Drop-in BasicTextField-backed POS input composables)
│   ├── PosKeyboardTargetModifier.kt (Modifier.posKeyboardTarget() for any BasicTextField/M3 field)
│   └── TextFieldStateTarget.kt    (Direct TextFieldState.edit { ... } adapter)
├── theme
│   ├── PosKeyboardTheme.kt        (CompositionLocal + theme container)
│   ├── PosKeyboardColors.kt       (Background, key surface, pressed, active, text, action colors)
│   ├── PosKeyboardDimensions.kt   (Key height, spacing, max width, container padding)
│   ├── PosKeyboardShapes.kt       (Key corner radius, container shape)
│   ├── PosKeyboardTypography.kt   (Key label text styles)
│   └── PosKeyboardIcons.kt        (Lightweight built-in vector paths; zero material-icons dep)
└── ui
    ├── PosKeyboard.kt             (Main dispatcher composable: renders by KeyboardType)
    ├── NumericKeyboard.kt         (Preconfigured numeric composable)
    ├── DecimalKeyboard.kt         (Preconfigured decimal composable)
    ├── QwertyKeyboard.kt          (Preconfigured QWERTY composable with page/shift state)
    ├── CustomKeyboard.kt          (Renderer for arbitrary KeyboardLayout)
    ├── PosKeyboardHost.kt         (Orchestrates IME suppression + positioning modes)
    ├── PosKeyboardView.kt         (AbstractComposeView + EditText attach helper for XML hosts)
    ├── KeyboardPresentationMode.kt (BottomAnchored, Floating, Inline, FullScreen)
    └── internal
        ├── PosKeyButton.kt        (Rollover-safe pointerInput, hold-to-repeat, semantics)
        └── KeyboardGridRenderer.kt(Row/weight layout engine)
```

---

## 4. End-to-End Input & Suppression Data Flow

```mermaid
sequenceDiagram
    participant User as "Cashier / Scanner"
    participant Field as "PosKeyboardField / BasicTextField"
    participant Suppress as "SuppressSoftKeyboard (InterceptPlatformTextInput)"
    participant Ctrl as "PosKeyboardController"
    participant Proc as "InputProcessor (core)"
    participant State as "TextFieldState"

    User->>Field: "Taps field (gains focus)"
    Field->>Suppress: "PlatformTextInputSession request"
    Suppress-->>Field: "awaitCancellation() (System IME blocked)"
    Field->>Ctrl: "attachTarget(target, keyboardType, constraints)"
    Ctrl->>Ctrl: "show(keyboardType) if autoShowOnFocus"

    User->>Ctrl: "Taps key '5' or '.' on PosKeyboard"
    Ctrl->>Proc: "process(snapshot, KeyAction.InsertText, constraints)"
    Proc-->>Ctrl: "Validated TextEditResult"
    Ctrl->>State: "state.edit { replace(selStart, selEnd, newText) }"
    Ctrl-->>User: "Optional haptic feedback + PosKeyEvent callback"

    Note over User,State: "USB Barcode Scanner Flow"
    User->>Field: "Rapid HID keystrokes + KEYCODE_ENTER"
    Field->>State: "Hardware keystrokes update TextFieldState directly"
    Field->>Ctrl: "HardwareInputBridge intercepts ENTER -> onSubmit()"
```

---

## 5. System Keyboard Independence Architecture

Jetpack Compose (1.7+ through 1.13+) routes text field IME connections through `PlatformTextInputModifierNode` / `InterceptPlatformTextInput` instead of the deprecated `LocalTextInputService`.

### How `SuppressSoftKeyboard` Works
1. `PosKeyboardHost` (or standalone `SuppressSoftKeyboard`) wraps the subtree containing POS input fields in `InterceptPlatformTextInput`.
2. When any `BasicTextField` (including Material 3 `TextField` / `OutlinedTextField` built on top of `BasicTextField`) inside that subtree gains focus, Compose invokes the interceptor lambda `(request, nextHandler)`.
3. **If the focused field requests the in-app POS keyboard** (`shouldSuppress = true`):
   - The interceptor calls `kotlinx.coroutines.awaitCancellation()`, suspending without forwarding `request` to `nextHandler.startInputMethod(request)`.
   - Android's `InputMethodManager.showSoftInput()` is **never called**.
   - Compose focus, cursor blinking, pointer drag selection, and `TextFieldState` remain 100% functional.
   - As an extra defensive guard (for screens mixing standard system-IME fields and POS-keyboard fields), `PosKeyboardTargetModifier` invokes `LocalSoftwareKeyboardController.current?.hide()` upon gaining focus so any previously open system keyboard closes immediately.
4. **If the focused field opts into the system keyboard** (`useSystemKeyboard = true`):
   - `PosKeyboardController` hides the in-app POS keyboard, and the interceptor delegates normally to `nextHandler.startInputMethod(request)`.

### Edge Cases Addressed by Architecture
- **Separate Windows (`Dialog` / `ModalBottomSheet`):** Compose dialogs create a separate Android `Dialog` window with its own Compose root, outside the parent `InterceptPlatformTextInput` scope. The library exposes `SuppressSoftKeyboard { ... }` and `PosKeyboardDialogHost { ... }` so dialog fields suppress the system IME identically.
- **Configuration Changes / Window Insets:** Because the in-app keyboard lives inside Compose layout rather than OS window insets, `imePadding()` is not triggered for suppressed fields—preventing unpredictable OEM resize glitches.

---

## 6. Shift / Caps Lock & QWERTY State Machine

```mermaid
stateDiagram-v2
    [*] --> OFF
    OFF --> SHIFT_ONCE : "Tap Shift"
    SHIFT_ONCE --> OFF : "Tap Shift OR Type 1st character"
    SHIFT_ONCE --> CAPS_LOCK : "Double-tap Shift OR Long-press Shift"
    OFF --> CAPS_LOCK : "Long-press Shift"
    CAPS_LOCK --> OFF : "Tap Shift"
```

- When `pageMode == ALPHA`, `SHIFT_ONCE` uppercases the next alphabetic character and automatically transitions back to `OFF` inside `PosKeyboardController` immediately after character insertion.
- `CAPS_LOCK` remains active until the user explicitly taps Shift again, or switches fields (configurable via `QwertyConfig.resetShiftOnFieldChange`).
- `ShiftState` is exposed in `KeyboardState` so custom renderers and TalkBack `stateDescription` stay synchronized.

---

## 7. Positioning & Presentation Modes

`PosKeyboardHost` supports four presentation modes via `KeyboardPresentationMode`:

```mermaid
flowchart LR
    Mode["KeyboardPresentationMode"] --> Bottom["BottomAnchored: Docked bottom bar, optional animated slide"]
    Mode --> Floating["Floating: Draggable card overlay, clamped to parent bounds"]
    Mode --> Inline["Inline: Embedded inside host Row/Column via PosKeyboard directly"]
    Mode --> Full["FullScreen: Dedicated kiosk / modal input panel"]
```

1. **`BottomAnchored`:** Occupies bottom slot in `PosKeyboardHost` (either pushing content up cleanly via `Column` or overlaying bottom via `Box` with configurable `overlayContent: Boolean`). Smooth `AnimatedVisibility` slide/fade.
2. **`Floating`:** Renders inside an overlay `Box` with `Modifier.offset { IntOffset(...) }` updated by a drag handle (`detectDragGestures`), clamped to safe parent `IntSize` bounds and persisted across recompositions. Ideal for 10"–15" landscape retail tablets where the cashier wants the keypad near the cart or payment panel.
3. **`Inline`:** Developers place `PosKeyboard(...)` or `NumericKeyboard(...)` directly inside a split-pane `Row` or `Column` (e.g., left pane = cart, right pane = fixed checkout numpad that is always visible).
4. **`FullScreen`:** Expands the keyboard (with an integrated top input preview header if desired) to occupy the full viewport—ideal for self-service kiosk phone/email entry steps.

---

## 8. Performance & Touch Responsiveness Design

1. **Zero-Recomposition Key Presses:** Key models (`KeyboardLayout`) are annotated `@Immutable`. Press visual state is isolated inside each `PosKeyButton` via local `InteractionSource` / `MutableState<Boolean>`, so pressing `5` does not recompose the rest of the 30+ key grid.
2. **Rollover-Safe `pointerInput`:** Instead of `Modifier.clickable` (which waits for touch-up and can miss rapid multi-finger/rollover taps), `PosKeyButton` uses `awaitEachPointerEvent` to detect `PointerEventType.Press` and immediately dispatch `onKeyTrigger` (when `KeyTriggerMode.ON_PRESS`, default for POS) or on `Release` within bounds (`KeyTriggerMode.ON_RELEASE`).
3. **Hold-to-Repeat Backspace:** While the Backspace pointer remains down, a coroutine scoped to the press waits `repeatInitialDelayMs` (default `400L`) and then dispatches `KeyAction.Backspace` every `repeatIntervalMs` (default `55L`), cancelling cleanly on pointer release or cancellation.
4. **No Heavy Dependencies:** Icons (Backspace, Shift, CapsLock, Enter, Clear, KeyboardHide) are defined as lightweight hand-authored `ImageVector` builders (~50 lines total), avoiding a multi-megabyte dependency on `androidx.compose.material:material-icons-extended`.
