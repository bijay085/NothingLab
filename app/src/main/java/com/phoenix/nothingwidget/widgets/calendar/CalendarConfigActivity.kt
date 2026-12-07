package com.phoenix.nothingwidget.widgets.calendar

import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.ui.customization.WidgetConfigActivity

class CalendarConfigActivity : WidgetConfigActivity() {
    override val widgetName: String by lazy { getString(R.string.widget_calendar_name) }
    override val customization: WidgetCustomization = CalendarCustomization
    override val previewCircular: Boolean = false
}
