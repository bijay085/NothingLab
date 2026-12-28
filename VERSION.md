# Version history

The latest Nothing Lab release is listed first.

The version history was reset in December 2026. Earlier releases were removed, and numbering restarted at `0.1`. Uninstall any version from before the reset before installing the latest release.

## Release and changelog rules

### Changelog format

Every release has exactly two sections:

- **Newly Added:** New features, widgets, Glyph animations, or settings.
- **Fixes:** Bugs fixed in features that were available in a previous published release.

List each user-visible change once, in plain language. Fixes made while developing an unreleased feature belong to that feature's Newly Added entry, not under Fixes. Do not list internal code changes or development-only bugs.

If a section has no entries, write `- None.`

### Version numbering

Versions use `MAJOR.MINOR`, without a third number.

| Release type | Version change |
|---|---|
| Regular release with new features, fixes, or both | Increase MINOR by 1 |
| Breaking release that removes existing functionality, drops device or Android support, or breaks compatibility with saved settings or imported Glyph files | Increase MAJOR by 1 and reset MINOR to 0 |

Major version `1` is reserved for the first release considered stable for everyday use. If a breaking change is required before that milestone, the maintainer must resolve the versioning decision before releasing.

### Release workflow

- Every push that builds and publishes a new APK must include a version bump and its matching changelog entry.
- Increase `versionCode` by 1 and set `versionName` to the new version in `app/build.gradle.kts`.
- Add the new version entry at the top of the release history in this file, in the same commit as the version bump.
- The GitHub release workflow creates the matching `vX.Y` tag, release notes, and APK. Do not create them manually.
- Code-only pushes without a version bump must not create a release.
- Do not use an `Unreleased` heading.

### Published releases

- Never edit, delete, or rewrite an entry for an already published release.
- Never reuse a version number within the current version history, even if its release was deleted.
- Never replace an APK after publication. Publish a new version to correct a problem.
- All subsequent changes belong to the next release.

### Template for a new version

Always use `X.Y` in this template, never a real version number. Release automation extracts notes by matching a `## [version] - date` heading. A real version number in the template can cause incorrect release notes.

```markdown
## [X.Y] - YYYY-MM-DD

### Newly Added
- ...

### Fixes
- ...
```

---

## [0.7] - 2026-12-28

### Newly Added
- More Essential Key actions: previous track, volume up and down, ringer sound / vibrate / silent, Do Not Disturb on / off, notification shade and quick settings on / off, open assistant, open voice recorder, and shortcuts to Wi-Fi, Bluetooth, sound, display, battery, and accessibility settings. Silent ringer mode and Do Not Disturb need Do Not Disturb access in Setup.
- Lock screen shortcuts for the Essential Key: separate Single press, Double press, and Long press actions while the phone is locked.
- Essential Key setup: turns off only Essential Recorder by default and keeps Essential Space, Essential Apps, and Essential Intelligence on. A fallback can turn off all Nothing OS Essential apps if Nothing Essential screens still open.
- Guided Essential Key setup: clear steps and progress, the result stays on the same page, and one notification that alerts only when you need to act. Already-paired setup runs quietly.
- Send feedback by email from Settings, alongside the GitHub issue option.
- Refined labels with consistent sentence case across the app, widgets, and Glyphs.

### Fixes
- None.

## [0.6] - 2026-12-27

### Newly Added
- Essential Key remapper: choose an action for single press, double press, and long press, including camera, flashlight, screenshot, ringer, navigation, media controls, and opening an app. Enable Accessibility access in Essential Key settings to use it.
- Turn Nothing OS key apps off or back on from the phone with a guided Wireless debugging setup. Pairing uses a notification reply, ports are detected automatically, and no computer is needed. Shizuku and ADB options are available under other setup options.
- Essential Key actions and app choices are included in settings backup and restore.

### Fixes
- None.

## [0.5] - 2026-12-25

### Newly Added
- Glyph Quick Settings tile to turn your current Glyph off and back on.
- Notification Glyphs for any installed app, with the Glyph you choose.
- Quiet hours for trigger Glyphs. Notification Glyphs are not affected.
- Glyph Carousel: auto-shuffle countdown, a Show when locked option, a Favorites only button, and a time to turn itself off.
- Long-press the app icon to jump to Glyphs or Wallpaper.
- Release history screen in Settings.
- Glyph brightness slider in Settings (1 to 100%) to control how bright the rear Glyph lights up.
- Exact completion alarm permission control for Focus Session in Settings, so a session ends on time while the phone is asleep.
- Five Glyphs now available on Phone (3): Paper Plane, Windmill, Pixel Portal, Morse Signal, and Neon Sign.

