# Open-Source & Distribution Release Plan: POSKeyBoard

This document defines the repository standards, community governance, documentation, CI/CD automation, versioning policy, and Maven Central publishing workflow for **POSKeyBoard** (initial release: `0.1.0`).

---

## 1. Repository Structure

```text
POSKeyBoard/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.yml
│   │   ├── feature_request.yml
│   │   └── device_compatibility.yml
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/
│       ├── ci.yml
│       └── release.yml
├── gradle/
│   └── libs.versions.toml
├── pos-keyboard-core/
│   ├── api/
│   │   └── pos-keyboard-core.api          # Binary Compatibility Validator baseline
│   ├── src/
│   │   ├── main/kotlin/io/github/sharif37/poskeyboard/core/...
│   │   └── test/kotlin/io/github/sharif37/poskeyboard/core/...
│   └── build.gradle.kts
├── pos-keyboard-compose/
│   ├── api/
│   │   └── pos-keyboard-compose.api       # Binary Compatibility Validator baseline
│   ├── src/
│   │   ├── main/kotlin/io/github/sharif37/poskeyboard/compose/...
│   │   ├── test/kotlin/...
│   │   └── androidTest/kotlin/...
│   └── build.gradle.kts
├── sample/
│   ├── src/main/kotlin/io/github/sharif37/poskeyboard/sample/...
│   └── build.gradle.kts
├── docs/                                  # Architecture, guides, screenshots
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── LICENSE                                # Apache License 2.0
├── NOTICE
├── README.md
├── CONTRIBUTING.md
├── CODE_OF_CONDUCT.md
├── SECURITY.md
└── CHANGELOG.md
```

*(Note: Once implementation begins in Milestone 1, these 8 planning documents can remain at root until M1 or be organized cleanly under `docs/planning/` while keeping `README.md`, `CHANGELOG.md`, `CONTRIBUTING.md`, and `LICENSE` at the repository root.)*

---

## 2. Licensing & Legal Readiness

- **License:** **Apache License, Version 2.0** (`LICENSE` at repo root).
  - Why Apache 2.0: Permissive for commercial POS vendors, includes an explicit patent grant, and requires attribution/NOTICE preservation without copyleft viral obligations.
- **File Headers:** Include concise SPDX license identifiers (`// SPDX-License-Identifier: Apache-2.0`) or standard Apache 2.0 headers in Kotlin source files.
- **`NOTICE` File:** Standard Apache 2.0 `NOTICE` identifying project name, copyright year, and attribution.

---

## 3. Documentation & Community Files

| File | Purpose & Contents |
| :--- | :--- |
| **`README.md`** | Project badges (Maven Central, CI, License, API level), 30-second GIF/screenshots, Gradle installation snippet, 5-minute quickstart (`PosKeyboardHost` + `PosKeyboardField`), Material 3 interop example, USB scanner example, customization guide, and links to Dokka API docs. |
| **`CONTRIBUTING.md`** | Dev environment setup (JDK 17, Android SDK), code style (`ktlint` + `explicitApi()`), running unit & instrumented tests, updating `.api` dumps (`./gradlew apiDump`), and PR commit guidelines (Conventional Commits). |
| **`CHANGELOG.md`** | Keep-a-Changelog format (`[Unreleased]`, `[0.1.0] - YYYY-MM-DD`) tracking Added/Changed/Deprecated/Removed/Fixed/Security. |
| **`CODE_OF_CONDUCT.md`** | Contributor Covenant v2.1. |
| **`SECURITY.md`** | Responsible disclosure instructions for reporting input leakage or security bugs (e.g., GitHub Security Advisories). |
| **Issue Templates (`.github/ISSUE_TEMPLATE/*.yml`)** | Structured YAML forms for **Bug Report**, **Feature Request**, and **POS Device / Scanner Compatibility Report** (capturing OEM model, Android API level, Compose BOM version, and scanner HID model). |
| **Pull Request Template** | Checklist confirming: unit/UI tests added, `apiCheck` passes, KDoc updated, and zero system IME regressions. |

---

## 4. Semantic Versioning & Stability Policy

