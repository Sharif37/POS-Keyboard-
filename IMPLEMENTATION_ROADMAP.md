# Implementation Roadmap: POSKeyBoard

This roadmap breaks the delivery of **POSKeyBoard v0.1.0** into six structured milestones, sequencing risk early (system IME suppression, text editing invariants, and pointer rollover) before layering full layouts, themes, sample apps, and Maven Central release automation.

---

## Roadmap Overview

```mermaid
flowchart LR
    M1["M1: Setup, Core Models & Numeric Keyboard"] --> M2["M2: Decimal Keyboard, Events & Input Integration"]
    M2 --> M3["M3: QWERTY Keyboard, Switching & Editing"]
    M3 --> M4["M4: Themes, Custom Layouts & Positioning"]
    M4 --> M5["M5: Sample POS App, Test Suite & Docs"]
    M5 --> M6["M6: CI/CD, Maven Central & 0.1.0 Release"]
```

---

## Milestone 1: Project Setup, Core Models & Numeric Keyboard

### Objectives
- Establish the multi-module Gradle Kotlin DSL build (`pos-keyboard-core`, `pos-keyboard-compose`, `sample`) with Version Catalog, `explicitApi()`, and code quality tooling.
- Implement core keyboard domain models and layout factories in `pos-keyboard-core`.
- Deliver the first working `NumericKeyboard` and rollover-safe `PosKeyButton` in `pos-keyboard-compose`.

### Tasks
1. Initialize Gradle wrapper, `settings.gradle.kts`, `gradle/libs.versions.toml`, and convention/root build setup (`Kotlin 2.2+`, `Compose BOM 2026.11.01`, `minSdk = 23`, `compileSdk = 36`/`37`).
2. Enable `kotlin { explicitApi() }`, `ktlint` / `detekt`, and `kotlinx-binary-compatibility-validator`.
3. Implement `pos-keyboard-core` base models: `KeyboardType`, `KeyRole`, `KeyAction`, `KeyDefinition`, `KeyboardRow`, `KeyboardPage`, `KeyboardLayout`, `KeyboardState`, `PosKeyEvent`, `KeyboardConfig`, `NumericConfig`.
4. Implement `NumericLayoutFactory` (3×4 grid, `TELEPHONE` vs `CALCULATOR` order, configurable `Clear`, `00`, `Hide`, and `Done` keys).
5. Implement `PosKeyButton` in `pos-keyboard-compose` using `pointerInput` (`ON_PRESS` / `ON_RELEASE`), rollover safety, hold-to-repeat Backspace coroutine, haptic feedback, and accessibility `Role.Button` semantics.
6. Implement `KeyboardGridRenderer` and `NumericKeyboard` composable + initial unit/UI tests.

### Dependencies
- All baseline decisions confirmed (`minSdk = 23`, `groupId = io.github.shayahok`, US English QWERTY default, `PosKeyboardView` in v0.1.0).

### Expected Deliverables
- Compilable 3-module Gradle project (`./gradlew check` passing).
- `pos-keyboard-core` numeric models + `NumericLayoutFactory`.
- `NumericKeyboard` composable rendering digits, Clear, Backspace, and Done with `< 16 ms` visual press feedback.

### Acceptance Criteria
- `./gradlew :pos-keyboard-core:test` passes all numeric layout and model tests.
- `./gradlew :pos-keyboard-compose:connectedCheck` (or Roborazzi/Compose test) verifies rapid sequential taps on `NumericKeyboard` without dropped rollover events.
- `explicitApi()` compiles cleanly with zero visibility warnings.

### Potential Technical Risks
- **Pointer rollover bugs** on rapid multi-finger taps in `PosKeyButton`. *Mitigation:* Write dedicated Compose UI multi-pointer press tests in M1 before adding more layouts.

---

## Milestone 2: Decimal Keyboard, Event Management & Input Integration

