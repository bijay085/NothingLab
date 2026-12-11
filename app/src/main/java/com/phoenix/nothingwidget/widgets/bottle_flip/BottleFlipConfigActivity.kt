package com.phoenix.nothingwidget.widgets.bottle_flip

import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.ui.customization.WidgetConfigActivity

class BottleFlipConfigActivity : WidgetConfigActivity() {
    override val widgetName: String by lazy { getString(R.string.widget_bottle_flip_name) }
    override val customization: WidgetCustomization = BottleFlipCustomization
    override val previewCircular: Boolean = false
}
