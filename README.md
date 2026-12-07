# Nothing Lab: Glyph Matrix Patterns and Nothing-Style Widgets for Android

Nothing Lab is an Android customization app for the Nothing Phone (4a) Pro. It combines a personal Glyph Matrix editor and preset library with a collection of Nothing-style home-screen widgets, a video wallpaper service, and a Glyph toy service.

The project is designed for people who want custom Glyph patterns, animated or data-driven Glyph displays, and a monochrome Nothing-inspired home screen without replacing the system launcher.

## Features

### Glyph Matrix editor and library

- Draw, clear, fill, invert, save, and preview custom 13×13 Glyph Matrix patterns.
- Import an image through the system photo picker and convert it to a local 13×13 monochrome preview before applying it.
- Browse categorized presets for basic shapes, weather, mood faces, festivals and religion, superheroes, brands and games, and custom designs.
- Use live patterns for battery level, charging state, media volume, and day progress.
- Select minimum and maximum pattern sizes and configure charging blink behavior.
- Register the selected or custom pattern as the Personal Glyph Lab toy exposed to Nothing OS.

### Nothing-style home-screen widgets

The app includes configurable Android App Widgets for:

- Round Clock
- Rectangular Clock with date and alarm information
- Weather
- Screen Time
- Screen Time Large with top apps and privacy access
- Device Health with battery, charging, health, and performance views
- Quick Actions
- Fidget Spinner

Widget customization, page state, and selected styles are persisted per widget instance where supported.

### Video wallpaper

The app provides a live wallpaper service for using a selected video behind the home and lock screens. Video access uses Android media permissions and the system wallpaper flow.

## Platform and requirements

- Android 14 or newer (`minSdk 34`)
- Android target SDK 37
- Java 17
- Kotlin with Jetpack Compose
- Nothing Phone (4a) Pro hardware for Glyph Matrix output
- Nothing Glyph Matrix SDK 2.0 AAR included at `app/libs/glyph-matrix-sdk-2.0.aar`

The Glyph Matrix output is monochrome intensity data. It does not support RGB colors; low-battery and charging states are represented with fill and blink behavior.

## Build and test

From the project root on Windows:

```powershell
./gradlew.bat :app:compileDebugKotlin
```

Focused unit tests are located in `app/src/test`. For example:

```powershell
./gradlew.bat :app:testDebugUnitTest
```

This project documentation intentionally does not claim that a successful Kotlin compile verifies physical Glyph Matrix output. Hardware behavior, Nothing OS toy registration, and Always-on display integration require testing on a compatible Nothing Phone.

## Project structure

```text
app/src/main/java/dev/personal/glyphlab/       Glyph editor, patterns, renderer, toy, wallpaper
app/src/main/java/com/phoenix/nothingwidget/   Home-screen widget implementations
app/src/widgets/                               Widget resources and previews
app/src/test/                                  Focused unit tests
app/libs/                                      Nothing Glyph Matrix SDK
SETUP-WINDOWS.md                               Local Windows setup notes
docs/PROJECT-REPORT.md                          SEO-friendly project report
```

## Permissions and privacy

Depending on the feature used, Android may request internet, location, usage access, media video, camera, flashlight, wake lock, and Glyph Matrix permissions. Weather uses location for weather data, Screen Time uses Android usage access, and video wallpaper uses media access. The app disables backup in its manifest. Review and grant only the permissions needed for the features you use.

## Current verification boundary

The codebase contains the integrations needed for the supported features, but the following should be verified on physical hardware before describing them as production-ready: rear Glyph illumination, Nothing OS toy visibility, Always-on behavior, and device-specific permission or provider behavior.

## License

No license file is currently included. Add a license before distributing the project publicly.
