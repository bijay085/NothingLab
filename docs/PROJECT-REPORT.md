---
title: "Nothing Lab Android App: Glyph Matrix Animations, Nothing-Style Widgets and Live Wallpapers"
description: "Technical project report for Nothing Lab, a free open-source Android app for Nothing Phone (3) and Phone (4a) Pro: Glyph Matrix animations, charging Glyph, 39 home-screen widgets and live wallpapers."
keywords:
  - Nothing Phone Glyph Matrix app
  - Nothing Phone (3) Glyph animations
  - Nothing Phone 4a Pro widgets
  - Nothing-style home-screen widgets
  - Glyph notification animations
  - live video wallpaper Android
---

# Nothing Lab Android App: Glyph Matrix Animations, Nothing-Style Widgets and Live Wallpapers

## Executive summary

Nothing Lab is a free, open-source Android app for Nothing phones. It has no server and no account: everything is stored on the phone. It combines three things:

1. **Glyph animations** on the rear Glyph Matrix of the Nothing Phone (3) (25×25, 489 LEDs) and Phone (4a) Pro (13×13, 137 LEDs).
2. **39 home-screen widgets** in the Nothing dot style, including seven small games.
3. **Wallpapers** from the user's own images, videos and GIFs.

The Phone (4a) Pro is the tested device. Phone (3) support is built but has not been tested on a real Phone (3).

## Glyph animations

- **Library:** 30 animations made by Nothing Lab, with live previews and favourites. Each phone has its own set of files made for its matrix, and a design is only shown on a phone that has a file for it. Nothing is scaled from one phone to the other.
- **Always-on:** the selected animation is shown through a Glyph Toy, with a brightness control.
- **Notification Glyphs:** the app can play one animation per supported app when a notification arrives (for example WhatsApp, Gmail or Instagram). It respects Do Not Disturb and silent notifications. No animations for this ship with the app, so it stays empty until the user imports designs.
- **Charging and scheduled Glyphs:** a battery bolt drawn by the app fills while charging and stops at a chosen level. Schedules can play an animation at set times, but none ship with the app.
- **Priority:** notification, then scheduled trigger, then charging, then the selected animation. Overrides never change the saved selection.
- **Import:** users can import their own JSON files (v4 for Phone (4a) Pro, v1 for Phone (3)). Files are validated for version, value count, pixel range and frame time before they are accepted.
- **Glyph Carousel widget:** steps or shuffles through chosen animations from the home screen, optionally on a timer. Only one can be added, because it controls the single Glyph on the back.

## Home-screen widgets

39 Android App Widgets, with previews and, where useful, settings reached by long-pressing the widget:

- **Time and calendar:** Round Clock, Rectangular Clock, World Clock, Glyph Clock, Calendar, Agenda Calendar, Next Event, Countdown, Stopwatch.
- **Progress and tracking:** Day, Month and Year Progress, Focus Session, Habit Streak, Water Tracker, Counter.
- **Phone and weather:** Weather, Battery, Device Health, Screen Time, Screen Time Large, Storage & RAM, Quick Actions.
- **Sky:** Moon Phase, Sunrise & Sunset.
- **Notes and fun:** Quick Note, Daily Thought, Magic 8-Ball, Dice & Coin, Fidget Spinner, Bottle Flip.
- **Games:** Tic-Tac-Toe, Connect 4, Memory Pairs, Rock Paper Scissors, Higher or Lower, 2048, Snake.
- **Glyph:** Glyph Carousel.

Battery, Day Progress and Month Progress can open an app chosen by the user when tapped. Widgets render off the main thread and avoid wake-up alarms; see `PERFORMANCE_GUIDE.md`.

## Wallpapers

Images, videos and GIFs from the phone can be used as a home and lock screen wallpaper. Videos and GIFs play as a live wallpaper, with optional sound. Fit modes are Fit, Fill and Smart crop; Smart crop keeps detected faces (or the busiest area of the picture) in view for images and GIFs, and videos are centred. Playback pauses when nobody can see the wallpaper to save battery.

## Settings, updates and backup

Settings shows the app version, checks GitHub for a newer release and shows its release notes, lists the permission state for the Glyph interface, the Always-on Glyph Toy and notification access, and lets the user choose the phone model (Auto, Phone (3) or Phone (4a) Pro). Backup saves the Glyph and wallpaper settings to a JSON file chosen by the user and restores them from one. Widget settings are not included because they belong to widget ids that change when a widget is re-added, and the wallpaper picture itself is not included.

## Technical implementation

- **Application ID:** `dev.personal.glyphlab`
- **Android namespace:** `com.phoenix.nothingwidget`
- **Minimum SDK:** 34 (Android 14). **Target SDK:** 37.
- **Language and UI:** Kotlin, Jetpack Compose for the app, `RemoteViews` for widgets.
- **Storage:** local only (preferences, DataStore and private files). There is no server.
- **Background work:** AndroidX WorkManager for scheduled refreshes and update checks.
- **Network use:** the optional weather widget and the check for a new release on GitHub.
- **Glyph hardware:** Nothing's Glyph Matrix SDK 2.0. It is not stored in this repository; the build downloads it from Nothing's official developer kit and verifies its checksum, because its license does not allow redistribution.
- **Release builds:** signed and shrunk with R8, built and published by GitHub Actions when `versionName` changes on `master`.

Glyph code lives under `dev.personal.glyphlab` and widget code under `com.phoenix.nothingwidget`. Per-widget resources are in `app/src/widgets/<name>/res` and are added to the main source set by Gradle.

## Verification and limitations

Compile and unit-test commands are in the root README. A successful compile checks source compatibility, not physical Glyph output. Rear Glyph lighting, Glyph Toy discovery, Always-on behavior, wallpaper playback and the new game and tap-to-open widgets need testing on a real Nothing phone. Everything marked "not tested" in `VERSION.md` has not been confirmed on a phone, and Phone (3) support has not been tested on a Phone (3).

The project is maintained by one person, so fixes and new devices can take time. Contributions are welcome; see `CONTRIBUTING.md`. It is released under the MIT License (see `LICENSE`).
