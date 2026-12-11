# Version history

What changed in each Nothing Lab release. The newest version is at the top.

Each version has only two sections:

- **Newly Added**: new features, widgets, animations, triggers or settings.
- **Fixes**: bugs fixed in something that was already in an earlier release.

## Rules

### What counts as Newly Added and what counts as a Fix

1. A **Fix** is only a bug fix in something that users already had in a published release.
2. Work on a new feature counts as **one Newly Added item**, including every bug found and fixed while building and testing it before release. Those bugs are not listed under Fixes.
   - Example: we add a Battery widget, test it, find that it shows the wrong percentage, and fix that before release. The changelog has one line under Newly Added: "Battery widget". Nothing goes under Fixes.
3. If a released feature gets a bug, the fix goes under **Fixes** in the next version.
4. Write one line per item, in plain words a user understands. Say what changed for the user, not how the code changed.
5. If a section has nothing in it, write `None.`

### When to change the version number

Versions use the format `MAJOR.MINOR.PATCH`, for example `0.3.0`.

| Change in the release | Version change | Example |
|---|---|---|
| Only Fixes | Raise PATCH | `0.3.0` to `0.3.1` |
| At least one Newly Added item (Fixes allowed too) | Raise MINOR, reset PATCH to 0 | `0.3.1` to `0.4.0` |
| Something users had stops working the old way: a feature is removed, a supported phone or Android version is dropped, saved settings or custom Glyph JSON files no longer load | Raise MAJOR, reset MINOR and PATCH to 0 | `0.9.2` to `1.0.0` |

Also:

- Every push that builds a new APK is a release: bump the version in that same commit and write its entry under the new `## [X.Y.Z] - date` heading. There is no `Unreleased` section; the notes are written as if the release already happened, because it does once the push lands.
- Only list what a user would notice. Not every code change belongs in this file.
- Every release raises `versionCode` in `app/build.gradle.kts` by 1, and sets `versionName` to the new version. Android will not install an update with the same or a lower `versionCode`.
- The GitHub release tag is the version with a `v` in front, for example `v0.4.0`, and its notes match this file.
- `1.0.0` is reserved for the first release considered stable for everyday use.

### Never override

- Never edit, delete or rewrite the entry of a version that is already released. History stays exactly as it was published.
- Never reuse a version number, even if a release was deleted or had a mistake.
- Never replace the APK of a published release with a different build. If something is wrong, publish a new version.
- Anything new or fixed after a release always goes into the next version, never into an old one.

### Template for a new version

Always use `X.Y.Z` as the placeholder version below, never a real version number. Automation reads this file to generate release notes by matching a `## [version] - date` heading; a real version number here, even inside this example, can get mistaken for a real entry.

```markdown
## [X.Y.Z] - YYYY-MM-DD

### Newly Added
- ...

### Fixes
- ...
```

---

## [0.6.1] - 2026-12-11

### Fixes
- Settings: clearer layout, with purple section headings, outlined Open/Check buttons and a filled Done button.
- Glyph: the selected Glyph comes back on its own within a minute if the system blanked the matrix, instead of staying dark until the charger was plugged in.

---

## [0.6.0] - 2026-12-11

### Newly Added
- Widgets: Month Progress, showing the month as a dot calendar with percent done and days left.
- Widgets: Battery, World Clock, Moon Phase, Sunrise & Sunset, Counter, Quick Note, Stopwatch, Dice & Coin, Next Event and Storage & RAM.
- Glyph Matrix: scheduled triggers (Coffee, Work, Cigarette Puff, Weight Training, Night Night) can be limited to chosen days of the week.
- Glyph Matrix: Anchor 4a, Signal, House, Mercedes, Home, Threads, Batman 2, Deepseek Whale, Claude Code, Snail, Fox, Paw and Among Us designs.
- Widgets: Glyph Clock, Glyph Carousel (step through your Glyphs from the home screen and pick which ones it uses), Habit Streak, Water Tracker, Countdown, Daily Thought, Magic 8-Ball and Day Progress.
- A notification tells you when a new version of the app is available.
- Widget list: an Edit button on widgets you can customize, and customize screens now have Apply new, Reset to default and Add to home screen.
- Refreshed design: true-black dark theme and paper-white light theme, sharper corners, crisp monochrome buttons and tabs, cleaner labels, and Glyph previews that show the real 137-LED circular matrix with lit LEDs glowing like the phone.

