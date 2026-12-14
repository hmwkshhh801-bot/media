package com.example.wasaeti.ui.screens.video

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.wasaeti.data.media.MediaChangeNotifier
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.VideoSort
import com.example.wasaeti.domain.usecases.ObserveVideoFavouritesUseCase
import com.example.wasaeti.domain.usecases.ObserveVideosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
    mediaChanges: MediaChangeNotifier,
) : ViewModel() {

    /** Ticks whenever the phone's library changes, so the grid can refresh itself. */
    val mediaChanges: StateFlow<Long> = mediaChanges.changes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val sortState = MutableStateFlow(VideoSort.DATE)
    val sortOrder: StateFlow<VideoSort> = sortState.asStateFlow()

    /**
     * cachedIn keeps the loaded pages in memory while the view model lives, so coming
     * back to the videos tab shows the same list at the same place instead of running
     * the query again.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val videos: Flow<PagingData<VideoItem>> = sortState
        .flatMapLatest { sort -> observeVideos(sort) }
        // A failing media query shows an empty grid instead of taking the app down.
        .catch { emit(PagingData.empty()) }
        .cachedIn(viewModelScope)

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
