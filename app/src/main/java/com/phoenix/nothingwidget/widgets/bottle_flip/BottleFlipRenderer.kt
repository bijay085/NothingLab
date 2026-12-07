package com.phoenix.nothingwidget.widgets.bottle_flip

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

object BottleFlipRenderer {
    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val config = WidgetCustomizationRepository.config(context, BottleFlipCustomization)
        ids.forEach { id ->
            manager.updateAppWidget(
                id,
                build(context, config, BottleFlipStateStore.rotation(context, id), true, id),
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
        val resolvedConfig = config ?: WidgetCustomizationRepository.config(context, BottleFlipCustomization)
        manager.updateAppWidget(
            appWidgetId,
            build(
                context,
                resolvedConfig,
                rotation ?: BottleFlipStateStore.rotation(context, appWidgetId),
                true,
                appWidgetId,
            ),
        )
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, BottleFlipWidgetReceiver::class.java),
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
        return RemoteViews(context.packageName, R.layout.widget_bottle_flip).apply {
            val bottle = config.element(BottleFlipCustomization.ELEMENT_BOTTLE)
            setSolidBackground(
                viewId = R.id.widget_bottle_flip_root,
                color = config.backgroundColor,
                tintableBaseRes = R.drawable.bottle_flip_background_tintable,
                presetResFor = { color ->
                    when (color) {
                        BottleFlipCustomization.COLOR_DARK -> R.drawable.bottle_flip_background
                        BottleFlipCustomization.COLOR_BLACK -> R.drawable.bottle_flip_background_black
                        else -> null
                    }
                },
                transparentRes = if (bottle.iconStyle == BottleFlipCustomization.STYLE_NO_BORDER) {
                    R.drawable.bottle_flip_background_transparent
                } else {
                    null
                },
            )
            if (bottle.iconStyle == BottleFlipCustomization.STYLE_NO_BORDER) {
                setBackgroundRes(
                    R.id.widget_bottle_flip_root,
                    R.drawable.bottle_flip_background_transparent,
                )
            }
            val bottleRes = when (bottle.iconStyle) {
                BottleFlipCustomization.STYLE_PIXELATED -> R.drawable.bottle_flip_pixelated
                BottleFlipCustomization.STYLE_NO_BORDER -> R.drawable.bottle_flip_no_border
                else -> R.drawable.bottle_flip
            }
            setImageViewResource(R.id.bottle_flip_image, bottleRes)
            setFloat(R.id.bottle_flip_image, "setRotation", rotation)
            if (interactive && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                setOnClickPendingIntent(
                    R.id.widget_bottle_flip_root,
                    togglePendingIntent(context, appWidgetId),
                )
            }
        }
    }

    private fun togglePendingIntent(context: Context, appWidgetId: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context.applicationContext,
            BottleFlipConfig.PENDING_INTENT_BASE + appWidgetId,
            Intent(context, BottleFlipWidgetReceiver::class.java).apply {
                action = BottleFlipConfig.ACTION_TOGGLE
                putExtra(BottleFlipConfig.EXTRA_APP_WIDGET_ID, appWidgetId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
