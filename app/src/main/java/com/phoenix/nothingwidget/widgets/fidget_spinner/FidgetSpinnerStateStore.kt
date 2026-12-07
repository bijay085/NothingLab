package com.phoenix.nothingwidget.widgets.fidget_spinner

import android.content.Context

internal object FidgetSpinnerStateStore {
    private const val PREFS = "fidget_spinner_state"
    private const val ROTATION_PREFIX = "rotation_"

    fun rotation(context: Context, appWidgetId: Int): Float {
        return context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getFloat(rotationKey(appWidgetId), 0f)
            .normalize()
    }

    fun saveRotation(context: Context, appWidgetId: Int, rotation: Float) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putFloat(rotationKey(appWidgetId), rotation.normalize())
            .apply()
    }

    fun remove(context: Context, appWidgetId: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(rotationKey(appWidgetId))
            .apply()
    }

    private fun rotationKey(appWidgetId: Int): String = "$ROTATION_PREFIX$appWidgetId"

    private fun Float.normalize(): Float = ((this % 360f) + 360f) % 360f
}
