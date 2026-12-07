package dev.personal.glyphlab

import android.Manifest
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixManager
import com.phoenix.nothingwidget.ui.MainScreen
import com.phoenix.nothingwidget.ui.data.ThemePreferences
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import com.phoenix.nothingwidget.ui.theme.NothingWidgetTheme
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeRepository
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeWidgetReceiver
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeWidgetReceiver
import com.phoenix.nothingwidget.widgets.weather.WeatherLocationHelper
import com.phoenix.nothingwidget.widgets.weather.WeatherWidgetReceiver
import kotlinx.coroutines.launch

class NothingLabActivity : ComponentActivity() {
    private val store by lazy { PatternStore(applicationContext) }
    private var manager: GlyphMatrixManager? = null
    private var connected by mutableStateOf(false)
    private var glyphEnabled by mutableStateOf(true)
    private var alwaysOnActive by mutableStateOf<Boolean?>(null)
    private var selectedId by mutableStateOf("heart")
    private var brightness by mutableIntStateOf(55)
    private var chargingBlinkIntervalSec by mutableIntStateOf(60)
    private var dynamicRevision by mutableIntStateOf(0)
    private var batteryReceiverRegistered = false
    private var customPattern by mutableStateOf(PixelPattern.blank())
    private var pendingImportPattern by mutableStateOf<PixelPattern?>(null)
    private var continuousRotation by mutableStateOf(false)
    private var hasWallpaperVideo by mutableStateOf(false)
    private var wallpaperStatusText by mutableStateOf("Nothing selected yet.")
    private var hasMediaPermission by mutableStateOf(false)
    private var deviceVideoOptions by mutableStateOf<List<DeviceVideoOption>>(emptyList())
    private var rotationDegrees = 0
    private val rotationHandler = Handler(Looper.getMainLooper())
    private val rotationTick = object : Runnable {
        override fun run() {
            if (!continuousRotation || !connected || previewPatternId != null) return
            rotationDegrees = (rotationDegrees + ROTATION_STEP_DEGREES) % 360
            displayOnPhone()
            rotationHandler.postDelayed(this, ROTATION_INTERVAL_MS)
        }
    }

    // Preview shows a specific design on the live channel without touching the real selection.
    // Null means "show whatever is actually selected"; set means "show this instead, for now".
    private var previewPatternId by mutableStateOf<String?>(null)

    // Keeps the battery/clock faces live while previewing, instead of a frame frozen at select time.
    private val dynamicRefreshHandler = Handler(Looper.getMainLooper())
    private val dynamicRefreshTick = object : Runnable {
        override fun run() {
            if (!connected) return
            if ((previewPatternId ?: selectedId) in DYNAMIC_PATTERN_IDS) displayOnPhone()
            dynamicRefreshHandler.postDelayed(this, DYNAMIC_REFRESH_INTERVAL_MS)
        }
    }

    // A fresh preview auto-reverts after PREVIEW_DURATION_MS; one already running just keeps going.
    // Turning on continuous rotation is an explicit, persistent choice, so it skips the auto-stop.
    private val previewAutoStopHandler = Handler(Looper.getMainLooper())
    private var previewAutoStopRunnable: Runnable? = null
    private var nextConnectIsPreview = true

    private fun schedulePreviewAutoStop() {
        cancelPreviewAutoStop()
        val runnable = Runnable { stopLive() }
        previewAutoStopRunnable = runnable
        previewAutoStopHandler.postDelayed(runnable, PREVIEW_DURATION_MS)
    }

    private fun cancelPreviewAutoStop() {
        previewAutoStopRunnable?.let { previewAutoStopHandler.removeCallbacks(it) }
        previewAutoStopRunnable = null
    }

