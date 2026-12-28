package dev.personal.glyphlab
import androidx.compose.foundation.layout.fillMaxHeight
import com.phoenix.nothingwidget.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.shadow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Activity
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.phoenix.nothingwidget.ui.rememberWeatherLocationPermissionRequester
import com.phoenix.nothingwidget.ui.settings.FeedbackFilter
import com.phoenix.nothingwidget.ui.components.FilledSecondaryActionButton
import com.phoenix.nothingwidget.ui.components.PillChip
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlin.concurrent.thread
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Brush
import com.phoenix.nothingwidget.core.settings.SettingsRepository
import com.phoenix.nothingwidget.core.settings.TemperatureUnit
import com.phoenix.nothingwidget.ui.components.BackButton
import com.phoenix.nothingwidget.ui.components.ThemeToggleIcon
import com.phoenix.nothingwidget.ui.components.featureSurface
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.components.softShadow
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.widgets.weather.WeatherLocationHelper
import com.phoenix.nothingwidget.widgets.weather.WeatherWidgetReceiver
import kotlinx.coroutines.launch

@Composable
internal fun GlobalSettingsScreen(
    onDismiss: () -> Unit,
    glyphEnabled: Boolean?,
    alwaysOnActive: Boolean?,
    notificationAccessEnabled: Boolean,
    wallpaperKeepRunningWhenLocked: Boolean,
    wallpaperSoundEnabled: Boolean,
    wallpaperSoundWhileLocked: Boolean,
    onWallpaperKeepRunningChanged: (Boolean) -> Unit,
    onWallpaperSoundChanged: (Boolean) -> Unit,
    onWallpaperSoundWhileLockedChanged: (Boolean) -> Unit,
    availableUpdateVersion: String?,
    availableUpdateNotes: String?,
    isCheckingForUpdate: Boolean,
    updateCheckStatus: UpdateCheckStatus,
    onCheckForUpdates: (Boolean) -> Unit,
    onInstallUpdate: () -> Unit,
    updateProgress: UpdateProgress,
    onCancelUpdate: () -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onOpenToySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = AppTheme.colors
    val glyphStore = remember { PatternStore(context) }
    var matrixModel by remember { mutableStateOf(glyphStore.glyphMatrixModel) }
    var glyphBrightness by remember { mutableIntStateOf(glyphStore.brightness) }
    var exactAlarmsAllowed by remember {
        mutableStateOf(context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true)
    }
    var showEssentialKey by remember { mutableStateOf(false) }
    var essentialKeyAccess by remember { mutableStateOf(isEssentialKeyServiceEnabled(context)) }
    val temperatureUnit by SettingsRepository.temperatureUnitFlow(context)
        .collectAsState(initial = TemperatureUnit.CELSIUS)
    var locationGranted by remember {
        mutableStateOf(WeatherLocationHelper.hasLocationPermission(context))
    }
    val requestLocationPermission = rememberWeatherLocationPermissionRequester { granted ->
        locationGranted = granted
    }
    LifecycleResumeEffect(Unit) {
        locationGranted = WeatherLocationHelper.hasLocationPermission(context)
        exactAlarmsAllowed = context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
        essentialKeyAccess = isEssentialKeyServiceEnabled(context)
        onPauseOrDispose { }
    }
    var showReleaseNotes by remember(availableUpdateVersion) { mutableStateOf(false) }
    var showReleaseHistory by remember { mutableStateOf(false) }
    var manualUpdateCheck by remember { mutableStateOf(false) }
    LaunchedEffect(updateCheckStatus, manualUpdateCheck) {
        if (manualUpdateCheck && updateCheckStatus != UpdateCheckStatus.Checking &&
            updateCheckStatus != UpdateCheckStatus.Idle
        ) {
            kotlinx.coroutines.delay(2_200)
            val message = when (updateCheckStatus) {
                UpdateCheckStatus.UpdateAvailable -> "New version $availableUpdateVersion is available."
                UpdateCheckStatus.UpToDate -> "You’re already on the latest version."
                UpdateCheckStatus.Failed -> "Couldn’t check for updates. Try again."
                else -> null
            }
            if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            manualUpdateCheck = false
        }
    }
    val version = remember {
        context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.PackageInfoFlags.of(0),
        ).versionName ?: "unknown"
    }
    LaunchedEffect(Unit) { onCheckForUpdates(false) }

    // Backup: both run off the main thread; the message is shown only after the file work really finished.
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    fun say(message: String, reload: Boolean = false) = mainHandler.post {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        if (reload) generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()?.recreate()
    }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) thread {
            say(
                try {
                    val summary = context.contentResolver.openOutputStream(uri, "wt")?.use { SettingsBackup.write(context, it) }
                        ?: throw java.io.IOException("Could not open the file")
                    "Saved ${summary.settings} settings and ${summary.glyphs} Glyphs."
                } catch (e: Exception) {
                    "Could not save the backup: ${e.message ?: e.javaClass.simpleName}"
                },
            )
        }
    }
    val restoreBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) thread {
            try {
                val summary = context.contentResolver.openInputStream(uri)?.use { SettingsBackup.restore(context, it) }
                    ?: throw java.io.IOException("Could not open the file")
                say("Restored ${summary.settings} settings and ${summary.glyphs} Glyphs.", reload = true)
            } catch (e: Exception) {
                say("Could not restore: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.background, colors.backgroundMuted),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BackButton(onClick = onDismiss)
            Text("Settings", style = AppTheme.typography.title, color = colors.textPrimary)
            SettingsGroup("Essential Key") {
                SettingsRow(
                    title = "Press actions",
                    subtitle = "Single, double and long press",
                    status = (if (essentialKeyAccess) "On" else "Off") to essentialKeyAccess,
                    onClick = { showEssentialKey = true },
                )
            }
            SettingsGroup("Appearance") {
                    AppThemeMode.entries.forEach { mode ->
                        SettingsRow(
                            title = mode.label,
                            subtitle = mode.description,
                            onClick = { onThemeModeChange(mode) },
                            isSelected = themeMode == mode,
                            trailing = { SettingsRadio(themeMode == mode) },
                        )
                    }
                }
                SettingsGroup("Wallpaper") {
                    SettingsRow(
                        title = "Keep running while locked",
                        trailing = { SettingsSwitch(wallpaperKeepRunningWhenLocked, onWallpaperKeepRunningChanged) },
                    )
                    SettingsRow(
                        title = "Wallpaper sound",
                        trailing = { SettingsSwitch(wallpaperSoundEnabled, onWallpaperSoundChanged) },
                    )
                    SettingsRow(
                        title = "Sound while locked",
                        subtitle = "Only applies when wallpaper sound is on",
                        trailing = { SettingsSwitch(wallpaperSoundWhileLocked, onWallpaperSoundWhileLockedChanged) },
                    )
                }
                SettingsGroup("Weather") {
                    listOf(TemperatureUnit.CELSIUS, TemperatureUnit.FAHRENHEIT).forEach { unit ->
                        SettingsRow(
                            title = unit.label,
                            onClick = {
                                if (temperatureUnit != unit) {
                                    scope.launch {
                                        SettingsRepository.setTemperatureUnit(context, unit)
                                        WeatherWidgetReceiver.pushCurrent(context)
                                    }
                                }
                            },
                            isSelected = temperatureUnit == unit,
                            trailing = { SettingsRadio(temperatureUnit == unit) },
                        )
                    }
                }
                SettingsGroup("Glyph Matrix") {
                    // Only on Auto: a manual Phone (3) / Phone (4a) Pro choice (saved, so it stays after a restart) overrides a wrong detection.
                    if (matrixModel == PatternStore.MODEL_AUTO && GlyphDevice.detectedLabel !in listOf("Phone (3)", "Phone (4a) Pro")) {
                        Text(
                            "This phone is not a Phone (3) or Phone (4a) Pro, so it has no Glyph Matrix. Don’t use the Glyph features on this device.",
                            style = AppTheme.typography.category,
                            color = colors.alert,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                        )
                    }
                    listOf(
                        PatternStore.MODEL_AUTO to "Auto (detected: ${GlyphDevice.detectedLabel})",
                        PatternStore.MODEL_PHONE3 to "Phone (3)",
                        PatternStore.MODEL_4A_PRO to "Phone (4a) Pro",
                    ).forEach { (value, label) ->
                        SettingsRow(
                            title = label,
                            subtitle = if (value == PatternStore.MODEL_AUTO) "Restart Nothing Lab after changing the model." else null,
                            onClick = {
                                if (matrixModel != value) {
                                    glyphStore.glyphMatrixModel = value
                                    matrixModel = value
                                    say("$label selected. Restart Nothing Lab to apply the Glyph Matrix.")
                                }
                            },
                            isSelected = matrixModel == value,
                            trailing = { SettingsRadio(matrixModel == value) },
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Text(
                            "Glyph brightness • $glyphBrightness%",
                            style = AppTheme.typography.section,
                            color = colors.textPrimary,
                        )
                        Slider(
                            value = glyphBrightness.toFloat(),
                            onValueChange = { glyphBrightness = it.toInt().coerceIn(1, 100) },
                            onValueChangeFinished = {
                                if (glyphStore.brightness != glyphBrightness) {
                                    glyphStore.brightness = glyphBrightness
                                }
                            },
                            valueRange = 1f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.primary,
                                activeTrackColor = colors.primary,
                                inactiveTrackColor = colors.cardBorder,
                            ),
                        )
                    }
                }
                SettingsGroup("Access") {
                    SettingsRow(
                        title = "Glyph Interface",
                        subtitle = "Glyph Matrix",
                        status = when (glyphEnabled) {
                            true -> "On" to true
                            false -> "Off" to false
                            null -> "Unknown" to false
                        },
                        onClick = onOpenGlyphSettings,
                    )
                    SettingsRow(
                        title = "Always-on Glyph Toy",
                        subtitle = "Glyph Matrix",
                        status = when (alwaysOnActive) {
                            true -> "On" to true
                            false -> "Off" to false
                            null -> "Unknown" to false
                        },
                        onClick = onOpenToySettings,
                    )
                    SettingsRow(
                        title = "Notification access",
                        subtitle = "Glyph notifications",
                        status = (if (notificationAccessEnabled) "On" else "Off") to notificationAccessEnabled,
                        onClick = onOpenNotificationSettings,
                    )
                    SettingsRow(
                        title = "Location access",
                        subtitle = if (locationGranted) "Weather · App info → Permissions" else "Weather · tap to allow",
                        status = (if (locationGranted) "On" else "Off") to locationGranted,
                        onClick = if (locationGranted) {
                            {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                                Toast.makeText(context, "Open Permissions, then Location.", Toast.LENGTH_SHORT).show()
                            }
                        } else requestLocationPermission,
                    )
                    SettingsRow(
                        title = "Exact completion alarm",
                        subtitle = "Focus session",
                        status = (if (exactAlarmsAllowed) "On" else "Off") to exactAlarmsAllowed,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.fromParts("package", context.packageName, null),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                    )
                }
                SettingsGroup("Backup") {
                    SettingsRow(
                        title = "Save settings to a file",
                        subtitle = "Glyph and wallpaper settings. Widgets and the wallpaper picture are not included.",
                        onClick = { saveBackup.launch("nothing_lab_backup.zip") },
                        trailing = { SettingsAction("Save") },
                    )
                    SettingsRow(
                        title = "Restore from a file",
                        subtitle = "Replaces the current Glyph and wallpaper settings",
                        onClick = { restoreBackup.launch(arrayOf("*/*")) },
                        trailing = { SettingsAction("Restore") },
                    )
                }
                SettingsGroup("About") {
                    SettingsRow(
                        title = "Version",
                        subtitle = if (isCheckingForUpdate) "Checking for updates…" else null,
                        onClick = if (isCheckingForUpdate) null else {
                            {
                                manualUpdateCheck = true
                                onCheckForUpdates(true)
                                Toast.makeText(context, "Checking for a new version…", Toast.LENGTH_SHORT).show()
                            }
                        },
                        trailing = { SettingsValue("v$version") },
                    )
                    if (availableUpdateVersion != null) {
                        val downloading = updateProgress.phase == UpdateProgress.Phase.Downloading
                        SettingsRow(
                            title = when (updateProgress.phase) {
                                UpdateProgress.Phase.Downloading -> "Downloading $availableUpdateVersion"
                                UpdateProgress.Phase.Installing -> "Ready to install $availableUpdateVersion"
                                UpdateProgress.Phase.Failed -> "Download stopped"
                                UpdateProgress.Phase.Cancelled -> "Download cancelled"
                                UpdateProgress.Phase.Idle -> "Update to $availableUpdateVersion"
                            },
                            subtitle = when (updateProgress.phase) {
                                UpdateProgress.Phase.Downloading -> updateProgress.fraction?.let {
                                    "%.1f of %.1f MB · %d%%".format(
                                        updateProgress.downloaded / 1_048_576f,
                                        updateProgress.total / 1_048_576f,
                                        (it * 100).toInt(),
                                    )
                                } ?: "%.1f MB downloaded".format(updateProgress.downloaded / 1_048_576f)
                                UpdateProgress.Phase.Installing -> "Confirm the install on the system screen. If nothing appears, tap Install again."
                                UpdateProgress.Phase.Failed -> updateProgress.message
                                UpdateProgress.Phase.Cancelled -> "Tap Install to start again."
                                UpdateProgress.Phase.Idle -> null
                            },
                            onClick = if (downloading) onCancelUpdate else onInstallUpdate,
                            trailing = {
                                SettingsAction(
                                    when (updateProgress.phase) {
                                        UpdateProgress.Phase.Downloading -> "Cancel"
                                        UpdateProgress.Phase.Failed -> "Retry"
                                        else -> "Install"
                                    },
                                )
                            },
                        )
                        if (downloading) {
                            val fraction = updateProgress.fraction
                            val barModifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                            if (fraction != null) {
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = barModifier,
                                    color = colors.primary,
                                    trackColor = colors.divider,
                                )
                            } else {
                                androidx.compose.material3.LinearProgressIndicator(
                                    modifier = barModifier,
                                    color = colors.primary,
                                    trackColor = colors.divider,
                                )
                            }
                        }
                    }
                    if (availableUpdateVersion != null && availableUpdateNotes != null) {
                        SettingsRow(
                            title = "What's new in $availableUpdateVersion",
                            onClick = { showReleaseNotes = !showReleaseNotes },
                            trailing = { SettingsAction(if (showReleaseNotes) "Hide" else "View") },
                        )
                        if (showReleaseNotes) {
                            Text(
                                releaseNotesText(availableUpdateNotes),
                                style = AppTheme.typography.category,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                        }
                    }
                    SettingsRow(
                        title = "Release history",
                        subtitle = "What changed in each version",
                        onClick = { showReleaseHistory = true },
                        trailing = { SettingsAction("View") },
                    )
                }
                FeedbackGroup()

            }
        }

    if (showReleaseHistory) {
        Dialog(
            onDismissRequest = { showReleaseHistory = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                BackButton(
                    onClick = { showReleaseHistory = false },
                    modifier = Modifier.padding(start = 18.dp),
                )
                Text(
                    "Release history",
                    style = AppTheme.typography.title,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 24.dp),
                ) {
                    ReleaseHistoryContent(ReleaseHistory.TEXT)
                }
            }
        }
    }

    if (showEssentialKey) {
        EssentialKeySettingsDialog(
            onDismiss = {
                showEssentialKey = false
                essentialKeyAccess = isEssentialKeyServiceEnabled(context)
            },
        )
    }
}

