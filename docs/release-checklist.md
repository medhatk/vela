# Vela Release Checklist

Use this checklist when preparing a public release after real-device QA passes.

## 1. Real-Device QA Gate

- Complete [`docs/qa-checklist.md`](qa-checklist.md) on physical hardware (phone, tablet/handheld, gamepad/keyboard, TalkBack, 200% font scale, work profile).
- Capture clean device screenshots (landscape & portrait) and place them under:
  - `fastlane/metadata/android/en-US/images/phoneScreenshots/`
  - Optional: `fastlane/metadata/android/en-US/images/sevenInchScreenshots/` / `tenInchScreenshots/`
  - Confirm zero copyrighted third-party game covers or Sony trademarks appear in screenshots.

## 2. Version Bump & Changelog

1. Update `versionCode` (increment integer) and `versionName` (SemVer, e.g., `0.1.0`) in `app/build.gradle.kts`.
2. Add matching release notes in `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (max 500 characters).
3. Move `[Unreleased]` entries in `CHANGELOG.md` under the new version heading with release date.

## 3. Generate & Store Release Signing Key (Outside Repo)

Never commit keystores or `keystore.properties` into Git. Generate once and back up securely offline:

```sh
keytool -genkeypair -v \
  -keystore "$HOME/.config/vela-signing/vela-release.jks" \
  -alias vela \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

## 4. Build & Verify Signed Release APK

```sh
VELA_KEYSTORE_PATH="$HOME/.config/vela-signing/vela-release.jks" \
VELA_KEYSTORE_PASSWORD='...' \
VELA_KEY_ALIAS='vela' \
VELA_KEY_PASSWORD='...' \
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug assembleRelease
```

Verify the signed APK and generate its checksum:

```sh
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk > SHA256SUMS.txt
```

Verify manifest permissions contain no `QUERY_ALL_PACKAGES` or `MANAGE_EXTERNAL_STORAGE` (`INTERNET` and `ACCESS_NETWORK_STATE` are used solely for automatic HTTPS game cover art and metadata syncing from Libretro):

```sh
aapt2 dump permissions app/build/outputs/apk/release/app-release.apk
```

## 5. GitHub Release

1. Tag the release commit (`git tag -s v0.1.0 -m "Vela 0.1.0"`).
2. Push the branch and tag when ready (`git push origin main --tags`), or upload `app-release.apk` and `SHA256SUMS.txt` manually to GitHub Releases.
3. If using `.github/workflows/release.yml`, configure repository secrets:
   - `VELA_KEYSTORE_BASE64` (`base64 -w0 vela-release.jks`)
   - `VELA_KEYSTORE_PASSWORD`
   - `VELA_KEY_ALIAS`
   - `VELA_KEY_PASSWORD`

## 6. F-Droid & IzzyOnDroid Submission

Vela already includes:
- `GPL-3.0-or-later` license & FOSS-only Gradle dependencies
- `dependenciesInfo { includeInApk = false; includeInBundle = false }` for reproducible builds
- Fastlane metadata under `fastlane/metadata/android/en-US/`

Starter F-Droid recipe (`metadata/org.medhatk.vela.yml`):

```yaml
Categories:
  - System
  - Theming
License: GPL-3.0-or-later
SourceCode: https://github.com/medhatk/vela
IssueTracker: https://github.com/medhatk/vela/issues
Changelog: https://github.com/medhatk/vela/blob/main/CHANGELOG.md

AutoName: Vela

RepoType: git
Repo: https://github.com/medhatk/vela.git

Builds:
  - versionName: 0.1.0
    versionCode: 1
    commit: v0.1.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 0.1.0
CurrentVersionCode: 1
```

- **IzzyOnDroid:** Submit via IzzyOnDroid repo request pointing at signed GitHub Releases (`*.apk`) with Fastlane metadata already in place.
- **F-Droid Main Repo:** Open a merge request against `fdroid/fdroiddata` with the recipe above and run `fdroid lint org.medhatk.vela` + `fdroid build --test org.medhatk.vela`.

## 7. Optional Google Play Pre-Flight (Future)

Only if deciding to publish on Google Play later:
- Confirm all store text, icon, screenshots, and theme names contain zero third-party trademarks.
- Review Google Play's Accessibility API policy: `VelaAccessibilityService` is strictly opt-in for user-triggered Lock Screen / Screenshot; if Google Play rejects Accessibility for a launcher, publish a `play` product flavor without `VelaAccessibilityService` while keeping the full FOSS build on F-Droid and GitHub Releases.
- Complete the Data Safety declaration ("No data collected, no data shared").
