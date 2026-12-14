package com.example.wasaeti.domain.repositories

import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.domain.models.BackgroundTone
import com.example.wasaeti.domain.models.AccentTone
import com.example.wasaeti.domain.models.ThemeMode
import com.example.wasaeti.domain.models.ThemePalette
import kotlinx.coroutines.flow.Flow

/** User preferences that must survive a restart. */
interface SettingsRepository {
    val appearance: Flow<AppAppearance>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setPalette(palette: ThemePalette)

    suspend fun setAccent(accent: AccentTone)

    suspend fun setBackground(background: BackgroundTone)

    /** Back to the look the app shipped with: system mode, default palette, no overrides. */
    suspend fun resetAppearance()
}
