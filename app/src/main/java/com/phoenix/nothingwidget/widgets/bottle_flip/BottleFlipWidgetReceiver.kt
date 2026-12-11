package com.phoenix.nothingwidget.widgets.bottle_flip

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

class BottleFlipWidgetReceiver : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == BottleFlipConfig.ACTION_TOGGLE) {
            val id = intent.getIntExtra(
                BottleFlipConfig.EXTRA_APP_WIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                startIfIdle(context.applicationContext, id)
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runWidgetWork(TAG) { BottleFlipRenderer.render(context, manager, ids) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach {
            activeRuns.remove(it)
            currentAngles.remove(it)
            BottleFlipStateStore.remove(context, it)
        }
    }

    override fun onDisabled(context: Context) {
        activeRuns.clear()
        currentAngles.clear()
    }

    private fun startIfIdle(context: Context, id: Int) {
        if (activeRuns.containsKey(id)) return

        val app = context.applicationContext
        val token = nextRunToken.incrementAndGet()
        var angle = BottleFlipStateStore.rotation(app, id)
        val startAngle = angle
        val duration = randomDuration(
            BottleFlipConfig.MIN_FLIP_DURATION_MS,
            BottleFlipConfig.MAX_FLIP_DURATION_MS,
        )
        val targetAngle = randomNonCornerAngle()
        val turns = 2 + secureRandom.nextInt(3)
        val remainingTurn = (targetAngle - angle + 360f) % 360f
        val totalRotation = turns * 360f + remainingTurn
        activeRuns[id] = token
        currentAngles[id] = angle

        val pendingResult = goAsync()
        Thread {
            try {
                // Settings read and first frame happen here, off the main thread.
                val config = WidgetCustomizationRepository.config(app, BottleFlipCustomization)
                BottleFlipRenderer.renderOne(app, id, angle, config)
                val startedAt = SystemClock.uptimeMillis()
                while (activeRuns[id] == token) {
                    SystemClock.sleep(BottleFlipConfig.FRAME_DELAY_MS)
                    if (activeRuns[id] != token) break
                    val progress = (
                        (SystemClock.uptimeMillis() - startedAt).toFloat() / duration
                    ).coerceIn(0f, 1f)
                    val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)
                    angle = (startAngle + totalRotation * eased) % 360f
                    currentAngles[id] = angle
                    BottleFlipRenderer.renderOne(app, id, angle, config)
                    if (progress >= 1f) break
                }
                if (activeRuns.remove(id, token)) {
                    currentAngles.remove(id)
                    BottleFlipStateStore.saveRotation(app, id, targetAngle)
                    BottleFlipRenderer.renderOne(app, id, targetAngle, config)
                }
            } finally {
                // Never leave the widget stuck as "running" if anything above failed.
                if (activeRuns.remove(id, token)) currentAngles.remove(id)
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
        private const val TAG = "BottleFlipWidget"
        private val secureRandom = SecureRandom()
        private val nextRunToken = AtomicLong(0L)
        private val activeRuns = ConcurrentHashMap<Int, Long>()
        private val currentAngles = ConcurrentHashMap<Int, Float>()
    }
}
