# Nothing Lab

**Glyph Matrix animations, Nothing-style widgets and live wallpapers for the Nothing Phone (4a) Pro.**

[![Latest release](https://img.shields.io/github/v/release/bijay085/NothingLab)](https://github.com/bijay085/NothingLab/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](./LICENSE)
![Android 14+](https://img.shields.io/badge/Android-14%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF)

Nothing Lab is a free, open-source Android app for the Nothing Phone (4a) Pro. It combines Glyph Matrix animations, notification and time triggers, customizable Android widgets, and media wallpapers in one app.

With Nothing Lab you can:

- Play custom Glyph animations on the rear 137-LED Glyph Matrix.
- Light up the Glyph Matrix for notifications from WhatsApp, Gmail, Instagram, Discord and other apps.
- Run Glyph animations on a schedule or while your phone is charging.
- Add Nothing-style home-screen widgets: clocks, calendar, weather, screen time and more.
- Set video, image or GIF live wallpapers.

> Nothing Lab is an independent project and is not affiliated with Nothing Technology Limited. “Nothing Phone” and “Nothing OS” are trademarks of their respective owner.

## Contents

- [Download and install](#download-and-install)
- [Features](#features)
- [Requirements](#requirements)
- [Build from source](#build-from-source)
- [Permissions](#permissions)
- [Project structure](#project-structure)
- [Contributing](#contributing)
- [Contact](#contact)
- [License](#license)

## Download and install

1. On your Nothing Phone, open the [latest release](https://github.com/bijay085/NothingLab/releases/latest).
2. Under **Assets**, download the `.apk` file.
3. Open the downloaded file. If Android asks, allow your browser or file manager to install apps.
4. Open Nothing Lab. Permissions are only requested when you use the feature that needs them.

Only download Nothing Lab from this repository's [Releases page](https://github.com/bijay085/NothingLab/releases). See [SECURITY.md](SECURITY.md) for how to check your download.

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

#### Custom animations

- Import your own Glyph animation as a JSON file in the Glyph Museum v4 format (137 LEDs). The app checks the file before adding it to your library.
- Want an animation built into the app for everyone? Open a pull request that adds the JSON file to `app/src/main/assets/glyph/`, with `title` and `url` (required) and `author` filled in under `meta`. Only add animations you made yourself or have the creator's permission to share.

#### Custom JSON format

Nothing Lab reads Glyph Museum **v4** files for the Phone (4a) Pro. A file must follow these rules:

| Field | Required | Rule |
|---|---|---|
| `v` | Yes | Must be `4` |
| `frames` | Yes | Non-empty array of frames |
| `frames[].p` | Yes | Exactly 137 brightness values, one per LED |
| `frames[].p` values | Yes | Whole numbers from `0` (off) to `255` (full brightness) |
| `frames[].d` | No | Frame duration in milliseconds, from `16` to `10000`. If left out, the frame lasts 40 ms |
| `meta.title` | Built-in library: Yes. Your own import: No | Animation name shown in the app |
| `meta.description` | No | Short description |
| `meta.author` | Built-in library: Yes, if the post lists one. Your own import: No | Creator's username |
| `meta.url` | Built-in library: Yes. Your own import: No | Link to the original post |

Maximum file size: **2 MB**.

**Why fill in `meta`?** The app can play your own imported file without it, but:

- `title` is the name the app shows for the animation in your Glyph library.
- `author` and `url` credit the creator and point back to the original post. Every animation in the built-in library must have a `title` and a `url`, plus the `author` whenever the post shows one.
- `description` tells people what the animation looks like before they play it.

**LED layout.** The 137 LEDs are the circular Glyph Matrix, stored row by row from top to bottom, and left to right within each row:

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

<details>
<summary>Sample file: two frames, the middle row lights up, then only the center LED</summary>

Each line inside `p` is one row of the matrix.

```json
{
  "v": 4,
  "meta": {
    "title": "Center Pulse",
    "description": "A line that shrinks to a dot",
    "author": "your-username",
    "url": "https://app.glyphmuseum.com/post/12345"
  },
  "frames": [
    {
      "d": 300,
      "p": [
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
      ]
    },
    {
      "d": 300,
      "p": [
        0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 255, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0
      ]
    }
  ]
}
```

</details>

**Not accepted:**

- Files with `v` set to anything other than `4`, such as `v: 1`
- Phone (3) files with 489 pixels per frame
- RGB or color values; each LED is a single brightness number
- Full square matrices (for example 13 × 13 = 169 values)
- Brightness values below 0, above 255, or not whole numbers
- Files larger than 2 MB

#### Animation credits

The built-in animations come from [Glyph Museum](https://app.glyphmuseum.com) and belong to their creators. Each animation file keeps its title, creator and post link.

Are you a creator and want your animation removed or your credit changed? Email [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com) and it will be taken out in the next release.

<details>
<summary>All 57 built-in animations and their creators</summary>

| Animation | Creator | Glyph Museum post |
|---|---|---|
| Alien | @pauwma | [Post 7353](https://app.glyphmuseum.com/post/7353) |
| Always Watching | @espii | [Post 8157](https://app.glyphmuseum.com/post/8157) |
| Blinking Deadpool (2 versions) | @athul | [Post 19381](https://app.glyphmuseum.com/post/19381) |
| Bouncing DVD Logo | @megh | [Post 8302](https://app.glyphmuseum.com/post/8302) |
| Breathing Glyph | @nobody | [Post 14244](https://app.glyphmuseum.com/post/14244) |
| bunni | @wiktorjanik83 | [Post 11090](https://app.glyphmuseum.com/post/11090) |
| Charging 4a Pro | @rybacki67 | [Post 31566](https://app.glyphmuseum.com/post/31566) |
| Cigrette Puff | @mrkcsgo1 | [Post 22114](https://app.glyphmuseum.com/post/22114) |
| Coffee | @josephvmosley | [Post 17942](https://app.glyphmuseum.com/post/17942) |
| cute-term | @thepenwing | [Post 19354](https://app.glyphmuseum.com/post/19354) |
| Dark Bat Signal | @djagy | [Post 32064](https://app.glyphmuseum.com/post/32064) |
| Discord | @gamingonthebike | [Post 16312](https://app.glyphmuseum.com/post/16312) |
| Electrons | @heptiron | [Post 8239](https://app.glyphmuseum.com/post/8239) |
| Facebook Glyph | @synthtios | [Post 19332](https://app.glyphmuseum.com/post/19332) |
| Gameboy | @renesebecek | [Post 32040](https://app.glyphmuseum.com/post/32040) |
| Gmail Animated | @vprochy69 | [Post 16717](https://app.glyphmuseum.com/post/16717) |
| Google Notif | @harnor2013 | [Post 20011](https://app.glyphmuseum.com/post/20011) |
| Hardware | @ooxinoo | [Post 8149](https://app.glyphmuseum.com/post/8149) |
| Highway | @jango | [Post 16577](https://app.glyphmuseum.com/post/16577) |
| Hmm I Tried | @pratyaksh1013 | [Post 8270](https://app.glyphmuseum.com/post/8270) |
| Instagram | @doktor | [Post 17625](https://app.glyphmuseum.com/post/17625) |
| Is Typing | @pao | [Post 8381](https://app.glyphmuseum.com/post/8381) |
| Kitten Anim | @wasif35676 | [Post 16620](https://app.glyphmuseum.com/post/16620) |
| Little Bat | @samuelkaloo96 | [Post 20982](https://app.glyphmuseum.com/post/20982) |
| Loki | @kirb | [Post 31471](https://app.glyphmuseum.com/post/31471) |
| LookingEyes 4a Pro | @vishwaknama | [Post 7826](https://app.glyphmuseum.com/post/7826) |
| Lucky Block | @megh | [Post 7635](https://app.glyphmuseum.com/post/7635) |
| Mangekyou Itachi | @dvsvathsan | [Post 20335](https://app.glyphmuseum.com/post/20335) |
| matrix | @sgabelli | [Post 18657](https://app.glyphmuseum.com/post/18657) |
| Messenger animated | @polo8989789 | [Post 15963](https://app.glyphmuseum.com/post/15963) |
| Mountainside | @5colon | [Post 10859](https://app.glyphmuseum.com/post/10859) |
| Octopus | @nanomakeysim | [Post 10759](https://app.glyphmuseum.com/post/10759) |
| Outlook | @josephvmosley | [Post 18569](https://app.glyphmuseum.com/post/18569) |
| Pacman | @renjithrad25 | [Post 7827](https://app.glyphmuseum.com/post/7827) |
| Partic Accelerator | @danykodkod | [Post 19404](https://app.glyphmuseum.com/post/19404) |
| Pokeball | @saitama7p | [Post 32391](https://app.glyphmuseum.com/post/32391) |
| The Punisher Skull | @lixadores | [Post 20434](https://app.glyphmuseum.com/post/20434) |
| Reddit | @gamingonthebike | [Post 16311](https://app.glyphmuseum.com/post/16311) |
| Retro Snake | @chayananjame | [Post 9372](https://app.glyphmuseum.com/post/9372) |
| Roaming Cat | @mastermhz | [Post 9673](https://app.glyphmuseum.com/post/9673) |
| Skl_Mschf | @mdsainath1995 | [Post 11365](https://app.glyphmuseum.com/post/11365) |
| Skull | @blackloop0947 | [Post 11181](https://app.glyphmuseum.com/post/11181) |
| Skull a | @rbhl | [Post 8972](https://app.glyphmuseum.com/post/8972) |
| Slime (4a) | @renjithrad25 | [Post 7907](https://app.glyphmuseum.com/post/7907) |
| Snowflakes | Not listed | [Post 21624](https://app.glyphmuseum.com/post/21624) |
| Spider-man | @hans231 | [Post 18270](https://app.glyphmuseum.com/post/18270) |
| Straw Hat | @ogsmokeem98 | [Post 20961](https://app.glyphmuseum.com/post/20961) |
| The Maze | @peterkrisan | [Post 11706](https://app.glyphmuseum.com/post/11706) |
| Topside blackhole | @lukashrdlicka22 | [Post 14704](https://app.glyphmuseum.com/post/14704) |
| Viber | Not listed | [Post 17297](https://app.glyphmuseum.com/post/17297) |
| Water Ripple | @aboutpop | [Post 14040](https://app.glyphmuseum.com/post/14040) |
| Weight training | @kasemchai2539 | [Post 10995](https://app.glyphmuseum.com/post/10995) |
| WhatsApp Notifica | @ditin | [Post 32278](https://app.glyphmuseum.com/post/32278) |
| Work Notifications | @ghpatil27 | [Post 19649](https://app.glyphmuseum.com/post/19649) |
| X | Not listed | [Post 15224](https://app.glyphmuseum.com/post/15224) |
| Xbox Notification | @harnor2013 | [Post 20014](https://app.glyphmuseum.com/post/20014) |
| Youtube | @harnor2013 | [Post 20006](https://app.glyphmuseum.com/post/20006) |

</details>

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

To use the app:

- Android 14 or newer (API 34+)
- A compatible Nothing Phone with Glyph Matrix hardware

To build from source, you also need:

- Java 17
- Nothing Glyph Matrix SDK 2.0 AAR at `app/libs/glyph-matrix-sdk-2.0.aar`

The vendor SDK binary is excluded from Git. Obtain it through the appropriate Nothing developer distribution and place a licensed copy at the documented path.

## Build from source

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

## Contributing

- **Found a bug or have an idea?** [Open an issue](https://github.com/bijay085/NothingLab/issues/new/choose) and pick Bug report or Feature request.
- **Want to contribute code or Glyph animations?** Read [CONTRIBUTING.md](CONTRIBUTING.md). All changes go through pull requests and are reviewed before merging.
- **Found a security problem?** Do not open a public issue. Report it privately as described in [SECURITY.md](SECURITY.md).

If Nothing Lab is useful to you, starring the repository helps other Nothing Phone users find it.

## Contact

You can reach me in two ways:

- **On GitHub:** [open an issue](https://github.com/bijay085/NothingLab/issues/new/choose) for bugs and feature ideas, or send a pull request if you want to contribute. See [CONTRIBUTING.md](CONTRIBUTING.md).
- **By email:** [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com)

Email me if you want to:

- Request something added to or removed from the app, such as a widget, an animation or a feature.
- Have your animation or other asset removed from Nothing Lab, or your credit corrected.
- Ask anything else about the project.

Portfolio: [bijaykoirala0.com.np](https://bijaykoirala0.com.np/)

## License

Nothing Lab is available under the [MIT License](./LICENSE).
