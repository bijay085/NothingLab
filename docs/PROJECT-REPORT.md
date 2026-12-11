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

Nothing Lab is a free, open-source Android customization app with no ads, accounts, tracking, or backend server. It combines 39 Nothing-style home screen widgets, custom wallpapers, and device-specific Glyph Matrix animations. App settings and imported content are stored locally.

## Device compatibility

Requires Android 14 or newer.

| Device | Widgets and wallpapers | Glyph Matrix | Testing status |
|---|---|---|---|
| Nothing Phone (4a) Pro | Supported | 13×13, 137 LEDs | Tested |
| Nothing Phone (3) | Supported | 25×25, 489 LEDs | Not tested on a real Phone (3) |
| Other Nothing phones | Supported | Not supported by Nothing Lab | Not confirmed on individual models |

The app detects the phone model automatically. Users can also select the model manually in Settings.

## Current features

### Home screen widgets

The app provides 39 Android home screen widgets with in-app previews and customization options where applicable. Long-press a widget on the home screen to access its settings.

| Category | Widgets |
|---|---|
| Time and calendar | Round Clock, Rectangular Clock, World Clock, Glyph Clock, Calendar, Agenda Calendar, Next Event, Countdown, Stopwatch |
| Progress and tracking | Day Progress, Month Progress, Year Progress, Focus Session, Habit Streak, Water Tracker, Counter |
| Phone and weather | Weather, Battery, Device Health, Screen Time, Screen Time Large, Storage & RAM, Quick Actions |
| Sky | Moon Phase, Sunrise & Sunset |
| Notes and fun | Quick Note, Daily Thought, Magic 8-Ball, Dice & Coin, Fidget Spinner, Bottle Flip |
| Games | Tic-Tac-Toe, Connect 4, Memory Pairs, Rock Paper Scissors, Higher or Lower, 2048, Snake |
| Glyph | Glyph Carousel |

Battery, Day Progress, and Month Progress can open an app selected by the user when tapped. Widgets render off the main thread and avoid wake-up alarms. See [PERFORMANCE_GUIDE.md](../PERFORMANCE_GUIDE.md) for implementation requirements.

### Wallpapers

Users can set their own images, videos, and GIFs as home screen and lock screen wallpapers. Videos and GIFs play as live wallpapers, with optional sound for videos.

- **Fit:** displays the entire image or video.
- **Fill:** covers the screen.
- **Smart crop:** prioritizes detected faces or visually busy areas in images and GIFs. Videos are centered.
- **Playback:** pauses when the wallpaper is not visible to reduce battery use.

### Glyph Matrix animations

All earlier bundled Glyph animations, notification Glyphs and trigger features were permanently removed following issues with earlier releases and will not return. The app now ships only its own original Glyphs, drawn by the generator scripts in `tools/glyph_generator` for both matrices, plus any that community creators contribute with permission. Designs the maintainer removed after testing are listed in `AGENTS.md` and must not be made again.

The current Glyph functionality includes:

- **Animation library:** about 90 original Glyphs per phone, drawn separately for each matrix: animated loops, still designs and a hero set (Spider, Spider Web, Bat, Reactor). Animated, Static, Notification and Trigger filters, live previews, and favorites.
- **Real-time Clock:** an analog clock Glyph drawn from the current time and updated every minute.
- **Notification Glyphs:** a Glyph for 34 apps that plays when the app notifies you (needs notification access). Ongoing notifications, bursts and silent notifications are skipped, and the Glyph stops when the notification is opened or dismissed.
- **Trigger Glyphs:** Work, Coffee/Tea, Cigarette Puff, Weight Training, Night Night and Water reminder.
- **Device note:** Settings warns when the detected phone is not a Phone (3) or Phone (4a) Pro; a manual model choice hides it.
- **Custom imports:** import a JSON file or paste JSON directly into the app.
- **Glyph Carousel widget:** step or shuffle through selected animations from the home screen, optionally on a timer. Only one instance can be added because it controls the same rear Glyph Matrix.

