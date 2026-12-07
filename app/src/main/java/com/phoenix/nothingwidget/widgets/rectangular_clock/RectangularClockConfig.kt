package com.phoenix.nothingwidget.widgets.rectangular_clock

object RectangularClockConfig {
    const val WIDGET_ID = "rectangular_clock"

    const val ACTION_REFRESH =
        "com.phoenix.nothingwidget.widgets.rectangular_clock.ACTION_REFRESH"

    const val FORMAT_MINUTE = "mm"

    const val GLOW_FULL_REMAINING_MS: Long = 10L * 60L * 1000L
    const val GLOW_DIM_REMAINING_MS: Long = 8L * 60L * 60L * 1000L
    const val GLOW_MIN_ALPHA: Int = 220
    const val GLOW_MAX_ALPHA: Int = 255

    const val ALARM_PLACEHOLDER = "No alarm"
    const val ALARM_TIME_FORMAT = "hh:mm a"

    const val REFRESH_INTERVAL_MS: Long = 5L * 60L * 1000L
}
