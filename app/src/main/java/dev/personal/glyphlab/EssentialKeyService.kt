package dev.personal.glyphlab

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.Toast

/**
 * Recognizes the Essential Key while it is pressed and runs the action chosen for the gesture.
 * Key events are only consumed when they belong to that key; every other key is passed on.
 */
class EssentialKeyService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { EssentialKeyStore(this) }
    private val audio by lazy(LazyThreadSafetyMode.NONE) {
        getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val vibrator by lazy(LazyThreadSafetyMode.NONE) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    }
    private val keyguard by lazy(LazyThreadSafetyMode.NONE) {
        getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }

    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null
    private var torchOn = false
    private var scanCode = -1

    private var keyDown = false
    private var longPressFired = false
    private var taps = 0
    private var openPanel: SystemPanel? = null

    private enum class SystemPanel { NOTIFICATIONS, QUICK_SETTINGS }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) torchOn = enabled
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) torchOn = false
        }
    }

    private val longPressRunnable = Runnable {
        if (!keyDown) return@Runnable
        longPressFired = true
        taps = 0
        handler.removeCallbacks(singleTapRunnable)
        perform(EssentialGesture.LONG)
    }

    private val singleTapRunnable = Runnable {
        val pending = taps
        taps = 0
        if (pending == 1) perform(EssentialGesture.SINGLE)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        requestKeyFiltering()
        scanCode = store.scanCode
        if (store.waitingForAccessibility) {
            store.waitingForAccessibility = false
            Toast.makeText(
                this,
                "Accessibility access is on. Go back to Nothing Lab for the next instruction.",
                Toast.LENGTH_LONG,
            ).show()
        }
        val manager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        cameraManager = manager
        torchCameraId = manager?.let(::findTorchCamera)
        attempt { manager?.registerTorchCallback(torchCallback, handler) }
    }

    private fun requestKeyFiltering() {
        val current = serviceInfo ?: return
        val flags = AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
            AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        if ((current.flags and flags) != flags) {
            current.flags = current.flags or flags
            serviceInfo = current
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = clearPendingGestures()

    override fun onDestroy() {
        clearPendingGestures()
        attempt { cameraManager?.unregisterTorchCallback(torchCallback) }
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (scanCode < 0) scanCode = store.scanCode
        if (event.scanCode != scanCode) return super.onKeyEvent(event)

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount > 0 || keyDown) return true
                handler.removeCallbacks(singleTapRunnable)
                handler.removeCallbacks(longPressRunnable)
                keyDown = true
                longPressFired = false
                handler.postDelayed(longPressRunnable, LONG_PRESS_MS)
            }

            KeyEvent.ACTION_UP -> {
                if (event.isCanceled) {
                    clearPendingGestures()
                    return true
                }
                if (!keyDown) return true
                keyDown = false
                handler.removeCallbacks(longPressRunnable)
                if (longPressFired) {
                    longPressFired = false
                    return true
                }
                taps++
                if (taps >= 2) {
                    taps = 0
                    handler.removeCallbacks(singleTapRunnable)
                    perform(EssentialGesture.DOUBLE)
                } else {
                    handler.removeCallbacks(singleTapRunnable)
                    handler.postDelayed(singleTapRunnable, DOUBLE_PRESS_MS)
                }
            }

            else -> return super.onKeyEvent(event)
        }
        return true
    }

    private fun clearPendingGestures() {
        handler.removeCallbacks(longPressRunnable)
        handler.removeCallbacks(singleTapRunnable)
        keyDown = false
        longPressFired = false
        taps = 0
    }

    private fun perform(gesture: EssentialGesture) {
        val useLocked = keyguard?.isKeyguardLocked == true && store.lockedActionsEnabled
        val action = if (useLocked) store.lockedAction(gesture) else store.action(gesture)
        if (action == EssentialAction.DO_NOTHING) return
        haptic()
        when (action) {
            EssentialAction.DO_NOTHING -> Unit
            EssentialAction.LAUNCH_APP -> {
                store.appPackage(gesture)?.let(::launchApp)
            }
            EssentialAction.OPEN_CAMERA -> openCamera()
            EssentialAction.TORCH -> toggleTorch()
            EssentialAction.RINGER -> toggleRinger()
            EssentialAction.RINGER_CYCLE -> cycleRinger()
            EssentialAction.DND_TOGGLE -> toggleDnd()
            EssentialAction.SCREENSHOT ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            EssentialAction.SHADE -> togglePanel(SystemPanel.NOTIFICATIONS)
            EssentialAction.QUICK_SETTINGS -> togglePanel(SystemPanel.QUICK_SETTINGS)
            EssentialAction.ASSISTANT -> openAssistant()
            EssentialAction.VOICE_RECORDER -> openVoiceRecorder()
            EssentialAction.OPEN_WIFI_SETTINGS -> openSettingsPage("android.settings.WIFI_SETTINGS")
            EssentialAction.OPEN_BLUETOOTH_SETTINGS -> openSettingsPage("android.settings.BLUETOOTH_SETTINGS")
            EssentialAction.OPEN_SOUND_SETTINGS -> openSettingsPage("android.settings.SOUND_SETTINGS")
            EssentialAction.OPEN_DISPLAY_SETTINGS -> openSettingsPage("android.settings.DISPLAY_SETTINGS")
            EssentialAction.OPEN_BATTERY_SETTINGS -> openSettingsPage("android.settings.BATTERY_SAVER_SETTINGS")
            EssentialAction.OPEN_ACCESSIBILITY_SETTINGS -> openSettingsPage("android.settings.ACCESSIBILITY_SETTINGS")
            EssentialAction.BACK ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            EssentialAction.HOME ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            EssentialAction.RECENTS ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            EssentialAction.LOCK_SCREEN ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            EssentialAction.POWER_MENU ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            EssentialAction.PLAY_PAUSE -> sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            EssentialAction.PREVIOUS_TRACK -> sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            EssentialAction.NEXT_TRACK -> sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            EssentialAction.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
            EssentialAction.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
        }
    }

    private fun openCamera() {
        if (tryStartActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))) return
        tryStartActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
    }

    private fun findTorchCamera(manager: CameraManager): String? = runCatching {
        val ids = manager.cameraIdList
        ids.firstOrNull { id ->
            val characteristics = manager.getCameraCharacteristics(id)
            characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                characteristics.get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_BACK
        } ?: ids.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    private fun toggleTorch() {
        val manager = cameraManager ?: return
        val cameraId = torchCameraId ?: return
        val next = !torchOn
        try {
            manager.setTorchMode(cameraId, next)
            torchOn = next
        } catch (_: CameraAccessException) {
            Toast.makeText(this, "Could not access the flashlight. Try again.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Allow camera access for Nothing Lab to use the flashlight.", Toast.LENGTH_LONG).show()
        } catch (_: IllegalArgumentException) {
            Toast.makeText(this, "Flashlight is unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleRinger() {
        val manager = audio ?: return
        attempt {
            manager.ringerMode = if (manager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                AudioManager.RINGER_MODE_VIBRATE
            } else {
                AudioManager.RINGER_MODE_NORMAL
            }
        }
    }

    private fun cycleRinger() {
        val manager = audio ?: return
        val current = manager.ringerMode
        val canSilence = hasDndAccess(this)
        val next = when (current) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> if (canSilence) {
                AudioManager.RINGER_MODE_SILENT
            } else {
                AudioManager.RINGER_MODE_NORMAL
            }
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        if (current == AudioManager.RINGER_MODE_VIBRATE && !canSilence) {
            Toast.makeText(
                this,
                "Allow Do Not Disturb access in Nothing Lab to use silent mode.",
                Toast.LENGTH_SHORT,
            ).show()
        }
        attempt { manager.ringerMode = next }
    }

    private fun adjustVolume(direction: Int) {
        val manager = audio ?: return
        attempt {
            manager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI,
            )
        }
    }

    private fun toggleDnd() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (!hasDndAccess(this)) {
            Toast.makeText(
                this,
                "Allow Do Not Disturb access in Nothing Lab settings.",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        attempt {
            val enabling = manager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
            manager.setInterruptionFilter(
                if (enabling) {
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY
                } else {
                    NotificationManager.INTERRUPTION_FILTER_ALL
                },
            )
        }
    }

    private fun openAssistant() {
        if (tryStartActivity(Intent(Intent.ACTION_ASSIST).addCategory(Intent.CATEGORY_DEFAULT))) return
        if (!tryStartActivity(Intent(Intent.ACTION_VOICE_COMMAND))) {
            Toast.makeText(this, "No assistant found.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openVoiceRecorder() {
        if (!tryStartActivity(Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION))) {
            Toast.makeText(this, "No voice recorder found.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettingsPage(action: String) {
        if (!tryStartActivity(Intent(action))) {
            Toast.makeText(this, "Could not open settings.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun togglePanel(panel: SystemPanel) {
        if (isSystemPanelOpen()) {
            if (openPanel == null || openPanel == panel) {
                if (performGlobalAction(AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)) {
                    openPanel = null
                    return
                }
            }
        }
        val action = when (panel) {
            SystemPanel.NOTIFICATIONS -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            SystemPanel.QUICK_SETTINGS -> AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
        }
        if (performGlobalAction(action)) openPanel = panel
    }

    private fun isSystemPanelOpen(): Boolean {
        val active = windows.firstOrNull { it.isActive } ?: return false
        if (active.type != AccessibilityWindowInfo.TYPE_SYSTEM) return false
        val root = active.root ?: return false
        if (root.packageName?.toString() != "com.android.systemui") return false
        val bounds = Rect()
        root.getBoundsInScreen(bounds)
        val display = resources.displayMetrics
        return bounds.width() >= display.widthPixels * 0.9f &&
            bounds.height() >= display.heightPixels * 0.5f
    }

    private fun sendMediaKey(keyCode: Int) {
        val manager = audio ?: return
        attempt {
            manager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            manager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null || !tryStartActivity(intent)) {
            Toast.makeText(this, "Could not open the selected app. Choose another app.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun haptic() {
        val device = vibrator ?: return
        attempt {
            device.vibrate(VibrationEffect.createOneShot(HAPTIC_MS, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun tryStartActivity(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            startActivity(intent)
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private inline fun attempt(block: () -> Unit) {
        try {
            block()
        } catch (_: RuntimeException) {
        }
    }

    private companion object {
        const val DOUBLE_PRESS_MS = 300L
        const val LONG_PRESS_MS = 500L
        const val HAPTIC_MS = 18L
    }
}
