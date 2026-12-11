package com.phoenix.nothingwidget.widgets.utility

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.random.Random

private const val PUZZLE_MUTED = 0xFFA5A5A5.toInt()
private const val PUZZLE_GOOD = 0xFF7ADBA8.toInt()

/** Direction order shared by both widgets: 0 left, 1 up, 2 down, 3 right. */
private const val LEFT = 0
private const val UP = 1
private const val DOWN = 2
private const val RIGHT = 3

/** The opposite of each direction, indexed by direction. */
private val OPPOSITE = intArrayOf(RIGHT, DOWN, UP, LEFT)

// -------------------------------------------------------------------- 2048

/** 4x4 board kept as 16 hex digits: 0 = empty, n = the tile 2^n. Each arrow slides and merges, then a new tile appears. */
object Game2048Widget : SimpleWidget {
    const val ACTION_MOVE = "com.phoenix.nothingwidget.widgets.utility.G48_MOVE_"
    const val ACTION_NEW = "com.phoenix.nothingwidget.widgets.utility.G48_NEW"
    private const val SIZE = 4
    private const val TARGET_EXP = 11

    private val CELLS = intArrayOf(
        R.id.g48_0, R.id.g48_1, R.id.g48_2, R.id.g48_3,
        R.id.g48_4, R.id.g48_5, R.id.g48_6, R.id.g48_7,
        R.id.g48_8, R.id.g48_9, R.id.g48_10, R.id.g48_11,
        R.id.g48_12, R.id.g48_13, R.id.g48_14, R.id.g48_15,
    )
    private val ARROWS = intArrayOf(R.id.g48_left, R.id.g48_up, R.id.g48_down, R.id.g48_right)

    /** Tile colour by exponent: small tiles grey, then warming up to red. */
    private val TILE_COLORS = intArrayOf(
        0xFFD7D7D7.toInt(), 0xFFD7D7D7.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFE08A.toInt(),
        0xFFFFC067.toInt(), 0xFFFFA04D.toInt(), 0xFFFF8040.toInt(), 0xFFFF6040.toInt(),
        0xFFFF4A44.toInt(), 0xFFFF3038.toInt(), 0xFF7ADBA8.toInt(), 0xFF7ADBA8.toInt(),
    )

    private fun load(context: Context, id: Int): IntArray {
        val saved = SimpleWidgetReceiver.state(context).getString("g48_board_$id", null)
        if (saved != null && saved.length == SIZE * SIZE) {
            return IntArray(SIZE * SIZE) { saved[it].digitToIntOrNull(16) ?: 0 }
        }
        return newBoard()
    }

    private fun newBoard(): IntArray = IntArray(SIZE * SIZE).also { spawn(it); spawn(it) }

    private fun save(context: Context, id: Int, board: IntArray, score: Int) {
        val prefs = SimpleWidgetReceiver.state(context)
        prefs.edit {
            putString("g48_board_$id", board.joinToString("") { it.toString(16) })
            putInt("g48_score_$id", score)
            putInt("g48_best_$id", maxOf(score, prefs.getInt("g48_best_$id", 0)))
        }
    }

    private fun spawn(board: IntArray) {
        val empty = board.indices.filter { board[it] == 0 }
        if (empty.isNotEmpty()) board[empty.random()] = if (Random.nextInt(10) == 0) 2 else 1
    }

    private fun lineIndices(dir: Int, n: Int) = when (dir) {
        LEFT -> IntArray(SIZE) { n * SIZE + it }
        UP -> IntArray(SIZE) { it * SIZE + n }
        DOWN -> IntArray(SIZE) { (SIZE - 1 - it) * SIZE + n }
        else -> IntArray(SIZE) { n * SIZE + SIZE - 1 - it }
    }

    /** Slides and merges toward [dir]; returns the points gained, or -1 when nothing moved. */
    private fun slide(board: IntArray, dir: Int): Int {
        var gained = 0
        var moved = false
        for (n in 0 until SIZE) {
            val idx = lineIndices(dir, n)
            val tiles = idx.map { board[it] }.filter { it != 0 }
            val merged = ArrayList<Int>()
            var i = 0
            while (i < tiles.size) {
                if (i + 1 < tiles.size && tiles[i] == tiles[i + 1]) {
                    merged.add(tiles[i] + 1)
                    gained += 1 shl (tiles[i] + 1)
                    i += 2
                } else {
                    merged.add(tiles[i])
                    i++
                }
            }
            for (k in idx.indices) {
                val value = merged.getOrElse(k) { 0 }
                if (board[idx[k]] != value) moved = true
                board[idx[k]] = value
            }
        }
        return if (moved) gained else -1
    }

