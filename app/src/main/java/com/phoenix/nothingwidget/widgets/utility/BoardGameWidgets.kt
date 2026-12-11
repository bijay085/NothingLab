package com.phoenix.nothingwidget.widgets.utility

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import kotlin.random.Random

private const val BOARD_WIN = 0xFF7ADBA8.toInt()
private const val BOARD_TEXT = 0xFFFFFFFF.toInt()
private const val BOARD_MUTED = 0xFFA5A5A5.toInt()
private const val BOARD_EMPTY = 0xFF2A2A2A.toInt()

// ---------------------------------------------------------------- Connect 4

/** You are white and drop first; the phone is red. 7 columns, 6 rows, the board is a 42-char string (top row first). */
object Connect4Widget : SimpleWidget {
    const val ACTION_COLUMN = "com.phoenix.nothingwidget.widgets.utility.C4_COL_"
    const val ACTION_NEW = "com.phoenix.nothingwidget.widgets.utility.C4_NEW"
    private const val ROWS = 6
    private const val COLS = 7
    private val EMPTY = "-".repeat(ROWS * COLS)

    private val CELLS = intArrayOf(
        R.id.c4_0, R.id.c4_1, R.id.c4_2, R.id.c4_3, R.id.c4_4, R.id.c4_5, R.id.c4_6,
        R.id.c4_7, R.id.c4_8, R.id.c4_9, R.id.c4_10, R.id.c4_11, R.id.c4_12, R.id.c4_13,
        R.id.c4_14, R.id.c4_15, R.id.c4_16, R.id.c4_17, R.id.c4_18, R.id.c4_19, R.id.c4_20,
        R.id.c4_21, R.id.c4_22, R.id.c4_23, R.id.c4_24, R.id.c4_25, R.id.c4_26, R.id.c4_27,
        R.id.c4_28, R.id.c4_29, R.id.c4_30, R.id.c4_31, R.id.c4_32, R.id.c4_33, R.id.c4_34,
        R.id.c4_35, R.id.c4_36, R.id.c4_37, R.id.c4_38, R.id.c4_39, R.id.c4_40, R.id.c4_41,
    )

