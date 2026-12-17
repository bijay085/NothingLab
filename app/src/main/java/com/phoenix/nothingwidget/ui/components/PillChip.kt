package com.phoenix.nothingwidget.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.phoenix.nothingwidget.ui.theme.AppTheme

/** Compact pill used by Glyph and Wallpaper filters so every tab row looks the same. */
@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Tab,
) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val dimensions = AppTheme.dimensions
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(dimensions.chipRadius)
    // Keep selection changes animated, but snap both colors when the palette itself switches.
    val (background, contentColor) = key(colors) {
        val animatedBackground by animateColorAsState(
            targetValue = if (selected) colors.primary else colors.chipUnselected,
            label = "pillChipBackground",
        )
        val animatedContent by animateColorAsState(
            targetValue = if (selected) colors.onPrimary else colors.chipUnselectedText,
            label = "pillChipContent",
        )
        animatedBackground to animatedContent
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(dimensions.filterChipHeight)
            .clip(shape)
            .background(background)
            .border(dimensions.hairline, if (selected) colors.primary else colors.divider, shape)
            .semantics { this.selected = selected }
            .clickable(role = role, onClick = {
                if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            })
            .padding(horizontal = 14.dp),
    ) {
        Text(text = label, style = typography.chip, color = contentColor)
    }
}
