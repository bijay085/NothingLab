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
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphToy

/** A single AOD Glyph Toy: the selected preset or custom artwork. */
class GlyphToyService : Service() {
    private val store by lazy { PatternStore(applicationContext) }
    private var manager: GlyphMatrixManager? = null
    private var registered = false
    private var listening = false
    private var batteryReceiverRegistered = false
    private var rotationDegrees = 0
    private var activeAnimationId: String? = null
    private var animationPlayer: GlyphAnimationPlayer? = null
    private var lastOverrideId: String? = null
    private val tickHandler = Handler(Looper.getMainLooper())
    private val dynamicIds = setOf("battery", "volume", "day_progress")
    private val tick = object : Runnable {
        override fun run() {
            if (!registered) return
            val rotating = isRotating()
            val notificationId = store.activeNotificationId() ?: when {
                store.whatsappNotificationActive -> WHATSAPP_ANIMATION_ID
                store.gmailNotificationActive -> GMAIL_ANIMATION_ID
                store.instagramNotificationActive -> INSTAGRAM_ANIMATION_ID
                store.facebookNotificationActive -> FACEBOOK_ANIMATION_ID
                store.messengerNotificationActive -> MESSENGER_ANIMATION_ID
                store.discordNotificationActive -> DISCORD_ANIMATION_ID
                store.googleNotificationActive -> GOOGLE_ANIMATION_ID
                store.xboxNotificationActive -> XBOX_ANIMATION_ID
                store.youtubeNotificationActive -> YOUTUBE_ANIMATION_ID
                store.redditNotificationActive -> REDDIT_ANIMATION_ID
                store.viberNotificationActive -> VIBER_ANIMATION_ID
                store.outlookNotificationActive -> OUTLOOK_ANIMATION_ID
                store.xNotificationActive -> X_ANIMATION_ID
                store.workTriggerActive -> WORK_TRIGGER_ANIMATION_ID
                store.coffeeTriggerActive -> COFFEE_TRIGGER_ANIMATION_ID
                store.cigaretteTriggerActive -> CIGARETTE_PUFF_TRIGGER_ANIMATION_ID
                    store.weightTrainingTriggerActive -> WEIGHT_TRAINING_TRIGGER_ANIMATION_ID
                    store.nightNightTriggerActive -> NIGHT_NIGHT_TRIGGER_ANIMATION_ID
                else -> null
            }
            val notificationActive = notificationId != null
            val animatedOverride = notificationId?.let { GlyphAnimationCatalog.find(it) != null } == true
            val chargingActive = store.chargingTriggerActive &&
                !store.workTriggerActive && !store.coffeeTriggerActive &&
                !store.cigaretteTriggerActive
            val overrideChanged = notificationId != lastOverrideId
            lastOverrideId = notificationId
            val activeId = notificationId ?: store.selectedId
            val animated = GlyphAnimationCatalog.find(activeId) != null
        if (notificationActive || chargingActive || overrideChanged || rotating || animated ||
            (store.selectedId in dynamicIds)
        ) redraw()
            val delay = when {
                animatedOverride -> DEFAULT_ANIMATION_FRAME_MS
                notificationActive -> animationPlayer?.frameAt(System.currentTimeMillis())?.durationMs
                    ?: DEFAULT_ANIMATION_FRAME_MS
                chargingActive -> 500L
                rotating -> ROTATION_INTERVAL_MS
                animated -> animationPlayer?.frameAt(System.currentTimeMillis())?.durationMs
                    ?: DEFAULT_ANIMATION_FRAME_MS
                else -> DYNAMIC_INTERVAL_MS
            }
            tickHandler.postDelayed(this, delay)
        }
    }

