package dev.personal.glyphlab

import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.components.WidgetTagRow
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.theme.AppTheme

private val ORIENTATION_SENSITIVE_IDS = setOf("battery", "volume", "day_progress")
private val NOTIFICATION_GLYPH_IDS = setOf(
    "whatsapp_notification",
    "gmail_notification",
    "instagram_notification",
    "facebook_notification",
    "messenger_notification",
    "discord_notification",
    "google_notification",
    "xbox_notification",
    "youtube_notification",
    "reddit_notification",
    "viber_notification",
    "outlook_notification",
    "x_notification",
)
private val TRIGGER_GLYPH_IDS = setOf(
    "coffee_trigger",
    "work_notification_trigger",
    "cigarette_puff_trigger",
    "charging_trigger",
    "weight_training_trigger",
    "night_night_trigger",
)

private fun parseTriggerWindows(value: String): List<Pair<Int, Int>> =
    value.split(",").mapNotNull { raw ->
        val parts = raw.trim().split("-")
        if (parts.size != 2) return@mapNotNull null
        fun parseTime(text: String): Int? {
            val time = text.trim().split(":")
            val hour = time.getOrNull(0)?.toIntOrNull() ?: return null
            val minute = time.getOrNull(1)?.toIntOrNull() ?: return null
            return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
        }
        val start = parseTime(parts[0]) ?: return@mapNotNull null
        val end = parseTime(parts[1]) ?: return@mapNotNull null
        start to end
    }.ifEmpty { listOf(7 * 60 to 7 * 60 + 30) }

private fun formatTriggerTime(minutes: Int): String {
    val hour24 = (minutes / 60) % 24
    val minute = minutes % 60
    val suffix = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val hour = hour24 % 12) {
        0 -> 12
        else -> hour
    }
    return "%d:%02d %s".format(hour12, minute, suffix)
}

private fun encodeTriggerWindows(windows: List<Pair<Int, Int>>): String =
    windows.joinToString(",") { (start, end) ->
        "%02d:%02d-%02d:%02d".format(start / 60, start % 60, end / 60, end % 60)
    }

