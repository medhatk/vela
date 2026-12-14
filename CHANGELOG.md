# Changelog

All notable changes to Vela are documented in this file.

## [Unreleased]

### Phase 0 — Recon & Porting Notes
- Analyzed `PSP5-REMAKE` (`src/`, `res/`, `RESOURCE-ICONS/`, `Deck-UI_Sound/`, `docs/`, `tools/`).
- Recorded verified screen ratios, theme palettes, animation timings, startup timeline, audio system contract, navigation rules, complete 314-key localization inventory, asset license audit, and Android feature matrix in `docs/porting-notes.md`.

### Phase 1 — Project Skeleton & Launcher Basics
- Initialized independent Gradle Kotlin DSL Android project (`org.medhatk.vela`, `minSdk 26`, GPL-3.0-or-later).
- Configured `MAIN` / `HOME` / `DEFAULT` launcher manifest, `singleTask` launch mode, and edge-to-edge display.
- Implemented `AppRepository` backed by `LauncherApps` with live package install/update/remove callbacks and multi-profile (work profile) support.
- Built initial plain Compose app-list screen and unit tests for app normalization/sorting and repository updates.
