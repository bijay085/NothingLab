package dev.personal.glyphlab

import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceVideoOption(val video: DeviceVideo, val tag: String, val good: Boolean)

@Composable
fun VideoWallpaperScreen(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    hasVideo: Boolean,
    statusText: String,
    requirementText: String,
    hasMediaPermission: Boolean,
    deviceVideos: List<DeviceVideoOption>,
    onRequestMediaPermission: () -> Unit,
    onSelectDeviceVideo: (DeviceVideo) -> Unit,
    onChooseVideo: () -> Unit,
    onApplyWallpaper: () -> Unit,
    onRemoveVideo: () -> Unit,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val shape = RoundedCornerShape(dimensions.cornerRadius)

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
                "Video wallpaper",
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
            "Pick a video to play behind your home and lock screen.",
            style = AppTheme.typography.subtitle,
            color = colors.textSecondary,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.cardBorder, shape)
                .padding(dimensions.cardPadding),
            verticalArrangement = Arrangement.spacedBy(dimensions.small),
        ) {
            Text("What this needs", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
            Text(requirementText, style = AppTheme.typography.subtitle, color = colors.textSecondary)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.card)
                .border(1.dp, if (hasVideo) colors.primary else colors.cardBorder, shape)
                .padding(dimensions.cardPadding),
            verticalArrangement = Arrangement.spacedBy(dimensions.small),
        ) {
            WidgetTagRow(listOf(if (hasVideo) "Video selected" else "No video selected"))
            Text(statusText, style = AppTheme.typography.subtitle, color = colors.textSecondary)
            SecondaryActionButton(
                text = "Choose from gallery",
                onClick = onChooseVideo,
                modifier = Modifier.fillMaxWidth(),
            )
            if (hasVideo) {
                PrimaryActionButton(
                    text = "Apply as wallpaper",
                    onClick = onApplyWallpaper,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryActionButton(
                    text = "Remove video",
                    onClick = onRemoveVideo,
                    modifier = Modifier.fillMaxWidth(),
                    accent = false,
                )
            }
        }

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
                    "Lets this screen list your device's videos directly, with a resolution " +
                        "check for each, instead of opening the gallery picker every time. " +
                        "Needs video-library access.",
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
            Text("Your videos", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
            if (deviceVideos.isEmpty()) {
                Text("No videos found on this device.", style = AppTheme.typography.subtitle, color = colors.textSecondary)
            }
            deviceVideos.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.card)
                        .border(1.dp, if (option.good) colors.primary else colors.cardBorder, shape)
                        .padding(dimensions.cardPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VideoThumbnail(
                        uri = option.video.uri,
                        modifier = Modifier.size(width = 64.dp, height = 48.dp),
                    )
                    Spacer(Modifier.width(dimensions.medium))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(option.video.displayName, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        WidgetTagRow(
                            listOf("${option.video.widthPx}x${option.video.heightPx}", option.tag),
                        )
                    }
                    Spacer(Modifier.width(dimensions.small))
                    PrimaryActionButton(
                        text = "Use",
                        onClick = { onSelectDeviceVideo(option.video) },
                    )
                }
            }
        }

        Text(
            "A video wallpaper uses more battery than a static image - it's continuously " +
                "decoding and rendering. It automatically falls back to a paused frame on " +
                "battery saver or below 15% battery, and resumes once that clears. Whether it " +
                "actually plays on the lock screen (rather than a static preview) depends on " +
                "your phone's Android version and launcher.",
            style = AppTheme.typography.subtitle,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun VideoThumbnail(uri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.loadThumbnail(uri, Size(160, 120), null)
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
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
