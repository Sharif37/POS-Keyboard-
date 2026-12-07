# Contributing to POSKeyBoard

Thanks for helping! Please read the [Code of Conduct](CODE_OF_CONDUCT.md) first.

## Development setup

* JDK 17+ and the Android SDK (`compileSdk 36`); set `ANDROID_HOME`.
* `./gradlew check` runs unit tests, lint, ktlint, detekt and the public API check.
* Instrumented UI / IME tests need a device or emulator **kept awake and unlocked**:
  `./gradlew :pos-keyboard-compose:connectedDebugAndroidTest :sample:connectedDebugAndroidTest`.

## Code style

* Kotlin official style, enforced by `./gradlew ktlintCheck detekt` (auto-fix with `./gradlew ktlintFormat`).
* Both libraries use `explicitApi()`; every public declaration needs KDoc
  (`./gradlew dokkaGeneratePublicationHtml` must report no `Undocumented` warnings).
* Do not add a Material 3 dependency to `pos-keyboard-compose`.

## Public API changes

The binary API is tracked by the binary-compatibility-validator. After an intentional change run
`./gradlew apiDump` and commit the updated `*.api` files.

## Tests

Add tests for every behavior change: JVM tests in `pos-keyboard-core`, Compose UI tests in
`pos-keyboard-compose/src/androidTest`. Anything touching focus or input must assert that
`WindowInsetsCompat.Type.ime()` never becomes visible for suppressed fields.

## Pull requests

* Use [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, `test:` ...).
* Fill in the pull request template and keep PRs focused.
* Update `CHANGELOG.md` under `[Unreleased]`.
