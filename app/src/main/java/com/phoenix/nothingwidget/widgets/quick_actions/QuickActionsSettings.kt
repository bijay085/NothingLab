package com.phoenix.nothingwidget.widgets.quick_actions

import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig

/**
 * Reads slot1-slot8 from the shared widget customization DataStore.
 * Returns only enabled slots (1-3 always; 4-8 when turned on).
 */
object QuickActionsSettings {

    data class Slot(
        val elementId: String,
        val action: QuickActionType,
        val enabled: Boolean,
    )

    fun resolveSlots(config: WidgetCustomizationConfig): List<Slot> =
        QuickActionsConfig.SLOT_ELEMENTS.mapIndexed { index, elementId ->
            val element = config.element(elementId)
            val required = index < QuickActionsConfig.REQUIRED_SLOT_COUNT
            Slot(
                elementId = elementId,
                action = QuickActionType.fromKey(element.iconStyle),
                enabled = required || element.enabled,
            )
        }

    fun resolveVisible(config: WidgetCustomizationConfig): List<QuickActionType> =
        resolveSlots(config).filter { it.enabled }.map { it.action }
}