    private fun isOver(board: IntArray): Boolean {
        if (board.any { it == 0 }) return false
        for (r in 0 until SIZE) for (c in 0 until SIZE) {
            val v = board[r * SIZE + c]
            if (c + 1 < SIZE && board[r * SIZE + c + 1] == v) return false
            if (r + 1 < SIZE && board[(r + 1) * SIZE + c] == v) return false
        }
        return true
    }

    @Synchronized
    fun newGame(context: Context, id: Int) = save(context, id, newBoard(), 0)

    @Synchronized
    fun move(context: Context, id: Int, dir: Int) {
        val board = load(context, id)
        if (isOver(board)) return
        val gained = slide(board, dir)
        if (gained < 0) return // a move that changes nothing doesn't spawn a tile
        spawn(board)
        save(context, id, board, SimpleWidgetReceiver.state(context).getInt("g48_score_$id", 0) + gained)
    }

    /** Everything that changes from move to move: the tiles, the texts and the replay tap. */
    private fun applyState(views: RemoteViews, context: Context, id: Int) {
        val prefs = SimpleWidgetReceiver.state(context)
        val board = load(context, id)
        if (!prefs.contains("g48_board_$id")) save(context, id, board, 0)
        val over = isOver(board)
        val reached = board.any { it >= TARGET_EXP }
        views.setTextViewText(
            R.id.g48_status,
            when {
                over -> "NO MOVES LEFT · TAP HERE TO REPLAY"
                reached -> "2048! KEEP GOING"
                else -> "REACH 2048"
            },
        )
        views.setTextColor(R.id.g48_status, if (over) COLOR_ACCENT else if (reached) PUZZLE_GOOD else PUZZLE_MUTED)
        views.setTextViewText(
            R.id.g48_score,
            "SCORE ${prefs.getInt("g48_score_$id", 0)} · BEST ${prefs.getInt("g48_best_$id", 0)}",
        )
        for (i in CELLS.indices) {
            val exp = board[i]
            views.setTextViewText(CELLS[i], if (exp == 0) "" else (1 shl exp).toString())
            views.setTextColor(CELLS[i], TILE_COLORS[exp.coerceAtMost(TILE_COLORS.lastIndex)])
        }
        views.setOnClickPendingIntent(
            R.id.g48_status,
            if (over) SimpleWidgetReceiver.actionIntent(context, Game2048Receiver::class.java, ACTION_NEW, id) else null,
        )
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_game2048).apply {
            applyState(this, context, appWidgetId)
            for (d in ARROWS.indices) {
                setOnClickPendingIntent(
                    ARROWS[d],
                    SimpleWidgetReceiver.actionIntent(context, Game2048Receiver::class.java, ACTION_MOVE + d, appWidgetId),
                )
            }
        }

    /**
     * Only what changed. A partial update edits the widget that is already on screen instead of
     * replacing it, so the move shows up faster and without the flicker of a full redraw.
     */
    fun partial(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_game2048).also { applyState(it, context, appWidgetId) }
}

class Game2048Receiver : SimpleWidgetReceiver() {
    override val widget = Game2048Widget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val action = intent.action ?: return false
        val dir = if (action.startsWith(Game2048Widget.ACTION_MOVE)) {
            action.removePrefix(Game2048Widget.ACTION_MOVE).toIntOrNull()?.takeIf { it in LEFT..RIGHT } ?: return false
        } else {
            null
        }
        if (dir == null && action != Game2048Widget.ACTION_NEW) return false
        val app = context.applicationContext
        runWidgetWork("Game2048Receiver") {
            if (dir == null) Game2048Widget.newGame(app, appWidgetId) else Game2048Widget.move(app, appWidgetId, dir)
            AppWidgetManager.getInstance(app).partiallyUpdateAppWidget(appWidgetId, Game2048Widget.partial(app, appWidgetId))
        }
        return true
    }
}

// ------------------------------------------------------------------- Snake

/**
 * 10x10 board; the snake is stored as comma-separated cell numbers (head first).
 *
 * A widget can't run a game loop by itself, so a tap on an arrow turns the snake and starts a short
 * run: it then keeps moving by itself for about 8 seconds, as long as the broadcast that the tap
 * started is allowed to live. Tapping any arrow (to turn or just to keep going) starts a fresh run, so
 * you steer by tapping. When a run ends without a tap, the snake waits for the next one.
 */
