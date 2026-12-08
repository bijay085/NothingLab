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

- Only change the version when you publish a release. Changes waiting on `master` go under an `Unreleased` heading until then.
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
