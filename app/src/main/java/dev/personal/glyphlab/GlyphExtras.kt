package dev.personal.glyphlab

import android.app.TimePickerDialog
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.phoenix.nothingwidget.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Notification Glyphs for any installed app, chosen by the user. */
@Composable
internal fun AppGlyphs(store: PatternStore, phone3: Boolean) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    var chosen by remember { mutableStateOf(store.appGlyphs()) }
    var adding by remember { mutableStateOf(false) }
    var pickedApp by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val apps by produceState(emptyMap<String, String>()) {
        value = withContext(Dispatchers.Default) {
            val pm = context.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .sortedBy { it.second.lowercase() }
                .toMap()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        chosen.forEach { (app, id) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${apps[app] ?: app} · ${GlyphPatterns.entry(id).title}",
                    style = AppTheme.typography.subtitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    store.setAppGlyph(app, null)
                    chosen = store.appGlyphs()
                }) { Text("Remove") }
            }
        }
        TextButton(onClick = {
            pickedApp = null
            query = ""
            adding = true
        }) { Text("Add another app") }
    }

    if (!adding) return
    Dialog(onDismissRequest = { adding = false }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.card)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val app = pickedApp
            Text(
                if (app == null) "Choose an app" else "Choose its Glyph",
                style = AppTheme.typography.cardTitle,
                color = colors.textPrimary,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search") },
                modifier = Modifier.fillMaxWidth(),
            )
            val rows = remember(app, apps) {
                if (app == null) apps.toList()
                else GlyphPatterns.selectableEntries(phone3)
                    .filter { it.category == "Animations" }
                    .map { it.id to it.title }
            }
            LazyColumn {
                items(rows.filter { it.second.contains(query.trim(), ignoreCase = true) }, key = { it.first }) { row ->
                    Text(
                        row.second,
                        style = AppTheme.typography.subtitle,
                        color = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (app == null) {
                                    pickedApp = row.first
                                    query = ""
                                } else {
                                    store.setAppGlyph(app, row.first)
                                    chosen = store.appGlyphs()
                                    adding = false
                                }
                            }
                            .padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}

/** One daily window in which trigger Glyphs stay dark. */
@Composable
internal fun TriggerQuietHours(store: PatternStore) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    var window by remember { mutableStateOf(store.triggerQuietHours) }

    fun save(value: String?) {
        store.triggerQuietHours = value
        window = value
    }

    fun pick(current: String, onPicked: (String) -> Unit) {
        val (hour, minute) = current.split(":").map(String::toInt)
        TimePickerDialog(context, { _, h, m -> onPicked("%02d:%02d".format(h, m)) }, hour, minute, true).show()
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Quiet hours",
            style = AppTheme.typography.cardTitle,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = window != null, onCheckedChange = { save(if (it) "22:00-07:00" else null) })
    }
    window?.let { set ->
        val from = set.substringBefore('-')
        val to = set.substringAfter('-')
        Row {
            TextButton(onClick = { pick(from) { save("$it-$to") } }) { Text("From $from") }
            TextButton(onClick = { pick(to) { save("$from-$it") } }) { Text("To $to") }
        }
    }
}
