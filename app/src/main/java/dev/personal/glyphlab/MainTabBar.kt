package dev.personal.glyphlab

import androidx.compose.foundation.layout.fillMaxHeight
import com.phoenix.nothingwidget.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.shadow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.phoenix.nothingwidget.ui.rememberWeatherLocationPermissionRequester
import com.phoenix.nothingwidget.ui.settings.FeedbackFilter
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlin.concurrent.thread
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.phoenix.nothingwidget.core.settings.SettingsRepository
import com.phoenix.nothingwidget.core.settings.TemperatureUnit
import com.phoenix.nothingwidget.ui.components.ThemeToggleIcon
import com.phoenix.nothingwidget.ui.components.featureSurface
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.components.softShadow
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.widgets.weather.WeatherLocationHelper
import com.phoenix.nothingwidget.widgets.weather.WeatherWidgetReceiver
import kotlinx.coroutines.launch

val MAIN_TAB_LABELS = listOf("Widgets", "Wallpaper", "Glyph")

@Composable
fun MainTabBar(
    selectedTab: Int,
    onThemeModeChange: (AppThemeMode) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onImportClick: (() -> Unit)? = null,
    onFilterClick: (() -> Unit)? = null,
    filterActive: Boolean = false,
    onInfoClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                // App logo + wordmark.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_nothing_widget_icon),
                        contentDescription = null,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Text(
                        "Nothing Lab",
                        style = AppTheme.typography.title,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, "Settings", tint = colors.textPrimary)
                }
                ThemeToggleIcon(isDark = colors.isDark, onToggle = {
                    onThemeModeChange(
                        if (colors.isDark) AppThemeMode.STUDIO_CLEAN else AppThemeMode.NOTHING_PREMIUM,
                    )
                })
            }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f).height(48.dp),
            singleLine = true,
            textStyle = AppTheme.typography.subtitle.copy(color = colors.textPrimary),
            placeholder = {
                Text(
                    "Search ${MAIN_TAB_LABELS[selectedTab].lowercase()}",
                    style = AppTheme.typography.subtitle,
                    color = colors.textMuted,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = colors.textSecondary,
                        )
                    }
                }
            },
            shape = RoundedCornerShape(dimensions.controlRadius + 2.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary.copy(alpha = 0.5f),
                unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedContainerColor = colors.surfaceVariant,
                unfocusedContainerColor = colors.surfaceVariant,
                cursorColor = colors.textPrimary,
            ),
        )
        if (onFilterClick != null) {
            val filterShape = RoundedCornerShape(dimensions.controlRadius + 2.dp)
            val ink = if (filterActive) colors.onPrimary else colors.textPrimary
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .softShadow(filterShape)
                    .clip(filterShape)
                    .background(if (filterActive) colors.primary else colors.card)
                    .border(1.dp, colors.cardBorder, filterShape)
                    .semantics { contentDescription = "Filter widgets" }
                    .clickable(role = Role.Button, onClick = onFilterClick),
            ) {
                androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                    val stroke = 1.8.dp.toPx()
                    val w = size.width
                    for ((row, knob) in listOf(0.3f, 0.7f).withIndex()) {
                        val y = w * (0.28f + 0.44f * row)
                        drawLine(ink, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), stroke)
                        drawCircle(if (filterActive) colors.primary else colors.card, w * 0.15f, androidx.compose.ui.geometry.Offset(w * knob, y))
                        drawCircle(ink, w * 0.15f, androidx.compose.ui.geometry.Offset(w * knob, y), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    }
                }
            }
        }
        if (onInfoClick != null) {
            val infoShape = RoundedCornerShape(dimensions.controlRadius + 2.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .softShadow(infoShape)
                    .clip(infoShape)
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, infoShape)
                    .semantics { contentDescription = "Wallpaper info" }
                    .clickable(role = Role.Button, onClick = onInfoClick),
            ) {
                val ink = colors.textPrimary
                androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                    val w = size.width
                    val stroke = 1.8.dp.toPx()
                    drawCircle(ink, w / 2 - stroke / 2, androidx.compose.ui.geometry.Offset(w / 2, w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    drawCircle(ink, 1.3.dp.toPx(), androidx.compose.ui.geometry.Offset(w / 2, w * 0.3f))
                    drawLine(ink, androidx.compose.ui.geometry.Offset(w / 2, w * 0.45f), androidx.compose.ui.geometry.Offset(w / 2, w * 0.74f), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
        if (onImportClick != null) {
            val importShape = RoundedCornerShape(dimensions.controlRadius + 2.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .softShadow(importShape)
                    .clip(importShape)
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, importShape)
                    .semantics { contentDescription = "Import Glyph JSON" }
                    .clickable(role = Role.Button, onClick = onImportClick),
            ) {
                val ink = colors.textPrimary
                androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
                    val w = size.width
                    val stroke = 1.8.dp.toPx()
                    drawLine(ink, androidx.compose.ui.geometry.Offset(w / 2, 1f), androidx.compose.ui.geometry.Offset(w / 2, w * 0.68f), stroke)
                    drawLine(ink, androidx.compose.ui.geometry.Offset(w * 0.28f, w * 0.46f), androidx.compose.ui.geometry.Offset(w / 2, w * 0.68f), stroke)
                    drawLine(ink, androidx.compose.ui.geometry.Offset(w * 0.72f, w * 0.46f), androidx.compose.ui.geometry.Offset(w / 2, w * 0.68f), stroke)
                    drawLine(ink, androidx.compose.ui.geometry.Offset(1f, w - 1f), androidx.compose.ui.geometry.Offset(w - 1f, w - 1f), stroke)
                }
            }
        }
        }
        }
    }
}
