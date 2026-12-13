package com.reda.media.ui.screens.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.domain.models.HomeSummary
import com.reda.media.domain.usecases.ObserveHomeSummaryUseCase
import com.reda.media.domain.usecases.RefreshMediaCountsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The file counts that used to sit on the home screen. They now live at the top of the
 * videos tab, which is the screen the app opens on.
 */
@HiltViewModel
class MediaCountsViewModel @Inject constructor(
    observeHomeSummary: ObserveHomeSummaryUseCase,
    private val refreshMediaCounts: RefreshMediaCountsUseCase,
) : ViewModel() {

    val summary: StateFlow<HomeSummary> = observeHomeSummary()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeSummary.Empty,
        )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { refreshMediaCounts() }
    }
}
