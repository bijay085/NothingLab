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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.core.net.toUri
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
        )
    }
}

@Composable
private fun GlobalSettingsDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val version = remember {
        context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.PackageInfoFlags.of(0),
        ).versionName ?: "unknown"
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(colors.card).border(1.dp, colors.cardBorder, RoundedCornerShape(22.dp)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Settings", style = AppTheme.typography.section, color = colors.textPrimary)
            Text("About Nothing Lab", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
            Text("Version $version", style = AppTheme.typography.subtitle, color = colors.textSecondary)
            Text("What’s updated", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
            Text("New Glyph animations and triggers\nNotification controls\nWallpaper and playback fixes", style = AppTheme.typography.subtitle, color = colors.textSecondary)
            SecondaryActionButton("GitHub", { context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/bijay085/NothingLab".toUri())) }, Modifier.fillMaxWidth())
            SecondaryActionButton("Website", { context.startActivity(Intent(Intent.ACTION_VIEW, "https://bijaykoirala0.com.np/".toUri())) }, Modifier.fillMaxWidth())
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done", color = colors.primary) }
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
