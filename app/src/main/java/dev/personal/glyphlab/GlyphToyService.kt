package dev.personal.glyphlab

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.ServiceConnection
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.util.Log
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphToy
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.widgets.utility.GlyphListWidget
import com.phoenix.nothingwidget.widgets.utility.GlyphStatusWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Always-on Glyph Toy. Each tick picks what belongs on the matrix, in this order:
 * notification, short reminder, charging view, Work or Night Night, the selected design. It sends that frame and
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
    private var systemToyBound = false
    private var widgetPlayback = false
    private var screenInteractive = false
    /** Set while the Carousel waits, paused, for the phone to be unlocked. */
    private var pausedForLock = false
    /** Animation id and cycle position to continue from after the pause. */
    private var resumeAt: Pair<String, Long>? = null
    private var registeredPhone3 = false
    private var listening = false
    private var receiverRegistered = false
    private var activeAnimationId: String? = null
    private var animationPlayer: GlyphAnimationPlayer? = null
    private val animationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var animationLoad: Job? = null
    private var loadingAnimationId: String? = null
    private var observedNotification: Pair<String, Long>? = null

    /** Animations that failed to load since the last settings change; skipped instead of retried every tick. */
    private val brokenAnimations = HashSet<String>()

    /** Latest ACTION_BATTERY_CHANGED broadcast; avoids a sticky-broadcast IPC on every tick. */
    private var batteryState: Intent? = null
    private var chargingShown = false

    /** Scheduled trigger, re-checked at most every few seconds (it only changes on minute boundaries). */
    private var trigger: String? = null
    private var triggerCheckedAt = 0L
    private var triggerBoundaryAt: Long? = null

    /** Last frame sent to the matrix, to skip identical re-sends. Null forces the next send. */
    private var lastSentFrame: IntArray? = null
    /** A frame sent as the toy stays up, under the app's own layer, until it is turned off. */
    private var toyFrameShown = false
    /** Resolved once per settings change instead of reading brightness on every frame. */
    private var cachedIntensity = 0

    private val tickHandler = Handler(Looper.getMainLooper())

    private val wakeLock by lazy(LazyThreadSafetyMode.NONE) {
        (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NothingLab:GlyphNotification")
            .apply { setReferenceCounted(false) }
    }

    /** Keeps the tick alive between frames when the Carousel is explicitly shown while locked. */
    private val displayWakeLock by lazy(LazyThreadSafetyMode.NONE) {
        (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NothingLab:CarouselLocked")
            .apply { setReferenceCounted(false) }
    }

    private fun keepDisplayAwakeWhileLocked(delayMs: Long) {
        if (widgetPlayback && !screenInteractive && GlyphListWidget.showWhenLocked(applicationContext)) {
            displayWakeLock.acquire(delayMs + WAKE_LOCK_SLACK_MS)
        }
    }

    private fun releaseDisplayWakeLock() {
        if (displayWakeLock.isHeld) displayWakeLock.release()
    }

    private fun activeTrigger(now: Long): String? {
        if (triggerCheckedAt == 0L || now - triggerCheckedAt >= TRIGGER_CACHE_MS) {
            trigger = store.activeTriggerId(now, excluded = brokenAnimations)
            triggerCheckedAt = now
        }
        return trigger
    }

    /**
     * Wakes for the next animation frame, charging blink, override boundary, or minute tick.
     */
    private val tick = object : Runnable {
        override fun run() {
            if (!registered) return
            if (store.foregroundPreviewActive) {
                // The app owns the matrix; the preference listener restarts us when it's done.
                tickHandler.postDelayed(this, millisUntilNextMinute())
                return
            }
            // Paused by the lock: only a notification or trigger may still light the Glyph.
            if (pausedForLock && store.activeNotificationId() == null &&
                activeTrigger(System.currentTimeMillis()) == null &&
                !store.chargingTriggerActive(batteryState)
            ) {
                runCatching { manager?.turnOff() }
                lastSentFrame = null
                return
            }
            val now = System.currentTimeMillis()
            if (triggerBoundaryAt?.let { now >= it } == true) {
                triggerCheckedAt = 0L
                scheduleTriggerAlarm(now)
            }
            val notificationUntil = store.notificationUntil
            val notification = store.activeNotificationId(now, notificationUntil)?.takeIf { it !in brokenAnimations }
            val trigger = if (notification == null) activeTrigger(now) else null
            val charging = notification == null &&
                (trigger == null || !PatternStore.triggerBlocksCharging(trigger)) &&
                store.chargingTriggerActive(batteryState)
            val override = notification ?: trigger
            val player = if (charging) {
                showCharging()
                null
            } else {
                show(override, store.selectedId)
            }
            val frameDelay = when {
                charging -> CHARGING_BLINK_MS
                player != null && !player.isStatic ->
                    player.millisUntilNextFrame(SystemClock.elapsedRealtime()).coerceAtLeast(MIN_FRAME_MS)
                else -> millisUntilNextMinute(now)
            }
            val notificationDelay = if (notification == null) Long.MAX_VALUE else notificationUntil - now
            val triggerDelay = triggerBoundaryAt?.minus(now) ?: Long.MAX_VALUE
            val delay = minOf(frameDelay, notificationDelay, triggerDelay).coerceAtLeast(1L)
            // A still design is re-sent on its minute tick: the system can blank the matrix
            // (screen off/on, AOD) without telling us, and an unchanged frame is otherwise skipped.
            if (delay >= MINUTE_MS / 2) lastSentFrame = null
            keepDisplayAwakeWhileLocked(delay)
            tickHandler.postDelayed(this, delay)
        }
    }

    private fun millisUntilNextMinute(now: Long = System.currentTimeMillis()): Long =
        MINUTE_MS - (now % MINUTE_MS) + MINUTE_ALIGN_SLACK_MS

    /**
     * Re-resolves immediately so a broadcast can update the matrix before the CPU goes back to sleep.
     * Force a repaint only when the system may have cleared the matrix.
     */
    private fun restartTick(forceFrame: Boolean = true) {
        if (forceFrame) lastSentFrame = null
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
    private fun scheduleTriggerAlarm(now: Long = System.currentTimeMillis()) {
        if (!systemToyBound) return
        val at = store.nextTriggerChangeAt(now)
        triggerBoundaryAt = at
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
        cancelAnimationLoad()
        activeAnimationId = null
        animationPlayer = null
    }

    private fun cancelAnimationLoad() {
        animationLoad?.cancel()
        animationLoad = null
        loadingAnimationId = null
    }

    /** Drops everything derived from settings, after a setting changed. */
    private fun resetAll() {
        triggerCheckedAt = 0L
        resetAnimation()
        brokenAnimations.clear()
    }

    private val repaint = Runnable { restartTick() }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    batteryState = intent
                    val charging = store.chargingTriggerActive(intent)
                    // While charging this arrives every few seconds; only a real change matters.
                    if (charging != chargingShown) {
                        chargingShown = charging
                        restartTick(forceFrame = false)
                    }
                }
                Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED -> {
                    // Nothing OS draws its own charging animation over ours and doesn't say when it
                    // ends, and an unchanged frame is never re-sent. So repaint a few times.
                    tickHandler.removeCallbacks(repaint)
                    REPAINT_AFTER_POWER_MS.forEach { tickHandler.postDelayed(repaint, it) }
                }
                Intent.ACTION_SCREEN_ON -> {
                    releaseDisplayWakeLock()
                    screenInteractive = true
                    if (pausedForLock && getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) {
                        return
                    }
                    resumeAfterLock()
                }
                Intent.ACTION_USER_PRESENT -> resumeAfterLock()
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    if (widgetPlayback) {
                        if (GlyphListWidget.showWhenLocked(applicationContext)) {
                            // Hand the display to the system matrix so the chosen Glyph stays lit on AOD.
                            runCatching { manager?.closeAppMatrix() }
                            restartTick(forceFrame = true)
                        } else {
                            releaseDisplayWakeLock()
                            pauseForLock()
                            if (systemToyBound) {
                                // The Carousel asked not to show while locked; clear the toy frame too.
                                restartTick()
                            } else {
                                disconnect()
                            }
                        }
                    }
                }
                ACTION_TRIGGER_EDGE, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                    triggerCheckedAt = 0L
                    scheduleTriggerAlarm()
                    restartTick(forceFrame = false)
                }
            }
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            PatternStore.KEY_FAVORITE_GLYPHS, PatternStore.KEY_PERSONAL_PHONE3,
            PatternStore.KEY_CAROUSEL_OWNER -> Unit
            PatternStore.KEY_CAROUSEL_SESSION -> {
                if (!store.preferences.contains(PatternStore.KEY_CAROUSEL_SESSION)) {
                    stopCarouselDisplay(applicationContext)
                }
            }
            PatternStore.KEY_FOREGROUND_PREVIEW, PatternStore.KEY_FOREGROUND_PREVIEW_PID -> {
                if (store.foregroundPreviewActive) {
                    // The SDK has one process-wide manager and callback. Release our binding before the app takes it.
                    if (manager != null) disconnect()
                } else if (manager == null) {
                    connect()
                } else {
                    restartTick()
                }
            }
            PatternStore.KEY_MATRIX_MODEL -> {
                // The other phone's matrix needs its own registration.
                resetAll()
                disconnect()
                connect()
            }
            PatternStore.KEY_NOTIFICATION_ID, PatternStore.KEY_NOTIFICATION_UNTIL -> {
                syncNotification()
                GlyphStatusWidget.refresh(applicationContext)
            }
            PatternStore.KEY_BRIGHTNESS -> {
                cachedIntensity = GlyphRenderer.intensity(store)
                restartTick(forceFrame = false)
            }
            PatternStore.KEY_CAROUSEL_REDISPLAY -> restartTick()
            PatternStore.KEY_SELECTED, PatternStore.KEY_CUSTOM -> {
                val app = applicationContext
                launchWidgetWork(TAG) {
                    GlyphStatusWidget.refresh(app)
                }
                restartTick()
            }
            PatternStore.KEY_PERSONAL_ANIMATION, PatternStore.KEY_CUSTOM_ANIMATION_REVISION -> {
                reloadAnimation("custom_animation")
                restartTick(forceFrame = false)
                GlyphStatusWidget.refresh(applicationContext)
            }
            else -> when {
                key?.startsWith(PatternStore.KEY_NOTIFICATION_LAST_PREFIX) == true -> Unit
                key?.startsWith(PatternStore.KEY_VARIANT_PREFIX) == true -> {
                    reloadAnimation(key.removePrefix(PatternStore.KEY_VARIANT_PREFIX))
                    restartTick(forceFrame = false)
                }
                else -> {
                    chargingShown = store.chargingTriggerActive(batteryState)
                    triggerCheckedAt = 0L
                    brokenAnimations.clear()
                    scheduleTriggerAlarm()
                    restartTick(forceFrame = false)
                    GlyphStatusWidget.refresh(applicationContext)
                }
            }
        }
    }

    private fun syncNotification() {
        val until = store.notificationUntil
        val alert = store.activeNotificationId(until = until)?.let { it to until }
        if (alert == observedNotification) return
        val previousId = observedNotification?.first
        observedNotification = alert
        val id = alert?.first
        updateNotificationWakeLock(id)
        if (id != null && id == previousId && (activeAnimationId == id || loadingAnimationId == id)) resetAnimation()
        restartTick(forceFrame = false)
    }

    private fun reloadAnimation(id: String) {
        brokenAnimations.remove(id)
        triggerCheckedAt = 0L
        if (activeAnimationId == id || loadingAnimationId == id) resetAnimation()
    }

    private fun updateNotificationWakeLock(notification: String?) {
        if (notification != null && (systemToyBound || widgetPlayback)) {
            val remaining = (store.notificationUntil - System.currentTimeMillis())
                .coerceIn(0L, PatternStore.NOTIFICATION_DURATION_MS)
            if (remaining > 0L) wakeLock.acquire(remaining + WAKE_LOCK_SLACK_MS)
        } else if (wakeLock.isHeld) {
            wakeLock.release()
        }
    }

    private val callback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val current = manager ?: return
            try {
                registeredPhone3 = GlyphDevice.isPhone3(store)
                registered = current.register(GlyphDevice.registerId(registeredPhone3))
                if (registered) {
                    scheduleTriggerAlarm()
                    val until = store.notificationUntil
                    val id = store.activeNotificationId(until = until)
                    observedNotification = id?.let { it to until }
                    updateNotificationWakeLock(id)
                    restartTick()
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
            lastSentFrame = null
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
        if (intent?.action == ACTION_WIDGET_DISPLAY) return WidgetBinder()
        startSystemToy()
        return messenger.binder
    }

    override fun onRebind(intent: Intent?) {
        if (intent?.action != ACTION_WIDGET_DISPLAY) startSystemToy()
    }

    private fun startSystemToy() {
        systemToyBound = true
        prepareDisplay()
        if (registered) scheduleTriggerAlarm()
        // Android can drop the listener during an update.
        runCatching {
            NotificationListenerService.requestRebind(ComponentName(this, GlyphNotificationService::class.java))
        }
    }

    private inner class WidgetBinder : Binder() {
        fun show() {
            if (!store.preferences.contains(PatternStore.KEY_CAROUSEL_SESSION)) {
                stopCarouselDisplay(applicationContext)
                return
            }
            widgetPlayback = true
            pausedForLock = false
            prepareDisplay()
            restartTick()
        }

        fun finish() = endWidgetPlayback()
    }

    private fun endWidgetPlayback() {
        if (!widgetPlayback) return
        widgetPlayback = false
        pausedForLock = false
        resumeAt = null
        releaseDisplayWakeLock()
        if (!store.foregroundPreviewActive) {
            runCatching { manager?.closeAppMatrix() }
            runCatching { manager?.turnOff() }
            toyFrameShown = false
        }
        if (systemToyBound) {
            restartTick()
        } else {
            cleanup()
        }
    }

    private fun pauseForLock() {
        if (pausedForLock) return
        pausedForLock = true
        val selected = store.selectedId
        resumeAt = animationPlayer?.takeIf { activeAnimationId == selected }
            ?.let { selected to it.position(SystemClock.elapsedRealtime()) }
        GlyphListWidget.pauseShuffle(applicationContext)
    }

    private fun resumeAfterLock() {
        if (pausedForLock) {
            pausedForLock = false
            GlyphListWidget.resumeShuffle(applicationContext)
        }
        if (manager == null) connect() else restartTick()
    }

    private fun prepareDisplay() {
        if (!listening) {
            cachedIntensity = GlyphRenderer.intensity(store)
            store.preferences.registerOnSharedPreferenceChangeListener(prefListener)
            listening = true
        }
        if (!receiverRegistered) {
            screenInteractive = getSystemService(PowerManager::class.java)?.isInteractive == true
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(ACTION_TRIGGER_EDGE)
            }
            // ACTION_BATTERY_CHANGED is sticky, so registration returns the current state.
            batteryState = registerReceiver(systemReceiver, filter, RECEIVER_NOT_EXPORTED)
            chargingShown = store.chargingTriggerActive(batteryState)
            receiverRegistered = true
        }
        if (manager == null) connect()
    }

    private fun connect() {
        val allowWidgetWhileLocked = widgetPlayback && GlyphListWidget.showWhenLocked(applicationContext)
        if (manager != null || store.foregroundPreviewActive ||
            (!systemToyBound && !(widgetPlayback && (screenInteractive || allowWidgetWhileLocked)))
        ) return
        try {
            manager = GlyphMatrixManager.getInstance(applicationContext).also { it.init(callback) }
        } catch (e: Exception) {
            manager = null
            Log.e(TAG, "Could not initialize Glyph Matrix", e)
        }
    }

    /** Clears both layers: a frame left behind (often a notification's) would stay on the Glyph. */
    private fun disconnect() {
        releaseDisplayWakeLock()
        tickHandler.removeCallbacks(tick)
        val current = manager
        manager = null
        registered = false
        lastSentFrame = null
        if (current != null) {
            if (widgetPlayback) runCatching { current.closeAppMatrix() }
            runCatching { current.turnOff() }.onFailure { Log.w(TAG, "Could not clear the Glyph", it) }
            toyFrameShown = false
            runCatching { current.unInit() }.onFailure { Log.w(TAG, "Could not disconnect the Glyph", it) }
        }
    }

    /** Sends a frame unless it is identical to the one already showing (every send is an IPC). */
    private fun send(frame: IntArray) {
        val current = manager ?: return
        if (registeredPhone3 != GlyphDevice.isPhone3(store)) return
        try {
            if (lastSentFrame?.contentEquals(frame) != true) {
                if (widgetPlayback && screenInteractive) {
                    if (toyFrameShown) {
                        current.turnOff()
                        toyFrameShown = false
                    }
                    current.setAppMatrixFrame(frame)
                } else {
                    current.setMatrixFrame(frame)
                    toyFrameShown = true
                }
                lastSentFrame = frame
            }
        } catch (e: Exception) {
            lastSentFrame = null
            Log.e(TAG, "Unable to show AOD Glyph frame", e)
        }
    }

    /** The real-time clock; redrawn by the minute tick. */
    private fun showClock() {
        resetAnimation()
        send(GlyphRenderer.patternFrame(DynamicGlyphPatterns.clock(), store, cachedIntensity))
    }

    private fun showCharging() {
        resetAnimation()
        val percent = batteryState?.let { PatternStore.batteryPercent(it) } ?: 0
        send(GlyphRenderer.patternFrame(DynamicGlyphPatterns.charging(percent), store, cachedIntensity))
    }

    /**
     * Shows [override] if it loads, else the selected design, else the pixel-editor design.
     * Returns the animation player in use, or null for the still pixel-editor design.
     */
    private fun show(override: String?, selected: String): GlyphAnimationPlayer? {
        if (override != null) {
            animationFor(override)?.let { return it }
            if (loadingAnimationId == override) return null
        }
        if (selected != "custom") {
            if (GlyphPatterns.isLive(selected)) {
                showClock()
                return null
            }
            animationFor(selected)?.let { return it }
            if (loadingAnimationId == selected) return null
        }
        resetAnimation()
        send(GlyphRenderer.patternFrame(store.custom(), store, cachedIntensity))
        return null
    }

    /** Keeps the last frame visible while work for the higher-priority animation is pending. */
    private fun animationFor(id: String): GlyphAnimationPlayer? {
        if (id in brokenAnimations) return null
        val player = animationPlayer?.takeIf { activeAnimationId == id }
        if (player != null) {
            resumeAt?.takeIf { !pausedForLock && it.first == id }?.let {
                player.seek(SystemClock.elapsedRealtime(), it.second)
                resumeAt = null
            }
            val frame = GlyphRenderer.animationFrame(player.frameAt(SystemClock.elapsedRealtime()), store, cachedIntensity)
            if (frame != null) {
                if (loadingAnimationId != null) cancelAnimationLoad()
                send(frame)
                return player
            }
            resetAnimation()
        }
        if (loadingAnimationId == id) return null
        cancelAnimationLoad()
        loadingAnimationId = id
        val phone3 = GlyphDevice.isPhone3(store)
        val personalId = store.activePersonalAnimationId.takeIf { id == "custom_animation" }
        animationLoad = animationScope.launch {
            val loaded = try {
                withContext(Dispatchers.IO) {
                    GlyphAnimationPlayer(GlyphAnimationCatalog.load(applicationContext, id))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Glyph animation $id could not be loaded", e)
                null
            }
            loadingAnimationId = null
            animationLoad = null
            if (GlyphDevice.isPhone3(store) == phone3 &&
                (id != "custom_animation" || store.activePersonalAnimationId == personalId)) {
                if (loaded == null) {
                    brokenAnimations += id
                    triggerCheckedAt = 0L
                } else {
                    activeAnimationId = id
                    animationPlayer = loaded
                }
            }
            // A notification or trigger may have ended while loading.
            restartTick(forceFrame = false)
        }
        return null
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (intent?.action == ACTION_WIDGET_DISPLAY) {
            endWidgetPlayback()
        } else {
            if (!widgetPlayback) cleanup()
            systemToyBound = false
        }
        return true
    }

    override fun onDestroy() {
        cleanup()
        animationScope.cancel()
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
        observedNotification = null
        triggerBoundaryAt = null
        alarmManager.cancel(triggerAlarm)
        if (wakeLock.isHeld) wakeLock.release()
        releaseDisplayWakeLock()
        disconnect()
    }

    companion object {
        private const val ACTION_WIDGET_DISPLAY = "dev.personal.glyphlab.WIDGET_DISPLAY"
        private var widgetConnection: ServiceConnection? = null
        private var widgetBinder: WidgetBinder? = null

        /** Keeps an app-mode display connection while the Carousel owns the selection. */
        internal fun showFromCarousel(context: Context) {
            val app = context.applicationContext
            app.mainExecutor.execute {
                if (!PatternStore(app).preferences.contains(PatternStore.KEY_CAROUSEL_SESSION)) return@execute
                if (widgetConnection == null) {
                    val connection = object : ServiceConnection {
                        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                            if (widgetConnection !== this) return
                            widgetBinder = binder as? WidgetBinder
                            widgetBinder?.show()
                        }

                        override fun onServiceDisconnected(name: ComponentName) {
                            if (widgetConnection === this) {
                                widgetConnection = null
                                widgetBinder = null
                            }
                        }
                    }
                    widgetConnection = connection
                    val bound = runCatching {
                        app.bindService(
                            Intent(app, GlyphToyService::class.java).setAction(ACTION_WIDGET_DISPLAY),
                            connection,
                            BIND_AUTO_CREATE,
                        )
                    }.getOrDefault(false)
                    if (!bound) {
                        widgetConnection = null
                        return@execute
                    }
                } else {
                    widgetBinder?.show()
                }
            }
        }

        private fun stopCarouselDisplay(context: Context) {
            val connection = widgetConnection ?: return
            val binder = widgetBinder
            widgetConnection = null
            widgetBinder = null
            binder?.finish()
            runCatching { context.unbindService(connection) }
        }

        private const val TAG = "PersonalGlyphToy"
        const val MIN_FRAME_MS = 16L
        const val TRIGGER_CACHE_MS = 5_000L
        const val CHARGING_BLINK_MS = 500L
        private val REPAINT_AFTER_POWER_MS = longArrayOf(3_000L, 6_000L, 10_000L)
        const val MINUTE_MS = 60_000L
        const val MINUTE_ALIGN_SLACK_MS = 50L
        const val WAKE_LOCK_SLACK_MS = 1_000L
        const val TRIGGER_ALARM_SLACK_MS = 500L
        const val ACTION_TRIGGER_EDGE = "dev.personal.glyphlab.GLYPH_TRIGGER_EDGE"
    }
}
