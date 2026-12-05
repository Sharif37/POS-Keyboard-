# Technical Decisions & Architecture Trade-Offs (ADRs)

This document records the research findings and architectural decisions for **POSKeyBoard**. Every major decision documents the recommendation, alternatives considered, advantages, disadvantages, and risks.

---

## TD-01: Existing Open-Source Library Evaluation (Build vs. Reuse/Extend)

### Investigation Summary
We evaluated existing open-source Android in-app keyboard repositories and libraries:
1. **`kerimovscreations/android-keyboard-in-app`** (MIT License): Compose-based secure in-app keyboard supporting QWERTY, numeric, decimal, and phone layouts. Built primarily as a security/anti-keylogger demo/component rather than a POS-focused, controller-driven library with `TextFieldState` editing, validation, rollover tap handling, floating/inline/fullscreen modes, or Maven Central binary-compatibility guarantees.
2. **`davidmigloz/number-keyboard`** (Apache 2.0 License): KMP Compose number keyboard library. Focused strictly on a simple numeric pad; lacks QWERTY, decimal rules engine, `InterceptPlatformTextInput` field integration, focus-based keyboard switching, or custom layout DSLs.
3. **`Firozmemon/Android-Custom-Keyboard` / `IBRUTALI/KeyboardApp` / `swarajsaaj/Numpad_Keyboard_Android`**: Sample/reference projects or legacy View-system numpads, unsuited as dependencies for a modern production library.
4. **`florisboard/florisboard` / `dessalines/thumb-key`**: System-wide `InputMethodService` keyboards—architecturally incompatible with an in-app, zero-IME POS library.

### Decision: Build a Clean, Native Library Inspired by Ecosystem Lessons
- **Why Recommended:** None of the existing projects satisfy the combined requirements of POS ergonomics (rollover pointer input, large targets, scanner coexistence), modern Compose `TextFieldState` + `InterceptPlatformTextInput` suppression, flexible positioning modes, and Apache 2.0 production library standards.
- **Alternatives Considered:** Forking `kerimovscreations/android-keyboard-in-app` or wrapping `davidmigloz/number-keyboard`.
- **Advantages:** Clean Apache 2.0 licensing from day one, zero legacy technical debt, `explicitApi()` & ABI stability, and exact alignment with `TextFieldState` and POS workflows.
- **Disadvantages:** Higher initial implementation effort for layout factories and QWERTY state machines.
- **Risks:** Reimplementing subtle text-editing edge cases (selection, Unicode surrogates). *Mitigation:* Delegate actual buffer mutation to Compose `TextFieldBuffer` via `TextFieldState.edit { ... }` and thoroughly unit-test `InputProcessor` on JVM.

---

## TD-02: System Software Keyboard Suppression Strategy

### Investigation Summary
- Legacy Compose (`LocalTextInputService provides null`) is **deprecated** in Compose 1.7+ and does not reliably suppress IME sessions for `TextFieldState`-backed `BasicTextField` components.
- Modern Compose (`1.7`–`1.13+`) provides `InterceptPlatformTextInput(interceptor = { request, nextHandler -> ... })`. Calling `awaitCancellation()` halts the IME connection without removing focus, cursor rendering, selection handles, or hardware key dispatch.

### Decision: `InterceptPlatformTextInput` + Defensive `SoftwareKeyboardController.hide()`
- **Why Recommended:** Official, supported Jetpack Compose mechanism for intercepting platform IME requests while preserving full focus, selection, and `TextFieldState` editing.
- **Alternatives Considered:**
  1. `LocalTextInputService provides null`: Deprecated and broken on modern `BasicTextField(state = ...)`.
  2. `Modifier.focusProperties { canFocus = false }` / `readOnly = true`: Destroys focus, cursor visibility, text selection, and hardware barcode scanner input.
  3. Custom `InputMethodService`: Explicitly prohibited; violates zero-OS-configuration requirement.
- **Advantages:** Works on `BasicTextField` and Material 3 `TextField`/`OutlinedTextField`; preserves blinking cursor, copy/paste/selection handles, and USB HID scanner input; supports dynamic per-field opt-out (`useSystemKeyboard = true`).
- **Disadvantages:** `InterceptPlatformTextInput` only applies within its Compose hierarchy subtree (so `Dialog` windows require wrapping their own content in `SuppressSoftKeyboard`).
- **Risks:** Mixed screens (switching from a system-keyboard field to a suppressed POS field) can occasionally leave the OS IME briefly visible on certain OEM ROMs. *Mitigation:* Call `LocalSoftwareKeyboardController.current?.hide()` on focus gain of suppressed fields, and document `SuppressSoftKeyboard` for `Dialog` / `ModalBottomSheet` roots.

