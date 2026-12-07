package com.phoenix.nothingwidget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class ThemeDimensions(
    val small: Dp = 6.dp,
    val medium: Dp = 12.dp,
    val large: Dp = 18.dp,
    val cardPadding: Dp = 14.dp,
    val cornerRadius: Dp = 16.dp,
    val previewSize: Dp = 76.dp,
    val filterChipHeight: Dp = 34.dp,
    val filterChipSpacing: Dp = 8.dp,
    val iconButton: Dp = 36.dp,
    val buttonHeight: Dp = 40.dp,
    val headerToTabs: Dp = 10.dp,
    val tabsToContent: Dp = 18.dp,
    val itemSpacing: Dp = 12.dp,
) {
    companion object {
        val Default = ThemeDimensions()
    }
}

val LocalAppThemeDimensions = staticCompositionLocalOf { ThemeDimensions.Default }
