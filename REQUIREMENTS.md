# Requirements Specification: POSKeyBoard

This document defines the functional, non-functional, POS-specific, developer-experience, and system-independence requirements for **POSKeyBoard** (initial target release: `0.1.0`).

Priority levels used throughout:
- **P0 (Must Have for v0.1.0):** Essential for the initial production-ready release.
- **P1 (Should Have for v0.1.0 / Early v0.2.0):** High value; included in v0.1.0 if low-risk, otherwise scheduled immediately after.
- **P2 (Future / Post-0.1.0):** Explicitly deferred to keep v0.1.0 lean and reliable.

---

## 1. Functional Requirements

### 1.1 Numeric Keyboard (`KeyboardType.NUMERIC`)
| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| FR-NUM-01 | Render digits `0`–`9` in a standard 3×4 or POS-configurable grid. | P0 | Standard calculator/keypad order (`1-2-3` top row; optional `7-8-9` phone vs calculator order configurable). |
| FR-NUM-02 | Provide Backspace key with single-tap deletion and press-and-hold accelerated repeat deletion. | P0 | Essential for correcting long SKU/PIN/phone entries quickly. |
| FR-NUM-03 | Provide Clear (`C` / `CLR`) key that clears the entire active input or emits a `Clear` event. | P0 | Can be toggled visible/hidden via `NumericConfig`. |
| FR-NUM-04 | Provide Enter/Done action key with configurable label/icon (`Done`, `Next`, `Search`, `Login`, `↵`). | P0 | Emits `KeyAction.Done` / triggers IME-style `onSubmit` callback. |
| FR-NUM-05 | Support optional POS convenience keys (`00`, `+/-` negative toggle) via configuration. | P1 | Disabled by default; enabled via `NumericConfig` without requiring a fully custom layout. |
| FR-NUM-06 | Configurable key dimensions (height, min width, aspect ratio), spacing (horizontal/vertical), and per-key appearance/visibility. | P0 | Supports compact handhelds and wide countertop tablets. |

### 1.2 Decimal Keyboard (`KeyboardType.DECIMAL`)
| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| FR-DEC-01 | Provide digits `0`–`9`, Backspace, Clear, Enter/Done, and a decimal separator key. | P0 | Inherits numeric grid ergonomics. |
| FR-DEC-02 | Configurable decimal separator character (default `.`, configurable `,` or locale-derived). | P0 | Critical for international retail/restaurant POS deployments. |
| FR-DEC-03 | Enforce configurable decimal rules: prevent multiple decimal separators, enforce max decimal places (e.g., 2 for currency, 3 for weight), and optionally auto-prefix leading `0` (`.` -> `0.`). | P0 | Handled deterministically in `pos-keyboard-core` `DecimalValidator`. |
| FR-DEC-04 | Support max integer digits / max total length and optional negative sign (`allowNegative`). | P0 | Useful for discounts, refunds, or adjustments. |
| FR-DEC-05 | Support selection-aware decimal validation (e.g., replacing selected text that contains `.` with a new `.` must be permitted). | P0 | Prevents frustrating dead-locks when editing prices. |

### 1.3 QWERTY Keyboard (`KeyboardType.QWERTY`)
| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| FR-QWT-01 | Full alphabetic QWERTY key rows (`Q–P`, `A–L`, `Z–M`). | P0 | Uppercase/lowercase labels reflect active Shift/Caps state dynamically. |
| FR-QWT-02 | Shift state machine: `OFF` -> `SHIFT_ONCE` (auto-resets after one character) -> `CAPS_LOCK` (double-tap or long-press Shift). | P0 | Clear visual indicator distinguishing `SHIFT_ONCE` vs `CAPS_LOCK`. |
| FR-QWT-03 | Dedicated Space bar (wide touch target), Backspace (with hold-to-repeat), and Enter/Done key. | P0 | Enter can insert `\n` (multiline) or submit (single-line) based on field/config. |
| FR-QWT-04 | Switching between Alphabetic mode and Numeric/Symbol mode (`?123` / `ABC` and secondary symbols `#+=`). | P0 | Includes common POS symbols: `@`, `#`, `$`, `%`, `&`, `-`, `_`, `/`, `(`, `)`, `:`, `;`, `.`, `,`, `?`, `!`, `'`, `"`. |
| FR-QWT-05 | Optional dedicated top number row (`1–0`) toggleable via `QwertyConfig.showNumberRow` for tablet/landscape layouts. | P0 | Dramatically speeds up SKU, address, and email entry on tablets. |
| FR-QWT-06 | Extensible layout provider abstraction (`QwertyLayoutProvider` / `KeyboardLayout`) allowing developers to plug in custom languages, regional characters (e.g., QWERTZ, AZERTY, accented keys), or domain layouts. | P0 | Core model supports custom rows/pages without rewriting UI. |
| FR-QWT-07 | Long-press diacritic/alternate character popup on QWERTY keys. | P2 | Deferred to v0.2.0 to keep v0.1.0 fast and predictable for POS. |

