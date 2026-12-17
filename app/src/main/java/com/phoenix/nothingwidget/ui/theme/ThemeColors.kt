package com.phoenix.nothingwidget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Soft charcoal / warm paper neutrals with a single violet accent.
 *
 * - [primary] is the *inverse* of the background (white on black, near-black on paper), so
 *   selected tabs/chips and primary buttons read as crisp high-contrast fills, and Glyph
 *   previews light up white like the real LEDs.
 * - [alert] (Nothing red) is reserved for warnings, destructive actions and the small brand dot.
 *   Never use it for large fills.
 * - Surfaces step up in small increments with hairline borders instead of heavy shadows.
 */
@Immutable
data class ThemeColors(
    val background: Color,
    val backgroundMuted: Color,
    val surface: Color,
    val card: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val alert: Color,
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
    val isDark: Boolean,
) {
    companion object {
            /** Soft charcoal with a single violet accent (never pure black). */
        val NothingPremium = ThemeColors(
            background = Color(0xFF211F30),
            backgroundMuted = Color(0xFF282638),
            surface = Color(0xFF2C2A41),
            card = Color(0xFF312F48),
            surfaceVariant = Color(0xFF3C3959),
            primary = Color(0xFF8478FF),
            secondary = Color(0xFFA196FF),
            accent = Color(0xFF5B8CFF),
            alert = Color(0xFFD71920),
            textPrimary = Color(0xFFF1EEFB),
            textSecondary = Color(0xFFD6D2E8),
            textMuted = Color(0xFFA7A2C2),
            divider = Color(0xFF433F60),
            onPrimary = Color(0xFFFFFFFF),
            chipUnselected = Color(0xFF3C3959),
            chipUnselectedText = Color(0xFFD6D2E8),
            previewSurface = Color(0xFF282638),
            cardBorder = Color(0xFF4A476C),
            previewBorder = Color(0xFF55527A),
            shadow = Color(0xFF000000),
            patternPrimary = Color(0xFF8478FF),
            isDark = true,
        )
        /** Warm paper with the same violet accent (never pure white). */
        val StudioClean = ThemeColors(
            background = Color(0xFFF8F4F8),
            backgroundMuted = Color(0xFFECE6F8),
            surface = Color(0xFFFBF9FE),
            card = Color(0xFFFBF9FE),
            surfaceVariant = Color(0xFFE9E3F4),
            primary = Color(0xFF6E63FF),
            secondary = Color(0xFF8B7DFF),
            accent = Color(0xFF5B8CFF),
            alert = Color(0xFFD71920),
            textPrimary = Color(0xFF1C1A2B),
            textSecondary = Color(0xFF615C74),
            textMuted = Color(0xFF8C87A1),
            divider = Color(0xFFE5DFF0),
            onPrimary = Color(0xFFFFFFFF),
            chipUnselected = Color(0xFFEAE4F5),
            chipUnselectedText = Color(0xFF615C74),
            previewSurface = Color(0xFFF1ECF8),
            cardBorder = Color(0xFFFFFFFF),
            previewBorder = Color(0xFFE3DCF1),
            shadow = Color(0xFF7466C8),
            patternPrimary = Color(0xFF6E63FF),
            isDark = false,
        )
        /** True black, monochrome surfaces for OLED screens. */
        val OledBlack = ThemeColors(
            background = Color(0xFF000000),
            backgroundMuted = Color(0xFF070709),
            surface = Color(0xFF0A0A0D),
            card = Color(0xFF101014),
            surfaceVariant = Color(0xFF1C1C22),
            primary = Color(0xFFF4F4F7),
            secondary = Color(0xFFC9C9D2),
            accent = Color(0xFF8AB4FF),
            alert = Color(0xFFE53940),
            textPrimary = Color(0xFFF5F5F7),
            textSecondary = Color(0xFFC7C7D0),
            textMuted = Color(0xFF8E8E99),
            divider = Color(0xFF26262D),
            onPrimary = Color(0xFF09090B),
            chipUnselected = Color(0xFF18181D),
            chipUnselectedText = Color(0xFFCFCFD8),
            previewSurface = Color(0xFF050507),
            cardBorder = Color(0xFF2C2C34),
            previewBorder = Color(0xFF34343D),
            shadow = Color(0xFF000000),
            patternPrimary = Color(0xFFFFFFFF),
            isDark = true,
        )
        fun forMode(mode: AppThemeMode): ThemeColors = when (mode) {
            AppThemeMode.FOLLOW_SYSTEM -> NothingPremium
            AppThemeMode.NOTHING_PREMIUM -> NothingPremium
            AppThemeMode.STUDIO_CLEAN -> StudioClean
            AppThemeMode.OLED_BLACK -> OledBlack
        }
    }
}

val LocalAppThemeColors = staticCompositionLocalOf { ThemeColors.NothingPremium }
