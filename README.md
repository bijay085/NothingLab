# Nothing Lab

Nothing Lab is an open-source Android app for the Nothing Phone (4a) Pro. It combines Glyph Matrix animations, notification and time triggers, customizable Android widgets, and media wallpapers in one app.

> Nothing Lab is an independent project and is not affiliated with Nothing Technology Limited. “Nothing Phone” and “Nothing OS” are trademarks of their respective owner.

## Features

### Glyph animations

- Phone (4a) Pro Glyph Museum v4 support with 137-LED animation frames.
- Generic animation library with categorized filters:
  - All
  - Notification
  - Trigger
  - Animated
  - Static
- Animation previews choose a representative visible frame instead of an empty intro frame.
- Custom JSON import with validation for the supported v4/137-LED format.
- Brightness, rotation, preview, and Always-on Glyph Toy integration where supported.

### Notification Glyphs

Notification animations can be enabled or disabled individually and tested from their Edit action. Notification access is configured once from the app settings.

Supported notification integrations include:

- WhatsApp
- Gmail
- Instagram
- Facebook
- Messenger
- Discord
- Google
- Xbox
- YouTube
- Reddit
- Viber
- Outlook
- X

### Trigger Glyphs

Trigger animations are disabled by default and can be configured individually:

- Coffee/Tea time
- Work notifications
- Cigarette Puff
- Weight Training
- Charging

Scheduled triggers support multiple local time windows with 12-hour AM/PM time pickers. Charging triggers stop at the configured battery percentage and only run while the device is charging.

### Widgets

The app includes customizable Nothing-style widgets such as:

- Round and rectangular clocks
- Calendar and calendar agenda
- Weather
- Screen Time
- Device Health
- Quick Actions
- Year Progress
- Focus Session
- Fidget Spinner
- Bottle Flip

Widget customization supports per-widget settings, previews, styles, transparent/no-border variants where available, and persistent configuration.

### Wallpapers

- Video, image, and GIF wallpaper selection.
- Device media discovery with aspect-ratio and screen-fit guidance.
- Smart crop and resize handling for different source dimensions.
- Live wallpaper playback through Android's wallpaper service.

## Requirements

- Android 14 or newer (API 34+)
- Java 17
- A compatible Nothing Phone with Glyph Matrix hardware
- Nothing Glyph Matrix SDK 2.0 AAR at:

```
app/libs/glyph-matrix-sdk-2.0.aar
```

The vendor SDK binary is excluded from Git. Obtain it through the appropriate Nothing developer distribution and place a licensed copy at the documented path.

## Build

Open the project in Android Studio, or use Windows PowerShell:

```powershell
git clone https://github.com/bijay085/NothingLab.git
cd NothingLab
./gradlew.bat :app:compileDebugKotlin
```

Focused unit tests:

```powershell
./gradlew.bat :app:testDebugUnitTest
```

A successful Kotlin compile does not prove rear Glyph illumination, Nothing OS toy discovery, Always-on behavior, or device-specific wallpaper behavior. Those require testing on compatible physical hardware.

## Permissions

Permissions are requested only when the related feature is used:

- Notification access for notification Glyph triggers
- Media access for wallpaper and image workflows
- Location for weather
- Usage access for Screen Time
- Camera and flashlight access for relevant Quick Actions
- Glyph Matrix access for rear Glyph output

The app disables Android backup in its manifest.

## Project structure

```text
app/src/main/java/dev/personal/glyphlab/       Glyph library, parser, renderer, triggers, wallpaper
app/src/main/java/com/phoenix/nothingwidget/   Widget implementations and customization
app/src/main/assets/glyph/                     Validated Glyph animation JSON assets
app/src/widgets/                               Widget resources and previews
app/src/test/                                  Focused unit tests
docs/PROJECT-REPORT.md                         Technical project report
SETUP-WINDOWS.md                               Windows setup notes
```

## License

Nothing Lab is available under the [MIT License](./LICENSE).
