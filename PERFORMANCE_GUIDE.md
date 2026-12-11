# Performance guide: building widgets and Glyphs

Read this before adding or changing a widget, a Glyph animation, a notification Glyph or a trigger.
It lists the performance problems that were found and fixed in this codebase, so they are not
reintroduced, and the rules to follow when adding new things.

---

## Problems that were found and fixed

| # | Problem | Where | What it caused |
|---|---|---|---|
| 1 | The Always-on Glyph loop re-read about 20 preferences, made 2–3 battery IPC calls and recomputed the override twice on **every frame** (every 40–50 ms). | `GlyphToyService` | Constant CPU wake-ups and battery drain while an animation or rotation was showing. |
| 2 | A 13-branch fallback `when` checked every notification again after `activeNotificationId()` had already done it (dead code), in two places. | `GlyphToyService` | Extra work every frame; hard to maintain. |
| 3 | The rotating custom pattern was decoded from preferences 20 times a second. | `GlyphToyService` / `PatternStore.current()` | Wasted CPU during rotation. |
| 4 | Each notification app had its own copy-pasted trigger, "is active" and "enabled" functions (13 × 3), plus long `key == A \|\| key == B \|\| ...` chains. | `PatternStore`, `GlyphToyService`, `NothingLabActivity`, `WhatsAppNotificationService` | Slow lookups, and every new app needed edits in 5+ places. |
| 5 | `GlyphAnimationCatalog.load()` re-read and re-parsed the JSON asset on **every call**: every thumbnail, preview and selection change. | `GlyphAnimationCatalog` | Main-thread stalls, e.g. while dragging the brightness slider, because `currentPattern()` is called during composition. |
| 6 | Library cards loaded **all frames** of an animation just to show one thumbnail and a frame count. While loading, they fell back to `GlyphPatterns.build()`, which parsed the asset **on the main thread**. | `GlyphLibraryScreen` | Janky scrolling in the Glyph library. |
| 7 | Looking up an animation or pattern by id scanned the whole list (`firstOrNull { it.id == id }`), several times per frame. | `GlyphAnimationCatalog.find`, `GlyphPatterns` | Unnecessary O(n) work in hot loops. |
| 8 | Finding the current animation frame walked all frames on every tick. | `GlyphAnimationPlayer.frameAt` | O(n) per frame; now a binary search over precomputed frame end times. |
| 9 | Photo wallpapers were decoded at full camera resolution on the main thread (a 12 MP photo is about 48 MB). | `VideoWallpaperService` | High memory use, and other apps killed in the background. |
| 10 | Widgets rendered inside `AppWidgetProvider` callbacks on the **main thread**, with `runBlocking` DataStore reads. | All widget receivers | Home-screen jank and ANR risk on cold starts. |
| 11 | Bottle Flip / Fidget Spinner read settings and drew the first frame on the main thread. | Their receivers | Slower tap response. |
| 12 | Release builds had no R8 shrinking. | `app/build.gradle.kts` | Bigger APK and slower startup. |
| 13 | Screen Time used a **wake-up** alarm every 60 s **plus** a self-rescheduling 60 s WorkManager chain; Screen Time Large and Device Health used wake-up alarms every 60 s. | Their receivers, `ScreenTimeRefreshWorker` | The phone was woken up to 3+ times a minute with the screen off. |
| 14 | Weather re-fetched (network + location fix) on every widget update and every app open, retried while offline, and background refreshes could fall back to GPS for up to 15 s. | `WeatherWidgetReceiver`, `WeatherRefreshWorker`, `WeatherRepository`, `NothingLabActivity` | Radio and GPS battery drain. |
| 15 | The Always-on Glyph checked every second even for a static design, polled at a fixed 40 ms instead of the real frame timing, and re-sent identical frames. | `GlyphToyService` | Constant wake-ups and IPC while on AOD. |
| 16 | "Keep running when locked" also kept video/GIF wallpapers decoding behind open apps and with the screen off. | `VideoWallpaperService` | GPU/decoder drain while nobody could see it. |
| 17 | The imported custom animation JSON (often hundreds of KB) was stored in SharedPreferences. | `PatternStore` | The whole prefs file, JSON included, was rewritten to disk on **every** notification, toggle and trigger, and kept in memory. |
| 18 | Downloaded update APKs (10–20 MB each) were never deleted. | `NothingLabActivity.installAvailableUpdate` | Storage grew with every in-app update. |
| 19 | The legacy `wallpaper_video.mp4` was kept forever after a newer wallpaper was chosen; new wallpapers were copied straight over the live file. | `WallpaperStore`, `NothingLabActivity` | Wasted storage (often hundreds of MB); the wallpaper could read a half-written file. |
| 20 | Every notification post triggered the Glyph: the message **and** its group summary, edits, and ongoing background notifications. | `WhatsAppNotificationService` | Double animations and extra preference writes per message. |
| 21 | The 1312×1199 app icon sat in `drawable/` (treated as mdpi). | `res/drawable` | Upscaled about 3.5× when decoded on modern phones: a large memory spike for a 48 dp image. |

