package com.phoenix.nothingwidget.ui.customization

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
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
import com.phoenix.nothingwidget.core.widget_config.WidgetStylePresetFile
import com.phoenix.nothingwidget.ui.components.BackButton
import com.phoenix.nothingwidget.ui.components.CustomizationScreenSkeleton
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.core.widget_config.isSelected
import com.phoenix.nothingwidget.core.widget_config.isTransparent
import com.phoenix.nothingwidget.core.widget_config.with
import com.phoenix.nothingwidget.ui.theme.AppTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var draft by rememberSaveable(customization.widgetId, stateSaver = WidgetDraftSaver) {
        mutableStateOf<WidgetCustomizationConfig?>(null)
    }
    val config = draft ?: saved
    if (config == null) {
        CustomizationScreenSkeleton(
            widgetName = widgetName,
            onBack = onBack,
        )
        return
    }

    var presetBusy by remember(customization) { mutableStateOf(false) }
    var saving by remember(customization) { mutableStateOf(false) }
    var refreshFailed by remember(customization) { mutableStateOf(false) }
    var discardChanges by rememberSaveable { mutableStateOf(false) }
    val changed = draft != null && config != saved
    val busy = saving || presetBusy

    fun closeEditor() {
        if (saving) return
        if (changed) discardChanges = true else onBack()
    }
    BackHandler(onBack = ::closeEditor)

    fun applyChanges(addWidget: Boolean = false) {
        if (saving || presetBusy) return
        saving = true
        scope.launch {
            try {
                val refreshed = if (changed || refreshFailed) {
                    WidgetCustomizationRepository.apply(context, customization, config)
                } else true
                draft = null
                refreshFailed = !refreshed
                when {
                    !refreshed -> Toast.makeText(context, "Style saved. Home-screen refresh failed.", Toast.LENGTH_LONG).show()
                    addWidget -> onAddToHome?.invoke()
                    else -> {
                        Toast.makeText(context, "$widgetName style saved", Toast.LENGTH_SHORT).show()
                        onApplied?.invoke()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Could not save widget style", Toast.LENGTH_LONG).show()
            } finally {
                saving = false
            }
        }
    }

    if (discardChanges) {
        AlertDialog(
            onDismissRequest = { discardChanges = false },
            title = { Text("Discard widget edits?") },
            text = { Text("Your saved home-screen style will stay as it is.") },
            confirmButton = {
                TextButton(onClick = {
                    draft = null
                    discardChanges = false
                    onBack()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { discardChanges = false }) { Text("Keep editing") }
            },
        )
    }

    var pendingPreset by remember(customization) { mutableStateOf<WidgetStylePresetFile.Loaded?>(null) }
    val savePreset = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            presetBusy = true
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt")
                        ?: error("Could not open the preset file.")
                    output.use { WidgetStylePresetFile.write(it, config) }
                }
                Toast.makeText(context, "Widget preset saved", Toast.LENGTH_SHORT).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Could not save widget preset", Toast.LENGTH_SHORT).show()
            } finally {
                presetBusy = false
            }
        }
    }
    val loadPreset = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            presetBusy = true
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Could not open the preset file.")
                    input.use { WidgetStylePresetFile.read(it, customization) }
                }
                if (loaded.defaultsUsed.isEmpty()) {
                    draft = loaded.config
                    Toast.makeText(context, "Preset loaded into preview", Toast.LENGTH_SHORT).show()
                } else {
                    pendingPreset = loaded
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Could not load widget preset", Toast.LENGTH_SHORT).show()
            } finally {
                presetBusy = false
            }
        }
    }

    pendingPreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { pendingPreset = null },
            title = { Text("Some preset options changed") },
            text = {
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    Text("This widget will use its current defaults for these options:")
                    Spacer(Modifier.height(8.dp))
                    preset.defaultsUsed.forEach { Text(it) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    draft = preset.config
                    pendingPreset = null
                }) { Text("Load preview") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPreset = null }) { Text("Cancel") }
            },
        )
    }

    // Header and preview stay pinned; only the options below scroll.
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(dimensions.medium),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensions.medium),
        ) {
            BackButton(onClick = ::closeEditor)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "CUSTOMIZE", style = typography.chip, color = colors.textMuted)
                Text(
                    text = widgetName,
                    style = typography.title.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        WidgetCustomizationPreview(
            customization = customization,
            config = config,
            modifier = Modifier.height(230.dp),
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
                    onColorChange = { if (!busy) draft = config.withBackground(it) },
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
                        if (!busy) draft = config.withElement(element.with(property, choice))
                    },
                    onColorChange = { argb ->
                        if (!busy) draft = config.withElement(element.copy(textColor = argb))
                    },
                    onReset = customization.defaults.element(spec.elementId).takeIf { it != element }?.let { default ->
                        { if (!busy) draft = config.withElement(default) }
                    },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(dimensions.small)) {
                ActionButton(
                    text = "Save preset",
                    container = colors.card,
                    content = colors.textPrimary,                    border = colors.cardBorder,
                    height = 40.dp,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    onClick = { savePreset.launch("nothing-lab-${customization.widgetId}.json") },
                )
                ActionButton(
                    text = "Load preset",
                    container = colors.card,
                    content = colors.textPrimary,                    border = colors.cardBorder,
                    height = 40.dp,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    onClick = { loadPreset.launch(arrayOf("application/json", "text/plain")) },
                )
                if (changed) ActionButton(
                    text = "Undo",
                    container = colors.card,
                    content = colors.textPrimary,                    border = colors.cardBorder,
                    height = 40.dp,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    onClick = { draft = null },
                )
            }
        }

        if (changed) {
            Text(
                text = "Applies to all widgets of this type.",
                color = colors.textSecondary,
                style = typography.subtitle,
            )
        }
        Row(
            modifier = Modifier.padding(bottom = dimensions.small),
            horizontalArrangement = Arrangement.spacedBy(dimensions.small),
        ) {
            ActionButton(
                text = when {
                    saving -> "Saving"
                    refreshFailed -> "Retry refresh"
                    else -> "Apply"
                },
                enabled = !busy && (changed || refreshFailed),
                container = colors.primary.copy(alpha = if (changed || refreshFailed) 1f else 0.45f),
                content = colors.onPrimary,
                modifier = Modifier.weight(1f),
                onClick = { applyChanges() },
            )
            if (onAddToHome != null) {
                ActionButton(
                    text = if (changed) "Apply & add" else "Add widget",
                    container = colors.card,
                    content = colors.textPrimary,
                    border = colors.cardBorder,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                    onClick = { applyChanges(addWidget = true) },
                )
            }
        }
    }
}

