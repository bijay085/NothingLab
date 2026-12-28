package com.phoenix.nothingwidget.widgets.utility

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import kotlin.random.Random

private const val COLOR_WIN = 0xFF7ADBA8.toInt()
private const val COLOR_TEXT = 0xFFFFFFFF.toInt()
private const val COLOR_MUTED = 0xFFA5A5A5.toInt()

// ------------------------------------------------------------- Tic-Tac-Toe

/** You are X and move first; the phone plays O. State per widget: the board, wins, losses, draws. */
object TicTacToeWidget : SimpleWidget {
    const val ACTION_CELL = "com.phoenix.nothingwidget.widgets.utility.TTT_CELL_"
    const val ACTION_NEW = "com.phoenix.nothingwidget.widgets.utility.TTT_NEW"
    private const val EMPTY = "---------"

    private val LINES = arrayOf(
        intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
        intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
        intArrayOf(0, 4, 8), intArrayOf(2, 4, 6),
    )
    private val CELLS = intArrayOf(
        R.id.ttt_c0, R.id.ttt_c1, R.id.ttt_c2,
        R.id.ttt_c3, R.id.ttt_c4, R.id.ttt_c5,
        R.id.ttt_c6, R.id.ttt_c7, R.id.ttt_c8,
    )

    private fun winner(board: String): Char? {
        for (line in LINES) {
            val mark = board[line[0]]
            if (mark != '-' && mark == board[line[1]] && mark == board[line[2]]) return mark
        }
        return null
    }

    private fun isFull(board: String) = '-' !in board

    /** Phone move: win if it can, block if it must, then centre, a corner, anything. Beatable on purpose. */
    private fun phoneMove(board: String): Int {
        val empty = board.indices.filter { board[it] == '-' }
        fun completing(mark: Char) = empty.firstOrNull { cell ->
            LINES.any { line -> cell in line && line.filter { it != cell }.all { board[it] == mark } }
        }
        completing('O')?.let { return it }
        completing('X')?.let { return it }
        if (4 in empty) return 4
        empty.filter { it in intArrayOf(0, 2, 6, 8) }.takeIf { it.isNotEmpty() }?.let { return it.random() }
        return empty.random()
    }

    private fun board(context: Context, id: Int): String =
        SimpleWidgetReceiver.state(context).getString("ttt_board_$id", EMPTY).orEmpty().ifEmpty { EMPTY }

    fun newGame(context: Context, id: Int) {
        SimpleWidgetReceiver.state(context).edit { putString("ttt_board_$id", EMPTY) }
    }

