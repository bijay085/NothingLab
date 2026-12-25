package com.phoenix.nothingwidget.widgets.utility

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.data.ThemePreferences
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.NothingWidgetTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The app a widget opens when tapped (Battery, Day Progress, Month Progress); one choice per widget. */
object TapApp {
    private fun key(appWidgetId: Int) = "tap_app_$appWidgetId"

    fun get(context: Context, appWidgetId: Int): String? =
        SimpleWidgetReceiver.state(context).getString(key(appWidgetId), null)

    fun set(context: Context, appWidgetId: Int, packageName: String?) {
        SimpleWidgetReceiver.state(context).edit {
            if (packageName == null) remove(key(appWidgetId)) else putString(key(appWidgetId), packageName)
        }
    }

    /** Opens the chosen app, or null when nothing is chosen or that app is no longer installed. */
    fun pendingIntent(context: Context, appWidgetId: Int): PendingIntent? {
        val pkg = get(context, appWidgetId) ?: return null
        val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: return null
        return PendingIntent.getActivity(
            context,
            appWidgetId * 31 + "tap_app".hashCode(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

private data class LaunchableApp(val label: String, val packageName: String)

/** Configure / customize screen: pick which app the widget opens when tapped. */
class TapAppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        val app = applicationContext
        setContent {
            val context = LocalContext.current
            val themeMode by remember { ThemePreferences.themeModeFlow(context) }
                .collectAsState(initial = ThemePreferences.initialThemeMode(context))
            NothingWidgetTheme(themeMode = themeMode) {
                val colors = AppTheme.colors
                var chosen by remember { mutableStateOf(TapApp.get(app, id)) }
                var query by remember { mutableStateOf("") }
                val apps by produceState(emptyList<LaunchableApp>()) {
                    value = withContext(Dispatchers.Default) {
                        val pm = app.packageManager
                        pm.queryIntentActivities(
                            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                            0,
                        ).map { LaunchableApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                            .distinctBy { it.packageName }
                            .sortedBy { it.label.lowercase() }
                    }
                }
                val shown = remember(apps, query) {
                    val q = query.trim()
                    if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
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
                            "Tap opens",
                            style = AppTheme.typography.section.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                        )
                        Text(
                            "Choose the app this widget opens when you tap it.",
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
                        placeholder = { Text("Search apps") },
                    )
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(shown, key = { it.packageName }) { entry ->
                            val on = entry.packageName == chosen
                            val shape = RoundedCornerShape(14.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(colors.card)
                                    .border(1.dp, if (on) colors.primary else colors.cardBorder, shape)
                                    .clickable { chosen = entry.packageName }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    entry.label,
                                    style = AppTheme.typography.cardTitle.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                if (on) Text("Selected", style = AppTheme.typography.subtitle, color = colors.primary)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryActionButton(
                            text = "Default",
                            onClick = { chosen = null },
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryActionButton(
                            text = "Apply",
                            onClick = {
                                TapApp.set(app, id, chosen)
                                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                                // The standard update broadcast makes whichever provider this is redraw.
                                val manager = AppWidgetManager.getInstance(app)
                                manager.getAppWidgetInfo(id)?.provider?.let { provider ->
                                    sendBroadcast(
                                        Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                                            .setComponent(provider)
                                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(id)),
                                    )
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
