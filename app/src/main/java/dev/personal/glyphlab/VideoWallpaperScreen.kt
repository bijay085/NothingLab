package dev.personal.glyphlab

import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.util.LruCache
import android.util.Size
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.components.WidgetTagRow
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceVideoOption(val video: DeviceVideo, val tag: String, val good: Boolean)
data class DeviceImageOption(val image: DeviceImage, val tag: String, val good: Boolean)

enum class WallpaperMediaType(val label: String) {
    VIDEO("Video"),
    IMAGE("Image"),
    GIF("GIF"),
}

enum class WallpaperClearTarget(val label: String) {
    HOME("Home screen"),
    LOCK("Lock screen"),
    BOTH("Both screens"),
}

@Composable
fun VideoWallpaperScreen(
    fitMode: WallpaperFitMode,
    onFitModeChange: (WallpaperFitMode) -> Unit,
    hasVideo: Boolean,
    wallpaperApplied: Boolean,
    activeWallpaperLabel: String?,
    selectedAssetUri: Uri?,
    wallpaperMimeType: String?,
    wallpaperAssetRevision: Long,
    statusText: String,
    requirementText: String,
    showInfo: Boolean = false,
    onInfoDismiss: () -> Unit = {},
    hasMediaPermission: Boolean,
    hasImagePermission: Boolean,
    deviceVideos: List<DeviceVideoOption>,
    deviceImages: List<DeviceImageOption>,
    deviceGifs: List<DeviceImageOption>,
    onRequestMediaPermission: () -> Unit,
    onRequestImagePermission: () -> Unit,
    onSelectDeviceVideo: (DeviceVideo) -> Unit,
    onPreviewDeviceVideo: (DeviceVideo) -> Unit,
    onSelectDeviceImage: (Uri) -> Unit,
    onPreviewDeviceImage: (Uri) -> Unit,
    onChooseWallpaper: (WallpaperMediaType) -> Unit,
    onApplyWallpaper: (WallpaperFitMode) -> Unit,
    onClearWallpaper: (WallpaperClearTarget) -> Unit,
    onPreviewModeChanged: (Boolean) -> Unit,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val shape = RoundedCornerShape(dimensions.cornerRadius)
    var selectedType by rememberSaveable(wallpaperMimeType) {
        mutableStateOf(
            when {
                wallpaperMimeType == "image/gif" -> WallpaperMediaType.GIF
                wallpaperMimeType?.startsWith("image/") == true -> WallpaperMediaType.IMAGE
                else -> WallpaperMediaType.VIDEO
            },
        )
    }
    var isPreviewing by rememberSaveable { mutableStateOf(false) }
    val query = searchQuery.trim()
    val filteredVideos = remember(deviceVideos, query) {
        deviceVideos.filter { query.isEmpty() || it.video.displayName.contains(query, ignoreCase = true) }
    }
    val filteredImages = remember(deviceImages, query) {
        deviceImages.filter { query.isEmpty() || it.image.displayName.contains(query, ignoreCase = true) }
    }
    LaunchedEffect(isPreviewing) {
        onPreviewModeChanged(isPreviewing)
    }

    val filteredGifs = remember(deviceGifs, query) {
        deviceGifs.filter { query.isEmpty() || it.image.displayName.contains(query, ignoreCase = true) }
    }

    if (isPreviewing) {
        WallpaperPreviewPane(
            fitMode = fitMode,
            onFitModeChange = onFitModeChange,
            selectedAssetUri = selectedAssetUri,
            wallpaperMimeType = wallpaperMimeType,
            statusText = statusText,
            onApplyWallpaper = onApplyWallpaper,
            onBack = { isPreviewing = false },
        )
        return
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = dimensions.large,
            end = dimensions.large,
            top = dimensions.medium,
            bottom = dimensions.large * 2 + FloatingBarInset.value,
        ),
        verticalArrangement = Arrangement.spacedBy(dimensions.medium),
    ) {
        if (wallpaperApplied) item(key = "active") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                .background(colors.card)
                .cardDecoration()
                .border(1.dp, if (hasVideo) colors.primary else colors.cardBorder, shape)
                .padding(dimensions.cardPadding),
            verticalArrangement = Arrangement.spacedBy(dimensions.medium),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(dimensions.previewSize)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant),
                ) {
                    if (selectedAssetUri != null) {
                        VideoThumbnail(
                            uri = selectedAssetUri,
                            isVideo = wallpaperMimeType?.startsWith("video/") == true,
                            modifier = Modifier.fillMaxSize(),
                            fitMode = fitMode,
                            cacheRevision = wallpaperAssetRevision,
                        )
                    } else {
                        Text(
                            "ON",
                            style = AppTheme.typography.cardTitle,
                            color = colors.primary,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Active wallpaper",
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    WidgetTagRow(listOf("Activated"))
                    Text(
                        "Active: " + (activeWallpaperLabel ?: "Wallpaper"),
                        style = AppTheme.typography.subtitle,
                        color = colors.primary,
                    )
                    Text(statusText, style = AppTheme.typography.subtitle, color = colors.textSecondary)
                }
            }
            SecondaryActionButton(
                text = "Clear",
                onClick = { onClearWallpaper(WallpaperClearTarget.BOTH) },
                modifier = Modifier.fillMaxWidth(),
                accent = false,
            )
        }
        }

        item(key = "tabs") { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WallpaperTypeTabs(
                selected = selectedType,
                onSelected = { selectedType = it },
                modifier = Modifier.weight(1f),
            )
            if (!wallpaperApplied) {
                CompactButton(
                    text = "Choose file",
                    onClick = { onChooseWallpaper(selectedType) },
                    filled = false,
                    modifier = Modifier.width(112.dp),
                )
            }
        } }
        if (showInfo) item(key = "info") {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = onInfoDismiss,
                containerColor = colors.card,
                text = {
                    Text(
                        when (selectedType) {
                            WallpaperMediaType.VIDEO -> requirementText
                            WallpaperMediaType.IMAGE -> "Images are scaled and cropped to fit your screen."
                            WallpaperMediaType.GIF -> "GIFs loop automatically and are scaled to fit your screen."
                        },
                        style = AppTheme.typography.subtitle,
                        color = colors.textPrimary,
                    )
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = onInfoDismiss) { Text("OK", color = colors.primary) }
                },
            )
        }

        if (selectedType == WallpaperMediaType.VIDEO) {
            if (!hasMediaPermission) {
                item(key = "video-permission") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.cardBorder, shape)
                            .padding(dimensions.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(dimensions.small),
                    ) {
                        Text("Allow video access to browse device videos.", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                        SecondaryActionButton(
                            text = "Allow access",
                            onClick = onRequestMediaPermission,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                if (filteredVideos.isEmpty()) {
                    item(key = "video-empty") {
                        Column(verticalArrangement = Arrangement.spacedBy(dimensions.small)) {
                            if (query.isNotEmpty()) {
                                Text("No videos found for \"$query\".", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                                SecondaryActionButton(text = "Clear search", onClick = { onSearchQueryChange("") })
                            } else {
                                Text("No videos found on this device.", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                            }
                        }
                    }
                }
                deviceVideoItems(
                    options = filteredVideos,
                    onSelect = onSelectDeviceVideo,
                    onPreview = {
                        isPreviewing = true
                        onPreviewDeviceVideo(it)
                    },
                )
            }
        } else {
            val isImageTab = selectedType == WallpaperMediaType.IMAGE
            val options = if (isImageTab) filteredImages else filteredGifs
            if (!hasImagePermission) {
                item(key = "image-permission") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.surfaceVariant)
                            .padding(dimensions.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(dimensions.small),
                    ) {
                        Text("ACCESS YOUR MEDIA", style = AppTheme.typography.chip, color = colors.primary)
                        Text(
                            "Allow image access to list ${if (isImageTab) "images" else "GIFs"} on this device.",
                            style = AppTheme.typography.subtitle,
                            color = colors.textSecondary,
                        )
                        SecondaryActionButton(
                            text = "Allow access",
                            onClick = onRequestImagePermission,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (options.isEmpty()) {
                item(key = "image-empty") {
                    Column(verticalArrangement = Arrangement.spacedBy(dimensions.small)) {
                        if (query.isNotEmpty()) {
                            Text(
                                "No " + (if (isImageTab) "images" else "GIFs") + " found for \"$query\".",
                                style = AppTheme.typography.subtitle,
                                color = colors.textSecondary,
                            )
                            SecondaryActionButton(text = "Clear search", onClick = { onSearchQueryChange("") })
                        } else {
                            Text(
                                if (isImageTab) "No images found on this device." else "No GIFs found on this device.",
                                style = AppTheme.typography.subtitle,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            } else {
                deviceImageItems(
                    options = options,
                    onSelect = { onSelectDeviceImage(it.image.uri) },
                    onPreview = {
                        isPreviewing = true
                        onPreviewDeviceImage(it.image.uri)
                    },
                )
            }
        }
    }
}
@Composable
private fun WallpaperPreviewPane(
    fitMode: WallpaperFitMode,
    onFitModeChange: (WallpaperFitMode) -> Unit,
    selectedAssetUri: Uri?,
    wallpaperMimeType: String?,
    statusText: String,
    onApplyWallpaper: (WallpaperFitMode) -> Unit,
    onBack: () -> Unit,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val containerSize = LocalWindowInfo.current.containerSize
    val screenAspectRatio = if (containerSize.width > 0 && containerSize.height > 0) {
        containerSize.width.toFloat() / containerSize.height.toFloat()
    } else {
        9f / 20f
    }
    var compactPreview by rememberSaveable { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = dimensions.large, vertical = dimensions.large),
        verticalArrangement = Arrangement.spacedBy(dimensions.medium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Wallpaper preview",
                style = AppTheme.typography.title,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            SecondaryActionButton(
                text = if (compactPreview) "Full" else "Compact",
                onClick = { compactPreview = !compactPreview },
                accent = false,
            )
        }
        Text(
            "Try each fit mode before applying this wallpaper.",
            style = AppTheme.typography.subtitle,
            color = colors.textSecondary,
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (compactPreview) Modifier.height(420.dp)
                    else Modifier.aspectRatio(screenAspectRatio),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = if (compactPreview) {
                    Modifier
                        .width(maxHeight * screenAspectRatio)
                        .fillMaxHeight()
                } else {
                    Modifier.fillMaxSize()
                }
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius)),
                contentAlignment = Alignment.Center,
            ) {
                if (selectedAssetUri != null) {
                    WallpaperPreviewMedia(
                        uri = selectedAssetUri,
                        isVideo = wallpaperMimeType?.startsWith("video/") == true,
                        fitMode = fitMode,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text("No wallpaper selected", color = colors.textSecondary)
                }
            }
        }
        Text(statusText, style = AppTheme.typography.subtitle, color = colors.textSecondary)
        WallpaperFitSelector(selected = fitMode, onSelected = onFitModeChange)
        PrimaryActionButton(
            text = "Select",
            onClick = { onApplyWallpaper(fitMode) },
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryActionButton(
            text = "Back",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            accent = false,
        )
    }
}

@Composable
private fun WallpaperFitSelector(
    selected: WallpaperFitMode,
    onSelected: (WallpaperFitMode) -> Unit,
) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("WALLPAPER FIT", style = AppTheme.typography.chip, color = colors.textSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WallpaperFitMode.entries.forEach { mode ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected == mode) colors.primary else colors.surfaceVariant)
                        .clickable { onSelected(mode) }
                        .padding(vertical = 9.dp),
                ) {
                    Text(
                        mode.label,
                        style = AppTheme.typography.chip,
                        color = if (selected == mode) colors.onPrimary else colors.chipUnselectedText,
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperTypeTabs(
    selected: WallpaperMediaType,
    onSelected: (WallpaperMediaType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WallpaperMediaType.entries.forEach { type ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected == type) colors.primary else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelected(type) }
                    .padding(vertical = 10.dp),
            ) {
                Text(
                    text = type.label,
                    style = AppTheme.typography.chip,
                    color = if (selected == type) colors.onPrimary else colors.chipUnselectedText,
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.deviceVideoItems(
    options: List<DeviceVideoOption>,
    onSelect: (DeviceVideo) -> Unit,
    onPreview: (DeviceVideo) -> Unit,
) {
    run {
        items(
            items = options,
            key = { it.video.uri.toString() },
            contentType = { "video" },
        ) { option ->
            val colors = AppTheme.colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.card)
                    .border(
                        1.dp,
                        if (option.good) colors.primary.copy(alpha = 0.65f) else colors.cardBorder,
                        RoundedCornerShape(12.dp),
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VideoThumbnail(
                    uri = option.video.uri,
                    isVideo = true,
                    modifier = Modifier.size(
                        width = THUMBNAIL_WIDTH.dp,
                        height = thumbnailHeight(option.video.widthPx, option.video.heightPx).dp,
                    ),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        option.video.displayName,
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    WidgetTagRow(mediaTags(option.video.widthPx, option.video.heightPx, option.tag))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactButton(
                            text = "Preview",
                            onClick = { onPreview(option.video) },
                            filled = false,
                            icon = androidx.compose.material.icons.Icons.Filled.PlayArrow,
                            modifier = Modifier.weight(1f),
                        )
                        CompactButton(
                            text = "Select",
                            onClick = { onSelect(option.video) },
                            filled = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.deviceImageItems(
    options: List<DeviceImageOption>,
    onSelect: (DeviceImageOption) -> Unit,
    onPreview: (DeviceImageOption) -> Unit,
) {
    run {
        items(
            items = options,
            key = { it.image.uri.toString() },
            contentType = { "image" },
        ) { option ->
            val colors = AppTheme.colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.card)
                    .border(
                        1.dp,
                        if (option.good) colors.primary.copy(alpha = 0.65f) else colors.cardBorder,
                        RoundedCornerShape(12.dp),
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VideoThumbnail(
                    uri = option.image.uri,
                    isVideo = false,
                    modifier = Modifier.size(
                        width = THUMBNAIL_WIDTH.dp,
                        height = thumbnailHeight(option.image.widthPx, option.image.heightPx).dp,
                    ),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        option.image.displayName,
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    WidgetTagRow(
                        mediaTags(option.image.widthPx, option.image.heightPx, option.tag),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactButton(
                            text = "Preview",
                            onClick = { onPreview(option) },
                            filled = false,
                            icon = androidx.compose.material.icons.Icons.Filled.PlayArrow,
                            modifier = Modifier.weight(1f),
                        )
                        CompactButton(
                            text = "Select",
                            onClick = { onSelect(option) },
                            filled = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private class WallpaperPreviewSurfaceView(
    context: android.content.Context,
) : SurfaceView(context), SurfaceHolder.Callback {
    private var mediaPlayer: MediaPlayer? = null
    private var mediaUri: Uri? = null
    private var fitMode: WallpaperFitMode = WallpaperFitMode.FIT

    init {
        holder.addCallback(this)
    }

    fun updateMedia(uri: Uri, mode: WallpaperFitMode) {
        val mediaChanged = mediaUri != uri
        val modeChanged = fitMode != mode
        mediaUri = uri
        fitMode = mode

        if (mediaChanged || modeChanged) {
            releasePlayer()
            if (holder.surface.isValid) {
                preparePlayer()
            }
        } else if (mediaPlayer?.isPlaying != true) {
            mediaPlayer?.start()
        }
    }

    private fun preparePlayer() {
        val uri = mediaUri ?: return
        if (mediaPlayer != null) return

        mediaPlayer = MediaPlayer().apply {
            try {
                setDataSource(context, uri)
                isLooping = true
                setVolume(0f, 0f)
                setVideoScalingMode(
                    when (fitMode) {
                        WallpaperFitMode.FIT -> MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT
                        WallpaperFitMode.FILL, WallpaperFitMode.SMART_CROP ->
                            MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                    },
                )
                setSurface(holder.surface)
                setOnPreparedListener { it.start() }
                setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    true
                }
                prepareAsync()
            } catch (_: Exception) {
                releasePlayer()
            }
        }
    }

    private fun releasePlayer() {
        mediaPlayer?.run {
            setOnPreparedListener(null)
            setOnErrorListener(null)
            reset()
            release()
        }
        mediaPlayer = null
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        preparePlayer()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        releasePlayer()
    }

    fun release() {
        releasePlayer()
        holder.removeCallback(this)
    }
}

@Composable
private fun WallpaperPreviewMedia(
    uri: Uri,
    isVideo: Boolean,
    fitMode: WallpaperFitMode,
    modifier: Modifier = Modifier,
) {
    if (!isVideo) {
        VideoThumbnail(
            uri = uri,
            isVideo = false,
            fitMode = fitMode,
            modifier = modifier,
        )
        return
    }

    val context = LocalContext.current
    val previewView = remember(context) { WallpaperPreviewSurfaceView(context) }

    DisposableEffect(previewView) {
        onDispose { previewView.release() }
    }

    AndroidView(
        modifier = modifier,
        factory = { previewView },
        update = { it.updateMedia(uri, fitMode) },
    )
}

private const val THUMBNAIL_WIDTH = 78

private fun thumbnailHeight(widthPx: Int, heightPx: Int): Int {
    val aspectRatio = if (widthPx > 0 && heightPx > 0) {
        widthPx.toFloat() / heightPx.toFloat()
    } else {
        1.5f
    }
    return (THUMBNAIL_WIDTH / aspectRatio).toInt().coerceIn(48, 88)
}

private fun mediaTags(widthPx: Int, heightPx: Int, verdict: String): List<String> {
    val ratio = if (widthPx > 0 && heightPx > 0) {
        var a = widthPx
        var b = heightPx
        while (b != 0) {
            val remainder = a % b
            a = b
            b = remainder
        }
        "${widthPx / a}:${heightPx / a}"
    } else {
        "ratio unknown"
    }
    return listOf("${widthPx}x${heightPx}", ratio, verdict)
}

private val thumbnailCache = LruCache<String, Bitmap>(24)

@Composable
private fun VideoThumbnail(
    uri: Uri,
    isVideo: Boolean,
    modifier: Modifier = Modifier,
    fitMode: WallpaperFitMode = WallpaperFitMode.FIT,
    cacheRevision: Long = 0L,
) {
    val context = LocalContext.current
    val cacheKey = "${uri}#$cacheRevision"
    var bitmap by remember(uri, isVideo, cacheRevision) { mutableStateOf<Bitmap?>(thumbnailCache.get(cacheKey)) }
    LaunchedEffect(uri, isVideo, cacheRevision) {
        if (bitmap != null) return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) {
            try {
                val thumbnail = if (isVideo) {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                        MediaMetadataRetriever().run {
                            try {
                                setDataSource(descriptor.fileDescriptor)
                                getScaledFrameAtTime(
                                    -1L,
                                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                                    240,
                                    240,
                                )
                            } finally {
                                release()
                            }
                        }
                    }
                } else {
                    context.contentResolver.loadThumbnail(uri, Size(240, 240), null)
                }
                thumbnail?.also { thumbnailCache.put(cacheKey, it) }
            } catch (_: Exception) {
                null
            }
        }
    }

    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceVariant),
    ) {
        // Same focus rule as the real wallpaper, so the preview shows what will be kept.
        val focus by produceState<Pair<Float, Float>?>(null, bitmap, fitMode, isVideo) {
            val shown = bitmap
            value = if (shown != null && !isVideo && fitMode == WallpaperFitMode.SMART_CROP) {
                withContext(Dispatchers.Default) { WallpaperFocus.find(shown) }
            } else null
        }
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = when (fitMode) {
                    WallpaperFitMode.FIT -> ContentScale.Fit
                    WallpaperFitMode.FILL, WallpaperFitMode.SMART_CROP -> ContentScale.Crop
                },
                alignment = focus?.let { (fx, fy) -> androidx.compose.ui.BiasAlignment(fx * 2 - 1, fy * 2 - 1) }
                    ?: Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}