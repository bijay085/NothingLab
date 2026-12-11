package com.phoenix.nothingwidget.widgets.rectangular_clock

import androidx.compose.runtime.Composable
import com.phoenix.nothingwidget.ui.customization.WidgetCustomizationScreen

/** App library entry: Customize Rectangular Clock (live RemoteViews preview). */
@Composable
fun CustomizeRectangularClockScreen(
    onBack: () -> Unit,
    onApplied: (() -> Unit)? = null,
    onAddToHome: (() -> Unit)? = null,
) {
    WidgetCustomizationScreen(
        widgetName = "Rectangular Clock",
        previewCircular = false,
        customization = RectangularClockCustomization,
        onBack = onBack,
        onApplied = onApplied,
        onAddToHome = onAddToHome,
    )
}