Each phone uses its own animation files. The app only displays animations compatible with the selected phone and never scales an animation from one matrix to the other.

| JSON requirement | Phone (4a) Pro | Phone (3) |
|---|---|---|
| Format version | `4` | `1` |
| Values per frame | 137 | 489 |
| Brightness values | Integers from 0 to 255 | Integers from 0 to 255 |
| Frame duration | 16 to 10,000 ms | 16 to 10,000 ms |
| Maximum file size | 2 MB | 2 MB |

Imported files are validated before being accepted. See the [README](../README.md) for the full JSON format and import instructions.

### Settings, updates, and backup

Settings displays the app version, relevant permissions, and phone model selection. It checks GitHub for newer releases, displays release notes, and provides the update option.

Users can export and restore Glyph and wallpaper settings through a local JSON file. Backups do not include wallpaper media or widget settings, which are associated with Android widget IDs that can change when a widget is re-added.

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
| Release builds | Signed APKs, R8 shrinking, GitHub Actions |

### Project structure

| Path | Purpose |
|---|---|
| `app/src/main/java/dev/personal/glyphlab/` | Glyph library, JSON parsing, rendering, and wallpaper functionality |
| `app/src/main/java/com/phoenix/nothingwidget/` | Widget implementation and settings |
| `app/src/widgets/<name>/res/` | Per-widget resources included in the main source set by Gradle |
| `app/src/main/assets/glyph/` | Phone (4a) Pro animations |
| `app/src/main/assets/glyph_phone3/` | Phone (3) animations |

The build downloads the official Nothing Glyph Matrix SDK and verifies its checksum. The SDK is not committed to the repository because its license restricts redistribution.

GitHub Actions builds and publishes a signed release APK when `versionName` changes on `master`. Release notes and versioning rules are maintained in [VERSION.md](../VERSION.md). Build and test instructions are maintained in the [README](../README.md).

## Privacy and security

There is no backend server. Settings, imported Glyph animations, and wallpaper content remain on the device. Network access is currently used for optional weather data and GitHub update checks. Permissions are requested when a feature needs them.

See [SECURITY.md](../SECURITY.md) for supported versions, safe downloads, and private vulnerability reporting.

## Community contributions and future integrations

New Glyph animations can be contributed by community creators or developed by the maintainer. Contributions must be original or have documented permission from the creator, with appropriate licensing and attribution.

Accepted contributors will receive credit on GitHub using their preferred name or username and any links they choose to provide. A dedicated in-app Credits section is planned. Attribution will be centralized rather than displayed on every Glyph animation.

Integration with established Glyph creation or sharing websites is open for discussion, not an existing feature. Any integration requires the website owner's agreement, documented and stable HTTPS endpoints or direct links, permission to use the content, safe data validation, and a straightforward user experience. Nothing Lab must also be featured on the partner website. Integrations that require complicated setup or introduce security risks will not be accepted.

See [CONTRIBUTING.md](../CONTRIBUTING.md) for submission requirements.

## Verification and limitations

The Phone (4a) Pro is the tested device. Phone (3) hardware support has not yet been tested on a real Phone (3). Compatibility with individual models and Nothing OS versions should not be treated as verified without device testing.

Compilation and unit tests cannot confirm physical Glyph output, widget behavior, or wallpaper playback. Changes affecting these features require testing on a compatible Nothing phone before claiming hardware verification.

The project is maintained by one person, so fixes and device testing may take time. Only the latest release is supported. Users should uninstall older versions before installing the latest release following the December 2026 reset. Older releases will be removed.

## License

Nothing Lab's code and original Glyph designs are available under the [MIT License](../LICENSE). Community contributions are subject to their agreed licenses and attribution requirements. Third-party content and Nothing's Glyph Matrix SDK remain subject to their respective licenses.

Nothing Lab is independent and is not affiliated with Nothing Technology Limited.
