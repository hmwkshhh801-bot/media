package com.reda.media.ui.screens.home

import com.reda.media.domain.models.HomeSummary
import com.reda.media.ui.localization.UiText

/** Everything the home screen needs to draw itself. */
data class HomeUiState(
    val isLoading: Boolean = true,
    val summary: HomeSummary = HomeSummary.Empty,
    val errorMessage: UiText? = null,
)
