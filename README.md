# POSKeyBoard

An in-app Android keyboard library for **point-of-sale, kiosk and self-service** apps, built with Kotlin and Jetpack Compose.

POSKeyBoard runs inside your own UI. It needs no `InputMethodService`, never opens the Android system keyboard, and keeps focus, caret, selection, accessibility and hardware keyboard / USB barcode scanner input working.

| Module | What it is |
| :--- | :--- |
| `pos-keyboard-core` | Pure Kotlin/JVM: key models, layouts (numeric, decimal, QWERTY, custom DSL), `InputProcessor`, validators, shift state machine, scanner detector. |
| `pos-keyboard-compose` | Compose UI: `PosKeyboardHost`, `PosKeyboardField`, keyboards, theming, IME suppression, `PosKeyboardView` for XML. |
| `sample` | A POS demo app with 7 real-world scenarios. |

Requirements: `minSdk 23` (compiled against API 36, tested on Android 6 through Android 17), Compose BOM, Kotlin 2.2+. The libraries do **not** depend on Material 3.

## Screenshots

Captured from the `sample` app on a Pixel 7 (Android 17). Regenerate them with
`./gradlew :sample:installDebug :sample:installDebugAndroidTest` and
`adb shell am instrument -w -e class io.github.sharif37.poskeyboard.sample.ScreenshotsTest -e screenshots true io.github.sharif37.poskeyboard.sample.test/androidx.test.runner.AndroidJUnitRunner`.

| Masked numeric PIN | Decimal price entry |
| :---: | :---: |
| ![Numeric keyboard with masked PIN](docs/screenshots/01-numeric-masked-pin.png) | ![Decimal keyboard](docs/screenshots/02-decimal-price.png) |

| QWERTY with Shift | Symbols page (`?123`) |
| :---: | :---: |
| ![QWERTY keyboard](docs/screenshots/03-qwerty-search.png) | ![QWERTY symbols page](docs/screenshots/04-qwerty-symbols.png) |

| Custom quick-tender layout | Floating (draggable) |
| :---: | :---: |
| ![Custom cash tender keyboard](docs/screenshots/05-custom-quick-tender.png) | ![Floating keyboard](docs/screenshots/06-floating-keyboard.png) |

| Full-screen with input preview | Dark theme |
| :---: | :---: |
| ![Full-screen keyboard](docs/screenshots/07-fullscreen-preview.png) | ![Dark theme](docs/screenshots/08-dark-theme.png) |

| High-contrast theme | Sample app home |
| :---: | :---: |
| ![High-contrast theme](docs/screenshots/09-high-contrast-theme.png) | ![Sample app](docs/screenshots/00-sample-home.png) |

| Gboard-style light | Gboard-style dark |
| :---: | :---: |
| ![Gboard-style light theme](docs/screenshots/10-gboard-like-theme.png) | ![Gboard-style dark theme](docs/screenshots/11-gboard-like-dark-theme.png) |

## Install

```kotlin
// build.gradle.kts
dependencies {
    implementation("io.github.sharif37:pos-keyboard-compose:0.2.0")
}
```

`pos-keyboard-core` is pulled in transitively.

## Quick start (5 lines)

```kotlin
@Composable
fun CheckoutScreen() {
    val amount = rememberTextFieldState()
    PosKeyboardHost {                                   // hosts content + keyboard, suppresses the system IME
        PosKeyboardField(                               // focus it and the matching keyboard appears
            state = amount,
            keyboardType = KeyboardType.DECIMAL,
            decimalConfig = DecimalConfig(maxDecimalPlaces = 2)
        )
    }
}
```

`PosKeyboardField` also has a `value` / `onValueChange` overload for code that has not moved to `TextFieldState`.

### Keyboard types

