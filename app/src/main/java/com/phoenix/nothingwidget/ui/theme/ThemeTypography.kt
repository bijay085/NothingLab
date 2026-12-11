package com.phoenix.nothingwidget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Type scale:
 * - System sans (Roboto on stock Android) for everything except the app title, which keeps
 *   Space Grotesk as branding.
 * - Space Mono for small technical labels (tags, chips, tabs), with wide tracking. Call sites
 *   show chip/tag labels in UPPERCASE ([String.uppercase]) for the Nothing "instrument" feel.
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
        private fun base(
            titleSize: TextUnit = 28.sp,
            titleWeight: FontWeight = FontWeight.SemiBold,
        ) = ThemeTypography(
            title = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = titleWeight,
                fontSize = titleSize,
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
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                letterSpacing = 0.sp,
            ),
            cardTitle = TextStyle(
                fontFamily = FontFamily.Default,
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
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                lineHeight = 17.sp,
                letterSpacing = 0.1.sp,
            ),
        )

        val NothingPremium = base()

        val StudioClean = base()

        fun forMode(mode: AppThemeMode): ThemeTypography = when (mode) {
            AppThemeMode.NOTHING_PREMIUM -> NothingPremium
            AppThemeMode.STUDIO_CLEAN -> StudioClean
        }
    }
}

val LocalAppThemeTypography = staticCompositionLocalOf { ThemeTypography.NothingPremium }
