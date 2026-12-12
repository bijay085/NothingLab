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
import com.phoenix.nothingwidget.ui.settings.FeedbackFilter
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlin.concurrent.thread
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoenix.nothingwidget.ui.components.ThemeToggleIcon
import com.phoenix.nothingwidget.ui.components.featureSurface
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.components.softShadow
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import com.phoenix.nothingwidget.ui.theme.AppTheme

val MAIN_TAB_LABELS = listOf("Widgets", "Wallpaper", "Glyph")

@Composable
fun MainTabBar(
    selectedTab: Int,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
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
    availableUpdateNotes: String? = null,
    isCheckingForUpdate: Boolean,
    onCheckForUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    updateProgress: UpdateProgress = UpdateProgress(),
    onCancelUpdate: () -> Unit = {},
    onOpenGlyphSettings: () -> Unit,
    onOpenToySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onImportClick: (() -> Unit)? = null,
    onFilterClick: (() -> Unit)? = null,
    filterActive: Boolean = false,
    onInfoClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    var showSettings by remember { mutableStateOf(false) }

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
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Default.Settings, "Settings", tint = colors.textPrimary)
                }
                ThemeToggleIcon(themeMode = themeMode, onToggle = {
                    onThemeModeChange(if (themeMode == AppThemeMode.NOTHING_PREMIUM) AppThemeMode.STUDIO_CLEAN else AppThemeMode.NOTHING_PREMIUM)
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
                    .clickable(onClick = onFilterClick),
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
                    .clickable(onClick = onInfoClick),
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
        if (onImportClick != null) {            val importShape = RoundedCornerShape(dimensions.controlRadius + 2.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .softShadow(importShape)
                    .clip(importShape)
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, importShape)
                    .clickable(onClick = onImportClick)
                    .padding(horizontal = 12.dp),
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
                Text("Import", style = AppTheme.typography.button, color = ink, modifier = Modifier.padding(start = 6.dp))
            }
        }
        }
        }
    }
    if (showSettings) {
        GlobalSettingsDialog(
            onDismiss = { showSettings = false },
            glyphEnabled = glyphEnabled,
            alwaysOnActive = alwaysOnActive,
            notificationAccessEnabled = notificationAccessEnabled,
            wallpaperKeepRunningWhenLocked = wallpaperKeepRunningWhenLocked,
            wallpaperSoundEnabled = wallpaperSoundEnabled,
            wallpaperSoundWhileLocked = wallpaperSoundWhileLocked,
            onWallpaperKeepRunningChanged = onWallpaperKeepRunningChanged,
            onWallpaperSoundChanged = onWallpaperSoundChanged,
            onWallpaperSoundWhileLockedChanged = onWallpaperSoundWhileLockedChanged,
            availableUpdateVersion = availableUpdateVersion,
            availableUpdateNotes = availableUpdateNotes,
            isCheckingForUpdate = isCheckingForUpdate,
            onCheckForUpdates = onCheckForUpdates,
            onInstallUpdate = onInstallUpdate,
            updateProgress = updateProgress,
            onCancelUpdate = onCancelUpdate,
            onOpenGlyphSettings = onOpenGlyphSettings,
            onOpenToySettings = onOpenToySettings,
            onOpenNotificationSettings = onOpenNotificationSettings,
        )
    }
}

