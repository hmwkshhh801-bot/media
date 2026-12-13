package com.reda.media.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.R
import com.reda.media.domain.usecases.ObserveHomeSummaryUseCase
import com.reda.media.domain.usecases.RefreshMediaCountsUseCase
import com.reda.media.ui.localization.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Turns the repository counts into screen state. A failure becomes a translated
 * message on screen; it never crashes the app and never logs file names.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    observeHomeSummary: ObserveHomeSummaryUseCase,
    private val refreshMediaCounts: RefreshMediaCountsUseCase,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = observeHomeSummary()
        .map { summary -> HomeUiState(isLoading = false, summary = summary) }
        .catch {
            emit(
                HomeUiState(
                    isLoading = false,
                    errorMessage = UiText.Resource(R.string.error_unknown),
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = HomeUiState(),
        )

    init {
        refresh()
    }

    /** Re-reads the counts, for example when the user comes back to the home screen. */
    fun refresh() {
        viewModelScope.launch { refreshMediaCounts() }
    }
}
