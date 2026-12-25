package com.phoenix.nothingwidget.widgets.utility

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.data.ThemePreferences
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.NothingWidgetTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Days until (or since) a date you pick, with a title. Set when you add it; tap to change. */
object CountdownWidget : SimpleWidget {
    fun day(context: Context, id: Int): Long? =
        SimpleWidgetReceiver.state(context).getLong("cd_day_$id", Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE }

    fun title(context: Context, id: Int): String =
        SimpleWidgetReceiver.state(context).getString("cd_title_$id", "").orEmpty()

    fun save(context: Context, id: Int, epochDay: Long, title: String) {
        SimpleWidgetReceiver.state(context).edit {
            putLong("cd_day_$id", epochDay)
            putString("cd_title_$id", title.trim())
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val target = day(context, appWidgetId)
        val title = title(context, appWidgetId)
        val left = target?.minus(LocalDate.now().toEpochDay())
        return RemoteViews(context.packageName, R.layout.widget_countdown).apply {
            setTextViewText(R.id.cd_label, title.uppercase().ifEmpty { "COUNTDOWN" })
            setTextViewText(R.id.cd_days, if (left == null) "--" else kotlin.math.abs(left).toString())
            setTextViewText(
                R.id.cd_caption,
                when {
                    left == null -> "TAP TO SET A DATE"
                    left == 0L -> "TODAY"
                    left == 1L -> "DAY LEFT"
                    left > 1 -> "DAYS LEFT"
                    left == -1L -> "DAY AGO"
                    else -> "DAYS AGO"
                },
            )
            setOnClickPendingIntent(
                R.id.widget_countdown_root,
                PendingIntent.getActivity(
                    context,
                    appWidgetId,
                    Intent(context, CountdownEditActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
    }
}

class CountdownReceiver : SimpleWidgetReceiver() {
    override val widget = CountdownWidget
}

/** Edit screen; also the widget's configure screen, so adding the widget asks for the date. */
@OptIn(ExperimentalMaterial3Api::class)
class CountdownEditActivity : ComponentActivity() {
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
                val saved = CountdownWidget.day(app, id)
                // The picker works in UTC midnights, so convert the stored day to/from that.
                val picker = rememberDatePickerState(
                    initialSelectedDateMillis = saved?.let {
                        LocalDate.ofEpochDay(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                    },
                )
                var title by remember { mutableStateOf(CountdownWidget.title(app, id)) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppTheme.colors.background)
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("Countdown", style = AppTheme.typography.section, color = AppTheme.colors.textPrimary)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(MAX_TITLE_LENGTH) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("What are you counting to?") },
                    )
                    DatePicker(state = picker, showModeToggle = false)
                    PrimaryActionButton(
                        text = "Save",
                        enabled = picker.selectedDateMillis != null,
                        onClick = {
                            val millis = picker.selectedDateMillis ?: return@PrimaryActionButton
                            val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                            CountdownWidget.save(app, id, day, title)
                            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                            launchWidgetWork("CountdownEdit") {
                                AppWidgetManager.getInstance(app).updateAppWidget(id, CountdownWidget.build(app, id))
                            }
                            finish()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 30
    }
}
