# Version history

What changed in each Nothing Lab release. The newest version is at the top.

The version history was reset in December 2026: earlier releases were removed and numbering starts again at `0.1`. Uninstall any older version before installing a new one.

Each version has only two sections:

- **Newly Added**: new features, widgets, animations or settings.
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

Versions use the short format `MAJOR.MINOR`. There is no third number.

| Change in the release | Version change |
|---|---|
| Any release: Newly Added, Fixes, or both | Raise MINOR by 1 |
| Something users had stops working the old way: a feature is removed, a supported phone or Android version is dropped, saved settings or custom Glyph JSON files no longer load | Raise MAJOR, reset MINOR to 0 |

Also:

- Every push that builds a new APK is a release: bump the version in that same commit and write its entry under the new `## [X.Y] - date` heading. There is no `Unreleased` section; the notes are written as if the release already happened, because it does once the push lands.
- Only list what a user would notice. Not every code change belongs in this file.
- Every release raises `versionCode` in `app/build.gradle.kts` by 1, and sets `versionName` to the new version. Android will not install an update with the same or a lower `versionCode`.
- The GitHub release tag is the version with a `v` in front, and its notes match this file.
- Major version `1` is reserved for the first release considered stable for everyday use.

### Never override

- Never edit, delete or rewrite the entry of a version that is already released.
- Never reuse a version number, even if a release was deleted or had a mistake.
- Never replace the APK of a published release with a different build. If something is wrong, publish a new version.
- Anything new or fixed after a release always goes into the next version, never into an old one.

### Template for a new version

Always use `X.Y` as the placeholder version below, never a real version number. Automation reads this file to generate release notes by matching a `## [version] - date` heading; a real version number here, even inside this example, can get mistaken for a real entry.

```markdown
## [X.Y] - YYYY-MM-DD

### Newly Added
- ...

### Fixes
- ...
```

---

## [0.1] - 2026-12-11

### Newly Added
- Fresh start: this is the first release after the version history was reset. Uninstall any older version first.
- Widgets: 39 home-screen widgets in the Nothing dot style, including seven small games. Long-press a widget on the home screen to change its settings.
- Wallpapers: use your own images, videos and GIFs on the home screen and lock screen, with Fit, Fill and Smart crop. Videos and GIFs play as a live wallpaper.
- Glyph: 30 animations made by Nothing Lab, drawn separately for Phone (4a) Pro and Phone (3), with favourites and live previews. *Not tested on a real Phone (3) yet.*
- Glyph: Always-on Glyph with a brightness control, and a Charging Glyph that fills as you charge and stops at the level you choose.
- Glyph: import your own animation from a JSON file or pasted text.
- Glyph Carousel widget: step or shuffle through your Glyph animations from the home screen, optionally on a timer.
- Settings: check permissions, choose your phone model, see what's new and install updates, and back up or restore your Glyph and wallpaper settings.

### Fixes
- None.