    /** A tap on a finished game only starts a new one; otherwise place X, then the phone answers with O. */
    fun play(context: Context, id: Int, cell: Int) {
        val prefs = SimpleWidgetReceiver.state(context)
        var board = board(context, id)
        if (winner(board) != null || isFull(board)) {
            newGame(context, id)
            return
        }
        if (cell !in 0..8 || board[cell] != '-') return
        var wins = prefs.getInt("ttt_w_$id", 0)
        var losses = prefs.getInt("ttt_l_$id", 0)
        var draws = prefs.getInt("ttt_d_$id", 0)
        board = board.replaceRange(cell, cell + 1, "X")
        if (winner(board) == 'X') {
            wins++
        } else if (isFull(board)) {
            draws++
        } else {
            val reply = phoneMove(board)
            board = board.replaceRange(reply, reply + 1, "O")
            if (winner(board) == 'O') losses++ else if (isFull(board)) draws++
        }
        prefs.edit {
            putString("ttt_board_$id", board)
            putInt("ttt_w_$id", wins)
            putInt("ttt_l_$id", losses)
            putInt("ttt_d_$id", draws)
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val prefs = SimpleWidgetReceiver.state(context)
        val board = board(context, appWidgetId)
        val won = winner(board)
        fun tap(action: String) =
            SimpleWidgetReceiver.actionIntent(context, TicTacToeReceiver::class.java, action, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_tictactoe).apply {
            setTextViewText(
                R.id.ttt_status,
                when {
                    won == 'X' -> "You win · tap to replay"
                    won == 'O' -> "Phone wins · tap to replay"
                    isFull(board) -> "Draw · tap to replay"
                    else -> "Your turn · you are X"
                },
            )
            setTextColor(R.id.ttt_status, if (won == 'X') COLOR_WIN else if (won == 'O') COLOR_ACCENT else COLOR_MUTED)
            setTextViewText(
                R.id.ttt_score,
                "You ${prefs.getInt("ttt_w_$appWidgetId", 0)} · phone ${prefs.getInt("ttt_l_$appWidgetId", 0)} · draw ${prefs.getInt("ttt_d_$appWidgetId", 0)}",
            )
            for (i in 0..8) {
                val mark = board[i]
                setTextViewText(CELLS[i], if (mark == '-') "" else mark.toString())
                setTextColor(CELLS[i], if (mark == 'O') COLOR_ACCENT else COLOR_TEXT)
                setOnClickPendingIntent(CELLS[i], tap(ACTION_CELL + i))
            }
            setOnClickPendingIntent(R.id.ttt_status, tap(ACTION_NEW))
        }
    }
}

class TicTacToeReceiver : SimpleWidgetReceiver() {
    override val widget = TicTacToeWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val action = intent.action ?: return false
        val cell = if (action.startsWith(TicTacToeWidget.ACTION_CELL)) {
            action.removePrefix(TicTacToeWidget.ACTION_CELL).toIntOrNull() ?: return false
        } else {
            null
        }
        if (cell == null && action != TicTacToeWidget.ACTION_NEW) return false
        val app = context.applicationContext
        runWidgetWork("TicTacToeReceiver") {
            if (cell == null) TicTacToeWidget.newGame(app, appWidgetId) else TicTacToeWidget.play(app, appWidgetId, cell)
            AppWidgetManager.getInstance(app).updateAppWidget(appWidgetId, TicTacToeWidget.build(app, appWidgetId))
        }
        return true
    }
}

// ---------------------------------------------------- Rock Paper Scissors

object RpsWidget : SimpleWidget {
    const val ACTION_PLAY = "com.phoenix.nothingwidget.widgets.utility.RPS_PLAY_"
    private val NAMES = arrayOf("Rock", "Paper", "Scissors")

    /** [pick]: 0 rock, 1 paper, 2 scissors. Outcome: 0 draw, 1 you win, 2 you lose. */
    fun play(context: Context, id: Int, pick: Int) {
        if (pick !in 0..2) return
        val prefs = SimpleWidgetReceiver.state(context)
        val phone = Random.nextInt(3)
        val outcome = (pick - phone + 3) % 3
        var streak = prefs.getInt("rps_streak_$id", 0)
        var best = prefs.getInt("rps_best_$id", 0)
        when (outcome) {
            1 -> {
                streak++
                best = maxOf(best, streak)
            }
            2 -> streak = 0
        }
        prefs.edit {
            putInt("rps_streak_$id", streak)
            putInt("rps_best_$id", best)
            putString("rps_last_$id", "${NAMES[pick]} vs ${NAMES[phone]}|$outcome")
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val prefs = SimpleWidgetReceiver.state(context)
        val last = prefs.getString("rps_last_$appWidgetId", null)?.split('|')
        val outcome = last?.getOrNull(1)?.toIntOrNull()
        fun tap(pick: Int) =
            SimpleWidgetReceiver.actionIntent(context, RpsReceiver::class.java, ACTION_PLAY + pick, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_rps).apply {
            setTextViewText(
                R.id.rps_result,
                when (outcome) {
                    1 -> "You win"
                    2 -> "You lose"
                    0 -> "Draw"
                    else -> "Pick one"
                },
            )
            setTextColor(R.id.rps_result, when (outcome) { 1 -> COLOR_WIN; 2 -> COLOR_ACCENT; else -> COLOR_TEXT })
            setTextViewText(R.id.rps_detail, last?.firstOrNull().orEmpty())
            setTextViewText(
                R.id.rps_streak,
                "Streak ${prefs.getInt("rps_streak_$appWidgetId", 0)} · best ${prefs.getInt("rps_best_$appWidgetId", 0)}",
            )
            setOnClickPendingIntent(R.id.rps_rock, tap(0))
            setOnClickPendingIntent(R.id.rps_paper, tap(1))
            setOnClickPendingIntent(R.id.rps_scissors, tap(2))
        }
    }
}

class RpsReceiver : SimpleWidgetReceiver() {
    override val widget = RpsWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val action = intent.action ?: return false
        if (!action.startsWith(RpsWidget.ACTION_PLAY)) return false
        val pick = action.removePrefix(RpsWidget.ACTION_PLAY).toIntOrNull() ?: return false
        val app = context.applicationContext
        runWidgetWork("RpsReceiver") {
            RpsWidget.play(app, appWidgetId, pick)
            AppWidgetManager.getInstance(app).updateAppWidget(appWidgetId, RpsWidget.build(app, appWidgetId))
        }
        return true
    }
}