    // Preview a specific design temporarily. If nothing was live before, it turns back off after
    // PREVIEW_DURATION_MS; if the real selection was already showing, it just reverts to that.
    private fun previewDesign(id: String) {
        val title = GlyphPatterns.entries.first { it.id == id }.title
        toast("Previewing \"$title\" for 10s")
        val returnToOff = !connected
        previewPatternId = id
        rotationHandler.removeCallbacks(rotationTick)
        cancelPreviewAutoStop()
        if (connected) {
            displayOnPhone()
        } else {
            nextConnectIsPreview = false
            startLive()
        }
        val runnable = Runnable {
            previewPatternId = null
            if (returnToOff) {
                stopLive()
            } else if (connected) {
                displayOnPhone()
                if (continuousRotation) rotationHandler.postDelayed(rotationTick, ROTATION_INTERVAL_MS)
            }
        }
        previewAutoStopRunnable = runnable
        previewAutoStopHandler.postDelayed(runnable, PREVIEW_DURATION_MS)
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            dynamicRevision++
            if ((previewPatternId ?: selectedId) == "battery" && connected) displayOnPhone()
        }
    }
    private var statusText by mutableStateOf("Choose a pattern, then send it to your Glyph Matrix.")
    private var uiReady = false

    private val imagePicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            val source = ImageDecoder.createSource(contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > 1024) {
                    val scale = 1024f / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            pendingImportPattern = ImagePatternConverter.convert(bitmap)
            updateStatus("Image converted. Review the preview before applying.")
        } catch (e: Exception) {
            Log.e(TAG, "Could not convert selected image", e)
            updateStatus("Could not convert that image: ${e.javaClass.simpleName}")
        }
    }

    private val videoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) copyVideoToWallpaperStore(uri)
    }

    private val mediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMediaPermission = granted
        if (granted) {
            toast("Video access allowed")
            loadDeviceVideos()
        } else {
            toast("Video access denied - use \"Choose from gallery\" instead")
        }
    }

    private fun requestMediaPermission() {
        mediaPermissionLauncher.launch(Manifest.permission.READ_MEDIA_VIDEO)
    }

    private fun loadDeviceVideos() {
        if (!hasMediaPermission) return
        Thread {
            val options = try {
                DeviceVideos.list(applicationContext).map { video ->
                    val (verdict, detail) = VideoWallpaperAnalyzer.describe(
                        applicationContext, video.widthPx, video.heightPx,
                    )
                    DeviceVideoOption(
                        video = video,
                        tag = when (verdict) {
                            VideoSuitability.Verdict.GOOD -> "Good fit"
                            VideoSuitability.Verdict.LOW_RESOLUTION -> "Low resolution"
                            VideoSuitability.Verdict.WRONG_ASPECT -> "Wrong aspect ratio"
                            VideoSuitability.Verdict.UNREADABLE -> "Unknown"
                        },
                        good = verdict == VideoSuitability.Verdict.GOOD,
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not list device videos", e)
                emptyList()
            }
            runOnUiThread { deviceVideoOptions = options }
        }.start()
    }

    private fun chooseWallpaperVideo() {
        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    private fun selectDeviceVideo(video: DeviceVideo) = copyVideoToWallpaperStore(video.uri)

    private fun copyVideoToWallpaperStore(uri: Uri) {
        wallpaperStatusText = "Copying video..."
        toast("Copying video...")
        Thread {
            try {
                val dest = WallpaperStore.videoFile(applicationContext)
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("No input stream for selected video")
                val suitability = VideoWallpaperAnalyzer.analyze(applicationContext, dest)
                runOnUiThread {
                    hasWallpaperVideo = true
                    wallpaperStatusText = "${suitability.detail} Tap Apply as wallpaper to set it."
                    toast("Video ready")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not copy selected video", e)
                runOnUiThread {
                    wallpaperStatusText = "Could not copy that video: ${e.javaClass.simpleName}"
                    toast("Could not copy that video: ${e.javaClass.simpleName}")
                }
            }
        }.start()
    }

    private fun applyWallpaperVideo() {
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, VideoWallpaperService::class.java),
            )
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Could not open live wallpaper picker", e)
            toast("Could not open the system wallpaper picker: ${e.javaClass.simpleName}")
        }
    }

    private fun removeWallpaperVideo() {
        val deleted = WallpaperStore.videoFile(applicationContext).delete()
        hasWallpaperVideo = false
        wallpaperStatusText = "Nothing selected yet."
        toast(if (deleted) "Video removed" else "No video to remove")
    }

    private val callback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val current = manager ?: return
            try {
                if (!current.register(Glyph.DEVICE_25111p)) {
                    connected = false
                    updateStatus("Glyph Matrix access was rejected by the phone")
                    toast("Glyph Matrix access was rejected by the phone")
                    return
                }
                connected = true
                displayOnPhone()
                if (nextConnectIsPreview) schedulePreviewAutoStop()
                nextConnectIsPreview = true
                dynamicRefreshHandler.removeCallbacks(dynamicRefreshTick)
                dynamicRefreshHandler.postDelayed(dynamicRefreshTick, DYNAMIC_REFRESH_INTERVAL_MS)
                if (continuousRotation) {
                    rotationHandler.removeCallbacks(rotationTick)
                    rotationHandler.postDelayed(rotationTick, ROTATION_INTERVAL_MS)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Cannot register live Glyph display", e)
                updateStatus("Glyph connection failed: ${e.javaClass.simpleName}")
                toast("Glyph connection failed: ${e.javaClass.simpleName}")
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            connected = false
            updateStatus("Glyph Matrix disconnected")
            toast("Glyph Matrix disconnected")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedId = store.selectedId
        brightness = store.brightness
        chargingBlinkIntervalSec = store.chargingBlinkIntervalSec
        continuousRotation = rotationAllowed(selectedId) && store.continuousRotation(selectedId)
        customPattern = store.custom()
        hasWallpaperVideo = WallpaperStore.videoFile(this).exists()
        if (hasWallpaperVideo) wallpaperStatusText = "Video ready. Tap Apply as wallpaper to set it."
        hasMediaPermission = checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMediaPermission) loadDeviceVideos()
        uiReady = true

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val themeFlow = remember { ThemePreferences.themeModeFlow(context) }
            val themeMode by themeFlow.collectAsState(initial = AppThemeMode.NOTHING_PREMIUM)
            val onThemeModeChange: (AppThemeMode) -> Unit = { mode ->
                scope.launch { ThemePreferences.setThemeMode(context, mode) }
            }
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }

            Crossfade(
                targetState = themeMode,
                animationSpec = tween(220),
                label = "themeCrossfade",
            ) { themeMode ->
            NothingWidgetTheme(themeMode = themeMode) {
                Column(modifier = Modifier.fillMaxSize()) {
                    MainTabBar(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (selectedTab == 0) {
                            GlyphLibraryScreen(
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                dynamicRevision = dynamicRevision,
                                selectedId = selectedId,
                                pattern = currentPattern(),
                                customPattern = customPattern,
                                pendingImportPattern = pendingImportPattern,
                                brightness = brightness,
                                connected = connected,
                                glyphEnabled = glyphEnabled,
                                alwaysOnActive = alwaysOnActive,
                                statusText = statusText,
                                continuousRotation = continuousRotation,
                                chargingBlinkIntervalSec = chargingBlinkIntervalSec,
                                onPatternSelected = ::selectPattern,
                                onPreviewDesign = ::previewDesign,
                                onBrightnessChanged = ::updateBrightness,
                                onChargingBlinkIntervalChanged = ::updateChargingBlinkInterval,
                                onRotatePattern = ::rotatePattern,
                                onContinuousRotationChanged = ::updateContinuousRotation,
                                onShowPattern = ::startLive,
                                onOpenGlyphSettings = ::openGlyphSettings,
                                onStopPreview = { stopLive() },
                                onEditCustom = {
                                    startActivity(Intent(this@NothingLabActivity, EditorActivity::class.java))
                                },
                                onImportImage = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onApplyImportedImage = { imported ->
                                    pendingImportPattern = null
                                    saveAsCustom(imported, "Imported image applied.")
                                    if (!connected) startLive()
                                },
                                onDismissImportedImage = {
                                    pendingImportPattern = null
                                    updateStatus("Image import cancelled.")
                                },
                                onOpenToySettings = ::openToySettings,
                            )
                        } else if (selectedTab == 1) {
                            VideoWallpaperScreen(
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                hasVideo = hasWallpaperVideo,
                                statusText = wallpaperStatusText,
                                requirementText = remember { VideoWallpaperAnalyzer.requirement(applicationContext) },
                                hasMediaPermission = hasMediaPermission,
                                deviceVideos = deviceVideoOptions,
                                onRequestMediaPermission = ::requestMediaPermission,
                                onSelectDeviceVideo = ::selectDeviceVideo,
                                onChooseVideo = ::chooseWallpaperVideo,
                                onApplyWallpaper = ::applyWallpaperVideo,
                                onRemoveVideo = ::removeWallpaperVideo,
                            )
                        } else {
                            MainScreen(
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                applyTopInset = false,
                            )
                        }
                    }
                }
            }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!batteryReceiverRegistered) {
            registerReceiver(
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                RECEIVER_NOT_EXPORTED,
            )
            batteryReceiverRegistered = true
        }
        if (WeatherLocationHelper.hasLocationPermission(this)) {
            WeatherWidgetReceiver.captureLocationThenRefresh(this)
        }
        if (ScreenTimeRepository.hasUsageAccess(this)) {
            ScreenTimeWidgetReceiver.requestRefresh(this)
            ScreenTimeLargeWidgetReceiver.requestRefresh(this)
        }
    }

    override fun onResume() {
        super.onResume()
        glyphEnabled = isGlyphEnabled()
        alwaysOnActive = readAlwaysOnActive()
        if (uiReady) {
            selectedId = store.selectedId
            brightness = store.brightness
            chargingBlinkIntervalSec = store.chargingBlinkIntervalSec
            continuousRotation = rotationAllowed(selectedId) && store.continuousRotation(selectedId)
            customPattern = store.custom()
        }
    }

    private fun currentPattern(): PixelPattern =
        if (selectedId == "custom") customPattern else GlyphPatterns.build(selectedId, this)

    // Battery/clock faces are orientation-sensitive (numerals, fill direction), so rotation is
    // never offered or applied for them, even if a stale per-pattern preference says otherwise.
    private fun rotationAllowed(id: String = selectedId): Boolean = id !in DYNAMIC_PATTERN_IDS

    // Select persists the choice AND actually puts it on the physical Glyph Matrix right now,
    // for good - unlike Preview, it never auto-reverts. Preview is the only thing that's
    // temporary; Select is the real, permanent "this is on the back of my phone" action.
    private fun selectPattern(id: String) {
        val title = GlyphPatterns.entries.first { it.id == id }.title
        toast("Selected \"$title\" - now on your Glyph")
        store.selectedId = id
        selectedId = id
        continuousRotation = rotationAllowed(id) && store.continuousRotation(id)
        previewPatternId = null
        cancelPreviewAutoStop()
        rotationDegrees = 0
        rotationHandler.removeCallbacks(rotationTick)
        if (connected) {
            if (continuousRotation) rotationHandler.postDelayed(rotationTick, ROTATION_INTERVAL_MS)
            displayOnPhone()
        } else {
            nextConnectIsPreview = false
            startLive()
        }
    }

    private fun updateBrightness(value: Int) {
        brightness = value.coerceIn(1, 100)
        store.brightness = brightness
        if (connected) displayOnPhone()
    }

    private fun updateChargingBlinkInterval(value: Int) {
        chargingBlinkIntervalSec = value.coerceIn(15, 180)
        store.chargingBlinkIntervalSec = chargingBlinkIntervalSec
        if (connected) displayOnPhone()
    }

    private fun rotatePattern() {
        val source = currentPattern()
        val rotated = PixelPattern.fromPixels { x, y -> source[y, PixelPattern.SIDE - 1 - x] }
        saveAsCustom(rotated, "Rotated 90° and saved as My design.")
    }

    private fun updateContinuousRotation(enabled: Boolean) {
        toast(if (enabled) "Continuous rotation on" else "Continuous rotation off")
        store.setContinuousRotation(selectedId, enabled)
        continuousRotation = enabled && rotationAllowed()
        rotationHandler.removeCallbacks(rotationTick)
        rotationDegrees = 0
        if (continuousRotation) {
            if (!connected) {
                nextConnectIsPreview = false
                startLive()
            } else {
                rotationHandler.postDelayed(rotationTick, ROTATION_INTERVAL_MS)
            }
            updateStatus("Continuous rotation enabled for this design")
        } else {
            if (connected) displayOnPhone()
            updateStatus("Continuous rotation stopped")
        }
    }

    private fun saveAsCustom(pattern: PixelPattern, message: String) {
        toast(message)
        store.saveCustom(pattern)
        customPattern = pattern
        selectedId = "custom"
        continuousRotation = rotationAllowed("custom") && store.continuousRotation("custom")
        updateStatus("$message Tap Send image to Glyph.")
        if (connected) displayOnPhone()
    }

    private fun startLive() {
        glyphEnabled = isGlyphEnabled()
        if (!glyphEnabled) {
            updateStatus("Glyph Interface is off. Enable it in system settings first.")
            toast("Glyph Interface is off - enable it in system settings")
            openGlyphSettings()
            return
        }
        if (connected) {
            displayOnPhone()
            return
        }
        if (manager != null) stopLive(updateStatus = false)
        try {
            val current = GlyphMatrixManager.getInstance(applicationContext)
            if (current == null) {
                updateStatus("Nothing Glyph Matrix service is unavailable")
                toast("Nothing Glyph Matrix service is unavailable")
                return
            }
            manager = current
            updateStatus("Connecting to Glyph Matrix...")
            current.init(callback)
        } catch (e: Exception) {
            Log.e(TAG, "Cannot start Glyph live preview", e)
            updateStatus("Could not connect: ${e.javaClass.simpleName}")
            toast("Could not connect: ${e.javaClass.simpleName}")
            stopLive(updateStatus = false)
        }
    }

    private fun displayOnPhone() {
        val current = manager ?: return
        if (!connected) return
        glyphEnabled = isGlyphEnabled()
        if (!glyphEnabled) {
            updateStatus("Glyph Interface is off. Enable it in system settings first.")
            return
        }
        try {
            val activeId = previewPatternId ?: selectedId
            val pattern = if (activeId == "custom") customPattern else GlyphPatterns.build(activeId, this)
            GlyphRenderer.sendFromActivity(applicationContext, current, pattern, store, rotationDegrees)
            val title = GlyphPatterns.entries.first { it.id == activeId }.title
            updateStatus(
                if (previewAutoStopRunnable != null) {
                    "Previewing '$title' - turns off automatically in 10s, or tap Stop preview."
                } else {
                    "Showing '$title' on the rear Glyph Matrix."
                },
            )
        } catch (e: Exception) {
            Log.e(TAG, "Cannot send live frame", e)
            updateStatus("Failed to send pattern: ${e.javaClass.simpleName}")
            toast("Failed to send pattern: ${e.javaClass.simpleName}")
        }
    }

    private fun stopLive(updateStatus: Boolean = true) {
        cancelPreviewAutoStop()
        previewPatternId = null
        dynamicRefreshHandler.removeCallbacks(dynamicRefreshTick)
        rotationDegrees = 0
        rotationHandler.removeCallbacks(rotationTick)
        val current = manager
        manager = null
        connected = false
        if (current != null) try {
            current.closeAppMatrix()
            current.unInit()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to release live preview", e)
        }
        if (updateStatus) {
            updateStatus("Preview stopped")
            toast("Preview stopped")
        }
    }

    private fun openToySettings() {
        try {
            startActivity(Intent().setComponent(ComponentName(
                "com.nothing.thirdparty",
                "com.nothing.thirdparty.matrix.toys.manager.AodToySelectActivity",
            )))
        } catch (e: Exception) {
            try {
                startActivity(Intent().setComponent(ComponentName(
                    "com.nothing.thirdparty",
                    "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity",
                )))
            } catch (fallbackError: Exception) {
                updateStatus("Open Glyph Interface > Always-on Glyph Toy and choose Nothing Lab.")
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (ignored: Exception) {
                    Log.w(TAG, "Could not launch Settings", ignored)
                }
            }
        }
    }

    private fun isGlyphEnabled(): Boolean = try {
        Settings.Global.getInt(contentResolver, GLYPH_ENABLED_SETTING, 1) != 0
    } catch (e: Exception) {
        Log.w(TAG, "Could not read Glyph Interface state", e)
        true
    }

    private fun readAlwaysOnActive(): Boolean? = try {
        contentResolver.query(
            Uri.parse("content://com.nothing.glyphtoyprovider/active_aod_toy_name"),
            null,
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst() || cursor.columnCount == 0) return@use false
            // Match only our package name. "GlyphToyService" is Nothing's sample class name -
            // other third-party toys that never renamed it would false-positive as "us" too.
            (0 until cursor.columnCount).any { column ->
                cursor.getString(column).orEmpty().contains(packageName, ignoreCase = true)
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "Could not read active Always-on Glyph Toy", e)
        null
    }

    private fun openGlyphSettings() {
        try {
            startActivity(Intent(Settings.ACTION_SETTINGS))
            updateStatus("Open Glyph Interface in Settings and switch it on.")
        } catch (e: Exception) {
            Log.w(TAG, "Could not open system settings", e)
            updateStatus("Enable Glyph Interface in the phone's system settings.")
        }
    }

    private fun updateStatus(value: String) {
        runOnUiThread { statusText = value }
    }

    // Reserved for discrete, user-initiated actions (select, preview, errors) - never from the
    // rotation/dynamic refresh ticks, which fire many times a second and would spam toasts.
    private var currentToast: Toast? = null
    private fun toast(message: String) {
        runOnUiThread {
            currentToast?.cancel()
            currentToast = Toast.makeText(this, message, Toast.LENGTH_SHORT).also { it.show() }
        }
    }

    override fun onStop() {
        if (batteryReceiverRegistered) {
            unregisterReceiver(batteryReceiver)
            batteryReceiverRegistered = false
        }
        stopLive(updateStatus = false)
        super.onStop()
    }

    private companion object {
        const val TAG = "NothingLab"
        const val ROTATION_INTERVAL_MS = 50L
        const val ROTATION_STEP_DEGREES = 4
        const val DYNAMIC_REFRESH_INTERVAL_MS = 1000L
        const val PREVIEW_DURATION_MS = 10_000L
        const val GLYPH_ENABLED_SETTING = "led_effect_enable"
        val DYNAMIC_PATTERN_IDS = setOf("battery", "volume", "day_progress")
    }
}
