# Security Policy

## Security & Privacy Model

Vela is designed with a minimal attack surface:

- **Single-purpose network access (Game Covers & Metadata Only):** Vela declares `INTERNET` and `ACCESS_NETWORK_STATE` **exclusively** to detect connectivity and fetch missing retro game cover art from `https://thumbnails.libretro.com` and game metadata from `https://raw.githubusercontent.com/libretro/libretro-database` over HTTPS. Downloaded covers and metadata are cached locally on disk. Vela contains zero telemetry, analytics, crash reporters, ads, or cleartext HTTP connections.
- **No broad package or storage permissions:** Vela uses `LauncherApps` for installed app discovery and Storage Access Framework (`OpenDocument` / `OpenDocumentTree`) for user-selected files and folders.
- **Opt-in Accessibility Service (`VelaAccessibilityService`):**
  - Disabled by default and never required to use the launcher.
  - Configured with `android:canRetrieveWindowContent="false"` and zero event subscriptions (`accessibilityEventTypes=""`).
  - Used strictly on explicit user action to invoke `GLOBAL_ACTION_LOCK_SCREEN` or `GLOBAL_ACTION_TAKE_SCREENSHOT` (Android 9+).
- **Opt-in Notification Listener (`VelaMediaListenerService`):**
  - Disabled by default.
  - Reads only active media session metadata (`MediaSessionManager.getActiveSessions`) to display playback title/artist/state and forward play/pause/skip controls; it does not read, store, or transmit general notification content.
- **Reproducible Release Builds:** `dependenciesInfo` is disabled in `app/build.gradle.kts`, and release signing keys are never stored in version control.

## Supported Versions

Security fixes are applied to the `main` branch and the latest released version.

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities.

Instead, report security issues privately using GitHub Security Advisories (**Security → Advisories → Report a vulnerability**) on the repository, or contact the maintainer directly. Include:

- Affected Vela version (`versionName` / commit SHA) and Android version
- Steps to reproduce or proof-of-concept details
- Potential impact and any suggested remediation

You can expect an initial acknowledgment within 7 days and a coordinated fix before public disclosure.
