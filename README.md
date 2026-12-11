# Nothing Lab

**Make your Nothing phone feel like yours: 39 widgets, live wallpapers, and Glyph Matrix animations for the Nothing Phone (3) and Phone (4a) Pro.**

[![Latest release](https://img.shields.io/github/v/release/bijay085/NothingLab)](https://github.com/bijay085/NothingLab/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](./LICENSE)
![Android 14+](https://img.shields.io/badge/Android-14%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF)

Nothing Lab is a free, open-source app that puts three things in one place. No account, no ads, no tracking.

| | What you get | Works on |
|---|---|---|
| 🧩 | **Widgets** in the Nothing dot style: clocks, calendar, weather, battery, trackers, even small games | All Nothing phones |
| 🖼️ | **Wallpapers** from your own images, videos and GIFs | All Nothing phones |
| 💡 | **Glyph animations** on the back of your phone for notifications, charging, schedules or just for fun | Nothing Phone (3) and Phone (4a) Pro |

**Phones at a glance**

| Phone | Glyph Matrix | Status |
|---|---|---|
| Nothing Phone (4a) Pro | 13×13 (137 LEDs) | Tested |
| Nothing Phone (3) | 25×25 (489 LEDs) | Supported, **not tested on a real Phone (3) yet** |
| Other Nothing phones | none | Widgets and wallpapers only |

The app detects your phone by itself and only shows animations made for your phone's matrix. You can also pick the model by hand in **Settings**.

If you try it on a Phone (3) or another Nothing phone, please [open an issue](https://github.com/bijay085/NothingLab/issues/new/choose) and tell us how it went.

<p align="center">
  <img src="docs/screenshots/widgets.png" alt="Widget library" width="250">
  &nbsp;
  <img src="docs/screenshots/glyph.png" alt="Glyph animation library" width="250">
  &nbsp;
  <img src="docs/screenshots/settings.png" alt="Settings" width="250">
</p>
<p align="center"><sub>Widget library · Glyph animations · Settings (screenshots from a Phone (4a) Pro)</sub></p>

### No server, everything stays on your phone

Nothing Lab has no server and no account. Your settings, Glyph choices and wallpapers are stored only on your phone, and nothing is uploaded. The only internet use is the optional weather widget and checking GitHub for a new version.

### One person, so please be patient

This project is built and maintained by one person in their spare time. Fixes, new phones and new features can be slow, and some things are only tested on the one phone the author owns. **You are very welcome to help:** test on your phone, report bugs, suggest or send widgets and Glyph animations, or open a pull request. See [Contributing and contact](#contributing-and-contact).

> Nothing Lab is an independent project and is not affiliated with Nothing Technology Limited. “Nothing Phone” and “Nothing OS” are trademarks of their respective owner.

## Contents

- [Install](#install)
  - [No APK in the release?](#no-apk-in-the-release)
- [Glyph animations](#glyph-animations)
- [Widgets](#widgets)
- [Wallpapers](#wallpapers)
- [Settings, updates and backup](#settings-updates-and-backup)
- [What's included and what you bring](#whats-included-and-what-you-bring)
- [Make your own Glyph animation](#make-your-own-glyph-animation)
- [Permissions](#permissions)
- [Build from source](#build-from-source)
- [Contributing and contact](#contributing-and-contact)
- [Credits](#credits)
- [License](#license)

## Install

You need a Nothing phone on Android 14 or newer. Glyph animations also need the Nothing Phone (3) or Phone (4a) Pro.

1. On your phone, open the [latest release](https://github.com/bijay085/NothingLab/releases/latest).
2. Under **Assets**, download the `.apk` file.
3. Open the file. If Android asks, allow your browser or file manager to install apps.
4. Open Nothing Lab. It only asks for a permission when you turn on a feature that needs it.
5. To update later, open **Settings** in the app. It shows when a new version is out and what changed.

Only download Nothing Lab from this repository's [Releases page](https://github.com/bijay085/NothingLab/releases). See [SECURITY.md](SECURITY.md) for how to check your download.

### No APK in the release?

When a release is published, GitHub builds the APK automatically and adds it under **Assets**, usually within a few minutes.

If the release you want has no APK yet, you can:

1. **Wait:** refresh the release page after a few minutes. To get notified about new releases, [watch this repository](https://github.com/bijay085/NothingLab) (Watch > Custom > Releases).
2. **Ask:** [open an issue](https://github.com/bijay085/NothingLab/issues/new/choose) or email [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com).
3. **Build it yourself:**
   1. Install [Android Studio](https://developer.android.com/studio).
   2. Download this project: **Code > Download ZIP** and unzip it, or `git clone https://github.com/bijay085/NothingLab.git`.
   3. Make sure you are online. The first build downloads Nothing's Glyph Matrix SDK automatically; see [Build from source](#build-from-source).
   4. Open the project folder in Android Studio and wait for it to finish loading.
   5. Click **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.
   6. When it finishes, click **locate**. The file is `app/build/outputs/apk/debug/app-debug.apk`.
   7. Copy it to your phone and open it to install.

   An APK you build yourself is signed with your own key. To install an official release later, uninstall your build first.

## Glyph animations

The back of your phone becomes a tiny screen. Pick an animation and it plays on the Glyph Matrix, even when the phone is idle.

- **A big library:** browse built-in animations with a live preview, and filter by All, Notification, Trigger, Animated and Static. Mark favourites to keep them on top. Phone (3) and Phone (4a) Pro each get their own animations made for their matrix, so nothing is stretched or squashed.
- **Always on:** the Glyph keeps showing your chosen animation, with brightness and rotation controls (Always-on Glyph Toy where your phone allows it).
- **Notification Glyphs:** give each app its own animation when a notification arrives. Turn each one on or off and test it from its Edit button.
  - Phone (4a) Pro: WhatsApp, Gmail, Instagram, Facebook, Messenger, Discord, Google, Xbox, YouTube, Reddit, Viber, Outlook and X.
  - Phone (3) adds PhonePe, Twitch, Threads, TikTok, LinkedIn, Telegram, Spotify, Teams and Snapchat.
- **Trigger Glyphs:** play an animation at set times or while charging, for example Coffee/Tea time, Work notifications, Cigarette Puff, Weight Training and Charging. They are off until you turn them on. Each can have several time windows, and Charging stops at the battery level you choose.
- **What wins when several are active:** a notification shows first, then a scheduled trigger, then charging, then your selected animation. When the notification or trigger ends, the next one in line comes back. Your saved choice is never changed by them.
- **Your own animations:** import any compatible JSON file. See [Make your own Glyph animation](#make-your-own-glyph-animation).

## Widgets

39 home-screen widgets in the Nothing dot style. Each has a preview in the app, many can be styled, and long-pressing a widget on your home screen opens its settings.

| Group | Widgets |
|---|---|
| **Time and calendar** | Round Clock, Rectangular Clock, World Clock, Glyph Clock, Calendar, Agenda Calendar, Next Event, Countdown, Stopwatch |
| **Progress** | Day Progress, Month Progress, Year Progress, Focus Session, Habit Streak, Water Tracker, Counter |
| **Phone and weather** | Weather, Battery, Device Health, Screen Time, Screen Time Large, Storage & RAM, Quick Actions |
| **Sky** | Moon Phase, Sunrise & Sunset |
| **Notes and fun** | Quick Note, Daily Thought, Magic 8-Ball, Dice & Coin, Fidget Spinner, Bottle Flip |
| **Games** | Tic-Tac-Toe, Connect 4, Memory Pairs, Rock Paper Scissors, Higher or Lower, 2048, Snake |
| **Glyph** | Glyph Carousel: step or shuffle through your Glyph animations from the home screen, optionally on a timer |

In the widget list, the **Games** filter shows every game in one place. Battery, Day Progress and Month Progress can open any app you choose when tapped.

## Wallpapers

- Use an image, video or GIF from your phone as your wallpaper, on the home screen and lock screen.
- Videos and GIFs play as a live wallpaper. Optional sound for videos, and you choose whether it keeps running while locked.
- **Fit options:** *Fit* shows everything, *Fill* covers the screen, and *Smart crop* keeps faces (or the busiest part) in view when the picture has to be cropped. Videos are centred.
- Nothing Lab tells you when a file's shape doesn't match your screen well, and the preview shows what you will get.
- It saves battery by pausing when nobody can see the wallpaper.

## Settings, updates and backup

Open **Settings** (the gear in the app) to:

- **Update:** see when a new version is available, read what's new, and install it.
- **Check permissions:** see at a glance what is on and what is missing for Glyph, the Always-on Glyph Toy and notifications.
- **Choose your phone model:** Auto, Phone (3) or Phone (4a) Pro.
- **Back up your settings:** save your Glyph and wallpaper settings to a file and restore them later, for example on a new phone. Widget settings and the wallpaper picture itself are not included.

## What's included and what you bring

For wallpapers and Glyph animations, Nothing Lab is a player and a connector. We don't make the content; the app runs what you give it.

- **Wallpapers:** no wallpapers are included. Download any image, video or GIF you like and are allowed to use, then set it in the app.
- **Glyph animations:** the app plays any compatible animation as a Glyph Toy, a trigger or a notification. Make your own, or take one from another source properly, with credit and the creator's permission. See [Make your own Glyph animation](#make-your-own-glyph-animation). The built-in animations are made by Glyph Museum creators, not by us; see [Credits](#credits).
- **Widgets:** these are built into the app. To suggest a new widget, send us:
  - an image or design of how it should look,
  - what it should do,
  - the code, if you have it.

  Send it by [issue](https://github.com/bijay085/NothingLab/issues/new/choose), pull request or email ([bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com)).

<details>
<summary>Widget code format</summary>

Widgets are written in Kotlin as standard Android home-screen widgets (`AppWidgetProvider` with `RemoteViews` and XML layouts). Each widget has its own folder in `app/src/main/java/com/phoenix/nothingwidget/widgets/<widget_name>/`. Copy the structure of an existing widget, such as `year_progress`:

```text
YearProgressConfig.kt           Settings the widget can have
YearProgressCustomization.kt    Styles and options the user can change
YearProgressRenderer.kt         Draws the widget
YearProgressWidgetReceiver.kt   Connects the widget to Android
```

</details>

**Later:** if the project grows, we may add our own wallpapers, live and video wallpapers, and Glyph animations.

## Make your own Glyph animation

### Step 1: Get or make a JSON file

Make it any way you like. Nothing Lab only checks that the file follows the [file format](#file-format) below. For example:

- Download one from [Glyph Museum](https://app.glyphmuseum.com) or any other site.
- Design one in an editor such as the [Glyph Museum editor](https://app.glyphmuseum.com/editor).
- Write it by hand.
- Ask an AI tool to generate it. Give it the file format section below.

### Step 2: Add it to Nothing Lab

1. Open Nothing Lab and go to the **Glyph** screen.
2. Tap **JSON file** to pick the file from your phone, or **Paste JSON** to paste the text.
3. If the file is valid, it is added to your library. If not, the app tells you why it was rejected.

### File format

<details>
<summary>Show the file format: fields, LED layout, sample file and rejected files</summary>

The file must match your phone, and be no larger than **2 MB**:

| Your phone | Glyph Museum version | Values per frame (`p`) |
|---|---|---|
| Phone (4a) Pro | `"v": 4` | 137 |
| Phone (3) | `"v": 1` | 489 (25×25 circular matrix) |

The field table and the LED layout below describe the Phone (4a) Pro format. Phone (3) files use the same fields with 489 values in `p`.

| Field | Required | Rule |
|---|---|---|
| `v` | Yes | `4` for Phone (4a) Pro (`1` for Phone (3)) |
| `frames` | Yes | List of frames, at least one |
| `frames[].p` | Yes | Exactly 137 numbers, one per LED, from `0` (off) to `255` (full brightness) |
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

<details>
<summary>Sample file: the middle row lights up, then only the center LED</summary>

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

**Rejected files:** a version or value count that doesn't match your phone (for example a 489-value Phone (3) file while Phone (4a) Pro is selected), color or RGB values, full square matrices (169 values), brightness outside 0 to 255 or not a whole number, and files over 2 MB.

</details>

### Step 3 (optional): Add it to the app for everyone

Open a pull request that adds your JSON file to `app/src/main/assets/glyph/` (Phone (4a) Pro) or `app/src/main/assets/glyph_phone3/` (Phone (3)). Never put a file in the wrong folder. For the built-in library, `meta.title` and `meta.url` are required, and `meta.author` too if the post shows one. Only add animations you made or have the creator's permission to share. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Permissions

Nothing Lab asks for each permission only when you turn on the feature that needs it.

| Feature | Permission |
|---|---|
| Notification Glyphs | Notification access |
| Glyph animations | Glyph Matrix access |
| Update alerts | Notifications |
| Wallpapers and image picking | Media access |
| Weather widget | Location |
| Screen Time widget | Usage access |
| Quick Actions widget | Camera and flashlight |

Android backup is turned off for the app.

## Build from source

You need:

- Android Studio, or Java 17 and Windows PowerShell
- An internet connection the first time you build. The build downloads Nothing's Glyph Matrix SDK (`glyph-matrix-sdk-2.0.aar`) for free from Nothing's official [GlyphMatrix Developer Kit](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit), checks that it is the genuine file, and saves it in `app/libs/`. If the download fails, download the file yourself and put it at `app/libs/glyph-matrix-sdk-2.0.aar`. No purchase or API key is needed, but by building the app you accept Nothing's [SDK license](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/blob/main/LICENSE.md). That license does not allow sharing the file, which is why it is not in this repository, and does not allow commercial use without Nothing's written permission.

```powershell
git clone https://github.com/bijay085/NothingLab.git
cd NothingLab
./gradlew.bat :app:compileDebugKotlin     # build
./gradlew.bat :app:testDebugUnitTest      # run unit tests
```

Glyph lights, Glyph Toys, Always-on and wallpapers can only be tested on a real Nothing phone.

<details>
<summary>Project structure</summary>

```text
app/src/main/java/dev/personal/glyphlab/       Glyph library, parser, renderer, triggers, wallpaper
app/src/main/java/com/phoenix/nothingwidget/   Widgets and their settings
app/src/main/assets/glyph/                     Built-in Glyph animations for Phone (4a) Pro
app/src/main/assets/glyph_phone3/              Built-in Glyph animations for Phone (3)
app/src/widgets/                               Widget resources and previews
app/src/test/                                  Unit tests
tools/glyph_generator/                         Python scripts that generate the Nothing Lab Glyph animations
docs/PROJECT-REPORT.md                         Technical project report
SETUP-WINDOWS.md                               Windows setup notes
VERSION.md                                     Version history and versioning rules
```

</details>

## Contributing and contact

- **Bug or idea:** [open an issue](https://github.com/bijay085/NothingLab/issues/new/choose).
- **Code, widgets or animations:** send a pull request. Read [CONTRIBUTING.md](CONTRIBUTING.md) first; every pull request is reviewed before merging.
- **Security problem:** report it privately, as described in [SECURITY.md](SECURITY.md).
- **Anything else, including requests to add or remove a feature, widget or animation:** email [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com).

Portfolio: [bijaykoirala0.com.np](https://bijaykoirala0.com.np/)

If Nothing Lab is useful to you, a star on this repository helps other Nothing Phone users find it.

## Credits

The built-in Glyph animations come from [Glyph Museum](https://app.glyphmuseum.com) and belong to their creators. If you made one of them and want it removed or your credit changed, email [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com) and it will be taken out in the next release.

30 animations were made by Nothing Lab itself: Rain, Ripples, Spiral, Bouncing Ball, Radar, Heartbeat, Sea Waves, Twinkle, Snowfall, Breathing, Pulse Ring, Scanline, Equalizer, Plasma Flow, Fireworks, Orbit, Checkerboard, Digital Rain, Lightning, Dot Loader, Clock, Fire, Diagonal Wipe, Tunnel, Pinwheel, Eye, Diamonds, Comet, Spinner and Rising Bubbles. They are drawn separately for each phone's matrix (13×13 and 25×25), so they look sharp on both.

These animations are produced by two small Python scripts in [`tools/glyph_generator/`](tools/glyph_generator). The app does not run them: they write the finished JSON files into `app/src/main/assets/glyph/` and `glyph_phone3/`, and only those JSON files ship in the APK. To change or add one, edit the script and run `python tools/glyph_generator/gen_glyphs.py` (the first 10) or `gen_glyphs2.py` (the other 20) with Python 3, no extra packages. Running a script again gives the same files. A new animation also needs its entry in `GlyphAnimationCatalog.kt` and `GlyphPatterns.kt` (the existing generated ones show how).

<details>
<summary>All built-in animations and their creators</summary>

| Animation | Creator | Glyph Museum post |
|---|---|---|
| Alien | @pauwma | [Post 7353](https://app.glyphmuseum.com/post/7353) |
| Always Watching | @espii | [Post 8157](https://app.glyphmuseum.com/post/8157) |
| Among Us | @emericdurieux42 | [Post 16060](https://app.glyphmuseum.com/post/16060) |
| Anchor 4a | @coolafyk | [Post 31686](https://app.glyphmuseum.com/post/31686) |
| Batman 2 | @dev4a | [Post 16796](https://app.glyphmuseum.com/post/16796) |
| Blinking Deadpool (2 versions) | @athul | [Post 19381](https://app.glyphmuseum.com/post/19381) |
| Bouncing DVD Logo | @megh | [Post 8302](https://app.glyphmuseum.com/post/8302) |
| Breathing Glyph | @nobody | [Post 14244](https://app.glyphmuseum.com/post/14244) |
| bunni | @wiktorjanik83 | [Post 11090](https://app.glyphmuseum.com/post/11090) |
| Cat Remix (4a Pro) | @matjontan | [Post 17659](https://app.glyphmuseum.com/post/17659) |
| Charging 4a Pro | @rybacki67 | [Post 31566](https://app.glyphmuseum.com/post/31566) |
| Cigrette Puff | @mrkcsgo1 | [Post 22114](https://app.glyphmuseum.com/post/22114) |
| Claude Code | @kai | [Post 8580](https://app.glyphmuseum.com/post/8580) |
| Coffee | @josephvmosley | [Post 17942](https://app.glyphmuseum.com/post/17942) |
| cute-term | @thepenwing | [Post 19354](https://app.glyphmuseum.com/post/19354) |
| Dark Bat Signal | @djagy | [Post 32064](https://app.glyphmuseum.com/post/32064) |
| Deepseek Whale | @bratbay | [Post 7577](https://app.glyphmuseum.com/post/7577) |
| Discord | @gamingonthebike | [Post 16312](https://app.glyphmuseum.com/post/16312) |
| Electrons | @heptiron | [Post 8239](https://app.glyphmuseum.com/post/8239) |
| Facebook Glyph | @synthtios | [Post 19332](https://app.glyphmuseum.com/post/19332) |
| Flashlight 4a | @djlowry2013 | [Post 16247](https://app.glyphmuseum.com/post/16247) |
| Fox | @jangomango90 | [Post 12483](https://app.glyphmuseum.com/post/12483) |
| Gameboy | @renesebecek | [Post 32040](https://app.glyphmuseum.com/post/32040) |
| Gmail Animated | @vprochy69 | [Post 16717](https://app.glyphmuseum.com/post/16717) |
| Google Notif | @harnor2013 | [Post 20011](https://app.glyphmuseum.com/post/20011) |
| Hardware | @ooxinoo | [Post 8149](https://app.glyphmuseum.com/post/8149) |
| Heart Beat | @carehex | [Post 16334](https://app.glyphmuseum.com/post/16334) |
| Highway | @jango | [Post 16577](https://app.glyphmuseum.com/post/16577) |
| Hmm I Tried | @pratyaksh1013 | [Post 8270](https://app.glyphmuseum.com/post/8270) |
| Home | (author not listed) | [Post 10969](https://app.glyphmuseum.com/post/10969) |
| House | @5colon | [Post 8261](https://app.glyphmuseum.com/post/8261) |
| Instagram | @doktor | [Post 17625](https://app.glyphmuseum.com/post/17625) |
| Is Typing | @pao | [Post 8381](https://app.glyphmuseum.com/post/8381) |
| Kitten Anim | @wasif35676 | [Post 16620](https://app.glyphmuseum.com/post/16620) |
| Little Bat | @samuelkaloo96 | [Post 20982](https://app.glyphmuseum.com/post/20982) |
| Loki | @kirb | [Post 31471](https://app.glyphmuseum.com/post/31471) |
| LookingEyes 4a Pro | @vishwaknama | [Post 7826](https://app.glyphmuseum.com/post/7826) |
| Lucky Block | @megh | [Post 7635](https://app.glyphmuseum.com/post/7635) |
| Mangekyou Itachi | @dvsvathsan | [Post 20335](https://app.glyphmuseum.com/post/20335) |
| matrix | @sgabelli | [Post 18657](https://app.glyphmuseum.com/post/18657) |
| Mercedes | (author not listed) | [Post 10452](https://app.glyphmuseum.com/post/10452) |
| Messenger animated | @polo8989789 | [Post 15963](https://app.glyphmuseum.com/post/15963) |
| Minecraft Heart | @yraveragefp67 | [Post 12420](https://app.glyphmuseum.com/post/12420) |
| Mountainside | @5colon | [Post 10859](https://app.glyphmuseum.com/post/10859) |
| Neko | @5colon | [Post 8276](https://app.glyphmuseum.com/post/8276) |
| Night Night | @wwmn7701 | [Post 15190](https://app.glyphmuseum.com/post/15190) |
| Octopus | @nanomakeysim | [Post 10759](https://app.glyphmuseum.com/post/10759) |
| Outlook | @josephvmosley | [Post 18569](https://app.glyphmuseum.com/post/18569) |
| Pacman | @renjithrad25 | [Post 7827](https://app.glyphmuseum.com/post/7827) |
| Partic Accelerator | @danykodkod | [Post 19404](https://app.glyphmuseum.com/post/19404) |
| Paw | @shkafve | [Post 10387](https://app.glyphmuseum.com/post/10387) |
| PCB Pulse | @ooxinoo | [Post 8113](https://app.glyphmuseum.com/post/8113) |
| plasma | @sgabelli | [Post 18653](https://app.glyphmuseum.com/post/18653) |
| Pokeball | @saitama7p | [Post 32391](https://app.glyphmuseum.com/post/32391) |
| Pokéball | @pranshhalpati | [Post 19447](https://app.glyphmuseum.com/post/19447) |
| Signal | @pao | [Post 8450](https://app.glyphmuseum.com/post/8450) |
| Snail | @d1dragon | [Post 12000](https://app.glyphmuseum.com/post/12000) |
| The Punisher Skull | @lixadores | [Post 20434](https://app.glyphmuseum.com/post/20434) |
| Racing heart fix | @fiatnovum | [Post 15327](https://app.glyphmuseum.com/post/15327) |
| Radiation Spin 4a | @bratbay | [Post 7576](https://app.glyphmuseum.com/post/7576) |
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
| Threads | @stickyprp | [Post 7687](https://app.glyphmuseum.com/post/7687) |
| Toad Mario Bros | — | [Post 16338](https://app.glyphmuseum.com/post/16338) |
| Topside blackhole | @lukashrdlicka22 | [Post 14704](https://app.glyphmuseum.com/post/14704) |
| Viber | Not listed | [Post 17297](https://app.glyphmuseum.com/post/17297) |
| Water Ripple | @aboutpop | [Post 14040](https://app.glyphmuseum.com/post/14040) |
| Wave | @heptiron | [Post 8010](https://app.glyphmuseum.com/post/8010) |
| Weight training | @kasemchai2539 | [Post 10995](https://app.glyphmuseum.com/post/10995) |
| WhatsApp Notifica | @ditin | [Post 32278](https://app.glyphmuseum.com/post/32278) |
| Work Notifications | @ghpatil27 | [Post 19649](https://app.glyphmuseum.com/post/19649) |
| X | Not listed | [Post 15224](https://app.glyphmuseum.com/post/15224) |
| Xbox Notification | @harnor2013 | [Post 20014](https://app.glyphmuseum.com/post/20014) |
| Youtube | @harnor2013 | [Post 20006](https://app.glyphmuseum.com/post/20006) |
| Netflix | @gabindorey | [Post 20092](https://app.glyphmuseum.com/post/20092) |
| Deadpool 4a | @gabindorey | [Post 20044](https://app.glyphmuseum.com/post/20044) |
| The Batman | unknown | [Post 20386](https://app.glyphmuseum.com/post/20386) |

### Phone (3) animations

| Animation | Creator | Source |
|---|---|---|
| Akatsuki | @phantompouet | [Post 160](https://app.glyphmuseum.com/post/160) |
| Aquarium | @seroflo85 | [Post 5268](https://app.glyphmuseum.com/post/5268) |
| Bubbles | @sodasoba | [Post 1487](https://app.glyphmuseum.com/post/1487) |
| Charging II | @sodasoba | [Post 2742](https://app.glyphmuseum.com/post/2742) |
| Charmander | @sapphosfave | [Post 17731](https://app.glyphmuseum.com/post/17731) |
| Chip | @samuelela2001 | [Post 12814](https://app.glyphmuseum.com/post/12814) |
| Coffee | @nullify | [Post 3679](https://app.glyphmuseum.com/post/3679) |
| Deadpool Logo | @aarushshrotriya | [Post 32377](https://app.glyphmuseum.com/post/32377) |
| Discord Spinner | @2fd21c61 | [Post 10615](https://app.glyphmuseum.com/post/10615) |
| Duck | @pauwma | [Post 557](https://app.glyphmuseum.com/post/557) |
| Email | @sodasoba | [Post 18036](https://app.glyphmuseum.com/post/18036) |
| Fire Indeed Hot | @sodasoba | [Post 18016](https://app.glyphmuseum.com/post/18016) |
| Glyphy Mad | @pauwma | [Post 364](https://app.glyphmuseum.com/post/364) |
| Happy Heart | @lyria | [Post 15235](https://app.glyphmuseum.com/post/15235) |
| Heavy Rain | @chasnikilya | [Post 308](https://app.glyphmuseum.com/post/308) |
| Instagram | @dragonios | [Post 20104](https://app.glyphmuseum.com/post/20104) |
| Jelly Fish | @sodasoba | [Post 883](https://app.glyphmuseum.com/post/883) |
| Kika | @sapphosfave | [Post 17181](https://app.glyphmuseum.com/post/17181) |
| Lava Burnin | @burzto | [Post 5769](https://app.glyphmuseum.com/post/5769) |
| LinkedIn | @dpraanav558 | [Post 15768](https://app.glyphmuseum.com/post/15768) |
| Locomotive | @davidtherailfan | [Post 1432](https://app.glyphmuseum.com/post/1432) |
| Mangekyo Swirl | @anasadia77 | [Post 6295](https://app.glyphmuseum.com/post/6295) |
| Matrix | @sgabelli | [Post 18771](https://app.glyphmuseum.com/post/18771) |
| Nano Cat | @pauwma | [Post 441](https://app.glyphmuseum.com/post/441) |
| Naruto Sharingan | @vikmik | [Post 8230](https://app.glyphmuseum.com/post/8230) |
| Octopus | @webzangler | [Post 17580](https://app.glyphmuseum.com/post/17580) |
| Peaceful Atom | @wuefjwenwvjiods | [Post 2104](https://app.glyphmuseum.com/post/2104) |
| PhonePe | @manix | [Post 16690](https://app.glyphmuseum.com/post/16690) |
| Pokeball | @gambit1d | [Post 15212](https://app.glyphmuseum.com/post/15212) |
| Pokebolita | @enerien | [Post 153](https://app.glyphmuseum.com/post/153) |
| Ronaldo SIU | @aarushshrotriya | [Post 32357](https://app.glyphmuseum.com/post/32357) |
| Space Invaders | @pauwma | [Post 99](https://app.glyphmuseum.com/post/99) |
| Spidey | unknown | [Post 16215](https://app.glyphmuseum.com/post/16215) |
| Spidey Sense | @opfiex | [Post 15370](https://app.glyphmuseum.com/post/15370) |
| Spinning | @bnnaise | [Post 5539](https://app.glyphmuseum.com/post/5539) |
| Spinning Fan | @sodasoba | [Post 2743](https://app.glyphmuseum.com/post/2743) |
| Spotify | @thephone3aguy | [Post 16257](https://app.glyphmuseum.com/post/16257) |
| Steam | @void | [Post 159](https://app.glyphmuseum.com/post/159) |
| Strawhat Flag | @keenanmiller29 | [Post 5108](https://app.glyphmuseum.com/post/5108) |
| Superman S | @aarushshrotriya | [Post 32380](https://app.glyphmuseum.com/post/32380) |
| Teams | @adriangvazquez | [Post 16142](https://app.glyphmuseum.com/post/16142) |
| Teams Animated | unknown | [Post 16689](https://app.glyphmuseum.com/post/16689) |
| Telegram Message | @nonflame | [Post 19564](https://app.glyphmuseum.com/post/19564) |
| The Heart | @sickchild72 | [Post 12699](https://app.glyphmuseum.com/post/12699) |
| Thor Mjolnir | @aarushshrotriya | [Post 32379](https://app.glyphmuseum.com/post/32379) |
| Threads | @coolf2zguy | [Post 31581](https://app.glyphmuseum.com/post/31581) |
| TikTok | @borisik | [Post 21753](https://app.glyphmuseum.com/post/21753) |
| Twitch II | @tech | [Post 15784](https://app.glyphmuseum.com/post/15784) |
| Twitch | @melurovitamin | [Post 20677](https://app.glyphmuseum.com/post/20677) |
| Water Bottle | @manix | [Post 16627](https://app.glyphmuseum.com/post/16627) |
| Waves | @fun | [Post 17560](https://app.glyphmuseum.com/post/17560) |
| WhatsApp animated | @rembo226 | [Post 18401](https://app.glyphmuseum.com/post/18401) |
| WhatsApp static | @nice | [Post 6580](https://app.glyphmuseum.com/post/6580) |
| Yin | @ayesaypar53 | [Post 10021](https://app.glyphmuseum.com/post/10021) |
| Google Chrome II | @nice | [Post 6991](https://app.glyphmuseum.com/post/6991) |
| Google Chrome | @nice | [Post 6989](https://app.glyphmuseum.com/post/6989) |
| Google Maps | @nice | [Post 6944](https://app.glyphmuseum.com/post/6944) |
| YouTube | @nice | [Post 6992](https://app.glyphmuseum.com/post/6992) |
| Steam Flip | unknown | [Post 20142](https://app.glyphmuseum.com/post/20142) |
| Messenger | @tshepmen | [Post 11075](https://app.glyphmuseum.com/post/11075) |
| facebook | @santhoshs9080 | [Post 1411](https://app.glyphmuseum.com/post/1411) |
| Red Hat Linux | @kuvikruvik | [Post 32248](https://app.glyphmuseum.com/post/32248) |
| Arch Linux | @kuvikruvik | [Post 32244](https://app.glyphmuseum.com/post/32244) |
| Debian Linux | @kuvikruvik | [Post 32245](https://app.glyphmuseum.com/post/32245) |
| Fedora Linux | @kuvikruvik | [Post 32247](https://app.glyphmuseum.com/post/32247) |
| Hydra Calling | @2fd21c61 | [Post 10689](https://app.glyphmuseum.com/post/10689) |
| One Piece II | @123nls456 | [Post 21348](https://app.glyphmuseum.com/post/21348) |
| One Piece | unknown | [Post 3119](https://app.glyphmuseum.com/post/3119) |
| Snapchat | @nice | [Post 6629](https://app.glyphmuseum.com/post/6629) |
| Messenger | @nice | [Post 8965](https://app.glyphmuseum.com/post/8965) |
| Kung Fu Panda | unknown | [Post 1054](https://app.glyphmuseum.com/post/1054) |
| HalfLife | @hugohades666hh | [Post 7379](https://app.glyphmuseum.com/post/7379) |
| Circle Loop | @luukmulder15 | [Post 21848](https://app.glyphmuseum.com/post/21848) |
| Vroum Salto | unknown | [Post 3056](https://app.glyphmuseum.com/post/3056) |
| Radar Scanner | @fun | [Post 18802](https://app.glyphmuseum.com/post/18802) |
| Matrix Left | @sgabelli | [Post 19461](https://app.glyphmuseum.com/post/19461) |
| Fish | @sodasoba | [Post 1962](https://app.glyphmuseum.com/post/1962) |
| PlayStation | @jackybbx | [Post 3450](https://app.glyphmuseum.com/post/3450) |
| Jack Skellington | @dainbramage | [Post 17602](https://app.glyphmuseum.com/post/17602) |
| Ball | @one | [Post 18278](https://app.glyphmuseum.com/post/18278) |
| Fidget Toy | @sodasoba | [Post 841](https://app.glyphmuseum.com/post/841) |
| Discord | @didimoy | [Post 15242](https://app.glyphmuseum.com/post/15242) |
| Nano Cat Lil Meow | @xgunnar120x | [Post 14728](https://app.glyphmuseum.com/post/14728) |
| Bouncy Ball | @fun | [Post 16228](https://app.glyphmuseum.com/post/16228) |
| Charging Phone 3 | @stickyprp | [Post 1819](https://app.glyphmuseum.com/post/1819) |
| Abstract | @focus925 | [Post 12974](https://app.glyphmuseum.com/post/12974) |
| Monster Energy | @xmur | [Post 20321](https://app.glyphmuseum.com/post/20321) |
| Cici | @enerien | [Post 154](https://app.glyphmuseum.com/post/154) |
| Tamagotchi | @paonlive | [Post 192](https://app.glyphmuseum.com/post/192) |
| The Atomic Level | @sodasoba | [Post 1770](https://app.glyphmuseum.com/post/1770) |
| Bat | @ukogikan | [Post 6408](https://app.glyphmuseum.com/post/6408) |
| Orca II | @julifischfreak | [Post 16748](https://app.glyphmuseum.com/post/16748) |
| Snake simple | @lop3zpk | [Post 2164](https://app.glyphmuseum.com/post/2164) |
| Steam II | @smerc633 | [Post 15344](https://app.glyphmuseum.com/post/15344) |
| Glitchy Bolt | @tech | [Post 16326](https://app.glyphmuseum.com/post/16326) |
| Punisher | @fun | [Post 18751](https://app.glyphmuseum.com/post/18751) |
| Google logo | @santhoshs9080 | [Post 1556](https://app.glyphmuseum.com/post/1556) |
| Mortal Kombat | @sodasoba | [Post 1855](https://app.glyphmuseum.com/post/1855) |
| Owl | @showigore | [Post 7232](https://app.glyphmuseum.com/post/7232) |
| PlayStation Frame | @ukogikan | [Post 6450](https://app.glyphmuseum.com/post/6450) |
| Stirring Boba | @casey | [Post 375](https://app.glyphmuseum.com/post/375) |
| Ben 10 Omnitrix | @vorobevkirill13 | [Post 17905](https://app.glyphmuseum.com/post/17905) |
| Batman II | @octopush | [Post 11151](https://app.glyphmuseum.com/post/11151) |
| Batman | @harinintyeight | [Post 2438](https://app.glyphmuseum.com/post/2438) |
| Mr | @ravidce344 | [Post 15345](https://app.glyphmuseum.com/post/15345) |
| Mercedes Logo | @imriros3105 | [Post 18694](https://app.glyphmuseum.com/post/18694) |
| Plasma Ball | @sodasoba | [Post 1417](https://app.glyphmuseum.com/post/1417) |
| Plasma Ring | @fun | [Post 32256](https://app.glyphmuseum.com/post/32256) |
| Zigarette | @likefire | [Post 1936](https://app.glyphmuseum.com/post/1936) |
| Gecko | @julifischfreak | [Post 17838](https://app.glyphmuseum.com/post/17838) |
| Avengers | @julifischfreak | [Post 18736](https://app.glyphmuseum.com/post/18736) |
| Captain America | @julifischfreak | [Post 18734](https://app.glyphmuseum.com/post/18734) |
| Axolotl Sitting | @julifischfreak | [Post 5408](https://app.glyphmuseum.com/post/5408) |
| Twitter X | @nice | [Post 6749](https://app.glyphmuseum.com/post/6749) |
| Crab | @pauwma | [Post 110](https://app.glyphmuseum.com/post/110) |
| ChatGPT | @timzee2001 | [Post 1509](https://app.glyphmuseum.com/post/1509) |
| Metroid | @runastellaris | [Post 4758](https://app.glyphmuseum.com/post/4758) |
| Omnitrix | @greg0r113 | [Post 5722](https://app.glyphmuseum.com/post/5722) |
| Omnitrix II | @greg0r113 | [Post 5723](https://app.glyphmuseum.com/post/5723) |
| Autobot | @2fd21c61 | [Post 10391](https://app.glyphmuseum.com/post/10391) |
| Deadpool | @jayanthnord | [Post 15641](https://app.glyphmuseum.com/post/15641) |
| Iron Man | @nishchal | [Post 17966](https://app.glyphmuseum.com/post/17966) |
| Ringing Phone | @sodasoba | [Post 17983](https://app.glyphmuseum.com/post/17983) |
| Venom | @fun | [Post 18741](https://app.glyphmuseum.com/post/18741) |
| Monster Energy II | @xmur | [Post 20818](https://app.glyphmuseum.com/post/20818) |
| Fast Charge | @sodasoba | [Post 17982](https://app.glyphmuseum.com/post/17982) |
| Yin Yang Twins | @gawabanga | [Post 7965](https://app.glyphmuseum.com/post/7965) |
| Grok xAI Pop-up | unknown | [Post 20461](https://app.glyphmuseum.com/post/20461) |
| Halloween Bat 3 | @maartinini | [Post 22147](https://app.glyphmuseum.com/post/22147) |
| Heartbeat V2 | @burzto | [Post 5782](https://app.glyphmuseum.com/post/5782) |
| Outgoing Call | @nice | [Post 6553](https://app.glyphmuseum.com/post/6553) |
| Outgoing Call II | @jmnewman08 | [Post 18685](https://app.glyphmuseum.com/post/18685) |
| Edgerunners 2 Call | @3rdworlds | [Post 20340](https://app.glyphmuseum.com/post/20340) |
| Incoming Call | @tensitiondnb | [Post 6533](https://app.glyphmuseum.com/post/6533) |
| Missed Call | @pjnair | [Post 10829](https://app.glyphmuseum.com/post/10829) |
| Battery Style 4V | @alvar | [Post 21485](https://app.glyphmuseum.com/post/21485) |
| Arc Reactor | @b4a1ct6 | [Post 15346](https://app.glyphmuseum.com/post/15346) |
| Arc Reactor On | @aarushshrotriya | [Post 32331](https://app.glyphmuseum.com/post/32331) |
| IKEA Alien | @haml3t | [Post 17809](https://app.glyphmuseum.com/post/17809) |
| Book | @haml3t | [Post 17880](https://app.glyphmuseum.com/post/17880) |
| Take Your Pills | @matas2kardokas | [Post 11905](https://app.glyphmuseum.com/post/11905) |
| Empty Bowl | @pauwma | [Post 21594](https://app.glyphmuseum.com/post/21594) |
| Medic Emblem | @grapewgod | [Post 20074](https://app.glyphmuseum.com/post/20074) |
| Duck II | @meri | [Post 10725](https://app.glyphmuseum.com/post/10725) |

</details>

## License

Nothing Lab is available under the [MIT License](./LICENSE). Built-in animations belong to their creators, as listed in [Credits](#credits).
