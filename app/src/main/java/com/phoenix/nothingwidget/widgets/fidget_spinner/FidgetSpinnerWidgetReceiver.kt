package com.phoenix.nothingwidget.widgets.fidget_spinner

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class FidgetSpinnerWidgetReceiver : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == FidgetSpinnerConfig.ACTION_TOGGLE) {
            val appWidgetId = intent.getIntExtra(
                FidgetSpinnerConfig.EXTRA_APP_WIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                toggle(context.applicationContext, appWidgetId)
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        FidgetSpinnerRenderer.render(context, appWidgetManager, appWidgetIds)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetId ->
            activeRuns.remove(appWidgetId)
            currentAngles.remove(appWidgetId)
            FidgetSpinnerStateStore.remove(context, appWidgetId)
        }
    }

    override fun onDisabled(context: Context) {
        activeRuns.clear()
        currentAngles.clear()
    }

    private fun toggle(context: Context, appWidgetId: Int) {
        if (activeRuns.containsKey(appWidgetId)) {
            stop(context, appWidgetId)
        } else {
            start(context, appWidgetId)
        }
    }

    private fun stop(context: Context, appWidgetId: Int) {
        activeRuns.remove(appWidgetId)
        val angle = currentAngles.remove(appWidgetId)
        if (angle != null) FidgetSpinnerStateStore.saveRotation(context, appWidgetId, angle)
        FidgetSpinnerRenderer.renderOne(context, appWidgetId, angle)
    }

    private fun start(context: Context, appWidgetId: Int) {
        val app = context.applicationContext
        val runToken = nextRunToken.incrementAndGet()
        var angle = FidgetSpinnerStateStore.rotation(app, appWidgetId)
        activeRuns[appWidgetId] = runToken
        currentAngles[appWidgetId] = angle
        FidgetSpinnerRenderer.renderOne(app, appWidgetId, angle)

        val pendingResult = goAsync()
        Thread {
            val startedAt = SystemClock.uptimeMillis()
            try {
                while (
                    activeRuns[appWidgetId] == runToken &&
                    SystemClock.uptimeMillis() - startedAt < FidgetSpinnerConfig.MAX_SPIN_DURATION_MS
                ) {
                    SystemClock.sleep(FidgetSpinnerConfig.FRAME_DELAY_MS)
                    if (activeRuns[appWidgetId] != runToken) break
                    angle = (angle + FidgetSpinnerConfig.FRAME_STEP_DEGREES) % 360f
                    currentAngles[appWidgetId] = angle
                    FidgetSpinnerRenderer.renderOne(app, appWidgetId, angle)
                }

                if (activeRuns.remove(appWidgetId, runToken)) {
                    currentAngles.remove(appWidgetId)
                    FidgetSpinnerStateStore.saveRotation(app, appWidgetId, angle)
                    FidgetSpinnerRenderer.renderOne(app, appWidgetId, angle)
                }
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    companion object {
        private val nextRunToken = AtomicLong(0L)
        private val activeRuns = ConcurrentHashMap<Int, Long>()
        private val currentAngles = ConcurrentHashMap<Int, Float>()
    }
}