    private fun winner(board: String): Char? {
        val directions = arrayOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, -1))
        for (r in 0 until ROWS) for (c in 0 until COLS) {
            val mark = board[r * COLS + c]
            if (mark == '-') continue
            for (d in directions) {
                var run = 1
                while (run < 4) {
                    val rr = r + d[0] * run
                    val cc = c + d[1] * run
                    if (rr !in 0 until ROWS || cc !in 0 until COLS || board[rr * COLS + cc] != mark) break
                    run++
                }
                if (run == 4) return mark
            }
        }
        return null
    }

    /** The board with [mark] dropped into [col], or null when the column is full. */
    private fun drop(board: String, col: Int, mark: Char): String? {
        for (r in ROWS - 1 downTo 0) {
            val i = r * COLS + col
            if (board[i] == '-') return board.replaceRange(i, i + 1, mark.toString())
        }
        return null
    }

    private fun isFull(board: String) = '-' !in board.take(COLS)

    private fun wins(board: String, col: Int, mark: Char) = drop(board, col, mark)?.let { winner(it) == mark } == true

    /** Phone move: win if it can, block if it must, avoid handing you a win, else mostly centre-first. Beatable on purpose. */
    private fun phoneMove(board: String): Int {
        val open = (0 until COLS).filter { board[it] == '-' }
        open.firstOrNull { wins(board, it, 'O') }?.let { return it }
        open.firstOrNull { wins(board, it, 'X') }?.let { return it }
        val safe = open.filter { col ->
            val after = drop(board, col, 'O') ?: return@filter false
            (0 until COLS).none { wins(after, it, 'X') }
        }
        val pool = safe.ifEmpty { open }
        if (Random.nextInt(4) == 0) return pool.random()
        return intArrayOf(3, 2, 4, 1, 5, 0, 6).first { it in pool }
    }

    private fun board(context: Context, id: Int): String =
        SimpleWidgetReceiver.state(context).getString("c4_board_$id", EMPTY).orEmpty().ifEmpty { EMPTY }

    fun newGame(context: Context, id: Int) {
        SimpleWidgetReceiver.state(context).edit { putString("c4_board_$id", EMPTY) }
    }

    /** A tap on a finished game only starts a new one; otherwise drop a disc, then the phone answers. */
    fun play(context: Context, id: Int, col: Int) {
        val prefs = SimpleWidgetReceiver.state(context)
        var board = board(context, id)
        if (winner(board) != null || isFull(board)) {
            newGame(context, id)
            return
        }
        if (col !in 0 until COLS) return
        var wins = prefs.getInt("c4_w_$id", 0)
        var losses = prefs.getInt("c4_l_$id", 0)
        var draws = prefs.getInt("c4_d_$id", 0)
        board = drop(board, col, 'X') ?: return
        if (winner(board) == 'X') {
            wins++
        } else if (isFull(board)) {
            draws++
        } else {
            board = drop(board, phoneMove(board), 'O') ?: board
            if (winner(board) == 'O') losses++ else if (isFull(board)) draws++
        }
        prefs.edit {
            putString("c4_board_$id", board)
            putInt("c4_w_$id", wins)
            putInt("c4_l_$id", losses)
            putInt("c4_d_$id", draws)
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val prefs = SimpleWidgetReceiver.state(context)
        val board = board(context, appWidgetId)
        val won = winner(board)
        fun tap(action: String) =
            SimpleWidgetReceiver.actionIntent(context, Connect4Receiver::class.java, action, appWidgetId)
        val columnTaps = Array(COLS) { tap(ACTION_COLUMN + it) }
        return RemoteViews(context.packageName, R.layout.widget_connect4).apply {
            setTextViewText(
                R.id.c4_status,
                when {
                    won == 'X' -> "YOU WIN · TAP TO REPLAY"
                    won == 'O' -> "PHONE WINS · TAP TO REPLAY"
                    isFull(board) -> "DRAW · TAP TO REPLAY"
                    else -> "YOUR TURN · TAP A COLUMN"
                },
            )
            setTextColor(R.id.c4_status, if (won == 'X') BOARD_WIN else if (won == 'O') COLOR_ACCENT else BOARD_MUTED)
            setTextViewText(
                R.id.c4_score,
                "YOU ${prefs.getInt("c4_w_$appWidgetId", 0)} · PHONE ${prefs.getInt("c4_l_$appWidgetId", 0)} · DRAW ${prefs.getInt("c4_d_$appWidgetId", 0)}",
            )
            for (i in CELLS.indices) {
                setTextColor(
                    CELLS[i],
                    when (board[i]) {
                        'X' -> BOARD_TEXT
                        'O' -> COLOR_ACCENT
                        else -> BOARD_EMPTY
                    },
                )
                setOnClickPendingIntent(CELLS[i], columnTaps[i % COLS])
            }
            setOnClickPendingIntent(R.id.c4_status, tap(ACTION_NEW))
        }
    }
}

class Connect4Receiver : SimpleWidgetReceiver() {
    override val widget = Connect4Widget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val action = intent.action ?: return false
        val col = if (action.startsWith(Connect4Widget.ACTION_COLUMN)) {
            action.removePrefix(Connect4Widget.ACTION_COLUMN).toIntOrNull() ?: return false
        } else {
            null
        }
        if (col == null && action != Connect4Widget.ACTION_NEW) return false
        val app = context.applicationContext
        runWidgetWork("Connect4Receiver") {
            if (col == null) Connect4Widget.newGame(app, appWidgetId) else Connect4Widget.play(app, appWidgetId, col)
            AppWidgetManager.getInstance(app).updateAppWidget(appWidgetId, Connect4Widget.build(app, appWidgetId))
        }
        return true
    }
}

// ------------------------------------------------------------ Memory pairs

/**
 * 12 cards, 6 pairs. Per widget: the layout (letters A-F, shuffled) and the card states
 * ('0' hidden, '1' face up, '2' matched). Two face-up cards that don't match stay visible
 * until the next tap, which hides them again.
 */
object MemoryWidget : SimpleWidget {
    const val ACTION_CARD = "com.phoenix.nothingwidget.widgets.utility.MEM_CARD_"
    const val ACTION_NEW = "com.phoenix.nothingwidget.widgets.utility.MEM_NEW"
    private const val CARD_COUNT = 12
    private const val HIDDEN_ALL = "000000000000"
    private val SYMBOLS = arrayOf("●", "▲", "■", "★", "♥", "♦")

    private val CARDS = intArrayOf(
        R.id.mem_0, R.id.mem_1, R.id.mem_2, R.id.mem_3,
        R.id.mem_4, R.id.mem_5, R.id.mem_6, R.id.mem_7,
        R.id.mem_8, R.id.mem_9, R.id.mem_10, R.id.mem_11,
    )