### Fixes
- Glyph Carousel now changes and animates the rear Glyph, deactivates and saves correctly, and no longer opens the app when you tap an empty part of it.
- Glyph Carousel now tells you when Glyph Interface or the Always-on Glyph Toy is off and opens that setting.
- Notification Glyphs now come before trigger Glyphs, and both override your selected Glyph.
- Charging trigger now asks for a battery percentage from 1 to 100 instead of silently saving 100 when the field is empty.
- Opening Settings no longer makes an unnecessary update check every time; the Check for updates button still forces a fresh check.
- Glyph library and wallpaper loading are faster and use less memory.
- Glyph auto-shuffle no longer wakes the phone while the screen is off.
- Wallpaper files over 256 MB and unreadable files now show a clear message instead of a technical error.
- Widget setup screens now follow the app's theme.
- The Charging trigger now comes back after Nothing OS's own charging animation, and Work and Night Night no longer hide it.
- Work hours no longer hide shorter reminders set inside them.
- Trigger cards with several schedule labels no longer stretch.

## [0.4] - 2026-12-17

### Newly Added
- Four appearance options in Settings: System, Dark, Light, and OLED Black, with a full-screen Settings screen.
- Transparent background option for customizable widgets.
- Six new original Glyph animations for both phones: Kite, Fireflies, Snail, Compass, Potion, and Flamingo.
- Refined interface with compact cards, Space Grotesk headings and buttons, haptic feedback, tab transitions, Undo snackbars for favorites and Glyph activation, and accessibility improvements.
- Three new Glyph animations for both phones: Aurora, Constellation, and Meteor Shower.
- A reusable Reminder trigger with configurable schedule windows.
- Notification Glyphs for GitHub and Google Meet.
- Glyph Status widget showing the active notification, trigger, or selected Glyph.
- Media Now Playing widget with play and pause controls when Notification Access is enabled.

### Fixes
- Switching themes now applies immediately without lag, with a smooth sun/moon toggle animation.
- Activating a normal Glyph now shows it on the rear Glyph immediately without a duplicate system message.
- Long-pressing a row without an edit action no longer performs its normal tap action.

## [0.3] - 2026-12-12

### Newly Added
- Three new original Glyphs for both phones: Jellyfish, Lighthouse and Night Train.
- Send feedback from Settings.
- Long-press a widget or Glyph to edit it, or a wallpaper to preview it.

### Fixes
- Bottle Flip "No border" style now uses the slim bottle.

## [0.2] - 2026-12-12

### Newly Added
- Over 90 new original Glyphs for both phones: animated loops, still designs, and a hero set (Spider, Spider Web, Bat, Reactor).
- A real-time Clock Glyph that shows the current time.
- Notification Glyphs for 34 apps and trigger Glyphs (Work, Coffee/Tea, Cigarette Puff, Weight Training, Night Night, Water reminder). Notification access is required.
- Animated and Static filters in the Glyph library.
- A note in Settings warns when the phone is not a Phone (3) or Phone (4a) Pro and has no Glyph Matrix.

### Fixes
- Dark theme is lighter and easier to read, with clearer cards, borders, and text.
- Fire and Fireworks Glyphs redrawn so they look like real fire and fireworks.
- Charging Glyph now shows the real battery level instead of always looking full.
- In-app update shows download progress (MB and percent), with Cancel and Retry, and says clearly when a download stops.
- Update notifications now arrive within a few hours of a new release instead of up to half a day.

## [0.1] - 2026-12-11

### Newly Added
- 39 home screen widgets in the Nothing dot style, including seven games, with customization options.
- Custom image, video, and GIF wallpapers for the home screen and lock screen, with Fit, Fill, and Smart crop options.
- Original Glyph animations for Phone (4a) Pro and Phone (3), with live previews and favorites. Phone (3) support has not yet been tested on a real device.
- Import custom Glyph animations from a JSON file or pasted JSON text.
- Glyph Carousel widget for switching or shuffling animations from the home screen, with an optional timer.
- Settings for permissions, phone model selection, app updates, and Glyph and wallpaper backups.

### Fixes
- None.
