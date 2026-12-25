package com.phoenix.nothingwidget.widgets.utility

import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.components.BackButton
import com.phoenix.nothingwidget.ui.data.ThemePreferences
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.NothingWidgetTheme
import dev.personal.glyphlab.GlyphAnimationCatalog
import dev.personal.glyphlab.GlyphPatterns
import dev.personal.glyphlab.PatternStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Edit screen of the Glyph Carousel; also its configure screen, so adding the widget asks which
 * Glyphs it should cycle through. Everything is selected by default.
 */
class GlyphListEditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val requested = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val id = requested.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }
            ?: AppWidgetManager.getInstance(this)
                .getAppWidgetIds(android.content.ComponentName(this, GlyphListReceiver::class.java))
                .firstOrNull() ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val configuring = intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
        if (configuring && id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        if (configuring) {
            setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        }
        // One carousel only (it controls the one Glyph on the back). Cancelling the add-time configure
        // screen makes Android drop the new widget.
        if (configuring) {
            val others = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(android.content.ComponentName(this, GlyphListReceiver::class.java))
                .count { it != id }
            if (others > 0) {
                android.widget.Toast.makeText(this, "You already have a Glyph Carousel. Only one can be added.", android.widget.Toast.LENGTH_LONG).show()
                finish()
                return
            }
        }
        val app = applicationContext
        val all = GlyphListWidget.allEntries(app)
        val allIds = all.map { it.id }.toSet()
        val favoriteIds = PatternStore(app).favoriteGlyphIds().intersect(allIds)
        setContent {
            val context = LocalContext.current
            val themeMode by remember { ThemePreferences.themeModeFlow(context) }
                .collectAsState(initial = ThemePreferences.initialThemeMode(context))
            NothingWidgetTheme(themeMode = themeMode) {
                val colors = AppTheme.colors
                val initial = GlyphListWidget.chosen(app, id)?.filter { it in allIds }?.toSet()
                var selected by remember { mutableStateOf(initial ?: allIds) }
                var query by remember { mutableStateOf("") }
                var everyMin by remember { mutableStateOf(GlyphListWidget.shuffleEveryMin(app, id)) }
                var showWhenLocked by remember { mutableStateOf(GlyphListWidget.showWhenLocked(app, id)) }
                var activated by remember { mutableStateOf(GlyphListWidget.isActive(app, id)) }
                var offAt by remember { mutableStateOf(GlyphListWidget.offAt(app, id)) }
                var intervalMenuOpen by remember { mutableStateOf(false) }
                val shown = remember(query) {
                    val q = query.trim()
                    if (q.isEmpty()) all else all.filter { it.title.contains(q, ignoreCase = true) }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BackButton(onClick = { finish() })
                    Column {
                        Text(
                            "Glyph Carousel",
                            style = AppTheme.typography.section.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                        )
                        Text(
                            "Choose what to show on the home screen.",
                            style = AppTheme.typography.subtitle,
                            color = colors.textSecondary,
                        )
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text("Search Glyphs") },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${selected.size} of ${all.size} selected",
                            style = AppTheme.typography.subtitle,
                            color = colors.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        if (favoriteIds.isNotEmpty()) {
                            Text(
                                "Favorites only",
                                style = AppTheme.typography.subtitle,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selected = favoriteIds }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                        Text(
                            if (selected.size == all.size) "Clear all" else "Select all",
                            style = AppTheme.typography.subtitle,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selected = if (selected.size == all.size) emptySet() else allIds }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (shown.isEmpty()) item {
                            Text(
                                "No Glyph matches \"$query\".",
                                style = AppTheme.typography.subtitle,
                                color = colors.textMuted,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                        items(shown, key = { it.id }) { entry ->
                            val on = entry.id in selected
                            GlyphEditRow(
                                app = app,
                                entry = entry,
                                selected = on,
                                onToggle = { selected = if (on) selected - entry.id else selected + entry.id },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Auto-shuffle while active",
                            style = AppTheme.typography.cardTitle,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Box {
                            TextButton(onClick = { intervalMenuOpen = true }) {
                                Text(if (everyMin == 0) "Off" else "$everyMin min")
                            }
                            DropdownMenu(
                                expanded = intervalMenuOpen,
                                onDismissRequest = { intervalMenuOpen = false },
                            ) {
                                listOf(0, 5, 10, 15, 30, 60).forEach { minutes ->
                                    DropdownMenuItem(
                                        text = { Text(if (minutes == 0) "Off" else "Every $minutes min") },
                                        onClick = {
                                            everyMin = minutes
                                            intervalMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Show when locked",
                                style = AppTheme.typography.cardTitle,
                                color = colors.textPrimary,
                            )
                            Text(
                                "Keep the rear Glyph on while the screen is off",
                                style = AppTheme.typography.subtitle,
                                color = colors.textSecondary,
                            )
                        }
                        Switch(checked = showWhenLocked, onCheckedChange = { showWhenLocked = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Turn off at",
                            style = AppTheme.typography.cardTitle,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (offAt >= 0) {
                            TextButton(onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute -> offAt = hour * 60 + minute },
                                    offAt / 60,
                                    offAt % 60,
                                    DateFormat.is24HourFormat(context),
                                ).show()
                            }) {
                                val time = java.util.Calendar.getInstance().apply {
                                    set(java.util.Calendar.HOUR_OF_DAY, offAt / 60)
                                    set(java.util.Calendar.MINUTE, offAt % 60)
                                }.time
                                Text(DateFormat.getTimeFormat(context).format(time))
                            }
                        }
                        Switch(checked = offAt >= 0, onCheckedChange = { offAt = if (it) 0 else -1 })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SecondaryActionButton(
                            text = if (activated) "Deactivate" else "Activate",
                            onClick = {
                                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
                                    android.widget.Toast.makeText(app, "Add the Glyph Carousel to your home screen first.", android.widget.Toast.LENGTH_SHORT).show()
                                    return@SecondaryActionButton
                                }
                                val wantActivate = !activated
                                launchWidgetWork("GlyphListEdit") {
                                    val error = if (wantActivate) {
                                        val current = GlyphListWidget.currentId(app, id)
                                        if (current == null) "No Glyph is available for this phone model."
                                        else GlyphListWidget.activate(app, id, current)
                                    } else {
                                        GlyphListWidget.deactivate(app)
                                        null
                                    }
                                    GlyphListWidget.refresh(app)
                                    app.mainExecutor.execute {
                                        if (error == null) activated = wantActivate
                                        else android.widget.Toast.makeText(app, error, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryActionButton(
                            text = "Save",
                            enabled = selected.isNotEmpty(),
                            onClick = {
                                val chosen = selected.takeUnless { it.size == all.size }
                                val interval = everyMin
                                val locked = showWhenLocked
                                val off = offAt
                                launchWidgetWork("GlyphListEdit") {
                                    GlyphListWidget.saveSettings(app, id, chosen, interval, locked, off)
                                    // Saving applies to a running Carousel but never turns one on.
                                    if (GlyphListWidget.isActive(app, id)) {
                                        GlyphListWidget.currentId(app, id)?.let { GlyphListWidget.activate(app, id, it) }
                                    }
                                    GlyphListWidget.refresh(app)
                                }
                                if (configuring) {
                                    setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                                }
                                finish()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlyphEditRow(
    app: Context,
    entry: GlyphPatterns.Entry,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        GlyphThumb(app, entry.id)
        Text(
            entry.title,
            style = AppTheme.typography.cardTitle,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        Checkbox(checked = selected, onCheckedChange = null)
    }
}

@Composable
private fun GlyphThumb(app: Context, glyphId: String) {
    val bitmap by produceState<ImageBitmap?>(null, glyphId) {
        value = withContext(Dispatchers.Default) {
            runCatching { GlyphAnimationCatalog.previewPattern(app, glyphId) }
                .getOrNull()?.let { GlyphPreviewWidget.draw(it, 96).asImageBitmap() }
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF151515)),
    ) {
        bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.size(32.dp)) }
    }
}
