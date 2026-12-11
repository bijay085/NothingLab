# Project workflow rules

- Do not automatically build, compile, run, lint, or test after changes. Only do so when explicitly requested.
- Do not push, commit, or otherwise publish to GitHub unless explicitly requested.
- Do not bump versionCode or versionName unless explicitly requested, except for a push that builds a new APK: that push always bumps the version (versions are `MAJOR.MINOR` only, for example 0.6 to 0.7, never a third number; every release raises MINOR, per `VERSION.md`) and writes the matching `VERSION.md` entry directly under the new version heading in the same commit. Never use an `Unreleased` heading. Only list changes a user would notice.
- Keep changes scoped to the user's request and do not repeat actions the user has declined.
- Fast update mode: for ordinary update requests, inspect only the affected files, batch the required edits in one pass, avoid repeated full-project scans, and do not add progress narration or run verification unless it is necessary or explicitly requested.
- Release workflow: when the configured GitHub Actions release workflow is present, a push to `master` releases only when `app/build.gradle.kts` contains a version bump. It creates the matching tag, GitHub Release, and signed APK automatically.
- For a release, update both `versionCode`/`versionName` and the matching `VERSION.md` entry before pushing. Code-only pushes without a version bump must not release.

## Adding features: only real ones

Do not add a setting or feature just to fill the screen. Every addition must do something the user will actually use and that actually works. Before adding one, check:

- **Changing it must change something real.** A setting that only saves a value inside the app, while nothing the user can see, hear or feel actually changes, is fake. If the thing it claims to control lives in Android, Nothing OS or another app and our app can't change it (a system setting, notification sound, Do Not Disturb, another app's behaviour), do not add a control for it. A switch that flips and has no effect is worse than no switch.
- **Never claim success the phone doesn't confirm.** Messages like "added", "applied", "enabled" or "active" must come from the real system state (for example the wallpaper that is really set, or Notification access that is really granted), not from the app having saved a value. If the real state isn't there yet, say what is still missing.
- **It must really work.** Trace it end to end in the code, then confirm on the phone that using it changes the result. If the app can't control the thing (for example Android's own notification behaviour, sound, Do Not Disturb, or another app's settings), don't add a control that pretends to.
- **It must matter to the user.** Would a normal user open this and change it? If it's a knob nobody will touch, a "nice to have", or a bluff that exists "for show", leave it out.
- **It must not duplicate the system.** If Android or Nothing OS already provides it, don't rebuild a weaker copy.
- **Smaller is better.** One clear setting that works beats several that don't. More UI means more to maintain, test and explain.
- **When unsure, ask or skip.** Do not add it speculatively and hope it is useful. Alert length and quiet hours for notification Glyphs were added and then removed for exactly this reason.

## Performance rules for widgets and Glyphs

Before adding or changing a widget, Glyph animation, notification Glyph, or trigger, read `PERFORMANCE_GUIDE.md`. It lists the problems already fixed and how to avoid reintroducing them. The essentials:

- Widget receivers must render through `runWidgetWork(TAG) { ... }` (or `launchWidgetWork` outside receivers). Never render, read DataStore, or call `runBlocking` on the main thread. No Toasts or main-looper Handlers inside renderers.
- Never call `GlyphAnimationCatalog.load()` or `GlyphPatterns.build()` on the main thread for an uncached id; use the cached `preview()` / `cachedPreview()` for thumbnails.
- Look ids up with `find(id)` / `GlyphPatterns.entry(id)`, never `entries.first { it.id == id }` in loops.
- Keep `GlyphToyService`'s tick lean: resolve state once per tick, use the cached battery intent, no `registerReceiver(null, ...)` or repeated preference reads per frame.
- Notification apps are table-driven (`GlyphNotificationService.TARGETS` + the `"Notifications"` category in `GlyphPatterns`); don't add per-app functions or properties.
- Release builds use R8: add keep rules to `app/proguard-rules.pro` for any reflection on our own classes or `getIdentifier()`, and test the release APK.

## No third-party Glyph designs in the APK

