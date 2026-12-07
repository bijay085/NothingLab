package com.phoenix.nothingwidget.widgets.bottle_flip

import android.content.Context

internal object BottleFlipStateStore {
    private const val PREFS = "bottle_flip_state"
    private const val ROTATION_PREFIX = "rotation_"

    fun rotation(context: Context, appWidgetId: Int): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getFloat("$ROTATION_PREFIX$appWidgetId", 0f)

    fun saveRotation(context: Context, appWidgetId: Int, rotation: Float) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putFloat("$ROTATION_PREFIX$appWidgetId", rotation)
            .apply()
    }

    fun remove(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove("$ROTATION_PREFIX$appWidgetId")
            .apply()
    }
}
