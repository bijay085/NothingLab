package com.phoenix.nothingwidget.widgets.fidget_spinner

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import java.security.SecureRandom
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
                startIfIdle(context.applicationContext, appWidgetId)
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
        runWidgetWork(TAG) { FidgetSpinnerRenderer.render(context, appWidgetManager, appWidgetIds) }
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

    private fun startIfIdle(context: Context, appWidgetId: Int) {
        if (activeRuns.containsKey(appWidgetId)) return

        val app = context.applicationContext
        val runToken = nextRunToken.incrementAndGet()
        var angle = FidgetSpinnerStateStore.rotation(app, appWidgetId)
        val startAngle = angle
        val duration = randomDuration(
            FidgetSpinnerConfig.MIN_SPIN_DURATION_MS,
            FidgetSpinnerConfig.MAX_SPIN_DURATION_MS,
        )
        val targetAngle = randomNonCornerAngle()
        val turns = 3 + secureRandom.nextInt(4)
        val remainingTurn = (targetAngle - angle + 360f) % 360f
        val totalRotation = turns * 360f + remainingTurn
        activeRuns[appWidgetId] = runToken
        currentAngles[appWidgetId] = angle

        val pendingResult = goAsync()
        Thread {
            try {
                // Settings read and first frame happen here, off the main thread.
                val config = WidgetCustomizationRepository.config(app, FidgetSpinnerCustomization)
                FidgetSpinnerRenderer.renderOne(app, appWidgetId, angle, config)
                val startedAt = SystemClock.uptimeMillis()
                while (activeRuns[appWidgetId] == runToken) {
                    SystemClock.sleep(FidgetSpinnerConfig.FRAME_DELAY_MS)
                    if (activeRuns[appWidgetId] != runToken) break
                    val progress = (
                        (SystemClock.uptimeMillis() - startedAt).toFloat() / duration
                    ).coerceIn(0f, 1f)
                    val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)
                    angle = (startAngle + totalRotation * eased) % 360f
                    currentAngles[appWidgetId] = angle
                    FidgetSpinnerRenderer.renderOne(app, appWidgetId, angle, config)
                    if (progress >= 1f) break
                }

                if (activeRuns.remove(appWidgetId, runToken)) {
                    currentAngles.remove(appWidgetId)
                    FidgetSpinnerStateStore.saveRotation(app, appWidgetId, targetAngle)
                    FidgetSpinnerRenderer.renderOne(app, appWidgetId, targetAngle, config)
                }
            } finally {
                // Never leave the widget stuck as "running" if anything above failed.
                if (activeRuns.remove(appWidgetId, runToken)) currentAngles.remove(appWidgetId)
                pendingResult.finish()
            }
        }.start()
    }

    private fun randomDuration(minMs: Long, maxMs: Long): Long =
        minMs + secureRandom.nextInt((maxMs - minMs + 1).toInt()).toLong()

    private fun randomNonCornerAngle(): Float {
        var angle: Float
        do {
            angle = secureRandom.nextFloat() * 360f
            val withinQuarter = angle % 90f
            val distance = minOf(withinQuarter, 90f - withinQuarter)
        } while (distance < 18f)
        return angle
    }

    companion object {
        private const val TAG = "FidgetSpinnerWidget"
        private val secureRandom = SecureRandom()
        private val nextRunToken = AtomicLong(0L)
        private val activeRuns = ConcurrentHashMap<Int, Long>()
        private val currentAngles = ConcurrentHashMap<Int, Float>()
    }
}
