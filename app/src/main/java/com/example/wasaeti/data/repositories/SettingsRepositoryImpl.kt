package com.example.wasaeti.data.repositories

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.example.wasaeti.data.datastore.SettingsKeys
import com.example.wasaeti.domain.models.AccentTone
import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.domain.models.BackgroundTone
import com.example.wasaeti.domain.models.ThemeMode
import com.example.wasaeti.domain.models.ThemePalette
import com.example.wasaeti.domain.repositories.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Preferences live in one DataStore file inside the app's private storage. A read
 * failure falls back to defaults instead of crashing the UI.
 */
@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val appearance: Flow<AppAppearance> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences ->
            AppAppearance(
                mode = preferences[SettingsKeys.THEME_MODE]
                    ?.let { saved -> ThemeMode.entries.firstOrNull { it.name == saved } }
                    ?: ThemeMode.SYSTEM,
                palette = ThemePalette.fromId(preferences[SettingsKeys.THEME_PALETTE]),
                accent = AccentTone.fromId(preferences[SettingsKeys.THEME_ACCENT]),
                background = BackgroundTone.fromId(preferences[SettingsKeys.THEME_BACKGROUND]),
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[SettingsKeys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setPalette(palette: ThemePalette) {
        dataStore.edit { preferences ->
            preferences[SettingsKeys.THEME_PALETTE] = palette.id
        }
    }

    override suspend fun setAccent(accent: AccentTone) {
        dataStore.edit { preferences ->
            preferences[SettingsKeys.THEME_ACCENT] = accent.id
        }
    }

    override suspend fun setBackground(background: BackgroundTone) {
        dataStore.edit { preferences ->
            preferences[SettingsKeys.THEME_BACKGROUND] = background.id
        }
    }

    override suspend fun resetAppearance() {
        dataStore.edit { preferences ->
            preferences.remove(SettingsKeys.THEME_MODE)
            preferences.remove(SettingsKeys.THEME_PALETTE)
            preferences.remove(SettingsKeys.THEME_ACCENT)
            preferences.remove(SettingsKeys.THEME_BACKGROUND)
        }
    }
}
