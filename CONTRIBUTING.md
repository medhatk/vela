# Contributing to Vela

Thank you for helping improve **Vela**!

## Project Principles

All contributions must preserve Vela's core commitments:

1. **FOSS only (GPL-3.0-or-later & F-Droid compatible):** Do not add proprietary SDKs, closed-source binaries, Google Play Services, or non-free dependencies.
2. **Zero network & zero tracking:** Do not add `INTERNET`, `ACCESS_NETWORK_STATE`, analytics, telemetry, or crash-reporting libraries.
3. **Original & trademark-clean assets:** Never copy proprietary artwork, icons, fonts, audio files, or brand names/trademarks (e.g., PlayStation / PS1–PS5 / PSP / DualSense / DualShock) into code, strings, themes, or store metadata. Factual upstream attribution belongs only in `NOTICE.md`, `README.md`, and the About page.
4. **Honest Android integration:** Prefer standard AndroidX libraries, `LauncherApps` (never `QUERY_ALL_PACKAGES`), and Storage Access Framework (never `MANAGE_EXTERNAL_STORAGE`). Optional privileged/sensitive capabilities (Accessibility, Notification Listener) must remain strictly opt-in and hidden when disabled.

## Local Development Workflow

1. Fork and clone the repository.
2. Open in Android Studio or build from the command line with JDK 17+ and Android SDK Platform 37.
3. Keep changes focused and small, with clear commit messages.
4. Add or update unit tests for new logic (`app/src/test/`) and UI tests where appropriate (`app/src/androidTest/`).
5. Run the full verification suite before opening a pull request:

```sh
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug assembleRelease
```

All checks must pass with **0 Detekt issues**, **0 Android Lint errors**, and **all tests green**.

## Localization Guidelines

- Default strings live in `app/src/main/res/values/strings.xml`.
- Vela ships 10 complete locales (`en`, `sv`, `de`, `fr`, `es`, `it`, `nl`, `pt`, `ru`, `ja`).
- When adding a new translatable string, add translations for all 9 non-English locales (or mark non-localized brand/format constants with `translatable="false"`) so `lintDebug` stays clean with zero `MissingTranslation` errors.
- Keep layouts RTL-safe (`start`/`end` padding and alignment instead of `left`/`right`).

## Accessibility & Theme Contrast

- Any new or edited theme in `VelaThemeRegistry` must pass `ThemeContrastTest` (WCAG 2.1 AA `>= 4.5:1`).
- Interactive controls should include TalkBack `semantics` (`contentDescription`, `Role`, selection state) and remain readable up to 200% font scale.
- Animated components must respect `reduceMotion`.

## Submitting a Pull Request

- Describe what changed and why.
- Mention which Android version(s) / form factor(s) you tested on (touch, gamepad, keyboard, TalkBack).
- Update `CHANGELOG.md` under `[Unreleased]` for user-visible changes.
