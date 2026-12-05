# Testing Strategy: POSKeyBoard

A keyboard library used in live retail and restaurant POS terminals cannot afford dropped taps, corrupted decimals, stuck focus, or unexpected system keyboard popups. This document defines a multi-layered testing pyramid covering every functional, behavioral, hardware, and compatibility requirement.

---

## 1. Testing Pyramid & Tooling

```mermaid
flowchart TD
    E2E["Layer 4: Physical POS Hardware & Matrix Verification (API 23–36, USB Scanners)"] --> UI["Layer 3: Compose UI & Instrumented Tests (compose.ui.test + Espresso IME checks)"]
    UI --> Integration["Layer 2: Controller & State Integration Tests (TextFieldState, Focus, Switching)"]
    Integration --> Unit["Layer 1: Pure JVM Unit Tests (pos-keyboard-core: InputProcessor, Validators, Layouts)"]
```

| Layer | Module(s) | Runner / Frameworks | Target Execution |
| :--- | :--- | :--- | :--- |
| **Layer 1: Core Unit Tests** | `pos-keyboard-core` | JUnit 4/5, Kotlin Test (`./gradlew :pos-keyboard-core:test`) | Every commit / PR (< 5 sec) |
| **Layer 2: Compose Logic & State Tests** | `pos-keyboard-compose` | Compose UI Test (`createComposeRule()`), Robolectric / Android Instrumented | Every PR |
| **Layer 3: Instrumented UI & IME Tests** | `pos-keyboard-compose`, `sample` | AndroidX Test + `createAndroidComposeRule()` + `WindowInsetsCompat` IME assertions | PR / Nightly on API matrix |
| **Layer 4: Hardware & Manual POS Matrix** | `sample` | Physical tablets/handhelds + real USB/BT HID barcode scanners + TalkBack | Pre-release (`0.1.0`) |

---

## 2. Requirement-to-Test Coverage Matrix

| Area | What Is Tested | Test Type | Specific Assertions |
| :--- | :--- | :--- | :--- |
| **Keyboard Event Handling** | `PosKeyEvent` emission for character, backspace, clear, submit, space, shift, page switch, and custom keys | Unit + Compose UI | Exact sealed event subtype, `keyId`, and payload delivered in press order; `ON_PRESS` vs `ON_RELEASE` honored. |
| **Character Insertion & Deletion** | Append, prepend, mid-string insertion, single-char backspace, hold-to-repeat backspace, `Clear`, Unicode surrogate pairs | Unit (`InputProcessor`) + UI (`TextFieldState`) | Buffer text and resulting cursor index match expected offset; rapid backspace stops cleanly on release. |
| **Cursor Positioning** | Tapping middle of existing text, moving cursor via `TextFieldState`, inserting/deleting at non-end cursor | Compose UI | Typing inserts at `selection.start` (not appended to end); cursor advances by inserted length. |
| **Selection Replacement** | Selecting substring (`[2, 5)`) and typing a character or pressing Backspace | Unit + Compose UI | Selected range is replaced atomically; selection collapses to end of inserted text (or `start` on Backspace). |
| **Decimal Validation** | Separator uniqueness (`.` or `,`), `maxDecimalPlaces`, `maxIntegerDigits`, `autoPrefixLeadingZero` (`.` -> `0.`), `allowNegative`, selection-aware replacement | Unit (`DecimalValidator`) + Compose UI | Invalid keystrokes return `TextEditResult.Rejected` and leave `TextFieldState` unchanged; replacing `"1.23"` selection `".23"` with `".5"` succeeds. |
| **Keyboard Visibility** | `controller.show()`, `hide()`, `toggle()`, `autoShowOnFocus`, `autoHideOnSubmit`, `BottomAnchored` / `Floating` / `Inline` / `FullScreen` | Compose UI | Keyboard node `assertIsDisplayed()` / `assertDoesNotExist()` matches controller state; floating drag clamps to container bounds. |
| **Focus Changes** | Focus Field A -> Field B -> clear focus -> tap non-input button | Compose UI | Controller attaches new target; previous field does not receive subsequent keystrokes. |
| **Keyboard Switching** | Focus transitions: PIN (`NUMERIC`) -> Price (`DECIMAL`) -> Note (`QWERTY`) -> `CUSTOM` -> `useSystemKeyboard = true` | Compose UI | Active layout keys (`"0"`, `"."`, `"Q"`, custom labels) update immediately; Shift resets if configured. |
| **Screen Orientation** | Portrait <-> Landscape config changes via `StateRestorationTester` and `ActivityScenario.recreate()` | Compose UI + Instrumented | Text content, cursor/selection, `isVisible`, `currentType`, and clamped floating position survive recreation. |
| **Different Screen Sizes** | Phone portrait (`360×640dp`), handheld POS (`400×700dp`), 10" landscape tablet (`1280×800dp`), 15" kiosk (`1920×1080dp`) | Compose UI (`DeviceConfigurationOverride`) | Keys meet minimum touch target (`>= 48.dp`), zero clipped/overlapping labels, `maxKeyboardWidth` respected. |
| **Different Android API Levels** | API 23 (Android 6), API 26 (Android 8), API 30 (Android 11), API 34 (Android 14), API 36+ | CI Emulator Matrix | Build, manifest merge, IME suppression, and pointer input succeed across all tested API levels. |
| **Hardware Keyboard Behavior** | Dispatching `KeyEvent` digits, Backspace, Tab, ArrowLeft/Right, and Enter to focused `PosKeyboardField` | Compose UI (`performKeyInput`) | Hardware typing updates `TextFieldState`; arrow keys move cursor; in-app taps continue at new cursor position. |
| **Barcode Scanner Compatibility** | Rapid burst of 13–20 `ACTION_DOWN`/`ACTION_UP` key events (`EAN-13` / `Code128`) followed by `KEYCODE_ENTER` or `KEYCODE_NUMPAD_ENTER` | Compose UI + Instrumented | All characters preserved in order; `onHardwareScan` receives exact barcode; no `\n` leaked into single-line field. |
| **Accidental System IME Appearance** | Tapping `PosKeyboardField`, Material 3 `OutlinedTextField.posKeyboardTarget()`, XML `EditText` attached via `PosKeyboardView.attachTo()`, switching from system-IME field to suppressed field, and fields inside `Dialog` | Instrumented Android Test | Verify `WindowInsetsCompat.Type.ime()` remains invisible (`isVisible == false`) and `InputMethodManager.isActive` / soft input height stays `0`. |
| **Accessibility (TalkBack)** | Semantics tree inspection on all key types, Shift/Caps Lock, and masked PIN field | Compose UI (`SemanticsMatcher`) | Assert `SemanticsProperties.Role == Role.Button`, non-empty `ContentDescription`, `StateDescription` toggles on Shift/Caps, and masked field does not leak raw PIN in semantics. |
| **Rollover Multi-Touch** | Pointer 1 presses key `"1"`, Pointer 2 presses key `"2"` before Pointer 1 lifts | Compose UI (`performTouchInput`) | Both `"1"` and `"2"` register in exact press order (`"12"`). |

