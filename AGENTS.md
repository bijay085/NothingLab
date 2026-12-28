# Nothing Lab project workflow rules

## 1. Scope and execution

- Change only what the user requests and its necessary dependencies. Do not repeat declined actions.
- For ordinary updates, inspect only affected files, batch edits in one pass, and avoid repeated project-wide scans or unnecessary progress narration.
- Do not automatically build, compile, run, lint, or test after changes. Perform these actions only when explicitly requested. Necessary source inspection and consistency checks are allowed.
- Do not commit, push, deploy, publish, or delete releases unless explicitly authorized.
- Do not bump `versionCode` or `versionName` unless requested or an authorized push is intended to release a new APK. Follow the release rules below.
- Report material changes, blockers, and what was not verified. Do not claim that code works on a device without actual device verification.

## 2. Feature and UI requirements

Every feature or setting must serve a real user need and produce a real result.

- Verify that Android, Nothing OS, and the applicable SDK allow the requested behavior before implementing it. Do not expose controls for system settings, notification behavior, sound, Do Not Disturb, or another app if Nothing Lab cannot actually control them.
- Trace the implementation end to end. A saved preference alone does not prove that a feature works.
- Show success states such as "added", "applied", "enabled", or "active" only when supported by the actual state. Explain missing permissions or other blockers instead of reporting false success.
- Do not duplicate existing system functionality with a weaker implementation or add speculative settings just to fill the interface.
- Keep the UI simple. Prefer one useful, working control over multiple unnecessary ones.
- If device testing is needed, perform it only when requested and report any unverified behavior.
- Do not restore previously removed controls, including alert length and quiet hours for notification Glyphs.
- Split screen is a removed Essential Key press action because it did not work reliably. Do not add it back to the press-action picker or suggest it as a press action.
- This restriction does not apply to split screen used during pairing setup. Keep the existing manual split-screen pairing option visible without requiring automatic pairing to fail first. Disable it while pairing or applying changes is in progress and after setup succeeds.

## 3. Glyph content and contributions

### Removed content

Previously removed Glyph animations and affected trigger and notification features are permanently removed, not temporarily disabled. Do not restore, recreate, rebundle, or recover the removed content from old releases, Git history, external catalogs, or backups.

New, original Glyph animations will be introduced gradually by the maintainer or community creators. Do not reintroduce removed features as part of routine animation additions. Always-on Glyph and Charging Glyph must not be added back as features without explicit authorization.

Nothing Lab's own generated designs the maintainer removed after testing must not be made again, including under a new name: Heartbeat, Rising Bubbles, Digital Rain (Rain stays), the turning Clock (replaced by the real-time Clock), Loading Bar, Metronome, Pie Timer, Sound Waves, Stopwatch, Battery Loader and every battery Glyph, and the still Arrow Up, Bell, Book, Diamond, Ghost, Leaf, Light Bulb, Location Pin, Magnifier, Mug, Music Note, Power, Skull, Trophy and Wink, the animated Arrow Bounce, the Hero Shield, Hero Mask, Mjolnir hammer, Unlock Pulse, Dragon, Eclipse, Fish, Ringed Planet, Wizard, Astronaut, Caped Hero, and Hot Air Balloon. Add any newly removed design to this list.

Older versions are being retired. Users should uninstall older versions and install the latest release. Removal of old GitHub releases must be explicitly authorized; do not delete releases, tags, or history automatically.

### Accepted contributions and credits

- Accept original Nothing Lab designs and original community contributions with documented permission to include and distribute them. Review any applicable license and attribution requirements before bundling a file.
- Never scrape, mirror, copy, or redistribute another creator's designs or a website's catalog without authorization. Respect the source's published terms, including restrictions on third-party apps.
- Users may import their own permitted animation files.
- Preserve contributor names or usernames, requested attribution, and supplied website, profile, or project links.
- Record accepted contributions and credits on GitHub. Centralize in-app attribution in a dedicated **Credits** section when implemented. Do not add individual credit labels to every Glyph card or animation.
- Do not strip original authorship metadata. Maintainer-generated designs (`gen_*.json`, `*_notification.json`, `*_trigger.json`) do not require separate contributor attribution.
- If the required attribution cannot be provided within the agreed design, do not include the content until the creator agrees to an alternative.

### External Glyph website integrations

Consider integrations only when the website owner agrees and the following requirements are met:

- Official, documented, stable HTTPS endpoints or direct links provide compatible Glyph files with permission to use them.
- Nothing Lab is featured on the partner website as a supported app for its Glyph content.
- The user can browse or import content without unnecessary steps, complicated setup, or a burdensome workflow.
- Validate downloaded files before parsing or importing them. Enforce supported formats, size limits, and device compatibility. Do not trust external content or bundle a remote catalog without permission.

Verify feasibility, security, content permissions, and the partner's agreement before implementing an integration. Do not invent endpoints or claim a partnership that has not been confirmed. If the requirements cannot be met, do not implement it.

## 4. Adding Glyph animations

### Suggestions and quality

- Before suggesting a new Glyph, check the removed-content list, existing catalog, device formats, and implementation feasibility. Suggest only concepts that can be made as complete, original, visually coherent, valid animations for the supported matrices.
- Do not present weak placeholders, duplicates, or ideas that cannot be implemented cleanly as ready additions. If visual quality or feasibility is uncertain, state that clearly before suggesting the design.

### Device compatibility

Keep both phone formats separate. `GlyphAnimationCatalog.isAvailable(id, phone3)` determines availability. Never bypass this check or show, select, play, or scale an animation intended for the other phone's matrix.

