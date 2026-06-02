# Contributing to BloatFree-Android

First off — thank you for taking the time to contribute! This project aims to be
a clean, dependable, root-free debloater, and high-quality contributions keep it
that way.

By participating you agree to abide by our [Code of Conduct](CODE_OF_CONDUCT.md).

## Ways to contribute

- **Report bugs** using the bug report issue template.
- **Request features** using the feature request issue template.
- **Improve the debloat heuristics** — add/curate bloat or protected prefixes in
  `app/src/main/java/app/bloatfree/data/BloatHeuristics.kt`. Cite a public source
  (e.g. UAD-NG lists) in your PR description and add a test case.
- **Fix bugs / add features** via pull requests.
- **Improve docs and translations.**

## Development setup

**Requirements:** JDK 17, Android SDK Platform 34 (`minSdk 26`, `targetSdk 34`),
AGP 8.5.2, Kotlin 2.0.20, Compose BOM 2024.09.

1. Fork and clone the repository.
2. The Gradle wrapper jar (`gradle/wrapper/gradle-wrapper.jar`) is **not**
   committed. Generate the wrapper once with a local Gradle 8.9 (or let Android
   Studio do it):
   ```bash
   gradle wrapper --gradle-version 8.9 --distribution-type bin
   ```
3. Point Gradle at your SDK via `local.properties` (Android Studio creates this
   automatically):
   ```properties
   sdk.dir=/absolute/path/to/Android/Sdk
   ```
4. Build and run the checks (see below).

## Before you open a pull request

Run the same checks CI runs, locally, and make sure they pass:

```bash
./gradlew ktlintCheck detekt test assembleDebug
```

- **Formatting:** `./gradlew ktlintFormat` will auto-fix most ktlint issues.
- **Static analysis:** detekt config lives in `config/detekt/detekt.yml`.
- **Tests:** add deterministic JVM unit tests for any new pure logic
  (classification, parsing, state reduction). Tests **must not** require a device
  or Shizuku — keep Android/Shizuku interactions behind thin, mockable seams.

## Coding guidelines

- Kotlin official code style (`kotlin.code.style=official`), enforced by ktlint
  via `.editorconfig`.
- Keep the architecture **MVVM**: UI consumes a single immutable `MainUiState`
  and emits intents; all blocking work runs on `Dispatchers.IO`.
- Prefer **safe, reversible** operations by default (`pm disable-user` over
  destructive removal). Anything that can brick a device must be gated by clear
  warnings and the protected-package list.
- Public/exported APIs should be documented with KDoc.

## Commit & PR conventions

- Write clear, imperative commit messages (e.g. "Add Xiaomi MSA to bloat list").
- Keep PRs focused; one logical change per PR where possible.
- Fill out the pull request template and link any related issues.
- Ensure CI is green before requesting review.

## Reporting security issues

Please **do not** open public issues for security vulnerabilities. See
[SECURITY.md](SECURITY.md) for private reporting instructions.
