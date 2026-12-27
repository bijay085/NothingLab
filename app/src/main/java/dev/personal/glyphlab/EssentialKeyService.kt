package dev.personal.glyphlab

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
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

    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null
    private var torchOn = false
    private var scanCode = -1

    private var keyDown = false
    private var longPressFired = false
    private var taps = 0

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
        val manager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        cameraManager = manager
        torchCameraId = manager?.let(::findTorchCamera)
        attempt { manager?.registerTorchCallback(torchCallback, handler) }
    }

    private fun requestKeyFiltering() {
        val current = serviceInfo ?: return
        val flag = AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        if ((current.flags and flag) == 0) {
            current.flags = current.flags or flag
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
                if (event.repeatCount > 0) return true
                handler.removeCallbacks(singleTapRunnable)
                handler.removeCallbacks(longPressRunnable)
                keyDown = true
                longPressFired = false
                handler.postDelayed(longPressRunnable, LONG_PRESS_MS)
            }

            KeyEvent.ACTION_UP -> {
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
        val action = store.action(gesture)
        if (action == EssentialAction.DO_NOTHING) return
        haptic()
        when (action) {
            EssentialAction.DO_NOTHING -> Unit
            EssentialAction.OPEN_CAMERA -> openCamera()
            EssentialAction.TORCH -> toggleTorch()
            EssentialAction.RINGER -> toggleRinger()
            EssentialAction.SCREENSHOT ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            EssentialAction.SHADE ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            EssentialAction.QUICK_SETTINGS ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            EssentialAction.BACK ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            EssentialAction.HOME ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            EssentialAction.RECENTS ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            EssentialAction.SPLIT_SCREEN ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            EssentialAction.LOCK_SCREEN ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            EssentialAction.POWER_MENU ->
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            EssentialAction.PLAY_PAUSE -> sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            EssentialAction.NEXT_TRACK -> sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            EssentialAction.LAUNCH_APP -> store.appPackage(gesture)?.let(::launchApp)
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
        attempt {
            manager.setTorchMode(cameraId, next)
            torchOn = next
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

    private fun sendMediaKey(keyCode: Int) {
        val manager = audio ?: return
        attempt {
            manager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            manager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        tryStartActivity(intent)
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
