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
    private val tickHandler = Handler(Looper.getMainLooper())
    private val dynamicIds = setOf("battery", "volume", "day_progress")
    private val tick = object : Runnable {
        override fun run() {
            if (!registered) return
            val rotating = isRotating()
            if (rotating || store.selectedId in dynamicIds) redraw()
            tickHandler.postDelayed(this, if (rotating) ROTATION_INTERVAL_MS else DYNAMIC_INTERVAL_MS)
        }
    }

    // Battery/clock faces are orientation-sensitive (numerals, fill direction), so rotation never
    // applies to them even if a stale preference says otherwise.
    private fun isRotating(): Boolean = store.continuousRotation() && store.selectedId !in dynamicIds

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (store.selectedId == "battery") redraw()
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PatternStore.KEY_SELECTED || key == PatternStore.KEY_BRIGHTNESS ||
            key == PatternStore.KEY_CUSTOM || key == PatternStore.KEY_CHARGE_BLINK_SEC ||
            key?.startsWith(PatternStore.KEY_CONTINUOUS_ROTATION_PREFIX) == true
        ) redraw()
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
        if (!registered) return
        manager?.let {
            try {
                if (isRotating()) rotationDegrees = (rotationDegrees + ROTATION_STEP_DEGREES) % 360
                else rotationDegrees = 0
                GlyphRenderer.sendFromToy(applicationContext, it, store, rotationDegrees)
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
    }
}
