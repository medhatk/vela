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

### Phase 2 — Design System, Themes, Input Model & Backdrop Renderer
- Bundled SIL OFL 1.1 **Plus Jakarta Sans** static weights (`Regular`, `Medium`, `SemiBold`, `Bold`) and recorded attribution in `NOTICE.md`.
- Implemented all 18 original trademark-free Vela themes (`VelaThemeRegistry`), motion tokens (`VelaMotionTokens`), and Compose theme locals (`VelaTheme`).
- Added original vector button glyphs and key caps (`VelaActionGlyph`, `VelaGlyphBadge`, `VelaKeyCap`, `VelaActionHint`).
- Built unified `VelaAction`, `FocusState`, `FocusReducer`, `RepeatDirectionController`, and `KeyEventMapper` (D-pad, keyboard, gamepad, analog stick, and A/B confirm swap).
- Implemented GPU-native AGSL `RuntimeShader` backdrops on Android 13+ (API 33+) with an allocation-free Canvas fallback on Android 8–12 (API 26–32), respecting `reduceMotion`.
- Wired interactive 18-theme switching and touch + key/gamepad focus navigation into `HomeScreen` and added unit tests for themes, focus rules, repeat timing, and key mapping.

### Phase 3 — Home: Games and Apps Tabs
- Added Room (`2.8.5` via KSP `2.3.15`) for per-app pins, Move reorder rank, Games/Apps manual override, and launch timestamps (`VelaDatabase`, `RoomAppMetadataRepository`), plus DataStore Preferences (`1.3.0`) for persistent launcher settings (`DataStoreSettingsRepository`).
- Implemented `HomeCatalogBuilder` for Games/Apps partitioning, pinned-first + recent-8 (or all-games) ordering, trailing Library shortcut card, and Move-mode reordering.
- Added `SystemStatusRepository` (live clock and battery/charging broadcasts) and `IconAccentExtractor` (ambient backdrop tint from the selected app icon after 180 ms dwell).
- Built responsive `HomeTopBar` (4 tabs with animated active pill, L/R & swipe switching, live clock & animated charging battery), `HeroCardRow` (landscape 16:9 hero + neighbors and mobile portrait layout), `ItemOptionsSheet` (Pin/Unpin, Move, Mark as Game/App, All Games toggle, Android App Info, Uninstall), and Library/Media previews.
- Added unit tests for `HomeCatalogBuilder` and expanded `HomeViewModelTest`.

### Phase 4 — Library, Categories & Search
- Upgraded `VelaDatabase` to version 2 (`MIGRATION_1_2`) with `CategoryEntity`, `CategoryMembershipEntity`, and `RoomCategoryRepository`, plus DataStore keys for `librarySortMode`, independent Games/Library active categories, and remembered `lastTab` / `lastSelectedKey`.
- Implemented full `LibraryScreen` grid with category title + item count header, Name / Recently Added sort pill, pin indicators, long-press / Options menu (`Add to category`, sort toggle), and persisted position restoration on startup.
- Added `CategoryPickerSheet` (All + user categories with create, rename, delete, and SAF `OpenDocument` background picker with persistable URI permission), `CategoryAssignSheet`, active category label inside `HomeTopBar` tab pill (`Games · <Category>` / `Library · <Category>`), and category background layer in `HomeScreen`.
- Added live `SearchScreen` (`AppSearchFilter` ranking prefix → word-boundary → substring → package matches) with auto-focused system IME, hardware keyboard passthrough, D-pad/gamepad navigation, and instant launch.
- Added `AppSearchFilterTest` and expanded `HomeCatalogBuilderTest` and `HomeViewModelTest` (27 unit tests total).

### Phase 5 — Media Hub
- Added AndroidX Media3 (`1.6.1`, Apache 2.0) and upgraded `VelaDatabase` to version 3 (`MIGRATION_2_3`) with `VideoProgressEntity` (`RoomVideoProgressRepository`) plus `launcherWallpaperUri` in DataStore.
- Added runtime media permissions flow (`READ_MEDIA_AUDIO`/`IMAGES`/`VIDEO` on Android 13+, `READ_EXTERNAL_STORAGE` on Android 8–12, plus optional `POST_NOTIFICATIONS`) with graceful permission explanation cards and empty states when denied.
- Built **Music** (`MediaStoreRepository`, `MediaArtworkLoader` with embedded tag art + `cover.jpg`/`folder.jpg` fallback, `VelaMusicService` foreground `MediaSessionService` with media notification & audio focus, `Media3MusicController`, Tracks & Albums views, Now Playing deck with shuffle + hold-to-seek, and compact Now Playing pill in `HomeTopBar` on other tabs).
- Built **Pictures** (responsive thumbnail grid, full-screen viewer with swipe/D-pad navigation, and internal "Set as launcher wallpaper" stored inside Vela without changing system wallpaper).
- Built **Videos** (thumbnail grid with duration & resume badges, Media3 `ExoPlayer` full-screen player with automatic background-music pause, audio focus coordination, 10-second seek, and persistent resume position).
- Added `MediaHelpersTest` and `MediaHubViewModelTest` (34 unit tests total).