### Objectives
- Implement deterministic decimal validation and full `InputProcessor` text-editing logic in `pos-keyboard-core`.
- Implement `DecimalKeyboard`, `PosKeyboardController`, `SuppressSoftKeyboard` (`InterceptPlatformTextInput`), and `PosKeyboardField`.
- Prove reliable system IME suppression alongside cursor/selection and hardware scanner compatibility.

### Tasks
1. Implement `TextSnapshot`, `TextEditResult`, `InputValidator`, `DecimalValidator`, and `InputProcessor` in `pos-keyboard-core` (handling insertion, selection replacement, deletion, max length, decimal separator uniqueness, leading-zero auto-prefix, max decimal places, and optional negative sign).
2. Implement `DecimalLayoutFactory` and `DecimalKeyboard` composable.
3. Implement `SuppressSoftKeyboard` via `InterceptPlatformTextInput` + defensive `LocalSoftwareKeyboardController.current?.hide()`.
4. Implement `PosKeyboardController` (`show`, `hide`, `toggle`, `switchType`, `dispatchAction`, target registration).
5. Implement `TextFieldStateTarget` (`TextFieldState.edit { ... }`), `Modifier.posKeyboardTarget(...)`, and `PosKeyboardField` (both `TextFieldState` and `String`/`onValueChange` overloads, including PIN/password masking).
6. Implement `HardwareInputBridge` (`onPreviewKeyEvent` for USB HID barcode scanner `Enter`/`NumPadEnter` termination).

### Dependencies
- Milestone 1 complete.

### Expected Deliverables
- Pure JVM unit-tested `InputProcessor` and `DecimalValidator`.
- Working `DecimalKeyboard`, `PosKeyboardController`, `PosKeyboardField`, and `Modifier.posKeyboardTarget()`.
- Verified IME suppression on `BasicTextField` and Material 3 `OutlinedTextField`.

### Acceptance Criteria
- Tapping a `PosKeyboardField` shows the in-app keyboard and **never** opens Gboard/system IME across Android API 23–36+ emulators/devices.
- Cursor placement and drag selection inside `PosKeyboardField` work normally; typing replaces selected text; decimal constraints block invalid inputs (e.g., `12.34.5` or `12.345` when `maxDecimalPlaces = 2`) while allowing valid selection replacements.
- Simulated USB HID keyboard bursts + `Enter` fire `onHardwareScan` without inserting `\n`.

### Potential Technical Risks
- **IME priming race condition** when switching from an unsuppressed field to a suppressed `PosKeyboardField`. *Mitigation:* Trigger `softwareKeyboardController?.hide()` on focus entry and verify with UI tests.
- **Unicode surrogate pairs** when pressing Backspace mid-string. *Mitigation:* Use `BreakIterator` / surrogate-pair boundary checks in `InputProcessor` and `TextFieldBuffer`.

---

## Milestone 3: QWERTY Keyboard, Keyboard Switching & Text Editing Support

### Objectives
- Deliver a responsive, POS-ergonomic `QwertyKeyboard` supporting Shift/Caps Lock, symbols/numeric switching, optional number row, and pluggable layout providers.
- Enable seamless automatic switching between `NUMERIC`, `DECIMAL`, and `QWERTY` as focus moves across fields.

### Tasks
1. Implement `ShiftState` (`OFF`, `SHIFT_ONCE`, `CAPS_LOCK`) and `QwertyLayoutFactory` (`ALPHA`, `SYMBOLS_PRIMARY`, `SYMBOLS_SECONDARY` pages, optional `1–0` top number row, configurable `QwertyLayoutProvider`).
2. Implement `QwertyKeyboard` composable with Shift single-tap, double-tap/long-press Caps Lock, Space bar, Enter/Done, and `?123` / `#+=` switching.
3. Integrate `PosKeyboard` unified dispatcher composable driven by `PosKeyboardController`.
4. Enhance `PosKeyboardController` for multi-field focus transitions (`Numeric` -> `Decimal` -> `Qwerty` -> system IME opt-out field) with `resetShiftOnFieldChange`.
5. Implement TalkBack accessibility semantics (`stateDescription` on Shift/Caps, `contentDescription` on icon keys, password-safe key announcement hook).