Only our own generated designs (`gen_*.json`) ship in `assets/glyph/` and `assets/glyph_phone3/`. Never bundle or mirror other people's animation files or any site's catalog (Glyph Museum's published rules for third-party apps forbid it). A design made by someone else can only be added with that creator's written permission, with their credit shown. Users may import their own files in the app.

## Adding Glyph animations (two phones, never mixed)

The app drives two different Glyph Matrix phones. Their files, parsers and lists are kept apart; one rule decides what each phone sees: `GlyphAnimationCatalog.isAvailable(id, phone3)`. A design is shown, selected, triggered or played on a phone only if it has a file made for that phone's matrix. Never bypass it, never show or scale one phone's animation on the other.

| | Phone (4a) Pro | Phone (3) |
|---|---|---|
| JSON | `"v": 4`, **137** values per frame | `"v": 1`, **489** values per frame |
| Folder | `assets/glyph/` | `assets/glyph_phone3/` |
| Parser | `GlyphAnimationJson.parse` | `GlyphAnimationJson.parsePhone3` |
| Grid | 13×13 | 25×25 |

For every file the user gives:

1. **Check it first** (version, LEDs per frame, pixel values 0..255, frame duration 16..10000 ms). Reject anything else and say which file and why. Then compare by **content, never by name**: build a signature from every frame's pixel values and duration (ignore `meta`, whitespace and file name) and compare it with every file already in that phone's folder. The same name can be a different animation, and a different name can be the same animation. Identical content is skipped and reported, never added twice, even under another name.
2. **Copy it into the right folder** with a lowercase snake_case name. Never put a Phone (3) file in `assets/glyph/` or a 4a Pro file in `assets/glyph_phone3/`.
3. **Pick its role.**
   - A new design for one phone only: add `GlyphAnimationEntry(id, title, path, phone3Only = true)` to `GlyphAnimationCatalog.entries` (Phone (3) ids end in `_p3`) **and** `Entry(id, title, "Animations")` to `GlyphPatterns.entries`.
   - The Phone (3) version of something that already exists for the 4a Pro (a notification app or a trigger): keep the same id, add the id to `PHONE3_VARIANTS` in `GlyphAnimationCatalog`, and save the file as `glyph_phone3/<id>.json`. Do not add a second entry.
   - Several files for one notification/trigger slot (e.g. a second WhatsApp or Charging design): do not add normal entries. Add the slot id to `PHONE3_VARIANT_SETS` in `GlyphAnimationCatalog` with one `GlyphVariant` per file (first = default). The Edit dialog then shows an "Animation" picker and exactly one variant is active (`PatternStore.variantKey`).
   - A new notification app (Phone (3) only): entry with category `"Notifications"` and id `<app>_notification`, plus its package(s) in `TARGETS` (`GlyphNotificationService`). The category is the list everything else uses. Notification apps are table-driven; no per-app functions.
4. **Same name, different content: keep both.** Only after step 1 proves the content differs. The first keeps the plain title, the next ones are titled `II`, `III`, `IV`, never `(2)` and never overwritten. Same name with identical content is one animation and is skipped. Titles are compared case-insensitively, so `steam` and `Steam` clash.
5. **Credit the creator.** Our own `gen_*` designs need no credit. A design from someone else needs their written permission first, and their credit must be shown (README and in the app).
6. **Check the result**: titles in `GlyphAnimationCatalog` and `GlyphPatterns` match, ids are unique, no id was added to one list and forgotten in the other, the IDE shows no errors in the touched files. Do not build or run unless asked.
7. **Report plainly**: how many files were added, which were skipped or rejected and why, which are notifications/triggers/normal. Say what was *not* tested (anything on a real Phone (3) is untested unless the user confirms it).

If a file does not fit any role, or a trigger or notification has no matching file for a phone, do not invent one: it stays hidden on that phone.

## Releases and VERSION.md

- Releasing is automatic: pushing a commit to `master` that changes `versionName` in `app/build.gradle.kts` makes `.github/workflows/auto-release.yml` create the matching tag and GitHub Release on its own, which then builds and attaches the signed APK. Do not manually create tags or GitHub Releases, and do not re-run the release workflow for a version that already has a tag.
- A release is final: once a version is tagged and released, never edit its entry in VERSION.md, never reuse its version number, and never replace its APK. New work always goes into the next version.
- In `VERSION.md`'s `### Template for a new version` section, the example must always use `X.Y` as the placeholder version, never a real version number. Automation extracts release notes by matching a `## [version] - date` heading; a real version number anywhere in that example, even inside a code block, gets mistaken for a real entry and breaks the release notes. This has already caused a bug once; do not reintroduce it.

## Secrets and the signing keystore

- Never print, log, or commit the contents or values of the `NOTHINGLAB_KEYSTORE_BASE64`, `NOTHINGLAB_KEYSTORE_PASSWORD`, `NOTHINGLAB_KEY_ALIAS`, or `NOTHINGLAB_KEY_PASSWORD` secrets, or the raw keystore file. If a signing secret needs to change, generate or update it and store it as a GitHub Actions secret directly; don't paste secret values into chat, commits, issues, or any file in the repo.
- Never commit `app/libs/glyph-matrix-sdk-2.0.aar` or any other copy of the Glyph Matrix SDK to the repo. Its license does not allow redistribution; the build downloads and checksum-verifies it automatically instead (see `app/build.gradle.kts`).

## Before changing VERSION.md or the release workflows

- Before committing a change to `VERSION.md` or `.github/workflows/auto-release.yml`, simulate the release-notes extraction regex against the current file content and confirm it matches exactly one real entry for the version being released. Don't assume a prose or table example is safe just because it isn't a `##` heading — check.
- A version bump (`versionName`/`versionCode` in `app/build.gradle.kts`) and its matching `VERSION.md` entry must land in the same commit, or the entry must already exist on master before the version-bump commit is pushed. The auto-release workflow fires the moment `versionName` changes; if VERSION.md has no matching `## [version] - date` entry yet, the release notes fall back to a bare "Release <version>" with no changelog.
