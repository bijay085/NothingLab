# Nothing Lab: Custom Glyph Matrix Patterns and Android Widgets

[![Android](https://img.shields.io/badge/Android-Kotlin-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Minimum SDK](https://img.shields.io/badge/API-34%2B-blue)](https://developer.android.com/about/versions/14)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](./LICENSE)
[![GitHub](https://img.shields.io/badge/GitHub-NothingLab-181717?logo=github)](https://github.com/bijay085/NothingLab)

Nothing Lab is an open-source Android app for creating custom Glyph Matrix patterns and adding Nothing-style home-screen widgets. It is designed for the Nothing Phone (4a) Pro and combines a 13×13 Glyph editor, live device-status patterns, image-to-Glyph conversion, configurable Android widgets, and video wallpaper support.

The project targets people searching for a **Nothing Phone Glyph Matrix app**, **custom Glyph patterns**, **Nothing Phone widgets**, or an **Android Glyph editor**. It uses the phone's monochrome Glyph hardware instead of attempting to reproduce the Glyph experience with an unrelated overlay or launcher replacement.

> Nothing Lab is an independent open-source project and is not affiliated with Nothing Technology Limited. “Nothing Phone” and “Nothing OS” are trademarks of their respective owner.

## What you can do

### Create custom Glyph Matrix patterns

- Draw on a 13×13 Glyph Matrix grid with 169 pixels.
- Clear, fill, invert, preview, save, and reuse custom patterns.
- Choose from categorized presets for shapes, weather, mood faces, festivals and religion, superhero-inspired designs, brands and games, and custom artwork.
- Convert an image from Android's system photo picker into a local 13×13 monochrome Glyph preview before applying it.
- Configure minimum and maximum pattern sizes for supported playback.

### Display live Glyph information

The live pattern system can represent current device state on the Glyph Matrix:

- Battery percentage as a fill pattern
- Charging state with a charging bolt and pulse behavior
- Low-battery blink behavior
- Media volume level
- Progress through the current day

Because the Glyph Matrix is monochrome, the app uses brightness, fill, and blink behavior rather than RGB colors.

### Add Nothing-style Android widgets

Nothing Lab includes configurable home-screen widgets for:

- Round Clock
- Rectangular Clock with date and alarm information
- Weather
- Screen Time
- Screen Time Large with top apps and privacy access
- Device Health with battery, charging, health, and performance views
- Quick Actions
- Fidget Spinner

Widget settings and page state are persisted per widget instance where supported. Widgets use Android AppWidget and RemoteViews-compatible resources so they can be placed from the system launcher.

### Use video wallpaper

The app includes a live wallpaper service for selecting a video to display behind the home and lock screens. Android's media permission and wallpaper flows are used for this feature.

## Requirements

- Android 14 or newer (API 34+)
- Java 17
- A compatible Nothing Phone for physical Glyph Matrix output
- Nothing Glyph Matrix SDK 2.0 AAR supplied locally at `app/libs/glyph-matrix-sdk-2.0.aar`

The SDK AAR is excluded from Git because it is a vendor binary. Obtain it through the appropriate Nothing developer distribution or place a licensed copy at the documented path before compiling.

## Build and test

Clone the repository and open it in Android Studio, or build from Windows PowerShell:

```powershell
git clone https://github.com/bijay085/NothingLab.git
cd NothingLab
./gradlew.bat :app:compileDebugKotlin
```

Run the focused unit tests with:

```powershell
./gradlew.bat :app:testDebugUnitTest
```

This project does not require building an APK to inspect or compile the Kotlin sources. A successful compile does not prove rear Glyph illumination, Nothing OS toy discovery, or Always-on behavior; those require testing on compatible physical hardware.

## Project structure

```text
app/src/main/java/dev/personal/glyphlab/       Glyph editor, presets, renderer, toy, wallpaper
app/src/main/java/com/phoenix/nothingwidget/   Android home-screen widgets
app/src/widgets/                               Widget resources and previews
app/src/test/                                  Focused unit tests
docs/PROJECT-REPORT.md                         Technical project report
SETUP-WINDOWS.md                               Windows setup notes
```

## Permissions and privacy

Android may request permissions only when the related feature is used:

- Internet and location for weather data
- Usage access for Screen Time widgets
- Media video access for video wallpaper and image/video workflows
- Camera and flashlight access for relevant Quick Actions
- Glyph Matrix access for rear Glyph output

Review Android's permission prompts and grant only the access needed for the features you use. The app disables Android backup in its manifest.

## Known hardware boundary

The source includes the Glyph toy service and device integration, but hardware-specific behavior still needs validation on a physical compatible Nothing Phone. In particular, rear Glyph illumination, Nothing OS toy visibility, Always-on integration, and device-specific provider behavior should not be assumed from a successful source compilation alone.

## Contributing

Bug reports, widget ideas, Glyph pattern improvements, and pull requests are welcome. Keep new widgets isolated under `app/src/widgets`, reuse the existing visual system, and document any device-specific behavior.

## License

Nothing Lab is available under the [MIT License](./LICENSE).
