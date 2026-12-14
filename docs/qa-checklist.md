# Vela — Performance, Accessibility & QA Checklist (Phase 10)

## 1. Automated Verification Gates

Run locally or in CI with:

```sh
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug
```

- **Static analysis:** Detekt 2.0 (`0` issues), Android Lint (`0` errors across all 10 locales).
- **Theme Contrast (WCAG 2.1 AA):** `ThemeContrastTest` asserts `>= 4.5:1` contrast across all 18 themes (`textPrimary` on backdrop and panels, `pillInk` on `pillFill`, `selectionInk` on `selectionFill`).
- **Edge-Case Unit QA:** `EdgeCaseQaTest`, `HomeCatalogBuilderTest`, `HomeViewModelTest`, `MediaHubViewModelTest`, `StandbyHelpersTest`, `VelaSoundSynthesizerTest`, `Phase9ExtrasTest`.
- **Compose UI Instrumentation Test:** `HomeNavigationUiTest` verifies TalkBack `contentDescription` labels, tab selection, and Control Center invocation.

## 2. Performance & Baseline Profile

- **Bundled Baseline Profile:** `app/src/main/baseline-prof.txt` + `androidx.profileinstaller` AOT-compiles cold-start, catalog, theme, backdrop, and hero-row hot paths on install (including F-Droid installs).
- **Targets:**
  - Cold start to first frame: `< 800 ms` on mid-range hardware.
  - Scrolling (`HeroCardRow` / `LibraryScreen` with 300–1200+ apps): steady `60 fps` (lazy icon/thumbnail loading, bounded `LruCache`, zero per-frame allocations).
  - Standby idle power: minute-aligned ticks only, no wake locks beyond `FLAG_KEEP_SCREEN_ON`, no active shader loop, optional pure-black OLED mode.

## 3. Accessibility & Localization Checklist

- [x] TalkBack roles & `contentDescription` on Top Bar tabs, Control Center button, Hero cards, and app icons.
- [x] WCAG 2.1 AA contrast validated programmatically on all 18 themes.
- [x] Font scaling up to 200%: multi-line wrapping (`maxLines = 2`) and scrollable settings/sheets prevent clipped controls.
- [x] Reduced Motion setting disables continuous backdrop shaders, shortens transitions, and freezes dust-wave motion.
- [x] All 10 locales (`en, sv, de, fr, es, it, nl, pt, ru, ja`) verified with zero missing strings or plural quantities; `android:supportsRtl="true"` enabled.

## 4. Manual Device Matrix (Pre-Release Sign-Off)

| Device / API | Launcher Home | Media Hub (Denied & Granted) | Control Center & Standby (1h charger) | Gamepad + Touch | Work Profile |
|---|---|---|---|---|---|
| Android 8.0 / 8.1 (API 26–27, Canvas fallback) | Pending device run | Pending device run | Pending device run | Pending device run | Pending device run |
| Android 10 (API 29, `Settings.Panel`) | Pending device run | Pending device run | Pending device run | Pending device run | Pending device run |
| Android 13 (API 33, AGSL shader + `READ_MEDIA_*`) | Pending device run | Pending device run | Pending device run | Pending device run | Pending device run |
| Android 14+ (API 34+, FGS `mediaPlayback`) | Pending device run | Pending device run | Pending device run | Pending device run | Pending device run |
| Tablet / Landscape (16:9 hero row + 4-col Library) | Pending device run | Pending device run | Pending device run | Pending device run | Pending device run |
