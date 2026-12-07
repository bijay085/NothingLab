package com.phoenix.nothingwidget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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
        private fun base(
            titleSize: androidx.compose.ui.unit.TextUnit = 24.sp,
            titleWeight: FontWeight = FontWeight.Bold,
        ) = ThemeTypography(
            title = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = titleWeight,
                fontSize = titleSize,
                lineHeight = 29.sp,
                letterSpacing = (-0.8).sp,
            ),
            subtitle = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.1.sp,
            ),
            section = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.3).sp,
            ),
            cardTitle = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.4).sp,
            ),
            category = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                letterSpacing = 0.1.sp,
            ),
            tag = TextStyle(
                fontFamily = SpaceMono,
                fontWeight = FontWeight.Normal,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.4.sp,
            ),
            chip = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.1.sp,
            ),
            button = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                letterSpacing = 0.1.sp,
            ),
        )

        val NothingPremium = base(
            titleSize = 24.sp,
            titleWeight = FontWeight.Bold,
        )

        val StudioClean = base(
            titleSize = 24.sp,
            titleWeight = FontWeight.SemiBold,
        )

        fun forMode(mode: AppThemeMode): ThemeTypography = when (mode) {
            AppThemeMode.NOTHING_PREMIUM -> NothingPremium
            AppThemeMode.STUDIO_CLEAN -> StudioClean
        }
    }
}

val LocalAppThemeTypography = staticCompositionLocalOf { ThemeTypography.NothingPremium }
