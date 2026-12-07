## Summary

<!-- What does this change and why? Link the issue: Closes #... -->

## Checklist

- [ ] Unit / Compose UI tests added or updated
- [ ] `./gradlew check` passes (ktlint, detekt, `apiCheck`, unit tests)
- [ ] Public API changes are intentional and `./gradlew apiDump` output is committed
- [ ] KDoc added for new public API (no Dokka `Undocumented` warnings)
- [ ] No system IME regression (`WindowInsetsCompat.Type.ime()` stays hidden for suppressed fields)
- [ ] `CHANGELOG.md` updated
