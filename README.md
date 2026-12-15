<div align="center">

<img src="docs/assets/vela-icon.png" alt="Vela Launcher Icon" width="128" height="128" />

# Vela

**An open-source Android launcher written entirely in Kotlin and Jetpack Compose. Console-style navigation, animated backdrops, a built-in Media Hub, a Control Center and a Standby Screen, on phones, tablets and handhelds.**

**English** · [العربية](README.ar.md)

<p align="center">
  <a href="https://github.com/medhatk/vela/releases/latest"><img alt="Release" src="https://img.shields.io/github/v/release/medhatk/vela?style=for-the-badge&label=Release&color=7F52FF"></a>
  <a href="https://github.com/medhatk/vela/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/medhatk/vela/total?style=for-the-badge&label=Downloads&color=2ea44f"></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/github/license/medhatk/vela?style=for-the-badge&label=License&color=blue"></a>
  <a href="#download--install"><img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white"></a>
  <a href="https://kotlinlang.org"><img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white"></a>
  <a href="https://github.com/medhatk/vela/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/medhatk/vela?style=for-the-badge&label=Stars&color=yellow"></a>
</p>

[Downloads](https://github.com/medhatk/vela/releases) · [Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Build from source](#build-from-source) · [License](#license)

</div>

---

**Vela** (`org.medhatk.vela`) is a free, open-source Android launcher built from scratch in Kotlin and Jetpack Compose. It runs on phones, tablets and handhelds from **Android 8.0 (API 26)** up. The goal is to bring back the feel of a game console: big cards for your games and apps, navigation with a D-pad, stick or keyboard, animated backdrops, a built-in retro game player, and no tracking or ads anywhere.

---

## Screenshots

Captured on real Android hardware (landscape layout):

| Home · Game Artwork Backdrop | Apps · Animated Backdrop |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1-home.png" alt="Home screen with full-bleed PSP game artwork backdrop" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2-apps.png" alt="Apps carousel with icon-tinted ambient wash and wave backdrop" width="100%" /> |

| Library | Media Hub · Music |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3-library.png" alt="Unified app and game library grid" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4-media-music.png" alt="Built-in Media Hub music player with split-pane Now Playing" width="100%" /> |

| Control Center | Standby Screen (OLED) |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5-control-center.png" alt="Control Center with quick system tiles, sliders and playback controls" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6-standby.png" alt="Low-power OLED Standby Screen with clock and Now Playing" width="100%" /> |

| Emulation · About Game | Settings |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7-about-game.png" alt="Offline ROM metadata inspector showing publisher, region, core and save states" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8-settings.png" alt="Launcher system settings screen" width="100%" /> |

---

## Features

- **Games and Apps home:** A responsive hero-card carousel, with a large 16:9 card in landscape on handhelds and tablets and a portrait layout on phones. Frameless cards with a soft white halo, translucent theme-tinted tabs, an ambient wash tinted from each app icon, pinning, Move reordering with touch arrows, a manual Games/Apps override per item, custom artwork per card through the SAF image picker, and quick App Info and Uninstall actions.
- **Built-in, extensible emulation (PS1, N64, GBA, PSP and SNES):** A bundled LibretroDroid (`GPL-3.0`) runtime with the **PCSX-ReARMed** (`GPL-2.0-or-later`, PS1), **Mupen64Plus-Next GLES3** (`GPL-2.0-or-later`, N64), **mGBA** (`MPL-2.0`, GBA), **PPSSPP** (`GPL-2.0-or-later`, PSP) and **Beetle Supafaust** (`GPL-2.0-or-later`, SNES) cores. Each core gets its own tab in the top bar (`Games | PS1 | N64 | GBA | PSP | SNES | Apps | Library | Media`). You also get a SAF BIOS folder picker with HLE fallbacks, SAF ROM folder scanning and single-file import, graphics quality and resolution presets with live shaders (Sharp, LCD, CRT), an interactive per-console touch layout editor, an offline embedded ROM metadata inspector (*About game*), automatic local and online game cover art and metadata sync, automatic SRAM saves, and 3 save-state slots.
- **Game boot screen:** A console-inspired Vela startup screen and a synthesized harmonic boot chime whenever you launch an emulated or Android game. It respects Reduce Motion and can be skipped with a tap.
- **Library, categories and search:** A full app library including work profiles via `LauncherApps`, Name and Recently Added sorting, custom user categories with optional SAF background images, and live ranked search that shows games and apps in a 4-column card grid.
- **Built-in Media Hub:**
  - **Music:** A split-pane layout with the library on the left and Now Playing on the right, powered by AndroidX Media3 (`ExoPlayer`) and a foreground `MediaSessionService`. Tracks, Albums and Folders tabs, embedded or `cover.jpg` album art, shuffle, hold-to-seek (`-10s` / `+10s`), a media notification, audio focus handling, and a compact Now Playing pill in the top bar.
  - **Pictures:** A responsive gallery, a full-screen swipe and D-pad viewer, and an internal launcher wallpaper that never touches your system wallpaper.
  - **Videos:** A full-screen Media3 player that pauses music automatically, seeks by 10 seconds, and keeps your resume position in Room.
- **Control Center:** An Android-style slide and fade quick panel with a uniform tile grid, real media volume through `AudioManager`, brightness through `WRITE_SETTINGS` or in-window dimming, real `Settings.Panel` and system settings shortcuts (Wi-Fi, Bluetooth, Sound, Settings), live playback controls, and direct Settings and Themes shortcuts. No fake toggles.
- **Standby Screen:** A theme-styled or pure-black low-power OLED clock with 12h/24h/system time, date, battery and charging indicator, Media3 controls, `FLAG_KEEP_SCREEN_ON`, in-app brightness dimming and restore, minute-aligned ticks, and AMOLED burn-in drift.
- **18 original themes, audio and startup:** 18 WCAG 2.1 AA-verified themes managed in Settings, AGSL `RuntimeShader` backdrops on Android 13+ with an allocation-free Canvas fallback on Android 8 to 12, a pure-Kotlin synthesized 25-cue PCM UI sound engine with zero bundled binary audio, and a skippable dust-wave startup sequence.
- **10 languages and accessibility:** Complete translations for `en`, `sv`, `de`, `fr`, `es`, `it`, `nl`, `pt`, `ru` and `ja`, per-app language override, TalkBack semantics, support for 200% font scale, and a Reduce Motion mode.
- **Strictly opt-in Android extras:**
  - **Accessibility lock and screenshot (Android 9+):** Disabled by default and hidden from the UI until you enable it explicitly, with `canRetrieveWindowContent="false"`.
  - **Notification listener:** Disabled by default. Shows what other apps are playing when Vela's own player is idle.
  - **SAF file manager:** Scoped folder browsing, folder creation, conflict-safe duplicate with progress, and delete through Android's Storage Access Framework.
  - **Game previews:** Off by default.

---

## Download & Install

| Method | How | Notes |
| :--- | :--- | :--- |
| **GitHub Releases** | [Latest release](https://github.com/medhatk/vela/releases/latest) | Download the `.apk` and install it. You will need to allow installs from unknown sources. |
| **F-Droid** | Not published yet | The build is F-Droid friendly (`GPL-3.0-or-later` and a reproducible build). |
| **From source** | [Build from source](#build-from-source) | The safest option if you want to build it yourself. |

After installing, press Home and pick **Vela** as your default launcher.

> **Note:** The app is still in alpha (`0.1.0-alpha`), so some things may be missing or may change.

---

## Build from Source

### Requirements

- JDK 17 or newer (tested with JDK 21 and Android Studio JBR 25)
- Android SDK Platform 37 and `build-tools;36.0.0`

### One command to build and verify

```sh
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug assembleRelease
```

Outputs:

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Unsigned release APK (R8 minified, F-Droid reproducible): `app/build/outputs/apk/release/app-release-unsigned.apk`

### Signed release build (signing key kept outside the repo)

Never commit `.jks`, `.keystore` or `keystore.properties` (all of them are in `.gitignore`). Put your signing details in a `keystore.properties` file at the project root or in environment variables:

```sh
VELA_KEYSTORE_PATH=/path/to/vela-release.jks \
VELA_KEYSTORE_PASSWORD='...' \
VELA_KEY_ALIAS='vela' \
VELA_KEY_PASSWORD='...' \
./gradlew assembleRelease
```

See [`docs/release-checklist.md`](docs/release-checklist.md) for creating the signing key, SHA-256 checksums, F-Droid and IzzyOnDroid submission and Google Play pre-flight checks, [`docs/qa-checklist.md`](docs/qa-checklist.md) for the real-device QA matrix, and [`docs/porting-notes.md`](docs/porting-notes.md) for the original architecture and porting reference.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.2.10` |
| **UI** | Jetpack Compose (BOM `2025.05.00`) and Material 3 |
| **State** | ViewModel, Lifecycle `2.9.0` and Coroutines `1.10.2` |
| **Storage** | Room `2.8.5` (via KSP `2.3.15`) and DataStore Preferences `1.3.0` |
| **Media** | AndroidX Media3 / ExoPlayer `1.6.1` |
| **Emulation** | LibretroDroid `0.13.2` with PS1, N64, GBA, PSP and SNES cores |
| **Graphics** | AGSL `RuntimeShader` on Android 13+, with a Canvas fallback on Android 8 to 12 |
| **Build** | Gradle Kotlin DSL and AGP `9.1.1` |
| **Quality** | Detekt `2.0.0-alpha.8`, Android Lint and JUnit `4.13.2` |
| **Targets** | `compileSdk 37` · `targetSdk 37` · `minSdk 26` |

---

## Privacy & Permissions

- **Zero tracking, zero ads, zero analytics:** Vela has no telemetry, no analytics, no crash reporter, no accounts and no proprietary SDKs.
- **Single-purpose `INTERNET` and `ACCESS_NETWORK_STATE` permissions (Game Covers & Metadata Only):** Vela declares `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` solely to detect connectivity and automatically download missing retro game cover art over HTTPS from **Libretro Thumbnails** (`https://thumbnails.libretro.com`) and game metadata from **Libretro Database** (`https://github.com/libretro/libretro-database`). Downloaded covers (`filesDir/emulation/covers/`) and metadata (`filesDir/emulation/metadata/`) are cached permanently on your device so everything works offline afterward, and no personal data, device identifiers or usage data is ever sent.
- **Minimal permissions:**
  - `LauncherApps` instead of `QUERY_ALL_PACKAGES`.
  - Storage Access Framework (`OpenDocument` / `OpenDocumentTree`) instead of `MANAGE_EXTERNAL_STORAGE`.
  - Media read permissions (`READ_MEDIA_*` / `READ_EXTERNAL_STORAGE`), `POST_NOTIFICATIONS`, `WRITE_SETTINGS`, Accessibility and the notification listener are all optional and only requested when you choose to use those features.
- **Everything else works offline:** apps, emulation, media, settings, saves and custom artwork all run on your device with no internet connection.

---

## Contributing

Contributions are welcome, as long as they keep the project's principles intact:

1. **Free and open source only (GPL-3.0-or-later and F-Droid compatible):** no proprietary SDKs, closed-source binaries, Google Play Services or non-free dependencies.
2. **Minimal, single-purpose network and zero tracking:** no additional network endpoints beyond Libretro Thumbnails/Database cover and metadata caching, and zero analytics, telemetry or crash-reporting libraries.
3. **Original, trademark-clean assets:** never copy proprietary artwork, icons, fonts, audio or brand names (PlayStation, PSP, DualSense and the like) into code, strings or themes.
4. **Honest Android integration:** standard AndroidX libraries, `LauncherApps` (never `QUERY_ALL_PACKAGES`) and the Storage Access Framework (never `MANAGE_EXTERNAL_STORAGE`). Any sensitive capability stays opt-in and hidden while disabled.

Before you open a pull request, run the full verification suite. It must pass with **0 Detekt issues**, **0 Android Lint errors** and **all tests green**:

```sh
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug assembleRelease
```

- Default strings live in `app/src/main/res/values/strings.xml`. Add a translation for all nine other locales, or mark a string `translatable="false"`.
- Any new or edited theme must pass `ThemeContrastTest` (WCAG 2.1 AA at `>= 4.5:1`).
- Update [`CHANGELOG.md`](CHANGELOG.md) under `[Unreleased]` for anything users will notice.

Read [`CONTRIBUTING.md`](CONTRIBUTING.md) for the full guidelines.

---

## License

Released under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`). See [`LICENSE`](LICENSE) and [`NOTICE.md`](NOTICE.md).

- **Author:** [medhatk](https://github.com/medhatk)
- **Bundled typeface:** Plus Jakarta Sans (SIL OFL 1.1)
- **Emulation:** LibretroDroid (`GPL-3.0`) with the PCSX-ReARMed (`GPL-2.0-or-later`), Mupen64Plus-Next (`GPL-2.0-or-later`), mGBA (`MPL-2.0`), PPSSPP (`GPL-2.0-or-later`) and Beetle Supafaust (`GPL-2.0-or-later`) cores, plus community artwork and metadata from Libretro Thumbnails and Libretro Database. Details in [`NOTICE.md`](NOTICE.md).
- **Inspiration:** Vela is written from scratch in Kotlin and Jetpack Compose, and borrows layout and navigation ideas from [PSP5 REMAKE](https://github.com/medhatk/PSP5-REMAKE), also by medhatk.
- All Android code, themes, vector icons, shaders, and synthesized audio in Vela are original. Vela is independent and is not affiliated with or endorsed by Sony Interactive Entertainment Inc., Valve Corporation or Google LLC.

---

## Links & Contact

<p align="center">
  <a href="https://github.com/medhatk"><img alt="GitHub" src="https://img.shields.io/badge/GitHub-medhatk-181717?style=for-the-badge&logo=github&logoColor=white"></a>
  <a href="https://www.linkedin.com/in/medhat-karam"><img alt="LinkedIn" src="https://img.shields.io/badge/LinkedIn-Medhat%20Karam-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white"></a>
  <a href="https://www.instagram.com/medhatkaram7.7/"><img alt="Instagram" src="https://img.shields.io/badge/Instagram-medhatkaram7.7-E4405F?style=for-the-badge&logo=instagram&logoColor=white"></a>
  <a href="https://www.facebook.com/medhat.karam.549/"><img alt="Facebook" src="https://img.shields.io/badge/Facebook-Medhat%20Karam-1877F2?style=for-the-badge&logo=facebook&logoColor=white"></a>
  <a href="https://portfolio-medhat-karam-qdsm.vercel.app/"><img alt="Portfolio" src="https://img.shields.io/badge/Portfolio-Medhat%20Karam-000000?style=for-the-badge&logo=vercel&logoColor=white"></a>
  <a href="mailto:medhatkaram76@outlook.com"><img alt="Email" src="https://img.shields.io/badge/Email-medhatkaram76%40outlook.com-0078D4?style=for-the-badge&logo=microsoftoutlook&logoColor=white"></a>
</p>

## Support the Project

<p align="center">
  <a href="https://paypal.me/Medhtkaram"><img alt="Donate with PayPal" src="https://img.shields.io/badge/Donate-PayPal-00457C?style=for-the-badge&logo=paypal&logoColor=white"></a>
</p>

Vela is completely free and open source, with no ads, no tracking and no paid tier. If you want to support its continued development, any donation makes a difference.
