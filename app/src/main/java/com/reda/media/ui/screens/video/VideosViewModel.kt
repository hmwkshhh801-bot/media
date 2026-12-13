package com.reda.media.ui.screens.video

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import com.reda.media.domain.models.VideoItem
import com.reda.media.domain.models.VideoSort
import com.reda.media.domain.usecases.ObserveVideoFavouritesUseCase
import com.reda.media.domain.usecases.ObserveVideosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * Holds the sort order and the favourite ids. The list itself is paged, so this view
 * model never keeps more than the pages the grid is showing.
 */
@HiltViewModel
class VideosViewModel @Inject constructor(
    private val observeVideos: ObserveVideosUseCase,
    observeFavourites: ObserveVideoFavouritesUseCase,
) : ViewModel() {

    private val sortState = MutableStateFlow(VideoSort.DATE)
    val sortOrder: StateFlow<VideoSort> = sortState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val videos: Flow<PagingData<VideoItem>> = sortState.flatMapLatest { sort ->
        observeVideos(sort)
    }

    val favourites: StateFlow<Set<Long>> = observeFavourites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    fun setSort(sort: VideoSort) {
        if (sortState.value != sort) sortState.value = sort
    }
}