| `KeyboardType` | Keys |
| :--- | :--- |
| `NUMERIC` | `0`-`9`, Backspace (hold to repeat), Clear, Done, optional `00` / Hide. PIN friendly (`isMasked = true`). |
| `DECIMAL` | Numeric keys plus a configurable `.` / `,` separator. Enforces `maxDecimalPlaces`, `maxIntegerDigits`, `allowNegative`, `autoPrefixLeadingZero`. |
| `QWERTY` | Letters, Shift (tap = one capital, double tap / long press = Caps Lock), `?123` / `#+=` symbol pages, Space, optional `1`-`0` number row. |
| `CUSTOM` | Anything you define with the `keyboardLayout { }` DSL. |

Moving focus between fields of different types switches the keyboard automatically.

## Material 3 interop

Any text field backed by a `TextFieldState` can become a target, including Material 3's `OutlinedTextField`:

```kotlin
PosKeyboardHost(controller = controller) {
    val sku = rememberTextFieldState()
    OutlinedTextField(
        state = sku,
        label = { Text("SKU / Barcode") },
        modifier = Modifier.posKeyboardTarget(
            state = sku,
            keyboardType = KeyboardType.NUMERIC,
            onHardwareScan = { code -> lookupProduct(code) }
        )
    )
}
```

The host suppresses the system keyboard for every field inside it. A field can opt back in with `useSystemKeyboard = true`.

## Presentation modes

```kotlin
PosKeyboardHost(presentationMode = KeyboardPresentationMode.BottomAnchored())            // default, pushes content up
PosKeyboardHost(presentationMode = KeyboardPresentationMode.BottomAnchored(overlayContent = true))
PosKeyboardHost(presentationMode = KeyboardPresentationMode.Floating(width = 420.dp))    // draggable, clamped to the host
PosKeyboardHost(presentationMode = KeyboardPresentationMode.Inline)                      // directly below the content
PosKeyboardHost(presentationMode = KeyboardPresentationMode.FullScreen())                // with input preview header
```

Dialogs are separate windows, so use `PosKeyboardDialogHost { ... }` (or wrap your own dialog / bottom-sheet content in `SuppressSoftKeyboard { ... }`).

### Tablet POS setup

```kotlin
PosKeyboardHost(
    presentationMode = KeyboardPresentationMode.BottomAnchored(
        maxHeightFraction = 0.45f,          // a full QWERTY never takes more than 45% of the screen
        compactNumericWidth = 360.dp        // number / money / PIN keypads docked bottom-right
    )
) { AppContent() }
```

Back hides the keyboard (and clears focus) before your own back handlers run, and a tap on empty content does the same.
Turn either off with `dismissOnBack = false` / `dismissOnOutsideTap = false`.

### Existing `TextFieldValue` fields

```kotlin
var value by remember { mutableStateOf(TextFieldValue()) }
BasicTextField(
    value = value,
    onValueChange = { value = it },
    visualTransformation = PasswordVisualTransformation(),
    modifier = Modifier.posKeyboardTarget(value, { value = it }, KeyboardType.NUMERIC, isMasked = true)
)
```

Per-field QWERTY rules: `qwertyConfig = QwertyConfig(variant = QwertyVariant.EMAIL)` for email addresses, or
`QwertyConfig(submitInsertsNewline = true)` for notes.

`rememberPosKeyboardController()` survives configuration changes (type, shift state and page).

## Standalone, event-driven keyboards

```kotlin
NumericKeyboard(
    config = NumericConfig(showDoubleZeroKey = true, submitLabel = "ADD"),
    onKeyEvent = { event ->
        when (event) {
            is PosKeyEvent.CharacterInput -> append(event.text)
            is PosKeyEvent.Backspace -> deleteLast()
            is PosKeyEvent.Clear -> reset()
            is PosKeyEvent.Submit -> commit()
            else -> Unit
        }
    }
)
```

`DecimalKeyboard`, `QwertyKeyboard`, `CustomKeyboard` and the unified `PosKeyboard(type, controller)` work the same way.

## Custom layouts