    // Battery/clock faces are orientation-sensitive (numerals, fill direction), so rotation never
    // applies to them even if a stale preference says otherwise.
    private fun isRotating(): Boolean = store.continuousRotation() && (store.selectedId !in dynamicIds)

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            activeAnimationId = null
            animationPlayer = null
            if (!store.chargingTriggerActive && store.selectedId == "charging_trigger") {
                store.selectedId = "custom"
            }
            redraw()
            if (GlyphAnimationCatalog.find(store.selectedId) != null || store.activeNotificationId() != null) {
                tickHandler.removeCallbacks(tick)
                tickHandler.post(tick)
            }
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PatternStore.KEY_FOREGROUND_PREVIEW) {
            if (!store.foregroundPreviewActive) redraw()
        } else if (key == PatternStore.KEY_WHATSAPP_ALERT_UNTIL ||
            key == PatternStore.KEY_GMAIL_ALERT_UNTIL ||
            key == PatternStore.KEY_INSTAGRAM_ALERT_UNTIL ||
            key == PatternStore.KEY_FACEBOOK_ALERT_UNTIL ||
            key == PatternStore.KEY_MESSENGER_ALERT_UNTIL ||
            key == PatternStore.KEY_DISCORD_ALERT_UNTIL ||
            key == PatternStore.KEY_GOOGLE_ALERT_UNTIL ||
            key == PatternStore.KEY_XBOX_ALERT_UNTIL ||
            key == PatternStore.KEY_YOUTUBE_ALERT_UNTIL ||
            key == PatternStore.KEY_REDDIT_ALERT_UNTIL ||
            key == PatternStore.KEY_VIBER_ALERT_UNTIL ||
            key == PatternStore.KEY_OUTLOOK_ALERT_UNTIL ||
            key == PatternStore.KEY_X_ALERT_UNTIL) {
            activeAnimationId = null
            animationPlayer = null
            if (registered) {
                manager?.let { current ->
                    GlyphRenderer.sendFromToy(
                        current,
                        store,
                        0,
                    )
                }
                tickHandler.postDelayed({ redraw() }, NOTIFICATION_FLASH_MS)
            }
        } else if (key == PatternStore.KEY_WHATSAPP_ALERTS_ENABLED ||
            key == PatternStore.KEY_GMAIL_ALERTS_ENABLED ||
            key == PatternStore.KEY_INSTAGRAM_ALERTS_ENABLED ||
            key == PatternStore.KEY_FACEBOOK_ALERTS_ENABLED ||
            key == PatternStore.KEY_MESSENGER_ALERTS_ENABLED ||
            key == PatternStore.KEY_DISCORD_ALERTS_ENABLED ||
            key == PatternStore.KEY_GOOGLE_ALERTS_ENABLED ||
            key == PatternStore.KEY_XBOX_ALERTS_ENABLED ||
            key == PatternStore.KEY_YOUTUBE_ALERTS_ENABLED ||
            key == PatternStore.KEY_REDDIT_ALERTS_ENABLED ||
            key == PatternStore.KEY_VIBER_ALERTS_ENABLED ||
            key == PatternStore.KEY_OUTLOOK_ALERTS_ENABLED ||
            key == PatternStore.KEY_X_ALERTS_ENABLED ||
            key == PatternStore.KEY_COFFEE_TRIGGER_ENABLED ||
            key == PatternStore.KEY_COFFEE_SCHEDULE ||
            key == PatternStore.KEY_WORK_TRIGGER_ENABLED ||
            key == PatternStore.KEY_WORK_SCHEDULE ||
            key == PatternStore.KEY_CIGARETTE_TRIGGER_ENABLED ||
            key == PatternStore.KEY_CIGARETTE_SCHEDULE ||
            key == PatternStore.KEY_CHARGING_TRIGGER_ENABLED ||
            key == PatternStore.KEY_CHARGING_LIMIT ||
            key == PatternStore.KEY_WEIGHT_TRAINING_TRIGGER_ENABLED ||
            key == PatternStore.KEY_WEIGHT_TRAINING_SCHEDULE ||
            key == PatternStore.KEY_NIGHT_NIGHT_TRIGGER_ENABLED ||
            key == PatternStore.KEY_NIGHT_NIGHT_SCHEDULE ||
            key == PatternStore.KEY_SELECTED || key == PatternStore.KEY_BRIGHTNESS ||
            key == PatternStore.KEY_CUSTOM || key == PatternStore.KEY_CHARGE_BLINK_SEC ||
            key?.startsWith(PatternStore.KEY_CONTINUOUS_ROTATION_PREFIX) == true
        ) {
            activeAnimationId = null
            animationPlayer = null
            redraw()
            if (store.activeNotificationId() != null || store.chargingTriggerActive) {
                tickHandler.removeCallbacks(tick)
                tickHandler.post(tick)
            }
        }
    }

    private val callback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val current = manager ?: return
            try {
                if (!current.register(Glyph.DEVICE_25111p)) {
                    registered = false
                    Log.e(TAG, "Phone rejected Glyph Matrix registration")
                    return
                }
                registered = true
                redraw()
                tickHandler.removeCallbacks(tick)
                tickHandler.postDelayed(tick, if (isRotating()) ROTATION_INTERVAL_MS else DYNAMIC_INTERVAL_MS)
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
                redraw()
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
            registerReceiver(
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

    private fun redraw() {
        if (!registered || store.foregroundPreviewActive) return
        manager?.let {
            try {
                val animationId = store.activeNotificationId() ?: when {
                    store.whatsappNotificationActive -> WHATSAPP_ANIMATION_ID
                    store.gmailNotificationActive -> GMAIL_ANIMATION_ID
                    store.instagramNotificationActive -> INSTAGRAM_ANIMATION_ID
                    store.facebookNotificationActive -> FACEBOOK_ANIMATION_ID
                    store.messengerNotificationActive -> MESSENGER_ANIMATION_ID
                    store.discordNotificationActive -> DISCORD_ANIMATION_ID
                    store.googleNotificationActive -> GOOGLE_ANIMATION_ID
                    store.xboxNotificationActive -> XBOX_ANIMATION_ID
                    store.youtubeNotificationActive -> YOUTUBE_ANIMATION_ID
                    store.redditNotificationActive -> REDDIT_ANIMATION_ID
                    store.viberNotificationActive -> VIBER_ANIMATION_ID
                    store.outlookNotificationActive -> OUTLOOK_ANIMATION_ID
                    store.xNotificationActive -> X_ANIMATION_ID
                    store.workTriggerActive -> WORK_TRIGGER_ANIMATION_ID
                    store.coffeeTriggerActive -> COFFEE_TRIGGER_ANIMATION_ID
                    store.cigaretteTriggerActive -> CIGARETTE_PUFF_TRIGGER_ANIMATION_ID
                        store.weightTrainingTriggerActive -> WEIGHT_TRAINING_TRIGGER_ANIMATION_ID
                    store.nightNightTriggerActive -> NIGHT_NIGHT_TRIGGER_ANIMATION_ID
                    else -> store.selectedId
                }
                val charging = store.chargingTriggerActive &&
                    !store.workTriggerActive && !store.coffeeTriggerActive &&
                    !store.cigaretteTriggerActive
                if (charging) {
                    activeAnimationId = null
                    animationPlayer = null
                    rotationDegrees = 0
                    GlyphRenderer.sendPatternFromToy(
                        it,
                        DynamicGlyphPatterns.charging(applicationContext),
                        store,
                    )
                } else {
                    val animation = GlyphAnimationCatalog.find(animationId)
                    rotationDegrees = 0
                    if (animation != null) {
                    if (activeAnimationId != animationId) {
                        activeAnimationId = animationId
                        animationPlayer = GlyphAnimationPlayer(GlyphAnimationCatalog.load(this, animationId))
                        animationPlayer?.reset(System.currentTimeMillis())
                    }
                    animationPlayer?.let { player ->
                        GlyphRenderer.sendAnimationFrameFromToy(
                            it,
                            player.frameAt(System.currentTimeMillis()),
                            store,
                        )
                    }
                } else {
                    activeAnimationId = null
                    animationPlayer = null
                    rotationDegrees = if (isRotating()) {
                        (rotationDegrees + ROTATION_STEP_DEGREES) % 360
                    } else {
                        0
                    }
                    GlyphRenderer.sendFromToy(it, store, rotationDegrees)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unable to show AOD Glyph frame", e)
            }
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
        tickHandler.removeCallbacks(tick)
        lastOverrideId = null
        if (listening) {
            store.preferences.unregisterOnSharedPreferenceChangeListener(prefListener)
            listening = false
        }
        if (batteryReceiverRegistered) {
            unregisterReceiver(batteryReceiver)
            batteryReceiverRegistered = false
        }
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
        const val NOTIFICATION_FLASH_MS = 120L
        const val WHATSAPP_ANIMATION_ID = "whatsapp_notification"
        const val GMAIL_ANIMATION_ID = "gmail_notification"
        const val INSTAGRAM_ANIMATION_ID = "instagram_notification"
        const val FACEBOOK_ANIMATION_ID = "facebook_notification"
        const val MESSENGER_ANIMATION_ID = "messenger_notification"
        const val DISCORD_ANIMATION_ID = "discord_notification"
        const val GOOGLE_ANIMATION_ID = "google_notification"
        const val XBOX_ANIMATION_ID = "xbox_notification"
        const val YOUTUBE_ANIMATION_ID = "youtube_notification"
        const val REDDIT_ANIMATION_ID = "reddit_notification"
        const val VIBER_ANIMATION_ID = "viber_notification"
        const val OUTLOOK_ANIMATION_ID = "outlook_notification"
        const val X_ANIMATION_ID = "x_notification"
        const val COFFEE_TRIGGER_ANIMATION_ID = "coffee_trigger"
        const val WORK_TRIGGER_ANIMATION_ID = "work_notification_trigger"
        const val CIGARETTE_PUFF_TRIGGER_ANIMATION_ID = "cigarette_puff_trigger"
        const val WEIGHT_TRAINING_TRIGGER_ANIMATION_ID = "weight_training_trigger"
        const val NIGHT_NIGHT_TRIGGER_ANIMATION_ID = "night_night_trigger"
    }
}
