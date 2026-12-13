package com.reda.media.domain.repositories

import com.reda.media.domain.models.AppAppearance
import com.reda.media.domain.models.BackgroundTone
import com.reda.media.domain.models.AccentTone
import com.reda.media.domain.models.ThemeMode
import com.reda.media.domain.models.ThemePalette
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
