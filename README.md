# Vela

**Vela** (`org.medhatk.vela`) is a free, open-source Android launcher built natively in Kotlin and Jetpack Compose, bringing console-style navigation, animated backdrops, a built-in Media Hub, Control Center, and Standby Screen to Android phones, tablets, and handhelds (`minSdk 26` / Android 8.0+).

> **Screenshots:** Device screenshots will be captured and added to `fastlane/metadata/android/en-US/images/phoneScreenshots/` after real-device testing on target hardware.

## Features

- **Games & Apps Home:** Responsive hero-card carousel for landscape handhelds/tablets and portrait phones, ambient icon-accent wash, pinning, Move reordering (with touch arrows), Games/Apps manual override, custom per-card artwork (SAF image picker), and quick App Info / Uninstall actions.
- **Built-in Extensible Emulation (PS1 & N64 Ready):** Built-in LibretroDroid (`GPL-3.0`) runtime with **PCSX-ReARMed** (`GPL-2.0-or-later`, PS1) and **Mupen64Plus-Next GLES3** (`GPL-2.0-or-later`, N64) for direct 1-tap gameplay right from the `Games` tab — user-chosen SAF BIOS folder (with built-in HLE BIOS fallback for PS1; zero BIOS required for N64), SAF ROM folder scanning & single-file import (`.chd`, `.pbp`, `.cue`, `.iso`, `.z64`, `.n64`, `.v64`), full-screen `EmulatorActivity` with console-specific multi-touch gamepads (including virtual analog stick & C-buttons for N64) + hardware controller support, automatic SRAM saves, and 3 Save State slots. Designed around `EmulatorCoreRegistry` so future consoles can be plugged in cleanly.
- **Library, Categories & Instant Search:** Complete app library (personal + work profiles via `LauncherApps`), Name / Recently Added sorting, custom user categories with optional SAF background images, and live ranked search with IME and hardware keyboard support.
- **Built-in Media Hub:**
  - **Music:** Foreground `MediaSessionService` powered by AndroidX Media3 (`ExoPlayer`), Tracks & Albums views, embedded / `cover.jpg` album art, shuffle, hold-to-seek (`-10s` / `+10s`), media notification, audio focus, and compact Top Bar Now Playing pill.
  - **Pictures:** Responsive gallery, full-screen swipe/D-pad viewer, and internal launcher wallpaper (never alters your system wallpaper).
  - **Videos:** Media3 full-screen player with automatic music pause, 10-second seek, and persistent Room resume positions.
- **Control Center:** Swipe-down / top-bar sheet with real `AudioManager` media volume, `WRITE_SETTINGS` or in-window brightness, real Android `Settings.Panel` / system settings shortcuts (Wi-Fi, Bluetooth, Sound, Settings), live playback controls, and Themes shortcut — zero fake toggles.
- **Standby Screen:** Theme-styled and pure-black Low-Power OLED clock with 12h/24h/system time, date, battery/charging indicator, Media3 controls, `FLAG_KEEP_SCREEN_ON`, in-app brightness dimming & restore, minute-aligned ticks, and AMOLED burn-in drift.
- **18 Original Themes, Audio & Startup:** 18 WCAG 2.1 AA–verified themes with AGSL `RuntimeShader` backdrops (Android 13+) and allocation-free Canvas fallback (Android 8–12), pure-Kotlin synthesized 25-cue PCM UI sound engine (zero bundled binary audio), and a skippable/toggleable dust-wave startup sequence.
- **10 Languages & Accessibility:** Full translations in `en`, `sv`, `de`, `fr`, `es`, `it`, `nl`, `pt`, `ru`, and `ja`; per-app language override; TalkBack semantics; 200% font-scale support; and Reduce Motion mode.
- **Strictly Opt-in Android Extras:**
  - **Accessibility Lock / Screenshot (Android 9+):** Disabled by default and hidden from the UI until explicitly enabled; `canRetrieveWindowContent="false"`.
  - **Notification Listener (External Now Playing):** Disabled by default; shows active playback from external apps when Vela's own player is idle.
  - **SAF File Manager:** Scoped folder browsing, folder creation, conflict-safe duplicate with progress, and delete using Android's Storage Access Framework (`OpenDocumentTree`).
  - **Game Previews:** Off by default.

## Privacy Statement

- **No tracking, no network:** Vela declares **no `INTERNET` permission** and contains zero telemetry, analytics, ads, crash reporters, or proprietary SDKs.
- **Minimal permissions:**
  - Uses `LauncherApps` instead of `QUERY_ALL_PACKAGES`.
  - Uses Storage Access Framework (`OpenDocument` / `OpenDocumentTree`) instead of `MANAGE_EXTERNAL_STORAGE`.
  - Media read permissions (`READ_MEDIA_*` / `READ_EXTERNAL_STORAGE`), `POST_NOTIFICATIONS`, `WRITE_SETTINGS`, Accessibility, and Notification Listener are all optional and requested/enabled only when you choose to use those features.

## Building from Source

### Requirements

- JDK 17+ (tested with JDK 21 and Android Studio JBR 25)
- Android SDK Platform 37 (`build-tools;36.0.0`)

### One-Command Build & Verification

```sh
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug assembleRelease
```

Outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Unsigned Release APK (R8 minified, F-Droid reproducible): `app/build/outputs/apk/release/app-release-unsigned.apk`

### Signed Release Build (Signing Key Kept Outside Repo)

Never commit `.jks`, `.keystore`, or `keystore.properties` to Git (all are gitignored). Provide credentials via a local `keystore.properties` file in the repo root or environment variables:

```sh
VELA_KEYSTORE_PATH=/path/to/vela-release.jks \
VELA_KEYSTORE_PASSWORD='...' \
VELA_KEY_ALIAS='vela' \
VELA_KEY_PASSWORD='...' \
./gradlew assembleRelease
```

See [`docs/release-checklist.md`](docs/release-checklist.md) for signing key creation, SHA-256 checksums, F-Droid / IzzyOnDroid submission, and Google Play pre-flight checks, and [`docs/qa-checklist.md`](docs/qa-checklist.md) for the real-device QA test matrix.

## Documentation & Community

- [`CHANGELOG.md`](CHANGELOG.md) — Phase-by-phase development history
- [`CONTRIBUTING.md`](CONTRIBUTING.md) — Contribution guidelines and code quality checks
- [`SECURITY.md`](SECURITY.md) — Security model and vulnerability reporting
- [`docs/porting-notes.md`](docs/porting-notes.md) — Original architecture & porting reference
- [`docs/qa-checklist.md`](docs/qa-checklist.md) — Manual QA checklist across Android versions
- [`docs/release-checklist.md`](docs/release-checklist.md) — Signing, GitHub Releases, and F-Droid submission guide

## License & Credits

Created by **medhatk** and licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`) — see [`LICENSE`](LICENSE) and [`NOTICE.md`](NOTICE.md).

Vela is an independent Android-native launcher built from scratch in Kotlin and Jetpack Compose by **medhatk**, inspired by the layout and navigation ideas of **[PSP5 REMAKE](https://github.com/medhatk/PSP5-REMAKE)** by **medhatk**.

Bundled typeface: **Plus Jakarta Sans** (SIL OFL 1.1). All Android code, themes, vector icons, shaders, and synthesized audio in Vela are original. Vela is not affiliated with or endorsed by Sony Interactive Entertainment Inc., Valve Corporation, or Google LLC.
