package dev.personal.glyphlab

import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import android.app.TimePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppTheme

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
    "phonepe_notification",
    "twitch_notification",
    "threads_notification",
    "tiktok_notification",
    "linkedin_notification",
    "telegram_notification",
    "spotify_notification",
    "teams_notification",
    "snapchat_notification",
)
private val STATIC_GLYPH_IDS = setOf(
    "batman_ii_p3",
    "mercedes_logo_p3",
    "crab_p3",
    "autobot_p3",
    "deadpool_p3",
    "venom_p3",
    "empty_bowl_p3",
    "medic_emblem_p3",
    "deadpool_4a",
    "the_batman",
    "dark_bat_signal",
    "hardware",
    "loki",
    "punisher_skull",
    "anchor_4a",
    "signal",
    "house",
    "mercedes",
    "home",
    "threads",
    "batman_2",
    "deepseek_whale",
    "claude_code",
    "snail",
    "fox",
    "paw",
    "among_us",
    "google_chrome_p3",
    "google_maps_p3",
    "one_piece_p3",
    "jack_skellington_p3",
    "cici_p3",
    "steam_2_p3",
    "punisher_p3",
    "owl_p3",
    "steam_p3",
    "akatsuki_naruto_p3",
)

private val TRIGGER_GLYPH_IDS = setOf(
    "coffee_trigger",
    "work_notification_trigger",
    "cigarette_puff_trigger",
    "charging_trigger",
    "weight_training_trigger",
    "night_night_trigger",
    "water_reminder_trigger",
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun GlyphLibraryScreen(
    selectedId: String,
    pattern: PixelPattern,
    connected: Boolean,
    glyphEnabled: Boolean?,
    alwaysOnActive: Boolean?,
    statusText: String,
    continuousRotation: Boolean,
    onPatternSelected: (String) -> Unit,
    onPreviewDesign: (String) -> Unit,
    onClearGlyph: () -> Unit,
    notificationEnabled: (String) -> Boolean,
    onNotificationEnabledChanged: (String, Boolean) -> Unit,
    onShowPattern: () -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onStopPreview: () -> Unit,
    onImportJson: () -> Unit,
    showImportSheet: Boolean,
    onImportSheetChange: (Boolean) -> Unit,
    onImportJsonText: (String) -> Boolean,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    notificationAccessEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val selected = GlyphPatterns.entries.firstOrNull { it.id == selectedId }
        ?: GlyphPatterns.entries.first()
    val activeTitle = if (selectedId == "custom" && pattern.encode().none { it == '1' }) {
        "No active glyph"
    } else {
        selected.title
    }
    var notificationEditorId by rememberSaveable { mutableStateOf<String?>(null) }
    var triggerEditorId by rememberSaveable { mutableStateOf<String?>(null) }
    var triggerEditorValue by rememberSaveable { mutableStateOf("") }
    var showJsonPaste by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var previewingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pastedJson by rememberSaveable { mutableStateOf("") }

    // Only designs for this phone's matrix are listed (Settings > Glyph Matrix can override detection).
    val phone3 = remember { GlyphDevice.isPhone3(PatternStore(context)) }
    val selectableEntries = remember(searchQuery, phone3) {
        GlyphPatterns.selectableEntries(phone3)
            .filterNot { it.id == "custom" || it.id == "custom_animation" }
            .filter { entry ->
                val query = searchQuery.trim()
                query.isEmpty() || entry.title.contains(query, ignoreCase = true) ||
                    entry.category.contains(query, ignoreCase = true) ||
                    entry.id.contains(query, ignoreCase = true)
            }
    }
    val filterTabs = listOf("All", "Favorites", "Notification", "Trigger", "Animated", "Static")
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val activeFilter = selectedCategory.takeIf { it in filterTabs } ?: "All"
    val preferenceStore = remember { PatternStore(context) }
    var favoriteGlyphIds by remember { mutableStateOf(preferenceStore.favoriteGlyphIds()) }
    var summaryRevision by rememberSaveable { mutableIntStateOf(0) }
    var variantRevision by remember { mutableIntStateOf(0) }
    val summaryIds = when (activeFilter) {
        "Favorites" -> favoriteGlyphIds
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
    val visibleEntries = remember(selectableEntries, activeFilter, favoriteGlyphIds) {
        selectableEntries
            .filter { entry ->
                when (activeFilter) {
                    "Favorites" -> entry.id in favoriteGlyphIds
                    "Notification" -> entry.category == "Notifications"
                    "Animated" -> entry.category !in setOf("Notifications", "Triggers") &&
                        entry.id !in STATIC_GLYPH_IDS &&
                        GlyphAnimationCatalog.find(entry.id) != null
                    "Static" -> entry.category !in setOf("Notifications", "Triggers") &&
                        entry.id in STATIC_GLYPH_IDS
                    "Trigger" -> entry.category == "Triggers"
                    else -> entry.category !in setOf("Notifications", "Triggers")
                }
            }
            .sortedBy { it.title.lowercase() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = dimensions.large)
            .padding(top = dimensions.small, bottom = dimensions.large * 2 + FloatingBarInset.value),
        verticalArrangement = Arrangement.spacedBy(dimensions.itemSpacing),
    ) {
        // No header item (and no empty gap) when there is nothing to show above the filters.
        val hasHeader = activeFilter == "Notification" || activeFilter == "Trigger" ||
            activeTitle != "No active glyph" || connected || glyphEnabled != true
        if (hasHeader) item(key = "glyph-header", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(dimensions.large)) {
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
                        // Say what is missing instead of implying "activated" means it will show.
                        val missing = when {
                            alwaysOnActive == false -> "Always-on Glyph Toy is off, so these won't show on the back of the phone until you turn it on."
                            activeFilter == "Notification" && !notificationAccessEnabled -> "Notification access is off, so these can't fire until you allow it."
                            else -> null
                        }
                        if (missing != null) {
                            Text(missing, style = AppTheme.typography.subtitle, color = colors.alert)
                        }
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
                } else if (activeTitle != "No active glyph" || connected || glyphEnabled != true) {
                    // With nothing active and no problem to report, the card is just noise.
                    GlyphCatalogCard(
                        title = activeTitle,
                        pattern = pattern,
                        tags = buildList {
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
                    if (glyphEnabled != true) {
                        Text(
                            text = statusText,
                            style = AppTheme.typography.subtitle,
                            color = colors.alert,
                        )
                    }
                    if (connected) {
                        SecondaryActionButton(
                            text = "Stop preview",
                            onClick = onStopPreview,
                            modifier = Modifier.fillMaxWidth(),
                            accent = false,
                        )
                    }
                }
            }
        }

        item(key = "category-chips", contentType = "filters") {
            // Four main filters stay visible; Notification and Trigger live behind the filter button.
            val mainTabs = listOf("All", "Favorites", "Animated", "Static")
            val extraActive = activeFilter !in mainTabs
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryChipRow(
                    categories = mainTabs,
                    selected = if (extraActive) "" else activeFilter,
                    onSelected = { selectedCategory = it },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp),
                )
                val ink = if (extraActive) colors.onPrimary else colors.textPrimary
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (extraActive) colors.primary else colors.card)
                        .border(1.dp, if (extraActive) colors.primary else colors.cardBorder, CircleShape)
                        .clickable { showFilterSheet = true },
                ) {
                    Canvas(Modifier.size(18.dp)) {
                        val stroke = 1.6.dp.toPx()
                        val w = size.width
                        for ((row, knob) in listOf(0.28f, 0.72f).withIndex()) {
                            val y = w * (0.25f + 0.5f * row)
                            drawLine(ink, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), stroke)
                            drawCircle(if (extraActive) colors.primary else colors.card, w * 0.14f, androidx.compose.ui.geometry.Offset(w * knob, y))
                            drawCircle(ink, w * 0.14f, androidx.compose.ui.geometry.Offset(w * knob, y), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                        }
                    }
                }
            }
        }
        if (visibleEntries.isEmpty()) {
            item(key = "no-glyph-results", contentType = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = dimensions.large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(dimensions.small),
                ) {
                    val searching = searchQuery.isNotBlank()
                    Text(
                        when {
                            searching -> "No glyphs found"
                            activeFilter == "Favorites" -> "No favorites yet"
                            else -> "Nothing here yet"
                        },
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    Text(
                        when {
                            searching -> "Try another search or clear the current search."
                            activeFilter == "Favorites" -> "Tap the heart on a glyph in All to add it here."
                            else -> "There are no glyphs in this filter for your phone."
                        },
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                    if (searching) {
                        SecondaryActionButton(
                            text = "Clear search",
                            onClick = { onSearchQueryChange("") },
                        )
                    }
                }
            }
        }

        visibleEntries.forEach { entry ->
            item(
                key = entry.id,
                contentType = "glyph-card",
            ) {
                // Keep JSON parsing off the main thread. Large animation assets must not
                // block Compose while the Glyph tab is opening or scrolling.
                val animationEntry = remember(entry.id) { GlyphAnimationCatalog.find(entry.id) }
                // Only the cached thumbnail + frame count is needed here, never all frames.
                val preview = produceState(
                    initialValue = GlyphAnimationCatalog.cachedPreview(entry.id),
                    key1 = entry.id,
                    key2 = variantRevision,
                ) {
                    if (animationEntry != null && value == null) {
                        value = withContext(Dispatchers.Default) {
                            runCatching { GlyphAnimationCatalog.preview(context, entry.id) }.getOrNull()
                        }
                    }
                }
                val itemPattern = remember(entry.id, preview.value) {
                    preview.value?.pattern ?: if (animationEntry != null) {
                        PixelPattern.blank()
                    } else {
                        GlyphPatterns.build(entry.id, context)
                    }
                }
                var notificationActive by remember(entry.id, summaryRevision) {
                    mutableStateOf(
                        entry.id in NOTIFICATION_GLYPH_IDS && notificationEnabled(entry.id),
                    )
                }
                var triggerActive by remember(entry.id, summaryRevision) {
                    mutableStateOf(
                        entry.id in TRIGGER_GLYPH_IDS && preferenceStore.triggerEnabled(entry.id),
                    )
                }
                GlyphCatalogCard(
                    title = entry.title,
                    pattern = itemPattern,
                    tags = when {
                        // The Static / Animated filter already says which kind it is.
                        entry.id in STATIC_GLYPH_IDS ->
                            if (activeFilter == "Static") emptyList() else listOf("Static")
                        animationEntry != null -> listOfNotNull(
                            "Animated".takeIf { activeFilter != "Animated" },
                            preview.value?.let { "${it.frameCount} frames" } ?: "Loading",
                        )
                        else -> listOf("${itemPattern.encode().count { it == '1' }} pixels")
                    },
                    activeDot = entry.id == selectedId ||
                        (entry.id in NOTIFICATION_GLYPH_IDS && notificationActive) ||
                        (entry.id in TRIGGER_GLYPH_IDS && triggerActive),
                    selected = entry.id == selectedId,
                    secondaryAction = (if (connected && previewingId == entry.id) "Stop" else "Preview") to {
                        if (connected && previewingId == entry.id) {
                            previewingId = null
                            onStopPreview()
                        } else {
                            previewingId = entry.id
                            onPreviewDesign(entry.id)
                        }
                    },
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
                                preferenceStore.setTriggerEnabled(entry.id, triggerActive)
                            }
                        }
                        selectedId -> "Active" to { }
                        else -> "Activate" to { onPatternSelected(entry.id) }
                    },
                    favoriteAction = if (entry.id in NOTIFICATION_GLYPH_IDS || entry.id in TRIGGER_GLYPH_IDS) {
                        null
                    } else {
                        (entry.id in favoriteGlyphIds) to {
                            val favorite = entry.id !in favoriteGlyphIds
                            preferenceStore.setGlyphFavorite(entry.id, favorite)
                            favoriteGlyphIds = preferenceStore.favoriteGlyphIds()
                        }
                    },
                    primaryEnabled = entry.id in NOTIFICATION_GLYPH_IDS ||
                        entry.id in TRIGGER_GLYPH_IDS ||
                        entry.id !in NOTIFICATION_GLYPH_IDS && entry.id !in TRIGGER_GLYPH_IDS && entry.id != selectedId,
                    extraAction = when (entry.id) {
                        in NOTIFICATION_GLYPH_IDS ->
                            // Only slots with several animations have anything to edit.
                            if (GlyphAnimationCatalog.variants(entry.id, phone3).size > 1) {
                                "Edit" to { notificationEditorId = entry.id }
                            } else {
                                null
                            }
                        in TRIGGER_GLYPH_IDS -> "Edit" to {
                            triggerEditorId = entry.id
                            triggerEditorValue = preferenceStore.triggerSetting(entry.id)
                        }
                        else -> null
                    },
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
                    "Choose which animation this notification uses.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                GlyphVariantPicker(editingId, preferenceStore, phone3) { variantRevision++ }

            }
        }
    }

    if (triggerEditorId != null) {
        val editingId = triggerEditorId!!
        val triggerStore = preferenceStore
        val isAirplane = editingId == "airplane_trigger"
        val isCharging = editingId == "charging_trigger"
        var triggerWindows by remember(editingId) {
            mutableStateOf(parseTriggerWindows(triggerEditorValue))
        }
        var triggerDays by remember(editingId) { mutableIntStateOf(triggerStore.triggerDays(editingId)) }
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
                    GlyphPatterns.entry(editingId).title,
                    style = AppTheme.typography.section,
                    color = colors.textPrimary,
                )
                if (isAirplane) {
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
                    OutlinedTextField(
                        value = triggerEditorValue,
                        onValueChange = {
                            triggerEditorValue = it.filter(Char::isDigit).take(3)
                        },
                        label = { Text("Stop at battery percentage") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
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
                                Text("Remove", style = AppTheme.typography.button, color = colors.alert)
                            }
                        }
                    }
                    SecondaryActionButton(
                        text = "Add time",
                        onClick = { triggerWindows = triggerWindows + (7 * 60 to 7 * 60 + 30) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TriggerDaysRow(mask = triggerDays, onChange = { triggerDays = it })
                }
                GlyphVariantPicker(editingId, preferenceStore, phone3) { variantRevision++ }
                PrimaryActionButton(
                    text = "Save",
                    onClick = {
                        if (!isAirplane && !isCharging) triggerStore.setTriggerDays(editingId, triggerDays)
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

    if (showImportSheet) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { onImportSheetChange(false) },
            containerColor = colors.surface,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = dimensions.large).padding(bottom = dimensions.large),
            ) {
                SheetRow("Import JSON file") {
                    onImportSheetChange(false)
                    onImportJson()
                }
                SheetRow("Paste JSON") {
                    onImportSheetChange(false)
                    showJsonPaste = true
                }
            }
        }
    }

    if (showFilterSheet) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = colors.surface,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = dimensions.large).padding(bottom = dimensions.large),
            ) {
                if (activeFilter != "All") {
                    SheetRow("Clear filter") {
                        selectedCategory = "All"
                        showFilterSheet = false
                    }
                }
                listOf("Notification", "Trigger").forEach { name ->
                    SheetRow(name) {
                        selectedCategory = name
                        showFilterSheet = false
                    }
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

private val MatrixTile = androidx.compose.ui.graphics.Color(0xFF0A0A0A)
private val MatrixTileBorder = androidx.compose.ui.graphics.Color(0xFF1C1C1C)
private val LedOn = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
private val LedOff = androidx.compose.ui.graphics.Color(0x14FFFFFF)

/**
 * Hardware-faithful preview: a dark tile (in both themes, like the phone's back) showing only
 * the 137 real LED positions. Lit LEDs get a soft glow; unlit ones are faint dots.
 */
@Composable
private fun GlyphPatternPreview(
    pattern: PixelPattern,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.controlRadius)
    Canvas(
        modifier = modifier
            .clip(shape)
            .background(MatrixTile)
            .border(1.dp, MatrixTileBorder, shape),
    ) {
        val side = size.minDimension * 0.86f
        if (side <= 0f) return@Canvas
        val pitch = side / PixelPattern.SIDE
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val radius = pitch * 0.32f
        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                if (!PixelPattern.isLed(x, y)) continue
                val center = androidx.compose.ui.geometry.Offset(
                    left + (x + 0.5f) * pitch,
                    top + (y + 0.5f) * pitch,
                )
                if (pattern[x, y]) {
                    drawCircle(LedOn.copy(alpha = 0.18f), radius * 1.9f, center)
                    drawCircle(LedOn, radius, center)
                } else {
                    drawCircle(LedOff, radius, center)
                }
            }
        }
    }
}

