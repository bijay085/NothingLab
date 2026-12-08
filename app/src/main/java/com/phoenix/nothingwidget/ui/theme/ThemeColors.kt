package com.phoenix.nothingwidget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ThemeColors(
    val background: Color,
    val backgroundMuted: Color,
    val surface: Color,
    val card: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val primaryEnd: Color,
    val secondary: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val onPrimary: Color,
    val chipUnselected: Color,
    val chipUnselectedText: Color,
    val previewSurface: Color,
    val cardBorder: Color,
    val previewBorder: Color,
    val shadow: Color,
    val patternPrimary: Color,
    val patternSecondary: Color,
    val isDark: Boolean,
) {
    companion object {
        val NothingPremium = ThemeColors(
            background = Color(0xFF171A23),
            backgroundMuted = Color(0xFF1D202A),
            surface = Color(0xFF20242F),
            card = Color(0xFF252A36),
            surfaceVariant = Color(0xFF2D3341),
            primary = Color(0xFF7C6CFF),
            primaryEnd = Color(0xFF7C6CFF),
            secondary = Color(0xFF9B8CFF),
            accent = Color(0xFF5B8CFF),
            textPrimary = Color(0xFFF7F3EA),
            textSecondary = Color(0xFFD0CCBF),
            textMuted = Color(0xFF9D9A91),
            divider = Color(0xFF3A404D),
            onPrimary = Color(0xFFFFFDF8),
            chipUnselected = Color(0xFF2D3341),
            chipUnselectedText = Color(0xFFD0CCBF),
            previewSurface = Color(0xFF20242F),
            cardBorder = Color(0xFF3A404D),
            previewBorder = Color(0xFF414856),
            shadow = Color(0xFF000000),
            patternPrimary = Color(0xFF7C6CFF),
            patternSecondary = Color(0xFF5B8CFF),
            isDark = true,
        )

        val StudioClean = ThemeColors(
            background = Color(0xFFFAF9F4),
            backgroundMuted = Color(0xFFF3F1EA),
            surface = Color(0xFFFFFDF8),
            card = Color(0xFFFFFDF8),
            surfaceVariant = Color(0xFFF1EFE8),
            primary = Color(0xFF6E63FF),
            primaryEnd = Color(0xFF6E63FF),
            secondary = Color(0xFF8B7DFF),
            accent = Color(0xFF5B8CFF),
            textPrimary = Color(0xFF25252A),
            textSecondary = Color(0xFF6F6C65),
            textMuted = Color(0xFF99958C),
            divider = Color(0xFFE2DED4),
            onPrimary = Color(0xFFFFFDF8),
            chipUnselected = Color(0xFFF1EFE8),
            chipUnselectedText = Color(0xFF6F6C65),
            previewSurface = Color(0xFFF5F2EB),
            cardBorder = Color(0xFFE4E0D6),
            previewBorder = Color(0xFFE0DCD2),
            shadow = Color(0xFF94A3B8),
            patternPrimary = Color(0xFF6E63FF),
            patternSecondary = Color(0xFF94A3B8),
            isDark = false,
        )

        fun forMode(mode: AppThemeMode): ThemeColors = when (mode) {
            AppThemeMode.NOTHING_PREMIUM -> NothingPremium
            AppThemeMode.STUDIO_CLEAN -> StudioClean
        }
    }
}

val LocalAppThemeColors = staticCompositionLocalOf { ThemeColors.NothingPremium }
