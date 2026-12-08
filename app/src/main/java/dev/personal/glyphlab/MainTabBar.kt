package dev.personal.glyphlab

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppThemeMode
import com.phoenix.nothingwidget.ui.theme.AppTheme

val MAIN_TAB_LABELS = listOf("Widgets", "Wallpaper", "Glyph")

@Composable
fun MainTabBar(
    selectedTab: Int,
    onTabSelected: (index: Int) -> Unit,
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
    isCheckingForUpdate: Boolean,
    onCheckForUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onOpenToySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onRotatePattern: () -> Unit,
) {
    val colors = AppTheme.colors
    val outerShape = RoundedCornerShape(18.dp)
    var showSettings by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Nothing Lab", style = AppTheme.typography.cardTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Default.Settings, "Settings", tint = colors.textPrimary)
                }
                ThemeToggleIcon(themeMode = themeMode, onToggle = {
                    onThemeModeChange(if (themeMode == AppThemeMode.NOTHING_PREMIUM) AppThemeMode.STUDIO_CLEAN else AppThemeMode.NOTHING_PREMIUM)
                })
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(outerShape)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.divider, outerShape)
                    .padding(4.dp),
        ) {
            MAIN_TAB_LABELS.forEachIndexed { index, label ->
                MainTab(
                    label = label,
                    selected = selectedTab == index,
                    modifier = Modifier.weight(1f),
                    onClick = { onTabSelected(index) },
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search ${MAIN_TAB_LABELS[selectedTab].lowercase()}") },
            leadingIcon = { Text("⌕", style = AppTheme.typography.cardTitle, color = colors.textSecondary) },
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
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.divider,
                focusedContainerColor = colors.surfaceVariant,
                unfocusedContainerColor = colors.surfaceVariant,
            ),
        )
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
            isCheckingForUpdate = isCheckingForUpdate,
            onCheckForUpdates = onCheckForUpdates,
            onInstallUpdate = onInstallUpdate,
            onOpenGlyphSettings = onOpenGlyphSettings,
            onOpenToySettings = onOpenToySettings,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onRotatePattern = onRotatePattern,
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
    isCheckingForUpdate: Boolean,
    onCheckForUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onOpenToySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onRotatePattern: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    var selectedSection by rememberSaveable { mutableStateOf("About us") }
    val version = remember {
        context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.PackageInfoFlags.of(0),
        ).versionName ?: "unknown"
    }
    LaunchedEffect(Unit) { onCheckForUpdates() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.card)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(22.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Settings", style = AppTheme.typography.section, color = colors.textPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("About us", "Permissions", "Glyph", "Wallpaper").forEach { section ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selectedSection == section) colors.primary else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { selectedSection = section }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            section,
                            style = AppTheme.typography.chip,
                            color = if (selectedSection == section) colors.onPrimary else colors.textSecondary,
                        )
                    }
                }
            }
            if (selectedSection == "About us") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "What’s updated",
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "v$version",
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                }
                Text(
                    "New Glyph animations and triggers\nNotification controls\nWallpaper and playback fixes",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                when {
                    isCheckingForUpdate -> {
                        Text("Checking for updates…", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                    }
                    availableUpdateVersion != null -> {
                        Text(
                            "Version $availableUpdateVersion is available.",
                            style = AppTheme.typography.subtitle,
                            color = colors.primary,
                        )
                        SecondaryActionButton(
                            text = "Update to $availableUpdateVersion",
                            onClick = onInstallUpdate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    else -> {
                        Text("You’re up to date.", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                        SecondaryActionButton(
                            text = "Check for updates",
                            onClick = onCheckForUpdates,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (selectedSection == "Permissions") {
                Text("Permissions", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Text("Manage access required by Nothing Lab. Android controls these permissions in system settings.", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                PermissionSettingRow("Glyph interface", glyphEnabled, onOpenGlyphSettings)
                PermissionSettingRow("Always-on Glyph Toy", alwaysOnActive, onOpenToySettings)
                PermissionSettingRow("Notification access", notificationAccessEnabled, onOpenNotificationSettings)
            } else if (selectedSection == "Glyph") {
                Text("Glyph settings", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Text(
                    "These controls apply to the active Glyph pattern.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                Text(
                    "Brightness is managed by Nothing OS Glyph settings.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                SecondaryActionButton(
                    text = "Open Glyph settings",
                    onClick = onOpenGlyphSettings,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryActionButton(
                    text = "Rotate pattern",
                    onClick = onRotatePattern,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    when (alwaysOnActive) {
                        true -> "Always-on Glyph Toy is active in Nothing OS."
                        false -> "Always-on Glyph Toy is not active."
                        null -> "Always-on Glyph Toy status is unavailable."
                    },
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                SecondaryActionButton(
                    text = if (alwaysOnActive == true) "Manage Always-on Glyph Toy" else "Open Always-on Glyph Toy",
                    onClick = onOpenToySettings,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text("Wallpaper settings", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Text(
                    "Control playback and audio for your live wallpaper.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                WallpaperSettingRow(
                    title = "Keep running while locked",
                    enabled = wallpaperKeepRunningWhenLocked,
                    onChanged = onWallpaperKeepRunningChanged,
                )
                WallpaperSettingRow(
                    title = "Wallpaper sound",
                    enabled = wallpaperSoundEnabled,
                    onChanged = onWallpaperSoundChanged,
                )
                WallpaperSettingRow(
                    title = "Sound while locked",
                    enabled = wallpaperSoundWhileLocked,
                    onChanged = onWallpaperSoundWhileLockedChanged,
                )
                Text(
                    "Sound while locked only has an effect when Wallpaper sound is enabled.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done", color = colors.primary) }
        }
    }
}

@Composable
private fun WallpaperSettingRow(
    title: String,
    enabled: Boolean,
    onChanged: (Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = AppTheme.typography.subtitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
        SecondaryActionButton(
            text = if (enabled) "Enabled" else "Disabled",
            onClick = { onChanged(!enabled) },
            accent = enabled,
        )
    }
}

@Composable
private fun PermissionSettingRow(
    title: String,
    enabled: Boolean?,
    onAction: () -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Text(
                    when (enabled) {
                        true -> "Enabled"
                        false -> "Not enabled"
                        null -> "Checking…"
                    },
                    style = AppTheme.typography.subtitle,
                    color = if (enabled == true) colors.primary else colors.textSecondary,
                )
            }
            SecondaryActionButton("Open settings", onAction)
        }
    }
}

@Composable
private fun MainTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) colors.primary else androidx.compose.ui.graphics.Color.Transparent)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick),
    ) {
        Text(
            text = label,
            style = AppTheme.typography.chip,
            color = if (selected) colors.onPrimary else colors.chipUnselectedText,
        )
    }
}
