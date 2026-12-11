package dev.personal.glyphlab

import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.util.Log
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphToy

/** A single AOD Glyph Toy: the selected preset or custom artwork. */
class GlyphToyService : Service() {
    private val store by lazy(LazyThreadSafetyMode.NONE) { PatternStore(applicationContext) }
    private var manager: GlyphMatrixManager? = null
    private var registered = false
    private var listening = false
    private var batteryReceiverRegistered = false
    private var rotationDegrees = 0
    private var activeAnimationId: String? = null
    private var animationPlayer: GlyphAnimationPlayer? = null
    private var lastOverrideId: String? = null

    /** Latest ACTION_BATTERY_CHANGED broadcast; avoids a sticky-broadcast IPC on every tick. */
    private var batteryState: Intent? = null

    /** Decoded static pattern for the current selection; invalidated on preference changes. */
    private var cachedPatternId: String? = null
    private var cachedPattern: PixelPattern? = null

    /** Last frame sent to the matrix, to skip identical re-sends. */
    private var lastSentFrame: IntArray? = null

    private val tickHandler = Handler(Looper.getMainLooper())

    /** What should be on the matrix right now, resolved once per tick/redraw. */
    private class DisplayState(val selectedId: String, val overrideId: String?, val charging: Boolean)

    /** Which scheduled trigger (if any) is active, and whether it also hides the charging view. */
    private class Schedule(val triggerId: String?, val blocksCharging: Boolean)

    private var schedule = Schedule(null, false)
    private var scheduleAt = 0L

    /**
     * Scheduled triggers only change at minute boundaries, but resolveState() runs on every
     * animation frame. Re-evaluating five schedules (calendar + string parsing) 25 times a
     * second was wasted work, so the result is reused for a few seconds and dropped whenever a
     * related setting changes.
     */
    private fun currentSchedule(now: Long): Schedule {
        if (scheduleAt != 0L && now - scheduleAt < SCHEDULE_CACHE_MS) return schedule
        val work = store.workTriggerActive
        val coffee = store.coffeeTriggerActive
        val cigarette = store.cigaretteTriggerActive
        val triggerId = when {
            work -> WORK_TRIGGER_ANIMATION_ID
            coffee -> COFFEE_TRIGGER_ANIMATION_ID
            cigarette -> CIGARETTE_PUFF_TRIGGER_ANIMATION_ID
            store.weightTrainingTriggerActive -> WEIGHT_TRAINING_TRIGGER_ANIMATION_ID
            store.nightNightTriggerActive -> NIGHT_NIGHT_TRIGGER_ANIMATION_ID
            store.waterTriggerActive -> WATER_TRIGGER_ANIMATION_ID
            else -> null
        }
        // A trigger with no file for this phone's matrix doesn't run (and doesn't block charging).
        val usable = triggerId != null && GlyphAnimationCatalog.isAvailable(triggerId, GlyphDevice.isPhone3(store))
        return Schedule(triggerId.takeIf { usable }, usable && (work || coffee || cigarette)).also {
            schedule = it
            scheduleAt = now
        }
    }

    private fun resolveState(): DisplayState {
        val now = System.currentTimeMillis()
        val phone3 = GlyphDevice.isPhone3(store)
        val notification = store.activeNotificationId(now)
            ?.takeIf { GlyphAnimationCatalog.isAvailable(it, phone3) }
        val scheduled = currentSchedule(now)
        // A notification always wins, including over the charging view (it used to be hidden
        // for as long as the phone was charging).
        val charging = notification == null && !scheduled.blocksCharging &&
            store.chargingTriggerActive(batteryState)
        return DisplayState(store.selectedId, notification ?: scheduled.triggerId, charging)
    }

    /**
     * Battery: the tick only wakes when something on the matrix can actually change.
     * - animations: exactly when the next frame is due (not a fixed 40 ms poll);
     * - charging blink / rotation / live faces: their own cadence;
     * - a static design: once per minute, aligned to the minute boundary, which is all the
     *   scheduled triggers need. Notifications, charging and setting changes restart the tick
     *   immediately through the preference listener and battery receiver.
     */
    private val tick = object : Runnable {
        override fun run() {
            if (!registered) return
            if (store.foregroundPreviewActive) {
                // The app owns the matrix; the preference listener restarts us when it's done.
                tickHandler.postDelayed(this, millisUntilNextMinute())
                return
            }
            val state = resolveState()
            val rotating = isRotating(state.selectedId)
            val overrideId = state.overrideId
            lastOverrideId = overrideId
            val animated = GlyphAnimationCatalog.find(overrideId ?: state.selectedId) != null
            val live = overrideId != null
            // A design that only changes once a minute is re-sent (forced) on that tick: the system can
            // blank the matrix (screen off/on, AOD) without telling us, and an unchanged frame is otherwise skipped.
            val idle = !live && !state.charging && !rotating && (!animated || animationPlayer?.isStatic == true)
            redraw(state, force = idle)
            val now = System.currentTimeMillis()
            val delay = when {
                state.charging -> CHARGING_BLINK_MS
                // A one-frame design (most static glyphs) can't change: with nothing overriding it,
                // sleep to the next minute (scheduled triggers) instead of waking every 40 ms.
                animated && animationPlayer?.isStatic == true ->
                    if (overrideId == null) millisUntilNextMinute(now) else DYNAMIC_INTERVAL_MS
                animated -> animationPlayer?.millisUntilNextFrame(now)?.coerceAtLeast(MIN_FRAME_MS)
                    ?: DEFAULT_ANIMATION_FRAME_MS
                rotating -> ROTATION_INTERVAL_MS
                live -> DYNAMIC_INTERVAL_MS
                else -> millisUntilNextMinute(now)
            }
            tickHandler.postDelayed(this, delay)
        }
    }

