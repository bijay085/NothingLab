package com.phoenix.nothingwidget.widgets.utility

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.data.ThemePreferences
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.NothingWidgetTheme
import kotlin.random.Random

// ----------------------------------------------------------------- Counter

object CounterWidget : SimpleWidget {
    const val ACTION_INCREMENT = "com.phoenix.nothingwidget.widgets.utility.COUNTER_INCREMENT"
    const val ACTION_DECREMENT = "com.phoenix.nothingwidget.widgets.utility.COUNTER_DECREMENT"
    const val ACTION_RESET = "com.phoenix.nothingwidget.widgets.utility.COUNTER_RESET"

    fun change(context: Context, id: Int, delta: Int?) {
        SimpleWidgetReceiver.state(context).edit {
            val current = SimpleWidgetReceiver.state(context).getInt("counter_$id", 0)
            putInt("counter_$id", if (delta == null) 0 else (current + delta).coerceAtLeast(0))
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_counter).apply {
            setTextViewText(R.id.counter_value, SimpleWidgetReceiver.state(context).getInt("counter_$appWidgetId", 0).toString())
            fun tap(action: String) =
                SimpleWidgetReceiver.actionIntent(context, CounterReceiver::class.java, action, appWidgetId)
            setOnClickPendingIntent(R.id.counter_value, tap(ACTION_INCREMENT))
            setOnClickPendingIntent(R.id.counter_minus, tap(ACTION_DECREMENT))
            setOnClickPendingIntent(R.id.counter_reset, tap(ACTION_RESET))
        }
}

class CounterReceiver : SimpleWidgetReceiver() {
    override val widget = CounterWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        when (intent.action) {
            CounterWidget.ACTION_INCREMENT -> CounterWidget.change(context, appWidgetId, 1)
            CounterWidget.ACTION_DECREMENT -> CounterWidget.change(context, appWidgetId, -1)
            CounterWidget.ACTION_RESET -> CounterWidget.change(context, appWidgetId, null)
            else -> return false
        }
        updateOne(context, appWidgetId)
        return true
    }
}

// ------------------------------------------------------------- Dice & coin

object DiceWidget : SimpleWidget {
    const val ACTION_ROLL = "com.phoenix.nothingwidget.widgets.utility.DICE_ROLL"
    const val ACTION_FLIP = "com.phoenix.nothingwidget.widgets.utility.COIN_FLIP"

    private fun lastDice(context: Context, id: Int) = SimpleWidgetReceiver.state(context).getInt("dice_$id", 1)
    private fun lastHeads(context: Context, id: Int) = SimpleWidgetReceiver.state(context).getBoolean("coin_$id", true)

    fun roll(context: Context, id: Int) {
        SimpleWidgetReceiver.state(context).edit { putInt("dice_$id", Random.nextInt(1, 7)) }
    }

    fun flip(context: Context, id: Int) {
        SimpleWidgetReceiver.state(context).edit { putBoolean("coin_$id", Random.nextBoolean()) }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews =
        build(context, appWidgetId, lastDice(context, appWidgetId), lastHeads(context, appWidgetId))

    /** [dice] / [heads] are passed explicitly so the roll animation can show in-between frames. */
    fun build(context: Context, appWidgetId: Int, dice: Int, heads: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_dice).apply {
            setTextViewText(R.id.dice_value, dice.toString())
            setTextViewText(R.id.coin_value, if (heads) "HEADS" else "TAILS")
            setOnClickPendingIntent(
                R.id.dice_box,
                SimpleWidgetReceiver.actionIntent(context, DiceReceiver::class.java, ACTION_ROLL, appWidgetId),
            )
            setOnClickPendingIntent(
                R.id.coin_box,
                SimpleWidgetReceiver.actionIntent(context, DiceReceiver::class.java, ACTION_FLIP, appWidgetId),
            )
        }
}

class DiceReceiver : SimpleWidgetReceiver() {
    override val widget = DiceWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val isDice = when (intent.action) {
            DiceWidget.ACTION_ROLL -> true
            DiceWidget.ACTION_FLIP -> false
            else -> return false
        }
        val manager = AppWidgetManager.getInstance(context)
        val state = state(context)
        val dice = state.getInt("dice_$appWidgetId", 1)
        val heads = state.getBoolean("coin_$appWidgetId", true)
        // A short shuffle animation, then the real (stored) result. Runs on the widget thread.
        runWidgetWork("DiceReceiver") {
            repeat(5) {
                val d = if (isDice) Random.nextInt(1, 7) else dice
                val h = if (isDice) heads else Random.nextBoolean()
                manager.updateAppWidget(appWidgetId, DiceWidget.build(context, appWidgetId, d, h))
                SystemClock.sleep(70)
            }
            if (isDice) DiceWidget.roll(context, appWidgetId) else DiceWidget.flip(context, appWidgetId)
            manager.updateAppWidget(appWidgetId, DiceWidget.build(context, appWidgetId))
        }
        return true
    }
}

// -------------------------------------------------------------- Quick note

object NoteWidget : SimpleWidget {
    fun read(context: Context, id: Int): String = SimpleWidgetReceiver.state(context).getString("note_$id", "").orEmpty()

    fun save(context: Context, id: Int, text: String) {
        SimpleWidgetReceiver.state(context).edit { putString("note_$id", text.trim()) }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val note = read(context, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_note).apply {
            setTextViewText(R.id.note_text, note.ifEmpty { "Tap to write a note" })
            setTextColor(R.id.note_text, if (note.isEmpty()) 0xFF777777.toInt() else 0xFFFFFFFF.toInt())
            val edit = PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, NoteEditActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            setOnClickPendingIntent(R.id.widget_note_root, edit)
        }
    }
}

class NoteReceiver : SimpleWidgetReceiver() {
    override val widget = NoteWidget
}

/** Edit screen; also the widget's configure screen, so adding the widget asks for the note. */
class NoteEditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        val app = applicationContext
        setContent {
            val context = LocalContext.current
            val themeMode by remember { ThemePreferences.themeModeFlow(context) }
                .collectAsState(initial = ThemePreferences.initialThemeMode(context))
            NothingWidgetTheme(themeMode = themeMode) {
                var text by remember { mutableStateOf(NoteWidget.read(app, id)) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppTheme.colors.background)
                        .statusBarsPadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("Quick note", style = AppTheme.typography.section, color = AppTheme.colors.textPrimary)
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(MAX_NOTE_LENGTH) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                        placeholder = { Text("What should this widget say?") },
                    )
                    PrimaryActionButton(
                        text = "Save",
                        onClick = {
                            NoteWidget.save(app, id, text)
                            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                            launchWidgetWork("NoteEdit") {
                                AppWidgetManager.getInstance(app).updateAppWidget(id, NoteWidget.build(app, id))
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
        const val MAX_NOTE_LENGTH = 200
    }
}
