package com.example.wasaeti.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Material 3 has an error colour but no success or warning slot, and this app needs
 * both (finished transfers, missing permissions, full storage). They live here and
 * are read through LocalMediaColors.
 */
@Immutable
data class MediaSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
)

val DarkSemanticColors = MediaSemanticColors(
    success = Color(0xFF4ADE80),
    onSuccess = Color(0xFF00210F),
    successContainer = Color(0xFF11331F),
    warning = Color(0xFFFFC24B),
    onWarning = Color(0xFF2A1B00),
    warningContainer = Color(0xFF3A2C08),
)

val LightSemanticColors = MediaSemanticColors(
    success = Color(0xFF1B7F45),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFDFF6E6),
    warning = Color(0xFF8A5A00),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFF0D2),
)

val LocalMediaColors = staticCompositionLocalOf { DarkSemanticColors }