// -------------------------------------------------------- Higher or Lower

/** A card from 2 to Ace is shown; guess whether the next one is higher or lower. Same rank keeps the streak. */
object HiLoWidget : SimpleWidget {
    const val ACTION_HIGHER = "com.phoenix.nothingwidget.widgets.utility.HILO_HIGHER"
    const val ACTION_LOWER = "com.phoenix.nothingwidget.widgets.utility.HILO_LOWER"

    private fun label(rank: Int) = when (rank) {
        11 -> "J"
        12 -> "Q"
        13 -> "K"
        14 -> "A"
        else -> rank.toString()
    }

    fun guess(context: Context, id: Int, higher: Boolean) {
        val prefs = SimpleWidgetReceiver.state(context)
        val current = prefs.getInt("hilo_card_$id", 8)
        val next = Random.nextInt(2, 15)
        var streak = prefs.getInt("hilo_streak_$id", 0)
        var best = prefs.getInt("hilo_best_$id", 0)
        val verdict = when {
            next == current -> "Same"
            (next > current) == higher -> {
                streak++
                best = maxOf(best, streak)
                "Right"
            }
            else -> {
                streak = 0
                "Wrong"
            }
        }
        prefs.edit {
            putInt("hilo_card_$id", next)
            putInt("hilo_streak_$id", streak)
            putInt("hilo_best_$id", best)
            putString("hilo_msg_$id", "${label(current)} → ${label(next)} · $verdict")
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val prefs = SimpleWidgetReceiver.state(context)
        val message = prefs.getString("hilo_msg_$appWidgetId", null)
        fun tap(action: String) =
            SimpleWidgetReceiver.actionIntent(context, HiLoReceiver::class.java, action, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_hilo).apply {
            setTextViewText(R.id.hilo_msg, message ?: "Higher or lower?")
            setTextColor(
                R.id.hilo_msg,
                when {
                    message == null -> COLOR_MUTED
                    message.endsWith("Right", ignoreCase = true) -> COLOR_WIN
                    message.endsWith("Wrong", ignoreCase = true) -> COLOR_ACCENT
                    else -> COLOR_MUTED
                },
            )
            setTextViewText(R.id.hilo_card, label(prefs.getInt("hilo_card_$appWidgetId", 8)))
            setTextViewText(
                R.id.hilo_streak,
                "Streak ${prefs.getInt("hilo_streak_$appWidgetId", 0)} · best ${prefs.getInt("hilo_best_$appWidgetId", 0)}",
            )
            setOnClickPendingIntent(R.id.hilo_higher, tap(ACTION_HIGHER))
            setOnClickPendingIntent(R.id.hilo_lower, tap(ACTION_LOWER))
        }
    }
}

class HiLoReceiver : SimpleWidgetReceiver() {
    override val widget = HiLoWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val higher = when (intent.action) {
            HiLoWidget.ACTION_HIGHER -> true
            HiLoWidget.ACTION_LOWER -> false
            else -> return false
        }
        val app = context.applicationContext
        runWidgetWork("HiLoReceiver") {
            HiLoWidget.guess(app, appWidgetId, higher)
            AppWidgetManager.getInstance(app).updateAppWidget(appWidgetId, HiLoWidget.build(app, appWidgetId))
        }
        return true
    }
}