/**
 * Feedback box. There is no server, so Send opens a prefilled GitHub issue in the browser:
 * nothing here exposes an email address, and the text is checked first by [FeedbackFilter].
 */
private enum class FeedbackKind(val label: String, val title: String, val githubLabel: String) {
    GENERAL("General", "Nothing Lab general message", "general"),
    ISSUE("Issue", "Nothing Lab issue", "issue"),
    FEATURE_REQUEST("Feature request", "Nothing Lab feature request", "feature request"),
    BUG("Bug", "Nothing Lab bug", "bug"),
}

@Composable
private fun FeedbackGroup() {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(FeedbackKind.GENERAL) }
    var error by remember { mutableStateOf<String?>(null) }
    var feedbackHeight by remember { mutableFloatStateOf(132f) }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val validation = FeedbackFilter.validate(text)
    val feedbackNeedsScroll = text.length > 120 || text.count { it == '\n' } >= 3
    val canSend = validation == null
    SettingsGroup("Feedback") {
        Text(
            "Choose General, Issue, Feature request, or Bug. Send on GitHub opens a public issue in your browser and needs a GitHub account. Send email opens your email app with the message ready to send. Don't include personal info.",
            style = AppTheme.typography.category,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FeedbackKind.entries.forEach { option ->
                PillChip(
                    label = option.label,
                    selected = kind == option,
                    onClick = { kind = option },
                    role = Role.RadioButton,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(feedbackHeight.dp),
        ) {
            OutlinedTextField(
                value = text,
            onValueChange = {
                if (it.length <= FeedbackFilter.MAX_LENGTH) {
                    text = it
                    error = null
                }
            },
            placeholder = { Text("Your feedback", color = colors.textMuted) },
            minLines = 3,
            maxLines = 3,
            isError = text.isNotBlank() && (error != null || validation != null),
            supportingText = {
                Text(
                    text = error ?: validation ?: "${text.length}/${FeedbackFilter.MAX_LENGTH} characters",
                    color = if (error != null || (text.isNotBlank() && validation != null)) colors.accent else colors.textMuted,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.height(20.dp),
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.divider,
                errorBorderColor = colors.accent,
                cursorColor = colors.primary,
            ),
                modifier = Modifier.fillMaxSize(),
            )
            if (feedbackNeedsScroll) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp, top = 12.dp, bottom = 12.dp)
                        .width(4.dp)
                        .height(82.dp),
                ) {
                    drawRoundRect(
                        color = colors.divider.copy(alpha = 0.65f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2f),
                    )
                    drawRoundRect(
                        color = colors.primary,
                        topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.42f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2f),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(18.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { _, dragAmount ->
                            feedbackHeight = (feedbackHeight + dragAmount.y / density).coerceIn(132f, 300f)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.width(40.dp).height(3.dp)) {
                    drawRoundRect(
                        color = colors.textMuted.copy(alpha = 0.7f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PrimaryActionButton(
                text = "Send on GitHub",
                enabled = canSend,
                onClick = {
                    error = validation
                    if (validation == null) {
                        val url = Uri.Builder()
                            .scheme("https")
                            .authority("github.com")
                            .appendPath("bijay085")
                            .appendPath("NothingLab")
                            .appendPath("issues")
                            .appendPath("new")
                            .appendQueryParameter("title", kind.title)
                            .appendQueryParameter("body", text.trim())
                            .appendQueryParameter("labels", kind.githubLabel)
                            .build()
                            .toString()
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        } catch (_: ActivityNotFoundException) {
                            error = "No browser found to open GitHub."
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )
            FilledSecondaryActionButton(
                text = "Send email",
                enabled = canSend,
                onClick = {
                    error = validation
                    if (validation == null) {
                        val subject = kind.title
                        val body = text.trim()
                        val mailto = Uri.parse(
                            "mailto:$FEEDBACK_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}",
                        )
                        val intent = Intent(Intent.ACTION_SENDTO, mailto).apply {
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            putExtra(Intent.EXTRA_TEXT, body)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            error = "No email app found."
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private const val FEEDBACK_EMAIL = "bijaykoirala003@gmail.com"

private data class ReleaseGroup(
    val title: String,
    val items: List<String>,
)

private data class ReleaseSection(
    val version: String,
    val date: String,
    val groups: List<ReleaseGroup>,
)

private class ReleaseSectionDraft(
    val version: String,
    val date: String,
) {
    val groups = mutableListOf<ReleaseGroup>()
    var currentGroupTitle: String? = null
    val currentItems = mutableListOf<String>()

    fun finishGroup() {
        val title = currentGroupTitle
        if (title != null && currentItems.isNotEmpty()) {
            groups += ReleaseGroup(title, currentItems.toList())
        }
        currentItems.clear()
    }

    fun finish(): ReleaseSection {
        finishGroup()
        return ReleaseSection(version, date, groups.toList())
    }
}

@Composable
private fun ReleaseHistoryContent(markdown: String) {
    val colors = AppTheme.colors
    val sections = remember(markdown) { parseReleaseSections(markdown) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        sections.forEach { section ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.divider, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Version ${section.version}",
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = section.date,
                        style = AppTheme.typography.tag,
                        color = colors.textMuted,
                    )
                }

                section.groups.forEach { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = group.title,
                            style = AppTheme.typography.tag,
                            color = colors.accent,
                        )
                        group.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp, end = 10.dp)
                                        .size(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(colors.accent),
                                )
                                Text(
                                    text = item,
                                    style = AppTheme.typography.category,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseReleaseSections(markdown: String): List<ReleaseSection> {
    val header = Regex("""^\[?([0-9]+(?:\.[0-9]+)+)]?\s*-\s*(.+)$""")
    val drafts = mutableListOf<ReleaseSectionDraft>()
    var current: ReleaseSectionDraft? = null

    markdown.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
        val cleanLine = line.trimStart('#', ' ').trim()
        val match = header.matchEntire(cleanLine)
        if (match != null) {
            current?.let { drafts += it }
            current = ReleaseSectionDraft(match.groupValues[1], match.groupValues[2])
        } else {
            val section = current ?: return@forEach
            if (cleanLine.startsWith("- ") || cleanLine.startsWith("* ") || cleanLine.startsWith("• ")) {
                section.currentItems += cleanLine.drop(2).trim()
            } else {
                section.finishGroup()
                section.currentGroupTitle = cleanLine
            }
        }
    }
    current?.let { drafts += it }
    return drafts.map { it.finish() }
}

/** GitHub release notes are markdown; show headings as plain lines and "- " items as bullets. */
private fun releaseNotesText(markdown: String): String =
    markdown.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n") { line ->
            when {
                line.startsWith("#") -> line.trimStart('#', ' ')
                line.startsWith("- ") || line.startsWith("* ") -> "• " + line.drop(2)
                else -> line
            }
        }

@Composable
internal fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = AppTheme.colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = AppTheme.typography.cardTitle,
            color = colors.textPrimary,
            modifier = Modifier.padding(start = 4.dp),
        )
        val shape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .cardDecoration()
                .border(1.dp, colors.divider, shape)
                .padding(horizontal = 14.dp, vertical = 3.dp),
            content = content,
        )
    }
}

@Composable
internal fun SettingsRow(
    title: String,
    subtitle: String? = null,
    status: Pair<String, Boolean>? = null,
    onClick: (() -> Unit)? = null,
    isSelected: Boolean? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val selectedState = isSelected
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics { if (selectedState != null) this.selected = selectedState }
                        .clickable(
                            role = if (selectedState != null) Role.RadioButton else Role.Button,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            )
            .heightIn(min = if (subtitle == null) 44.dp else 60.dp)
            .padding(vertical = if (subtitle == null) 0.dp else 7.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = AppTheme.typography.subtitle.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
            if (subtitle != null) {
                Text(subtitle, style = AppTheme.typography.category, color = colors.textSecondary)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        } else if (status != null) {
            Spacer(Modifier.width(12.dp))
            val statusColor = if (status.second) {
                if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF83D9A9)
                else androidx.compose.ui.graphics.Color(0xFF167A45)
            } else colors.alert
            val statusBackground = if (status.second) {
                if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF193C2C)
                else androidx.compose.ui.graphics.Color(0xFFDDF5E7)
            } else colors.alert.copy(alpha = 0.1f)
            val statusShape = RoundedCornerShape(8.dp)
            Text(
                status.first,
                style = AppTheme.typography.category.copy(fontWeight = FontWeight.SemiBold),
                color = statusColor,
                modifier = Modifier
                    .clip(statusShape)
                    .background(statusBackground)
                    .border(1.dp, statusColor.copy(alpha = 0.25f), statusShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun SettingsValue(text: String) {
    Text(text, style = AppTheme.typography.category, color = AppTheme.colors.textSecondary)
}

@Composable
internal fun SettingsAction(text: String) {
    Text(text, style = AppTheme.typography.button, color = AppTheme.colors.primary)
}

@Composable
internal fun SettingsSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Switch(
        modifier = Modifier.height(44.dp),
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onPrimary,
            checkedTrackColor = colors.primary,
            uncheckedThumbColor = colors.textSecondary,
            uncheckedTrackColor = colors.surfaceVariant,
            uncheckedBorderColor = colors.divider,
        ),
    )
}

@Composable
internal fun SettingsRadio(selected: Boolean) {
    val colors = AppTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(20.dp)
            .border(2.dp, if (selected) colors.primary else colors.textMuted, androidx.compose.foundation.shape.CircleShape),
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(colors.primary),
            )
        }
    }
}
