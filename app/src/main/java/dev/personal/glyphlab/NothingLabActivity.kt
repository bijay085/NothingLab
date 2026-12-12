package dev.personal.glyphlab

import android.Manifest
import android.app.NotificationManager
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.database.ContentObserver
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.nothing.ketchum.GlyphMatrixManager
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.ui.MainScreen
import com.phoenix.nothingwidget.ui.components.screenArc
import com.phoenix.nothingwidget.widgets.utility.GlyphListWidget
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NothingLabActivity : ComponentActivity() {
    private val store by lazy { PatternStore(applicationContext) }
    private var manager: GlyphMatrixManager? = null
    private var connected by mutableStateOf(false)
    private var registeredPhone3 = false
    private var observingGlyphSetting = false
    private var ownsForegroundPreview = false
    private var glyphEnabled by mutableStateOf<Boolean?>(null)
    private var alwaysOnActive by mutableStateOf<Boolean?>(null)
    private var notificationAccessEnabled by mutableStateOf(false)
    private var selectedId by mutableStateOf("custom")
    private var brightness by mutableIntStateOf(55)
    private var customPattern by mutableStateOf(PixelPattern.blank())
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
    private var availableUpdateNotes by mutableStateOf<String?>(null)
    private var updateDownloadUrl: String? = null
    private var isCheckingForUpdate by mutableStateOf(false)
    private var updateProgress by mutableStateOf(UpdateProgress())
    @Volatile private var cancelUpdateDownload = false
    private var hasMediaPermission by mutableStateOf(false)
    private var hasImagePermission by mutableStateOf(false)
    private var deviceVideoOptions by mutableStateOf<List<DeviceVideoOption>>(emptyList())
    private var deviceImageOptions by mutableStateOf<List<DeviceImageOption>>(emptyList())
    private var deviceGifOptions by mutableStateOf<List<DeviceImageOption>>(emptyList())
    private var importingAnimation = false
    private var customAnimationRevision by mutableIntStateOf(0)
    private var animationLoad: Job? = null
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

    // Preview shows a specific design on the live channel without touching the real selection.
    // Null means "show whatever is actually selected"; set means "show this instead, for now".
    private var previewPatternId by mutableStateOf<String?>(null)

    // A fresh preview auto-reverts after PREVIEW_DURATION_MS; one already running just keeps going.
    private val previewAutoStopHandler = Handler(Looper.getMainLooper())
    private var previewAutoStopRunnable: Runnable? = null
    private val glyphSettingObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshGlyphEnabled()
        }
    }

    private val previewPreferences = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (manager != null &&
            (key == PatternStore.KEY_NOTIFICATION_ID || key == PatternStore.KEY_NOTIFICATION_UNTIL) &&
            alwaysOnActive == true && store.activeNotificationId() != null
        ) {
            stopLive(updateStatus = false)
            updateStatus("Preview stopped for an incoming notification.")
        }
    }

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

    private fun previewDesign(id: String) {
        if (!GlyphAnimationCatalog.isAvailable(id, GlyphDevice.isPhone3(store)) ||
            (id == "custom_animation" && store.selectedId != id)
        ) {
            updateStatus("This Glyph is unavailable for the selected phone model.")
            return
        }
        refreshGlyphEnabled()
        if (glyphEnabled != true) {
            updateStatus(glyphDisabledMessage())
            return
        }
        if (alwaysOnActive == true && store.activeNotificationId() != null) {
            updateStatus("A notification Glyph is active. Preview is available when it ends.")
            return
        }
        if (alwaysOnActive != true && !connected) {
            updateStatus("Enable Nothing Lab in Always-on Glyph settings to preview this design.")
            toast("Open Glyph settings to enable preview")
            openToySettings()
            return
        }
        if (!ownsForegroundPreview && store.foregroundPreviewActive) {
            updateStatus("Another Glyph preview is already open.")
            return
        }
        previewPatternId = id
        updateStatus("Preparing Glyph preview?")
        schedulePreviewAutoStop()
        startDirectPreview()
    }

    private fun clearGlyph() {
        stopLive(updateStatus = false)
        val blank = PixelPattern.blank()
        store.saveCustom(blank)
        customPattern = blank
        selectedId = "custom"
        updateStatus("Glyph cleared.")
        toast("Glyph cleared")
    }

    private fun startDirectPreview() {
        if (!ownsForegroundPreview) {
            ownsForegroundPreview = true
            // This main-thread update gives Always-on a chance to unbind the shared SDK instance first.
            store.foregroundPreviewActive = true
        }
        if (manager == null) {
            try {
                manager = GlyphMatrixManager.getInstance(applicationContext)
                manager?.init(callback)
            } catch (e: Exception) {
                Log.e(TAG, "Could not initialize foreground Glyph preview", e)
                stopLive(updateStatus = false)
                updateStatus("Could not start Glyph preview: ${e.javaClass.simpleName}")
                toast("Could not start Glyph preview")
            }
        } else if (connected) {
            displayOnPhone()
        }
    }

    private var statusText by mutableStateOf("Choose a design, then preview it on the rear Glyph.")
    private var uiReady = false

    private val jsonPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            importCustomAnimation {
                contentResolver.openInputStream(uri)?.use {
                    val bytes = it.readNBytes(GlyphAnimationJson.MAX_IMPORT_BYTES + 1)
                    require(bytes.size <= GlyphAnimationJson.MAX_IMPORT_BYTES) { "The JSON file is too large" }
                    bytes.toString(Charsets.UTF_8)
                } ?: throw IllegalArgumentException("The selected file could not be read")
            }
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

    // The result does not matter here: without it the update check simply stays silent.
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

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

    private suspend fun importCustomAnimation(readJson: () -> String): Boolean {
        if (importingAnimation) return false
        importingAnimation = true
        try {
            val imported = withContext(Dispatchers.IO) {
                val json = readJson()
                store.saveCustomAnimation(json.trim(), GlyphAnimationJson.parseImport(json))
            }
            val entry = imported.entry
            val selected = store.activePersonalAnimationId == entry.id && store.selectedId == "custom_animation"
            if (selected) {
                stopLive(updateStatus = false)
                selectedId = "custom_animation"
            }
            customAnimationRevision++
            val message = when {
                !imported.added && selected -> "Selected ${entry.name}, already in My Glyphs."
                !imported.added -> "${entry.name} is already in My Glyphs."
                selected -> "Imported and selected ${entry.name}."
                else -> "Saved ${entry.name} for ${if (entry.phone3) "Phone (3)" else "Phone (4a) Pro"}."
            }
            updateStatus(message)
            toast(message)
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Invalid custom Glyph JSON", e)
            updateStatus("Invalid Glyph JSON: " + (e.message ?: e.javaClass.simpleName))
            toast("Invalid Glyph JSON: " + (e.message ?: "unsupported format"))
            return false
        } finally {
            importingAnimation = false
        }
    }

    private suspend fun usePersonalAnimation(id: String) {
        val entry = withContext(Dispatchers.IO) { store.selectPersonalAnimation(id) }
        stopLive(updateStatus = false)
        selectedId = "custom_animation"
        customAnimationRevision++
        updateStatus("Selected ${entry.name}.")
    }

    private suspend fun removePersonalAnimation(id: String) {
        val wasSelected = selectedId == "custom_animation" && store.activePersonalAnimationId == id
        withContext(Dispatchers.IO) { store.removePersonalAnimation(id) }
        if (wasSelected) stopLive(updateStatus = false)
        selectedId = store.selectedId
        customAnimationRevision++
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
                val dest = WallpaperStore.replaceAsset(applicationContext) { output ->
                    contentResolver.openInputStream(uri)?.use { input -> input.copyTo(output) }
                        ?: throw IllegalStateException("No input stream for selected wallpaper")
                }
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
                val notes = release.optString("body", "")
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
                    availableUpdateNotes = if (availableUpdateVersion != null) notes.ifBlank { null } else null
                    isCheckingForUpdate = false
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not check for updates", e)
                runOnUiThread {
                    availableUpdateVersion = null
                    availableUpdateNotes = null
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

        if (updateProgress.phase == UpdateProgress.Phase.Downloading) return
        cancelUpdateDownload = false
        updateProgress = UpdateProgress(UpdateProgress.Phase.Downloading)
        Thread {
            var connection: HttpURLConnection? = null
            var partFile: File? = null
            try {
                connection = URL(downloadUrl).openConnection() as HttpURLConnection
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("APK download failed: ${connection.responseCode}")
                }
                val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
                // Only ever keep the APK being installed now.
                deleteDownloadedUpdates(cacheDir, olderThanMs = 0L)
                val apkFile = File(cacheDir, "$UPDATE_APK_PREFIX${safeVersion}.apk")
                val part = File(cacheDir, apkFile.name + ".part").also { partFile = it }
                val total = connection.contentLengthLong
                var downloaded = 0L
                var lastShown = 0L
                connection.inputStream.use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            if (cancelUpdateDownload) throw java.util.concurrent.CancellationException()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastShown >= 150L) {
                                lastShown = now
                                val shown = downloaded
                                runOnUiThread { updateProgress = UpdateProgress(UpdateProgress.Phase.Downloading, shown, total) }
                            }
                        }
                    }
                }
                if (total > 0 && downloaded != total) throw java.io.IOException("Download ended early")
                if (!part.renameTo(apkFile)) throw java.io.IOException("Could not save the update")
                runOnUiThread {
                    updateProgress = UpdateProgress(UpdateProgress.Phase.Installing, downloaded, total)
                    launchApkInstaller(apkFile)
                }
            } catch (_: java.util.concurrent.CancellationException) {
                partFile?.delete()
                runOnUiThread { updateProgress = UpdateProgress(UpdateProgress.Phase.Cancelled) }
            } catch (e: Exception) {
                Log.w(TAG, "Could not download update", e)
                partFile?.delete()
                val reason = when (e) {
                    is java.net.UnknownHostException, is java.net.SocketTimeoutException, is java.net.SocketException ->
                        "Connection lost. Check your internet and try again."
                    else -> "Could not download the update. Try again."
                }
                runOnUiThread { updateProgress = UpdateProgress(UpdateProgress.Phase.Failed, message = reason) }
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    /**
     * Deletes downloaded update APKs. [olderThanMs] keeps a just-downloaded APK the system
     * installer may still be reading (it's 0 right before starting a fresh download).
     */
    private fun deleteDownloadedUpdates(dir: File, olderThanMs: Long) {
        val cutoff = System.currentTimeMillis() - olderThanMs
        dir.listFiles { file ->
            file.isFile && file.name.startsWith(UPDATE_APK_PREFIX) && file.name.endsWith(".apk") &&
                file.lastModified() <= cutoff
        }?.forEach { it.delete() }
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
            updateProgress = UpdateProgress(UpdateProgress.Phase.Failed, message = "Could not open the installer. Try again.")
        }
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
                registeredPhone3 = GlyphDevice.isPhone3(store)
                if (!current.register(GlyphDevice.registerId(registeredPhone3))) {
                    stopLive(updateStatus = false)
                    updateStatus("Glyph Matrix access was rejected by the phone")
                    toast("Glyph Matrix access was rejected by the phone")
                    return
                }
                connected = true
                displayOnPhone()
            } catch (e: Exception) {
                Log.e(TAG, "Cannot register live Glyph display", e)
                stopLive(updateStatus = false)
                updateStatus("Glyph connection failed: ${e.javaClass.simpleName}")
                toast("Glyph connection failed: ${e.javaClass.simpleName}")
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            if (manager == null) return
            stopLive(updateStatus = false)
            updateStatus("Glyph Matrix disconnected")
            toast("Glyph Matrix disconnected")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            // Storage: drop update APKs left over from earlier in-app updates (10-20 MB each).
            val cache = cacheDir
            Thread { deleteDownloadedUpdates(cache, olderThanMs = STALE_UPDATE_APK_MS) }.start()
        }
        UpdateCheckWorker.schedule(applicationContext)
        UpdateCheckWorker.prefs(this).let { prefs ->
            // Ask once; the update notice cannot show without it.
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                !prefs.getBoolean(UpdateCheckWorker.KEY_ASKED_PERMISSION, false)
            ) {
                prefs.edit().putBoolean(UpdateCheckWorker.KEY_ASKED_PERMISSION, true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        selectedId = store.selectedId
        brightness = store.brightness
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
            var glyphImportSheet by rememberSaveable { mutableStateOf(false) }
            var wallpaperInfoOpen by rememberSaveable { mutableStateOf(false) }
            val visitedTabs = remember { mutableStateListOf<Int>() }
            var widgetFilter by rememberSaveable { mutableStateOf("All") }
            var widgetFilterSheet by rememberSaveable { mutableStateOf(false) }

            // Scrolling a list closes the keyboard so the results aren't stuck behind it.
            val focusManager = LocalFocusManager.current
            val hideKeyboardOnScroll = remember(focusManager) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (available.y != 0f) focusManager.clearFocus()
                        return Offset.Zero
                    }
                }
            }

            NothingWidgetTheme(themeMode = themeMode) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    if (!wallpaperPreviewMode) {
                        MainTabBar(
                        selectedTab = selectedTab,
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
                        availableUpdateNotes = availableUpdateNotes,
                        isCheckingForUpdate = isCheckingForUpdate,
                        onCheckForUpdates = ::checkForUpdates,
                        onInstallUpdate = ::installAvailableUpdate,
                        updateProgress = updateProgress,
                        onCancelUpdate = { cancelUpdateDownload = true },
                        onOpenGlyphSettings = ::openGlyphSettings,
                        onOpenToySettings = ::openToySettings,
                        onOpenNotificationSettings = ::openNotificationSettings,
                        onImportClick = if (selectedTab == 2) ({ glyphImportSheet = true }) else null,
                        onFilterClick = if (selectedTab == 0) ({ widgetFilterSheet = true }) else null,
                        filterActive = widgetFilter != "All",
                        onInfoClick = if (selectedTab == 1) ({ wallpaperInfoOpen = true }) else null,
                    )
                    }
                    Box(modifier = Modifier.weight(1f).nestedScroll(hideKeyboardOnScroll)) {
                        SideEffect { if (selectedTab !in visitedTabs) visitedTabs.add(selectedTab) }
                        // Warm the other tabs shortly after launch so the first switch is already smooth.
                        LaunchedEffect(Unit) {
                            for (tab in listOf(2, 1, 0)) {
                                kotlinx.coroutines.delay(400)
                                if (tab !in visitedTabs) visitedTabs.add(tab)
                            }
                        }
                        if (2 in visitedTabs || selectedTab == 2) TabHost(visible = selectedTab == 2, decoration = Modifier.screenArc(2)) {
                            GlyphLibraryScreen(
                                notificationAccessEnabled = notificationAccessEnabled,
                                selectedId = selectedId,
                                pattern = selectedPattern(),
                                connected = connected,
                                glyphEnabled = glyphEnabled,
                                alwaysOnActive = alwaysOnActive,
                                statusText = statusText,
                                onPatternSelected = ::selectPattern,
                                onPreviewDesign = ::previewDesign,
                                onClearGlyph = ::clearGlyph,
                                onShowPattern = { previewDesign(selectedId) },
                                onOpenGlyphSettings = ::openGlyphSettings,
                                onStopPreview = { stopLive() },
                                onImportJson = ::openGlyphJsonPicker,
                                showImportSheet = glyphImportSheet,
                                onImportSheetChange = { glyphImportSheet = it },
                                onImportJsonText = { json -> importCustomAnimation { json } },
                                personalAnimationRevision = customAnimationRevision,
                                onUsePersonalAnimation = ::usePersonalAnimation,
                                onRemovePersonalAnimation = ::removePersonalAnimation,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                notificationEnabled = ::notificationEnabled,
                                onNotificationEnabledChanged = ::updateNotificationEnabled,
                            )
                        }
                        if (1 in visitedTabs || selectedTab == 1) TabHost(visible = selectedTab == 1, decoration = Modifier.screenArc(1)) {
                            VideoWallpaperScreen(
                                showInfo = wallpaperInfoOpen,
                                onInfoDismiss = { wallpaperInfoOpen = false },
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
                        if (0 in visitedTabs || selectedTab == 0) TabHost(visible = selectedTab == 0) {
                            MainScreen(
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                applyTopInset = false,
                                searchQuery = searchQuery,
                                filterLabel = widgetFilter,
                                showFilterSheet = widgetFilterSheet,
                                onFilterSheetChange = { widgetFilterSheet = it },
                                onFilterSelected = { widgetFilter = it },
                            )
                        }
                    // Hidden while the keyboard is open so it doesn't ride above it.
                    val density = LocalDensity.current
                    val barVisible = !wallpaperPreviewMode && WindowInsets.ime.getBottom(density) == 0
                    val navInset = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
                    SideEffect {
                        // Scrolling screens pad their bottom by this so nothing hides behind the floating bar.
                        FloatingBarInset.value = if (barVisible) 80.dp + navInset else 0.dp
                    }
                    if (barVisible) {
                        MainBottomBar(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            selectedTab = selectedTab,
                            onTabSelected = {
                                wallpaperPreviewMode = false
                                selectedTab = it
                                searchQuery = ""
                            },
                        )
                    }
                        }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        store.preferences.registerOnSharedPreferenceChangeListener(previewPreferences)
        observingGlyphSetting = runCatching {
            contentResolver.registerContentObserver(
                Settings.Global.getUriFor(GLYPH_ENABLED_SETTING),
                false,
                glyphSettingObserver,
            )
        }.onFailure { Log.w(TAG, "Could not observe Glyph Interface state", it) }.isSuccess
        val app = applicationContext
        // Cached once; the Glyph tab then shows finished thumbnails instead of filling them in.
        lifecycleScope.launch(Dispatchers.IO) { GlyphAnimationCatalog.warmPreviews(app) }
        launchWidgetWork(TAG) {
            CalendarRenderer.renderAll(app)
            CalendarAgendaRenderer.renderAll(app)
            GlyphListWidget.refresh(app)
        }
        if (WeatherLocationHelper.hasLocationPermission(this)) {
            // Location fix + network fetch only when the cached weather is stale.
            WeatherWidgetReceiver.refreshIfStale(this)
        }
        if (ScreenTimeRepository.hasUsageAccess(this)) {
            ScreenTimeWidgetReceiver.requestRefresh(this)
            ScreenTimeLargeWidgetReceiver.requestRefresh(this)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshGlyphEnabled()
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
            customPattern = store.custom()
        }
    }

    @androidx.compose.runtime.Composable
    private fun selectedPattern(): PixelPattern {
        val id = selectedId
        if (id == "custom") return customPattern
        if (GlyphAnimationCatalog.find(id) == null) return GlyphPatterns.build(id)
        val phone3 = GlyphDevice.isPhone3(store)
        return key(id, phone3, customAnimationRevision) {
            val cached = remember { GlyphAnimationCatalog.cachedPreview(id, phone3)?.pattern }
            val pattern by produceState(cached ?: PixelPattern.blank()) {
                if (cached == null) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { GlyphAnimationCatalog.previewPattern(applicationContext, id) }
                            .getOrDefault(PixelPattern.blank())
                    }
                }
            }
            pattern
        }
    }

    private fun selectPattern(id: String) {
        if (!GlyphAnimationCatalog.isAvailable(id, GlyphDevice.isPhone3(store))) {
            updateStatus("This Glyph is unavailable for the selected phone model.")
            return
        }
        val title = GlyphPatterns.entry(id).title
        store.selectedId = id
        selectedId = id
        refreshGlyphPreviewWidgets()
        stopLive(updateStatus = false)
        val message = if (alwaysOnActive == true) "\"$title\" selected as your default Glyph."
            else "\"$title\" saved. Turn on the Always-on Glyph Toy to show it."
        updateStatus(message)
        toast(message)
    }

    private fun refreshGlyphPreviewWidgets() {
        val app = applicationContext
        launchWidgetWork(TAG) {
            GlyphListWidget.refresh(app)
        }
    }

    private fun displayOnPhone() {
        val current = manager ?: return
        if (!connected) return
        if (glyphEnabled != true || registeredPhone3 != GlyphDevice.isPhone3(store)) {
            stopLive(updateStatus = false)
            updateStatus(if (glyphEnabled != true) glyphDisabledMessage() else "Phone model changed. Start the preview again.")
            return
        }
        try {
            val activeId = previewPatternId ?: selectedId
            val animation = GlyphAnimationCatalog.find(activeId)
            val title = GlyphPatterns.entry(activeId).title
            if (animation != null) {
                if (activeAnimationId != activeId) {
                    animationLoad?.cancel()
                    animationHandler.removeCallbacks(animationTick)
                    activeAnimationId = activeId
                    animationPlayer = null
                    animationLoad = lifecycleScope.launch {
                        try {
                            val loaded = withContext(Dispatchers.IO) {
                                GlyphAnimationCatalog.load(applicationContext, activeId)
                            }
                            if (!connected || (previewPatternId ?: selectedId) != activeId) {
                                activeAnimationId = null
                                return@launch
                            }
                            animationPlayer = GlyphAnimationPlayer(loaded)
                            displayOnPhone()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            stopLive(updateStatus = false)
                            Log.e(TAG, "Cannot load Glyph animation", e)
                            updateStatus("Failed to load '$title': " + (e.message ?: e.javaClass.simpleName))
                        }
                    }
                    return
                }
                val player = animationPlayer ?: return
                val frame = player.frameAt(SystemClock.elapsedRealtime())
                val sdkFrame = GlyphRenderer.animationFrame(frame, store)
                if (sdkFrame == null) {
                    stopLive(updateStatus = false)
                    updateStatus("This animation is unavailable for the active phone model.")
                    return
                }
                current.setAppMatrixFrame(sdkFrame)
                animationHandler.removeCallbacks(animationTick)
                if (!player.isStatic) {
                    animationHandler.postDelayed(animationTick, player.millisUntilNextFrame(SystemClock.elapsedRealtime()))
                }
            } else {
                animationLoad?.cancel()
                animationHandler.removeCallbacks(animationTick)
                activeAnimationId = null
                animationPlayer = null
                val pattern = if (activeId == "custom") customPattern else GlyphPatterns.build(activeId, this)
                GlyphRenderer.sendFromActivity(current, pattern, store)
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
            stopLive(updateStatus = false)
            updateStatus("Failed to send pattern: ${e.javaClass.simpleName}")
            toast("Failed to send pattern: ${e.javaClass.simpleName}")
        }
    }

    private fun stopLive(updateStatus: Boolean = true) {
        cancelPreviewAutoStop()
        previewPatternId = null
        animationLoad?.cancel()
        animationHandler.removeCallbacks(animationTick)
        activeAnimationId = null
        animationPlayer = null
        val current = manager
        manager = null
        connected = false
        if (current != null) {
            runCatching { current.closeAppMatrix() }
                .onFailure { Log.w(TAG, "Failed to close live preview", it) }
            runCatching { current.unInit() }
                .onFailure { Log.w(TAG, "Failed to disconnect live preview", it) }
        }
        if (ownsForegroundPreview) {
            ownsForegroundPreview = false
            store.foregroundPreviewActive = false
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

    private fun refreshGlyphEnabled() {
        glyphEnabled = isGlyphEnabled()
        if (glyphEnabled != true && manager != null) {
            stopLive(updateStatus = false)
            updateStatus(glyphDisabledMessage())
        }
    }

    private fun glyphDisabledMessage(): String = if (glyphEnabled == false) {
        "Glyph Interface is off. Enable it in system settings first."
    } else {
        "Could not verify Glyph Interface status. Check system settings first."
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

    private fun notificationEnabled(id: String): Boolean = store.notificationAlertsEnabled(id)

    private fun updateNotificationEnabled(id: String, enabled: Boolean) {
        store.setNotificationAlertsEnabled(id, enabled)
        val title = if (GlyphPatterns.isSelectable(id)) GlyphPatterns.entry(id).title else "Notification"
        updateStatus(
            when {
                !enabled -> "$title alerts disabled."
                notificationAccessEnabled -> "$title alerts enabled."
                else -> "$title alerts saved, but they won't fire until Notification access is allowed."
            },
        )
    }

    private fun hasNotificationAccess(): Boolean = try {
        getSystemService(NotificationManager::class.java)
            ?.isNotificationListenerAccessGranted(
                ComponentName(this, GlyphNotificationService::class.java),
            ) == true
    } catch (e: Exception) {
        Log.w(TAG, "Could not read notification access state", e)
        false
    }

    /** Opens straight to this app's "Allow notification access" toggle; falls back to the list. */
    private fun openNotificationSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(this, GlyphNotificationService::class.java).flattenToString(),
                ),
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not open notification access details", e)
            try {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (e2: Exception) {
                Log.w(TAG, "Could not open notification access settings", e2)
                toast("Open Settings > Special app access > Notification access")
            }
        }
    }

    /** Opens Nothing's own Glyph page; falls back to the main Settings screen on other builds. */
    private fun openGlyphSettings() {
        try {
            startActivity(Intent().setComponent(ComponentName("com.nothing.glyph", "com.nothing.glyph.MainActivity")))
            updateStatus("Tap the gear at the top right, switch Glyph Interface on, then come back.")
        } catch (e: Exception) {
            Log.w(TAG, "Could not open the Glyph page, using system settings", e)
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
                updateStatus("Open Glyph Interface in Settings and switch it on.")
            } catch (e2: Exception) {
                Log.w(TAG, "Could not open system settings", e2)
                updateStatus("Enable Glyph Interface in the phone's system settings.")
            }
        }
    }

    private fun updateStatus(value: String) {
        runOnUiThread { statusText = value }
    }

    // Reserved for discrete, user-initiated actions (select, preview, errors) - never from the
    // animation refresh ticks, which fire many times a second and would spam toasts.
    private var currentToast: Toast? = null
    private fun toast(message: String) {
        runOnUiThread {
            currentToast?.cancel()
            currentToast = Toast.makeText(this, message, Toast.LENGTH_SHORT).also { it.show() }
        }
    }

    override fun onStop() {
        store.preferences.unregisterOnSharedPreferenceChangeListener(previewPreferences)
        if (observingGlyphSetting) {
            contentResolver.unregisterContentObserver(glyphSettingObserver)
            observingGlyphSetting = false
        }
        stopLive(updateStatus = false)
        super.onStop()
    }

    private companion object {
        const val TAG = "NothingLab"
        const val UPDATE_APK_PREFIX = "NothingLab-"
        const val STALE_UPDATE_APK_MS = 60L * 60L * 1000L
        const val PREVIEW_DURATION_MS = 10_000L
        const val GLYPH_ENABLED_SETTING = "led_effect_enable"
    }
}


/** Keeps a tab composed (scroll and loaded state survive switching) but zero-sized, undrawn and untouchable. */
private fun Modifier.hiddenWhen(hidden: Boolean): Modifier =
    if (!hidden) this else this.clipToBounds().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(0, 0) { placeable.place(0, 0) }
    }

/** A kept-alive tab: switching is instant; a hidden tab keeps its state but takes no space and is not drawn. */
@androidx.compose.runtime.Composable
private fun TabHost(visible: Boolean, decoration: Modifier = Modifier, content: @androidx.compose.runtime.Composable () -> Unit) {
    Box(Modifier.fillMaxSize().hiddenWhen(!visible).then(decoration)) { content() }
}
