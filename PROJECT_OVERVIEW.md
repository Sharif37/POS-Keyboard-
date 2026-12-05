# Project Overview: POSKeyBoard

**Version:** 0.1.0-planning  
**License:** Apache License 2.0  
**Target Platform:** Native Android (Kotlin + Jetpack Compose)  
**Distribution:** Maven Central (`pos-keyboard-core`, `pos-keyboard-compose`)

---

## 1. Executive Summary

**POSKeyBoard** is a production-ready, reusable, open-source Android **in-app keyboard library** engineered specifically for Point of Sale (POS), kiosk, retail, restaurant, and self-service terminal applications.

Unlike general-purpose system keyboards (such as Gboard or Samsung Keyboard), POSKeyBoard runs **entirely inside the host application's UI hierarchy**. It requires no `InputMethodService` registration, no system keyboard settings prompts, and no external IME availability. At the same time, it suppresses the Android system software keyboard cleanly while preserving focus, cursor positioning, text selection, accessibility semantics, and hardware input compatibility (external keyboards and USB HID barcode scanners).

---

## 2. Problem Statement

Android POS, kiosk, and self-service developers repeatedly face a set of operational and UX failures when relying on Android's system IME:

1. **Inconsistent OEM Behavior:** POS hardware vendors (Sunmi, PAX, Ingenico, Urovo, Elo, Lenovo, Samsung) ship wildly different or stripped-down system keyboards—some without decimal separators, some lacking `Done` actions, and some crashing or failing to appear in single-purpose kiosk/Device Owner modes.
2. **Poor POS Ergonomics:** System keyboards have small keys tuned for two-thumb smartphone typing, not rapid single-finger, gloved, or wet-hand tapping on 7"–22" countertop touchscreens.
3. **Unpredictable Layout Thrashing:** System IME insets resize windows unpredictably on landscape tablets, obscuring order summaries, line-item carts, or tender buttons.
4. **Input Leakage & Security Risks:** Third-party system keyboards can log sensitive inputs (cashier PINs, manager overrides, customer phone numbers) or expose OS navigation/settings shortcuts inside locked-down kiosks.
5. **Lack of Domain Constraints:** Standard keyboards cannot enforce POS rules natively at the key level (e.g., decimal precision, no leading double-zeros, quick `Clear`, or POS-specific function keys like `00` / exact-cash buttons).
6. **Hardware Scanner Conflicts:** Mixing an on-screen keypad with USB/Bluetooth HID barcode scanners frequently causes either accidental system keyboard popups or lost focus.

---

## 3. Vision & Goals

### Core Vision
Provide a **drop-in, modular, Compose-first Android in-app keyboard library** that gives POS developers deterministic keyboard behavior, high-speed touch ergonomics, rich customization, and first-class input editing—all with minimal integration boilerplate.

### Primary Goals
- **100% System IME Independence:** Suppress the Android soft keyboard reliably across Android 6.0 (API 23) through Android 16+ without implementing an `InputMethodService`.
- **Clean Separation of Concerns:** Separate pure keyboard domain models, layout definitions, and text/validation logic (`pos-keyboard-core`) from Jetpack Compose UI and platform input wiring (`pos-keyboard-compose`).
- **POS-First Ergonomics:** Large touch targets (default 56dp–64dp+), zero-latency press feedback, hold-to-repeat backspace, landscape tablet proportions, and predictable positioning (bottom-anchored, floating, inline, full-screen).
- **Modern Compose Text Architecture:** Native integration with Jetpack Compose's `TextFieldState` and `BasicTextField`, plus seamless compatibility wrappers for legacy `String` / `onValueChange` state and host Material 3 fields.
- **Hardware & Scanner Coexistence:** Never block or corrupt rapid keystroke streams from USB/Bluetooth HID barcode scanners or physical keyboards.
- **Minimal Dependency Footprint:** Build `pos-keyboard-compose` on `androidx.compose.foundation` and `androidx.compose.ui` rather than forcing Material 3 or heavy icon packs onto host applications.
- **Production Open-Source Readiness:** Strict `explicitApi()`, binary compatibility checks, comprehensive unit/UI tests, Apache 2.0 licensing, and automated Maven Central publishing.

### Non-Goals (Out of Scope for v0.1.0)
- **System-wide Android IME (`InputMethodService`):** This library will never act as an OS-level keyboard for other apps.
- **Swipe / Glide Typing, Autocorrect, or Predictive Dictionaries:** POS workflows value deterministic, exact character entry (SKUs, customer names, prices, PINs) over predictive text.
- **Built-in Payment/EMV PIN Pad Certification (PCI-PTS):** While suitable for cashier PINs and general POS entry, this library does not replace hardware-encrypted PIN entry devices (PED) required for regulated cardholder PIN capture.
- **Emoji Pickers, Voice Dictation, or Rich Media/GIF Keyboards.**
- **XML / View-System Complex Layout Managers:** Layout scaffolding (`PosKeyboardHost` floating/overlay management) targets Jetpack Compose, while XML-based host apps receive a lightweight `PosKeyboardView` (`AbstractComposeView`) wrapper plus an `EditText` binding helper (`showSoftInputOnFocus = false`) in v0.1.0.

