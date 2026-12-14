package com.example.wasaeti.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.domain.usecases.ObserveAppearanceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Lives as long as the activity and keeps the saved appearance available before the
 * first frame, so the app never flashes the wrong theme.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val observeAppearance: ObserveAppearanceUseCase,
) : ViewModel() {

    val appearance: StateFlow<AppAppearance> = observeAppearance()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppAppearance.Default,
        )

    private val readyState = kotlinx.coroutines.flow.MutableStateFlow(false)

    /**
     * True once the saved theme has been read, so the first real frame is already drawn
     * with the right colours instead of flashing the default ones.
     */
    val ready: StateFlow<Boolean> = readyState

    init {
        viewModelScope.launch {
            kotlinx.coroutines.withTimeoutOrNull(700) { observeAppearance().first() }
            readyState.value = true
        }
    }
}
