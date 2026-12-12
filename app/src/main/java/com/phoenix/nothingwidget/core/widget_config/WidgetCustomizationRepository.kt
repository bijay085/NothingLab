package com.phoenix.nothingwidget.core.widget_config

import android.content.Context
import android.util.Log
import com.phoenix.nothingwidget.core.widget_state.withWidgetWork
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

object WidgetCustomizationRepository {

    fun configFlow(context: Context, widget: WidgetCustomization): Flow<WidgetCustomizationConfig> =
        WidgetCustomizationStore.flow(context, widget.defaults)

    /** Blocking read for AppWidgetProvider render paths (single small DataStore read). */
    fun config(context: Context, widget: WidgetCustomization): WidgetCustomizationConfig =
        runBlocking { configFlow(context, widget).first() }

    /** Returns whether the saved style was also refreshed on the home screen. */
    suspend fun apply(
        context: Context,
        widget: WidgetCustomization,
        config: WidgetCustomizationConfig,
    ): Boolean = withContext(NonCancellable) {
        require(config.widgetId == widget.widgetId)
        val appContext = context.applicationContext
        if (config == widget.defaults) {
            WidgetCustomizationStore.clear(appContext, widget.defaults)
        } else {
            WidgetCustomizationStore.save(appContext, config)
        }
        withWidgetWork {
            try {
                widget.refresh(appContext)
                true
            } catch (error: Exception) {
                Log.e("WidgetCustomization", "Style saved but refresh failed for ${widget.widgetId}", error)
                false
            }
        }
    }
}
