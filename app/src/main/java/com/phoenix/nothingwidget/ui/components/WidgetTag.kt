package com.phoenix.nothingwidget.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.AppTheme

@Composable
fun WidgetTag(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val dimensions = AppTheme.dimensions
    val shape = RoundedCornerShape(dimensions.tagRadius)

    // Highlighted tags get a soft inverse tint; the rest are just a hairline outline.
    val background = if (accent) colors.primary.copy(alpha = if (colors.isDark) 0.12f else 0.08f) else Color.Transparent
    val borderColor = if (accent) colors.primary.copy(alpha = if (colors.isDark) 0.35f else 0.30f) else colors.divider
    val content = if (accent) colors.textPrimary else colors.textSecondary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(dimensions.hairline, borderColor, shape)
            .defaultMinSize(minHeight = 22.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = typography.tag,
            color = content,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetTagRow(
    tags: List<String>,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        tags.forEach { tag ->
            WidgetTag(
                label = tag,
                accent = tag.equals("New", ignoreCase = true) ||
                    tag.equals("Selected", ignoreCase = true) ||
                    tag.equals("Selected design", ignoreCase = true) ||
                    tag.equals("Active", ignoreCase = true) ||
                    tag.equals("Showing now", ignoreCase = true) ||
                    tag.equals("Enabled", ignoreCase = true),
            )
        }
    }
}