POSKeyBoard follows **Semantic Versioning 2.0.0** (`MAJOR.MINOR.PATCH`):
- **`0.1.0` (Initial Public Release):** Core APIs complete and production-usable, marked as initial `0.x` series while gathering real-world POS feedback prior to `1.0.0` API freeze.
- **`0.y.0`:** Minor feature releases (e.g., `0.2.0` for additional built-in international QWERTY layouts or XML View wrapper).
- **`0.1.z`:** Bug fixes, OEM IME workarounds, performance patches with strict binary compatibility.
- **`1.0.0`:** Public API stability guarantee enforced by `kotlinx-binary-compatibility-validator`.
- Any experimental API introduced later will be annotated with `@ExperimentalPosKeyboardApi` (`@RequiresOptIn`).

---

## 5. Maven Central Publishing Architecture

Publishing targets **Sonatype Central Portal** (`central.sonatype.com`) using **`com.vanniktech.maven.publish`** (`0.37.0+`).

### Coordinates & Artifacts
- `groupId`: `io.github.sharif37` (Kotlin package root: `io.github.sharif37.poskeyboard.*`)
- Artifacts published:
  1. `io.github.sharif37:pos-keyboard-core:0.1.0` (JVM JAR + `-sources.jar` + `-javadoc.jar` via Dokka)
  2. `io.github.sharif37:pos-keyboard-compose:0.1.0` (Android AAR + `-sources.jar` + `-javadoc.jar` via Dokka, declaring POM dependency on `pos-keyboard-core`)

### Required Gradle Publishing Configuration
- `publishToMavenCentral(automaticRelease = true)`
- `signAllPublications()` using ASCII-armored GPG private key stored in GitHub Actions Secrets (`ORG_GRADLE_PROJECT_signingInMemoryKey`, `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword`)
- Complete POM metadata: `name`, `description`, `url`, `licenses` (`Apache-2.0`), `developers`, `scm` (`connection`, `developerConnection`, `url`).
- Central Portal credentials stored in GitHub Secrets (`ORG_GRADLE_PROJECT_mavenCentralUsername`, `ORG_GRADLE_PROJECT_mavenCentralPassword`).

### Local Verification Before Release
```bash
./gradlew publishToMavenLocal
```
Verify generated POMs, `.aar` / `.jar` contents, and absence of unintended transitive dependencies (e.g., confirm `material3` is NOT in `pos-keyboard-compose` POM).

---

## 6. CI/CD Pipelines (GitHub Actions)

### Workflow 1: `ci.yml` (On Pull Request & Push to `main`)
1. **Static & API Check Job:**
   - Checkout + JDK 17 + Gradle cache.
   - `./gradlew ktlintCheck detekt apiCheck`
2. **Unit & Build Job:**
   - `./gradlew :pos-keyboard-core:test :pos-keyboard-compose:testDebugUnitTest :sample:assembleDebug :sample:lintDebug`
   - Upload test reports & sample debug APK artifact.
3. **Instrumented Compose & IME Matrix Job** (Linux KVM emulator runner, e.g., `reactivecircus/android-emulator-runner`):
   - API 23 (Android 6.0 baseline) + API 34/35 (Modern Android)
   - `./gradlew :pos-keyboard-compose:connectedDebugAndroidTest`

### Workflow 2: `release.yml` (On Tag `v*.*.*`)
1. Run full verification (`ktlintCheck detekt apiCheck test`).
2. Generate Dokka HTML API documentation (optionally deploy to GitHub Pages).
3. Run `./gradlew publishToMavenCentral --no-daemon`.
4. Create GitHub Release with release notes extracted from `CHANGELOG.md` and attach sample APK.

---

## 7. Pre-Release Checklist for `v0.1.0`

- [ ] Sonatype Central Portal namespace verified and user tokens generated.
- [ ] GPG key pair generated, public key uploaded to keyservers, private key stored in GitHub Secrets.
- [ ] `explicitApi()` and `apiCheck` pass across both library modules.
- [ ] All 7 sample POS scenarios manually verified on at least one physical Android tablet/phone and one USB/Bluetooth HID barcode scanner (or physical keyboard).
- [ ] `LICENSE`, `NOTICE`, `README.md`, `CONTRIBUTING.md`, `CHANGELOG.md` reviewed for accuracy.
- [ ] `0.1.0` artifact resolved and tested in a standalone consumer Android project from `mavenCentral()`.