### Dependencies
- Milestone 2 complete.

### Expected Deliverables
- Full `QwertyKeyboard` + `PosKeyboard` unified composable.
- Smooth multi-field keyboard switching without flicker or lost focus.

### Acceptance Criteria
- `SHIFT_ONCE` automatically returns to `OFF` after typing 1 alphabetic character; double-tap or long-press activates `CAPS_LOCK`.
- Switching focus between PIN (Numeric), Price (Decimal), and Customer Name (QWERTY) fields updates the visible keyboard layout within 1 frame without invoking the system IME.
- TalkBack reads key labels, button roles, and Shift/Caps toggle states accurately.

### Potential Technical Risks
- **QWERTY row cramming** on small portrait screens vs over-stretching on 15"–22" landscape tablets. *Mitigation:* Weighted `Row` cells with `maxKeyboardWidth` centering/docking and responsive `PosKeyboardDimensions`.

---

## Milestone 4: Custom Themes, Custom Layouts & Keyboard Positioning

### Objectives
- Complete the `PosKeyboardTheme` customization system and Kotlin `keyboardLayout { ... }` DSL.
- Implement all four `KeyboardPresentationMode` variants (`BottomAnchored`, `Floating`, `Inline`, `FullScreen`) inside `PosKeyboardHost` and `PosKeyboardDialogHost`.

### Tasks
1. Finalize `PosKeyboardTheme`, `PosKeyboardColors`, `PosKeyboardDimensions`, `PosKeyboardShapes`, `PosKeyboardTypography`, `PosKeyboardIcons`, and built-in presets (e.g., `PosKeyboardDefaults.lightTheme()`, `darkTheme()`, `highContrastTheme()`).
2. Implement `keyboardLayout { ... }` DSL in `pos-keyboard-core` + `CustomKeyboard` composable + `keyContent` slot override API.
3. Implement `PosKeyboardHost` positioning modes:
   - `BottomAnchored` (push vs overlay, animated slide/fade).
   - `Floating` (drag handle, `detectDragGestures`, parent-bounds clamping, rotation-safe relative/clamped offset).
   - `Inline` (direct composable placement guidance & state binding).
   - `FullScreen` (kiosk panel with optional live input preview bar).
4. Implement `PosKeyboardDialogHost` / `SuppressSoftKeyboard` recipe for Compose `Dialog` / `ModalBottomSheet` windows.
5. Implement `PosKeyboardView` (`AbstractComposeView`) and `attachTo(editText: EditText)` helper (disabling `showSoftInputOnFocus` and wiring cursor/selection edits) for XML View-system compatibility.
6. Verify `rememberSaveable` state survival across orientation and window size changes.

### Dependencies
- Milestone 3 complete.

### Expected Deliverables
- Complete theming engine, layout DSL, `CustomKeyboard`, and `PosKeyboardHost` with all 4 positioning modes.

### Acceptance Criteria
- Floating keyboard drags smoothly and remains within visible parent bounds after dragging or rotating the device.
- Developers can hide individual keys, change corner radius/colors/typography/heights, and build a custom quick-cash layout in < 25 lines of Kotlin.
- Configuration change (portrait <-> landscape) preserves text, cursor position, visibility, and active keyboard type.

### Potential Technical Risks
- **Floating offset out-of-bounds** after rotating from landscape to portrait. *Mitigation:* Clamp `IntOffset` inside `onSizeChanged` / layout bounds calculation whenever container size changes.

---

## Milestone 5: Sample POS Application, Automated Tests & Documentation

### Objectives
- Build a realistic, polished `sample` POS Android application showcasing all 7 target POS scenarios.
- Complete the full automated test suite (unit, Compose UI, accessibility, orientation, hardware/scanner simulation) and developer documentation.

