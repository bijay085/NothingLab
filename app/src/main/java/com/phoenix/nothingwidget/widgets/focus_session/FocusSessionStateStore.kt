package com.phoenix.nothingwidget.widgets.focus_session

import android.content.Context

internal object FocusSessionStateStore {
    private const val PREFS = "focus_session_state"
    private const val REMAINING = "remaining_"
    private const val END_AT = "end_at_"
    private const val RUNNING = "running_"

    data class State(val remainingMs: Long, val endAtMs: Long, val running: Boolean)

    fun read(
        context: Context,
        id: Int,
        defaultDurationMs: Long = FocusSessionConfig.DEFAULT_DURATION_MS,
    ): State {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return State(
            remainingMs = prefs.getLong("$REMAINING$id", defaultDurationMs),
            endAtMs = prefs.getLong("$END_AT$id", 0L),
            running = prefs.getBoolean("$RUNNING$id", false),
        )
    }

    fun save(context: Context, id: Int, state: State) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("$REMAINING$id", state.remainingMs)
            .putLong("$END_AT$id", state.endAtMs)
            .putBoolean("$RUNNING$id", state.running)
            .apply()
    }

    fun remove(context: Context, id: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove("$REMAINING$id")
            .remove("$END_AT$id")
            .remove("$RUNNING$id")
            .apply()
    }
}
