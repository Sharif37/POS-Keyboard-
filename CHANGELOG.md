# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- `PosKeyboardDefaults.gboardLightTheme()` / `gboardDarkTheme()` (plus their color, dimension, shape and typography parts) for a Gboard-like look.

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