| Requirement | Phone (4a) Pro | Phone (3) |
|---|---|---|
| JSON version | `"v": 4` | `"v": 1` |
| Values per frame | 137 | 489 |
| Matrix | 13×13 | 25×25 |
| Asset folder | `assets/glyph/` | `assets/glyph_phone3/` |
| Parser | `GlyphAnimationJson.parse` | `GlyphAnimationJson.parsePhone3` |

### Adding files

1. **Check permission and provenance.** Apply the content and contribution rules in section 3 before copying any file. Do not re-add permanently removed designs.
2. **Validate the file.** Check version, matrix, nonempty frames, exact LED count, integer brightness values from 0 to 255, frame duration from 16 to 10000 ms (default 40 ms if omitted), and the 2 MB import limit. Reject invalid files and report the reason.
3. **Check duplicates by content.** Build a signature from every frame's pixel values and effective duration. Ignore metadata, filenames, and whitespace. Compare against existing files in the corresponding phone's folder. Skip identical content regardless of filename.
4. **Save to the correct folder.** Use lowercase snake_case filenames. Never overwrite a different animation or mix the two phone formats.
5. **Register the animation.** Inspect the current catalog implementation before editing. For a normal animation, register matching entries in `GlyphAnimationCatalog.entries` and `GlyphPatterns.entries` with category `"Animations"`. Use the appropriate device flag (`phone3Only = true` for Phone (3)-only entries) and the existing `_p3` suffix convention for Phone (3)-only IDs. Do not create notification or trigger slots merely because an animation file is available.
6. **Resolve title conflicts.** Compare titles case-insensitively. If content differs but titles match, retain both and use `II`, `III`, `IV`, etc. for subsequent titles. Never overwrite existing designs or use `(2)` suffixes.
7. **Record credits.** Follow section 3. Do not alter the animation UI to display individual credits.
8. **Check consistency.** Ensure unique IDs, matching titles, correct paths, valid device availability, and entries in both catalogs. Inspect affected files for errors. Do not build or run unless requested.
9. **Report results.** State how many animations were added, skipped, or rejected and why. State the supported phone and any unverified behavior. Phone (3) remains untested on a real device unless confirmed by the user.

If there is no valid animation for a phone, leave it unavailable on that phone. Do not invent a fallback or revive removed trigger or notification functionality.

## 5. Performance requirements

Read `PERFORMANCE_GUIDE.md` before changing widgets, Glyph animations, or related rendering code. Preserve the fixes documented there.

### Widgets

- Use `runWidgetWork(TAG) { ... }` in widget receivers and `launchWidgetWork` outside receivers.
- Never render widgets, read DataStore, or call `runBlocking` on the main thread.
- Do not use Toasts or main-looper Handlers inside renderers.

### Glyphs

- Never call `GlyphAnimationCatalog.load()` or `GlyphPatterns.build()` on the main thread for uncached IDs. Use cached `preview()` or `cachedPreview()` for thumbnails.
- Use `find(id)` or `GlyphPatterns.entry(id)` for lookups instead of repeatedly scanning `entries` in loops.
- Keep `GlyphToyService` ticks lean where the service remains applicable. Resolve state once per tick, avoid repeated preference reads, and do not call `registerReceiver(null, ...)` per frame. Use cached battery state if needed by existing supported code.
- Do not restore removed functionality to satisfy a legacy performance rule.

### Release builds

Release builds use R8. Add appropriate keep rules in `app/proguard-rules.pro` for reflection on project classes or `getIdentifier()` usage. Release APK testing is required to verify affected behavior, but must not be run automatically without authorization.

## 6. Releases and versioning

### Release behavior

- The configured `.github/workflows/auto-release.yml` automatically creates the matching tag, GitHub Release, and signed APK when a version bump is pushed to `master` in `app/build.gradle.kts`.
- Code-only pushes without a version bump must not release a new APK.
- Do not manually create tags or GitHub Releases or rerun a release for an already-tagged version.
- Once a version is released, do not edit its historical `VERSION.md` entry, reuse its version number, or replace its APK. New work belongs in the next version. Explicitly authorized retirement of older releases does not permit version reuse or APK replacement.

### Preparing an authorized release

1. Use `MAJOR.MINOR` only, such as `0.6` to `0.7`. Every release increments MINOR under the current `VERSION.md` rules. Never add a third component.
2. Update both `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Add the matching `## [version] - date` entry to `VERSION.md`. Include only user-visible changes. Never create an `Unreleased` heading.
4. Before committing any changes to `VERSION.md` or `.github/workflows/auto-release.yml`, simulate the actual release-notes extraction regex against the current content. Confirm that it matches exactly one real entry for the version being released.
5. Keep the version bump and matching changelog entry in the same commit, unless the matching entry already exists on `master`. The workflow runs as soon as `versionName` changes; a missing entry causes the release notes to fall back to a bare release title.
6. Commit and push only with explicit authorization.

The `### Template for a new version` section in `VERSION.md` must always use `X.Y` as its placeholder. A real version number in an example, including inside a code block, can be mistaken for a real changelog entry by release automation. Never rely on formatting alone to prevent this.

## 7. Secrets and SDK licensing

- Never print, log, commit, or expose the raw signing keystore or values of `NOTHINGLAB_KEYSTORE_BASE64`, `NOTHINGLAB_KEYSTORE_PASSWORD`, `NOTHINGLAB_KEY_ALIAS`, or `NOTHINGLAB_KEY_PASSWORD`.
- If a signing secret must change, generate or update it securely and store it directly in GitHub Actions secrets. Never paste secret values into chat, source files, commits, or issues.
- Never commit `app/libs/glyph-matrix-sdk-2.0.aar` or any other copy of the Glyph Matrix SDK. Its license restricts redistribution. The build downloads and checksum-verifies the official SDK through `app/build.gradle.kts`.