object SnakeWidget : SimpleWidget {
    const val ACTION_MOVE = "com.phoenix.nothingwidget.widgets.utility.SNAKE_MOVE_"
    const val ACTION_NEW = "com.phoenix.nothingwidget.widgets.utility.SNAKE_NEW"
    private const val N = 10
    private const val CELL_PX = 30
    private const val START_LENGTH = 3
    private const val STEP_MS = 380L
    private const val RUN_MS = 8_000L // well inside the ~10 s a broadcast may stay open

    private val ARROWS = intArrayOf(R.id.sn_left, R.id.sn_up, R.id.sn_down, R.id.sn_right)

    /** Newest run per widget; a run stops as soon as a newer tap has taken over. */
    private val runs = ConcurrentHashMap<Int, AtomicInteger>()

    private fun snake(context: Context, id: Int): List<Int> =
        SimpleWidgetReceiver.state(context).getString("sn_body_$id", null)
            ?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size >= 2 } ?: startSnake()

    private fun startSnake(): List<Int> = listOf(5 * N + 5, 5 * N + 4, 5 * N + 3)

    private fun randomFood(snake: List<Int>): Int? =
        (0 until N * N).filter { it !in snake }.randomOrNull()

    private fun isOver(context: Context, id: Int) =
        SimpleWidgetReceiver.state(context).getBoolean("sn_over_$id", false)

    @Synchronized
    fun newGame(context: Context, id: Int) {
        runs[id]?.incrementAndGet() // stop any run still going
        val body = startSnake()
        SimpleWidgetReceiver.state(context).edit {
            putString("sn_body_$id", body.joinToString(","))
            putInt("sn_food_$id", randomFood(body) ?: 0)
            putInt("sn_dir_$id", RIGHT)
            putBoolean("sn_over_$id", false)
        }
    }

    /** One step in the saved direction. */
    @Synchronized
    private fun step(context: Context, id: Int) {
        val prefs = SimpleWidgetReceiver.state(context)
        if (!prefs.contains("sn_body_$id")) newGame(context, id)
        if (isOver(context, id)) return
        val dir = prefs.getInt("sn_dir_$id", RIGHT)
        val body = snake(context, id)
        val food = prefs.getInt("sn_food_$id", -1)
        val head = body[0]
        var r = head / N
        var c = head % N
        when (dir) {
            LEFT -> c--
            RIGHT -> c++
            UP -> r--
            DOWN -> r++
        }
        if (r !in 0 until N || c !in 0 until N) {
            prefs.edit { putBoolean("sn_over_$id", true) }
            return
        }
        val next = r * N + c
        val eat = next == food
        val staying = if (eat) body else body.dropLast(1)
        if (next in staying) {
            prefs.edit { putBoolean("sn_over_$id", true) }
            return
        }
        val grown = listOf(next) + staying
        val newFood = if (eat) randomFood(grown) else food
        val score = grown.size - START_LENGTH
        prefs.edit {
            putString("sn_body_$id", grown.joinToString(","))
            putInt("sn_best_$id", maxOf(score, prefs.getInt("sn_best_$id", 0)))
            if (newFood == null) {
                putBoolean("sn_over_$id", true) // the board is full: you won
            } else {
                putInt("sn_food_$id", newFood)
            }
        }
    }

    /**
     * Turns the snake toward [dir] (a straight reversal is ignored) and keeps it moving until the
     * game ends, a newer tap takes over, or the run's time is up. Runs on its own thread, so the
     * shared widget thread stays free for other widgets; [pending] keeps the broadcast alive.
     */
    fun turnAndRun(context: Context, id: Int, dir: Int, pending: BroadcastReceiver.PendingResult?) {
        val app = context.applicationContext
        val prefs = SimpleWidgetReceiver.state(app)
        synchronized(this) {
            if (!prefs.contains("sn_body_$id")) newGame(app, id)
            if (!isOver(app, id) && dir != OPPOSITE[prefs.getInt("sn_dir_$id", RIGHT)]) {
                prefs.edit { putInt("sn_dir_$id", dir) }
            }
        }
        val counter = runs.getOrPut(id) { AtomicInteger() }
        val mine = counter.incrementAndGet()
        thread(name = "snake-run-$id", isDaemon = true) {
            try {
                val deadline = SystemClock.elapsedRealtime() + RUN_MS
                while (counter.get() == mine && !isOver(app, id)) {
                    step(app, id)
                    push(app, id, running = !isOver(app, id))
                    if (SystemClock.elapsedRealtime() + STEP_MS > deadline) break
                    Thread.sleep(STEP_MS)
                }
            } catch (_: InterruptedException) {
                // the process is going away; nothing to clean up
            } finally {
                if (counter.get() == mine) push(app, id, running = false) // run ended: show the waiting text
                pending?.finish()
            }
        }
    }

    private fun push(context: Context, id: Int, running: Boolean) {
        AppWidgetManager.getInstance(context).partiallyUpdateAppWidget(id, partial(context, id, running))
    }

    private fun draw(body: List<Int>, food: Int, over: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(N * CELL_PX, N * CELL_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = 0xFF1E1E1E.toInt()
        canvas.drawRect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), paint)
        paint.color = 0xFF2E2E2E.toInt()
        for (i in 0 until N * N) {
            canvas.drawCircle(
                (i % N + 0.5f) * CELL_PX,
                (i / N + 0.5f) * CELL_PX,
                1.8f,
                paint,
            )
        }
        for ((n, cell) in body.withIndex()) {
            paint.color = when {
                over -> 0xFF6E6E6E.toInt()
                n == 0 -> 0xFFFFFFFF.toInt()
                else -> 0xFFD7D7D7.toInt()
            }
            val x = (cell % N) * CELL_PX.toFloat()
            val y = (cell / N) * CELL_PX.toFloat()
            canvas.drawRoundRect(x + 2, y + 2, x + CELL_PX - 2, y + CELL_PX - 2, 6f, 6f, paint)
        }
        paint.color = COLOR_ACCENT
        canvas.drawCircle((food % N + 0.5f) * CELL_PX, (food / N + 0.5f) * CELL_PX, CELL_PX * 0.32f, paint)
        return bitmap
    }

    private fun applyState(views: RemoteViews, context: Context, id: Int, running: Boolean) {
        val prefs = SimpleWidgetReceiver.state(context)
        if (!prefs.contains("sn_body_$id")) newGame(context, id)
        val body = snake(context, id)
        val food = prefs.getInt("sn_food_$id", 0)
        val over = isOver(context, id)
        val score = body.size - START_LENGTH
        views.setImageViewBitmap(R.id.sn_board, draw(body, food, over))
        views.setTextViewText(
            R.id.sn_status,
            when {
                over -> "GAME OVER · TAP HERE TO REPLAY"
                running -> "MOVING · TAP AN ARROW TO TURN"
                score == 0 && body == startSnake() -> "TAP AN ARROW TO START"
                else -> "PAUSED · TAP AN ARROW TO KEEP GOING"
            },
        )
        views.setTextColor(R.id.sn_status, if (over) COLOR_ACCENT else PUZZLE_MUTED)
        views.setTextViewText(R.id.sn_score, "SCORE $score · BEST ${prefs.getInt("sn_best_$id", 0)}")
        views.setOnClickPendingIntent(
            R.id.sn_status,
            if (over) SimpleWidgetReceiver.actionIntent(context, SnakeReceiver::class.java, ACTION_NEW, id) else null,
        )
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_snake).apply {
            applyState(this, context, appWidgetId, running = false)
            for (d in ARROWS.indices) {
                setOnClickPendingIntent(
                    ARROWS[d],
                    SimpleWidgetReceiver.actionIntent(context, SnakeReceiver::class.java, ACTION_MOVE + d, appWidgetId),
                )
            }
        }

    /** Only what changed, so the widget on screen is edited rather than replaced (faster, no flicker). */
    fun partial(context: Context, appWidgetId: Int, running: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_snake).also { applyState(it, context, appWidgetId, running) }
}

class SnakeReceiver : SimpleWidgetReceiver() {
    override val widget = SnakeWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val action = intent.action ?: return false
        if (action == SnakeWidget.ACTION_NEW) {
            val app = context.applicationContext
            runWidgetWork("SnakeReceiver") {
                SnakeWidget.newGame(app, appWidgetId)
                AppWidgetManager.getInstance(app)
                    .partiallyUpdateAppWidget(appWidgetId, SnakeWidget.partial(app, appWidgetId, running = false))
            }
            return true
        }
        if (!action.startsWith(SnakeWidget.ACTION_MOVE)) return false
        val dir = action.removePrefix(SnakeWidget.ACTION_MOVE).toIntOrNull()?.takeIf { it in LEFT..RIGHT } ?: return false
        // The run outlives this callback, so keep the broadcast open until it finishes.
        val pending = try {
            goAsync()
        } catch (_: Exception) {
            null
        }
        SnakeWidget.turnAndRun(context, appWidgetId, dir, pending)
        return true
    }
}
