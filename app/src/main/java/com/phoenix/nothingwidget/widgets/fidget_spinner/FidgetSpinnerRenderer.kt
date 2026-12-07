package com.phoenix.nothingwidget.widgets.fidget_spinner

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import com.phoenix.nothingwidget.core.widget_config.setBackgroundRes
import com.phoenix.nothingwidget.core.widget_config.setSolidBackground

object FidgetSpinnerRenderer {
    fun render(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val config = WidgetCustomizationRepository.config(context, FidgetSpinnerCustomization)
        appWidgetIds.forEach { appWidgetId ->
            appWidgetManager.updateAppWidget(
                appWidgetId,
                build(
                    context = context,
                    config = config,
                    rotation = FidgetSpinnerStateStore.rotation(context, appWidgetId),
                    interactive = true,
                    appWidgetId = appWidgetId,
                ),
            )
        }
    }

    fun renderOne(
        context: Context,
        appWidgetId: Int,
        rotation: Float? = null,
        config: WidgetCustomizationConfig? = null,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val resolvedConfig = config ?: WidgetCustomizationRepository.config(context, FidgetSpinnerCustomization)
        manager.updateAppWidget(
            appWidgetId,
            build(
                context = context,
                config = resolvedConfig,
                rotation = rotation ?: FidgetSpinnerStateStore.rotation(context, appWidgetId),
                interactive = true,
                appWidgetId = appWidgetId,
            ),
        )
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, FidgetSpinnerWidgetReceiver::class.java),
        )
        render(context, manager, ids)
    }

    fun build(
        context: Context,
        config: WidgetCustomizationConfig,
        rotation: Float,
        interactive: Boolean,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_fidget_spinner)
        val spinner = config.element(FidgetSpinnerCustomization.ELEMENT_SPINNER)
        val spinnerRes = when (spinner.iconStyle) {
            FidgetSpinnerCustomization.STYLE_MONO -> R.drawable.fidget_spinner_mono
            FidgetSpinnerCustomization.STYLE_PIXELATED -> R.drawable.fidget_spinner_pixelated
            FidgetSpinnerCustomization.STYLE_NO_BORDER -> R.drawable.fidget_spinner_no_border
            else -> R.drawable.fidget_spinner
        }

        views.setSolidBackground(
            viewId = R.id.widget_fidget_spinner_root,
            color = config.backgroundColor,
            tintableBaseRes = R.drawable.fidget_spinner_background_tintable,
            presetResFor = { color ->
                when (color) {
                    FidgetSpinnerCustomization.COLOR_DARK -> R.drawable.fidget_spinner_background
                    FidgetSpinnerCustomization.COLOR_BLACK -> R.drawable.fidget_spinner_background_black
                    else -> null
                }
            },
            transparentRes = if (spinner.iconStyle == FidgetSpinnerCustomization.STYLE_NO_BORDER) {
                R.drawable.fidget_spinner_background_transparent
            } else {
                null
            },
        )
        if (spinner.iconStyle == FidgetSpinnerCustomization.STYLE_NO_BORDER) {
            views.setBackgroundRes(
                R.id.widget_fidget_spinner_root,
                R.drawable.fidget_spinner_background_transparent,
            )
        }
        views.setImageViewResource(R.id.fidget_spinner_image, spinnerRes)
        views.setFloat(R.id.fidget_spinner_image, "setRotation", rotation)

        if (interactive && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            views.setOnClickPendingIntent(
                R.id.widget_fidget_spinner_root,
                togglePendingIntent(context, appWidgetId),
            )
        }
        return views
    }

    private fun togglePendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, FidgetSpinnerWidgetReceiver::class.java).apply {
            action = FidgetSpinnerConfig.ACTION_TOGGLE
            putExtra(FidgetSpinnerConfig.EXTRA_APP_WIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            FidgetSpinnerConfig.PENDING_INTENT_BASE + appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
