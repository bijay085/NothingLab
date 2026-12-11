package dev.personal.glyphlab

import android.app.AlarmManager
import android.app.PendingIntent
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
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.util.Log
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphToy

/**
 * The Always-on Glyph Toy. Each tick picks what belongs on the matrix, in this order:
 * notification, scheduled trigger, charging view, the selected design. It sends that frame and
 * sleeps until something can change.
 *
 * - With the screen off the CPU sleeps and Handler delays stop. The AOD minute event and
 *   screen-on restart the tick, and a notification holds a wake lock for its own 10 seconds.
 * - Battery broadcasts arrive every few seconds while charging; only a change in the charging
 *   view restarts the animation.
 * - An animation that fails to load is skipped, so the next thing in line shows instead of nothing.
 */
class GlyphToyService : Service() {
    private val store by lazy(LazyThreadSafetyMode.NONE) { PatternStore(applicationContext) }
    private var manager: GlyphMatrixManager? = null
    private var registered = false
    private var listening = false
    private var receiverRegistered = false
    private var activeAnimationId: String? = null
    private var animationPlayer: GlyphAnimationPlayer? = null

    /** Animations that failed to load since the last settings change; skipped instead of retried every tick. */
    private val brokenAnimations = HashSet<String>()

    /** Latest ACTION_BATTERY_CHANGED broadcast; avoids a sticky-broadcast IPC on every tick. */
    private var batteryState: Intent? = null
    private var chargingShown = false

    /** Scheduled trigger, re-checked at most every few seconds (it only changes on minute boundaries). */
    private var trigger: String? = null
    private var triggerCheckedAt = 0L

    /** Last frame sent to the matrix, to skip identical re-sends. Null forces the next send. */
    private var lastSentFrame: IntArray? = null

    private val tickHandler = Handler(Looper.getMainLooper())

    private val wakeLock by lazy(LazyThreadSafetyMode.NONE) {
        (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NothingLab:GlyphNotification")
            .apply { setReferenceCounted(false) }
    }

    private fun activeTrigger(now: Long): String? {
        if (triggerCheckedAt == 0L || now - triggerCheckedAt >= TRIGGER_CACHE_MS) {
            trigger = store.activeTriggerId()
            triggerCheckedAt = now
        }
        return trigger?.takeIf { it !in brokenAnimations }
    }

    /**
     * Wakes only when the matrix can change: the next animation frame, the charging blink, once
     * a second during a notification or trigger, or the next minute for a still design.
     */
    private val tick = object : Runnable {
        override fun run() {
            if (!registered) return
            if (store.foregroundPreviewActive) {
                // The app owns the matrix; the preference listener restarts us when it's done.
                tickHandler.postDelayed(this, millisUntilNextMinute())
                return
            }
            val now = System.currentTimeMillis()
            val notification = store.activeNotificationId(now)?.takeIf { it !in brokenAnimations }
            val trigger = if (notification == null) activeTrigger(now) else null
            val charging = notification == null && (trigger == null || !PatternStore.triggerBlocksCharging(trigger)) &&
                store.chargingTriggerActive(batteryState)
            val override = notification ?: trigger
            val player = if (charging) {
                showCharging()
                null
            } else {
                show(override, store.selectedId)
            }
            val delay = when {
                charging -> CHARGING_BLINK_MS
                player != null && !player.isStatic -> player.millisUntilNextFrame(now).coerceAtLeast(MIN_FRAME_MS)
                override != null -> OVERRIDE_CHECK_MS
                else -> millisUntilNextMinute(now)
            }
            // A still design is re-sent on its minute tick: the system can blank the matrix
            // (screen off/on, AOD) without telling us, and an unchanged frame is otherwise skipped.
            if (delay >= MINUTE_MS / 2) lastSentFrame = null
            tickHandler.postDelayed(this, delay)
        }
    }

    private fun millisUntilNextMinute(now: Long = System.currentTimeMillis()): Long =
        MINUTE_MS - (now % MINUTE_MS) + MINUTE_ALIGN_SLACK_MS

    /**
     * Re-resolves and repaints right now (not posted: from an alarm or broadcast the CPU may
     * sleep again before a posted tick runs), even if the frame looks unchanged.
     */
    private fun restartTick() {
        lastSentFrame = null
        tickHandler.removeCallbacks(tick)
        tick.run()
    }

    private val alarmManager by lazy(LazyThreadSafetyMode.NONE) { getSystemService(AlarmManager::class.java) }

    private val triggerAlarm by lazy(LazyThreadSafetyMode.NONE) {
        PendingIntent.getBroadcast(
            this,
            0,
            Intent(ACTION_TRIGGER_EDGE).setPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /**
     * Wakes the phone at the next trigger start or end, so a trigger turns on and off on time
     * with the screen off instead of waiting for the next AOD event. Exact when the phone allows
     * exact alarms, otherwise Android may deliver it a little late in deep sleep.
     */
    private fun scheduleTriggerAlarm() {
        val at = store.nextTriggerChangeAt()
        if (at == null) {
            alarmManager.cancel(triggerAlarm)
            return
        }
        val time = at + TRIGGER_ALARM_SLACK_MS
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, triggerAlarm)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, triggerAlarm)
        }
    }

