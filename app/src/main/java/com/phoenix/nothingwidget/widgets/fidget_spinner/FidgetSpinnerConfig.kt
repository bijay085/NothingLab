package com.phoenix.nothingwidget.widgets.fidget_spinner

object FidgetSpinnerConfig {
    const val WIDGET_ID = "fidget_spinner"

    const val ACTION_TOGGLE =
        "com.phoenix.nothingwidget.widgets.fidget_spinner.ACTION_TOGGLE"
    const val EXTRA_APP_WIDGET_ID = "fidget_spinner_app_widget_id"

    const val FRAME_DELAY_MS = 40L
    const val MIN_SPIN_DURATION_MS = 2_200L
    const val MAX_SPIN_DURATION_MS = 4_000L
    const val FRAME_STEP_DEGREES = 10f
    const val PENDING_INTENT_BASE = 7600
}
