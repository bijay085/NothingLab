package com.phoenix.nothingwidget.core.widget_state

import android.content.BroadcastReceiver
import android.util.Log
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Widget rendering reads DataStore (via blocking helpers), UsageStats, sysfs and calendar data.
 * Doing that inside AppWidgetProvider callbacks runs it on the main thread, which janks the
 * launcher's process start and risks ANRs on cold starts.
 *
 * All widget work runs on one shared background thread instead:
 * - single thread, so updates are applied in the order they were requested and an older render
 *   can never overwrite a newer one;
 * - failures are logged instead of crashing the receiver.
 */
private val widgetDispatcher = Executors.newSingleThreadExecutor { runnable ->
    Thread(runnable, "widget-render").apply { isDaemon = true }
}.asCoroutineDispatcher()

private val widgetWorkScope = CoroutineScope(SupervisorJob() + widgetDispatcher)

internal suspend fun <T> withWidgetWork(block: () -> T): T =
    withContext(widgetDispatcher) { block() }

/**
 * Runs [block] in the background from a receiver callback, keeping the broadcast alive with
 * [BroadcastReceiver.goAsync] until it finishes. Safe to call more than once per broadcast and
 * from outside onReceive (goAsync returns null there; the work still runs).
 */
fun BroadcastReceiver.runWidgetWork(tag: String, block: () -> Unit) {
    val pendingResult: BroadcastReceiver.PendingResult? = try {
        goAsync()
    } catch (_: IllegalStateException) {
        null
    }
    widgetWorkScope.launch {
        try {
            block()
        } catch (error: Exception) {
            Log.e(tag, "Widget work failed", error)
        } finally {
            pendingResult?.finish()
        }
    }
}

/** Same background thread, for callers that are not inside a broadcast receiver callback. */
fun launchWidgetWork(tag: String, block: () -> Unit) {
    widgetWorkScope.launch {
        try {
            block()
        } catch (error: Exception) {
            Log.e(tag, "Widget work failed", error)
        }
    }
}