### 1.4 Custom Keyboard Layouts (`KeyboardType.CUSTOM`)
| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| FR-CUS-01 | Developers can define arbitrary multi-row, multi-page layouts declaratively using immutable `KeyboardLayout` / `KeyboardRow` / `KeyDefinition` models or a Kotlin DSL builder. | P0 | Supports custom text keys, action keys, spacer/empty slots, and weighted column spans (e.g., `weight = 2f`). |
| FR-CUS-02 | Each `KeyDefinition` supports custom ID, primary label, secondary/sub-label, optional icon, `KeyAction`, weight/span, visibility flag, enabled flag, and semantic content description. | P0 | Enables quick-cash keys (`$5`, `$10`, `$20`), preset modifiers (`No Ice`, `Extra Shot`), or department keys. |
| FR-CUS-03 | Custom keys can emit domain-specific `PosKeyEvent.CustomAction(actionId, payload)` in addition to standard text insertion. | P0 | Keeps domain logic decoupled in host app. |

### 1.5 Keyboard Management & Positioning
| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| FR-MGT-01 | Programmatic control via `PosKeyboardController`: `show(type)`, `hide()`, `toggle()`, `switchType(type)`, `isVisible`, `currentType`. | P0 | Observable Compose state (`State<Boolean>`, `State<KeyboardType>`). |
| FR-MGT-02 | Focus-driven automatic show/switch/hide when integrated with `PosKeyboardField` or `Modifier.posKeyboardTarget()`. | P0 | Configurable (`autoShowOnFocus`, `autoHideOnFocusLost`, `autoHideOnDone`). |
| FR-MGT-03 | Four positioning modes via `KeyboardPresentationMode`: **Bottom-Anchored** (docked to bottom of host container), **Floating** (draggable/positioned card overlay), **Inline** (embedded directly inside a screen column/pane), and **Full-Screen** (or full-width dedicated kiosk panel). | P0 | Floating mode must clamp within safe container bounds on drag/rotation. |
| FR-MGT-04 | Configurable keyboard height (fixed `Dp`, fraction of screen/container height, or adaptive by orientation/window size class). | P0 | E.g., compact on portrait phone, balanced on 10" landscape tablet. |
| FR-MGT-05 | Graceful handling of screen orientation changes, split-screen, and window resizing while preserving active text state, cursor position, and keyboard visibility/mode. | P0 | State survives configuration changes cleanly via `rememberSaveable` / state holders. |

### 1.6 Input & Text Editing Management
| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| FR-INP-01 | Insert character/string at the current cursor position. | P0 | Works mid-string, not only append-to-end. |
| FR-INP-02 | Replace currently selected text range when typing a character or pressing Backspace. | P0 | Standard text editor semantics. |
| FR-INP-03 | Delete character immediately preceding the cursor when selection is collapsed; support `Clear` (wipe buffer) and optional word/forward delete actions. | P0 | Handles surrogate pairs / Unicode grapheme boundaries safely where possible. |
| FR-INP-04 | Support user touch-based cursor repositioning and text selection handles inside focused fields without dismissing or fighting the custom keyboard. | P0 | Uses Compose `BasicTextField` native pointer/selection handling. |
| FR-INP-05 | Support `maxLength` constraint and custom `InputValidator` / `InputFilter` predicates in `pos-keyboard-core`. | P0 | Prevents invalid edits before committing to text state. |
| FR-INP-06 | Support `TextFieldState` (primary Compose Foundation API) and `String` + `onValueChange` (legacy/simple API) seamlessly. | P0 | Reduces migration friction for existing Compose apps. |
| FR-INP-07 | Preserve normal hardware keyboard input (typing, Backspace, Tab, Arrow keys, Enter) alongside on-screen POS keyboard input. | P0 | Both modify the same focused field cleanly. |

---

## 2. System Keyboard Independence Requirements (Critical)

| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| SYS-01 | Must NEVER launch Android's system software keyboard (Gboard, AOSP IME, OEM IME) when a `PosKeyboardField` or `posKeyboardTarget` field receives focus or is tapped. | P0 | Uses Compose `InterceptPlatformTextInput` with `awaitCancellation()` when in-app keyboard suppression is active. |
| SYS-02 | Must NOT require implementing, registering, or enabling an Android `InputMethodService` in `AndroidManifest.xml`. | P0 | Zero manifest permissions or system IME settings steps. |
| SYS-03 | Must retain full Compose focus, blinking cursor, and text selection behavior while the system IME is suppressed. | P0 | Verified on `BasicTextField(state = ...)` and M3 fields wrapped in suppression scope. |
| SYS-04 | Must allow per-field opt-out (`useSystemKeyboard = true`) so a screen can mix POS-keyboard fields and occasional system-IME fields without permanently breaking either. | P0 | Explicitly clears/hides any lingering system IME when focus moves back to a suppressed field. |
| SYS-05 | Must suppress system IME even inside Compose `Dialog` / `ModalBottomSheet` windows when `PosKeyboardHost` / `SuppressSoftKeyboard` wraps the dialog content. | P0 | Documented pattern for dialogs (which spawn separate window roots). |
| SYS-06 | Provide `PosKeyboardView` (`AbstractComposeView`) and an `EditText` attachment helper (`showSoftInputOnFocus = false`) for XML View-system host screens. | P0 | Enables seamless adoption in legacy XML / hybrid Android POS codebases in v0.1.0. |

