package dev.personal.glyphlab

import com.phoenix.nothingwidget.ui.theme.FloatingBarInset
import android.app.TimePickerDialog
import android.widget.Toast
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.phoenix.nothingwidget.ui.components.LibraryRow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoenix.nothingwidget.ui.FilterSheetRow
import com.phoenix.nothingwidget.ui.components.AppSnackbarHost
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppTheme

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun GlyphLibraryScreen(
    selectedId: String,
    pattern: PixelPattern,
    connected: Boolean,
    glyphEnabled: Boolean?,
    alwaysOnActive: Boolean?,
    statusText: String,
    onPatternSelected: (String) -> Unit,
    onPreviewDesign: (String) -> Unit,
    onClearGlyph: () -> Unit,
    notificationEnabled: (String) -> Boolean,
    onNotificationEnabledChanged: (String, Boolean) -> Unit,
    onNotificationEnabledAllChanged: (Collection<String>, Boolean) -> Unit,
    onShowPattern: () -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onOpenToySettings: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onStopPreview: () -> Unit,
    onImportJson: () -> Unit,
    showImportSheet: Boolean,
    onImportSheetChange: (Boolean) -> Unit,
    onImportJsonText: suspend (String) -> Boolean,
    personalAnimationRevision: Int,
    onUsePersonalAnimation: suspend (String) -> Unit,
    onRemovePersonalAnimation: suspend (String) -> Unit,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    notificationAccessEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val preferenceStore = remember { PatternStore(context) }
    var renameRevision by remember { mutableIntStateOf(0) }
    var showPersonalAnimations by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<PersonalGlyphAnimation?>(null) }
    var removing by remember { mutableStateOf<PersonalGlyphAnimation?>(null) }
    val personalAnimations by produceState<List<PersonalGlyphAnimation>?>(
        null, personalAnimationRevision, renameRevision,
    ) {
        value = withContext(Dispatchers.IO) { preferenceStore.personalAnimations() }
    }
    val activePersonalId = if (selectedId == "custom_animation") preferenceStore.activePersonalAnimationId else null
    val selected = GlyphPatterns.entries.firstOrNull { it.id == selectedId }
        ?: GlyphPatterns.entries.first()
    val activeTitle = if (selectedId == "custom" && pattern.encode().none { it == '1' }) {
        "No active Glyph"
    } else {
        personalAnimations?.firstOrNull { it.id == activePersonalId }?.name ?: selected.title
    }
    var notificationEditorId by rememberSaveable { mutableStateOf<String?>(null) }
    var triggerEditorId by rememberSaveable { mutableStateOf<String?>(null) }
    var triggerEditorValue by rememberSaveable { mutableStateOf("") }
    var showJsonPaste by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var previewingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pastedJson by remember { mutableStateOf("") }

    // Only designs for this phone's matrix are listed (Settings > Glyph Matrix can override detection).
    val phone3 = remember { GlyphDevice.isPhone3(PatternStore(context)) }
    val query = searchQuery.trim()
    val searching = query.isNotEmpty()
    val selectableEntries = remember(query, phone3) {
        GlyphPatterns.selectableEntries(phone3)
            .filterNot { it.id == "custom" || it.id == "custom_animation" }
            .filter { entry ->
                query.isEmpty() || entry.title.contains(query, ignoreCase = true) ||
                    entry.category.contains(query, ignoreCase = true) ||
                    entry.id.contains(query, ignoreCase = true)
            }
    }
    val filterTabs = MAIN_FILTER_TABS + EXTRA_FILTER_TABS
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val activeFilter = selectedCategory.takeIf { it in filterTabs } ?: "All"
    val batteryState = rememberBatteryState(activeFilter == "Trigger" || searching)
    var favoriteGlyphIds by remember { mutableStateOf(preferenceStore.favoriteGlyphIds()) }
    var summaryRevision by rememberSaveable { mutableIntStateOf(0) }
    var variantRevision by remember { mutableIntStateOf(0) }
    // Only the ones this phone can show, so the counts match the list below.
    val summaryIds = when (activeFilter) {
        "Notification" -> NOTIFICATION_GLYPH_IDS
        "Trigger" -> TRIGGER_GLYPH_IDS
        else -> emptySet()
    }.filter { GlyphAnimationCatalog.isAvailable(it, phone3) }
    val activatedCount = summaryRevision.let {
        summaryIds.count { id ->
            when {
                activeFilter == "Notification" -> notificationEnabled(id)
                else -> preferenceStore.triggerEnabled(id)
            }
        }
    }
    val deactivatedCount = summaryIds.size - activatedCount
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    fun activatePattern(id: String) {
        val previousId = selectedId
        val title = GlyphPatterns.entry(id).title
        // The activated Glyph replaces any temporary preview that was running.
        previewingId = null
        onPatternSelected(id)
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "${title} activated",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onPatternSelected(previousId)
        }
    }
    fun toggleFavorite(id: String) {
        val wasFavorite = id in favoriteGlyphIds
        val favorite = !wasFavorite
        preferenceStore.setGlyphFavorite(id, favorite)
        favoriteGlyphIds = preferenceStore.favoriteGlyphIds()
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = if (favorite) "Added to favorites" else "Removed from favorites",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                preferenceStore.setGlyphFavorite(id, wasFavorite)
                favoriteGlyphIds = preferenceStore.favoriteGlyphIds()
            }
        }
    }
    LaunchedEffect(connected, previewingId) {
        val id = previewingId
        if (connected && id != null) {
            val title = GlyphPatterns.entry(id).title
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Previewing $title",
                actionLabel = "Stop",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                previewingId = null
                onStopPreview()
            }
        }
    }
    val visibleEntries = remember(selectableEntries, activeFilter, favoriteGlyphIds, searching) {
        selectableEntries
            .filter { entry ->
                when (activeFilter) {
                    "Favorites" -> entry.id in favoriteGlyphIds
                    "Notification" -> entry.category == "Notifications"
                    "Trigger" -> entry.category == "Triggers"
                    "Animated" -> entry.category == "Animations" && !entry.id.startsWith("gen_static_") && entry.id != "custom"
                    "Static" -> entry.id.startsWith("gen_static_")
                    else -> searching || entry.category !in setOf("Notifications", "Triggers")
                }
            }
            .sortedBy { it.title.lowercase() }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = dimensions.large),
        contentPadding = PaddingValues(top = dimensions.small, bottom = dimensions.large * 2 + FloatingBarInset.value),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {

        // No header item (and no empty gap) when there is nothing to show above the filters.
        val hasHeader = activeFilter == "Notification" || activeFilter == "Trigger" ||
            activeTitle != "No active Glyph" || connected || glyphEnabled != true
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
                        // Explain the first missing prerequisite and provide the direct fix.
                        val missing = when {
                            glyphEnabled == false -> "Glyph Interface is off. Turn it on before using Glyphs."
                            glyphEnabled == null -> "Glyph Interface status could not be verified. Check Glyph settings."
                            alwaysOnActive == false -> "Always-on Glyph Toy is off or Personal Glyph Lab is not selected. Turn it on and choose Personal Glyph Lab."
                            alwaysOnActive == null -> "Always-on Glyph Toy status could not be verified. Check the Toy settings."
                            activeFilter == "Notification" && !notificationAccessEnabled -> "Notification access is off. Allow it before notification Glyphs can fire."
                            else -> null
                        }
                        val missingAction = when {
                            glyphEnabled != true -> "Open Glyph settings" to onOpenGlyphSettings
                            alwaysOnActive != true -> "Choose Always-on Glyph Toy" to onOpenToySettings
                            activeFilter == "Notification" && !notificationAccessEnabled -> "Allow notification access" to onOpenNotificationSettings
                            else -> null
                        }
                        if (missing != null) {
                            Text(missing, style = AppTheme.typography.subtitle, color = colors.alert)
                            if (missingAction != null) {
                                SecondaryActionButton(
                                    text = missingAction.first,
                                    onClick = missingAction.second,
                                    modifier = Modifier.fillMaxWidth(),
                                    accent = false,
                                )
                            }
                        }
                        if (activeFilter == "Notification") {
                            AppGlyphs(preferenceStore, phone3)
                        } else {
                            TriggerQuietHours(preferenceStore)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(dimensions.small)) {
                            SecondaryActionButton(
                                text = "Turn off all",
                                onClick = {
                                    if (activeFilter == "Notification") {
                                        onNotificationEnabledAllChanged(summaryIds, false)
                                    } else {
                                        preferenceStore.setTriggersEnabled(summaryIds, false)
                                    }
                                    summaryRevision++
                                },
                                modifier = Modifier.weight(1f),
                                accent = false,
                            )
                            PrimaryActionButton(
                                text = "Turn on all",
                                onClick = {
                                    if (activeFilter == "Notification") {
                                        onNotificationEnabledAllChanged(summaryIds, true)
                                    } else {
                                        preferenceStore.setTriggersEnabled(summaryIds, true)
                                    }
                                    summaryRevision++
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else if (activeTitle != "No active Glyph" || connected || glyphEnabled != true) {
                    // The card only represents a real active design or a live preview. With nothing
                    // active, a card titled "No active Glyph" (plus a Clear button) is misleading,
                    // so only the status warning below is shown.
                    if (activeTitle != "No active Glyph" || connected) GlyphCatalogCard(
                        title = activeTitle,
                        pattern = pattern,
                        tags = buildList {
                            add(
                                when {
                                    glyphEnabled == false -> "Glyph disabled"
                                    glyphEnabled == null -> "Glyph status unavailable"
                                    connected -> "Showing on rear Glyph"
                                    alwaysOnActive == true -> "Ready for always-on"
                                    else -> "Ready to preview"
                                },
                            )
                        },
                        selected = true,
                        secondaryAction = "Clear" to onClearGlyph,
                        primaryAction = when {
                            glyphEnabled == false -> "Check Glyph settings"
                            glyphEnabled == null -> "Check Glyph settings"
                            connected -> "Preview active"
                            else -> "Preview"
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
            // Main filters stay visible; Notification and Trigger live behind the filter button.
            val mainTabs = MAIN_FILTER_TABS
            val extraActive = activeFilter !in mainTabs
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryChipRow(
                    categories = mainTabs,
                    selected = if (extraActive) "" else activeFilter,
                    onSelected = { selectedCategory = it },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp),
                )
                TextButton(
                    onClick = { showPersonalAnimations = true },
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    Text("My Glyphs", style = AppTheme.typography.category, color = colors.primary)
                }
                val ink = if (extraActive) colors.onPrimary else colors.textPrimary
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (extraActive) colors.primary else colors.card)
                        .border(1.dp, if (extraActive) colors.primary else colors.cardBorder, CircleShape)
                        .semantics { contentDescription = "Filter Glyphs" }
                        .clickable(role = Role.Button) { showFilterSheet = true },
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
                    Text(
                        when {
                            searching -> "No Glyphs found"
                            activeFilter == "Favorites" -> "No favorites yet"
                            else -> "Nothing here yet"
                        },
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    Text(
                        when {
                            searching -> "Try another search or clear the current search."
                            activeFilter == "Favorites" -> "Tap the heart on a Glyph in All to add it here."
                            else -> "There are no Glyphs in this filter for your phone."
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

        items(visibleEntries, key = { it.id }, contentType = { "glyph-card" }) { entry ->
            // Keep JSON parsing off the main thread. Large animation assets must not
            // block Compose while the Glyph tab is opening or scrolling.
            val animationEntry = remember(entry.id) { GlyphAnimationCatalog.find(entry.id) }
            // Only the cached thumbnail + frame count is needed here, never all frames.
            val preview = produceState(
                initialValue = GlyphAnimationCatalog.cachedPreview(entry.id, phone3),
                key1 = entry.id,
                key2 = variantRevision,
            ) {
                value = GlyphAnimationCatalog.cachedPreview(entry.id, phone3)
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
            // Only the charging trigger needs battery state; reading it here keeps battery
            // updates scoped to this one row instead of rebuilding the whole list.
            val batteryIntent = if (entry.id == PatternStore.CHARGING_TRIGGER) batteryState.value else null
            // Real state for notification/trigger cards, re-read when toggled or edited.
            val statusTags = remember(entry.id, notificationActive, triggerActive, summaryRevision, batteryIntent) {
                when (entry.id) {
                    in NOTIFICATION_GLYPH_IDS -> listOf(
                        if (notificationActive) {
                            notificationStatus(preferenceStore.notificationLastAlertAt(entry.id))
                        } else {
                            "Off"
                        },
                    )
                    in TRIGGER_GLYPH_IDS -> {
                        val onNow = triggerActive && if (entry.id == PatternStore.CHARGING_TRIGGER) {
                            preferenceStore.chargingTriggerActive(batteryIntent)
                        } else {
                            preferenceStore.activeTriggerId() == entry.id
                        }
                        listOfNotNull("Eligible now".takeIf { onNow }) + triggerScheduleTags(preferenceStore, entry.id)
                    }
                    else -> null
                }
            }
            GlyphCatalogCard(
                title = entry.title,
                pattern = itemPattern,
                description = glyphDescription(entry),
                eyebrow = if (searching) {
                    when (entry.category) {
                        "Notifications" -> "Notification"
                        "Triggers" -> "Trigger"
                        else -> null
                    }
                } else {
                    null
                },
                tags = when {
                    statusTags != null -> statusTags
                    animationEntry != null -> listOfNotNull(
                        preview.value?.let { if (it.frameCount > 1) "${it.frameCount} frames" else null }
                            ?: "Loading".takeIf { preview.value == null },
                    )
                    GlyphPatterns.isLive(entry.id) -> listOf("Live")
                    else -> listOf("${itemPattern.encode().count { it == '1' }} pixels")
                },
                thumbnailLoading = animationEntry != null && preview.value == null,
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
                    selectedId -> "Deactivate" to onClearGlyph
                    else -> "Activate" to { activatePattern(entry.id) }
                },
                favoriteAction = if (entry.id in NOTIFICATION_GLYPH_IDS || entry.id in TRIGGER_GLYPH_IDS) {
                    null
                } else {
                    (entry.id in favoriteGlyphIds) to { toggleFavorite(entry.id) }
                },
                primaryEnabled = true,
                extraAction = when (entry.id) {
                    in NOTIFICATION_GLYPH_IDS ->
                        // Only slots with several animations have anything to edit.
                        if (GlyphAnimationCatalog.variants(entry.id, phone3).size > 1) {
                            "Edit" to { notificationEditorId = entry.id }
                        } else {
                            null
                        }
                    in TRIGGER_GLYPH_IDS -> {
                        "Edit" to {
                            triggerEditorId = entry.id
                            triggerEditorValue = preferenceStore.triggerSetting(entry.id)
                        }
                    }
                    else -> null
                },
            )
        }
    }
    AppSnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(
                start = dimensions.large,
                end = dimensions.large,
                bottom = dimensions.large + FloatingBarInset.value,
            ),
    )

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
        val isCharging = editingId == PatternStore.CHARGING_TRIGGER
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
                val chargingPercent = triggerEditorValue.toIntOrNull()
                val chargingPercentValid = chargingPercent != null && chargingPercent in 1..100
                if (isCharging) {
                    OutlinedTextField(
                        value = triggerEditorValue,
                        onValueChange = {
                            triggerEditorValue = it.filter(Char::isDigit).take(3)
                        },
                        label = { Text("Stop at battery percentage") },
                        isError = !chargingPercentValid,
                        supportingText = {
                            if (!chargingPercentValid) {
                                Text("Enter a percentage from 1 to 100", color = colors.alert)
                            }
                        },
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
                    enabled = !isCharging || chargingPercentValid,
                    onClick = {
                        if (!isCharging) triggerStore.setTriggerDays(editingId, triggerDays)
                        triggerStore.setTriggerSetting(
                            editingId,
                            if (isCharging) triggerEditorValue else encodeTriggerWindows(triggerWindows),
                        )
                        triggerEditorId = null
                        summaryRevision++ // refresh the card's times and days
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
                    SheetRow("Clear filter", destructive = true) {
                        selectedCategory = "All"
                        showFilterSheet = false
                    }
                }
                EXTRA_FILTER_TABS.forEach { name ->
                    FilterSheetRow(name, selected = activeFilter == name) {
                        selectedCategory = name
                        showFilterSheet = false
                    }
                }
            }
        }
    }

    val importScope = rememberCoroutineScope()
    if (showPersonalAnimations) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showPersonalAnimations = false },
            containerColor = colors.surface,
        ) {
            val entries = personalAnimations
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                contentPadding = PaddingValues(horizontal = dimensions.large, vertical = dimensions.small),
            ) {
                item(key = "personal-title", contentType = "heading") {
                    Text("My Glyphs", style = AppTheme.typography.section, color = colors.textPrimary)
                    if (entries.isNullOrEmpty()) {
                        Text(
                            if (entries == null) "Loading saved Glyphs?" else "Your imported Glyphs will appear here.",
                            color = colors.textSecondary,
                        )
                    }
                }
                items(entries.orEmpty(), key = { it.id }, contentType = { "personal-glyph" }) { entry ->
                    val compatible = entry.phone3 == phone3
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(entry.name, color = colors.textPrimary, style = AppTheme.typography.cardTitle)
                        Text(
                            if (entry.phone3) "Phone (3)" else "Phone (4a) Pro",
                            color = colors.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                enabled = compatible && entry.id != activePersonalId,
                                onClick = {
                                    importScope.launch {
                                        try {
                                            onUsePersonalAnimation(entry.id)
                                            showPersonalAnimations = false
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            Toast.makeText(context, e.message ?: "Could not select Glyph", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            ) { Text(if (entry.id == activePersonalId) "Selected" else "Select") }
                            TextButton(onClick = { renaming = entry }) { Text("Rename") }
                            TextButton(onClick = { removing = entry }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
    removing?.let { entry ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove saved Glyph?") },
            text = { Text("Remove ${entry.name} from My Glyphs? This removes the copy saved in Nothing Lab.") },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    importScope.launch {
                        try {
                            onRemovePersonalAnimation(entry.id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Toast.makeText(context, e.message ?: "Could not remove Glyph", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } },
        )
    }
    renaming?.let { entry ->
        var name by remember(entry.id) { mutableStateOf(entry.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename Glyph") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(PatternStore.PERSONAL_ANIMATION_NAME_LIMIT) },
                    label = { Text("Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        importScope.launch {
                            try {
                                withContext(Dispatchers.IO) { preferenceStore.renamePersonalAnimation(entry.id, name) }
                                renameRevision++
                                renaming = null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(context, e.message ?: "Could not rename Glyph", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } },
        )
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
                            importScope.launch {
                                if (onImportJsonText(pastedJson)) {
                                    pastedJson = ""
                                    showJsonPaste = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

}
}
