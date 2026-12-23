# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.3.1] - 2026-12-23

### Fixed
- The keyboard stayed open when its focused field left the screen (for example its sheet or dialog closed). Compose
  clears focus before the field is disposed, so the field never detached; it now detaches and the keyboard hides.

## [0.3.0] - 2026-12-23

### Added
- `PosKeyboardController.keyboardBounds`: where the docked keyboard is drawn, in window coordinates, or `null` while it
  is not on screen.
- `Modifier.posKeyboardPadding()`: pads an element at the bottom by the part of it that an overlaid keyboard covers
  (`BottomAnchored(overlayContent = true)`), like `imePadding()` for the system keyboard. Content beside a compact
  keypad is not padded. Put it on a fixed-size container (for example before `verticalScroll`) so a focused field
  scrolls above the keyboard, or on a full-height box that centers a dialog card.

## [0.2.1] - 2026-12-23

### Fixed
- `pos-keyboard-compose` consumer ProGuard rules used a `//` comment, which R8 rejects (`Expected char '-'`), so every app that minified with the library failed its release build. The file now uses `#`.

## [0.2.0] - 2026-12-22

### Added
- `PosKeyboardDefaults.gboardLightTheme()` / `gboardDarkTheme()` (plus their color, dimension, shape and typography parts) for a Gboard-like look.
- `PosKeyboardHost(dismissOnBack = true)`: while the keyboard is visible, Back hides it and clears focus before any
  other back handler (also inside `PosKeyboardDialogHost`, so the first Back no longer closes the dialog).
- `PosKeyboardHost(dismissOnOutsideTap = true)`: a tap on content that nothing handles hides the keyboard and clears
  focus. Taps on fields, buttons and scrolls keep it open.
- `KeyboardPresentationMode.BottomAnchored(maxHeightFraction)`: caps the keyboard at a share of the host height by
  shrinking key rows (never below 40dp). `PosKeyboard(maxKeyboardHeight)` does the same for a controller-driven keyboard.
- `KeyboardPresentationMode.BottomAnchored(compactNumericWidth, compactAlignment)`: docks numeric, decimal and custom
  keypads as a narrow panel (bottom-right by default) while QWERTY stays full width.
- `Modifier.posKeyboardTarget(value: TextFieldValue, onValueChange, …)` and `TextFieldValueTarget` for an existing
  `BasicTextField(value: TextFieldValue)`, including fields with a `VisualTransformation`. Keys edit at the field's caret
  and selection; the field stays the owner of the text.
- `QwertyConfig.variant = QwertyVariant.EMAIL` (`@`, `.`, `.com` on the letters bottom row) and
  `QwertyConfig.submitInsertsNewline` for multi-line fields.
- Per-field QWERTY rules: `PosKeyboardTarget.qwertyConfig` and a `qwertyConfig` parameter on both `posKeyboardTarget`
  modifiers.

### Changed
- `pos-keyboard-compose` depends on `androidx.activity:activity-compose` (for `BackHandler`).
- `BottomAnchored` hosts fill the size their parent allows (they used to wrap their content in overlay mode).

## [0.1.0] - 2026-12-07

### Added
- `pos-keyboard-core`: key/layout models, `NumericLayoutFactory`, `DecimalLayoutFactory`, `QwertyLayoutFactory`,
  `keyboardLayout { }` DSL, `InputProcessor` with `DecimalValidator` / `MaxLengthValidator` /
  `CompositeValidator`, Shift / Caps Lock state machine, `HardwareScanDetector`.
- `pos-keyboard-compose`: `NumericKeyboard`, `DecimalKeyboard`, `QwertyKeyboard`, `CustomKeyboard`,
  unified `PosKeyboard`, `PosKeyboardHost` (bottom, floating, inline, full-screen), `PosKeyboardDialogHost`,
  `PosKeyboardField`, `Modifier.posKeyboardTarget`, system keyboard suppression, `PosKeyboardController`,
  hardware keyboard / HID scanner bridge, theming (`light`, `dark`, `highContrast`) and `PosKeyboardView`
  for XML layouts.
- `sample` app with seven real-world POS scenarios.
