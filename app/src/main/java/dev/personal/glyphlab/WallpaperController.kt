package dev.personal.glyphlab

import android.Manifest
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * State holder for the Wallpaper tab: selected asset, media library options, fit/sound switches,
 * and the system live-wallpaper picker flows. Owned by [NothingLabActivity] for its lifetime.
 */
internal class WallpaperController(
    private val activity: ComponentActivity,
    private val toast: (String) -> Unit,
) {
    // Read lazily: controllers are constructed as Activity fields before attach().
    private val appContext: Context get() = activity.applicationContext
    private val contentResolver get() = appContext.contentResolver

    var hasWallpaperVideo by mutableStateOf(false)
    var wallpaperApplied by mutableStateOf(false)
    var wallpaperAssetUri by mutableStateOf<Uri?>(null)
    var wallpaperAssetRevision by mutableLongStateOf(0L)
    var wallpaperMimeType by mutableStateOf<String?>(null)
    var wallpaperPreviewMode by mutableStateOf(false)
    var wallpaperFitMode by mutableStateOf(WallpaperFitMode.SMART_CROP)
    var wallpaperKeepRunningWhenLocked by mutableStateOf(true)
    var wallpaperSoundEnabled by mutableStateOf(false)
    var wallpaperSoundWhileLocked by mutableStateOf(false)
    var wallpaperStatusText by mutableStateOf("Nothing selected yet.")
    var hasMediaPermission by mutableStateOf(false)
    var hasImagePermission by mutableStateOf(false)
    var deviceVideoOptions by mutableStateOf<List<DeviceVideoOption>>(emptyList())
    var deviceImageOptions by mutableStateOf<List<DeviceImageOption>>(emptyList())
    var deviceGifOptions by mutableStateOf<List<DeviceImageOption>>(emptyList())

    private var pendingWallpaperType = WallpaperMediaType.VIDEO

    private val videoPicker = activity.registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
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

    private val mediaPermissionLauncher = activity.registerForActivityResult(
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

    private val imagePermissionLauncher = activity.registerForActivityResult(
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

    fun onCreate() {
        val file = WallpaperStore.currentFile(appContext)
        hasWallpaperVideo = file != null
        wallpaperAssetUri = file?.let { Uri.fromFile(it) }
        wallpaperMimeType = WallpaperStore.mimeType(appContext)
        wallpaperApplied = isOurWallpaperActive()
        wallpaperFitMode = WallpaperStore.fitMode(appContext)
        wallpaperKeepRunningWhenLocked = WallpaperStore.keepRunningWhenLocked(appContext)
        wallpaperSoundEnabled = WallpaperStore.soundEnabled(appContext)
        wallpaperSoundWhileLocked = WallpaperStore.soundWhileLocked(appContext)
        if (hasWallpaperVideo) {
            wallpaperStatusText = if (wallpaperApplied) {
                "Wallpaper is currently applied."
            } else {
                "Wallpaper ready. Tap Set as wallpaper when ready."
            }
            pendingWallpaperType = when (wallpaperMimeType.orEmpty()) {
                "image/gif" -> WallpaperMediaType.GIF
                in "image/jpeg", "image/png", "image/webp" -> WallpaperMediaType.IMAGE
                else -> WallpaperMediaType.VIDEO
            }
        }
        hasMediaPermission = activity.checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED ||
            activity.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        hasImagePermission = activity.checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED ||
            activity.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (hasMediaPermission) loadDeviceVideos()
        if (hasImagePermission) loadDeviceImages()
    }

    fun onResume() {
        wallpaperApplied = isOurWallpaperActive()
        wallpaperAssetUri = WallpaperStore.currentFile(appContext)?.let { Uri.fromFile(it) }
        wallpaperMimeType = WallpaperStore.mimeType(appContext)
        if (hasWallpaperVideo) {
            wallpaperStatusText = if (wallpaperApplied) {
                "Wallpaper is currently applied."
            } else {
                "Wallpaper ready. Tap Set as wallpaper when ready."
            }
        }
    }

    private fun loadDeviceVideos() {
        if (!hasMediaPermission) return
        Thread {
            val options = try {
                DeviceVideos.list(appContext).map { video ->
                    val verdict = VideoWallpaperAnalyzer.describe(
                        appContext, video.widthPx, video.heightPx,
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
            activity.runOnUiThread { deviceVideoOptions = options }
        }.start()
    }

    private fun loadDeviceImages() {
        if (!hasImagePermission) return
        Thread {
            val images = try {
                val imageOptions = toImageOptions(
                    DeviceImages.list(appContext, gifOnly = false),
                )
                val gifOptions = toImageOptions(
                    DeviceImages.list(appContext, gifOnly = true),
                )
                imageOptions to gifOptions
            } catch (e: Exception) {
                Log.e(TAG, "Could not list device images", e)
                emptyList<DeviceImageOption>() to emptyList()
            }
            activity.runOnUiThread {
                deviceImageOptions = images.first
                deviceGifOptions = images.second
            }
        }.start()
    }

    private fun toImageOptions(images: List<DeviceImage>): List<DeviceImageOption> =
        images.map { image ->
            val verdict = VideoWallpaperAnalyzer.describe(
                appContext, image.widthPx, image.heightPx,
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

    fun requestMediaPermission() {
        mediaPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ),
        )
    }

    fun requestImagePermission() {
        imagePermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ),
        )
    }

    fun chooseWallpaper(type: WallpaperMediaType) {
        pendingWallpaperType = type
        val mediaType = when (type) {
            WallpaperMediaType.VIDEO -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
            WallpaperMediaType.IMAGE -> ActivityResultContracts.PickVisualMedia.ImageOnly
            WallpaperMediaType.GIF -> ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif")
        }
        videoPicker.launch(PickVisualMediaRequest(mediaType))
    }

    fun selectDeviceVideo(video: DeviceVideo) =
        copyWallpaperAssetToStore(video.uri, previewOnly = true)

    fun previewDeviceVideo(video: DeviceVideo) =
        copyWallpaperAssetToStore(video.uri, previewOnly = false)

    fun selectDeviceImage(uri: Uri) =
        copyWallpaperAssetToStore(uri, previewOnly = true)

    fun previewDeviceImage(uri: Uri) =
        copyWallpaperAssetToStore(uri, previewOnly = false)

    fun wallpaperTypeLabel(mimeType: String): String = when {
        mimeType == "image/gif" -> "GIF wallpaper"
        mimeType.startsWith("video/") -> "Video wallpaper"
        mimeType.startsWith("image/") -> "Image wallpaper"
        else -> "Wallpaper"
    }

    fun copyWallpaperAssetToStore(uri: Uri, previewOnly: Boolean = false) {
        wallpaperStatusText = "Copying wallpaper..."
        Thread {
            try {
                val mimeType = contentResolver.getType(uri)
                    ?: throw IllegalStateException("Unknown wallpaper type")
                val dest = WallpaperStore.replaceAsset(appContext) { output ->
                    contentResolver.openInputStream(uri)?.use { input -> copyBounded(input, output) }
                        ?: throw IllegalStateException("No input stream for selected wallpaper")
                }
                WallpaperStore.setMimeType(appContext, mimeType)
                val videoInfo = if (mimeType.startsWith("video/")) {
                    VideoWallpaperAnalyzer.analyze(appContext, dest)
                } else {
                    null
                }
                val fitMode = if (videoInfo != null) {
                    fitModeFor(videoInfo.widthPx, videoInfo.heightPx)
                } else {
                    fitModeForImage(dest)
                }
                WallpaperStore.setFitMode(appContext, fitMode)
                val detail = videoInfo?.detail
                    ?: "${if (mimeType == "image/gif") "GIF" else "Image"} ready to use as wallpaper."
                activity.runOnUiThread {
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
                    val action = if (previewOnly) {
                        "Opening system wallpaper preview"
                    } else if (wallpaperApplied) {
                        "Wallpaper is currently applied"
                    } else {
                        "Tap Set as wallpaper"
                    }
                    toast("${wallpaperTypeLabel(mimeType)} ready • Fit: ${fitMode.label} • $action")
                    if (previewOnly) openWallpaperSystemPreview()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not copy selected wallpaper", e)
                val reason = e.message ?: e.javaClass.simpleName
                activity.runOnUiThread {
                    wallpaperStatusText = "Could not use that wallpaper: $reason"
                    toast("Could not use that wallpaper: $reason")
                }
            }
        }.start()
    }

    /** Bounds the copy so a huge picked file cannot fill filesDir. */
    private fun copyBounded(input: java.io.InputStream, output: java.io.OutputStream) {
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= MAX_WALLPAPER_BYTES) { "The wallpaper is larger than 256 MB." }
            output.write(buffer, 0, read)
        }
    }

    private fun fitModeForImage(file: java.io.File): WallpaperFitMode {
        val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(file.absolutePath, options)
        return fitModeFor(options.outWidth, options.outHeight)
    }

    private fun fitModeFor(width: Int, height: Int): WallpaperFitMode {
        val ratio = if (width > 0 && height > 0) width.toFloat() / height.toFloat() else 0f
        return if (ratio in 0.35f..0.75f) WallpaperFitMode.SMART_CROP else WallpaperFitMode.FIT
    }

    fun updateWallpaperFitMode(mode: WallpaperFitMode) {
        wallpaperFitMode = mode
        WallpaperStore.setFitMode(appContext, mode)
    }

    fun updateWallpaperKeepRunningWhenLocked(enabled: Boolean) {
        wallpaperKeepRunningWhenLocked = enabled
        WallpaperStore.setKeepRunningWhenLocked(appContext, enabled)
    }

    fun updateWallpaperSoundEnabled(enabled: Boolean) {
        wallpaperSoundEnabled = enabled
        WallpaperStore.setSoundEnabled(appContext, enabled)
    }

    fun updateWallpaperSoundWhileLocked(enabled: Boolean) {
        wallpaperSoundWhileLocked = enabled
        WallpaperStore.setSoundWhileLocked(appContext, enabled)
    }

    private fun openWallpaperSystemPreview() {
        if (WallpaperStore.currentFile(appContext) == null) {
            toast("Choose a wallpaper file first")
            return
        }
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(activity, VideoWallpaperService::class.java),
            )
            activity.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Could not open live wallpaper preview", e)
            toast("Could not open the system wallpaper preview: " + e.javaClass.simpleName)
        }
    }

    fun applyWallpaperVideo() {
        if (WallpaperStore.currentFile(appContext) == null) {
            toast("Choose a wallpaper file first")
            return
        }
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(activity, VideoWallpaperService::class.java),
            )
            activity.startActivity(intent)
            wallpaperStatusText = "Choose Set wallpaper in the system preview."
        } catch (e: Exception) {
            Log.e(TAG, "Could not open live wallpaper picker", e)
            toast("Could not open the system wallpaper picker: ${e.javaClass.simpleName}")
        }
    }

    fun clearWallpaper(target: WallpaperClearTarget) {
        try {
            val flags = when (target) {
                WallpaperClearTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperClearTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperClearTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            WallpaperManager.getInstance(appContext).clear(flags)
        } catch (e: Exception) {
            Log.w(TAG, "Could not clear active wallpaper through the system", e)
        }
        val hadWallpaper = WallpaperStore.currentFile(appContext) != null
        WallpaperStore.clear(appContext)
        hasWallpaperVideo = false
        wallpaperAssetUri = null
        wallpaperAssetRevision++
        wallpaperMimeType = null
        wallpaperApplied = false
        wallpaperStatusText = if (hadWallpaper) {
            "Wallpaper cleared from " + target.label.lowercase() + "."
        } else {
            "No wallpaper selected."
        }
        toast(wallpaperStatusText)
    }

    private fun isOurWallpaperActive(): Boolean = try {
        val info = WallpaperManager.getInstance(appContext).wallpaperInfo
        info?.packageName == appContext.packageName &&
            info.serviceName == VideoWallpaperService::class.java.name
    } catch (e: Exception) {
        Log.w(TAG, "Could not read active wallpaper state", e)
        false
    }

    private companion object {
        const val TAG = "NothingLab"
        const val MAX_WALLPAPER_BYTES = 256L * 1024L * 1024L
    }
}
