package com.reda.media.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.domain.models.ThemeMode
import com.reda.media.domain.usecases.ObserveThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Lives as long as the activity. It keeps the appearance preference available before
 * the first frame, so the app never flashes the wrong theme.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    observeThemeMode: ObserveThemeModeUseCase,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = observeThemeMode()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ThemeMode.SYSTEM,
        )
}
