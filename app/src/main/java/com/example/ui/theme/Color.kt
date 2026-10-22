package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.ThemePalette

// Shared Dark Backgrounds & Surfaces (sleek dark aesthetic based on user UI reference)
val DarkBackground = Color(0xFF111215)
val DarkSurface = Color(0xFF181A1F)
val DarkSurfaceVariant = Color(0xFF22242B)
val DarkCard = Color(0xFF1E2026)
val DarkCardBorder = Color(0xFF2A2D35)
val DarkTextPrimary = Color(0xFFEDEDEE)
val DarkTextSecondary = Color(0xFFA0A3AD)
val DarkTextMuted = Color(0xFF6B707E)

// Shared Light Backgrounds & Surfaces
val LightBackground = Color(0xFFF7F8FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF0F4)
val LightCard = Color(0xFFFFFFFF)
val LightCardBorder = Color(0xFFE2E4E9)
val LightTextPrimary = Color(0xFF1A1C20)
val LightTextSecondary = Color(0xFF5F6368)
val LightTextMuted = Color(0xFF8C9099)

// Palette Specific Accent Definitions
data class PaletteColors(
    val primary: Color,
    val primaryContainerDark: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerDark: Color,
    val onPrimaryContainerLight: Color
)

fun getPaletteColors(palette: ThemePalette): PaletteColors {
    return when (palette) {
        ThemePalette.SAFFRON -> PaletteColors(
            primary = Color(0xFFE5733F), // Warm Saffron (matches reference "Done" button)
            primaryContainerDark = Color(0xFF402216),
            primaryContainerLight = Color(0xFFFFDBCF),
            onPrimaryContainerDark = Color(0xFFFFCCBA),
            onPrimaryContainerLight = Color(0xFF401608)
        )
        ThemePalette.BLUE_GRAY -> PaletteColors(
            primary = Color(0xFF5B92E5),
            primaryContainerDark = Color(0xFF252830),
            primaryContainerLight = Color(0xFFE8ECF0),
            onPrimaryContainerDark = Color(0xFFC7DBFC),
            onPrimaryContainerLight = Color(0xFF1A1C20)
        )
        ThemePalette.RED_GRAY -> PaletteColors(
            primary = Color(0xFFE05D5D),
            primaryContainerDark = Color(0xFF3E1A1E),
            primaryContainerLight = Color(0xFFFFDAD9),
            onPrimaryContainerDark = Color(0xFFFFB3B3),
            onPrimaryContainerLight = Color(0xFF410006)
        )
        ThemePalette.YELLOW_GRAY -> PaletteColors(
            primary = Color(0xFFE6B83B),
            primaryContainerDark = Color(0xFF3F3314),
            primaryContainerLight = Color(0xFFFFEFA7),
            onPrimaryContainerDark = Color(0xFFFFE082),
            onPrimaryContainerLight = Color(0xFF3B2F00)
        )
        ThemePalette.GREEN_GRAY -> PaletteColors(
            primary = Color(0xFF5EAA78),
            primaryContainerDark = Color(0xFF1A3824),
            primaryContainerLight = Color(0xFFD0F0D8),
            onPrimaryContainerDark = Color(0xFFAFE0BE),
            onPrimaryContainerLight = Color(0xFF003916)
        )
        ThemePalette.PINK_GRAY -> PaletteColors(
            primary = Color(0xFFDE6A9B),
            primaryContainerDark = Color(0xFF3D1929),
            primaryContainerLight = Color(0xFFFFD8E7),
            onPrimaryContainerDark = Color(0xFFFFB0D0),
            onPrimaryContainerLight = Color(0xFF3B0721)
        )
        ThemePalette.PURPLE_GRAY -> PaletteColors(
            primary = Color(0xFFA377D8),
            primaryContainerDark = Color(0xFF2E1C44),
            primaryContainerLight = Color(0xFFEDDCFF),
            onPrimaryContainerDark = Color(0xFFD9B9FF),
            onPrimaryContainerLight = Color(0xFF2B0053)
        )
        ThemePalette.SLATE_GRAY -> PaletteColors(
            primary = Color(0xFF8E9CA8),
            primaryContainerDark = Color(0xFF242C33),
            primaryContainerLight = Color(0xFFDDE3E8),
            onPrimaryContainerDark = Color(0xFFC5D1DC),
            onPrimaryContainerLight = Color(0xFF182026)
        )
        ThemePalette.LIGHT_GRAY -> PaletteColors(
            primary = Color(0xFFB0BAC5),
            primaryContainerDark = Color(0xFF2A2E35),
            primaryContainerLight = Color(0xFFE8ECF0),
            onPrimaryContainerDark = Color(0xFFD6DEE5),
            onPrimaryContainerLight = Color(0xFF1C2025)
        )
    }
}
