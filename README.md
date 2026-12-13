# Nothing Lab

**Customize your Nothing phone with home screen widgets, live wallpapers, and Glyph Matrix animations.**

[![Latest release](https://img.shields.io/github/v/release/bijay085/NothingLab)](https://github.com/bijay085/NothingLab/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](./LICENSE)
![Android 14+](https://img.shields.io/badge/Android-14%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF)

Free and open source. No ads, no account, no tracking.

**[Download the latest APK](https://github.com/bijay085/NothingLab/releases/latest)** · [Report a bug or request a feature](https://github.com/bijay085/NothingLab/issues/new/choose)


> [!IMPORTANT]
> **Upgrading from an older version?** Uninstall it first, then install the latest release. Earlier Glyph animations were removed. [Read the update](#important-update).

<p align="center">
  <img src="docs/screenshots/widgets.png" alt="Widget library" width="250">
  &nbsp;
  <img src="docs/screenshots/settings.png" alt="Settings" width="250">
</p>
<p align="center"><sub>Nothing Lab on Phone (4a) Pro</sub></p>

## Contents

[At a glance](#at-a-glance) · [Installation](#installation) · [Compatibility](#compatibility) · [Features](#features) · [Privacy](#privacy-and-permissions) · [FAQ](#faq) · [Contributing](#contributing) · [Build from source](#build-from-source)

## At a glance

- **39 home screen widgets** in the Nothing dot style: clocks, calendars, weather, battery, progress trackers, notes and 7 mini games.
- **Live wallpapers** from your own photos, videos and GIFs, for the home and lock screen, with Smart crop and battery-saving playback.
- **About 90 Glyph Matrix animations** for Phone (3) and Phone (4a) Pro, plus a live Glyph clock, notification Glyphs for 34 apps, a charging Glyph and Always-on Glyph.
- **Your own Glyph animations**, imported as JSON files.
- **Backup and restore** for your Glyph and wallpaper settings.
- **In-app updates** with release notes.
- **Private by design**: no account, no ads, no tracking. Your data stays on your phone.

## Installation

1. Open the [latest release](https://github.com/bijay085/NothingLab/releases/latest) on your phone.
2. Download the `.apk` under **Assets** and open it.
3. If prompted, allow your browser or file manager to install apps.
4. Open Nothing Lab and start customizing.

For future updates, open **Settings** in the app to check for new releases, read the changelog, and install updates.

Only download APKs from this repository's [Releases page](https://github.com/bijay085/NothingLab/releases). See [SECURITY.md](SECURITY.md) for download verification. Newly published releases may take a few minutes to include the APK.

### First steps

- **Add a widget:** long-press your home screen, open **Widgets**, find **Nothing Lab** and drag a widget onto the screen. Long-press it later to change its settings.
- **Set a live wallpaper:** open Nothing Lab, choose a photo, video or GIF, preview it and apply it to your home or lock screen.
- **Play a Glyph (Phone (3) and Phone (4a) Pro):** open the **Glyph** screen, preview an animation and allow Glyph Matrix access when asked.

## Compatibility

Requires Android 14 or newer.

| Device | Widgets & wallpapers | Glyph Matrix | Testing status |
|---|---|---|---|
| Nothing Phone (4a) Pro | Supported | 13×13 (137 LEDs) | Tested |
| Nothing Phone (3) | Supported | 25×25 (489 LEDs) | Not yet tested on a real device |
| Other Nothing phones | Supported | Not supported by Nothing Lab | Not yet tested on a real device |

Widgets and live wallpapers should work on every Nothing phone running Android 14 or newer, including:

- Nothing Phone (1), Phone (2), Phone (2a) and Phone (2a) Plus
- Nothing Phone (3a), Phone (3a) Pro and Phone (3a) Lite
- Nothing Phone (4a) and Phone (4b)
- CMF Phone 1 and CMF Phone 2 Pro

Nothing Lab's Glyph features support only the Glyph Matrix on Phone (3) and Phone (4a) Pro.

The app automatically detects your phone and loads animations for its matrix. You can override the model in **Settings**.

### Help test your phone

Only Phone (4a) Pro has been tested on a real device so far. If you use any other Nothing phone, share a testing report with:

- Your phone model and Nothing OS version
- Which widgets, wallpapers or Glyph features work, and which fail
- Screenshots or a screen recording of any problem

[Share your testing results](https://github.com/bijay085/NothingLab/issues/new/choose)

## Features

### Home screen widgets

39 widgets designed in the Nothing dot style, with in-app previews and customization options for many widgets. Long-press a widget on your home screen to open its settings.

<details>
<summary>View all 39 widgets</summary>

| Group | Widgets |
|---|---|
| **Time and calendar** | Round Clock, Rectangular Clock, World Clock, Glyph Clock, Calendar, Agenda Calendar, Next Event, Countdown, Stopwatch |
| **Progress** | Day Progress, Month Progress, Year Progress, Focus Session, Habit Streak, Water Tracker, Counter |
| **Phone and weather** | Weather, Battery, Device Health, Screen Time, Screen Time Large, Storage & RAM, Quick Actions |
| **Sky** | Moon Phase, Sunrise & Sunset |
| **Notes and fun** | Quick Note, Daily Thought, Magic 8-Ball, Dice & Coin, Fidget Spinner, Bottle Flip |
| **Games** | Tic-Tac-Toe, Connect 4, Memory Pairs, Rock Paper Scissors, Higher or Lower, 2048, Snake |
| **Glyph** | Glyph Carousel: step or shuffle through your Glyph animations from the home screen, optionally on a timer |

</details>

Use the **Games** filter to find all games. Battery, Day Progress, and Month Progress widgets can open an app of your choice when tapped.

### Live wallpapers

- Use your own images, videos, or GIFs as home screen and lock screen wallpapers.
- Enable optional video sound and choose whether playback continues while locked.
- Choose **Fit**, **Fill**, or **Smart crop**. Smart crop prioritizes faces or visually busy areas; videos are centered.
- Preview the result before applying it and receive warnings when the file's aspect ratio does not match your screen.
- Playback pauses when the wallpaper is not visible to save battery.

Wallpapers are not included. Use media you own or have permission to use.

### Glyph Matrix

Available on Phone (3) and Phone (4a) Pro.

| Feature | What it does |
|---|---|
| Animation library | About 90 original Glyphs per phone, each drawn separately for that phone's matrix: animated loops (Spinner, Fire, Hourglass, Gear, Rain, Wi-Fi, Butterfly and more), still designs (Heart, Star, Cat, Robot and more) and a hero set (Spider, Spider Web, Bat, Reactor). Filter by Animated, Static, Notification or Trigger, preview them live, and save favorites. |
| Real-time Clock | An analog clock Glyph drawn from the current time, updated every minute. |
| Notification Glyphs | A Glyph for 34 apps (messaging, mail, social, video, shopping and payments) that plays when the app notifies you. Needs notification access. Ongoing notifications, notification bursts and silent notifications are skipped, and the Glyph stops when you open or dismiss the notification. |
| Trigger Glyphs | Glyphs for Work, Coffee/Tea, Cigarette Puff, Weight Training, Night Night and Water reminder. |
| Always-on Glyph | Keep an animation running while idle, where Always-on Glyph Toy is supported, with brightness control. |
| Charging Glyph | Show a battery that fills row by row during charging and stops at your chosen level. |
| Custom animations | Import your own JSON animations into the library. |

If Settings detects a phone that is not a Phone (3) or Phone (4a) Pro, it shows a note not to use the Glyph features. Choosing a model by hand in Settings hides that note.

See the [important update](#important-update) for details on removed animations and trigger features.

#### Import custom Glyph animations

Create a compatible JSON file manually, with an editor, or using an AI tool with the format below.

1. Open the **Glyph** screen.
2. Select **JSON file** to import a file or **Paste JSON** to paste its contents.
3. Valid animations are added to your library. Invalid files display an error explaining the rejection.

Only import animations you created or have permission to use. Retain the original creator's credit.

<details>
<summary>JSON format, LED layout and example files</summary>

The file must match your phone, and be no larger than **2 MB**:

| Your phone | Format version | Values per frame (`p`) |
|---|---|---|
| Phone (4a) Pro | `"v": 4` | 137 |
| Phone (3) | `"v": 1` | 489 (25×25 circular matrix) |

The field table and the LED layout below describe the Phone (4a) Pro format. Phone (3) files use the same fields with 489 values in `p`.

| Field | Required | Rule |
|---|---|---|
| `v` | Yes | `4` for Phone (4a) Pro (`1` for Phone (3)) |
| `frames` | Yes | List of frames, at least one |
| `frames[].p` | Yes | 137 or 489 integers (depending on the phone), one per LED, from `0` (off) to `255` (full brightness) |
| `frames[].d` | No | How long the frame shows, in milliseconds, from `16` to `10000`. Default: 40 |
| `meta.title` | No | Name shown in your library |
| `meta.author` | No | Creator's username |
| `meta.url` | No | Link to the original post |
| `meta.description` | No | Short description |

**LED layout.** The 137 LEDs form a circle of 13 rows. `p` lists them row by row, top to bottom, left to right:

```text
Row  1:  5 LEDs          ● ● ● ● ●
Row  2:  9 LEDs      ● ● ● ● ● ● ● ● ●
Row  3: 11 LEDs    ● ● ● ● ● ● ● ● ● ● ●
Row  4: 11 LEDs    ● ● ● ● ● ● ● ● ● ● ●
Row  5: 13 LEDs  ● ● ● ● ● ● ● ● ● ● ● ● ●
Row  6: 13 LEDs  ● ● ● ● ● ● ● ● ● ● ● ● ●
Row  7: 13 LEDs  ● ● ● ● ● ● ● ● ● ● ● ● ●
Row  8: 13 LEDs  ● ● ● ● ● ● ● ● ● ● ● ● ●
Row  9: 13 LEDs  ● ● ● ● ● ● ● ● ● ● ● ● ●
Row 10: 11 LEDs    ● ● ● ● ● ● ● ● ● ● ●
Row 11: 11 LEDs    ● ● ● ● ● ● ● ● ● ● ●
Row 12:  9 LEDs      ● ● ● ● ● ● ● ● ●
Row 13:  5 LEDs          ● ● ● ● ●
```

<details>
<summary>Which positions in <code>p</code> belong to each row</summary>

| Row | LEDs | Positions in `p` |
|---|---|---|
| 1 | 5 | 0 to 4 |
| 2 | 9 | 5 to 13 |
| 3 | 11 | 14 to 24 |
| 4 | 11 | 25 to 35 |
| 5 | 13 | 36 to 48 |
| 6 | 13 | 49 to 61 |
| 7 | 13 | 62 to 74 |
| 8 | 13 | 75 to 87 |
| 9 | 13 | 88 to 100 |
| 10 | 11 | 101 to 111 |
| 11 | 11 | 112 to 122 |
| 12 | 9 | 123 to 131 |
| 13 | 5 | 132 to 136 |

</details>

**Examples:** one working file for each phone. Open one to see the format, or copy it and change it.

- Phone (4a) Pro: [`gen_breathing.json`](app/src/main/assets/glyph/gen_breathing.json)
- Phone (3): [`gen_breathing.json`](app/src/main/assets/glyph_phone3/gen_breathing.json)

**Rejected files:** a version or value count that doesn't match your phone (for example a 489-value Phone (3) file while Phone (4a) Pro is selected), color or RGB values, full square matrices (169 values), brightness outside 0 to 255 or not a whole number, and files over 2 MB.

</details>

### Settings and backup

- Check Glyph Matrix, Always-on Glyph Toy, and notification permissions.
- Select your phone model manually or use automatic detection.
- Check for updates, view release notes, and install new versions.
- Export and restore Glyph and wallpaper settings.

Backups do not include widget settings or the wallpaper media itself.

## Privacy and permissions

Nothing Lab has no account or server. Settings, Glyph selections, and wallpapers remain on your device. Internet access is used only for optional weather data and GitHub update checks. Android's automatic app backup is disabled.

Permissions are requested only when you enable a feature that needs them.

<details>
<summary>View permissions by feature</summary>

| Feature | Permission |
|---|---|
| Glyph animations | Glyph Matrix access |
| Update alerts | Notifications |
| Wallpapers and image picking | Media access |
| Weather widget | Location |
| Screen Time widget | Usage access |
| Quick Actions widget | Camera and flashlight |

</details>

## FAQ

**Is Nothing Lab free?**
Yes. It is free and open source under the MIT License, with no ads and no account.

**Will it work on my Nothing phone?**
Widgets and live wallpapers work on any Nothing phone with Android 14 or newer. Glyph features work only on Phone (3) and Phone (4a) Pro. See [Compatibility](#compatibility).

**Is it safe to install the APK?**
Download it only from this repository's [Releases page](https://github.com/bijay085/NothingLab/releases). [SECURITY.md](SECURITY.md) explains how to verify the download, and all source code is public.

**Will live wallpapers drain my battery?**
Not much. Like any live wallpaper, a video or GIF uses some extra battery while it plays, but Nothing Lab pauses playback whenever the wallpaper is not visible, so nothing runs while your screen is off or an app is open. For the lowest battery use, choose a still image.

**How do I update the app?**
Open **Settings** in the app to check for updates, read the release notes and install the new version.

**How do I keep my settings when reinstalling?**
Export your Glyph and wallpaper settings in **Settings** and restore them after installing. Backups do not include widget settings or the wallpaper media itself.

**Something does not work on my phone. What should I do?**
[Open an issue](https://github.com/bijay085/NothingLab/issues/new/choose) with your phone model, Nothing OS version and what happened.

## Important update

Due to issues with previous releases, all earlier Glyph animations, notification Glyphs and trigger features were permanently removed and will not return. Nothing Lab now ships only its own original Glyphs, drawn by the generator scripts in `tools/glyph_generator`, plus any that community creators contribute with permission.

Anyone can use Nothing Lab's original Glyphs, as long as they give clear credit to Nothing Lab and link to this repository. If a Glyph is later removed from this repository for any reason, anyone who already uses it is responsible for that use, including any copyright claim it leads to.

Older releases have already been removed from this repository, and version numbers were reset, so current releases show lower version numbers than the old ones. Please uninstall any older version of Nothing Lab and install the [latest release](https://github.com/bijay085/NothingLab/releases/latest).

## Contributing

Nothing Lab is an independent, one-person project developed in spare time. Testing, bug reports, and contributions are welcome, but fixes may take time.

| Contribution | How to help |
|---|---|
| Bugs and feature requests | [Open an issue](https://github.com/bijay085/NothingLab/issues/new/choose). |
| Widget ideas | Share a reference image, expected behavior, and optional code through an issue, pull request, or email. |
| Code, widgets, and animations | Read [CONTRIBUTING.md](CONTRIBUTING.md) and submit a pull request. Every pull request is reviewed. |
| Security issues | Report privately as described in [SECURITY.md](SECURITY.md). |

### Contributor credits

Contributions are welcome from anyone, including developers, widget designers, and Glyph animation creators. Submit your work with the name or username you want credited and any website, profile, or project links you would like included.

Accepted contributions are credited on GitHub, in this README. An in-app **Credits** section will be added later, once more people contribute Glyphs or help fix major bugs. Credits will be centralized rather than displayed on every Glyph animation to keep the interface clean.

Submit only original work or designs you have written permission to share, and retain the original creator's credit.

### Glyph website integrations

If you run or know of an established website for creating or sharing Glyph animations, suggestions for direct integration are welcome. Integration with a website requires agreement with its owner and the following:

- Official, documented, stable endpoints or direct links for retrieving compatible Glyph animations.
- Secure HTTPS access, permission to use the content, and safe, validated animation data.
- A simple browsing and import experience without unnecessary steps or complicated setup for users.
- Nothing Lab must be featured on the partner website as an app that supports its Glyph content.

Integration partners will be credited in this README now, and in the in-app **Credits** section once it is added.

If the integration cannot provide a safe, straightforward experience, it will not be added. Website owners can propose an integration through an [issue](https://github.com/bijay085/NothingLab/issues/new/choose) or by email at [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com).

## Build from source

**Requirements:** Android Studio, or Java 17 and Windows PowerShell. An internet connection is required for the first build.

The build downloads and verifies Nothing's official `glyph-matrix-sdk-2.0.aar` from the [GlyphMatrix Developer Kit](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit) and saves it in `app/libs/`. If the download fails, place the file there manually.

No purchase or API key is required. Building the app means accepting Nothing's [SDK license](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/blob/main/LICENSE.md), which restricts redistribution and commercial use without written permission. The SDK is not included in this repository.

```powershell
git clone https://github.com/bijay085/NothingLab.git
cd NothingLab
./gradlew.bat :app:assembleDebug
./gradlew.bat :app:testDebugUnitTest
```

Alternatively, open the project in Android Studio and use **Build > Build APK(s)**.

APK output: `app/build/outputs/apk/debug/app-debug.apk`

Uninstall your locally signed build before switching to an official release. Glyph lights, Glyph Toys, Always-on Glyph, and wallpapers require testing on a real Nothing phone.

<details>
<summary>Project structure</summary>

```text
app/src/main/java/dev/personal/glyphlab/       Glyph library, parser, renderer, triggers, wallpaper
app/src/main/java/com/phoenix/nothingwidget/   Widgets and their settings
app/src/main/assets/glyph/                     Glyph animations for Phone (4a) Pro
app/src/main/assets/glyph_phone3/              Glyph animations for Phone (3)
app/src/widgets/                               Widget resources and previews
app/src/test/                                  Unit tests
tools/glyph_generator/                         Python scripts that generate the Glyph animations
docs/PROJECT-REPORT.md                         Technical project report
SETUP-WINDOWS.md                               Windows setup notes
VERSION.md                                     Version history and versioning rules
```

</details>

<details>
<summary>Widget code format</summary>

Widgets are standard Android home-screen widgets in Kotlin (`AppWidgetProvider` with `RemoteViews` and XML layouts). Each has its own folder in `app/src/main/java/com/phoenix/nothingwidget/widgets/<widget_name>/`. Copy an existing one, such as `year_progress`:

```text
YearProgressConfig.kt           Settings the widget can have
YearProgressCustomization.kt    Styles and options the user can change
YearProgressRenderer.kt         Draws the widget
YearProgressWidgetReceiver.kt   Connects the widget to Android
```

</details>

<details>
<summary>Generate and add bundled Glyph animations</summary>

All built-in Glyphs (`gen_*.json`, `*_notification.json` and `*_trigger.json`) are original Nothing Lab designs, generated separately for each phone's matrix. The Python scripts in [`tools/glyph_generator/`](tools/glyph_generator/) produce these JSON files in `app/src/main/assets/glyph/` and `app/src/main/assets/glyph_phone3/`. Only the generated JSON files ship in the APK.

To add or modify a bundled animation, edit a generator script and run it with Python 3 (no additional packages required):

```bash
python tools/glyph_generator/gen_glyphs3.py        # notification, trigger, animated and still Glyphs
python tools/glyph_generator/gen_glyphs_heroes.py  # hero set
```

The older scripts `gen_glyphs.py` and `gen_glyphs2.py` generate the first animated designs. Each script writes both phones' files with the same drawing code, so the two matrices stay in step.

Then copy an existing `gen_` entry in `GlyphAnimationCatalog.kt` and `GlyphPatterns.kt` for the new animation.

</details>

## License

Nothing Lab's source code and original bundled Glyph animations (`gen_*.json`, `*_notification.json` and `*_trigger.json`) are available under the [MIT License](./LICENSE). Any future third-party contributions must be included with permission and appropriate credit and remain subject to their applicable licenses. Nothing's SDK is subject to its own license.

You can use, copy and share Nothing Lab's code and original Glyphs under the MIT License. Keep the copyright notice and give clear credit to Nothing Lab with a link to this repository. If any content is later removed from this repository, you are responsible for any copy you already use, including any copyright claim it leads to.

Nothing Lab is not affiliated with Nothing Technology Limited. "Nothing Phone" and "Nothing OS" are trademarks of their respective owner.

## Contact

**Email:** [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com) (including removal requests)

**Portfolio:** [bijaykoirala0.com.np](https://bijaykoirala0.com.np/)

If you find Nothing Lab useful, star the repository to help other Nothing Phone users discover it.
