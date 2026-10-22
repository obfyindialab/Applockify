package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode
import com.example.model.ThemePalette

@Composable
fun ApplockifyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: ThemePalette = ThemePalette.BLUE_GRAY,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val paletteColors = getPaletteColors(palette)
    val onPrimaryColor = if (paletteColors.primary == Color.White || paletteColors.primary == Color(0xFFFFFFFF)) {
        Color(0xFF111215)
    } else {
        Color.White
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = paletteColors.primary,
            onPrimary = onPrimaryColor,
            primaryContainer = paletteColors.primaryContainerDark,
            onPrimaryContainer = paletteColors.onPrimaryContainerDark,
            background = DarkBackground,
            onBackground = DarkTextPrimary,
            surface = DarkSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkCardBorder,
            outlineVariant = DarkCardBorder.copy(alpha = 0.5f),
            secondary = paletteColors.primary.copy(alpha = 0.85f),
            onSecondary = onPrimaryColor,
            secondaryContainer = paletteColors.primaryContainerDark.copy(alpha = 0.7f),
            onSecondaryContainer = paletteColors.onPrimaryContainerDark
        )
    } else {
        lightColorScheme(
            primary = paletteColors.primary,
            onPrimary = onPrimaryColor,
            primaryContainer = paletteColors.primaryContainerLight,
            onPrimaryContainer = paletteColors.onPrimaryContainerLight,
            background = LightBackground,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightTextSecondary,
            outline = LightCardBorder,
            outlineVariant = LightCardBorder.copy(alpha = 0.5f),
            secondary = paletteColors.primary,
            onSecondary = onPrimaryColor,
            secondaryContainer = paletteColors.primaryContainerLight,
            onSecondaryContainer = paletteColors.onPrimaryContainerLight
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