---

## TD-03: Primary Text Input & Cursor Management API

### Decision: `TextFieldState` Primary + `String`/`onValueChange` Convenience Adapter
- **Why Recommended:** `TextFieldState` (stable in Compose Foundation) eliminates parent recomposition on every keystroke, natively manages `TextRange` selection/cursor, and provides atomic `state.edit { replace(selection.min, selection.max, text) }` mutations.
- **Alternatives Considered:** Supporting only legacy `TextFieldValue` or `String` + `onValueChange`.
- **Advantages:** Cursor positioning, selection replacement, and undo/cursor invariants are handled by Compose Foundation itself; zero race conditions during fast typing or barcode scans.
- **Disadvantages:** Some existing host apps still store `String` in ViewModels. *Mitigation:* Provide a `String` + `onValueChange` overload on `PosKeyboardField` backed by an internal synchronized `TextFieldState`.
- **Risks:** `String` overload cannot preserve external selection state if the host mutates the string unpredictably outside the field. *Mitigation:* Document `TextFieldState` as the recommended production API.

---

## TD-04: Module Packaging (`pos-keyboard-core` as Pure Kotlin JVM vs. Android AAR)

### Decision: `pos-keyboard-core` as Pure Kotlin JVM (`kotlin("jvm")`), `pos-keyboard-compose` as Android Library (`com.android.library` AAR)
- **Why Recommended:** `pos-keyboard-core` has zero Android framework dependencies (`Context`, `View`, `Parcelable`, `Compose`). Building it as a pure Kotlin JVM module (`Java 11` bytecode) enables sub-second JUnit 5/4 unit tests without Robolectric or emulators, guarantees strict architectural isolation, and keeps the door open for future Kotlin Multiplatform (Desktop/iOS POS) expansion. `pos-keyboard-compose` is published as an Android Library AAR that transitively brings `pos-keyboard-core`.
- **Alternatives Considered:** Making `pos-keyboard-core` an Android Library AAR (`com.android.library`).
- **Advantages:** Faster CI feedback, zero risk of accidental Android/Compose coupling in core models, clean Maven Central POM graph.
- **Disadvantages:** Android-specific resources (`strings.xml`, `Parcelable`) cannot live in `pos-keyboard-core`. *Mitigation:* Plain Kotlin data classes and `StateSaver` in `pos-keyboard-compose` handle Android state saving cleanly.
- **Risks:** None; Maven Central resolves JAR + AAR transitive dependencies seamlessly in Gradle.

---

## TD-05: Minimum Android API Level & Dependency Baseline

### Research Findings
- Starting with **`androidx.compose.foundation` 1.9.0** (and continuing in Compose BOM `2026.11.01` / Compose `1.13.x`), AndroidX raised the default Compose `minSdk` from `21` to **`23` (Android 6.0)**. Using `minSdk = 21` with modern Compose BOM causes manifest merger failures.

### Decision: `minSdk = 23`, `compileSdk = 36` (or `37`), Compose BOM `2026.11.01`, Kotlin `2.2.x`
- **Why Recommended:** Aligns with current AndroidX/Compose Foundation baselines without pinning obsolete 2024 Compose versions; covers Android 6.0 through Android 16+, which accounts for virtually all commercial Android POS hardware in deployment.
- **Alternatives Considered:** Pinning Compose BOM to 2024 (`1.7.x`) to support `minSdk = 21` (Android 5.0).
- **Advantages:** Access to stabilized `TextFieldState`, `InterceptPlatformTextInput`, performance improvements, and active security/bug fixes from Google.
- **Disadvantages:** Drops Android 5.0–5.1 (API 21–22) devices.
- **Risks:** A small number of legacy ultra-old POS terminals might run Android 5.1. *Mitigation:* Flagged in `PROJECT_OVERVIEW.md` for stakeholder confirmation before Milestone 1.

---

## TD-06: UI Toolkit Layering (Compose Foundation vs. Material 3)

### Decision: Build `pos-keyboard-compose` on `androidx.compose.foundation` + `ui` Only (Zero Material 3 Dependency)
- **Why Recommended:** A reusable open-source UI library should never force `androidx.compose.material3` (or `material-icons-extended`) onto consumers who may use Material 2, Material 3, or a bespoke POS design system.
- **Alternatives Considered:** Using Material 3 `Surface`, `FilledTonalButton`, `MaterialTheme`, and `Icons.AutoMirrored.Filled.Backspace`.
- **Advantages:** Smaller AAR footprint, zero Material theme version conflicts, deterministic styling via `PosKeyboardTheme` (`CompositionLocal`), and lightweight hand-authored vector `ImageVector`s for standard keyboard icons.
- **Disadvantages:** `PosKeyboardField` must render its default container border/placeholder via Foundation (`Box`, `border`, `BasicTextField`) rather than inheriting `OutlinedTextField`. *Mitigation:* Provide `decorationBox` slot on `PosKeyboardField` AND `Modifier.posKeyboardTarget()` so developers can attach Material 3 `OutlinedTextField` directly in 1 line.
- **Risks:** Default `PosKeyboardTheme` looks clean/neutral rather than inheriting dynamic Material You colors automatically unless the host app maps `MaterialTheme.colorScheme` into `PosKeyboardTheme`. *Mitigation:* Provide clear 10-line Material 3 theme mapping recipe in `README.md` and `sample`.