---

## 3. Critical Test Scenarios in Detail

### 3.1 System IME Suppression Verification (Instrumented)
Because JVM Robolectric cannot faithfully emulate real Android `InputMethodManager` window insets across OS versions, **accidental system IME appearance MUST be tested in Android instrumented tests** (`androidTest`):
1. Launch test `Activity` containing a `PosKeyboardHost` with:
   - Field A: `PosKeyboardField` (`KeyboardType.NUMERIC`)
   - Field B: Standard `BasicTextField` (`useSystemKeyboard = true`)
   - Field C: `OutlinedTextField` with `Modifier.posKeyboardTarget(KeyboardType.QWERTY)`
   - Button D: Opens a `Dialog` wrapped in `SuppressSoftKeyboard`
2. Tap Field A -> Wait for idle -> Assert `ViewCompat.getRootWindowInsets(decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == false` AND `PosKeyboard` is displayed.
3. Tap Field B -> Wait for idle -> Assert `PosKeyboard` hides and system IME can open.
4. Tap Field A or Field C immediately while system IME is open -> Wait for idle -> Assert system IME inset becomes `isVisible == false` and `PosKeyboard` becomes visible.
5. Open Dialog D and tap its `PosKeyboardField` -> Assert system IME remains `isVisible == false`.

### 3.2 Barcode Scanner Stress Test
Simulate a high-speed HID scanner sending 24 characters (`"POS-ITEM-000123456789012"`) with `0–2 ms` intervals between keystrokes followed by `Key.NumPadEnter`:
- Assert `onHardwareScan` receives the exact 24-character string once (not twice for `DOWN` + `UP`).
- Assert `TextFieldState` does not retain a trailing newline.
- Assert `PosKeyboard` does not lose focus or crash if `PosKeyboardController` is simultaneously visible.

### 3.3 Recomposition & Performance Budget Check
- Use a composition counter inside `PosKeyButton` in UI tests: pressing key `"5"` must increment recomposition count **only** on key `"5"` (or `0` structural recompositions on sibling keys `"1"`–`"9"`).

---

## 4. CI Automated Test Gates

| Gate | Command | Required for Merge? |
| :--- | :--- | :--- |
| Formatting & Static Analysis | `./gradlew ktlintCheck detekt` | Yes |
| Public API & ABI Guard | `./gradlew apiCheck` | Yes |
| Core Pure-JVM Unit Tests | `./gradlew :pos-keyboard-core:test` | Yes |
| Compose Unit / Robolectric Tests | `./gradlew :pos-keyboard-compose:testDebugUnitTest` | Yes |
| Sample Compilation & Lint | `./gradlew :sample:lintDebug :sample:assembleDebug` | Yes |
| Android Instrumented UI + IME Suite | `./gradlew :pos-keyboard-compose:connectedDebugAndroidTest` | Yes (CI emulator matrix) |
