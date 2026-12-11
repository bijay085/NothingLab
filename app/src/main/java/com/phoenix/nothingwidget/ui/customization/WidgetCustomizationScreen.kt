package com.phoenix.nothingwidget.ui.customization

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.core.widget_config.ColorChoice
import com.phoenix.nothingwidget.core.widget_config.ElementProperty
import com.phoenix.nothingwidget.core.widget_config.ElementSpec
import com.phoenix.nothingwidget.core.widget_config.ElementStyleConfig
import com.phoenix.nothingwidget.core.widget_config.IconStyleChoice
import com.phoenix.nothingwidget.core.widget_config.StyleChoice
import com.phoenix.nothingwidget.core.widget_config.StylePresets
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import com.phoenix.nothingwidget.ui.components.BackButton
import com.phoenix.nothingwidget.ui.components.CustomizationScreenSkeleton
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.core.widget_config.isSelected
import com.phoenix.nothingwidget.core.widget_config.isTransparent
import com.phoenix.nothingwidget.core.widget_config.with
import com.phoenix.nothingwidget.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** Shared screen: preview → background → per-element options (colors live here only). */
@Composable
fun WidgetCustomizationScreen(
    widgetName: String,
    @Suppress("UNUSED_PARAMETER") previewCircular: Boolean,
    customization: WidgetCustomization,
    onBack: () -> Unit,
    onApplied: (() -> Unit)? = null,
    /** When set, shows "Add to home screen" (any unapplied changes are applied first). */
    onAddToHome: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val dimensions = AppTheme.dimensions

    val savedFlow = remember(customization) {
        WidgetCustomizationRepository.configFlow(context, customization)
    }
    val saved by savedFlow.collectAsState(initial = null)
    var draft by remember(customization) { mutableStateOf<WidgetCustomizationConfig?>(null) }
    LaunchedEffect(saved) {
        if (draft == null) draft = saved
    }
    val config = draft
    if (config == null) {
        CustomizationScreenSkeleton(
            widgetName = widgetName,
            onBack = onBack,
        )
        return
    }

    // Header and preview stay pinned; only the options below scroll.
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(dimensions.medium),
    ) {
        BackButton(onClick = onBack)
        Text(
            text = "Customize $widgetName",
            style = typography.title,
            color = colors.textPrimary,
        )

        WidgetCustomizationPreview(
            customization = customization,
            config = config,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimensions.medium),
        ) {
            if (customization.backgroundChoices.isNotEmpty()) {
                BackgroundSection(
                    presets = customization.backgroundChoices,
                    color = config.backgroundColor,
                    onColorChange = { draft = config.withBackground(it) },
                )
            }

            customization.elementSpecs.forEach { spec ->
                // Info-only rows (no properties): secondary note below action pickers.
                if (spec.properties.isEmpty()) {
                    Text(
                        text = spec.title,
                        style = typography.subtitle,
                        color = colors.textSecondary,
                    )
                    return@forEach
                }
                val element = config.element(spec.elementId)
                ElementSectionCard(
                    spec = spec,
                    style = element,
                    onChange = { property, choice ->
                        draft = config.withElement(element.with(property, choice))
                    },
                    onColorChange = { argb ->
                        draft = config.withElement(element.copy(textColor = argb))
                    },
                )
            }

            val changed = config != saved
            Row(horizontalArrangement = Arrangement.spacedBy(dimensions.small)) {
                // Green only when there is something to apply; grey "No changes" otherwise.
                ActionButton(
                    text = if (changed) "Apply new" else "No changes",
                    enabled = changed,
                    container = if (changed) APPLY_GREEN else colors.surfaceVariant,
                    content = if (changed) Color(0xFF0B3D26) else colors.textMuted,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        scope.launch {
                            WidgetCustomizationRepository.apply(context, customization, config)
                            Toast.makeText(context, "$widgetName updated", Toast.LENGTH_SHORT).show()
                            onApplied?.invoke()
                        }
                    },
                )
                ActionButton(
                    text = "Reset to default",
                    container = Color.Transparent,
                    content = colors.alert,
                    border = colors.alert,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        draft = customization.defaults
                        scope.launch {
                            WidgetCustomizationRepository.reset(context, customization)
                        }
                    },
                )
            }

            if (onAddToHome != null) {
                ActionButton(
                    text = "Add to home screen",
                    container = colors.primary,
                    content = colors.onPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            // The new widget uses the saved look, so save pending changes first.
                            if (changed) WidgetCustomizationRepository.apply(context, customization, config)
                            onAddToHome()
                        }
                    },
                )
            }

            Spacer(modifier = Modifier.height(dimensions.large))
        }
    }
}