    private fun millisUntilNextMinute(now: Long = System.currentTimeMillis()): Long =
        MINUTE_MS - (now % MINUTE_MS) + MINUTE_ALIGN_SLACK_MS

    private fun restartTick() {
        tickHandler.removeCallbacks(tick)
        tickHandler.post(tick)
    }

    private fun isRotating(selectedId: String = store.selectedId): Boolean =
        store.continuousRotation(selectedId)

    private fun resetAnimation() {
        activeAnimationId = null
        animationPlayer = null
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null) batteryState = intent
            resetAnimation()
            if (store.selectedId == "charging_trigger" && !store.chargingTriggerActive(batteryState)) {
                store.selectedId = "custom"
            }
            // Charging may have started or stopped; let the tick pick the right cadence now.
            restartTick()
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when {
            key == PatternStore.KEY_FOREGROUND_PREVIEW -> {
                if (!store.foregroundPreviewActive) {
                    // The app channel may have changed what's shown; repaint unconditionally.
                    redraw(force = true)
                    restartTick()
                }
            }
            key in PatternStore.NOTIFICATION_UNTIL_KEYS -> {
                resetAnimation()
                if (registered) {
                    manager?.let { current ->
                        sendFrame(
                            current,
                            GlyphRenderer.patternFrame(staticPattern(store.selectedId), store),
                            force = true,
                        )
                    }
                    // Start the notification animation right after the short flash.
                    tickHandler.removeCallbacks(tick)
                    tickHandler.postDelayed(tick, NOTIFICATION_FLASH_MS)
                }
            }
            key in REDRAW_KEYS || key in PatternStore.NOTIFICATION_ENABLED_KEYS ||
                key?.startsWith(PatternStore.KEY_CONTINUOUS_ROTATION_PREFIX) == true ||
                key?.startsWith(PatternStore.KEY_TRIGGER_DAYS_PREFIX) == true ||
                key?.startsWith(PatternStore.KEY_VARIANT_PREFIX) == true -> {
                scheduleAt = 0L // a trigger's time/days may have changed
                resetAnimation()
                cachedPatternId = null
                cachedPattern = null
                redraw()
                // The new setting may need a faster cadence (e.g. an animated design).
                restartTick()
            }
        }
    }

    private val callback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val current = manager ?: return
            try {
                if (!current.register(GlyphDevice.registerId(store))) {
                    registered = false
                    Log.e(TAG, "Phone rejected Glyph Matrix registration")
                    return
                }
                registered = true
                lastSentFrame = null
                redraw(force = true)
                restartTick()
            } catch (e: Exception) {
                Log.e(TAG, "AOD service connection failed", e)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            registered = false
            Log.i(TAG, "Disconnected from Nothing Glyph Matrix")
        }
    }

    private val eventHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY &&
                msg.data?.getString(GlyphToy.MSG_GLYPH_TOY_DATA) == GlyphToy.EVENT_AOD) {
                // The system may have cleared the matrix; repaint even if the frame is unchanged.
                redraw(force = true)
                return
            }
            super.handleMessage(msg)
        }
    }
    private val messenger = Messenger(eventHandler)

    override fun onBind(intent: Intent?): IBinder {
        if (!listening) {
            store.preferences.registerOnSharedPreferenceChangeListener(prefListener)
            listening = true
        }
        if (!batteryReceiverRegistered) {
            // ACTION_BATTERY_CHANGED is sticky, so registration returns the current state.
            batteryState = registerReceiver(
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                RECEIVER_NOT_EXPORTED,
            )
            batteryReceiverRegistered = true
        }
        if (manager == null) {
            try {
                manager = GlyphMatrixManager.getInstance(applicationContext)
                manager?.init(callback)
            } catch (e: Exception) {
                Log.e(TAG, "Could not initialize Glyph Matrix", e)
            }
        }
        return messenger.binder
    }

    private fun staticPattern(selectedId: String): PixelPattern {
        cachedPattern?.let { if (cachedPatternId == selectedId) return it }
        return store.current(selectedId).also {
            cachedPatternId = selectedId
            cachedPattern = it
        }
    }

    /**
     * Sends a frame to the Glyph Matrix unless it is identical to the one already showing.
     * Many ticks produce the same image (long animation frames, small rotation steps that land
     * on the same LEDs, idle checks), and every send is an IPC to the Glyph service.
     */
    private fun sendFrame(manager: GlyphMatrixManager, frame: IntArray, force: Boolean = false) {
        if (!force && lastSentFrame?.contentEquals(frame) == true) return
        manager.setMatrixFrame(frame)
        lastSentFrame = frame
    }

    private fun redraw(state: DisplayState? = null, force: Boolean = false) {
        if (!registered || store.foregroundPreviewActive) return
        val current = manager ?: return
        try {
            val resolved = state ?: resolveState()
            if (resolved.charging) {
                resetAnimation()
                rotationDegrees = 0
                sendFrame(
                    current,
                    GlyphRenderer.patternFrame(
                        DynamicGlyphPatterns.charging(batteryState, store.chargingLimit),
                        store,
                    ),
                    force,
                )
                return
            }
            val animationId = resolved.overrideId ?: resolved.selectedId
            if (GlyphAnimationCatalog.find(animationId) != null) {
                rotationDegrees = 0
                val now = System.currentTimeMillis()
                val player = animationPlayer?.takeIf { activeAnimationId == animationId }
                    ?: GlyphAnimationPlayer(GlyphAnimationCatalog.load(this, animationId)).also {
                        it.reset(now)
                        activeAnimationId = animationId
                        animationPlayer = it
                    }
                sendFrame(current, GlyphRenderer.animationFrame(player.frameAt(now), store), force)
            } else {
                resetAnimation()
                rotationDegrees = if (isRotating(resolved.selectedId)) {
                    (rotationDegrees + ROTATION_STEP_DEGREES) % 360
                } else {
                    0
                }
                sendFrame(
                    current,
                    GlyphRenderer.patternFrame(staticPattern(resolved.selectedId), store, rotationDegrees),
                    force,
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to show AOD Glyph frame", e)
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return false
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        tickHandler.removeCallbacksAndMessages(null)
        lastOverrideId = null
        cachedPatternId = null
        cachedPattern = null
        lastSentFrame = null
        scheduleAt = 0L
        resetAnimation()
        if (listening) {
            store.preferences.unregisterOnSharedPreferenceChangeListener(prefListener)
            listening = false
        }
        if (batteryReceiverRegistered) {
            unregisterReceiver(batteryReceiver)
            batteryReceiverRegistered = false
        }
        batteryState = null
        val current = manager
        manager = null
        registered = false
        if (current != null) try {
            current.turnOff()
            current.unInit()
        } catch (e: Exception) {
            Log.w(TAG, "Glyph cleanup failed", e)
        }
    }

    private companion object {
        const val TAG = "PersonalGlyphToy"
        const val ROTATION_INTERVAL_MS = 50L
        const val ROTATION_STEP_DEGREES = 4
        const val DYNAMIC_INTERVAL_MS = 1000L
        const val DEFAULT_ANIMATION_FRAME_MS = 40L
        const val MIN_FRAME_MS = 16L
        const val SCHEDULE_CACHE_MS = 5_000L
        const val CHARGING_BLINK_MS = 500L
        const val MINUTE_MS = 60_000L
        const val MINUTE_ALIGN_SLACK_MS = 50L
        const val NOTIFICATION_FLASH_MS = 120L
        const val COFFEE_TRIGGER_ANIMATION_ID = "coffee_trigger"
        const val WORK_TRIGGER_ANIMATION_ID = "work_notification_trigger"
        const val CIGARETTE_PUFF_TRIGGER_ANIMATION_ID = "cigarette_puff_trigger"
        const val WEIGHT_TRAINING_TRIGGER_ANIMATION_ID = "weight_training_trigger"
        const val NIGHT_NIGHT_TRIGGER_ANIMATION_ID = "night_night_trigger"
        const val WATER_TRIGGER_ANIMATION_ID = "water_reminder_trigger"

        /** Preference keys (besides per-app alert toggles) that require a full redraw. */
        val REDRAW_KEYS = setOf(
            PatternStore.KEY_COFFEE_TRIGGER_ENABLED,
            PatternStore.KEY_COFFEE_SCHEDULE,
            PatternStore.KEY_WORK_TRIGGER_ENABLED,
            PatternStore.KEY_WORK_SCHEDULE,
            PatternStore.KEY_CIGARETTE_TRIGGER_ENABLED,
            PatternStore.KEY_CIGARETTE_SCHEDULE,
            PatternStore.KEY_CHARGING_TRIGGER_ENABLED,
            PatternStore.KEY_CHARGING_LIMIT,
            PatternStore.KEY_WEIGHT_TRAINING_TRIGGER_ENABLED,
            PatternStore.KEY_WEIGHT_TRAINING_SCHEDULE,
            PatternStore.KEY_NIGHT_NIGHT_TRIGGER_ENABLED,
            PatternStore.KEY_NIGHT_NIGHT_SCHEDULE,
            PatternStore.KEY_WATER_TRIGGER_ENABLED,
            PatternStore.KEY_WATER_SCHEDULE,
            PatternStore.KEY_SELECTED,
            PatternStore.KEY_BRIGHTNESS,
            PatternStore.KEY_CUSTOM,
            PatternStore.KEY_CUSTOM_ANIMATION_REVISION,
        )
    }
}