```kotlin
val tender = keyboardLayout("cash_tender") {
    page {
        row { key("1"); key("2"); key("3"); customKey("exact", "EXACT", "EXACT_TENDER") }
        row { key("4"); key("5"); key("6"); customKey("cash_10", "$10", "QUICK_CASH", "10") }
        row { key("7"); key("8"); key("9"); customKey("cash_20", "$20", "QUICK_CASH", "20") }
        row { key("."); key("0"); backspaceKey(); submitKey("PAY") }
    }
}
// react to PosKeyEvent.CustomAction(keyId, actionId, payload) in PosKeyboardHost(onKeyEvent = ...)
```

Keys honor `weight`, `isVisible` and `isEnabled`. Replace the content of any key with the `keyContent` slot of `CustomKeyboard` / `PosKeyboard`.

## Theming

```kotlin
val theme = PosKeyboardDefaults.theme().let {
    it.copy(
        colors = it.colors.copy(submitKeyBackground = Color(0xFF0057B8)),
        dimensions = it.dimensions.copy(numericKeyHeight = 80.dp),
        shapes = it.shapes.copy(keyShape = RoundedCornerShape(12.dp))
    )
}
PosKeyboardHost(theme = theme) { /* ... */ }
```

Presets: `lightTheme()`, `darkTheme()`, `highContrastTheme()`, and Gboard-style `gboardLightTheme()` / `gboardDarkTheme()` (an approximation of Gboard's look: flat keys, light lettering, blue action key; not a copy and it does not follow the system's Material You palette). Default numeric keys are `64.dp` high and every key is at least 48dp tall (letter keys on narrow phones are narrower than 48dp wide, as on any QWERTY keyboard).

## XML / View system

```xml
<EditText android:id="@+id/quantity" android:inputType="number" ... />
<io.github.sharif37.poskeyboard.compose.ui.PosKeyboardView
    android:id="@+id/pos_keyboard"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

```kotlin
findViewById<PosKeyboardView>(R.id.pos_keyboard)
    .attachTo(findViewById(R.id.quantity), KeyboardType.NUMERIC)
```

`attachTo` sets `showSoftInputOnFocus = false`, shows the keyboard on focus and keeps caret/selection in sync. Several `EditText`s can share one view; `detach()` restores them.

## Barcode scanners and hardware keyboards

USB / Bluetooth HID scanners type the barcode and press Enter. Pass `onHardwareScan`:

```kotlin
PosKeyboardField(
    state = search,
    keyboardType = KeyboardType.QWERTY,
    onHardwareScan = { code -> addToCart(code) },
    hardwareInputConfig = HardwareInputConfig(interKeyTimeoutMs = 100, minScanLength = 3)
)
```

* A burst (keystroke gaps <= `interKeyTimeoutMs`, at least `minScanLength` characters) ended by Enter / Numpad Enter calls `onHardwareScan` **once** with the exact string.
* The terminator key is always consumed, so no newline leaks into single-line fields. Slow human typing + Enter calls `onSubmit` instead.
* Characters pass through normally, so the scanned code also appears in the field, and Backspace / arrow keys keep working next to on-screen taps.
* Change `terminatorKeys` to support scanners that end with Tab.

## Accessibility

Every key exposes `Role.Button`, a content description and a >= 48dp tall target; Shift / Caps Lock expose a dynamic `stateDescription`. For masked fields (`isMasked = true`) the field is a password node with masked text, the full-screen preview is masked, and digit keys do not announce the digit in their click hint.

## Build, test, docs

```bash
./gradlew check                                   # unit tests, lint, API check
./gradlew :pos-keyboard-compose:connectedDebugAndroidTest   # device/emulator UI + IME tests
./gradlew :sample:connectedDebugAndroidTest       # sample scenario tests
./gradlew :pos-keyboard-core:dokkaGeneratePublicationHtml :pos-keyboard-compose:dokkaGeneratePublicationHtml
```

Keep the screen on and unlocked while running instrumented tests. Planning documents: `ARCHITECTURE.md`, `API_DESIGN.md`, `TESTING_STRATEGY.md`.

## License

Apache License 2.0.