---

## TD-07: Touch Handling & Rollover Input Architecture

### Decision: Custom `pointerInput` Gesture Detector with `KeyTriggerMode.ON_PRESS` Default
- **Why Recommended:** Standard `Modifier.clickable` triggers on touch-up (`ACTION_UP`) and cancels if a cashier's finger slides slightly or overlaps a second tap (rollover) during high-speed numeric entry.
- **Alternatives Considered:** `Modifier.clickable` or `Modifier.combinedClickable`.
- **Advantages:** Immediate `< 16 ms` press-down response for rapid multi-digit pricing/PIN entry; built-in press-and-hold repeat coroutine for Backspace; configurable `ON_RELEASE` mode for accessibility/kiosk scenarios where users slide-to-cancel.
- **Disadvantages:** Slightly more complex pointer state code to maintain and test.
- **Risks:** Accessibility tools (TalkBack) activate elements via `SemanticsActions.OnClick` rather than raw pointer events. *Mitigation:* Explicitly attach `Modifier.semantics { role = Role.Button; onClick(label = ...) { onTrigger(); true } }` so TalkBack double-tap triggers the exact same action path.

---

## TD-08: USB HID Barcode Scanner & Hardware Keyboard Coexistence

### Investigation Summary
USB and Bluetooth HID barcode scanners emulate physical keyboards, bursting ASCII characters at high speed followed by `KEYCODE_ENTER` (or `KEYCODE_NUMPAD_ENTER` / `KEYCODE_TAB`).

### Decision: Non-Blocking `HardwareInputBridge` via `Modifier.onPreviewKeyEvent`
- **Why Recommended:** Because `InterceptPlatformTextInput` only blocks the *software* IME, hardware key events still arrive naturally at the focused `BasicTextField`. Wrapping the target field with `onPreviewKeyEvent` intercepts `Key.Enter` / `Key.NumPadEnter` on `ACTION_DOWN` before `BasicTextField` inserts a newline, forwarding the scanned buffer cleanly to `onHardwareScan` / `onSubmit`.
- **Alternatives Considered:** Reading `android.hardware.usb.UsbManager` directly (requires USB host permissions and breaks scanner-agnostic plug-and-play).
- **Advantages:** Zero permissions, works with any USB or Bluetooth HID scanner, and avoids dropping rapid scanner characters (by keeping `onValueChange` lightweight and triggering lookup only on terminating `Enter`).
- **Risks:** Some scanners are configured with a `TAB` suffix instead of `ENTER`, or send rapid events while no field has focus. *Mitigation:* Make terminator keys configurable (`Set<Key>`) in `HardwareInputBridge` and demonstrate auto-focus patterns in `sample`.

---

## TD-09: Maven Central Distribution Toolchain

### Investigation Summary
Legacy Sonatype OSSRH (`s01.oss.sonatype.org`) was deprecated/sunset in favor of the **Sonatype Central Portal** (`central.sonatype.com`).

### Decision: `com.vanniktech.maven.publish` + `org.jetbrains.dokka` + `kotlinx-binary-compatibility-validator`
- **Why Recommended:** `vanniktech/gradle-maven-publish-plugin` natively supports Sonatype Central Portal (`publishToMavenCentral(automaticRelease = true)`), Android AAR + Kotlin JVM JAR packaging, GPG in-memory signing for GitHub Actions, and automatic Dokka Javadoc JAR bundling.
- **Alternatives Considered:** Raw Gradle `maven-publish` plugin with manual bundle zipping and `curl` upload scripts.
- **Advantages:** Industry standard across Kotlin/Android OSS; minimal Gradle boilerplate; CI-friendly.
- **Disadvantages:** Requires Sonatype Central Portal namespace verification (DNS TXT or GitHub verification) prior to first release.
- **Risks:** Misconfigured POM metadata or missing GPG keys blocking release day. *Mitigation:* Test `publishToMavenLocal` in Milestone 1 and dry-run Central Portal upload prior to `0.1.0`.
