package com.phoenix.nothingwidget.widgets.rectangular_clock

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.settings.SettingsRepository
import com.phoenix.nothingwidget.core.settings.TimeFormat
import com.phoenix.nothingwidget.core.widget_config.ElementStyleConfig
import com.phoenix.nothingwidget.core.widget_config.StylePresets
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import com.phoenix.nothingwidget.core.widget_config.isTransparent
import com.phoenix.nothingwidget.core.widget_config.setSolidBackground
import com.phoenix.nothingwidget.core.widget_config.setTextColors
import com.phoenix.nothingwidget.core.widget_config.setTextSizePx
import com.phoenix.nothingwidget.core.widget_config.showFontVariant
import com.phoenix.nothingwidget.core.widget_config.tintImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RectangularClockRenderer {

    private val TIME_VARIANTS = mapOf(
        StylePresets.FONT_NDOT to R.id.rectangular_clock_hour,
        StylePresets.FONT_SANS to R.id.rectangular_clock_hour_sans,
        StylePresets.FONT_CLEAN to R.id.rectangular_clock_hour_sans,
        StylePresets.FONT_DIGITAL to R.id.rectangular_clock_hour_digital,
        StylePresets.FONT_FUTURISTIC to R.id.rectangular_clock_hour_futuristic,
        StylePresets.FONT_PIXEL_MONO to R.id.rectangular_clock_hour_pixel,
        StylePresets.FONT_DARK_SPOOKY to R.id.rectangular_clock_hour_spooky,
    )
    private val AMPM_VARIANTS = mapOf(
        StylePresets.FONT_NDOT to R.id.rectangular_clock_ampm,
        StylePresets.FONT_CLEAN to R.id.rectangular_clock_ampm_clean,
        StylePresets.FONT_SANS to R.id.rectangular_clock_ampm_clean,
        StylePresets.FONT_DIGITAL to R.id.rectangular_clock_ampm_digital,
        StylePresets.FONT_PIXEL_MONO to R.id.rectangular_clock_ampm_pixel,
    )
    private val DAY_VARIANTS = mapOf(
        StylePresets.FONT_SANS to R.id.rectangular_clock_day,
        StylePresets.FONT_CLEAN to R.id.rectangular_clock_day_clean,
        StylePresets.FONT_NDOT to R.id.rectangular_clock_day_ndot,
        StylePresets.FONT_DIGITAL to R.id.rectangular_clock_day_digital,
        StylePresets.FONT_FUTURISTIC to R.id.rectangular_clock_day_futuristic,
        StylePresets.FONT_PIXEL_MONO to R.id.rectangular_clock_day_pixel,
        StylePresets.FONT_DARK_SPOOKY to R.id.rectangular_clock_day_spooky,
    )
    private val DATE_VARIANTS = mapOf(
        StylePresets.FONT_SANS to R.id.rectangular_clock_date,
        StylePresets.FONT_CLEAN to R.id.rectangular_clock_date_clean,
        StylePresets.FONT_NDOT to R.id.rectangular_clock_date_ndot,
        StylePresets.FONT_DIGITAL to R.id.rectangular_clock_date_digital,
        StylePresets.FONT_FUTURISTIC to R.id.rectangular_clock_date_futuristic,
        StylePresets.FONT_PIXEL_MONO to R.id.rectangular_clock_date_pixel,
        StylePresets.FONT_DARK_SPOOKY to R.id.rectangular_clock_date_spooky,
    )
    private val ALARM_VARIANTS = mapOf(
        StylePresets.FONT_SANS to R.id.rectangular_clock_alarm,
        StylePresets.FONT_CLEAN to R.id.rectangular_clock_alarm,
        StylePresets.FONT_DIGITAL to R.id.rectangular_clock_alarm_digital,
        StylePresets.FONT_PIXEL_MONO to R.id.rectangular_clock_alarm_pixel,
        StylePresets.FONT_DARK_SPOOKY to R.id.rectangular_clock_alarm_spooky,
    )

    private val TIME_VIEWS = TIME_VARIANTS.values.toSet().toIntArray()
    private val AMPM_VIEWS = AMPM_VARIANTS.values.toSet().toIntArray()
    private val DAY_VIEWS = DAY_VARIANTS.values.toSet().toIntArray()
    private val DATE_NUM_VIEWS = DATE_VARIANTS.values.toSet().toIntArray()
    private val ALARM_VIEWS = ALARM_VARIANTS.values.toSet().toIntArray()

    fun render(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val config = WidgetCustomizationRepository.config(context, RectangularClockCustomization)
        appWidgetManager.updateAppWidget(appWidgetIds, build(context, config, interactive = true))
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, RectangularClockWidgetReceiver::class.java),
        )
        render(context, manager, ids)
    }

    fun build(
        context: Context,
        config: WidgetCustomizationConfig,
        interactive: Boolean,
    ): RemoteViews {
        val time = config.element(RectangularClockCustomization.ELEMENT_TIME)
        val ampm = config.element(RectangularClockCustomization.ELEMENT_AMPM)
        val day = config.element(RectangularClockCustomization.ELEMENT_DAY)
        val date = config.element(RectangularClockCustomization.ELEMENT_DATE)
        val alarm = config.element(RectangularClockCustomization.ELEMENT_ALARM)
        val alarmIcon = config.element(RectangularClockCustomization.ELEMENT_ALARM_ICON)
        val glow = config.element(RectangularClockCustomization.ELEMENT_GLOW)
        val layout = config.element(RectangularClockCustomization.ELEMENT_LAYOUT)
        val corner = config.element(RectangularClockCustomization.ELEMENT_CORNER)

        val layoutRes = if (layout.iconStyle == RectangularClockCustomization.LAYOUT_CENTERED) {
            R.layout.widget_rectangular_clock_centered
        } else {
            R.layout.widget_rectangular_clock
        }
        val views = RemoteViews(context.packageName, layoutRes)
        val use24Hour = is24Hour(context)
        val time12 = "h:mm"
        val time24 = "HH:mm"

        TIME_VARIANTS.values.toSet().forEach { id ->
            views.setClockFormat(id, time12, time24)
        }
        AMPM_VARIANTS.values.toSet().forEach { id -> views.setClockFormat(id, "a", "a") }
        DAY_VARIANTS.values.toSet().forEach { id -> views.setClockFormat(id, "EEE,", "EEE,") }
        DATE_VARIANTS.values.toSet().forEach { id -> views.setClockFormat(id, "MMM d", "MMM d") }
        bindCurrentTime(context, views, use24Hour)

        views.showFontVariant(time.fontFamily, TIME_VARIANTS, StylePresets.FONT_NDOT)
        views.showFontVariant(ampm.fontFamily, AMPM_VARIANTS, StylePresets.FONT_NDOT)
        views.showFontVariant(date.fontFamily, DAY_VARIANTS, StylePresets.FONT_CLEAN)
        views.showFontVariant(date.fontFamily, DATE_VARIANTS, StylePresets.FONT_CLEAN)
        views.showFontVariant(alarm.fontFamily, ALARM_VARIANTS, StylePresets.FONT_CLEAN)

        applyBackground(views, config.backgroundColor, corner.iconStyle)

        views.setTextColors(time.textColor, *TIME_VIEWS)
        views.setTextColors(ampm.textColor, *AMPM_VIEWS)
        views.setTextColors(day.textColor, *DAY_VIEWS)
        views.setTextColors(date.textColor, *DATE_NUM_VIEWS)
        views.setTextColors(alarm.textColor, *ALARM_VIEWS)
        views.setTextColor(R.id.rectangular_clock_alarm_next, 0xFFA6A6AE.toInt())
        views.setTextColor(R.id.rectangular_clock_subtitle, 0xFFA6A6AE.toInt())
        views.tintImage(R.id.rectangular_clock_alarm_icon, alarmIcon.textColor)

        views.setTextSizePx(sp(context, migrateTimeSize(time.fontSize)), *TIME_VIEWS)
        views.setTextSizePx(sp(context, migrateAmPmSize(ampm.fontSize)), *AMPM_VIEWS)
        views.setTextSizePx(sp(context, migrateDateSize(date.fontSize)), *DAY_VIEWS)
        views.setTextSizePx(sp(context, migrateDateSize(date.fontSize)), *DATE_NUM_VIEWS)
        views.setTextSizePx(sp(context, migrateAlarmSize(alarm.fontSize)), *ALARM_VIEWS)

        applyTimeWeight(views, time.iconStyle)

        val showAmPm = !use24Hour
        AMPM_VIEWS.forEach { id ->
            if (!showAmPm) views.setViewVisibility(id, View.GONE)
        }
        if (showAmPm) {
            views.showFontVariant(ampm.fontFamily, AMPM_VARIANTS, StylePresets.FONT_NDOT)
        }

        views.setViewVisibility(
            R.id.rectangular_clock_date_block,
            if (date.enabled) View.VISIBLE else View.GONE,
        )
        views.setViewVisibility(
            R.id.rectangular_clock_alarm_block,
            if (alarm.enabled) View.VISIBLE else View.GONE,
        )
        views.setViewVisibility(
            R.id.rectangular_clock_divider,
            if (date.enabled && alarm.enabled) View.VISIBLE else View.GONE,
        )

        if (alarm.enabled) {
            bindAlarmText(context, views)
        }
        bindGlow(context, views, glow)

        if (interactive) {
            views.setOnClickPendingIntent(
                R.id.widget_rectangular_clock_root,
                clockAppPendingIntent(context),
            )
        }
        return views
    }

    private fun applyBackground(
        views: RemoteViews,
        backgroundColor: Int,
        cornerStyle: String?,
    ) {
        val corner = cornerStyle ?: RectangularClockCustomization.CORNER_MEDIUM
        val tintable = when (corner) {
            RectangularClockCustomization.CORNER_SMALL ->
                R.drawable.rectangular_clock_background_tintable_s
            RectangularClockCustomization.CORNER_LARGE ->
                R.drawable.rectangular_clock_background_tintable_l
            else -> R.drawable.rectangular_clock_background_tintable
        }
        val transparent = when (corner) {
            RectangularClockCustomization.CORNER_SMALL ->
                R.drawable.rectangular_clock_background_transparent_s
            RectangularClockCustomization.CORNER_LARGE ->
                R.drawable.rectangular_clock_background_transparent_l
            else -> R.drawable.rectangular_clock_background_transparent
        }
        views.setSolidBackground(
            viewId = R.id.widget_rectangular_clock_root,
            color = backgroundColor,
            tintableBaseRes = tintable,
            transparentRes = transparent,
            presetResFor = { color ->
                presetBackground(color, corner)
            },
        )
    }

    private fun presetBackground(color: Int, corner: String): Int? {
        return when (color) {
            RectangularClockCustomization.COLOR_DARK -> when (corner) {
                RectangularClockCustomization.CORNER_SMALL ->
                    R.drawable.rectangular_clock_background_s
                RectangularClockCustomization.CORNER_LARGE ->
                    R.drawable.rectangular_clock_background_l
                else -> R.drawable.rectangular_clock_background
            }
            RectangularClockCustomization.COLOR_DARK_NAVY -> when (corner) {
                RectangularClockCustomization.CORNER_SMALL ->
                    R.drawable.rectangular_clock_background_navy_s
                RectangularClockCustomization.CORNER_LARGE ->
                    R.drawable.rectangular_clock_background_navy_l
                else -> R.drawable.rectangular_clock_background_navy
            }
            RectangularClockCustomization.COLOR_BLACK -> when (corner) {
                RectangularClockCustomization.CORNER_SMALL ->
                    R.drawable.rectangular_clock_background_black_s
                RectangularClockCustomization.CORNER_LARGE ->
                    R.drawable.rectangular_clock_background_black_l
                else -> R.drawable.rectangular_clock_background_black
            }
            else -> null
        }
    }

    private fun applyTimeWeight(views: RemoteViews, weightStyle: String?) {
        val bold = weightStyle == RectangularClockCustomization.WEIGHT_BOLD
        val flags = if (bold) {
            Paint.FAKE_BOLD_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG
        } else {
            Paint.ANTI_ALIAS_FLAG
        }
        TIME_VIEWS.forEach { id -> views.setInt(id, "setPaintFlags", flags) }
    }

    private fun bindAlarmText(context: Context, views: RemoteViews) {
        val nextAlarm = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock
        val now = System.currentTimeMillis()
        val upcoming = nextAlarm != null && nextAlarm.triggerTime > now
        val alarmText = if (upcoming) {
            formatAlarmTime(nextAlarm!!.triggerTime)
        } else {
            RectangularClockConfig.ALARM_PLACEHOLDER
        }
        ALARM_VIEWS.forEach { id -> views.setTextViewText(id, alarmText) }
        views.setViewVisibility(
            R.id.rectangular_clock_alarm_next,
            if (upcoming) View.VISIBLE else View.GONE,
        )
    }

    private fun bindCurrentTime(context: Context, views: RemoteViews, use24Hour: Boolean) {
        val now = Date()
        val timePattern = if (use24Hour) "HH:mm" else "h:mm"
        val timeText = SimpleDateFormat(timePattern, Locale.getDefault()).format(now)
        val amPmText = SimpleDateFormat("a", Locale.getDefault()).format(now)
        TIME_VIEWS.forEach { id -> views.setTextViewText(id, timeText) }
        AMPM_VIEWS.forEach { id -> views.setTextViewText(id, amPmText) }
    }

    private fun bindGlow(context: Context, views: RemoteViews, glow: ElementStyleConfig) {
        if (!glow.enabled || isTransparent(glow.textColor)) {
            views.setViewVisibility(R.id.rectangular_clock_glow, View.INVISIBLE)
            return
        }
        views.setViewVisibility(R.id.rectangular_clock_glow, View.VISIBLE)
        views.tintImage(R.id.rectangular_clock_glow, glow.textColor)
        val nextAlarm = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock
        val now = System.currentTimeMillis()
        val upcoming = nextAlarm != null && nextAlarm.triggerTime > now
        val baseAlpha = if (upcoming) {
            glowAlpha(nextAlarm!!.triggerTime - now)
        } else {
            RectangularClockConfig.GLOW_MIN_ALPHA
        }
        val scaled = (baseAlpha * glowIntensityFactor(glow.iconStyle)).toInt()
            .coerceIn(0, RectangularClockConfig.GLOW_MAX_ALPHA)
        views.setInt(R.id.rectangular_clock_glow, "setImageAlpha", scaled)
    }

    private fun glowIntensityFactor(style: String?): Float = when (style) {
        RectangularClockCustomization.GLOW_LOW -> 0.75f
        RectangularClockCustomization.GLOW_HIGH -> 1.0f
        else -> 1.0f
    }

    private fun is24Hour(context: Context): Boolean {
        return try {
            runBlocking { SettingsRepository.timeFormatFlow(context).first() } == TimeFormat.HOUR_24
        } catch (_: Exception) {
            DateFormat.is24HourFormat(context)
        }
    }

    /** Migrate older saved sizes to the current compact rectangular design. */
    private fun migrateTimeSize(sizeSp: Int): Int = when (sizeSp) {
        28, 40, 44, 51, 56, 58, 60, 64, 70, 72 -> 80
        else -> sizeSp
    }

    private fun migrateAmPmSize(sizeSp: Int): Int = when (sizeSp) {
        11, 12, 13, 14, 16, 18 -> 11
        else -> sizeSp
    }

    private fun migrateDateSize(sizeSp: Int): Int = when (sizeSp) {
        14 -> 13
        else -> sizeSp
    }

    private fun migrateAlarmSize(sizeSp: Int): Int = when (sizeSp) {
        12, 14 -> 13
        else -> sizeSp
    }

    private fun sp(context: Context, sizeSp: Int): Float =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            sizeSp.toFloat(),
            context.resources.displayMetrics,
        )

    private fun RemoteViews.setClockFormat(viewId: Int, format12: String, format24: String) {
        setCharSequence(viewId, "setFormat12Hour", format12)
        setCharSequence(viewId, "setFormat24Hour", format24)
    }

    private fun formatAlarmTime(triggerTimeMs: Long): String {
        val formatter = SimpleDateFormat(
            RectangularClockConfig.ALARM_TIME_FORMAT,
            Locale.getDefault(),
        )
        return formatter.format(Date(triggerTimeMs)).uppercase(Locale.getDefault())
    }

    private fun glowAlpha(remainingMs: Long): Int {
        val min = RectangularClockConfig.GLOW_FULL_REMAINING_MS
        val max = RectangularClockConfig.GLOW_DIM_REMAINING_MS
        val minNorm = RectangularClockConfig.GLOW_MIN_ALPHA /
            RectangularClockConfig.GLOW_MAX_ALPHA.toFloat()
        val intensity = when {
            remainingMs <= min -> 1f
            remainingMs >= max -> minNorm
            else -> {
                val ratio = (remainingMs - min).toFloat() / (max - min).toFloat()
                1f - ratio * (1f - minNorm)
            }
        }
        return (intensity * RectangularClockConfig.GLOW_MAX_ALPHA)
            .toInt()
            .coerceIn(
                RectangularClockConfig.GLOW_MIN_ALPHA,
                RectangularClockConfig.GLOW_MAX_ALPHA,
            )
    }

    private fun clockAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            6100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