/** Flat list row: thumbnail, name + plain metadata, then Preview and Activate side by side. */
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
    favoriteAction: Pair<Boolean, () -> Unit>? = null,
    activeDot: Boolean = false,
) {
    val colors = AppTheme.colors

    val cardShape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(cardShape)
            .background(colors.card)
            .border(1.dp, colors.cardBorder, cardShape),
    ) {
        Row(
            modifier = Modifier.padding(10.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Min),
            verticalAlignment = Alignment.Top,
        ) {
            GlyphPatternPreview(pattern = pattern, modifier = Modifier.fillMaxHeight().aspectRatio(1f))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = AppTheme.typography.cardTitle.copy(
                            fontSize = 16.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (activeDot) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(androidx.compose.ui.graphics.Color(0xFF34C759)),
                        )
                    }
                    if (extraAction != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .clickable(onClick = extraAction.second),
                        ) {
                            val pencil = colors.textSecondary
                            androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
                                val s = size.width
                                val w = s * 0.12f
                                drawLine(pencil, androidx.compose.ui.geometry.Offset(s * 0.2f, s * 0.8f), androidx.compose.ui.geometry.Offset(s * 0.75f, s * 0.25f), w * 2.2f, androidx.compose.ui.graphics.StrokeCap.Round)
                                drawLine(pencil, androidx.compose.ui.geometry.Offset(s * 0.15f, s * 0.9f), androidx.compose.ui.geometry.Offset(s * 0.4f, s * 0.9f), w, androidx.compose.ui.graphics.StrokeCap.Round)
                            }
                        }
                    }
                    if (favoriteAction != null) {
                        val (isFavorite, onFavoriteClick) = favoriteAction
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onFavoriteClick),
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorite) colors.accent else colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                if (tags.isNotEmpty()) {
                    Text(
                        tags.joinToString(" · "),
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (secondaryAction != null) {
                        CompactButton(
                            text = secondaryAction.first,
                            onClick = secondaryAction.second,
                            filled = false,
                            icon = when (secondaryAction.first) {
                                "Preview" -> Icons.Filled.PlayArrow
                                "Stop" -> Icons.Filled.Close
                                else -> null
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    CompactButton(
                        text = primaryAction.first,
                        onClick = primaryAction.second,
                        filled = true,
                        enabled = primaryEnabled,
                        icon = if (!primaryEnabled) Icons.Filled.Check else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** 40dp visual button inside a 48dp touch target. */
@Composable
internal fun CompactButton(
    text: String,
    onClick: () -> Unit,
    filled: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(10.dp)
    val container = when {
        !filled -> androidx.compose.ui.graphics.Color.Transparent
        enabled -> colors.primary
        else -> colors.surfaceVariant
    }
    val content = when {
        !filled -> colors.textPrimary
        enabled -> colors.onPrimary
        else -> colors.textPrimary
    }
    Box(
        modifier = modifier.heightIn(min = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(shape)
                .background(container)
                .then(if (filled) Modifier else Modifier.border(1.dp, colors.divider, shape))
                .clickable(enabled = enabled, onClick = onClick),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text,
                style = AppTheme.typography.button,
                color = content,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SheetRow(title: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    ) {
        Text(title, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
    }
}
/** Lets the user choose exactly one of a slot's animations (buttons 1, 2, 3...); nothing for a single one. */
@Composable
private fun GlyphVariantPicker(id: String, store: PatternStore, phone3: Boolean, onChanged: () -> Unit) {
    val variants = GlyphAnimationCatalog.variants(id, phone3)
    if (variants.size < 2) return
    var selected by remember(id) { mutableStateOf(GlyphAnimationCatalog.selectedVariantKey(store, id, phone3)) }
    Text("Animation", style = AppTheme.typography.cardTitle, color = AppTheme.colors.textPrimary)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        variants.forEachIndexed { index, variant ->
            SecondaryActionButton(
                text = (index + 1).toString(),
                onClick = {
                    selected = variant.key
                    store.setVariantKey(id, variant.key)
                    GlyphAnimationCatalog.invalidatePreview(id)
                    onChanged()
                },
                modifier = Modifier.weight(1f),
                accent = selected == variant.key,
            )
        }
    }
}

/** Seven M-T-W-T-F-S-S toggles for a bitmask (Monday = bit 0); at least one day stays on. */
@Composable
private fun TriggerDaysRow(mask: Int, onChange: (Int) -> Unit) {
    val colors = AppTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { day, label ->
            val on = mask and (1 shl day) != 0
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) colors.primary else colors.surfaceVariant)
                    .clickable {
                        val next = mask xor (1 shl day)
                        if (next != 0) onChange(next)
                    },
            ) {
                Text(
                    label,
                    style = AppTheme.typography.chip,
                    color = if (on) colors.onPrimary else colors.textSecondary,
                )
            }
        }
    }
}