### Phase 6 — Control Center
- Added `ControlCenterSheet` opened by swiping down on `HomeTopBar`, tapping the top-bar Control Center button, or triggering `VelaAction.ControlCenter`, and dismissed via swipe-up, tap outside, or `Back`.
- Implemented `SystemControlRepository` and `SystemControlMath` for real Android controls with zero fake toggles:
  - Live **Media Volume** slider backed by `AudioManager.STREAM_MUSIC`.
  - Live **Brightness** slider writing `Settings.System.SCREEN_BRIGHTNESS` when `WRITE_SETTINGS` is granted, or adjusting in-window brightness with a direct shortcut to Android's "Modify system settings" permission page when not granted.
  - Real system panels via `Settings.Panel` on Android 10+ (with standard `Settings.ACTION_*` fallbacks on Android 8–9) for Wi-Fi / Internet, Bluetooth, Sound Panel, and Android Settings.
  - Live Music playback controls (Prev / Play-Pause / Next or Open Music) and Themes shortcut; Standby, Launcher Settings, Lock, and Screenshot entries stay hidden via `ControlCenterCapabilities` until Phases 7–9 wire their real screens/services.
- Added `SystemControlMathTest` and Control Center coverage in `HomeViewModelTest` (38 unit tests total).

### Phase 7 — Standby Screen
- Added `StandbyScreen` and `StandbyHelpers` with theme-styled clock, date, live battery/charging status, and Media3 music controls (Prev / Play-Pause / Next).
- Added `ClockFormatMode` (`SYSTEM`, `HOUR_12`, `HOUR_24`) and `standbyLowPower` preferences in DataStore.
- Implemented power-conscious standby lifecycle: `FLAG_KEEP_SCREEN_ON` (no extra wake locks), in-app window brightness dimming automatically restored on exit, minute-aligned clock ticks (no continuous 60 fps shader loop), non-repeating sinusoidal AMOLED burn-in drift (`±22 dp × ±16 dp`), and a pure-black Low-Power OLED mode.
- Enabled the real **Standby** entry inside `ControlCenterSheet` and wired instant wake on touch, hardware key, or gamepad input.
- Added `StandbyHelpersTest` and Standby flow tests in `HomeViewModelTest` (41 unit tests total).

### Phase 8 — Settings, Themes, Localization, Synthesized Audio & Startup Experience
- Built 5-page `SettingsScreen` (**System**, **Launcher**, **Theme**, **Language**, **About**) wired into Control Center (`Launcher Settings`) and `VelaAction.Settings`, refactored `LauncherSettingsRepository` to a clean `update { ... }` API, and added duplicate-app hiding (`hideDuplicateApps`), startup intro toggle, UI sound volume, and SAF launcher wallpaper picker.
- Implemented pure-Kotlin 44.1 kHz 16-bit PCM `VelaSoundSynthesizer` & `VelaSoundEngine` covering all 25 UI cues (including exact GPL-3.0 `SND_CHARGE` E5→B5 chime, perceptual volume curve, and cooldown guards) with zero copied binary sound files.
- Implemented unified `StartupOverlay` dust-wave + Vela sail-V logo intro (`seed = 0x5eed5`, cyan→cobalt S-curve wave, skippable after 0.30 s, shortened under Reduce Motion, toggleable in Settings).
- Implemented per-app locale switching (`AppLocaleHelper` via `LocaleManager` on Android 13+ and `createConfigurationContext` on Android 8–12) and complete 10-language localization (`en`, `sv`, `de`, `fr`, `es`, `it`, `nl`, `pt`, `ru`, `ja`) with 0 Android Lint missing-translation/quantity errors.
- Added `VelaSoundSynthesizerTest` and Settings coverage in `HomeViewModelTest` (45 unit tests total).

### Phase 9 — Optional Android Extras
- Added strictly opt-in `VelaAccessibilityService` (`canRetrieveWindowContent="false"`, zero event monitoring) for on-demand Lock Screen and Screenshot via `performGlobalAction` (API 28+); Lock and Screenshot entries in `ControlCenterSheet` and `StandbyScreen` remain hidden unless the user enables the service.
- Added strictly opt-in `VelaMediaListenerService` and `ExternalMediaMonitor` with `NowPlayingMerger` to display and control active external media players in the Top Bar pill, Control Center, and Standby Screen whenever Vela's internal player is idle or paused.
- Added SAF-only `SafFileRepository`, `SafConflictResolver`, and `FileManagerSheet` (`OpenDocumentTree` browsing, folder creation, conflict-safe duplicate with progress bar, and deletion — zero `MANAGE_EXTERNAL_STORAGE`).
- Added optional `enableGamePreviews` setting (off by default, 900 ms dwell cue on focused games) and updated all 10 language string tables.
- Added `Phase9ExtrasTest` covering `NowPlayingMerger` and `SafConflictResolver` (48 unit tests total).

