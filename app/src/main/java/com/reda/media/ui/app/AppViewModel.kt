package com.reda.media.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.domain.models.AppAppearance
import com.reda.media.domain.usecases.ObserveAppearanceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Lives as long as the activity and keeps the saved appearance available before the
 * first frame, so the app never flashes the wrong theme.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    observeAppearance: ObserveAppearanceUseCase,
) : ViewModel() {

    val appearance: StateFlow<AppAppearance> = observeAppearance()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppAppearance.Default,
        )
}