---

## 3. POS-Specific & Hardware Requirements

| ID | Requirement | Priority | Notes |
| :--- | :--- | :--- | :--- |
| POS-01 | **Large Touch Targets:** Default key height ≥ `56.dp` (numeric/decimal) and ≥ `48.dp`–`56.dp` (QWERTY), easily scalable to `72.dp+` for kiosks. | P0 | Exceeds Material 48dp accessibility minimum for gloved/fast-tap POS accuracy. |
| POS-02 | **Fast Touch Response:** Trigger key input on `pointerInput` / press-down (configurable: `TriggerOn.PRESS` vs `TriggerOn.RELEASE`) so rapid multi-digit entry feels instantaneous without waiting for touch-up slop. | P0 | Crucial differentiator for cashiers ringing up prices rapidly. |
| POS-03 | **Multi-Touch / Rollover Handling:** Rapid sequential taps across adjacent keys (rollover where finger 2 touches down slightly before finger 1 lifts) must register both keys in order without dropping taps. | P0 | Standard `Modifier.clickable` can drop fast rollover taps; custom pointer handling prevents this. |
| POS-04 | **USB / Bluetooth HID Barcode Scanner Compatibility:** Rapid keystroke bursts followed by `KEYCODE_ENTER` / `KEYCODE_NUMPAD_ENTER` or `TAB` must reach the focused field intact, without triggering the system IME or being swallowed by the in-app keyboard. | P0 | Provide an optional `onHardwareScan` / `onPreviewKeyEvent` helper hook in `PosKeyboardField` and `PosKeyboardHost`. |
| POS-05 | **Tablet & Landscape Ergonomics:** Support split/weighted layouts, configurable max keyboard width (centered or side-docked on wide 15"–24" screens), and responsive padding. | P0 | Prevents absurdly stretched 1200dp-wide spacebars on 22" kiosks. |
| POS-06 | **Consistent Cross-OEM Behavior:** Zero reliance on `InputMethodManager` hacks or OEM-specific View flags that vary across Xiaomi/Sunmi/PAX/Samsung ROMs. | P0 | Pure Compose UI + standard Compose Foundation APIs. |

---

## 4. Customization Requirements

Developers must be able to configure and override:
- **Container Styling:** Keyboard background color/brush, elevation/shadow, border, outer padding, divider/handle for floating mode.
- **Key Surface Styling:** Normal, pressed, disabled, and active/toggled (e.g., Shift/Caps Lock) colors for standard keys, action keys (`Done`), destructive/utility keys (`Clear`, `Backspace`), and space bar.
- **Key Geometry:** Corner radius (`Shape`), key spacing (row/column gaps), key height, optional max keyboard width, and content padding.
- **Typography & Icons:** `TextStyle` per key category (digit, letter, action label, sub-label), custom `ImageVector` / `@Composable` icon slots for Backspace, Shift, Caps Lock, Enter, Clear, Hide Keyboard, and Mode Switch.
- **Behavior:** Haptic feedback toggle, key press trigger timing (`ON_PRESS` vs `ON_RELEASE`), backspace repeat initial delay & repeat interval, per-key visibility, and custom key arrangement.

---

## 5. Non-Functional Requirements

| Category | Requirement | Target / Metric |
| :--- | :--- | :--- |
| **Performance** | Key press to text state update & visual highlight latency | `< 16 ms` (within 1 frame at 60Hz); zero unnecessary full-keyboard recompositions on single-key press. |
| **Memory & Binary Size** | Library AAR + Core JAR footprint | Minimal transitive deps (no Material3, no Guava, no Gson, no reflection); `< 250 KB` combined release size target. |
| **Accessibility** | TalkBack & Switch Access compliance | `Role.Button`, `contentDescription`, `stateDescription` (Shift/Caps), `minimumInteractiveComponentSize()`, password-safe announcement hooks. |
| **API Stability** | Kotlin Explicit API & ABI tracking | `kotlin { explicitApi() }` + `kotlinx-binary-compatibility-validator` in CI; SemVer starting `0.1.0`. |
| **Testability** | Automated test coverage | `pos-keyboard-core` ≥ 90% line/branch coverage on pure JVM; `pos-keyboard-compose` Compose UI tests for layouts, focus, suppression, and editing. |
| **Documentation** | Developer onboarding time | A developer should integrate a working `PosKeyboardField` + `PosKeyboardHost` in `< 5 minutes` following `README.md`. |