@Composable
private fun ElementSectionCard(
    spec: ElementSpec,
    style: ElementStyleConfig,
    onChange: (ElementProperty, StyleChoice) -> Unit,
    onColorChange: (Int) -> Unit,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .cardDecoration()
            .border(1.dp, colors.cardBorder, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = spec.title, style = typography.cardTitle, color = colors.textPrimary)

        val fontsVisible = spec.fontChoices.withoutDefaultLabel()
        val sizesVisible = spec.sizeChoices.withoutDefaultLabel()
        val togglesVisible = spec.toggleChoices.withoutDefaultLabel()
        val iconStylesVisible = spec.iconStyleChoices.withoutDefaultLabel()
        val customChoiceKey = "__custom__"
        val customSelected = style.iconStyle != null &&
            iconStylesVisible.none { (it as? IconStyleChoice)?.key == style.iconStyle }
        var showCustomDialog by remember(style.iconStyle) { mutableStateOf(false) }
        var customMinutes by remember(style.iconStyle) {
            mutableStateOf(if (customSelected) style.iconStyle else "25")
        }
        var customInputError by remember { mutableStateOf(false) }

        if (ElementProperty.COLOR in spec.properties) {
            PropertyRow("Color") {
                ElementColorPicker(
                    color = style.textColor,
                    presets = spec.colorChoices.ifEmpty { StylePresets.textColors },
                    onColorChange = onColorChange,
                )
            }
        }
        if (ElementProperty.FONT in spec.properties && fontsVisible.isNotEmpty()) {
            PropertyRow("Font") {
                ChoiceChips(
                    choices = fontsVisible,
                    selected = { style.isSelected(ElementProperty.FONT, it) },
                    onSelect = { onChange(ElementProperty.FONT, it) },
                )
            }
        }
        if (ElementProperty.SIZE in spec.properties && sizesVisible.isNotEmpty()) {
            PropertyRow("Size") {
                ChoiceChips(
                    choices = sizesVisible,
                    selected = { style.isSelected(ElementProperty.SIZE, it) },
                    onSelect = { onChange(ElementProperty.SIZE, it) },
                )
            }
        }
        if (ElementProperty.ENABLED in spec.properties && togglesVisible.isNotEmpty()) {
            PropertyRow("Enable") {
                ChoiceChips(
                    choices = togglesVisible,
                    selected = { style.isSelected(ElementProperty.ENABLED, it) },
                    onSelect = { onChange(ElementProperty.ENABLED, it) },
                )
            }
        }
        if (ElementProperty.ICON_STYLE in spec.properties && iconStylesVisible.isNotEmpty()) {
            PropertyRow("Style") {
                ChoiceChips(
                    choices = iconStylesVisible + if (spec.customInputLabel != null) {
                        listOf(IconStyleChoice(spec.customInputLabel, customChoiceKey))
                    } else {
                        emptyList()
                    },
                    selected = {
                        if (it is IconStyleChoice && it.key == customChoiceKey) {
                            customSelected
                        } else {
                            style.isSelected(ElementProperty.ICON_STYLE, it)
                        }
                    },
                    onSelect = {
                        if (it is IconStyleChoice && it.key == customChoiceKey) {
                            customInputError = false
                            customMinutes = if (customSelected) style.iconStyle.orEmpty() else "25"
                            showCustomDialog = true
                        } else {
                            onChange(ElementProperty.ICON_STYLE, it)
                        }
                    },
                )
            }
        }

        if (showCustomDialog) {
            AlertDialog(
                onDismissRequest = { showCustomDialog = false },
                title = { Text("Custom timer") },
                text = {
                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = {
                            customMinutes = it.filter(Char::isDigit).take(3)
                            customInputError = false
                        },
                        label = { Text("Minutes") },
                        supportingText = {
                            Text(if (customInputError) "Enter 1–180 minutes" else "")
                        },
                        isError = customInputError,
                        singleLine = true,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val minutes = customMinutes.toLongOrNull()
                            if (minutes == null || minutes !in 1L..180L) {
                                customInputError = true
                            } else {
                                onChange(
                                    ElementProperty.ICON_STYLE,
                                    IconStyleChoice("Custom", minutes.toString()),
                                )
                                showCustomDialog = false
                            }
                        },
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
                },
            )
        }
    }
}

/** Hide "Default" chips: unset / built-in values stay internal. */
private fun List<StyleChoice>.withoutDefaultLabel(): List<StyleChoice> =
    filterNot { it.label.equals("Default", ignoreCase = true) }

@Composable
private fun PropertyRow(label: String, content: @Composable () -> Unit) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, style = typography.subtitle, color = colors.textSecondary)
        content()
    }
}

@Composable
private fun BackgroundSection(
    presets: List<ColorChoice>,
    color: Int,
    onColorChange: (Int) -> Unit,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .cardDecoration()
            .border(1.dp, colors.cardBorder, shape)
            .padding(16.dp),
    ) {
        Text(text = "Background", style = typography.cardTitle, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(12.dp))
        ElementColorPicker(
            color = color,
            presets = presets,
            onColorChange = onColorChange,
        )
    }
}

@Composable
private fun ChoiceChips(
    choices: List<StyleChoice>,
    selected: (StyleChoice) -> Boolean,
    onSelect: (StyleChoice) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        choices.forEach { choice ->
            StyleChip(
                choice = choice,
                selected = selected(choice),
                onClick = { onSelect(choice) },
            )
        }
    }
}

@Composable
private fun StyleChip(
    choice: StyleChoice,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val shape = RoundedCornerShape(999.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.primary.copy(alpha = 0.16f) else colors.chipUnselected)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.primary else colors.cardBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (choice is ColorChoice) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (isTransparent(choice.color)) Color.Transparent else Color(choice.color))
                    .border(1.dp, colors.textMuted, CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = choice.label,
            style = typography.chip,
            color = if (selected) colors.primary else colors.chipUnselectedText,
        )
    }
}

private val APPLY_GREEN = Color(0xFF7ADBA8)

/** Flat button with its own colors: filled, or outlined when [border] is set. */
@Composable
private fun ActionButton(
    text: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    border: Color? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.controlRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(AppTheme.dimensions.buttonHeight)
            .clip(shape)
            .background(container)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(
            text = text,
            style = AppTheme.typography.button,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}
