# Nothing Lab

**Nothing-style widgets and live wallpapers for Nothing phones, plus Glyph Matrix animations for the Nothing Phone (4a) Pro.**

[![Latest release](https://img.shields.io/github/v/release/bijay085/NothingLab)](https://github.com/bijay085/NothingLab/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](./LICENSE)
![Android 14+](https://img.shields.io/badge/Android-14%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF)

Nothing Lab is a free, open-source Android app that brings three things together in one place:

| Feature | Works on |
|---|---|
| **Home-screen widgets** in the Nothing style: clocks, calendar, weather, screen time and more | All Nothing phones |
| **Wallpapers** from your own images, videos and GIFs | All Nothing phones |
| **Glyph animations** on the rear Glyph Matrix, for notifications, schedules, charging or just for fun | Nothing Phone (4a) Pro only |

So far it has only been tested on the Nothing Phone (4a) Pro. If you try it on another Nothing phone, please [open an issue](https://github.com/bijay085/NothingLab/issues/new/choose) and say how it went.

> Nothing Lab is an independent project and is not affiliated with Nothing Technology Limited. âNothing Phoneâ and âNothing OSâ are trademarks of their respective owner.

## Contents

- [Install](#install)
  - [No APK in the release?](#no-apk-in-the-release)
- [Glyph animations](#glyph-animations)
- [Widgets](#widgets)
- [Wallpapers](#wallpapers)
- [What's included and what you bring](#whats-included-and-what-you-bring)
- [Make your own Glyph animation](#make-your-own-glyph-animation)
- [Permissions](#permissions)
- [Build from source](#build-from-source)
- [Contributing and contact](#contributing-and-contact)
- [Credits](#credits)
- [License](#license)

## Install

You need a Nothing phone on Android 14 or newer. Glyph animations also need the Nothing Phone (4a) Pro.

1. On your phone, open the [latest release](https://github.com/bijay085/NothingLab/releases/latest).
2. Under **Assets**, download the `.apk` file.
3. Open the file. If Android asks, allow your browser or file manager to install apps.
4. Open Nothing Lab. It only asks for a permission when you turn on a feature that needs it.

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

- **Animation library:** built-in animations, filtered by All, Notification, Trigger, Animated and Static, with a preview of each.
- **Controls:** brightness and rotation, plus Always-on Glyph Toy support where the phone allows it.
- **Notification Glyphs:** a different animation for each app. Supported: WhatsApp, Gmail, Instagram, Facebook, Messenger, Discord, Google, Xbox, YouTube, Reddit, Viber, Outlook and X. Turn each one on or off and test it from its Edit button.
- **Trigger Glyphs:** play an animation at set times or while charging. Triggers: Coffee/Tea time, Work notifications, Cigarette Puff, Weight Training and Charging. They are off until you turn them on. Each can have several time windows, and the Charging trigger stops at the battery level you choose.
- **Override rules:** the newest enabled notification temporarily overrides the selected Glyph and any scheduled trigger. It lasts for the notification alert window; when it expires, the active trigger resumes, then the selected Glyph. Notification and trigger overrides never change the saved selected Glyph.
- **Your own animations:** import any compatible JSON file. See [Make your own Glyph animation](#make-your-own-glyph-animation).

## Widgets

Nothing-style home-screen widgets, each with its own settings, styles and a preview. Many have a transparent or no-border version.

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

## Wallpapers

- Use an image, video or GIF from your phone as your wallpaper.
- Videos and GIFs play as a live wallpaper.
- Nothing Lab crops and resizes the file to fit your screen, and tells you when the shape doesn't match well.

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

The file must be Glyph Museum **v4** for the Phone (4a) Pro, and no larger than **2 MB**.

| Field | Required | Rule |
|---|---|---|
| `v` | Yes | Must be `4` |
| `frames` | Yes | List of frames, at least one |
| `frames[].p` | Yes | Exactly 137 numbers, one per LED, from `0` (off) to `255` (full brightness) |
| `frames[].d` | No | How long the frame shows, in milliseconds, from `16` to `10000`. Default: 40 |
| `meta.title` | No | Name shown in your library |
| `meta.author` | No | Creator's username |
| `meta.url` | No | Link to the original post |
| `meta.description` | No | Short description |

**LED layout.** The 137 LEDs form a circle of 13 rows. `p` lists them row by row, top to bottom, left to right:

```text
Row  1:  5 LEDs          â â â â â
Row  2:  9 LEDs      â â â â â â â â â
Row  3: 11 LEDs    â â â â â â â â â â â
Row  4: 11 LEDs    â â â â â â â â â â â
Row  5: 13 LEDs  â â â â â â â â â â â â â
Row  6: 13 LEDs  â â â â â â â â â â â â â
Row  7: 13 LEDs  â â â â â â â â â â â â â
Row  8: 13 LEDs  â â â â â â â â â â â â â
Row  9: 13 LEDs  â â â â â â â â â â â â â
Row 10: 11 LEDs    â â â â â â â â â â â
Row 11: 11 LEDs    â â â â â â â â â â â
Row 12:  9 LEDs      â â â â â â â â â
Row 13:  5 LEDs          â â â â â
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

**Rejected files:** any `v` other than `4`, Phone (3) files with 489 pixels, color or RGB values, full square matrices (169 values), brightness outside 0 to 255 or not a whole number, and files over 2 MB.

</details>

### Step 3 (optional): Add it to the app for everyone

Open a pull request that adds your JSON file to `app/src/main/assets/glyph/`. For the built-in library, `meta.title` and `meta.url` are required, and `meta.author` too if the post shows one. Only add animations you made or have the creator's permission to share. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Permissions

Nothing Lab asks for each permission only when you turn on the feature that needs it.

| Feature | Permission |
|---|---|
| Notification Glyphs | Notification access |
| Glyph animations | Glyph Matrix access |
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
app/src/main/assets/glyph/                     Built-in Glyph animation JSON files
app/src/widgets/                               Widget resources and previews
app/src/test/                                  Unit tests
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

<details>
<summary>All 74 built-in animations and their creators</summary>

| Animation | Creator | Glyph Museum post |
|---|---|---|
| Alien | @pauwma | [Post 7353](https://app.glyphmuseum.com/post/7353) |
| Always Watching | @espii | [Post 8157](https://app.glyphmuseum.com/post/8157) |
| Blinking Deadpool (2 versions) | @athul | [Post 19381](https://app.glyphmuseum.com/post/19381) |
| Bouncing DVD Logo | @megh | [Post 8302](https://app.glyphmuseum.com/post/8302) |
| Breathing Glyph | @nobody | [Post 14244](https://app.glyphmuseum.com/post/14244) |
| Bulb | @davidtherailfan | [Post 940](https://app.glyphmuseum.com/post/940) |
| bunni | @wiktorjanik83 | [Post 11090](https://app.glyphmuseum.com/post/11090) |
| Cat Remix (4a Pro) | @matjontan | [Post 17659](https://app.glyphmuseum.com/post/17659) |
| Charging 4a Pro | @rybacki67 | [Post 31566](https://app.glyphmuseum.com/post/31566) |
| Cigrette Puff | @mrkcsgo1 | [Post 22114](https://app.glyphmuseum.com/post/22114) |
| Coffee | @josephvmosley | [Post 17942](https://app.glyphmuseum.com/post/17942) |
| cute-term | @thepenwing | [Post 19354](https://app.glyphmuseum.com/post/19354) |
| Dark Bat Signal | @djagy | [Post 32064](https://app.glyphmuseum.com/post/32064) |
| Discord | @gamingonthebike | [Post 16312](https://app.glyphmuseum.com/post/16312) |
| Electrons | @heptiron | [Post 8239](https://app.glyphmuseum.com/post/8239) |
| Facebook Glyph | @synthtios | [Post 19332](https://app.glyphmuseum.com/post/19332) |
| Flashlight 4a | @djlowry2013 | [Post 16247](https://app.glyphmuseum.com/post/16247) |
| Gameboy | @renesebecek | [Post 32040](https://app.glyphmuseum.com/post/32040) |
| Glyph Beat | @pauwma | [Post 1565](https://app.glyphmuseum.com/post/1565) |
| Gmail Animated | @vprochy69 | [Post 16717](https://app.glyphmuseum.com/post/16717) |
| Google Notif | @harnor2013 | [Post 20011](https://app.glyphmuseum.com/post/20011) |
| Hardware | @ooxinoo | [Post 8149](https://app.glyphmuseum.com/post/8149) |
| Heart Beat | @carehex | [Post 16334](https://app.glyphmuseum.com/post/16334) |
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
| Minecraft Heart | @yraveragefp67 | [Post 12420](https://app.glyphmuseum.com/post/12420) |
| Minecraft TNT | @petro3141 | [Post 2058](https://app.glyphmuseum.com/post/2058) |
| Mountainside | @5colon | [Post 10859](https://app.glyphmuseum.com/post/10859) |
| Neko | @5colon | [Post 8276](https://app.glyphmuseum.com/post/8276) |
| Night Night | @wwmn7701 | [Post 15190](https://app.glyphmuseum.com/post/15190) |
| Nothing Animation | @petro3141 | [Post 1904](https://app.glyphmuseum.com/post/1904) |
| Octopus | @nanomakeysim | [Post 10759](https://app.glyphmuseum.com/post/10759) |
| Outlook | @josephvmosley | [Post 18569](https://app.glyphmuseum.com/post/18569) |
| Pacman | @renjithrad25 | [Post 7827](https://app.glyphmuseum.com/post/7827) |
| Partic Accelerator | @danykodkod | [Post 19404](https://app.glyphmuseum.com/post/19404) |
| PCB Pulse | @ooxinoo | [Post 8113](https://app.glyphmuseum.com/post/8113) |
| plasma | @sgabelli | [Post 18653](https://app.glyphmuseum.com/post/18653) |
| Pokeball | @saitama7p | [Post 32391](https://app.glyphmuseum.com/post/32391) |
| Pokéball | @pranshhalpati | [Post 19447](https://app.glyphmuseum.com/post/19447) |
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

</details>

## License

Nothing Lab is available under the [MIT License](./LICENSE). Built-in animations belong to their creators, as listed in [Credits](#credits).
