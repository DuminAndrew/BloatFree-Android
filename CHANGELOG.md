# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0] - 2026-06-02

### Added

- Initial release of **BloatFree** — a root-free Android debloater that disables
  or uninstalls preinstalled bloatware via the **Shizuku** API (ADB-level
  privileges without root).
- Jetpack Compose UI with an MVVM architecture (`MainViewModel`, `PackageRepository`,
  `ShizukuManager`).
- Installed-package listing with **classification** (system vs. user apps) and a
  **"safe to remove" heuristic** (`BloatHeuristics`) to flag commonly-removable
  packages and warn about risky ones.
- **Search and filtering** of the package list (`PackageListFilter`) by name,
  package id, and category.
- Per-user disable / uninstall operations executed through Shizuku, gated behind
  explicit on-screen confirmation.
- Fully **offline**: no network access, no analytics, no telemetry.
- Unit-test suite for the pure-Kotlin logic (heuristics, list filtering, command
  result parsing, UI-state reduction) runnable on the JVM without a device.
- **ktlint** and **detekt** static analysis, and a GitHub Actions CI workflow
  that lints, tests, and assembles a debug APK.

[Unreleased]: https://github.com/DuminAndrew/BloatFree-Android/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/DuminAndrew/BloatFree-Android/releases/tag/v0.1.0
