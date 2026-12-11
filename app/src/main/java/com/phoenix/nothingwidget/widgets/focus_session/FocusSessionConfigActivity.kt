package com.phoenix.nothingwidget.widgets.focus_session

import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.ui.customization.WidgetConfigActivity

class FocusSessionConfigActivity : WidgetConfigActivity() {
    override val widgetName: String by lazy { getString(R.string.widget_focus_session_name) }
    override val customization: WidgetCustomization = FocusSessionCustomization
    override val previewCircular: Boolean = false
}
