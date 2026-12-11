package com.phoenix.nothingwidget.widgets.utility

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.NothingWidgetTheme
import dev.personal.glyphlab.CompactButton
import dev.personal.glyphlab.GlyphPatterns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Edit screen of the Glyph Carousel; also its configure screen, so adding the widget asks which
 * Glyphs it should cycle through. Everything is selected by default.
 */
class GlyphListEditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        // One carousel only (it controls the one Glyph on the back). Cancelling the add-time configure
        // screen makes Android drop the new widget.
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) {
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
        setContent {
            NothingWidgetTheme {
                val colors = AppTheme.colors
                val initial = GlyphListWidget.chosen(app, id)?.filter { it in allIds }?.toSet()
                var selected by remember { mutableStateOf(initial ?: allIds) }
                var query by remember { mutableStateOf("") }
                var showShuffle by remember { mutableStateOf(GlyphListWidget.showShuffle(app, id)) }
                var everyMin by remember { mutableStateOf(GlyphListWidget.shuffleEveryMin(app, id)) }
                var previewing by remember { mutableStateOf<GlyphPatterns.Entry?>(null) }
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
                    Column {
                        Text(
                            "Edit Glyph Carousel",
                            style = AppTheme.typography.section.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                        )
                        Text(
                            "Choose the Glyphs this widget switches between.",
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
                                onPreview = { previewing = entry },
                                onToggle = { selected = if (on) selected - entry.id else selected + entry.id },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Show Shuffle button",
                            style = AppTheme.typography.cardTitle,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = showShuffle, onCheckedChange = { showShuffle = it })
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Auto-shuffle every",
                            style = AppTheme.typography.subtitle,
                            color = colors.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 5, 10, 15, 30, 60).forEach { m ->
                                val on = everyMin == m
                                val chip = RoundedCornerShape(10.dp)
                                Text(
                                    if (m == 0) "Off" else "$m min",
                                    style = AppTheme.typography.subtitle,
                                    color = if (on) colors.primary else colors.textSecondary,
                                    modifier = Modifier
                                        .clip(chip)
                                        .border(1.dp, if (on) colors.primary else colors.cardBorder, chip)
                                        .clickable { everyMin = m }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryActionButton(
                            text = "Default",
                            onClick = { selected = allIds; showShuffle = true; everyMin = 0 },
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryActionButton(
                            text = "Apply",
                            enabled = selected.isNotEmpty(),
                            onClick = {
                                // Everything selected = no filter, so Glyphs added later show up too.
                                GlyphListWidget.saveChosen(app, id, if (selected.size == all.size) null else selected)
                                GlyphListWidget.saveShuffle(app, id, showShuffle, everyMin)
                                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                                launchWidgetWork("GlyphListEdit") { GlyphListWidget.refresh(app) }
                                finish()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                previewing?.let { entry ->
                    val on = entry.id in selected
                    AlertDialog(
                        onDismissRequest = { previewing = null },
                        containerColor = colors.surface,
                        title = { Text(entry.title, color = colors.textPrimary) },
                        text = {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                GlyphThumb(app, entry.id, size = 220, px = 440)
                            }
                        },
                        dismissButton = {
                            CompactButton("Close", onClick = { previewing = null }, filled = false, modifier = Modifier.width(84.dp))
                        },
                        confirmButton = {
                            CompactButton(
                                text = if (on) "Selected" else "Select",
                                onClick = {
                                    selected = if (on) selected - entry.id else selected + entry.id
                                    previewing = null
                                },
                                filled = !on,
                                modifier = Modifier.width(96.dp),
                            )
                        },
                    )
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
    onPreview: () -> Unit,
    onToggle: () -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .border(1.dp, if (selected) colors.primary else colors.cardBorder, shape)
            .padding(10.dp),
    ) {
        GlyphThumb(app, entry.id, size = 52, px = 120)
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                entry.title,
                style = AppTheme.typography.cardTitle.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1,
            )
            Text(
                if (selected) "In carousel" else "Not in carousel",
                style = AppTheme.typography.subtitle,
                color = colors.textMuted,
            )
        }
        CompactButton("Preview", onClick = onPreview, filled = false, modifier = Modifier.width(76.dp))
        Box(modifier = Modifier.width(8.dp))
        CompactButton(
            text = if (selected) "Selected" else "Select",
            onClick = onToggle,
            filled = selected,
            modifier = Modifier.width(84.dp),
        )
    }
}

/** The Glyph as its 137-LED picture on black; built off the main thread. */
@Composable
private fun GlyphThumb(app: Context, glyphId: String, size: Int, px: Int) {
    val bitmap by produceState<ImageBitmap?>(null, glyphId) {
        value = withContext(Dispatchers.Default) {
            GlyphPreviewWidget.draw(GlyphPatterns.build(glyphId, app), px).asImageBitmap()
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF151515)),
    ) {
        bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.size((size - 6).dp)) }
    }
}
