package com.reda.media.domain.usecases

import com.reda.media.domain.models.AccentTone
import com.reda.media.domain.models.AppAppearance
import com.reda.media.domain.models.BackgroundTone
import com.reda.media.domain.models.ThemeMode
import com.reda.media.domain.models.ThemePalette
import com.reda.media.domain.repositories.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** The appearance choices, one use case per action the settings screen can take. */

class ObserveAppearanceUseCase @Inject constructor(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<AppAppearance> = settings.appearance
}

class SetThemeModeUseCase @Inject constructor(private val settings: SettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode) = settings.setThemeMode(mode)
}

class SetPaletteUseCase @Inject constructor(private val settings: SettingsRepository) {
    suspend operator fun invoke(palette: ThemePalette) = settings.setPalette(palette)
}

class SetAccentUseCase @Inject constructor(private val settings: SettingsRepository) {
    suspend operator fun invoke(accent: AccentTone) = settings.setAccent(accent)
}

class SetBackgroundUseCase @Inject constructor(private val settings: SettingsRepository) {
    suspend operator fun invoke(background: BackgroundTone) = settings.setBackground(background)
}

class ResetAppearanceUseCase @Inject constructor(private val settings: SettingsRepository) {
    suspend operator fun invoke() = settings.resetAppearance()
}
