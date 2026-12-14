# Vela

**Vela** is a free, open-source Android launcher built in Kotlin and Jetpack Compose, recreating the fluid console-style navigation, visual polish, and media-centric feel of [PSP5 REMAKE](https://github.com/medhatk/PSP5-REMAKE) in a clean Android-native rewrite.

## Principles

- **Free & open source:** Licensed under **GPL-3.0-or-later** with FOSS-only dependencies (F-Droid compatible).
- **Private by design:** Zero trackers, zero ads, zero analytics, and no internet permission.
- **Native Android:** Uses `LauncherApps` (not `QUERY_ALL_PACKAGES`), supports work profiles, edge-to-edge rendering, touch + gamepad/keyboard navigation, and `minSdk 26` (Android 8.0+).

## Current Status

- **Phase 0 (Recon & Porting Notes):** Complete — see [`docs/porting-notes.md`](docs/porting-notes.md).
- **Phase 1 (Project Skeleton & Launcher Basics):** Complete — Gradle 9.3.1 / AGP 9.1.1 skeleton, `HOME` launcher manifest, `LauncherApps`-backed `AppRepository`, initial app list screen, Detekt, Android Lint, unit tests, and GitHub Actions CI.
- **Phase 2 (Design System, Themes & Input Model):** Complete — Plus Jakarta Sans typography, 18 original Vela themes, original vector button glyphs, unified `VelaAction`/`FocusState`/`KeyEventMapper` input engine, AGSL `RuntimeShader` (API 33+) + Canvas fallback backdrop renderer, and interactive theme/focus demo.
- **Phase 3 (Home: Games & Apps Tabs):** Complete — Room + DataStore persistence, responsive `HomeTopBar` (4 tabs, live clock & animated battery), `HeroCardRow` (landscape 16:9 & portrait), ambient icon-accent wash, Games/Apps manual override, Pin/Move reordering, and `ItemOptionsSheet` (App Info, Uninstall).
- **Phase 4 (Library, Categories & Search):** Complete — Room v2 categories (`MIGRATION_1_2`) with create/rename/delete/assign and optional SAF background images, independent Games/Library category filters (active category shown in top-bar pill), `LibraryScreen` with Name / Recently Added sorting and remembered startup position, and live ranked `SearchScreen`.
- **Phase 5 (Media Hub):** Complete — Android 13+/legacy media permissions flow with graceful denied/empty states, Media3 foreground `VelaMusicService` (Tracks, Albums, embedded/`cover.jpg` art, shuffle, hold-to-seek, notification & audio focus, Top Bar Now Playing pill), Pictures gallery with fullscreen viewer & internal launcher wallpaper, and Media3 Video player with 10s seek & Room v3 resume positions.
- **Phase 6 (Control Center):** Complete — Swipe-down / top-bar Control Center with real `AudioManager` media volume slider, `WRITE_SETTINGS`/window brightness slider, `Settings.Panel` / Android system panel launchers (Wi-Fi, Bluetooth, Sound, Settings), live Music controls, and Themes shortcut (zero fake toggles).
- **Phase 7 (Standby Screen):** Complete — Theme-styled & pure-black Low-Power OLED Standby screen opened from Control Center with 12/24h/system clock, date, battery, Media3 controls, `FLAG_KEEP_SCREEN_ON`, in-app brightness dim/restore, minute-aligned updates, AMOLED burn-in drift, and tap/key/gamepad wake.
- **Phase 8 (Settings, Localization, Audio & Startup):** Complete — 5-page Settings (System, Launcher, Theme, Language, About), pure-Kotlin 25-cue PCM UI sound synthesizer & `AudioTrack` engine (zero bundled binary audio), unified cyan→cobalt dust-wave + Vela logo startup sequence, and complete 10-language localization (`en, sv, de, fr, es, it, nl, pt, ru, ja`).
- **Phase 9 (Optional Android Extras):** Complete — Strictly opt-in Accessibility Lock/Screenshot service (API 28+, hidden when disabled), opt-in Notification Listener external Now Playing monitor, SAF-only File Manager (`OpenDocumentTree`, conflict-safe copy with progress, mkdir/delete), and off-by-default Game Previews setting.
- **Phase 10 (Performance, Accessibility & QA):** Complete — Bundled ART Baseline Profile (`baseline-prof.txt` + `profileinstaller`), R8 rules, TalkBack semantics & 200% font-scale support, WCAG 2.1 AA contrast verification across all 18 themes (`ThemeContrastTest`), 1,200+ app & edge-case QA tests, Compose UI navigation test, and [`docs/qa-checklist.md`](docs/qa-checklist.md).

## Building

Requires JDK 17+ (tested on JDK 25 via Android Studio JBR) and Android SDK Platform 37 (`build-tools;36.0.0`).

```sh
./gradlew detekt testDebugUnitTest lintDebug assembleDebug
```

## License & Credits

GNU General Public License v3.0 or later — see [`LICENSE`](LICENSE) and [`NOTICE.md`](NOTICE.md).