@Composable
fun GlyphLibraryScreen(
    dynamicRevision: Int,
    selectedId: String,
    pattern: PixelPattern,
    brightness: Int,
    connected: Boolean,
    glyphEnabled: Boolean?,
    alwaysOnActive: Boolean?,
    notificationAccessEnabled: Boolean,
    statusText: String,
    continuousRotation: Boolean,
    chargingBlinkIntervalSec: Int,
    onPatternSelected: (String) -> Unit,
    onPreviewDesign: (String) -> Unit,
    onClearGlyph: () -> Unit,
    notificationEnabled: (String) -> Boolean,
    onNotificationEnabledChanged: (String, Boolean) -> Unit,
    onTestNotification: (String) -> Unit,
    onBrightnessChanged: (Int) -> Unit,
    onChargingBlinkIntervalChanged: (Int) -> Unit,
    onRotatePattern: () -> Unit,
    onContinuousRotationChanged: (Boolean) -> Unit,
    onShowPattern: () -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onStopPreview: () -> Unit,
    onImportJson: () -> Unit,
    onImportJsonText: (String) -> Boolean,
    onOpenToySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    searchQuery: String = "",

) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val appVersion = context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.PackageInfoFlags.of(0),
    ).versionName ?: "unknown"
    val selected = GlyphPatterns.entries.firstOrNull { it.id == selectedId }
        ?: GlyphPatterns.entries.first()
    val activeTitle = if (selectedId == "custom" && pattern.encode().none { it == '1' }) {
        "No active glyph"
    } else {
        selected.title
    }
    var showControls by rememberSaveable { mutableStateOf(false) }
    var notificationEditorId by rememberSaveable { mutableStateOf<String?>(null) }
    var notificationEditorEnabled by rememberSaveable { mutableStateOf(true) }
    var triggerEditorId by rememberSaveable { mutableStateOf<String?>(null) }
    var triggerEditorValue by rememberSaveable { mutableStateOf("") }
    var showBatteryBlinkSettings by rememberSaveable { mutableStateOf(false) }
    var showJsonPaste by rememberSaveable { mutableStateOf(false) }
    var pastedJson by rememberSaveable { mutableStateOf("") }

    val selectableEntries = remember(searchQuery) {
        GlyphPatterns.selectableEntries()
            .filterNot { it.id == "custom" || it.id == "custom_animation" }
            .filter { entry ->
                val query = searchQuery.trim()
                query.isEmpty() || entry.title.contains(query, ignoreCase = true) ||
                    entry.category.contains(query, ignoreCase = true) ||
                    entry.id.contains(query, ignoreCase = true)
            }
    }
    val filterTabs = listOf("All", "Notification", "Trigger", "Animated", "Static")
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val activeFilter = selectedCategory.takeIf { it in filterTabs } ?: "All"
    val preferenceStore = remember { PatternStore(context) }
    var summaryRevision by rememberSaveable { mutableIntStateOf(0) }
    val summaryIds = when (activeFilter) {
        "Notification" -> NOTIFICATION_GLYPH_IDS
        "Trigger" -> TRIGGER_GLYPH_IDS
        else -> emptySet()
    }
    val activatedCount = summaryRevision.let {
        summaryIds.count { id ->
            if (activeFilter == "Notification") notificationEnabled(id) else preferenceStore.triggerEnabled(id)
        }
    }
    val deactivatedCount = summaryIds.size - activatedCount
    val visibleGroups = remember(selectableEntries, activeFilter) {
        selectableEntries
            .filter { entry ->
                when (activeFilter) {
                    "Notification" -> entry.category == "Notifications"
                    "Animated" -> entry.category !in setOf("Notifications", "Triggers") &&
                        GlyphAnimationCatalog.find(entry.id) != null
                    "Static" -> entry.category !in setOf("Notifications", "Triggers") &&
                        GlyphAnimationCatalog.find(entry.id) == null
                    "Trigger" -> entry.category == "Triggers"
                    else -> entry.category !in setOf("Notifications", "Triggers")
                }
            }
            .groupBy { it.category }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = dimensions.large)
            .padding(top = dimensions.small, bottom = dimensions.large * 2),
        verticalArrangement = Arrangement.spacedBy(dimensions.itemSpacing),
    ) {
        item(key = "glyph-header", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(dimensions.itemSpacing)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Glyph", style = AppTheme.typography.title, color = colors.textPrimary, modifier = Modifier.weight(1f))
                }
                Text(
                    "Choose an animation or live pattern for your rear Glyph.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(dimensions.small),
                ) {
                    SecondaryActionButton(
                        text = "Import JSON",
                        onClick = onImportJson,
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryActionButton(
                        text = "Paste JSON",
                        onClick = { showJsonPaste = true },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (activeFilter == "Notification" || activeFilter == "Trigger") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(dimensions.cornerRadius))
                            .background(colors.card)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                            .padding(dimensions.large),
                        verticalArrangement = Arrangement.spacedBy(dimensions.small),
                    ) {
                        Text("${activeFilter}s summary", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                        Text("$activatedCount activated · $deactivatedCount deactivated · ${summaryIds.size} total", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(dimensions.small)) {
                            SecondaryActionButton(
                                text = "Turn off all",
                                onClick = {
                                    summaryIds.forEach { id ->
                                        if (activeFilter == "Notification") onNotificationEnabledChanged(id, false)
                                        else preferenceStore.setTriggerEnabled(id, false)
                                    }
                                    summaryRevision++
                                },
                                modifier = Modifier.weight(1f),
                                accent = false,
                            )
                            PrimaryActionButton(
                                text = "Turn on all",
                                onClick = {
                                    summaryIds.forEach { id ->
                                        if (activeFilter == "Notification") onNotificationEnabledChanged(id, true)
                                        else preferenceStore.setTriggerEnabled(id, true)
                                    }
                                    summaryRevision++
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    GlyphCatalogCard(
                        title = activeTitle,
                        pattern = pattern,
                        tags = buildList {
                            add("Active glyph")
                            add(
                                when {
                                    glyphEnabled == false -> "Glyph disabled"
                                    glyphEnabled == null -> "Glyph status unavailable"
                                    connected -> "Live preview active"
                                    alwaysOnActive == true -> "Ready for Always-on"
                                    else -> "Ready to preview"
                                },
                            )
                            if (continuousRotation) add("Rotating")
                            if (selectedId == "custom") add("Imported")
                        },
                        selected = true,
                        secondaryAction = "Clear" to onClearGlyph,
                        primaryAction = when {
                            glyphEnabled == false -> "Check Glyph settings"
                            glyphEnabled == null -> "Check Glyph settings"
                            connected -> "Preview active"
                            else -> "Preview active"
                        } to if (glyphEnabled == true) onShowPattern else onOpenGlyphSettings,
                    )
                    Text(
                        text = statusText,
                        style = AppTheme.typography.subtitle,
                        color = if (glyphEnabled == true) colors.textSecondary else colors.primary,
                    )
                    if (connected) {
                        SecondaryActionButton(
                            text = "Stop preview",
                            onClick = onStopPreview,
                            modifier = Modifier.fillMaxWidth(),
                            accent = false,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Available designs", style = AppTheme.typography.section, color = colors.textPrimary)
            }
        }

        item(key = "category-chips", contentType = "filters") {
            CategoryChipRow(
                categories = filterTabs,
                selected = activeFilter,
                onSelected = { selectedCategory = it },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp),
            )
        }

        visibleGroups.forEach { (category, entriesInCategory) ->
            if (activeFilter == "All") {
                item(key = "category-$category", contentType = "category") {
                    Text(category, style = AppTheme.typography.cardTitle, color = colors.textSecondary)
                }
            }
            items(
                items = entriesInCategory,
                key = { it.id },
                contentType = { "glyph-card" },
            ) { entry ->
                // Keep JSON parsing off the main thread. Large animation assets must not
                // block Compose while the Glyph tab is opening or scrolling.
                val animationEntry = remember(entry.id) { GlyphAnimationCatalog.find(entry.id) }
                val animation = produceState<GlyphAnimation?>(
                    initialValue = null,
                    key1 = entry.id,
                ) {
                    if (animationEntry != null) {
                        value = withContext(Dispatchers.Default) {
                            runCatching { GlyphAnimationCatalog.load(context, entry.id) }.getOrNull()
                        }
                    }
                }
                val itemPattern = remember(
                    entry.id,
                    animation.value,
                    if (entry.id in ORIENTATION_SENSITIVE_IDS) dynamicRevision else -1,
                ) {
                    animation.value?.let { loaded ->
                        val frame = loaded.representativeFrame()
                        PixelPattern.fromPixels { x, y -> frame.brightnessAt(x, y) >= 24 }
                    } ?: GlyphPatterns.build(entry.id)
                }
                var notificationActive by remember(entry.id, summaryRevision) {
                    mutableStateOf(
                        entry.id in NOTIFICATION_GLYPH_IDS && notificationEnabled(entry.id),
                    )
                }
                var triggerActive by remember(entry.id, summaryRevision) {
                    mutableStateOf(
                        entry.id in TRIGGER_GLYPH_IDS && PatternStore(context).triggerEnabled(entry.id),
                    )
                }
                GlyphCatalogCard(
                    title = entry.title,
                    pattern = itemPattern,
                    tags = when {
                        animationEntry != null -> listOf(
                            "Animated",
                            animation.value?.let { "${it.frames.size} frames" } ?: "Loading",
                        )
                        entry.id == "battery" -> listOf(
                            "${DynamicGlyphPatterns.batteryPercent(context)}% battery",
                            "8 levels",
                            "Dynamic",
                        )
                        entry.id == "volume" -> listOf("Live volume", "Dynamic")
                        entry.id == "day_progress" -> listOf("Live day progress", "Dynamic")
                        else -> listOf("${itemPattern.encode().count { it == '1' }} pixels")
                    } + buildList {
                        if (entry.id == selectedId) add("Active")
                        if (entry.id in NOTIFICATION_GLYPH_IDS && notificationActive) add("Activated")
                        if (entry.id in TRIGGER_GLYPH_IDS && triggerActive) add("Activated")
                    },
                    selected = entry.id == selectedId,
                    secondaryAction = "Preview" to { onPreviewDesign(entry.id) },
                    primaryAction = when (entry.id) {
                        in NOTIFICATION_GLYPH_IDS -> {
                            (if (notificationActive) "Deactivate" else "Activate") to {
                                notificationActive = !notificationActive
                                onNotificationEnabledChanged(entry.id, notificationActive)
                            }
                        }
                        in TRIGGER_GLYPH_IDS -> {
                            (if (triggerActive) "Deactivate" else "Activate") to {
                                triggerActive = !triggerActive
                                PatternStore(context).setTriggerEnabled(entry.id, triggerActive)
                            }
                        }
                        selectedId -> "Selected" to { }
                        else -> "Select" to { onPatternSelected(entry.id) }
                    },
                    primaryEnabled = entry.id in NOTIFICATION_GLYPH_IDS ||
                        entry.id in TRIGGER_GLYPH_IDS ||
                        entry.id !in NOTIFICATION_GLYPH_IDS && entry.id !in TRIGGER_GLYPH_IDS && entry.id != selectedId,
                    extraAction = when (entry.id) {
                        "battery" -> "Blink settings" to { showBatteryBlinkSettings = true }
                        in NOTIFICATION_GLYPH_IDS -> "Edit" to {
                            notificationEditorId = entry.id
                            notificationEditorEnabled = notificationEnabled(entry.id)
                        }
                        in TRIGGER_GLYPH_IDS -> "Edit" to {
                            triggerEditorId = entry.id
                            triggerEditorValue = PatternStore(context).triggerSetting(entry.id)
                        }
                        else -> null
                    },
                )
            }
        }
    }

    if (showControls) {
        Dialog(
            onDismissRequest = { showControls = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
                verticalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Text("Settings", style = AppTheme.typography.section, color = colors.textPrimary)
                Text("About Nothing Lab", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Text("Version $appVersion", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                Text("What's updated", style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Text(
                    "• New Glyph animations and Night Night time trigger\n" +
                        "• Notification and trigger activation controls\n" +
                        "• Charging and animation playback fixes",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = "GitHub",
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/bijay085/NothingLab".toUri()))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryActionButton(
                        text = "Website",
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, "https://bijaykoirala0.com.np/".toUri()))
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Brightness", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Brightness",
                            style = AppTheme.typography.subtitle,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "$brightness%",
                            style = AppTheme.typography.cardTitle,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = brightness.toFloat(),
                        onValueChange = { onBrightnessChanged(it.toInt().coerceIn(1, 100)) },
                        valueRange = 1f..100f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.divider,
                        ),
                    )
                }
                SecondaryActionButton(
                    text = "Rotate pattern",
                    onClick = onRotatePattern,
                    modifier = Modifier.align(Alignment.End),
                )
                if (selectedId !in ORIENTATION_SENSITIVE_IDS) {
                    SettingsToggleRow(
                        label = "Rotate continuously",
                        checked = continuousRotation,
                        onCheckedChange = onContinuousRotationChanged,
                    )
                } else {
                    Text(
                        "Rotation isn't offered for \"${selected.title}\" - its orientation matters.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                }
                // This mirrors Nothing OS's own Always-on Glyph Toy state; it can't be switched
                // from here, only from the system's toy picker. The switch is read-only display
                // of the real OS status - only the text below navigates to that picker.
                SettingsToggleRow(
                    label = "Always on",
                    checked = alwaysOnActive == true,
                    onCheckedChange = {},
                    interactive = false,
                )
                Text(
                    when (alwaysOnActive) {
                        true -> "Active - controlled by Nothing OS. Tap to change the design there."
                        false -> "Inactive - tap to open Nothing OS's Always-on Glyph Toy picker."
                        null -> "Status unavailable - tap to try opening Nothing OS's picker anyway."
                    },
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                    modifier = Modifier.clickable { onOpenToySettings() },
                )
                SecondaryActionButton(
                    text = if (notificationAccessEnabled) {
                        "Notification Access enabled"
                    } else {
                        "Enable Notification Access"
                    },
                    onClick = onOpenNotificationSettings,
                    modifier = Modifier.fillMaxWidth(),
                    accent = notificationAccessEnabled,
                )
            }
        }
    }

    if (notificationEditorId != null) {
        val editingId = notificationEditorId!!
        val editingTitle = GlyphPatterns.entries.firstOrNull { it.id == editingId }?.title ?: "Notification Glyph"
        Dialog(
            onDismissRequest = { notificationEditorId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
                verticalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Text("Edit $editingTitle", style = AppTheme.typography.section, color = colors.textPrimary)
                Text(
                    "Configure this notification animation without changing your active Glyph.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                SettingsToggleRow(
                    label = "Alerts enabled",
                    checked = notificationEditorEnabled,
                    onCheckedChange = {
                        notificationEditorEnabled = it
                        onNotificationEnabledChanged(editingId, it)
                    },
                )
                SecondaryActionButton(
                    text = "Test alert",
                    onClick = { onTestNotification(editingId) },
                    modifier = Modifier.fillMaxWidth(),
                )

            }
        }
    }

    if (triggerEditorId != null) {
        val editingId = triggerEditorId!!
        val triggerStore = remember { PatternStore(context) }
        val isAirplane = editingId == "airplane_trigger"
        val isCharging = editingId == "charging_trigger"
        var triggerWindows by remember(editingId) {
            mutableStateOf(parseTriggerWindows(triggerEditorValue))
        }
        Dialog(
            onDismissRequest = { triggerEditorId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
                verticalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Text(
                    "Edit ${GlyphPatterns.entries.first { it.id == editingId }.title}",
                    style = AppTheme.typography.section,
                    color = colors.textPrimary,
                )
                if (isAirplane) {
                    Text(
                        "Choose how long the Glyph stays active after airplane mode turns on.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryActionButton(
                            text = "Until turned off",
                            onClick = { triggerEditorValue = "until_off" },
                            modifier = Modifier.weight(1f),
                            accent = triggerEditorValue == "until_off",
                        )
                        SecondaryActionButton(
                            text = "Timed",
                            onClick = { triggerEditorValue = "30" },
                            modifier = Modifier.weight(1f),
                            accent = triggerEditorValue != "until_off",
                        )
                    }
                    if (triggerEditorValue != "until_off") {
                        OutlinedTextField(
                            value = triggerEditorValue,
                            onValueChange = { triggerEditorValue = it.filter(Char::isDigit).take(4) },
                            label = { Text("Minutes") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else if (isCharging) {
                    Text(
                        "Charging limit",
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    OutlinedTextField(
                        value = triggerEditorValue,
                        onValueChange = {
                            triggerEditorValue = it.filter(Char::isDigit).take(3)
                        },
                        label = { Text("Stop at battery percentage") },
                        supportingText = { Text("The Glyph stays active while charging and stops at this level.") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        "Active time windows",
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    Text(
                        "Choose one or more periods. Times use your phone's local time.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                    triggerWindows.forEachIndexed { index, window ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SecondaryActionButton(
                                text = formatTriggerTime(window.first),
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            triggerWindows = triggerWindows.toMutableList().also {
                                                it[index] = (hour * 60 + minute) to it[index].second
                                            }
                                        },
                                        window.first / 60,
                                        window.first % 60,
                                        false,
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Text("to", color = colors.textSecondary)
                            SecondaryActionButton(
                                text = formatTriggerTime(window.second),
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            triggerWindows = triggerWindows.toMutableList().also {
                                                it[index] = it[index].first to (hour * 60 + minute)
                                            }
                                        },
                                        window.second / 60,
                                        window.second % 60,
                                        false,
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    if (triggerWindows.size > 1) {
                                        triggerWindows = triggerWindows.filterIndexed { item, _ -> item != index }
                                    }
                                },
                            ) {
                                Text("Remove", color = colors.primary)
                            }
                        }
                    }
                    SecondaryActionButton(
                        text = "Add time",
                        onClick = { triggerWindows = triggerWindows + (7 * 60 to 7 * 60 + 30) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (editingId == "work_notification_trigger") {
                        Text(
                            "Add another window if you want it to appear again before the workday ends.",
                            style = AppTheme.typography.subtitle,
                            color = colors.textSecondary,
                        )
                    }
                }
                PrimaryActionButton(
                    text = "Save",
                    onClick = {
                        triggerStore.setTriggerSetting(
                            editingId,
                            when {
                                isAirplane || isCharging -> triggerEditorValue
                                else -> encodeTriggerWindows(triggerWindows)
                            },
                        )
                        triggerEditorId = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showBatteryBlinkSettings) {
        Dialog(
            onDismissRequest = { showBatteryBlinkSettings = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
                verticalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Text("Charging blink", style = AppTheme.typography.section, color = colors.textPrimary)
                Text(
                    "How often the charging bolt pulses on the battery design.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Blink interval",
                            style = AppTheme.typography.subtitle,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${chargingBlinkIntervalSec}s",
                            style = AppTheme.typography.cardTitle,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = chargingBlinkIntervalSec.toFloat(),
                        onValueChange = { onChargingBlinkIntervalChanged(it.toInt().coerceIn(15, 180)) },
                        valueRange = 15f..180f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.divider,
                        ),
                    )
                }
            }
        }
    }

    if (showJsonPaste) {
        Dialog(
            onDismissRequest = { showJsonPaste = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
                verticalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Text("Paste Glyph JSON", style = AppTheme.typography.section, color = colors.textPrimary)
                Text(
                    "Only Glyph Museum v4 files for Phone (4a) Pro are accepted: 137 LEDs per frame.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                OutlinedTextField(
                    value = pastedJson,
                    onValueChange = { pastedJson = it },
                    label = { Text("JSON") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 8,
                    maxLines = 16,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = "Cancel",
                        onClick = { showJsonPaste = false },
                        modifier = Modifier.weight(1f),
                        accent = false,
                    )
                    PrimaryActionButton(
                        text = "Import",
                        onClick = {
                            if (onImportJsonText(pastedJson)) {
                                pastedJson = ""
                                showJsonPaste = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

}

@Composable
private fun GlyphPatternPreview(
    pattern: PixelPattern,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant),
    ) {
        val side = size.minDimension
        if (side <= 0f) return@Canvas
        val pitch = side / PixelPattern.SIDE
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val radius = pitch * 0.34f
        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                drawCircle(
                    color = if (pattern[x, y]) colors.primary else colors.cardBorder,
                    radius = radius,
                    center = androidx.compose.ui.geometry.Offset(
                        left + (x + 0.5f) * pitch,
                        top + (y + 0.5f) * pitch,
                    ),
                )
            }
        }
    }
}

@Composable
private fun GlyphCatalogCard(
    title: String,
    pattern: PixelPattern,
    tags: List<String>,
    selected: Boolean,
    secondaryAction: Pair<String, () -> Unit>?,
    primaryAction: Pair<String, () -> Unit>,
    primaryEnabled: Boolean = true,
    extraAction: Pair<String, () -> Unit>? = null,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val shape = RoundedCornerShape(dimensions.cornerRadius)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .cardDecoration()
            .border(1.dp, if (selected) colors.primary else colors.cardBorder, shape)
            .padding(dimensions.cardPadding),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            GlyphPatternPreview(
                pattern = pattern,
                modifier = Modifier.size(dimensions.previewSize),
            )
            Spacer(Modifier.width(dimensions.medium))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                WidgetTagRow(tags)
            }
        }
        Spacer(Modifier.height(dimensions.medium))
        if (secondaryAction != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryActionButton(
                    text = secondaryAction.first,
                    onClick = secondaryAction.second,
                    modifier = Modifier.weight(1f),
                )
                PrimaryActionButton(
                    text = primaryAction.first,
                    onClick = primaryAction.second,
                    modifier = Modifier.weight(1f),
                    enabled = primaryEnabled,
                )
            }
        } else {
            PrimaryActionButton(
                text = primaryAction.first,
                onClick = primaryAction.second,
                modifier = Modifier.fillMaxWidth(),
                enabled = primaryEnabled,
            )
        }
        if (extraAction != null) {
            TextButton(onClick = extraAction.second, modifier = Modifier.fillMaxWidth()) {
                Text(extraAction.first, style = AppTheme.typography.button, color = colors.primary)
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    interactive: Boolean = true,
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            label,
            style = AppTheme.typography.subtitle,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (interactive) {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary,
                    uncheckedThumbColor = colors.textSecondary,
                    uncheckedTrackColor = colors.surfaceVariant,
                    uncheckedBorderColor = colors.divider,
                ),
            )
        } else {
            Text(
                text = if (checked) "Active" else "Inactive",
                style = AppTheme.typography.button,
                color = if (checked) colors.primary else colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (checked) colors.primary.copy(alpha = 0.12f) else colors.surfaceVariant,
                    )
                    .border(
                        1.dp,
                        if (checked) colors.primary.copy(alpha = 0.35f) else colors.divider,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}
