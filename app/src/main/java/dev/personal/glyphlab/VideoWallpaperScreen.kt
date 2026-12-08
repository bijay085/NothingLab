package dev.personal.glyphlab

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.components.ThemeToggleIcon
import com.phoenix.nothingwidget.ui.components.WidgetTagRow
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceVideoOption(val video: DeviceVideo, val tag: String, val good: Boolean)
data class DeviceImageOption(val image: DeviceImage, val tag: String, val good: Boolean)

enum class WallpaperMediaType(val label: String) {
    VIDEO("Video"),
    IMAGE("Image"),
    GIF("GIF"),
}

@Composable
fun VideoWallpaperScreen(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    fitMode: WallpaperFitMode,
    onFitModeChange: (WallpaperFitMode) -> Unit,
    hasVideo: Boolean,
    wallpaperApplied: Boolean,
    statusText: String,
    requirementText: String,
    hasMediaPermission: Boolean,
    hasImagePermission: Boolean,
    deviceVideos: List<DeviceVideoOption>,
    deviceImages: List<DeviceImageOption>,
    deviceGifs: List<DeviceImageOption>,
    onRequestMediaPermission: () -> Unit,
    onRequestImagePermission: () -> Unit,
    onSelectDeviceVideo: (DeviceVideo) -> Unit,
    onSelectDeviceImage: (Uri) -> Unit,
    onChooseWallpaper: (WallpaperMediaType) -> Unit,
    onApplyWallpaper: () -> Unit,
    onRemoveVideo: () -> Unit,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val shape = RoundedCornerShape(dimensions.cornerRadius)
    var selectedType by rememberSaveable { mutableStateOf(WallpaperMediaType.VIDEO) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = dimensions.large)
            .padding(top = dimensions.small, bottom = dimensions.large * 2),
        verticalArrangement = Arrangement.spacedBy(dimensions.itemSpacing),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Set wallpaper",
                style = AppTheme.typography.title,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            ThemeToggleIcon(
                themeMode = themeMode,
                onToggle = {
                    onThemeModeChange(
                        when (themeMode) {
                            AppThemeMode.NOTHING_PREMIUM -> AppThemeMode.STUDIO_CLEAN
                            AppThemeMode.STUDIO_CLEAN -> AppThemeMode.NOTHING_PREMIUM
                        },
                    )
                },
            )
        }
        Text(
            "Choose a video, image, or GIF for your phone background.",
            style = AppTheme.typography.subtitle,
            color = colors.textSecondary,
        )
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceVariant),
                ) {
                    Text(
                        if (hasVideo) "ON" else "OFF",
                        style = AppTheme.typography.cardTitle,
                        color = if (hasVideo) colors.primary else colors.textSecondary,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Current wallpaper", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                    WidgetTagRow(
                        listOf(
                            when {
                                wallpaperApplied -> "APPLIED"
                                hasVideo -> "READY"
                                else -> "EMPTY"
                            },
                        ),
                    )
                    Text(statusText, style = AppTheme.typography.subtitle, color = colors.textSecondary)
                }
            }
            if (hasVideo) {
                WallpaperFitSelector(
                    selected = fitMode,
                    onSelected = onFitModeChange,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryActionButton(
                        text = "Set wallpaper",
                        onClick = onApplyWallpaper,
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryActionButton(
                        text = "Clear",
                        onClick = onRemoveVideo,
                        modifier = Modifier.weight(1f),
                        accent = false,
                    )
                }
            } else {
                PrimaryActionButton(
                    text = "Choose file",
                    onClick = { onChooseWallpaper(selectedType) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Text("Choose a source", style = AppTheme.typography.section, color = colors.textPrimary)
        WallpaperTypeTabs(
            selected = selectedType,
            onSelected = { selectedType = it },
        )
        Text(
            requirementText,
            style = AppTheme.typography.subtitle,
            color = colors.textSecondary,
        )

        if (selectedType == WallpaperMediaType.VIDEO) {
            if (!hasMediaPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.cardBorder, shape)
                        .padding(dimensions.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(dimensions.small),
                ) {
                    Text("Auto-load from your videos", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                    Text(
                        "List videos from your device with a resolution check, instead of " +
                            "opening the gallery picker every time.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                    SecondaryActionButton(
                        text = "Allow access",
                        onClick = onRequestMediaPermission,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Text("CHOOSE FROM DEVICE", style = AppTheme.typography.chip, color = colors.primary)
                if (deviceVideos.isEmpty()) {
                    Text("No videos found on this device.", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                }
                DeviceVideoList(
                    options = deviceVideos,
                    onSelect = onSelectDeviceVideo,
                )
            }
        } else {
            val isImageTab = selectedType == WallpaperMediaType.IMAGE
            val options = if (isImageTab) deviceImages else deviceGifs
            if (!hasImagePermission) {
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
            } else {
                Text(
                    "AVAILABLE FILES",
                    style = AppTheme.typography.chip,
                    color = colors.primary,
                )
                if (options.isEmpty()) {
                    Text(
                        if (isImageTab) "No images found on this device." else "No GIFs found on this device.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                } else {
                    DeviceImageList(
                        options = options,
                        onSelect = { onSelectDeviceImage(it.image.uri) },
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceVariant)
                .padding(dimensions.cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("POWER AND COMPATIBILITY", style = AppTheme.typography.chip, color = colors.textSecondary)
            Text(
                "Video wallpapers use more battery. Playback pauses automatically during " +
                    "battery saver or below 15% battery, and lock-screen behavior depends on " +
                    "your Android version and launcher.",
                style = AppTheme.typography.subtitle,
                color = colors.textSecondary,
            )
        }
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
                        .clip(RoundedCornerShape(10.dp))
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
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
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

@Composable
private fun DeviceVideoList(
    options: List<DeviceVideoOption>,
    onSelect: (DeviceVideo) -> Unit,
) {
    val colors = AppTheme.colors
    LazyColumn(
        modifier = Modifier.heightIn(max = 560.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = options,
            key = { it.video.uri.toString() },
            contentType = { "video" },
        ) { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(
                        1.dp,
                        if (option.good) colors.primary.copy(alpha = 0.65f) else colors.cardBorder,
                        RoundedCornerShape(16.dp),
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
                    Text(option.video.displayName, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    WidgetTagRow(mediaTags(option.video.widthPx, option.video.heightPx, option.tag))
                }
                Spacer(Modifier.width(8.dp))
                SecondaryActionButton(
                    text = "Select",
                    onClick = { onSelect(option.video) },
                    accent = option.good,
                )
            }
        }
    }
}

@Composable
private fun DeviceImageList(
    options: List<DeviceImageOption>,
    onSelect: (DeviceImageOption) -> Unit,
) {
    val colors = AppTheme.colors
    LazyColumn(
        modifier = Modifier.heightIn(max = 560.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = options,
            key = { it.image.uri.toString() },
            contentType = { "image" },
        ) { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(
                        1.dp,
                        if (option.good) colors.primary.copy(alpha = 0.65f) else colors.cardBorder,
                        RoundedCornerShape(16.dp),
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
                    Text(option.image.displayName, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    WidgetTagRow(
                        mediaTags(option.image.widthPx, option.image.heightPx, option.tag),
                    )
                }
                Spacer(Modifier.width(8.dp))
                SecondaryActionButton(
                    text = "Select",
                    onClick = { onSelect(option) },
                    accent = option.good,
                )
            }
        }
    }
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
) {
    val context = LocalContext.current
    var bitmap by remember(uri, isVideo) { mutableStateOf<Bitmap?>(thumbnailCache.get(uri.toString())) }
    LaunchedEffect(uri, isVideo) {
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
                thumbnail?.also { thumbnailCache.put(uri.toString(), it) }
            } catch (e: Exception) {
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
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
