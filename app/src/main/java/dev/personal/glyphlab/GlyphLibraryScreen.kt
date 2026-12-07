package dev.personal.glyphlab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoenix.nothingwidget.ui.components.PrimaryActionButton
import com.phoenix.nothingwidget.ui.components.SecondaryActionButton
import com.phoenix.nothingwidget.ui.components.ThemeToggleIcon
import com.phoenix.nothingwidget.ui.components.WidgetTagRow
import com.phoenix.nothingwidget.ui.components.cardDecoration
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.ui.theme.AppThemeMode

private val ORIENTATION_SENSITIVE_IDS = setOf("battery", "volume", "day_progress")

@Composable
fun GlyphLibraryScreen(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    dynamicRevision: Int,
    selectedId: String,
    pattern: PixelPattern,
    customPattern: PixelPattern,
    pendingImportPattern: PixelPattern?,
    brightness: Int,
    connected: Boolean,
    glyphEnabled: Boolean,
    alwaysOnActive: Boolean?,
    statusText: String,
    continuousRotation: Boolean,
    chargingBlinkIntervalSec: Int,
    onPatternSelected: (String) -> Unit,
    onPreviewDesign: (String) -> Unit,
    onBrightnessChanged: (Int) -> Unit,
    onChargingBlinkIntervalChanged: (Int) -> Unit,
    onRotatePattern: () -> Unit,
    onContinuousRotationChanged: (Boolean) -> Unit,
    onShowPattern: () -> Unit,
    onOpenGlyphSettings: () -> Unit,
    onStopPreview: () -> Unit,
    onEditCustom: () -> Unit,
    onImportImage: () -> Unit,
    onApplyImportedImage: (PixelPattern) -> Unit,
    onDismissImportedImage: () -> Unit,
    onOpenToySettings: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val selected = GlyphPatterns.entries.first { it.id == selectedId }
    var showControls by rememberSaveable { mutableStateOf(false) }
    var showBatteryBlinkSettings by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = dimensions.large)
            .padding(top = dimensions.small, bottom = dimensions.large * 2),
        verticalArrangement = Arrangement.spacedBy(dimensions.itemSpacing),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Rear Glyph", style = AppTheme.typography.title, color = colors.textPrimary, modifier = Modifier.weight(1f))
            TextButton(onClick = onImportImage) {
                Text("Import", style = AppTheme.typography.button, color = colors.primary)
            }
            IconButton(onClick = { showControls = true }, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            ThemeToggleIcon(
                themeMode = themeMode,
                onToggle = {
                    onThemeModeChange(
                        when (themeMode) {
                            AppThemeMode.NOTHING_PREMIUM -> AppThemeMode.STUDIO_CLEAN
                            AppThemeMode.STUDIO_CLEAN -> AppThemeMode.NOTHING_PREMIUM
                        },
                    )
                },
            )
        }
        Text(
            "Choose what appears on the back of your phone.",
            style = AppTheme.typography.subtitle,
            color = colors.textSecondary,
        )

        GlyphCatalogCard(
            title = selected.title,
            pattern = pattern,
            tags = buildList {
                add("Selected design")
                add(if (!glyphEnabled) "Glyph disabled" else if (connected) "Previewing" else "Not showing")
                if (continuousRotation) add("Rotating")
                if (selectedId == "custom") add("Imported")
            },
            selected = true,
            secondaryAction = if (selectedId == "custom") "Edit" to onEditCustom else null,
            primaryAction = when {
                !glyphEnabled -> "Enable Glyph"
                connected -> "Refresh preview"
                else -> "Preview"
            } to if (glyphEnabled) onShowPattern else onOpenGlyphSettings,
        )

        Text(
            text = statusText,
            style = AppTheme.typography.subtitle,
            color = if (glyphEnabled) colors.textSecondary else colors.primary,
        )

        if (connected) {
            SecondaryActionButton(
                text = "Stop preview",
                onClick = onStopPreview,
                modifier = Modifier.fillMaxWidth(),
                accent = false,
            )
        }

        Spacer(Modifier.height(4.dp))
        Text("Choose a design", style = AppTheme.typography.section, color = colors.textPrimary)

        val selectableEntries = GlyphPatterns.entries.filterNot { it.id == "custom" }
        val categories = remember(selectableEntries) {
            listOf("All") + selectableEntries.map { it.category }.distinct()
        }
        var selectedCategory by rememberSaveable { mutableStateOf("All") }

        CategoryChipRow(
            categories = categories,
            selected = selectedCategory,
            onSelected = { selectedCategory = it },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(0.dp),
        )

        selectableEntries
            .filter { selectedCategory == "All" || it.category == selectedCategory }
            .groupBy { it.category }
            .forEach { (category, entriesInCategory) ->
                if (selectedCategory == "All") {
                    Text(category, style = AppTheme.typography.cardTitle, color = colors.textSecondary)
                }
                entriesInCategory.forEach { entry ->
                    // Static shapes are built once and reused; only the dynamic ones (battery,
                    // clock, etc.) rebuild when their revision ticks. Otherwise every unrelated
                    // recomposition here (a slider drag, a chip tap) would redo the geometry for
                    // all ~90 patterns, which is exactly what made selection feel laggy.
                    val itemPattern = remember(entry.id, if (entry.id in ORIENTATION_SENSITIVE_IDS) dynamicRevision else -1) {
                        GlyphPatterns.build(entry.id, context)
                    }
                    GlyphCatalogCard(
                        title = entry.title,
                        pattern = itemPattern,
                        tags = when (entry.id) {
                            "battery" -> listOf(
                                "${DynamicGlyphPatterns.batteryPercent(context)}% battery",
                                "8 levels",
                                "Dynamic",
                            )
                            "volume" -> listOf("Live volume", "Dynamic")
                            "day_progress" -> listOf("Live day progress", "Dynamic")
                            else -> listOf("${itemPattern.encode().count { it == '1' }} pixels")
                        } + if (entry.id == selectedId) listOf("Selected") else emptyList(),
                        selected = entry.id == selectedId,
                        secondaryAction = "Preview" to { onPreviewDesign(entry.id) },
                        primaryAction = (if (entry.id == selectedId) "Selected" else "Select") to {
                            onPatternSelected(entry.id)
                        },
                        primaryEnabled = entry.id != selectedId,
                        extraAction = when (entry.id) {
                            "battery" -> "Blink settings" to { showBatteryBlinkSettings = true }
                            else -> null
                        },
                    )
                }
            }
    }

    if (showControls) {
        Dialog(
            onDismissRequest = { showControls = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
                verticalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Text("Settings", style = AppTheme.typography.section, color = colors.textPrimary)
                Text("Brightness", style = AppTheme.typography.subtitle, color = colors.textSecondary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$brightness%",
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.width(56.dp),
                    )
                    Slider(
                        value = brightness.toFloat(),
                        onValueChange = { onBrightnessChanged(it.toInt().coerceIn(1, 100)) },
                        valueRange = 1f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.divider,
                        ),
                    )
                }
                SecondaryActionButton("Rotate once", onRotatePattern, Modifier.fillMaxWidth())
                if (selectedId !in ORIENTATION_SENSITIVE_IDS) {
                    SettingsToggleRow(
                        label = "Rotate continuously",
                        checked = continuousRotation,
                        onCheckedChange = onContinuousRotationChanged,
                    )
                } else {
                    Text(
                        "Rotation isn't offered for \"${selected.title}\" - its orientation matters.",
                        style = AppTheme.typography.subtitle,
                        color = colors.textSecondary,
                    )
                }
                // This mirrors Nothing OS's own Always-on Glyph Toy state; it can't be switched
                // from here, only from the system's toy picker. The switch is read-only display
                // of the real OS status - only the text below navigates to that picker.
                SettingsToggleRow(
                    label = "Always on",
                    checked = alwaysOnActive == true,
                    onCheckedChange = {},
                    interactive = false,
                )
                Text(
                    when (alwaysOnActive) {
                        true -> "Active - controlled by Nothing OS. Tap to change the design there."
                        false -> "Inactive - tap to open Nothing OS's Always-on Glyph Toy picker."
                        null -> "Status unavailable - tap to try opening Nothing OS's picker anyway."
                    },
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                    modifier = Modifier.clickable { onOpenToySettings() },
                )
            }
        }
    }

    if (showBatteryBlinkSettings) {
        Dialog(
            onDismissRequest = { showBatteryBlinkSettings = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
                verticalArrangement = Arrangement.spacedBy(dimensions.medium),
            ) {
                Text("Charging blink", style = AppTheme.typography.section, color = colors.textPrimary)
                Text(
                    "How often the charging bolt pulses on the battery design.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${chargingBlinkIntervalSec}s",
                        style = AppTheme.typography.cardTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.width(56.dp),
                    )
                    Slider(
                        value = chargingBlinkIntervalSec.toFloat(),
                        onValueChange = { onChargingBlinkIntervalChanged(it.toInt().coerceIn(15, 180)) },
                        valueRange = 15f..180f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.divider,
                        ),
                    )
                }
            }
        }
    }

    val importPattern = pendingImportPattern
    if (importPattern != null) {
        Dialog(
            onDismissRequest = onDismissImportedImage,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(dimensions.cornerRadius))
                    .padding(dimensions.large),
            ) {
                Text("Image preview", style = AppTheme.typography.section, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Review the converted 13 × 13 pattern before applying it.",
                    style = AppTheme.typography.subtitle,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(dimensions.large))
                AndroidView(
                    factory = { GlyphGridView(it) },
                    update = { it.pattern = importPattern },
                    modifier = Modifier.size(220.dp),
                )
                Spacer(Modifier.height(dimensions.large))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = "Cancel",
                        onClick = onDismissImportedImage,
                        modifier = Modifier.weight(1f),
                        accent = false,
                    )
                    PrimaryActionButton(
                        text = "Apply image",
                        onClick = { onApplyImportedImage(importPattern) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlyphCatalogCard(
    title: String,
    pattern: PixelPattern,
    tags: List<String>,
    selected: Boolean,
    secondaryAction: Pair<String, () -> Unit>?,
    primaryAction: Pair<String, () -> Unit>,
    primaryEnabled: Boolean = true,
    extraAction: Pair<String, () -> Unit>? = null,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val shape = RoundedCornerShape(dimensions.cornerRadius)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 5.dp else 8.dp,
                shape = shape,
                ambientColor = colors.shadow.copy(alpha = if (colors.isDark) 0.20f else 0.10f),
                spotColor = colors.shadow.copy(alpha = if (colors.isDark) 0.26f else 0.12f),
            )
            .clip(shape)
            .background(colors.card)
            .cardDecoration()
            .border(1.dp, if (selected) colors.primary else colors.cardBorder, shape)
            .padding(dimensions.cardPadding),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            AndroidView(
                factory = { GlyphGridView(it) },
                update = { it.pattern = pattern },
                modifier = Modifier.size(dimensions.previewSize),
            )
            Spacer(Modifier.width(dimensions.medium))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = AppTheme.typography.cardTitle, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                WidgetTagRow(tags)
            }
        }
        Spacer(Modifier.height(dimensions.medium))
        if (secondaryAction != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryActionButton(
                    text = secondaryAction.first,
                    onClick = secondaryAction.second,
                    modifier = Modifier.weight(1f),
                )
                PrimaryActionButton(
                    text = primaryAction.first,
                    onClick = primaryAction.second,
                    modifier = Modifier.weight(1f),
                    enabled = primaryEnabled,
                )
            }
        } else {
            PrimaryActionButton(
                text = primaryAction.first,
                onClick = primaryAction.second,
                modifier = Modifier.fillMaxWidth(),
                enabled = primaryEnabled,
            )
        }
        if (extraAction != null) {
            TextButton(onClick = extraAction.second, modifier = Modifier.fillMaxWidth()) {
                Text(extraAction.first, style = AppTheme.typography.button, color = colors.primary)
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    interactive: Boolean = true,
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = AppTheme.typography.subtitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = if (interactive) onCheckedChange else null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.primary,
                uncheckedTrackColor = colors.divider,
            ),
        )
    }
}