### Tasks
1. Build `sample` app screens covering all 7 required POS workflows:
   - Scenario 1: Cashier login (masked 4–6 digit numeric PIN keyboard).
   - Scenario 2: Product catalog search (QWERTY + number row + USB scanner simulation).
   - Scenario 3: Line-item quantity modal/editor (Numeric keyboard).
   - Scenario 4: Product price / custom discount entry (Decimal keyboard).
   - Scenario 5: Customer name & phone entry (QWERTY <-> Numeric switching).
   - Scenario 6: Checkout payment / tendered amount (Decimal + custom `$10/$20/EXACT` layout + Floating/Bottom toggle).
   - Scenario 7: Multi-field POS order screen demonstrating seamless field-to-field switching, Inline vs Bottom vs Floating vs FullScreen switcher, and Dark/High-Contrast theme switcher.
2. Expand `pos-keyboard-core` and `pos-keyboard-compose` tests to meet coverage gates (including `apiCheck` baseline generation via `./gradlew apiDump`).
3. Write `README.md` (with quickstart, GIFs/screenshots placeholders, M3 interop guide, scanner guide, dialog guide) and full KDoc on every public symbol.

### Dependencies
- Milestone 4 complete.

### Expected Deliverables
- Installable `sample` POS APK demonstrating real-world integration.
- Passing comprehensive test suite + baseline `.api` files.
- Complete `README.md` and KDoc documentation.

### Acceptance Criteria
- All 7 POS scenarios function end-to-end without system IME ever popping up unexpectedly.
- `./gradlew check` and instrumented Compose UI tests pass across phone and tablet emulator profiles.
- Dokka generates clean HTML documentation with zero broken links or undocumented public APIs.

### Potential Technical Risks
- **Device-specific quirks** on physical POS hardware vs stock Android emulators. *Mitigation:* Include a "Diagnostics / Scanner & IME Test" screen in `sample` and a Device Compatibility GitHub issue template.

---

## Milestone 6: CI/CD, Maven Central Publishing & Open-Source Release (`0.1.0`)

### Objectives
- Configure automated GitHub Actions pipelines for PR verification, ABI checking, Dokka generation, and tagged Maven Central releases.
- Publish `pos-keyboard-core:0.1.0` and `pos-keyboard-compose:0.1.0` to Maven Central and announce the open-source release.

### Tasks
1. Finalize open-source governance files: `LICENSE` (Apache 2.0), `NOTICE`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, `CHANGELOG.md`, issue templates, and PR template.
2. Configure `com.vanniktech.maven.publish` + Dokka + GPG signing in Gradle.
3. Verify Sonatype Central Portal namespace and perform dry-run publication (`publishToMavenLocal` and staging verification).
4. Set up `.github/workflows/ci.yml` (build, lint, unit tests, `apiCheck`, emulator Compose UI tests) and `.github/workflows/release.yml` (triggered on `v*` tags -> `publishToMavenCentral` + GitHub Release).
5. Tag `v0.1.0`, publish to Maven Central, and verify consumption in a clean external test project.

### Dependencies
- Milestone 5 complete; Sonatype Central Portal account, verified namespace, and GPG key configured in GitHub Secrets.

### Expected Deliverables
- Live Maven Central artifacts (`pos-keyboard-core:0.1.0` and `pos-keyboard-compose:0.1.0`).
- Green CI/CD workflows and published GitHub `v0.1.0` release.

### Acceptance Criteria
- A brand-new Android project can declare `implementation("io.github.shayahok:pos-keyboard-compose:0.1.0")` from `mavenCentral()` and build/run cleanly.
- All CI checks pass on `main` and `v0.1.0` tag.

### Potential Technical Risks
- **Sonatype Central Portal verification delays or GPG secret formatting issues** in GitHub Actions. *Mitigation:* Verify namespace and test GPG in-memory key secrets well ahead of the `v0.1.0` tag.