@Composable
private fun GlobalSettingsDialog(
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
    onCheckForUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    updateProgress: UpdateProgress,
    onCancelUpdate: () -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onOpenToySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val glyphStore = remember { PatternStore(context) }
    var matrixModel by remember { mutableStateOf(glyphStore.glyphMatrixModel) }
    var showReleaseNotes by remember(availableUpdateVersion) { mutableStateOf(false) }
    val version = remember {
        context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.PackageInfoFlags.of(0),
        ).versionName ?: "unknown"
    }
    LaunchedEffect(Unit) { onCheckForUpdates() }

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

    fun status(enabled: Boolean?) = when (enabled) {
        true -> "Enabled"
        false -> "Not enabled"
        null -> "Checking…"
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .featureSurface(RoundedCornerShape(26.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Settings", style = AppTheme.typography.title, color = colors.textPrimary)
                    Text("Nothing Lab", style = AppTheme.typography.subtitle, color = colors.textMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close settings", tint = colors.textSecondary)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsGroup("Glyph access") {
                    SettingsRow(
                        title = "Glyph interface",
                        subtitle = status(glyphEnabled),
                        onClick = onOpenGlyphSettings,
                        trailing = { SettingsAction("Open") },
                    )
                    SettingsRow(
                        title = "Always-on Glyph Toy",
                        subtitle = status(alwaysOnActive),
                        onClick = onOpenToySettings,
                        trailing = { SettingsAction("Open") },
                    )
                    SettingsRow(
                        title = "Notification access",
                        subtitle = status(notificationAccessEnabled),
                        onClick = onOpenNotificationSettings,
                        trailing = { SettingsAction("Open") },
                    )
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
                            subtitle = if (value == PatternStore.MODEL_AUTO) "Glyph Matrix, applied the next time Glyph starts" else null,
                            onClick = {
                                glyphStore.glyphMatrixModel = value
                                matrixModel = value
                            },
                            trailing = { SettingsRadio(matrixModel == value) },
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
                        subtitle = when {
                            isCheckingForUpdate -> "Checking for updates…"
                            availableUpdateVersion != null -> "Version $availableUpdateVersion is available"
                            else -> "You’re up to date"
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
                    } else if (!isCheckingForUpdate) {
                        SettingsRow(
                            title = "Check for updates",
                            onClick = onCheckForUpdates,
                            trailing = { SettingsAction("Check") },
                        )
                    }
                }
                FeedbackGroup()
                if (availableUpdateVersion != null && availableUpdateNotes != null) {
                    SettingsGroup("Release notes") {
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
                }
            }
        }
    }
}

/**
 * Feedback box. There is no server, so Send opens a prefilled GitHub issue in the browser:
 * nothing here exposes an email address, and the text is checked first by [FeedbackFilter].
 */
@Composable
private fun FeedbackGroup() {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    SettingsGroup("Feedback") {
        Text(
            "Tell me what to fix or add. Sending opens a public GitHub issue in your browser, so you need a GitHub account. Don't include personal info.",
            style = AppTheme.typography.category,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
        )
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
            maxLines = 6,
            isError = error != null,
            supportingText = {
                Text(
                    text = error ?: "${text.length}/${FeedbackFilter.MAX_LENGTH}",
                    color = if (error != null) colors.accent else colors.textMuted,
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
            modifier = Modifier.fillMaxWidth(),
        )
        SettingsRow(
            title = "Send feedback",
            onClick = {
                val problem = FeedbackFilter.validate(text)
                error = problem
                if (problem == null) {
                    val url = "https://github.com/bijay085/NothingLab/issues/new?labels=feedback&title=" +
                        Uri.encode("Feedback") + "&body=" + Uri.encode(text.trim())
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    } catch (_: ActivityNotFoundException) {
                        error = "No browser found to open GitHub."
                    }
                }
            },
            trailing = { SettingsAction("Send") },
        )
    }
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
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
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
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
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
        }
    }
}

@Composable
private fun SettingsValue(text: String) {
    Text(text, style = AppTheme.typography.category, color = AppTheme.colors.textSecondary)
}

@Composable
private fun SettingsAction(text: String) {
    Text(text, style = AppTheme.typography.button, color = AppTheme.colors.primary)
}

@Composable
private fun SettingsSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Switch(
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
private fun SettingsRadio(selected: Boolean) {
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
/** Floating bottom navigation: a rounded bar above the content; the selected tab is an outlined pill with icon + label. */
@Composable
fun MainBottomBar(selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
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
                        .clickable(role = Role.Tab) { onTabSelected(index) },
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