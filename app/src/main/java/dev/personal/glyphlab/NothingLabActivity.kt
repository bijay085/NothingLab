package dev.personal.glyphlab

import android.Manifest
import android.app.NotificationManager
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.core.content.FileProvider
import androidx.core.net.toUri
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
import com.phoenix.nothingwidget.widgets.calendar.CalendarAgendaRenderer
import com.phoenix.nothingwidget.widgets.calendar.CalendarRenderer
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
    private var glyphEnabled by mutableStateOf<Boolean?>(null)
    private var alwaysOnActive by mutableStateOf<Boolean?>(null)
    private var notificationAccessEnabled by mutableStateOf(false)
    private var selectedId by mutableStateOf("custom")
    private var brightness by mutableIntStateOf(55)
    private var chargingBlinkIntervalSec by mutableIntStateOf(60)
    private var dynamicRevision by mutableIntStateOf(0)
    private var batteryReceiverRegistered = false
    private var customPattern by mutableStateOf(PixelPattern.blank())
    private var continuousRotation by mutableStateOf(false)
    private var hasWallpaperVideo by mutableStateOf(false)
    private var wallpaperApplied by mutableStateOf(false)
    private var wallpaperAssetUri by mutableStateOf<Uri?>(null)
    private var wallpaperAssetRevision by mutableStateOf(0L)
    private var wallpaperMimeType by mutableStateOf<String?>(null)
    private var wallpaperPreviewMode by mutableStateOf(false)
    private var wallpaperFitMode by mutableStateOf(WallpaperFitMode.SMART_CROP)
    private var wallpaperKeepRunningWhenLocked by mutableStateOf(true)
    private var wallpaperSoundEnabled by mutableStateOf(false)
    private var wallpaperSoundWhileLocked by mutableStateOf(false)
    private var wallpaperStatusText by mutableStateOf("Nothing selected yet.")
    private var availableUpdateVersion by mutableStateOf<String?>(null)
    private var updateDownloadUrl: String? = null
    private var isCheckingForUpdate by mutableStateOf(false)
    private var hasMediaPermission by mutableStateOf(false)
    private var hasImagePermission by mutableStateOf(false)
    private var deviceVideoOptions by mutableStateOf<List<DeviceVideoOption>>(emptyList())
    private var deviceImageOptions by mutableStateOf<List<DeviceImageOption>>(emptyList())
    private var deviceGifOptions by mutableStateOf<List<DeviceImageOption>>(emptyList())
    private var rotationDegrees = 0
    private var activeAnimationId: String? = null
    private var animationPlayer: GlyphAnimationPlayer? = null
    private val animationHandler = Handler(Looper.getMainLooper())
    private val animationTick = object : Runnable {
        override fun run() {
            if (!connected) return
            val id = previewPatternId ?: selectedId
            if (GlyphAnimationCatalog.find(id) == null) return
            displayOnPhone()
        }
    }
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

    private fun previewDesign(id: String, forceForeground: Boolean = false) {
        val title = GlyphPatterns.entries.first { it.id == id }.title
        val wasConnected = connected
        if (connected) stopLive(updateStatus = false)
        previewPatternId = id
        cancelPreviewAutoStop()
        if (alwaysOnActive == true || wasConnected || forceForeground) {
            updateStatus("Previewing \"$title\" for 10 seconds.")
            toast("Preview started")
            startDirectPreview()
            schedulePreviewAutoStop()
        } else {
            previewPatternId = null
            updateStatus("Enable Nothing Lab in Always-on Glyph settings to preview this design.")
            toast("Open Glyph settings to enable preview")
            openToySettings()
        }
    }

    private fun clearGlyph() {
        stopLive(updateStatus = false)
        val blank = PixelPattern.blank()
        store.saveCustom(blank)
        customPattern = blank
        selectedId = "custom"
        continuousRotation = false
        updateStatus("Glyph cleared.")
        toast("Glyph cleared")
    }

    private fun startDirectPreview() {
        store.foregroundPreviewActive = true
        nextConnectIsPreview = false
        if (manager == null) {
            try {
                manager = GlyphMatrixManager.getInstance(applicationContext)
                manager?.init(callback)
            } catch (e: Exception) {
                Log.e(TAG, "Could not initialize foreground Glyph preview", e)
                updateStatus("Could not start Glyph preview: ${e.javaClass.simpleName}")
                toast("Could not start Glyph preview")
            }
        } else if (connected) {
            displayOnPhone()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            dynamicRevision++
            if ((previewPatternId ?: selectedId) == "battery" && connected) displayOnPhone()
        }
    }
    private var statusText by mutableStateOf("Choose a design, then preview it on the rear Glyph.")
    private var uiReady = false

    private val jsonPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalArgumentException("The selected file could not be read")
            if (json.length > MAX_CUSTOM_JSON_BYTES) {
                throw IllegalArgumentException("The JSON file is too large")
            }
            importCustomAnimationJson(json)
        } catch (e: Exception) {
            Log.e(TAG, "Could not import custom Glyph JSON", e)
            updateStatus("Invalid Glyph JSON: ${e.message ?: e.javaClass.simpleName}")
            toast("Invalid Glyph JSON")
        }
    }

    private var pendingWallpaperType = WallpaperMediaType.VIDEO

    private val videoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@registerForActivityResult
        val mimeType = contentResolver.getType(uri).orEmpty()
        val valid = when (pendingWallpaperType) {
            WallpaperMediaType.VIDEO -> mimeType.startsWith("video/")
            WallpaperMediaType.IMAGE -> mimeType.startsWith("image/") && mimeType != "image/gif"
            WallpaperMediaType.GIF -> mimeType == "image/gif"
        }
        if (valid) {
            copyWallpaperAssetToStore(uri)
        } else {
            toast("Choose a ${pendingWallpaperType.label.lowercase()} file")
        }
    }

    private val mediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasMediaPermission = grants[Manifest.permission.READ_MEDIA_VIDEO] == true ||
            grants[Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED] == true
        if (hasMediaPermission) {
            toast("Video access allowed")
            loadDeviceVideos()
        } else {
            toast("Video access denied - use \"Choose from gallery\" instead")
        }
    }

    private val imagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasImagePermission = grants[Manifest.permission.READ_MEDIA_IMAGES] == true ||
            grants[Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED] == true
        if (hasImagePermission) {
            toast("Image access allowed")
            loadDeviceImages()
        } else {
            toast("Image access denied - use \"Choose from gallery\" instead")
        }
    }

    private fun requestMediaPermission() {
        mediaPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ),
        )
    }

    private fun requestImagePermission() {
        imagePermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ),
        )
    }

    private fun openGlyphJsonPicker() {
        jsonPicker.launch(arrayOf("application/json", "text/plain"))
    }

    /** Returns true only after the complete v4/137-LED file has parsed and was persisted. */
    private fun importCustomAnimationJson(json: String): Boolean {
        return try {
            val normalized = json.trim()
            require(normalized.isNotEmpty()) { "JSON is empty" }
            require(normalized.length <= MAX_CUSTOM_JSON_BYTES) { "The JSON file is too large" }
            val animation = GlyphAnimationJson.parse(normalized)
            store.saveCustomAnimation(normalized)
            selectedId = "custom_animation"
            customPattern = PixelPattern.blank()
            continuousRotation = store.continuousRotation(selectedId)
            previewPatternId = null
            cancelPreviewAutoStop()
            updateStatus("Imported custom animation (${animation.frames.size} frames).")
            toast("Custom Glyph animation imported")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Invalid custom Glyph JSON", e)
            updateStatus("Invalid Glyph JSON: ${e.message ?: e.javaClass.simpleName}")
            toast("Invalid Glyph JSON: ${e.message ?: "unsupported format"}")
            false
        }
    }

    private fun loadDeviceVideos() {
        if (!hasMediaPermission) return
        Thread {
            val options = try {
                DeviceVideos.list(applicationContext).map { video ->
                    val verdict = VideoWallpaperAnalyzer.describe(
                        applicationContext, video.widthPx, video.heightPx,
                    ).first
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

    private fun loadDeviceImages() {
        if (!hasImagePermission) return
        Thread {
            val images = try {
                val imageOptions = toImageOptions(
                    DeviceImages.list(applicationContext, gifOnly = false),
                )
                val gifOptions = toImageOptions(
                    DeviceImages.list(applicationContext, gifOnly = true),
                )
                imageOptions to gifOptions
            } catch (e: Exception) {
                Log.e(TAG, "Could not list device images", e)
                emptyList<DeviceImageOption>() to emptyList()
            }
            runOnUiThread {
                deviceImageOptions = images.first
                deviceGifOptions = images.second
            }
        }.start()
    }

    private fun toImageOptions(images: List<DeviceImage>): List<DeviceImageOption> =
        images.map { image ->
            val verdict = VideoWallpaperAnalyzer.describe(
                applicationContext, image.widthPx, image.heightPx,
            ).first
            DeviceImageOption(
                image = image,
                tag = when (verdict) {
                    VideoSuitability.Verdict.GOOD -> "Good fit"
                    VideoSuitability.Verdict.LOW_RESOLUTION -> "Low resolution"
                    VideoSuitability.Verdict.WRONG_ASPECT -> "Wrong aspect ratio"
                    VideoSuitability.Verdict.UNREADABLE -> "Unknown"
                },
                good = verdict == VideoSuitability.Verdict.GOOD,
            )
        }

    private fun chooseWallpaper(type: WallpaperMediaType) {
        pendingWallpaperType = type
        val mediaType = when (type) {
            WallpaperMediaType.VIDEO -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
            WallpaperMediaType.IMAGE -> ActivityResultContracts.PickVisualMedia.ImageOnly
            WallpaperMediaType.GIF -> ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif")
        }
        videoPicker.launch(PickVisualMediaRequest(mediaType))
    }

    private fun selectDeviceVideo(video: DeviceVideo) =
        copyWallpaperAssetToStore(video.uri, previewOnly = true)

    private fun previewDeviceVideo(video: DeviceVideo) =
        copyWallpaperAssetToStore(video.uri, previewOnly = false)

    private fun previewDeviceImage(uri: Uri) =
        copyWallpaperAssetToStore(uri, previewOnly = false)

    private fun wallpaperTypeLabel(mimeType: String): String = when {
        mimeType == "image/gif" -> "GIF wallpaper"
        mimeType.startsWith("video/") -> "Video wallpaper"
        mimeType.startsWith("image/") -> "Image wallpaper"
        else -> "Wallpaper"
    }

    private fun copyWallpaperAssetToStore(uri: Uri, previewOnly: Boolean = false) {
        wallpaperStatusText = "Copying wallpaper..."
        toast("Copying wallpaper...")
        Thread {
            try {
                val mimeType = contentResolver.getType(uri)
                    ?: throw IllegalStateException("Unknown wallpaper type")
                val dest = WallpaperStore.assetFile(applicationContext)
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("No input stream for selected wallpaper")
                WallpaperStore.setMimeType(applicationContext, mimeType)
                WallpaperStore.setFitMode(
                    applicationContext,
                    recommendedWallpaperFit(mimeType, dest),
                )
                val detail = if (mimeType.startsWith("video/")) {
                    VideoWallpaperAnalyzer.analyze(applicationContext, dest).detail
                } else {
                    "${if (mimeType == "image/gif") "GIF" else "Image"} ready to use as wallpaper."
                }
                runOnUiThread {
                    hasWallpaperVideo = true
                    wallpaperAssetUri = Uri.fromFile(dest)
                    wallpaperAssetRevision++
                    wallpaperMimeType = mimeType
                    wallpaperApplied = isOurWallpaperActive()
                    wallpaperStatusText = if (previewOnly) {
                        "$detail Preview ready. Compare fit modes, then tap Set wallpaper."
                    } else if (wallpaperApplied) {
                        "$detail Wallpaper is currently applied."
                    } else {
                        "$detail Tap Set as wallpaper when ready."
                    }
                    toast(if (previewOnly) "Opening system wallpaper preview" else "Wallpaper ready")
                    if (previewOnly) openWallpaperSystemPreview()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not copy selected wallpaper", e)
                runOnUiThread {
                    wallpaperStatusText = "Could not use that wallpaper: ${e.javaClass.simpleName}"
                    toast("Could not use that wallpaper: ${e.javaClass.simpleName}")
                }
            }
        }.start()
    }

    private fun recommendedWallpaperFit(mimeType: String, file: java.io.File): WallpaperFitMode {
        val dimensions = if (mimeType.startsWith("video/")) {
            VideoWallpaperAnalyzer.analyze(applicationContext, file).let { it.widthPx to it.heightPx }
        } else {
            android.graphics.BitmapFactory.Options().let { options ->
                options.inJustDecodeBounds = true
                android.graphics.BitmapFactory.decodeFile(file.absolutePath, options)
                options.outWidth to options.outHeight
            }
        }
        val ratio = if (dimensions.first > 0 && dimensions.second > 0) {
            dimensions.first.toFloat() / dimensions.second.toFloat()
        } else {
            0f
        }
        return if (ratio in 0.35f..0.75f) {
            WallpaperFitMode.SMART_CROP
        } else {
            WallpaperFitMode.FIT
        }
    }

    private fun updateWallpaperFitMode(mode: WallpaperFitMode) {
        wallpaperFitMode = mode
        WallpaperStore.setFitMode(applicationContext, mode)
    }

    private fun updateWallpaperKeepRunningWhenLocked(enabled: Boolean) {
        wallpaperKeepRunningWhenLocked = enabled
        WallpaperStore.setKeepRunningWhenLocked(applicationContext, enabled)
    }

    private fun updateWallpaperSoundEnabled(enabled: Boolean) {
        wallpaperSoundEnabled = enabled
        WallpaperStore.setSoundEnabled(applicationContext, enabled)
    }

    private fun updateWallpaperSoundWhileLocked(enabled: Boolean) {
        wallpaperSoundWhileLocked = enabled
        WallpaperStore.setSoundWhileLocked(applicationContext, enabled)
    }

    private fun checkForUpdates() {
        if (isCheckingForUpdate) return
        isCheckingForUpdate = true
        Thread {
            var connection: HttpURLConnection? = null
            try {
                connection = URL(
                    "https://api.github.com/repos/bijay085/NothingLab/releases/latest",
                ).openConnection() as HttpURLConnection
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("Release check failed: ${connection.responseCode}")
                }

                val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val releaseVersion = release.getString("tag_name").removePrefix("v")
                val assets = release.getJSONArray("assets")
                var apkUrl: String? = null
                for (index in 0 until assets.length()) {
                    val asset = assets.getJSONObject(index)
                    val name = asset.getString("name")
                    if (name.startsWith("NothingLab-") && name.endsWith(".apk")) {
                        apkUrl = asset.getString("browser_download_url")
                        break
                    }
                }
                if (apkUrl == null) throw IllegalStateException("Release APK is not available")

                runOnUiThread {
                    availableUpdateVersion = if (isVersionNewer(
                        packageManager.getPackageInfo(
                            packageName,
                            PackageManager.PackageInfoFlags.of(0),
                        ).versionName.orEmpty(),
                        releaseVersion,
                    )) {
                        releaseVersion
                    } else {
                        null
                    }
                    updateDownloadUrl = if (availableUpdateVersion != null) apkUrl else null
                    isCheckingForUpdate = false
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not check for updates", e)
                runOnUiThread {
                    availableUpdateVersion = null
                    updateDownloadUrl = null
                    isCheckingForUpdate = false
                }
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    private fun installAvailableUpdate() {
        val downloadUrl = updateDownloadUrl
        val version = availableUpdateVersion
        if (downloadUrl == null || version == null) {
            checkForUpdates()
            return
        }

        toast("Downloading Nothing Lab ${version}…")
        Thread {
            var connection: HttpURLConnection? = null
            try {
                connection = URL(downloadUrl).openConnection() as HttpURLConnection
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("APK download failed: ${connection.responseCode}")
                }
                val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val apkFile = File(cacheDir, "NothingLab-${safeVersion}.apk")
                connection.inputStream.use { input ->
                    apkFile.outputStream().use { output -> input.copyTo(output) }
                }
                runOnUiThread { launchApkInstaller(apkFile) }
            } catch (e: Exception) {
                Log.w(TAG, "Could not download update", e)
                runOnUiThread { toast("Could not download the update") }
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    private fun launchApkInstaller(apkFile: File) {
        try {
            val apkUri = FileProvider.getUriForFile(
                this,
                "dev.personal.glyphlab.fileprovider",
                apkFile,
            )
            startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(apkUri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not open APK installer", e)
            toast("Could not open the APK installer")
        }
    }

    private fun isVersionNewer(current: String, latest: String): Boolean {
        val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val latestParts = latest.split(".").map { it.toIntOrNull() ?: 0 }
        for (index in 0 until maxOf(currentParts.size, latestParts.size)) {
            val currentPart = currentParts.getOrElse(index) { 0 }
            val latestPart = latestParts.getOrElse(index) { 0 }
            if (latestPart != currentPart) return latestPart > currentPart
        }
        return false
    }

    private fun openWallpaperSystemPreview() {
        if (WallpaperStore.currentFile(applicationContext) == null) {
            toast("Choose a wallpaper file first")
            return
        }
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, VideoWallpaperService::class.java),
            )
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Could not open live wallpaper preview", e)
            toast("Could not open the system wallpaper preview: " + e.javaClass.simpleName)
        }
    }

    private fun applyWallpaperVideo() {
        if (WallpaperStore.currentFile(applicationContext) == null) {
            toast("Choose a wallpaper file first")
            return
        }
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, VideoWallpaperService::class.java),
            )
            startActivity(intent)
            wallpaperStatusText = "Choose Set wallpaper in the system preview."
        } catch (e: Exception) {
            Log.e(TAG, "Could not open live wallpaper picker", e)
            toast("Could not open the system wallpaper picker: ${e.javaClass.simpleName}")
        }
    }

    private fun clearWallpaper(target: WallpaperClearTarget) {
        try {
            val flags = when (target) {
                WallpaperClearTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperClearTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperClearTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            WallpaperManager.getInstance(this).clear(flags)
        } catch (e: Exception) {
            Log.w(TAG, "Could not clear active wallpaper through the system", e)
        }
        val hadWallpaper = WallpaperStore.currentFile(applicationContext) != null
        WallpaperStore.clear(applicationContext)
        hasWallpaperVideo = false
        wallpaperAssetUri = null
        wallpaperAssetRevision++
        wallpaperMimeType = null
        wallpaperApplied = false
        wallpaperStatusText = if (hadWallpaper) "Wallpaper cleared from " + target.label.lowercase() + "." else "No wallpaper selected."
        toast(wallpaperStatusText)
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
        hasWallpaperVideo = WallpaperStore.currentFile(this) != null
        wallpaperAssetUri = WallpaperStore.currentFile(this)?.let { Uri.fromFile(it) }
        wallpaperMimeType = WallpaperStore.mimeType(this)
        wallpaperApplied = isOurWallpaperActive()
        wallpaperFitMode = WallpaperStore.fitMode(this)
        wallpaperKeepRunningWhenLocked = WallpaperStore.keepRunningWhenLocked(this)
        wallpaperSoundEnabled = WallpaperStore.soundEnabled(this)
        wallpaperSoundWhileLocked = WallpaperStore.soundWhileLocked(this)
        if (hasWallpaperVideo) {
            wallpaperStatusText = if (wallpaperApplied) {
                "Wallpaper is currently applied."
            } else {
                "Wallpaper ready. Tap Set as wallpaper when ready."
            }
            pendingWallpaperType = when (WallpaperStore.mimeType(this).orEmpty()) {
                "image/gif" -> WallpaperMediaType.GIF
                in "image/jpeg", "image/png", "image/webp" -> WallpaperMediaType.IMAGE
                else -> WallpaperMediaType.VIDEO
            }
        }
        hasMediaPermission = checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) ==
            PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
            PackageManager.PERMISSION_GRANTED
        hasImagePermission = checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
            PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMediaPermission) loadDeviceVideos()
        if (hasImagePermission) loadDeviceImages()
        uiReady = true

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val themeFlow = remember { ThemePreferences.themeModeFlow(context) }
            val themeMode by themeFlow.collectAsState(initial = AppThemeMode.STUDIO_CLEAN)
            val onThemeModeChange: (AppThemeMode) -> Unit = { mode ->
                scope.launch { ThemePreferences.setThemeMode(context, mode) }
            }
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            var searchQuery by rememberSaveable { mutableStateOf("") }

            NothingWidgetTheme(themeMode = themeMode) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (!wallpaperPreviewMode) {
                        MainTabBar(
                        selectedTab = selectedTab,
                        onTabSelected = {
                            wallpaperPreviewMode = false
                            selectedTab = it
                            searchQuery = ""
                        },
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        glyphEnabled = glyphEnabled,
                        alwaysOnActive = alwaysOnActive,
                        notificationAccessEnabled = notificationAccessEnabled,
                        wallpaperKeepRunningWhenLocked = wallpaperKeepRunningWhenLocked,
                        wallpaperSoundEnabled = wallpaperSoundEnabled,
                        wallpaperSoundWhileLocked = wallpaperSoundWhileLocked,
                        onWallpaperKeepRunningChanged = ::updateWallpaperKeepRunningWhenLocked,
                        onWallpaperSoundChanged = ::updateWallpaperSoundEnabled,
                        onWallpaperSoundWhileLockedChanged = ::updateWallpaperSoundWhileLocked,
                        availableUpdateVersion = availableUpdateVersion,
                        isCheckingForUpdate = isCheckingForUpdate,
                        onCheckForUpdates = ::checkForUpdates,
                        onInstallUpdate = ::installAvailableUpdate,
                        onOpenGlyphSettings = ::openGlyphSettings,
                        onOpenToySettings = ::openToySettings,
                        onOpenNotificationSettings = ::openNotificationSettings,
                        onRotatePattern = ::rotatePattern,
                    )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            2 -> {
                            GlyphLibraryScreen(
                                dynamicRevision = dynamicRevision,
                                selectedId = selectedId,
                                pattern = currentPattern(),
                                connected = connected,
                                glyphEnabled = glyphEnabled,
                                alwaysOnActive = alwaysOnActive,
                                statusText = statusText,
                                continuousRotation = continuousRotation,
                                chargingBlinkIntervalSec = chargingBlinkIntervalSec,
                                onPatternSelected = ::selectPattern,
                                onPreviewDesign = ::previewDesign,
                                onClearGlyph = ::clearGlyph,
                                onChargingBlinkIntervalChanged = ::updateChargingBlinkInterval,
                                onShowPattern = { previewDesign(selectedId) },
                                onOpenGlyphSettings = ::openGlyphSettings,
                                onStopPreview = { stopLive() },
                                onImportJson = ::openGlyphJsonPicker,
                                onImportJsonText = ::importCustomAnimationJson,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                notificationEnabled = ::notificationEnabled,
                                onNotificationEnabledChanged = ::updateNotificationEnabled,
                                onTestNotification = ::testNotification,
                            )
                        }
                            1 -> {
                            VideoWallpaperScreen(
                                fitMode = wallpaperFitMode,
                                onFitModeChange = ::updateWallpaperFitMode,
                                hasVideo = hasWallpaperVideo,
                                wallpaperApplied = wallpaperApplied,
                                activeWallpaperLabel = wallpaperMimeType?.let(::wallpaperTypeLabel),
                                selectedAssetUri = wallpaperAssetUri,
                                wallpaperAssetRevision = wallpaperAssetRevision,
                                wallpaperMimeType = wallpaperMimeType,
                                statusText = wallpaperStatusText,
                                requirementText = remember { VideoWallpaperAnalyzer.requirement(applicationContext) },
                                hasMediaPermission = hasMediaPermission,
                                deviceVideos = deviceVideoOptions,
                                onRequestMediaPermission = ::requestMediaPermission,
                                onRequestImagePermission = ::requestImagePermission,
                                onSelectDeviceVideo = ::selectDeviceVideo,
                                onPreviewDeviceVideo = ::previewDeviceVideo,
                                onSelectDeviceImage = { image -> copyWallpaperAssetToStore(image, previewOnly = true) },
                                onPreviewDeviceImage = ::previewDeviceImage,
                                hasImagePermission = hasImagePermission,
                                deviceImages = deviceImageOptions,
                                deviceGifs = deviceGifOptions,
                                onChooseWallpaper = ::chooseWallpaper,
                                onApplyWallpaper = { mode ->
                                    updateWallpaperFitMode(mode)
                                    applyWallpaperVideo()
                                },
                                onClearWallpaper = ::clearWallpaper,
                                onPreviewModeChanged = { wallpaperPreviewMode = it },
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                            )
                        }
                            0 -> {
                            MainScreen(
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                applyTopInset = false,
                                searchQuery = searchQuery,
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
        CalendarRenderer.renderAll(this)
        CalendarAgendaRenderer.renderAll(this)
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
        notificationAccessEnabled = hasNotificationAccess()
        wallpaperApplied = isOurWallpaperActive()
        wallpaperAssetUri = WallpaperStore.currentFile(applicationContext)?.let { Uri.fromFile(it) }
        wallpaperMimeType = WallpaperStore.mimeType(applicationContext)
        if (hasWallpaperVideo) {
            wallpaperStatusText = if (wallpaperApplied) {
                "Wallpaper is currently applied."
            } else {
                "Wallpaper ready. Tap Set as wallpaper when ready."
            }
        }
        if (uiReady) {
            selectedId = store.selectedId
            brightness = store.brightness
            chargingBlinkIntervalSec = store.chargingBlinkIntervalSec
            continuousRotation = rotationAllowed(selectedId) && store.continuousRotation(selectedId)
                customPattern = store.custom()
        }
    }

    private fun currentPattern(): PixelPattern =
        when {
            selectedId == "custom" -> customPattern
            GlyphAnimationCatalog.find(selectedId) != null ->
                GlyphAnimationCatalog.previewPattern(this, selectedId)
            else -> GlyphPatterns.build(selectedId, this)
        }

    // Battery/clock faces are orientation-sensitive (numerals, fill direction), so rotation is
    // never offered or applied for them, even if a stale per-pattern preference says otherwise.
    private fun rotationAllowed(id: String = selectedId): Boolean = id !in DYNAMIC_PATTERN_IDS

    // Select persists the choice AND actually puts it on the physical Glyph Matrix right now,
    // for good - unlike Preview, it never auto-reverts. Preview is the only thing that's
    // temporary; Select is the real, permanent "this is on the back of my phone" action.
    private fun selectPattern(id: String) {
        val title = GlyphPatterns.entries.first { it.id == id }.title
        toast("\"$title\" is now your active design")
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
            updateStatus("\"$title\" is ready for Always-on Glyph.")
        }
    }

    private fun updateChargingBlinkInterval(value: Int) {
        chargingBlinkIntervalSec = value.coerceIn(15, 180)
        store.chargingBlinkIntervalSec = chargingBlinkIntervalSec
        if (connected) displayOnPhone()
    }

    private fun rotatePattern() {
        val source = currentPattern()
        val rotated = PixelPattern.fromPixels { x, y -> source[y, PixelPattern.SIDE - 1 - x] }
        saveAsCustom(rotated)
    }

    private fun saveAsCustom(pattern: PixelPattern) {
        store.saveCustom(pattern)
        customPattern = pattern
        selectedId = "custom"
        continuousRotation = rotationAllowed("custom") && store.continuousRotation("custom")
        updateStatus("Pattern updated.")
        if (connected) displayOnPhone()
    }

    private fun displayOnPhone() {
        val current = manager ?: return
        if (!connected) return
        glyphEnabled = isGlyphEnabled()
        if (glyphEnabled != true) {
            updateStatus(
                if (glyphEnabled == false) {
                    "Glyph Interface is off. Enable it in system settings first."
                } else {
                    "Could not verify Glyph Interface status. Check system settings first."
                },
            )
            return
        }
        try {
            val activeId = previewPatternId ?: selectedId
            val animation = GlyphAnimationCatalog.find(activeId)
            val title = GlyphPatterns.entries.first { it.id == activeId }.title
            if (animation != null) {
                if (activeAnimationId != activeId) {
                    activeAnimationId = activeId
                    animationPlayer = GlyphAnimationPlayer(GlyphAnimationCatalog.load(this, activeId))
                    animationPlayer?.reset(System.currentTimeMillis())
                }
                val player = animationPlayer ?: return
                val frame = player.frameAt(System.currentTimeMillis())
                GlyphRenderer.sendAnimationFrame(current, frame, store)
                animationHandler.removeCallbacks(animationTick)
                animationHandler.postDelayed(animationTick, frame.durationMs)
            } else {
                animationHandler.removeCallbacks(animationTick)
                activeAnimationId = null
                animationPlayer = null
                val pattern = if (activeId == "custom") customPattern else GlyphPatterns.build(activeId, this)
                GlyphRenderer.sendFromActivity(current, pattern, store, rotationDegrees)
            }
            updateStatus(
                if (previewAutoStopRunnable != null) {
                    "Previewing '$title' · stops automatically in 10 seconds."
                } else {
                    "'$title' is active on the rear Glyph."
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
        store.foregroundPreviewActive = false
        previewPatternId = null
        dynamicRefreshHandler.removeCallbacks(dynamicRefreshTick)
        animationHandler.removeCallbacks(animationTick)
        activeAnimationId = null
        animationPlayer = null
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
        } catch (_: Exception) {
            try {
                startActivity(Intent().setComponent(ComponentName(
                    "com.nothing.thirdparty",
                    "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity",
                )))
            } catch (_: Exception) {
                updateStatus("Open Glyph Interface > Always-on Glyph Toy and choose Nothing Lab.")
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (ignored: Exception) {
                    Log.w(TAG, "Could not launch Settings", ignored)
                }
            }
        }
    }

    private fun isOurWallpaperActive(): Boolean = try {
        val info = WallpaperManager.getInstance(this).wallpaperInfo
        info?.packageName == packageName &&
            info.serviceName == VideoWallpaperService::class.java.name
    } catch (e: Exception) {
        Log.w(TAG, "Could not read active wallpaper state", e)
        false
    }

    private fun isGlyphEnabled(): Boolean? = try {
        Settings.Global.getInt(contentResolver, GLYPH_ENABLED_SETTING) != 0
    } catch (e: Exception) {
        Log.w(TAG, "Could not read Glyph Interface state", e)
        null
    }

    private fun readAlwaysOnActive(): Boolean? = try {
        contentResolver.query(
            "content://com.nothing.glyphtoyprovider/active_aod_toy_name".toUri(),
            null,
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst() || cursor.columnCount == 0) return@use false
            // Nothing OS exposes the active toy's label here, not its package name.
            // Match both forms because the provider varies by Nothing OS version.
            val packageMarker = packageName
            val labelMarker = "Personal Glyph Lab"
            (0 until cursor.columnCount).any { column ->
                val value = cursor.getString(column).orEmpty()
                value.contains(packageMarker, ignoreCase = true) ||
                    value.contains(labelMarker, ignoreCase = true)
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "Could not read active Always-on Glyph Toy", e)
        null
    }

    private fun notificationEnabled(id: String): Boolean = when (id) {
        "whatsapp_notification" -> store.whatsappAlertsEnabled
        "gmail_notification" -> store.gmailAlertsEnabled
        "instagram_notification" -> store.instagramAlertsEnabled
        "facebook_notification" -> store.facebookAlertsEnabled
        "messenger_notification" -> store.messengerAlertsEnabled
        "discord_notification" -> store.discordAlertsEnabled
        "google_notification" -> store.googleAlertsEnabled
        "xbox_notification" -> store.xboxAlertsEnabled
        "youtube_notification" -> store.youtubeAlertsEnabled
        "reddit_notification" -> store.redditAlertsEnabled
        "viber_notification" -> store.viberAlertsEnabled
        "outlook_notification" -> store.outlookAlertsEnabled
        "x_notification" -> store.xAlertsEnabled
        else -> false
    }

    private fun updateNotificationEnabled(id: String, enabled: Boolean) {
        when (id) {
            "whatsapp_notification" -> store.whatsappAlertsEnabled = enabled
            "gmail_notification" -> store.gmailAlertsEnabled = enabled
            "instagram_notification" -> store.instagramAlertsEnabled = enabled
            "facebook_notification" -> store.facebookAlertsEnabled = enabled
            "messenger_notification" -> store.messengerAlertsEnabled = enabled
            "discord_notification" -> store.discordAlertsEnabled = enabled
            "google_notification" -> store.googleAlertsEnabled = enabled
            "xbox_notification" -> store.xboxAlertsEnabled = enabled
            "youtube_notification" -> store.youtubeAlertsEnabled = enabled
            "reddit_notification" -> store.redditAlertsEnabled = enabled
            "viber_notification" -> store.viberAlertsEnabled = enabled
            "outlook_notification" -> store.outlookAlertsEnabled = enabled
            "x_notification" -> store.xAlertsEnabled = enabled
        }
        updateStatus("${GlyphPatterns.entries.firstOrNull { it.id == id }?.title ?: "Notification"} alerts ${if (enabled) "enabled" else "disabled"}.")
    }

    private fun testNotification(id: String) {
        if (!notificationEnabled(id)) {
            toast("Enable this notification Glyph first")
            return
        }
        store.triggerNotification(id, PREVIEW_DURATION_MS)
        previewDesign(id, forceForeground = true)
    }

    private fun hasNotificationAccess(): Boolean = try {
        getSystemService(NotificationManager::class.java)
            ?.isNotificationListenerAccessGranted(
                ComponentName(this, WhatsAppNotificationService::class.java),
            ) == true
    } catch (e: Exception) {
        Log.w(TAG, "Could not read notification access state", e)
        false
    }

    private fun openNotificationSettings() {
        try {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        } catch (e: Exception) {
            Log.w(TAG, "Could not open notification access settings", e)
            toast("Open Settings > Special app access > Notification access")
        }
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
        const val MAX_CUSTOM_JSON_BYTES = 2 * 1024 * 1024
        val DYNAMIC_PATTERN_IDS = setOf("battery", "volume", "day_progress")
    }
}