---

## 4. Target Audience & Use Cases

| Segment | Typical Devices | Primary Scenarios |
| :--- | :--- | :--- |
| **Retail & Grocery POS** | 10"–15" landscape tablets, dual-screen terminals | Product search (QWERTY), quantity/weight (Numeric/Decimal), barcode scanner + manual fallback, checkout tender |
| **Restaurant & Hospitality** | Handheld Android POS (5.5"–6.5"), kitchen/counter tablets | Table/guest count, modifier notes, tip/split-check decimal entry, server PIN login |
| **Self-Service Kiosks** | 15"–24" portrait/landscape kiosks in Device Owner mode | Customer phone/email lookup, loyalty registration, promo code entry |
| **Warehouse & Inventory** | Ruggedized Android scanners/tablets | SKU entry, stock count adjustment, bin lookup |

---

## 5. High-Level Solution Overview

```
+-------------------------------------------------------------------+
|                        Host POS Application                       |
|  (Screens: Cashier Login, Catalog Search, Cart, Checkout, Kiosk)  |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                       pos-keyboard-compose                        |
|  - PosKeyboardHost (Bottom / Floating / Inline / FullScreen)      |
|  - PosKeyboard / NumericKeyboard / DecimalKeyboard / QwertyKeyboard|
|  - PosKeyboardController & PosKeyboardTheme                       |
|  - PosKeyboardField & Modifier.posKeyboardTarget()                |
|  - InterceptPlatformTextInput (IME Suppression) & Scanner Bridge  |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                         pos-keyboard-core                         |
|  - KeyboardType, KeyDefinition, KeyAction, KeyboardLayout         |
|  - PosKeyEvent, KeyboardState, KeyboardConfig                     |
|  - InputProcessor, InputValidator, DecimalValidator               |
|  - TextEditBuffer / TextSelectionRange (Pure Kotlin, zero Compose)|
+-------------------------------------------------------------------+
```

---

## 6. Proposed Technology Baseline

| Component | Recommended Version / Choice | Rationale |
| :--- | :--- | :--- |
| **Language** | Kotlin `2.2.x` (`explicitApi()`) | Modern language features, Compose Compiler Gradle plugin, strict library API hygiene |
| **Compose BOM** | `2026.11.01` (Compose `1.13.x`) | Mature `TextFieldState`, `BasicTextField`, and `InterceptPlatformTextInput` support |
| **Minimum SDK (`pos-keyboard-compose`)** | `minSdk = 23` (Android 6.0) | Required by `androidx.compose.foundation` 1.9+; covers >99% of active POS hardware |
| **Target / Compile SDK** | `compileSdk = 36` (or `37` per BOM) | Latest platform behavior, hardware keyboard/focus stability |
| **Core Module Target** | Pure Kotlin JVM (`kotlin("jvm")`, Java 11 bytecode) | Zero Android/Compose dependencies; millisecond JVM unit tests; KMP-ready |
| **UI Foundation** | `androidx.compose.foundation` + `ui` | Unopinionated styling; avoids forcing Material 3 onto host apps |
| **Build System** | Gradle Kotlin DSL + Version Catalog (`libs.versions.toml`) | Standardized multi-module dependency management |
| **Distribution** | Maven Central (Sonatype Central Portal) | `com.vanniktech.maven.publish` + GPG signing + Dokka + Binary Compatibility Validator |
| **License** | Apache License 2.0 | Permissive, commercial-friendly, patent grant included |

---

## 7. Confirmed Architectural & Scope Decisions

All baseline architectural decisions are locked in for `v0.1.0`:

1. **Minimum Android API Level (`minSdk = 23`):** Android 6.0 (API 23) with modern Compose BOM `2026.11.01`.
2. **Maven Coordinates & Package Namespace:** `groupId = io.github.shayahok` (`io.github.shayahok:pos-keyboard-core`, `io.github.shayahok:pos-keyboard-compose`), Kotlin package root `io.github.shayahok.poskeyboard.*`.
3. **v0.1.0 QWERTY Language Scope:** US English QWERTY (+ digits/symbols) as the built-in default, extensible via `QwertyLayoutProvider` / `KeyboardLayout`.
4. **POS Convenience Keys & Feedback Defaults:** Opt-in `'00'` key (`showDoubleZeroKey = false`), haptic feedback enabled (`true`), and click audio disabled (`false`) by default.
5. **XML / View-System Interoperability:** Lightweight `PosKeyboardView` (`AbstractComposeView`) + `attachTo(EditText)` helper included in `pos-keyboard-compose` for `v0.1.0`.
