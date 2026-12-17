package com.phoenix.nothingwidget.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeMode(val label: String, val description: String) {
    FOLLOW_SYSTEM("System", "Follow your phone"),
    NOTHING_PREMIUM("Dark", "Soft charcoal violet"),
    STUDIO_CLEAN("Light", "Warm paper lavender"),
    OLED_BLACK("OLED Black", "True black monochrome"),
    ;

    fun resolve(systemDark: Boolean): AppThemeMode = when (this) {
        FOLLOW_SYSTEM -> if (systemDark) NOTHING_PREMIUM else STUDIO_CLEAN
        else -> this
    }

    companion object {
        fun fromStorage(value: String?): AppThemeMode {
            return entries.firstOrNull { it.name == value } ?: FOLLOW_SYSTEM
        }
    }
}

@Composable
fun NothingWidgetTheme(
    themeMode: AppThemeMode = AppThemeMode.FOLLOW_SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedMode = remember(themeMode, systemDark) { themeMode.resolve(systemDark) }
    // Switch the palette in one pass. Animating the whole theme through CompositionLocals
    // recomposes every screen (including kept-alive tabs) on every frame and visibly stutters.
    val colors = remember(resolvedMode) { ThemeColors.forMode(resolvedMode) }
    val typography = ThemeTypography.Default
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
