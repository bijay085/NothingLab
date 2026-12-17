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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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

/** Floating bottom navigation: a rounded bar above the content; the selected tab is an outlined pill with icon + label. */
@Composable
fun MainBottomBar(selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val barShape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .barShadow(barShape)
                .clip(barShape)
                .background(colors.card)
                .border(1.dp, colors.divider, barShape)
                .padding(horizontal = 8.dp),
        ) {
            MAIN_TAB_LABELS.forEachIndexed { index, label ->
                val selected = selectedTab == index
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(barShape)
                        .semantics { this.selected = selected }
                        .clickable(role = Role.Tab) {
                            if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTabSelected(index)
                        },
                ) {
                    if (selected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.primary.copy(alpha = 0.10f))
                                .border(1.5.dp, colors.primary, RoundedCornerShape(22.dp))
                                .padding(horizontal = 14.dp),
                        ) {
                            NavIcon(index = index, tint = colors.textPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = AppTheme.typography.category,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NavIcon(index = index, tint = colors.textSecondary)
                            Text(
                                text = label,
                                style = AppTheme.typography.category,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.barShadow(shape: androidx.compose.ui.graphics.Shape): Modifier =
    this.shadow(
        elevation = 12.dp,
        shape = shape,
        clip = false,
        ambientColor = AppTheme.colors.shadow.copy(alpha = 0.10f),
        spotColor = AppTheme.colors.shadow.copy(alpha = 0.22f),
    )
/** Drawn by hand: only the core icon set is a dependency. 0 = widgets grid, 1 = image, 2 = dashed ring. */
@Composable
private fun NavIcon(index: Int, tint: androidx.compose.ui.graphics.Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round)
        when (index) {
            0 -> listOf(3f to 3f, 13f to 3f, 3f to 13f, 13f to 13f).forEach { (x, y) ->
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(x * u, y * u),
                    size = Size(8f * u, 8f * u),
                    cornerRadius = CornerRadius(2f * u),
                )
            }
            1 -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3f * u, 3f * u),
                    size = Size(18f * u, 18f * u),
                    cornerRadius = CornerRadius(3f * u),
                    style = stroke,
                )
                val hills = Path().apply {
                    moveTo(5f * u, 17f * u)
                    lineTo(10f * u, 12f * u)
                    lineTo(14f * u, 16f * u)
                    lineTo(16f * u, 14f * u)
                    lineTo(19f * u, 17f * u)
                }
                drawPath(hills, color = tint, style = stroke)
            }
            else -> repeat(4) { i ->
                drawArc(
                    color = tint,
                    startAngle = i * 90f + 12f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = Offset(3f * u, 3f * u),
                    size = Size(18f * u, 18f * u),
                    style = Stroke(width = 2.4f * u, cap = StrokeCap.Round),
                )
            }
        }
    }
}
