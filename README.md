# Direct Radio Info

[![Download Latest Version](https://img.shields.io/badge/Download-Latest%20Version-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Bit-manipulators/direct-radio-info/releases/latest)

A lightweight Android utility that directly opens Android's hidden **Radio Info** (`*#*#4636#*#*` / Phone Information) settings screen immediately when you tap the app icon.

## Features

- **One-Tap Direct Launch:** Tapping the app icon immediately opens `RadioInfo` / `TestingSettings` across supported AOSP, Pixel, Nothing, Motorola, OnePlus, and Xiaomi builds without showing an unnecessary home screen.
- **Graceful Fallback:** On OEMs or carrier builds that restrict external `RadioInfo` launches, displays quick options to retry, open the dialer prefilled with `*#*#4636#*#*`, or open Mobile Network Settings.
- **Future Update Notifications:** Automatically checks GitHub Releases (`Bit-manipulators/direct-radio-info`) in the background via `WorkManager` and posts a notification when a newer version is published. Long-press the app icon and tap **Updates** to check manually anytime.
- **Automated CI Builds:** APKs are compiled, tested, and linted via GitHub Actions.

## Package Details

- **Package / Application ID:** `com.directradioinfo.bitmanipulators.app`
- **Minimum SDK:** Android 7.0 (API 24)
- **Target / Compile SDK:** Android 15 (API 35)

## Building via GitHub Actions

Push commits to `main` or push a version tag (e.g., `v1.0.0`) to trigger `.github/workflows/build-apk.yml`.
Tagged builds (`v*`) and manual `workflow_dispatch` runs automatically publish a GitHub Release with the APK attached.
