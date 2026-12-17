package com.phoenix.nothingwidget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Type scale:
 * - Space Grotesk for titles, section headings, card titles and buttons.
 * - System sans for compact body, metadata, chips and tags.
 * - Call sites show chip and tag labels in uppercase where needed.
 */
@Immutable
data class ThemeTypography(
    val title: TextStyle,
    val subtitle: TextStyle,
    val section: TextStyle,
    val cardTitle: TextStyle,
    val category: TextStyle,
    val tag: TextStyle,
    val chip: TextStyle,
    val button: TextStyle,
) {
    companion object {
        val Default = ThemeTypography(
            title = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.5).sp,
            ),
            subtitle = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                letterSpacing = 0.sp,
            ),
            section = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                letterSpacing = 0.sp,
            ),
            cardTitle = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                letterSpacing = 0.sp,
            ),
            category = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                letterSpacing = 0.sp,
            ),
            tag = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                letterSpacing = 0.2.sp,
            ),
            chip = TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.1.sp,
            ),
            button = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                lineHeight = 17.sp,
                letterSpacing = 0.1.sp,
            ),
        )
    }
}

val LocalAppThemeTypography = staticCompositionLocalOf { ThemeTypography.Default }