---

## Rules for widgets

### Do
- **Run all rendering through `runWidgetWork`** (`core/widget_state/WidgetBackgroundWork.kt`) in every receiver callback (`onUpdate`, `onAppWidgetOptionsChanged`, custom actions such as page changes or taps):
  ```kotlin
  override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
      runWidgetWork(TAG) { MyWidgetRenderer.render(context, manager, ids) }
      scheduleRefresh(context) // alarms/WorkManager scheduling can stay on the main thread
  }
  ```
  It uses `goAsync()` so the broadcast is not cut off, runs on **one** background thread so updates stay in order, and logs errors instead of crashing.
- From code that is **not** inside a receiver callback (activities, companion helpers), use `launchWidgetWork(TAG) { ... }`.
- Put state writes that must happen before the render (for example "set page") **inside the same** `runWidgetWork` block, so the order is kept.
- Toasts and `startActivity` stay on the main thread, **outside** `runWidgetWork`.
- For periodic refreshes, use **non-wakeup** alarms (`RTC`, `ELAPSED_REALTIME`) at 1 minute or more, or WorkManager for network or heavy work.
- For animated widgets (like Bottle Flip), read config and draw the first frame on the animation thread, and always clear the "running" state in `finally` so a failure can't leave the widget stuck.

### Don't
- Don't call a renderer, `WidgetCustomizationRepository.config()`, `PageStateRepository` or anything else that uses `runBlocking` directly from a receiver callback or an activity's main thread.
- Don't show Toasts, create `Handler(Looper.getMainLooper())` or touch views from inside a renderer. Renderers now run on a background thread.
- Don't add `*_WAKEUP` alarms or refreshes shorter than 1 minute without a strong reason. They drain battery.
- Don't call `goAsync()` yourself next to `runWidgetWork` in the same callback. `runWidgetWork` already does it.

---

## Rules for Glyph animations and patterns

### Do
- Add a new animation in **two** places: an entry in `GlyphAnimationCatalog.entries` (JSON in `assets/glyph/` for the 4a Pro, `assets/glyph_phone3/` for Phone (3)) and an entry in `GlyphPatterns.entries`. The two phones use different formats and are never mixed; follow "Adding Glyph animations" in `AGENTS.md`.
- A static (single-frame) design also goes in `STATIC_GLYPH_IDS` in `GlyphLibraryScreen.kt`.
- Get thumbnails with `GlyphAnimationCatalog.preview()` / `previewPattern()`; they are cached. In Compose, seed the state with `GlyphAnimationCatalog.cachedPreview(id)` and load misses on `Dispatchers.Default`.
- Look ids up with `GlyphAnimationCatalog.find(id)`, `GlyphPatterns.entry(id)` and `GlyphPatterns.isSelectable(id)` (map lookups).
- Treat `GlyphFrame.pixels` as **read-only**. Parsed animations are cached and shared; copy the array (`copyOf()`) before changing it, as `addThreeSteamLines` does.

### Don't
- Don't call `GlyphAnimationCatalog.load()` or `GlyphPatterns.build()` on the main thread for an id that may not be cached yet (composition, click handlers, list items).
- Don't load full animations just to show a thumbnail or frame count; use `preview()`.
- Don't scan `entries` with `first { it.id == id }` or `firstOrNull` in loops or per frame.
- Don't cache `custom_animation`. The user can replace it at any time; it is deliberately left out of the caches.

---

## Rules for the Always-on Glyph service (`GlyphToyService`)

The tick runs every 40–50 ms while animating or rotating, so everything in it is hot.

### Do
- Work out what to show **once per tick** in `resolveState()` and pass the result to `redraw(state)`.
- Use the cached `batteryState` from the battery receiver: `store.chargingTriggerActive(batteryState)`, `DynamicGlyphPatterns.charging(batteryState, limit)`.
- Use `staticPattern(id)` for non-animated designs. It is cleared on any preference change that needs a redraw.
- When adding a preference that must trigger a redraw, add its key to `REDRAW_KEYS`.
- Scheduled-trigger state comes from `currentSchedule(now)`, which is cached for 5 s (cleared by the preference listener). Don't call `store.xxxTriggerActive` directly from the tick or `redraw`.
- Priority is: notification, then scheduled trigger, then charging view, then the selected design. A notification must always be able to interrupt the others.
- Trigger days are a bitmask (Monday = bit 0). A window that crosses midnight belongs to the day it started on (see `PatternStore.scheduleActive`).

### Don't
- Don't call `registerReceiver(null, ACTION_BATTERY_CHANGED)` (an IPC call) inside the tick or redraw.
- Don't re-read the same preference several times in one tick, or create new `PatternStore` objects in the loop.
- Don't add per-app checks to the tick. Notifications are handled generically through `activeNotificationId()`.

---

## Adding a notification Glyph for a new app

All per-app logic is table-driven now. Add the app in these places and nowhere else:

1. `WhatsAppNotificationService.TARGETS`: package name → `Target("<app>_notification", "<Label>")`.
2. `PatternStore`: two key constants (`KEY_<APP>_ALERT_UNTIL`, `KEY_<APP>_ALERTS_ENABLED`) and one row in `NOTIFICATION_KEYS`.
3. `GlyphPatterns.entries` and `GlyphAnimationCatalog.entries` (plus the JSON asset), with category `"Notifications"`.
4. `NOTIFICATION_GLYPH_IDS` in `GlyphLibraryScreen.kt`.

`GlyphToyService` and the settings toggles pick it up automatically through `NOTIFICATION_KEYS`. Don't add new `xxxAlertsEnabled` properties or `triggerXxxNotification()` functions; use `notificationAlertsEnabled(id)`, `setNotificationAlertsEnabled(id, …)` and `triggerNotification(id)`.

## Adding a scheduled trigger

1. `PatternStore`: enabled/schedule keys, plus branches in `triggerEnabled`, `triggerSetting`, `setTriggerEnabled`, `setTriggerSetting`, and an `xxxTriggerActive` property.
2. `GlyphToyService.resolveState()`: add it in the right priority order, and add its keys to `REDRAW_KEYS`.
3. `TRIGGER_GLYPH_IDS` in `GlyphLibraryScreen.kt`, plus the catalog/pattern entries.

---

## Battery rules

- **Never wake the phone for something only visible on screen.** Widget refreshes use non-wakeup alarms (`RTC`, `ELAPSED_REALTIME`). They are delivered as soon as the screen turns on. `*_WAKEUP` alarms are only for things the user must get on time with the screen off (like the Focus Session finish alarm).
- **One refresh mechanism per widget.** Don't stack an alarm and a WorkManager chain for the same job. A periodic WorkManager job (15 min or more) is fine as a Doze fallback.
- **Network work:** WorkManager with `NetworkType.CONNECTED` and exponential backoff. For automatic triggers (widget updates, app open), skip the fetch when cached data is fresh (`WeatherRefreshWorker.enqueueNowIfStale`, `WeatherWidgetReceiver.refreshIfStale`). Use `enqueueNow` only for explicit user actions.
- When changing constraints on an existing periodic job, use `ExistingPeriodicWorkPolicy.UPDATE`; `KEEP` leaves old installs on the old request forever.
- **Location:** background code passes `allowHighAccuracy = false` to `WeatherLocationHelper.resolveCoordinates`. Never start GPS from a worker or receiver.
- **Glyph service ticks:** sleep until the next change (`GlyphAnimationPlayer.millisUntilNextFrame`, the minute boundary when idle), and send frames through `sendFrame()`, which skips identical frames. Pass `force = true` only after the matrix may have been cleared (AOD event, reconnect, end of a foreground preview).
- **Wallpaper:** only decode/draw when visible, on the lock screen with "keep running when locked", or when a video's sound is meant to be heard. Screen state comes from the cached `screenOn` flag, never a per-frame IPC.

## Storage rules

- **SharedPreferences and DataStore are for small values only** (flags, ids, numbers, short strings). Anything large (JSON, images, lists) goes in its own file in `filesDir` (see `PatternStore.saveCustomAnimation`), with a small revision/flag in preferences.
- **Replace files atomically:** write to `name.tmp`, then `renameTo` the real name (see `WallpaperStore.replaceAsset`). Never stream directly over a file another component may be reading.
- **Delete what you replace or download:** old wallpaper files, update APKs (`deleteDownloadedUpdates`), temp files. Put disposable files in `cacheDir`, never `filesDir`.
- **Images in resources:** put large or full-size images in `drawable-nodpi` (or provide density buckets) at the largest size they're actually shown. A big PNG in plain `drawable/` is upscaled for the screen density when decoded.
- **Assets aren't shrunk by R8.** Delete JSON or images in `assets/` that nothing references. Every file in `assets/glyph/` must be in `GlyphAnimationCatalog.entries`.
- **Check the format before adding a Glyph JSON:** 4a Pro files are `"v": 4` with 137 values per frame, Phone (3) files are `"v": 1` with 489. Put each in its own folder. A file in the wrong format is rejected by the parser and must not be added. Four Phone (3) files were once committed into the 4a Pro folder and could never work; they now live in `assets/glyph_phone3/`.
- **Notification listener:** trigger only on real new alerts. Skip ongoing (non-call) notifications and collapse bursts per app.

## General rules

- **Release builds use R8** (`isMinifyEnabled` + `isShrinkResources`). If you add reflection on **our own** classes, `Resources.getIdentifier()`, or a library without consumer keep rules, add keep rules to `app/proguard-rules.pro`. After such changes, test the **release** APK, not just debug.
- Never put the Glyph SDK `.aar` in the repo (see AGENTS.md); its keep rule is already in `proguard-rules.pro`.
- Decode images at the size you display (`inSampleSize`, `loadThumbnail`, `getScaledFrameAtTime`), never at full resolution.
- Do disk, network, JSON parsing and bitmap work on a background dispatcher, never in composition or on the main thread.
- In Compose, `remember` anything computed from data (patterns, counts, battery percent), and reuse one `PatternStore` per screen instead of creating one per item or click.
