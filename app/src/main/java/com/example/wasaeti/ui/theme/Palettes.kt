package com.example.wasaeti.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.wasaeti.domain.models.AccentTone
import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.domain.models.BackgroundTone
import com.example.wasaeti.domain.models.ThemeMode
import com.example.wasaeti.domain.models.ThemePalette

/**
 * Turns an [AppAppearance] into a Material 3 colour scheme. One place decides every
 * colour the app draws, so a new palette is a few constants here and nothing else.
 */
private data class PaletteColors(
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightTertiary: Color,
    val lightBackground: Color,
    val darkPrimary: Color,
    val darkSecondary: Color,
    val darkTertiary: Color,
    val darkBackground: Color,
)

private fun colorsOf(palette: ThemePalette): PaletteColors = when (palette) {
    ThemePalette.DEFAULT -> PaletteColors(
        lightPrimary = LightPrimary,
        lightSecondary = LightSecondary,
        lightTertiary = LightTertiary,
        lightBackground = LightBackground,
        darkPrimary = DarkPrimary,
        darkSecondary = DarkSecondary,
        darkTertiary = DarkTertiary,
        darkBackground = DarkBackground,
    )

    ThemePalette.OCEAN -> PaletteColors(
        lightPrimary = Color(0xFF0E7490),
        lightSecondary = Color(0xFF2563EB),
        lightTertiary = Color(0xFF0D9488),
        lightBackground = Color(0xFFF1F8FA),
        darkPrimary = Color(0xFF4FD1FF),
        darkSecondary = Color(0xFF7AA8FF),
        darkTertiary = Color(0xFF5EEAD4),
        darkBackground = Color(0xFF081219),
    )

    ThemePalette.FOREST -> PaletteColors(
        lightPrimary = Color(0xFF15803D),
        lightSecondary = Color(0xFF4D7C0F),
        lightTertiary = Color(0xFF0F766E),
        lightBackground = Color(0xFFF4FAF5),
        darkPrimary = Color(0xFF6EE7A8),
        darkSecondary = Color(0xFFBEF264),
        darkTertiary = Color(0xFF5EEAD4),
        darkBackground = Color(0xFF0A140D),
    )

    ThemePalette.SUNSET -> PaletteColors(
        lightPrimary = Color(0xFFC2410C),
        lightSecondary = Color(0xFFB45309),
        lightTertiary = Color(0xFFBE123C),
        lightBackground = Color(0xFFFDF7F2),
        darkPrimary = Color(0xFFFFB07A),
        darkSecondary = Color(0xFFFFD08A),
        darkTertiary = Color(0xFFFF8DA1),
        darkBackground = Color(0xFF17100B),
    )

    ThemePalette.ROSE -> PaletteColors(
        lightPrimary = Color(0xFFBE185D),
        lightSecondary = Color(0xFFA21CAF),
        lightTertiary = Color(0xFFDB2777),
        lightBackground = Color(0xFFFDF5F8),
        darkPrimary = Color(0xFFFF9EC4),
        darkSecondary = Color(0xFFF0ABFC),
        darkTertiary = Color(0xFFFFA8C8),
        darkBackground = Color(0xFF170C11),
    )

    ThemePalette.SLATE -> PaletteColors(
        lightPrimary = Color(0xFF475569),
        lightSecondary = Color(0xFF334155),
        lightTertiary = Color(0xFF0E7490),
        lightBackground = Color(0xFFF6F7F9),
        darkPrimary = Color(0xFFCBD5E1),
        darkSecondary = Color(0xFF94A3B8),
        darkTertiary = Color(0xFF7DD3FC),
        darkBackground = Color(0xFF0F1115),
    )
}

/** True when the appearance should draw dark right now. */
fun AppAppearance.resolveDark(systemInDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemInDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** The colour of one palette in the current mode, used by the settings swatches. */
fun ThemePalette.previewColor(dark: Boolean): Color =
    colorsOf(this).let { if (dark) it.darkPrimary else it.lightPrimary }

/** The button colour a tone produces in the current mode, for the settings swatches. */
fun AccentTone.previewColor(dark: Boolean, palette: ThemePalette): Color =
    if (this == AccentTone.DEFAULT) {
        palette.previewColor(dark)
    } else {
        Color(if (dark) this.dark else this.light)
    }

/** The background a tone produces in the current mode, for the settings swatches. */
fun BackgroundTone.previewColor(dark: Boolean, palette: ThemePalette): Color {
    if (this != BackgroundTone.DEFAULT) {
        return Color(if (dark) this.dark else this.light)
    }
    val colors = colorsOf(palette)
    return if (dark) colors.darkBackground else colors.lightBackground
}

fun appearanceColorScheme(appearance: AppAppearance, dark: Boolean): ColorScheme {
    val palette = colorsOf(appearance.palette)
    val background = appearance.background.previewColor(dark, appearance.palette)
    val accent = appearance.accent.previewColor(dark, appearance.palette)

    return if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF0B0E14),
            primaryContainer = lerp(accent, Color.Black, 0.68f),
            onPrimaryContainer = lerp(accent, Color.White, 0.72f),
            secondary = palette.darkSecondary,
            onSecondary = Color(0xFF0B0E14),
            tertiary = palette.darkTertiary,
            onTertiary = Color(0xFF0B0E14),
            background = background,
            onBackground = Color(0xFFE8EAF2),
            surface = lerp(background, Color.White, 0.05f),
            onSurface = Color(0xFFE8EAF2),
            surfaceVariant = lerp(background, Color.White, 0.10f),
            onSurfaceVariant = Color(0xFFA7AEC1),
            surfaceContainer = lerp(background, Color.White, 0.07f),
            surfaceContainerHigh = lerp(background, Color.White, 0.12f),
            outline = lerp(background, Color.White, 0.24f),
            outlineVariant = lerp(background, Color.White, 0.14f),
            error = Color(0xFFFF6B6B),
            onError = Color(0xFF2B0000),
            errorContainer = Color(0xFF3A1111),
            onErrorContainer = Color(0xFFFFD9D9),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = lerp(accent, Color.White, 0.82f),
            onPrimaryContainer = lerp(accent, Color.Black, 0.42f),
            secondary = palette.lightSecondary,
            onSecondary = Color.White,
            tertiary = palette.lightTertiary,
            onTertiary = Color.White,
            background = background,
            onBackground = Color(0xFF14161F),
            surface = lerp(background, Color.White, 0.75f),
            onSurface = Color(0xFF14161F),
            surfaceVariant = lerp(background, Color.Black, 0.05f),
            onSurfaceVariant = Color(0xFF565C6E),
            surfaceContainer = lerp(background, Color.White, 0.55f),
            surfaceContainerHigh = lerp(background, Color.White, 0.35f),
            outline = lerp(background, Color.Black, 0.20f),
            outlineVariant = lerp(background, Color.Black, 0.10f),
            error = Color(0xFFC62828),
            onError = Color.White,
            errorContainer = Color(0xFFFBE3E3),
            onErrorContainer = Color(0xFF5C0F0F),
        )
    }
}
