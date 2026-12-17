---
title: "Nothing Lab Android App: Glyph Matrix Animations, Nothing-Style Widgets and Live Wallpapers"
description: "Technical report for Nothing Lab, a free, open-source Android app offering 39 home screen widgets, custom live wallpapers, and Glyph Matrix animations for Nothing Phone (3) and Phone (4a) Pro."
keywords:
  - Nothing Phone Glyph Matrix app
  - Nothing Phone (3) Glyph animations
  - Nothing Phone 4a Pro widgets
  - Nothing-style home screen widgets
  - custom Glyph animations
  - live video wallpaper Android
---

# Nothing Lab: Technical Project Report

This report covers how Nothing Lab is built. For what the app does, which phones it supports and how to install it, see the [README](../README.md).

## Technical implementation

| Component | Implementation |
|---|---|
| Application ID | `dev.personal.glyphlab` |
| Android namespace | `com.phoenix.nothingwidget` |
| Minimum SDK | 34 (Android 14) |
| Target SDK | 37 |
| Language | Kotlin |
| App UI | Jetpack Compose |
| Home screen widgets | Android App Widgets, `RemoteViews` |
| Storage | Local preferences, DataStore, and private files |
| Background work | AndroidX WorkManager for scheduled refreshes and update checks |
| Glyph hardware | Nothing Glyph Matrix SDK 2.0 |
| Release builds | Signed APKs, R8 shrinking, Baseline Profile, GitHub Actions |

## Design notes

- **Widgets** render off the main thread and avoid wake-up alarms. Per-widget resources live in `app/src/widgets/<name>/res/` and are added to the main source set by Gradle.
- **Startup and updates** use pre-generated Baseline Profiles (`app/src/main/generated/baselineProfiles/baseline-prof.txt` and `startup-prof.txt`) with `profileinstaller`. Update APKs download through an application-scoped manager with SHA-256 verification.
- **App state** keeps wallpaper and Glyph preview logic in `WallpaperController` and `GlyphPreviewController`, leaving `NothingLabActivity` responsible for lifecycle and widget refresh wiring.
- **Glyph animations** use separate files for each phone. The app shows only animations made for the selected phone and never scales an animation from one matrix to the other. Imported files are validated before they are accepted.
- **Glyph Carousel** can be added only once, because every instance would control the same rear Glyph Matrix.
- **Backups** are local JSON files. They leave out widget settings because those are tied to Android widget IDs, which can change when a widget is added again.

## Build and release pipeline

The build downloads the official Nothing Glyph Matrix SDK and verifies its checksum. The SDK is not committed because its license restricts redistribution.

GitHub Actions builds and publishes a signed release APK when `versionName` changes on `master`. Versioning rules and release notes are in [VERSION.md](../VERSION.md). Build steps and the project structure are in the README under [Build from source](../README.md#build-from-source).

## Verification limits

Building the app cannot confirm physical Glyph output, widget behavior or wallpaper playback. Changes to these features need testing on a compatible Nothing phone before they can be called verified. Current device testing status is in the README under [Compatibility](../README.md#compatibility).