    private fun layout(context: Context, id: Int): String? =
        SimpleWidgetReceiver.state(context).getString("mem_layout_$id", null)?.takeIf { it.length == CARD_COUNT }

    private fun cardStates(context: Context, id: Int): String =
        SimpleWidgetReceiver.state(context).getString("mem_state_$id", HIDDEN_ALL)
            ?.takeIf { it.length == CARD_COUNT } ?: HIDDEN_ALL

    fun newGame(context: Context, id: Int) {
        SimpleWidgetReceiver.state(context).edit {
            putString("mem_layout_$id", "AABBCCDDEEFF".toList().shuffled().joinToString(""))
            putString("mem_state_$id", HIDDEN_ALL)
            putInt("mem_moves_$id", 0)
        }
    }

    fun play(context: Context, id: Int, card: Int) {
        val prefs = SimpleWidgetReceiver.state(context)
        val layout = layout(context, id)
        var states = cardStates(context, id)
        if (layout == null || states.all { it == '2' }) {
            newGame(context, id)
            return
        }
        // Two face-up cards that did not match: hide them before handling this tap.
        if (states.count { it == '1' } == 2) states = states.replace('1', '0')
        if (card !in 0 until CARD_COUNT || states[card] != '0') {
            prefs.edit { putString("mem_state_$id", states) }
            return
        }
        val firstUp = states.indexOf('1')
        states = states.replaceRange(card, card + 1, "1")
        var moves = prefs.getInt("mem_moves_$id", 0)
        var best = prefs.getInt("mem_best_$id", 0)
        if (firstUp >= 0) {
            moves++
            if (layout[firstUp] == layout[card]) {
                states = states.replaceRange(firstUp, firstUp + 1, "2").replaceRange(card, card + 1, "2")
                if (states.all { it == '2' } && (best == 0 || moves < best)) best = moves
            }
        }
        prefs.edit {
            putString("mem_state_$id", states)
            putInt("mem_moves_$id", moves)
            putInt("mem_best_$id", best)
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val prefs = SimpleWidgetReceiver.state(context)
        val layout = layout(context, appWidgetId)
        val states = if (layout == null) HIDDEN_ALL else cardStates(context, appWidgetId)
        val moves = prefs.getInt("mem_moves_$appWidgetId", 0)
        val best = prefs.getInt("mem_best_$appWidgetId", 0)
        val done = layout != null && states.all { it == '2' }
        fun tap(action: String) =
            SimpleWidgetReceiver.actionIntent(context, MemoryReceiver::class.java, action, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_memory).apply {
            setTextViewText(
                R.id.mem_status,
                when {
                    done -> "DONE IN $moves MOVES · TAP TO REPLAY"
                    states.count { it == '1' } == 2 -> "NO MATCH · TAP TO CONTINUE"
                    else -> "FIND THE PAIRS"
                },
            )
            setTextColor(R.id.mem_status, if (done) BOARD_WIN else BOARD_MUTED)
            setTextViewText(R.id.mem_score, "MOVES $moves · BEST ${if (best == 0) "-" else best.toString()}")
            for (i in CARDS.indices) {
                val up = layout != null && states[i] != '0'
                setTextViewText(CARDS[i], if (up) SYMBOLS[layout!![i] - 'A'] else "?")
                setTextColor(CARDS[i], if (states[i] == '2') BOARD_WIN else if (up) BOARD_TEXT else 0xFF6E6E6E.toInt())
                setOnClickPendingIntent(CARDS[i], tap(ACTION_CARD + i))
            }
            setOnClickPendingIntent(R.id.mem_status, tap(ACTION_NEW))
        }
    }
}

class MemoryReceiver : SimpleWidgetReceiver() {
    override val widget = MemoryWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val action = intent.action ?: return false
        val card = if (action.startsWith(MemoryWidget.ACTION_CARD)) {
            action.removePrefix(MemoryWidget.ACTION_CARD).toIntOrNull() ?: return false
        } else {
            null
        }
        if (card == null && action != MemoryWidget.ACTION_NEW) return false
        val app = context.applicationContext
        runWidgetWork("MemoryReceiver") {
            if (card == null) MemoryWidget.newGame(app, appWidgetId) else MemoryWidget.play(app, appWidgetId, card)
            AppWidgetManager.getInstance(app).updateAppWidget(appWidgetId, MemoryWidget.build(app, appWidgetId))
        }
        return true
    }
}
