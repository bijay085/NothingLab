package com.phoenix.nothingwidget.widgets.fidget_spinner

import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.ui.customization.WidgetConfigActivity

class FidgetSpinnerConfigActivity : WidgetConfigActivity() {
    override val widgetName: String by lazy { getString(R.string.widget_fidget_spinner_name) }
    override val customization: WidgetCustomization = FidgetSpinnerCustomization
    override val previewCircular: Boolean = false
}