### Phase 10 — Performance, Accessibility & QA
- Added `androidx.profileinstaller` (`1.4.1`) and curated ART Baseline Profile rules (`app/src/main/baseline-prof.txt`) covering cold-start, catalog, theme, backdrop, and hero-row hot paths, plus hardened `app/proguard-rules.pro` for release R8 minification.
- Added TalkBack `semantics` (`Role.Tab`, `Role.Button`, `contentDescription`, `selected`) across `HomeTopBar` and `HeroCardRow`, multi-line title wrapping (`maxLines = 2`) for 200% font scaling, and frozen dust-wave motion under `reduceMotion` in `StartupOverlay`.
- Added `ThemeContrastTest` enforcing WCAG 2.1 AA (`>= 4.5:1`) contrast across all 18 themes (and tuned `SLATE_EMERALD`'s pill fill from `#159485` to `#0C7266` with `#FFFFFF` ink to exceed 5.5:1).
- Added `EdgeCaseQaTest` (1,200+ app catalog normalization/sorting/search, uninstalled pinned app resilience, personal + work profile isolation), Compose UI test `HomeNavigationUiTest` (`compileDebugAndroidTestKotlin` verified), and `docs/qa-checklist.md` (52 unit tests total).

### Phase 11 — Release
- Configured reproducible R8 release builds in `app/build.gradle.kts` (`dependenciesInfo` disabled for F-Droid, optional external signing via gitignored `keystore.properties` or `VELA_KEYSTORE_*` environment variables, clean unsigned fallback when unconfigured) and stripped Media3's transitive `ACCESS_NETWORK_STATE` permission via `tools:node="remove"` so the merged APK declares zero network permissions.
- Added F-Droid / IzzyOnDroid Fastlane metadata under `fastlane/metadata/android/en-US/` (`title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/1.txt`).
- Expanded `.github/workflows/ci.yml` to verify `compileDebugAndroidTestKotlin` and `assembleRelease`, and added `.github/workflows/release.yml` for tag-triggered signed APK releases with `SHA256SUMS.txt`.
- Completed release & community documentation: updated `README.md`, added `CONTRIBUTING.md`, `SECURITY.md`, `.github/ISSUE_TEMPLATE/` (`bug_report.md`, `feature_request.md`, `device_compatibility.md`, `config.yml`), and `docs/release-checklist.md`.

### Phase 12 — Tablet Touch UX, Custom Card Art & Built-in Multi-System Emulation (PS1)
- Overhauled touch-first ergonomics across tablets and phones (`>= 46–48dp` targets, tactile press scale, full tab labels on wide screens, direct Search/Settings/Control Center top-bar buttons, single-tap launch in Library with corner `⋯` options, inline Hero CTA + Move Mode arrows, centered sheets, and tabular clock digits).
- Added per-app custom card artwork (`Room v4`, `MIGRATION_3_4`, SAF `OpenDocument` image picker with LRU-cached full-bleed cover rendering and reset option).
- Integrated extensible built-in Libretro emulation powered by **LibretroDroid 0.13.2** (`GPL-3.0`) and **PCSX-ReARMed** (`GPL-2.0-or-later`, `arm64-v8a` + `armeabi-v7a`) via `EmulatorCoreRegistry`, `Room v5` (`MIGRATION_4_5`), SAF BIOS folder syncing (`BiosSyncManager`) with HLE fallback, SAF ROM folder scanning & single-file import (`RomLibraryScanner`), direct Games tab integration, and full-screen `EmulatorActivity` with multi-touch gamepad overlay, hardware controller input, SRAM memory cards, and 3 Save State slots.
- Credited LibretroDroid and PCSX-ReARMed across all 10 locales in About and `NOTICE.md`, and added `tools/build_cores.sh` for reproducible NDK core builds.
- Added **N64** emulation core (**Mupen64Plus-Next GLES3**, `GPL-2.0-or-later`, `arm64-v8a` + `armeabi-v7a`) via `EmulatorCoreRegistry` with `.z64/.n64/.v64` ROM support, dedicated multi-touch N64 controller layout (`VirtualAnalogStick` + `Stick/D-Pad` toggle + `L/Z/R` + `C`-buttons + `A/B/Start`), zero DB migration required, and updated About credits in all 10 locales + `NOTICE.md`.
- Upgraded `VelaTab` into an extensible sealed hierarchy so every registered emulator core automatically gets its own dedicated Top Bar tab (`Games` | `PS1` | `N64` | `Apps` | `Library` | `Media`), filtering strictly per console with 1-tap ROM folder/file import when empty while `Games` continues to aggregate all games.
- Added **GBA** emulation core (**mGBA**, `MPL-2.0`, `arm64-v8a` + `armeabi-v7a`) via `EmulatorCoreRegistry` with `.gba` ROM support, dedicated multi-touch GBA layout (`L/R` + D-Pad + angled `B/A` + `SELECT/START`), automatic `GBA` Top Bar tab & Settings card, zero DB migration, and updated About credits in all 10 locales + `NOTICE.md`.
