package com.reda.media.domain.repositories

import com.reda.media.domain.models.ThemeMode
import kotlinx.coroutines.flow.Flow

/** User preferences that must survive a restart. */
interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}
