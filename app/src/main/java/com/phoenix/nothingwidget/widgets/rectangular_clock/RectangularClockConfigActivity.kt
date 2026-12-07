package com.phoenix.nothingwidget.widgets.rectangular_clock

import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.ui.customization.WidgetConfigActivity

class RectangularClockConfigActivity : WidgetConfigActivity() {
    override val widgetName: String by lazy { getString(R.string.widget_rectangular_clock_name) }
    override val customization: WidgetCustomization = RectangularClockCustomization
    override val previewCircular: Boolean = false
}