    private fun resetAnimation() {
        activeAnimationId = null
        animationPlayer = null
    }

    /** Drops everything derived from settings, after a setting changed. */
    private fun resetAll() {
        triggerCheckedAt = 0L
        resetAnimation()
        brokenAnimations.clear()
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    batteryState = intent
                    val charging = store.chargingTriggerActive(intent)
                    // While charging this arrives every few seconds; only a real change matters.
                    if (charging != chargingShown) {
                        chargingShown = charging
                        resetAnimation()
                        restartTick()
                    }
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> restartTick()
                ACTION_TRIGGER_EDGE -> {
                    triggerCheckedAt = 0L // the 5 s cache may still hold the old trigger
                    restartTick()
                    scheduleTriggerAlarm()
                }
            }
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            // Written together with the notification's end time, which is handled below.
            PatternStore.KEY_NOTIFICATION_ID, PatternStore.KEY_FOREGROUND_PREVIEW_PID,
            PatternStore.KEY_FAVORITE_GLYPHS -> Unit
            PatternStore.KEY_FOREGROUND_PREVIEW -> {
                // The app's preview may have changed what's shown; repaint when it hands back.
                if (!store.foregroundPreviewActive) restartTick()
            }
            PatternStore.KEY_MATRIX_MODEL -> {
                // The other phone's matrix needs its own registration.
                resetAll()
                disconnect()
                connect()
            }
            PatternStore.KEY_NOTIFICATION_UNTIL -> {
                // Keep the CPU awake for the notification, or its animation freezes once the
                // phone goes back to sleep with the screen off. Released by timeout, or right
                // away when the notification was cleared early.
                if (store.activeNotificationId() != null) {
                    wakeLock.acquire(PatternStore.NOTIFICATION_DURATION_MS + WAKE_LOCK_SLACK_MS)
                } else if (wakeLock.isHeld) {
                    wakeLock.release()
                }
                resetAnimation() // a new notification starts from its first frame
                restartTick()
            }
            // Any other setting (design, brightness, triggers, alerts, variants) may change the frame.
            else -> if (key?.startsWith(PatternStore.KEY_NOTIFICATION_LAST_PREFIX) != true) {
                chargingShown = store.chargingTriggerActive(batteryState)
                resetAll()
                restartTick()
                scheduleTriggerAlarm() // a trigger's times or on/off may have changed
            }
        }
    }

    private val callback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val current = manager ?: return
            try {
                registered = current.register(GlyphDevice.registerId(store))
                if (registered) {
                    restartTick()
                    scheduleTriggerAlarm()
                } else {
                    Log.e(TAG, "Phone rejected Glyph Matrix registration")
                }
            } catch (e: Exception) {
                registered = false
                Log.e(TAG, "AOD service connection failed", e)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            registered = false
            tickHandler.removeCallbacks(tick)
        }
    }

    private val eventHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY &&
                msg.data?.getString(GlyphToy.MSG_GLYPH_TOY_DATA) == GlyphToy.EVENT_AOD) {
                // Sent every minute on AOD. While the CPU slept our own tick didn't run, so this
                // is when triggers start/end and a frozen animation moves on.
                restartTick()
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
        if (!receiverRegistered) {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(ACTION_TRIGGER_EDGE)
            }
            // ACTION_BATTERY_CHANGED is sticky, so registration returns the current state.
            batteryState = registerReceiver(systemReceiver, filter, RECEIVER_NOT_EXPORTED)
            chargingShown = store.chargingTriggerActive(batteryState)
            receiverRegistered = true
        }
        // Android sometimes drops the notification listener (app update, process kill) and
        // doesn't bring it back on its own; then notification Glyphs silently stop.
        runCatching {
            NotificationListenerService.requestRebind(ComponentName(this, GlyphNotificationService::class.java))
        }
        if (manager == null) connect()
        return messenger.binder
    }

    private fun connect() {
        try {
            manager = GlyphMatrixManager.getInstance(applicationContext).also { it.init(callback) }
        } catch (e: Exception) {
            manager = null
            Log.e(TAG, "Could not initialize Glyph Matrix", e)
        }
    }

    private fun disconnect() {
        tickHandler.removeCallbacks(tick)
        val current = manager
        manager = null
        registered = false
        lastSentFrame = null
        if (current != null) try {
            current.turnOff()
            current.unInit()
        } catch (e: Exception) {
            Log.w(TAG, "Glyph cleanup failed", e)
        }
    }

    /** Sends a frame unless it is identical to the one already showing (every send is an IPC). */
    private fun send(frame: IntArray) {
        val current = manager ?: return
        if (lastSentFrame?.contentEquals(frame) == true) return
        try {
            current.setMatrixFrame(frame)
            lastSentFrame = frame
        } catch (e: Exception) {
            Log.e(TAG, "Unable to show AOD Glyph frame", e)
        }
    }

    /** The real-time clock; redrawn by the minute tick. */
    private fun showClock() {
        resetAnimation()
        send(GlyphRenderer.patternFrame(DynamicGlyphPatterns.clock(), store))
    }

    private fun showCharging() {
        resetAnimation()
        val percent = batteryState?.let { PatternStore.batteryPercent(it) } ?: 0
        send(GlyphRenderer.patternFrame(DynamicGlyphPatterns.charging(percent), store))
    }

    /**
     * Shows [override] if it loads, else the selected design, else the pixel-editor design.
     * Returns the animation player in use, or null for the still pixel-editor design.
     */
    private fun show(override: String?, selected: String): GlyphAnimationPlayer? {
        if (override != null) animationFor(override)?.let { return it }
        if (selected != "custom") {
            if (GlyphPatterns.isLive(selected)) {
                showClock()
                return null
            }
            animationFor(selected)?.let { return it }
        }
        resetAnimation()
        send(GlyphRenderer.patternFrame(store.custom(), store))
        return null
    }

    /** Shows the current frame of animation [id]; null if it can't be loaded (then marked broken). */
    private fun animationFor(id: String): GlyphAnimationPlayer? {
        if (id in brokenAnimations) return null
        val now = System.currentTimeMillis()
        val player = animationPlayer?.takeIf { activeAnimationId == id } ?: try {
            GlyphAnimationPlayer(GlyphAnimationCatalog.load(this, id)).also {
                it.reset(now)
                activeAnimationId = id
                animationPlayer = it
            }
        } catch (e: Exception) {
            Log.e(TAG, "Glyph animation $id could not be loaded; showing the next one in line", e)
            brokenAnimations += id
            return null
        }
        send(GlyphRenderer.animationFrame(player.frameAt(now), store))
        return player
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
        resetAll()
        if (listening) {
            store.preferences.unregisterOnSharedPreferenceChangeListener(prefListener)
            listening = false
        }
        if (receiverRegistered) {
            unregisterReceiver(systemReceiver)
            receiverRegistered = false
        }
        batteryState = null
        alarmManager.cancel(triggerAlarm)
        if (wakeLock.isHeld) wakeLock.release()
        disconnect()
    }

    private companion object {
        const val TAG = "PersonalGlyphToy"
        const val OVERRIDE_CHECK_MS = 1000L
        const val MIN_FRAME_MS = 16L
        const val TRIGGER_CACHE_MS = 5_000L
        const val CHARGING_BLINK_MS = 500L
        const val MINUTE_MS = 60_000L
        const val MINUTE_ALIGN_SLACK_MS = 50L
        const val WAKE_LOCK_SLACK_MS = 1_000L
        const val TRIGGER_ALARM_SLACK_MS = 500L
        const val ACTION_TRIGGER_EDGE = "dev.personal.glyphlab.GLYPH_TRIGGER_EDGE"
    }
}
