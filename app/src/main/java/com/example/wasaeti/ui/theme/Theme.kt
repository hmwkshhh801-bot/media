package com.example.wasaeti.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.utils.findActivity

/**
 * App theme. Everything visual comes from [appearance]: the mode, the palette, the
 * button colour and the background tone. The status and navigation bar icons are
 * flipped here so they stay readable in both modes.
 */
@Composable
fun MediaTheme(
    appearance: AppAppearance = AppAppearance.Default,
    content: @Composable () -> Unit,
) {
    val darkTheme = appearance.resolveDark(isSystemInDarkTheme())
    val colorScheme = appearanceColorScheme(appearance, darkTheme)
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalMediaColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MediaTypography,
            shapes = MediaShapes,
            content = content,
        )
    }
}
