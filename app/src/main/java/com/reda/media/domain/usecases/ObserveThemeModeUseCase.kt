package com.reda.media.domain.usecases

import com.reda.media.domain.models.ThemeMode
import com.reda.media.domain.repositories.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveThemeModeUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<ThemeMode> = settingsRepository.themeMode
}