### Fixes
- The app is much smaller: the download is about 6 MB instead of about 25 MB. The release build now strips unused code and resources, and animation files that can't work on Phone (4a) Pro were removed.
- Always-on Glyph uses less battery while animations, rotation, notifications or the charging animation are showing.
- Glyph library scrolls more smoothly, and thumbnails you have already seen appear instantly.
- Selecting, previewing and switching Glyph designs, and moving the brightness slider, respond faster.
- Widgets no longer briefly freeze the home screen when they load after a restart or after the app has been idle.
- Widget taps (Focus Session, page switching, flashlight, Bottle Flip, Fidget Spinner) respond faster, and Bottle Flip / Fidget Spinner can no longer get stuck and ignore taps.
- Photo wallpapers use much less memory, so other apps are less likely to be closed in the background.
- Smaller app download and slightly faster startup.
- Screen Time, Screen Time Large and Device Health widgets no longer wake the phone every minute while the screen is off; they refresh as soon as you turn the screen on.
- Weather widget no longer re-downloads weather every time the app is opened or the home screen reloads, waits for an internet connection instead of retrying offline, and never uses GPS for background refreshes.
- Notification Glyphs now show while the Charging Glyph is active; before, they were hidden for as long as the phone was charging.
- Always-on Glyph checks scheduled triggers once every few seconds instead of on every animation frame.
- Always-on Glyph wakes only when the image actually changes, instead of checking every second or every 40 ms. Static (single-frame) designs now sleep until the next minute instead of waking about 25 times a second.
- Video and GIF wallpapers pause behind open apps and when the screen is off (video sound keeps playing if "sound while locked" is on).
- Downloaded update files are deleted automatically instead of piling up in storage.
- Choosing a new wallpaper removes the old wallpaper video left over from earlier versions, and a failed copy can no longer break the current wallpaper.
- Imported custom animations no longer slow down every settings change and notification, and re-importing one while it's selected now updates the Always-on Glyph immediately.
- Each new message triggers the notification Glyph once instead of twice, and background notifications such as "Checking for new messages" no longer trigger it.
- App icon uses much less memory.

---

## [0.5.0] - 2026-12-08

### Newly Added
- Wallpaper preview with live video playback, phone-ratio preview sizing, Fit, Fill, Smart crop, and compact mode.
- Wallpaper playback settings for lock-screen behavior and sound.
- Glyph favorites and alphabetical sorting for Glyphs and Widgets.
- Settings update checker with direct APK installation.

### Fixes
- Simplified Glyph and Wallpaper library layouts and removed duplicate labels.

---

## [0.4.0] - 2026-12-08

`versionCode` 5.

### Newly Added
- Glyph Matrix: Cat Remix, Pokéball, Racing Heart, Plasma, Wave, Radiation Spin, Neko, Minecraft Heart, Glow Beacon, Nothing, Bulb, Glyph Beat, Heart Beat, Little Bat, PCB Pulse, and Toad Mario Bros animations.
- Glyph Matrix: Night Night time trigger with configurable time windows, disabled by default.
- Glyph Matrix: Work trigger renamed to Work time.
- Glyph Matrix: notification and trigger summaries with bulk activate/deactivate controls.

### Fixes
- Charging Glyph: show the correct battery rows, blink only the row currently filling, clear immediately when unplugged, and stop the charging override at the configured limit.
- Glyph Matrix: notification and trigger overrides now return to the selected Glyph after the temporary event ends.

---

## [0.3.0] - 2026-12-08

Initial public release. `versionCode` 3.

### Newly Added
- Glyph Matrix: 137-LED Glyph animation support.
- Glyph Matrix: categorized animation library with live previews.
- Glyph Matrix: custom JSON animation import.
- Glyph Matrix: brightness and rotation controls.
- Glyph Matrix: app-specific notification animations.
- Glyph Matrix: scheduled and charging-based Glyph triggers.
- Widgets: round and rectangular clocks.
- Widgets: calendar and agenda.
- Widgets: weather.
- Widgets: Screen Time.
- Widgets: Device Health.
- Widgets: Quick Actions.
- Widgets: Year Progress.
- Widgets: Focus Session.
- Widgets: Fidget Spinner.
- Widgets: Bottle Flip.
- Widgets: customizable styles and transparent backgrounds where supported.
- Wallpapers: image, video and GIF wallpapers.
- Wallpapers: smart cropping and resizing.
- Wallpapers: live wallpaper playback.

### Fixes
None.