private val WidgetDraftSaver = Saver<WidgetCustomizationConfig?, Bundle>(
    save = { config ->
        config?.let { draft ->
            Bundle().apply {
                putString("widget", draft.widgetId)
                putInt("background", draft.backgroundColor)
                putBundle("elements", Bundle().apply {
                    for ((id, style) in draft.elements) {
                        putBundle(id, Bundle().apply {
                            putInt("color", style.textColor)
                            putString("font", style.fontFamily)
                            putInt("size", style.fontSize)
                            putString("weight", style.fontWeight)
                            putBoolean("enabled", style.enabled)
                            putString("icon", style.iconStyle)
                        })
                    }
                })
            }
        }
    },
    restore = { bundle ->
        val widgetId = bundle.getString("widget") ?: return@Saver null
        val elements = bundle.getBundle("elements") ?: return@Saver null
        WidgetCustomizationConfig(
            widgetId = widgetId,
            backgroundColor = bundle.getInt("background"),
            elements = elements.keySet().associateWith { id ->
                val style = requireNotNull(elements.getBundle(id))
                ElementStyleConfig(
                    elementId = id,
                    textColor = style.getInt("color"),
                    fontFamily = style.getString("font").orEmpty(),
                    fontSize = style.getInt("size"),
                    fontWeight = style.getString("weight") ?: ElementStyleConfig.FONT_WEIGHT_NORMAL,
                    enabled = style.getBoolean("enabled"),
                    iconStyle = style.getString("icon"),
                )
            },
        )
    },
)

@Composable
private fun ElementSectionCard(
    spec: ElementSpec,
    style: ElementStyleConfig,
    onChange: (ElementProperty, StyleChoice) -> Unit,
    onColorChange: (Int) -> Unit,
    onReset: (() -> Unit)?,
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
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = spec.title,
                style = typography.cardTitle.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (onReset != null) {
                Text(
                    text = "Reset",
                    style = typography.chip,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClick = onReset)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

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
            PropertyRow("Color", showLabel = spec.properties.size > 1) {
                ElementColorPicker(
                    color = style.textColor,
                    presets = spec.colorChoices.ifEmpty { StylePresets.textColors },
                    onColorChange = onColorChange,
                )
            }
        }
        if (ElementProperty.FONT in spec.properties && fontsVisible.isNotEmpty()) {
            PropertyRow("Font", showLabel = spec.properties.size > 1) {
                ChoiceChips(
                    choices = fontsVisible,
                    selected = { style.isSelected(ElementProperty.FONT, it) },
                    onSelect = { onChange(ElementProperty.FONT, it) },
                )
            }
        }
        if (ElementProperty.SIZE in spec.properties && sizesVisible.isNotEmpty()) {
            PropertyRow("Size", showLabel = spec.properties.size > 1) {
                ChoiceChips(
                    choices = sizesVisible,
                    selected = { style.isSelected(ElementProperty.SIZE, it) },
                    onSelect = { onChange(ElementProperty.SIZE, it) },
                )
            }
        }
        if (ElementProperty.ENABLED in spec.properties && togglesVisible.isNotEmpty()) {
            PropertyRow("Enable", showLabel = spec.properties.size > 1) {
                ChoiceChips(
                    choices = togglesVisible,
                    selected = { style.isSelected(ElementProperty.ENABLED, it) },
                    onSelect = { onChange(ElementProperty.ENABLED, it) },
                )
            }
        }
        if (ElementProperty.ICON_STYLE in spec.properties && iconStylesVisible.isNotEmpty()) {
            PropertyRow("Style", showLabel = spec.properties.size > 1) {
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
private fun PropertyRow(label: String, showLabel: Boolean = true, content: @Composable () -> Unit) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (showLabel) Text(text = label.uppercase(), style = typography.chip, color = colors.textMuted)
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
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = "Background",
            style = typography.cardTitle.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))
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
    val isSelected = selected

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(shape)
            .background(if (isSelected) colors.primary.copy(alpha = 0.16f) else colors.chipUnselected)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.primary else colors.cardBorder,
                shape = shape,
            )
            .semantics { this.selected = isSelected }
            .clickable(role = Role.RadioButton, onClick = onClick)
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
    height: Dp = AppTheme.dimensions.buttonHeight,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.controlRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(container)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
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
