package com.phoenix.nothingwidget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing and shape scale. Corners follow one scale (12dp controls, 16dp cards and sheets):
 * cards [cornerRadius], buttons [controlRadius], chips/tabs [chipRadius], tags [tagRadius].
 */
@Immutable
data class ThemeDimensions(
    val small: Dp = 6.dp,
    val medium: Dp = 12.dp,
    val large: Dp = 18.dp,
    val cardPadding: Dp = 16.dp,
    val cornerRadius: Dp = 16.dp,
    val controlRadius: Dp = 12.dp,
    val chipRadius: Dp = 999.dp,
    val tagRadius: Dp = 8.dp,
    val previewSize: Dp = 76.dp,
    val filterChipHeight: Dp = 32.dp,
    val filterChipSpacing: Dp = 6.dp,
    val iconButton: Dp = 36.dp,
    val buttonHeight: Dp = 42.dp,
    val headerToTabs: Dp = 10.dp,
    val tabsToContent: Dp = 18.dp,
    val itemSpacing: Dp = 12.dp,
    val hairline: Dp = 1.dp,
) {
    companion object {
        val Default = ThemeDimensions()
    }
}

val LocalAppThemeDimensions = staticCompositionLocalOf { ThemeDimensions.Default }

/** Height the floating bottom bar covers; scrolling screens add it as bottom padding so nothing hides behind the bar. */
object FloatingBarInset {
    var value by mutableStateOf(0.dp)
}
