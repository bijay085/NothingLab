# Nothing Lab

**Customize your Nothing or CMF phone with home screen widgets, live wallpapers, Glyph Matrix animations, and Essential Key remapping.**

[![Latest release](https://img.shields.io/github/v/release/bijay085/NothingLab)](https://github.com/bijay085/NothingLab/releases/latest)
[![License: Nothing Lab 1.0](https://img.shields.io/badge/license-Nothing%20Lab%201.0-lightgrey)](./LICENSE)
![Android 14+](https://img.shields.io/badge/Android-14%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF)

Free and open source. Source code is available on GitHub under the Nothing Lab License. No ads, no account, no tracking. Runs on Nothing and CMF phones with Android 14 or newer, not only Phone (4a) Pro, Phone (3), or Phone (3a).

**[Download the latest APK](https://github.com/bijay085/NothingLab/releases/latest)** · [Report a bug or request a feature](https://github.com/bijay085/NothingLab/issues/new/choose)

<p align="center">
  <img src="docs/screenshots/widgets.png" alt="Widget library" width="195">
  &nbsp;
  <img src="docs/screenshots/glyph-library.png" alt="Glyph library" width="195">
  &nbsp;
  <img src="docs/screenshots/essential-key.png" alt="Essential Key settings" width="195">
  &nbsp;
  <img src="docs/screenshots/settings.png" alt="Settings" width="195">
</p>
<p align="center"><sub>Nothing Lab on Phone (4a) Pro: widgets, Glyph library, Essential Key, and settings. Widgets and live wallpapers also work on other Nothing and CMF phones.</sub></p>

## Contents

[At a glance](#at-a-glance) · [Installation](#installation) · [Compatibility](#compatibility) · [Features](#features) · [Essential Key](#essential-key) · [Privacy](#privacy-and-permissions) · [FAQ](#faq) · [Contributing](#contributing) · [Build from source](#build-from-source)

## At a glance

- **41 home screen widgets** in the Nothing dot style: clocks, calendars, weather, battery, progress trackers, notes, media controls and 7 mini games.
- **Live wallpapers** from your own photos, videos and GIFs, for the home and lock screen, with Smart crop and battery-saving playback.
- **Over 110 Glyph Matrix animations** for Phone (3) and Phone (4a) Pro, plus a live Glyph clock, notification Glyphs for 34 built-in apps plus any app you add, a Quick Settings tile, a charging Glyph and Always-on Glyph.
- **Your own Glyph animations**, imported as JSON files.
- **Essential Key remapping** for Nothing and CMF phones with the Essential Key and Nothing OS Essential apps: assign single, double, and long press actions, and turn Nothing OS Essential apps off or back on from the phone with guided Wireless debugging setup.
- **Backup and restore** for your Glyph, wallpaper, and Essential Key settings.
- **Four appearances:** System, Dark, Light, and OLED Black.
- **In-app updates** with release notes.
- **Private by design**: no account, no ads, no tracking. Your data stays on your phone.

## Installation

1. Open the [latest release](https://github.com/bijay085/NothingLab/releases/latest) on your phone.
2. Download the `.apk` under **Assets** and open it.
3. If prompted, allow your browser or file manager to install apps.
4. Open Nothing Lab and start customizing.

For future updates, open **Settings** in the app to check for new releases, read the changelog, and install updates.

### If Play Protect blocks the install

Nothing Lab is installed from GitHub, not the Play Store, so Play Protect may warn or block the APK. Please try:

- Open the downloaded APK and tap **More details > Install anyway**.
- If that option does not appear, open **Play Store > profile icon > Play Protect > Settings** and temporarily turn off scanning.
- Install Nothing Lab, then turn scanning back on.
- If it still fails, please send a screenshot through [GitHub Issues](https://github.com/bijay085/NothingLab/issues/new/choose).

Only download APKs from this repository's [Releases page](https://github.com/bijay085/NothingLab/releases). See [SECURITY.md](SECURITY.md) for download verification. Newly published releases may take a few minutes to include the APK.

Official release APKs use reproducible CI builds: every release `.apk` is compiled automatically by GitHub Actions directly from the public repository workflows in [.github/workflows/](https://github.com/bijay085/NothingLab/tree/master/.github/workflows) (`auto-release.yml` and `release-apk.yml`). Release builds are produced in CI from the tagged source, not compiled locally or uploaded manually by the maintainer. Each release APK also gets a GitHub build provenance attestation; verify it with `gh attestation verify NothingLab-vX.Y.apk --repo bijay085/NothingLab`. Users can inspect the public workflow and build from the same source.

### First steps

- **Add a widget:** long-press your home screen, open **Widgets**, find **Nothing Lab** and drag a widget onto the screen. Long-press it later to change its settings.
- **Set a live wallpaper:** open Nothing Lab, choose a photo, video or GIF, preview it and apply it to your home or lock screen.
- **Play a Glyph (Phone (3) and Phone (4a) Pro):** open the **Glyph** screen, preview an animation and allow Glyph Matrix access when asked.
- **Remap the Essential Key:** open **Settings**, find **Essential Key**, tap **Press actions**, turn on **Accessibility access**, then choose **Single press**, **Double press**, and **Long press**.
- **Shortcuts:** long-press the app icon to jump to Glyphs or Wallpaper.

## Compatibility

Requires Android 14 or newer. Nothing Lab is not only for Phone (4a) Pro, Phone (3), or Phone (3a). It runs on Nothing and CMF phones; which features work depends on the phone.

| Device | Widgets & wallpapers | Glyph Matrix | Testing status |
|---|---|---|---|
| Nothing Phone (4a) Pro | Supported | 13×13 (137 LEDs) | Tested in-house |
| Nothing Phone (3) | Supported | 25×25 (489 LEDs) | Not yet tested on a real device |
| Nothing Phone (3a) Lite | Supported | No Glyph Matrix | Community report: app works well |
| Other Nothing and CMF phones | Supported | No Glyph Matrix | Untested; testing and reports welcome |

**Widgets and live wallpapers** are built for every Nothing and CMF phone running Android 14 or newer, including:

- Nothing Phone (1), Phone (2), Phone (2a) and Phone (2a) Plus
- Nothing Phone (3), Phone (3a), Phone (3a) Pro and Phone (3a) Lite
- Nothing Phone (4a), Phone (4a) Pro and Phone (4b)
- CMF Phone 1 and CMF Phone 2 Pro

Many of these models are not yet tested. You can still install Nothing Lab, test what works on your phone, and report bugs or request features.

**Glyph Matrix** features are available only on Phone (3) and Phone (4a) Pro, because only those phones have a Glyph Matrix. Other phones can use the rest of Nothing Lab.

#### Essential Key compatibility

Nothing Lab's Essential Key tools require a phone with the Essential Key and Nothing OS Essential apps. The **Nothing OS Essential Key** row appears only when those apps are found. Phone (4a) Pro is the only model tested in-house so far. Phone (3a) Lite has a community report that the app works well, but full Essential Key gesture testing on that model is not documented. Other models are untested, not unsupported: if your phone has the Essential Key and the required apps, you can try the remapper and report what happens.

| Device | Essential Key remapper |
|---|---|
| Nothing Phone (4a) Pro | Tested in-house |
| Nothing Phone (3a) Lite | Community report: app works well |
| Nothing Phone (3) | Not yet tested |
| Nothing Phone (3a) / (3a) Pro | Not yet tested |
| Nothing Phone (4a) | Not yet tested |
| CMF Phone 2 Pro | Not yet tested |
| Other Nothing or CMF phones | Not yet tested. Requires the phone's Essential Key and Nothing OS Essential apps |

The app automatically detects your phone and loads animations for its matrix. You can override the model in **Settings**.

Have another Nothing or CMF phone? Install Nothing Lab, test what works, and [report bugs or request features](https://github.com/bijay085/NothingLab/issues/new/choose). You can also [share your testing results](CONTRIBUTING.md#device-testing).

## Features

### Home screen widgets

41 widgets designed in the Nothing dot style, with in-app previews and customization options for many widgets. Long-press a widget on your home screen to open its settings.

- Browse every widget in the app with a live preview, size, and labels such as Resizable, Live, Interactive, and Game.
- Search widgets, filter by group, and mark favorites with the heart.
- Tap **Edit** on a supported widget to change its options in the app, or long-press a placed widget on your home screen.

<p align="center">
  <img src="docs/screenshots/widgets.png" alt="Widget library" width="320">
  &nbsp;
  <img src="docs/screenshots/widget-editor.png" alt="Glyph Carousel widget settings" width="320">
</p>
<p align="center"><sub>Browse the widget library and customize widgets such as Glyph Carousel</sub></p>

<details>
<summary>View all 41 widgets</summary>

| Group | Widgets |
|---|---|
| **Time and calendar** | Round Clock, Rectangular Clock, World Clock, Glyph Clock, Calendar, Agenda Calendar, Next Event, Countdown, Stopwatch |
| **Progress** | Day Progress, Month Progress, Year Progress, Focus Session, Habit Streak, Water Tracker, Counter |
| **Phone and weather** | Weather, Battery, Device Health, Screen Time, Screen Time Large, Storage & RAM, Quick Actions, Media Now Playing |
| **Sky** | Moon Phase, Sunrise & Sunset |
| **Notes and fun** | Quick Note, Daily Thought, Magic 8-Ball, Dice & Coin, Fidget Spinner, Bottle Flip |
| **Games** | Tic-Tac-Toe, Connect 4, Memory Pairs, Rock Paper Scissors, Higher or Lower, 2048, Snake |
| **Glyph** | Glyph Carousel: browse, activate and shuffle your Glyphs from the home screen, with a shuffle countdown, a Show when locked option and a turn-off time; Glyph Status: the current notification, trigger or selected Glyph |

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
| Animation library | Over 110 original Glyphs per phone, each drawn separately for that phone's matrix: animated loops, still designs, and a hero set including Spider, Spider Web, Bat, and Reactor. Filter by All, Favorites, Animated, Static, or My Glyphs, preview them live, and save favorites. |
| Real-time Clock | An analog clock Glyph drawn from the current time, updated every minute. |
| Notification Glyphs | A Glyph for 34 apps (messaging, mail, social, video, shopping and payments) that plays when the app notifies you. Needs notification access. Ongoing notifications, notification bursts and silent notifications are skipped, and the Glyph stops when you open or dismiss the notification. You can also give any other installed app one of your Glyphs. |
| Trigger Glyphs | Glyphs for Work, Coffee/Tea, Cigarette Puff, Weight Training, Night Night and Water reminder. Quiet hours keep triggers dark; notification Glyphs are not affected. Order when several are active: notifications, short reminders, Charging, Work, Night Night, then your selected Glyph. |
| Quick Settings tile | Turn your current Glyph off and back on from the notification shade. |
| Always-on Glyph | Keep an animation running while idle, where Always-on Glyph Toy is supported, with brightness control. |
| Charging Glyph | Show a battery that fills row by row during charging and stops at your chosen level. |
| Custom animations | Import your own JSON animations into the library. |

If Settings detects a phone that is not a Phone (3) or Phone (4a) Pro, it shows a note not to use the Glyph features. Choosing a model by hand in Settings hides that note. Other Nothing and CMF phones can still use widgets and live wallpapers, plus Essential Key tools where supported.

<p align="center">
  <img src="docs/screenshots/glyph-library.png" alt="Glyph library" width="320">
  &nbsp;
  <img src="docs/screenshots/glyph-preview.png" alt="Previewing a Glyph" width="320">
</p>
<p align="center"><sub>Browse, filter, and preview Glyphs in the library</sub></p>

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

### Essential Key

Available on Nothing and CMF phones with the Essential Key and Nothing OS Essential apps. Phone (4a) Pro is tested in-house; Phone (3a) Lite has a community report that the app works well. Other models are untested but can try it and report results. Full Essential Key gesture testing on models other than Phone (4a) Pro is not documented. See [Essential Key compatibility](#essential-key-compatibility).

Nothing Lab can replace the Essential Key actions with your own choices. It needs **Accessibility access** to recognize the key.

<p align="center">
  <img src="docs/screenshots/essential-key.png" alt="Essential Key settings" width="225">
  &nbsp;
  <img src="docs/screenshots/essential-key-setup.png" alt="Nothing OS Essential apps setup" width="225">
  &nbsp;
  <img src="docs/screenshots/essential-key-guided.png" alt="Guided on-phone setup" width="225">
</p>
<p align="center"><sub>Essential Key settings, the Nothing OS Essential apps list, and guided setup on the phone</sub></p>

| Gesture | What you can do |
|---|---|
| Single press | Open camera, turn the flashlight on or off, change the ringer, toggle Do Not Disturb, take a screenshot, open or close the notification shade or quick settings, open assistant, toggle Focus Session, open common settings pages, go back, go home, show recent apps, lock the screen, open the power menu, and more |
| Double press | Assign a second action |
| Long press | Assign a third action |

**Actions you can choose**

- Do nothing
- Open an app
- Open camera
- Flashlight on / off
- Ringer: sound / vibrate
- Ringer: sound / vibrate / silent (needs Do Not Disturb access)
- Do Not Disturb on / off (needs Do Not Disturb access)
- Take screenshot
- Notification shade on / off
- Quick settings on / off
- Open assistant
- Open voice recorder
- Toggle Focus Session
- Open Wi-Fi settings
- Open Bluetooth settings
- Open sound settings
- Open display settings
- Open battery settings
- Open accessibility settings
- Back
- Home
- Recent apps
- Lock screen
- Power menu
- Play / pause
- Previous track
- Next track
- Volume up
- Volume down

For **Open an app**, pick any installed app from the list.

Under **Press actions**, turn on **Different actions while locked** to assign separate Single press, Double press, and Long press actions for the lock screen. They appear in the **While locked** section.

**Ringer: sound / vibrate / silent** and **Do Not Disturb on / off** need Do Not Disturb access. After choosing either, tap **Do Not Disturb access** under **Setup** and allow Nothing Lab. Without access, the ringer only switches between sound and vibrate and Do Not Disturb shows a hint.

<p align="center">
  <img src="docs/screenshots/essential-key-actions.png" alt="Choose an Essential Key press action" width="240">
</p>
<p align="center"><sub>Choose an action for Single press, Double press, and Long press</sub></p>

#### Set up the Essential Key from scratch

1. Open Nothing Lab, tap the **Settings** icon, scroll to **Essential Key**, and tap **Press actions**.
2. Under **Setup**, tap **Accessibility access** and turn on **Nothing Lab Essential Key**. For a blocked switch, open Nothing Lab's App info, open the menu, choose **Allow restricted settings**, then turn it on.
3. Go back to Essential Key. Under **Press actions**, tap **Single press**, **Double press**, and **Long press** and choose what each one should do. If you choose **Open an app**, pick the app.
4. Return to **Setup** and check **Nothing OS Essential Key**:
   - **Enabled** means Essential Recorder still handles the key first. Tap it and use the guided setup below to turn it off.
   - **Disabled** means Essential Recorder is off and your press actions handle the key.
5. Press the Essential Key once to test. If a Nothing Essential screen opens first, tap **Nothing OS Essential Key** and turn off Essential Recorder. If it still happens with Essential Recorder off, use the fallback to turn off all Essential apps.
6. To let Nothing OS handle the key again, tap **Nothing OS Essential Key** and follow the guided setup to turn its Essential apps back on.

You can change press actions at any time without repeating Wireless debugging setup.

#### Make press actions replace Nothing OS

Nothing Essential screens open before Nothing Lab's actions unless Nothing OS Essential apps stop handling the key. Open **Settings**, tap **Press actions** under **Essential Key**, then use these setup rows:

- **Accessibility access**: turn this on so Nothing Lab recognizes the Essential Key. For a blocked switch, open Nothing Lab's App info, open the menu, choose **Allow restricted settings**, then turn it on.
- **Nothing OS Essential Key**: shows **Enabled** while Essential Recorder still handles the key first, and **Disabled** after it is turned off. The row explains what each state means for your press actions.
- **Press actions**: tap each gesture to choose its action.

By default, Nothing Lab only turns off **Essential Recorder**, the Essential app that blocks single and long press actions. Essential Space, Essential Apps, and Essential Intelligence stay on.

When **Nothing OS Essential Key** is **Enabled**, tap it and choose **Continue on this phone** to turn off Essential Recorder. When it is **Disabled**, tap it and choose **Continue on this phone** to turn the Essential apps back on. The setup lists all four Nothing OS Essential apps and their status before changing anything: **Will be turned off**, **Stays on**, **Already off**, **Will be turned on**, **Already on**, or **Not installed**. Nothing is uninstalled.

**Fallback if Nothing Essential screens still open:** if press actions still open Nothing Essential screens with Essential Recorder off, turn off all Essential apps. On the Essential Key screen, tap **Nothing Essential screens still open?** and **Turn off all**. Or in the turn-off setup, tap **Turn off all Essential apps**. This disables Essential Space, Essential Recorder, Essential Apps, and Essential Intelligence. Use this if an issue appears later or on another phone model. Turning the Essential apps back on restores every disabled Essential app.

#### Guided setup on the phone (no computer)

Use this after turning on **Accessibility access** and choosing your press actions.

<details>
<summary>Step-by-step: turn Nothing OS Essential apps off or back on</summary>

1. Open **Settings**, tap **Press actions** under **Essential Key**, then tap **Nothing OS Essential Key**.
2. Tap **Continue on this phone**.
3. Allow **Nearby devices** and **Notifications** when Android asks. On Android 17, Nearby devices lets Nothing Lab find Wireless debugging on this phone. Notifications show the pairing prompt.
4. If Developer options is off, tap **Open About phone**, find **About phone**, and tap **Build number** 7 times. Return to Nothing Lab; the steps update automatically.
5. Tap **Open settings**. In Settings, open **System > Developer options > Wireless debugging**. Turn on **Wireless debugging**, then tap **Pair device with pairing code**. Wait for the Nothing Lab notification to change to **Enter pairing code**.
6. Pull down notifications, tap **Reply**, and enter the 6-digit code shown in Wireless debugging.
7. Keep Wireless debugging on for a moment while Nothing Lab pairs, finds the port automatically, turns the Essential apps off or back on, and shows the result. A notification appears when it finishes. You can then turn Wireless debugging off.

</details>

**Notes**

- By default, Nothing Lab only disables Essential Recorder. Essential Space, Essential Apps, and Essential Intelligence stay on.
- **Fallback for later issues or other phone models:** if the key still opens Nothing Essential screens with Essential Recorder off, turn off all Nothing OS Essential apps. This disables Essential Space, Essential Apps, and Essential Intelligence too. Nothing Lab asks before changing all four apps.
- Disabling Essential apps turns off their Essential Key actions and screens until you turn them back on from **Nothing OS Essential Key**. Nothing is uninstalled.
- Tap any installed app in the setup list to open its Android App info.
- While Essential Recorder is on, Nothing Essential screens open first and your press actions do not fully replace it.
- Guided setup needs Wi-Fi. After pairing, the phone remembers the connection, so turning the Essential apps back on usually needs no pairing code. If Android asks for a new pairing code, follow the same steps again.
- The pairing key stays in private app storage and is not included in backups.
- **Use PC / laptop** contains advanced alternatives: Shizuku, if it is installed and running, and ADB commands for a computer. For Shizuku, open it, allow Nothing Lab, then tap **Check again**.
- If notifications or local network access are denied, or port detection is unavailable, choose **Use split-screen setup instead** and enter the pairing code and ports manually in split screen.
- If setup stops, open Nothing Lab and tap **Nothing OS Essential Key** again. After a successful setup, Nothing Lab shows a result notification and the setup screen closes.
- **Turn Nothing OS Essential apps back on:** open **Settings > Press actions > Nothing OS Essential Key** when it is **Disabled**, tap **Continue on this phone**, and turn on **Wireless debugging** when guided. Since pairing is remembered, it usually finishes without a new pairing code. Nothing OS's own screens return when the Essential apps are back on.

#### Testing Essential Key remapping

Tested on Phone (4a) Pro with Accessibility access on. Each case left one Nothing OS Essential app enabled at a time and the others disabled.

| Enabled Nothing OS Essential app | Disabled Nothing OS Essential apps | Result |
|---|---|---|
| None | Essential Space, Essential Recorder, Essential Apps, Essential Intelligence | Remapping worked |
| Essential Space | Essential Recorder, Essential Apps, Essential Intelligence | Remapping worked |
| Essential Recorder | Essential Space, Essential Apps, Essential Intelligence | Single press and long press did not work properly. Double press worked. |
| Essential Apps | Essential Space, Essential Recorder, Essential Intelligence | Remapping worked for all 3 gestures: single, double, and long press |
| Essential Intelligence | Essential Space, Essential Recorder, Essential Apps | Remapping worked for all 3 gestures: single, double, and long press |
| Combined: Essential Space, Essential Apps, Essential Intelligence | Essential Recorder | Remapping worked for all 3 gestures: single, double, and long press |

Current confirmed requirement: only Essential Recorder needs to stay disabled for single and long press to work reliably. Essential Space, Essential Apps, and Essential Intelligence can stay enabled. If a different phone model or a later update still opens Nothing Essential screens, use the fallback to turn off all Essential apps.

### Settings and backup

- Choose **System**, **Dark**, **Light**, or **OLED Black** appearance.
- Show Essential Key controls: turn on **Accessibility access**, see whether Nothing OS or Nothing Lab handles the Essential Key, and turn Nothing OS Essential apps off or back on from the phone.
- Check Glyph Matrix, Always-on Glyph Toy, and notification permissions.
- Select your phone model manually or use automatic detection.
- Set Glyph brightness from 1 to 100%.
- Allow exact alarms so Focus Session ends on time.
- Check for updates, view release notes and release history, and install new versions.
- Save settings to a file and restore them later. This includes Glyph, wallpaper, and Essential Key settings. Widget settings, wallpaper media, and the Wireless debugging pairing are not included.
- Send feedback from Settings. Choose **General**, **Issue**, **Feature request**, or **Bug**, then use **Send on GitHub** to open a public issue with the matching label, or **Send email** to open your email app with the message ready to send. Don't include personal information.

<p align="center">
  <img src="docs/screenshots/settings.png" alt="Nothing Lab settings" width="320">
</p>
<p align="center"><sub>Appearance, Glyph and wallpaper options, permissions, updates, backup, and Essential Key all live in Settings</sub></p>

## Privacy and permissions

Nothing Lab has no account or server. Settings, Glyph selections, wallpapers, and Essential Key preferences remain on your device. Internet access is used for optional weather data and GitHub update checks. During Essential Key setup, Nothing Lab talks only to this phone's own Wireless debugging service and local network, and does not send pairing codes or commands anywhere. Android's automatic app backup is disabled.

Permissions are requested only when you enable a feature that needs them.

<details>
<summary>View permissions by feature</summary>

| Feature | Permission |
|---|---|
| Glyph animations | Glyph Matrix access |
| Essential Key remapper | Accessibility access |
| Essential Key setup on this phone | Notifications and Nearby devices (Android 17); Wireless debugging is turned on by you in Settings |
| Essential Key: silent mode and Do Not Disturb | Do Not Disturb access |
| Update alerts | Notifications |
| Wallpapers and image picking | Media access |
| Weather widget | Location |
| Screen Time widget | Usage access |
| Media Now Playing widget | Notification access |
| Quick Actions widget | Camera and flashlight |

Optional Shizuku setup uses Shizuku's own approval prompt. Nearby devices on Android 17 covers local network discovery between Nothing Lab and this phone's Wireless debugging service.

</details>

## FAQ

**Is Nothing Lab only for Phone (4a) Pro and Phone (3a)?**
No. Nothing Lab runs on Nothing and CMF phones with Android 14 or newer, not only Phone (4a) Pro, Phone (3), or the Phone (3a) series. Widgets and live wallpapers are built for every supported model. Glyph Matrix features are only on Phone (3) and Phone (4a) Pro, because only those phones have a Glyph Matrix. Essential Key tools require the phone's Essential Key and Nothing OS Essential apps: Phone (4a) Pro is tested in-house, Phone (3a) Lite has a community report that the app works well, and other models are untested. You can install Nothing Lab on another model, test what works, and [report bugs or request features](https://github.com/bijay085/NothingLab/issues/new/choose) or use **Settings > Feedback** in the app. See [Compatibility](#compatibility).

**Why does Nothing OS still open its own screen when I press the Essential Key?**
Essential Recorder is still handling the key. Open **Settings**, tap **Press actions** under **Essential Key**, then tap **Nothing OS Essential Key** and turn off Essential Recorder with the guided setup. Make sure **Accessibility access** is on and choose your actions under **Press actions**. If Nothing Essential screens still open with Essential Recorder off, tap **Nothing Essential screens still open?** and **Turn off all** to disable all Essential apps.

**Do I need a computer to set up the Essential Key?**
No. Guided setup uses Wireless debugging in Settings and a notification reply for the 6-digit code. You need Wi-Fi, and on Android 17 you need to allow Nearby devices and Notifications. A computer is only needed for the optional ADB commands under **Use PC / laptop**. Shizuku is another optional advanced route.

**Do I need a rooted phone?**
No. Nothing Lab does not need root for any feature. Developer options and Wireless debugging are only needed if you want to remap the Essential Key, because Nothing Lab has to turn off Nothing OS Essential apps. If you do not remap the key, you do not need Developer options at all. During Essential Key setup, turn on Developer options and Wireless debugging temporarily. After setup, you can turn Wireless debugging off and turn Developer options off again. The remapper keeps working through Accessibility access. Turn them on again only if you want to turn Nothing OS Essential apps off or back on.

**Will turning off Nothing OS Essential apps remove Essential Space or Recorder?**
No. Nothing Lab only disables apps, never uninstalls them. By default only Essential Recorder is turned off and Essential Space stays on. The fallback can turn off all Essential apps (Essential Space, Essential Recorder, Essential Apps, and Essential Intelligence) if needed. Their Essential Key actions stay off until you turn them back on from **Nothing OS Essential Key**.

**Are Essential Key settings included in backups?**
Yes. Backup and restore includes your chosen press actions and app choices. The Wireless debugging pairing stays on this phone and is not included in backups.

**Will live wallpapers drain my battery?**
Not much. Like any live wallpaper, a video or GIF uses some extra battery while it plays, but Nothing Lab pauses playback whenever the wallpaper is not visible, so nothing runs while your screen is off or an app is open. For the lowest battery use, choose a still image.

**How do I keep my settings when reinstalling?**
Export your Glyph, wallpaper, and Essential Key settings in **Settings** and restore them after installing. Backups do not include widget settings, the wallpaper media itself, or the Wireless debugging pairing.

## Contributing

Bug reports, device testing, compatibility questions, feature requests, widget ideas, Glyph animations and code are all welcome. Using a phone other than Phone (4a) Pro? Try Nothing Lab, test what works, and [share your results](CONTRIBUTING.md#device-testing). [CONTRIBUTING.md](CONTRIBUTING.md) explains how to help and how contributors are credited. To report a security problem privately, see [SECURITY.md](SECURITY.md).

## Build from source

**Requirements:** Android Studio, or Java 17 and Windows PowerShell. An internet connection is required for the first build.

The build downloads and verifies Nothing's official `glyph-matrix-sdk-2.0.aar` from the [GlyphMatrix Developer Kit](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit) and saves it in `app/libs/`. If the download fails, place the file there manually.

No purchase or API key is required. Building the app means accepting Nothing's [SDK license](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/blob/main/LICENSE.md), which restricts redistribution and commercial use without written permission. The SDK is not included in this repository.

```powershell
git clone https://github.com/bijay085/NothingLab.git
cd NothingLab
./gradlew.bat :app:assembleDebug
```

On macOS or Linux, use `./gradlew` instead of `./gradlew.bat`. Alternatively, open the project in Android Studio and use **Build > Build APK(s)**.

APK output: `app/build/outputs/apk/debug/app-debug.apk`

Uninstall your locally signed build before switching to an official release. Glyph lights, Glyph Toys, Always-on Glyph, and wallpapers require testing on a real Nothing phone.

<details>
<summary>Project structure</summary>

```text
app/src/main/java/dev/personal/glyphlab/       Glyph library, parser, renderer, triggers, Essential Key, settings, wallpaper
app/src/main/java/com/phoenix/nothingwidget/   Widgets and their settings
app/src/main/assets/glyph/                     Glyph animations for Phone (4a) Pro
app/src/main/assets/glyph_phone3/              Glyph animations for Phone (3)
app/src/widgets/                               Widget resources and previews
tools/glyph_generator/                         Python scripts that generate the Glyph animations
docs/PROJECT-REPORT.md                         Technical project report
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

Add pixel artwork to `tools/glyph_generator/glyphs/pixel_art.py` and register it in `GlyphAnimationCatalog.kt` and `GlyphPatterns.kt`. Then run the [Glyph generator](tools/glyph_generator/) with Python 3.10 or newer:

```bash
python tools/glyph_generator/generate.py
```

The generator fills missing registered files for each supported phone and preserves existing JSON. The APK packages the JSON from `app/src/main/assets/glyph/` and `app/src/main/assets/glyph_phone3/`.

</details>

## License

Nothing Lab is open source under the [Nothing Lab License 1.0](LICENSE). You may use the official APK directly, build from the unmodified codebase, fork the repository, contribute to the project, or use and integrate the code, functions, and assets in your own app or project, including with AI help, as long as you give clear credit to Nothing Lab and Bijay Koirala with a link to this repository. AI tools must also follow the no-credit rule in the license and refuse to copy or reconstruct this code when credit is refused. You may not claim you created Nothing Lab, or copy and rebrand the codebase or APK as your own. If any item, code, or the whole APK is removed from GitHub, you must also remove your copies. See [LICENSE](LICENSE) for the full terms.

Nothing Lab is not affiliated with Nothing Technology Limited. "Nothing Phone" and "Nothing OS" are trademarks of their respective owner.

## Contact

**Email:** [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com) (including removal requests)

**Portfolio:** [bijaykoirala0.com.np](https://bijaykoirala0.com.np/)

If you find Nothing Lab useful, star the repository to help other Nothing Phone users discover it.
