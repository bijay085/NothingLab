package com.phoenix.nothingwidget.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeMode {
    NOTHING_PREMIUM,
    STUDIO_CLEAN,
    ;

    companion object {
        fun fromStorage(value: String?): AppThemeMode {
            return entries.firstOrNull { it.name == value } ?: NOTHING_PREMIUM
        }
    }
}

@Composable
fun NothingWidgetTheme(
    themeMode: AppThemeMode = AppThemeMode.NOTHING_PREMIUM,
    content: @Composable () -> Unit,
) {
    val colors = remember(themeMode) { ThemeColors.forMode(themeMode) }
    val typography = remember(themeMode) { ThemeTypography.forMode(themeMode) }
    val dimensions = ThemeDimensions.Default

    // Every Material role is mapped explicitly, including the surface containers used by dialogs,
    // menus, text fields and switches, so no default purple-tinted Material color leaks through.
    val colorScheme = remember(colors) {
        val base = if (colors.isDark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.surfaceVariant,
            onPrimaryContainer = colors.textPrimary,
            inversePrimary = colors.onPrimary,
            secondary = colors.secondary,
            onSecondary = colors.onPrimary,
            secondaryContainer = colors.surfaceVariant,
            onSecondaryContainer = colors.textPrimary,
            tertiary = colors.accent,
            onTertiary = colors.onPrimary,
            tertiaryContainer = colors.surfaceVariant,
            onTertiaryContainer = colors.textPrimary,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceVariant,
            onSurfaceVariant = colors.textSecondary,
            surfaceTint = colors.surface,
            inverseSurface = colors.textPrimary,
            inverseOnSurface = colors.background,
            error = colors.alert,
            onError = colors.onPrimary,
            errorContainer = colors.surfaceVariant,
            onErrorContainer = colors.alert,
            outline = colors.divider,
            outlineVariant = colors.cardBorder,
            scrim = colors.shadow,
            surfaceBright = colors.surfaceVariant,
            surfaceDim = colors.background,
            surfaceContainerLowest = colors.background,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.card,
            surfaceContainerHigh = colors.card,
            surfaceContainerHighest = colors.surfaceVariant,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.enableEdgeToEdge(window)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !colors.isDark
                isAppearanceLightNavigationBars = !colors.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAppThemeColors provides colors,
        LocalAppThemeTypography provides typography,
        LocalAppThemeDimensions provides dimensions,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}

/** Convenience accessors for composables. */
object AppTheme {
    val colors: ThemeColors
        @Composable
        get() = LocalAppThemeColors.current

    val typography: ThemeTypography
        @Composable
        get() = LocalAppThemeTypography.current

    val dimensions: ThemeDimensions
        @Composable
        get() = LocalAppThemeDimensions.current
}
