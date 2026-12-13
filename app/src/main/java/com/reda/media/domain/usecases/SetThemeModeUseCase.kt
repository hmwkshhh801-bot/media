package com.reda.media.domain.usecases

import com.reda.media.domain.models.ThemeMode
import com.reda.media.domain.repositories.SettingsRepository
import javax.inject.Inject

class SetThemeModeUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(mode: ThemeMode) = settingsRepository.setThemeMode(mode)
}
