package com.example.wasaeti.ui.screens.video

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.wasaeti.data.media.MediaChangeNotifier
import com.example.wasaeti.domain.models.Album
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.VideoSort
import com.example.wasaeti.domain.usecases.LoadVideoUseCase
import com.example.wasaeti.domain.usecases.ObserveLastWatchedVideoUseCase
import com.example.wasaeti.domain.usecases.ObservePlaybackPositionUseCase
import com.example.wasaeti.domain.usecases.ObserveVideoFavouritesUseCase
import com.example.wasaeti.domain.usecases.ObserveVideoFoldersUseCase
import com.example.wasaeti.domain.usecases.ObserveVideosUseCase
import com.example.wasaeti.domain.usecases.ToggleVideoFavouriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds the sort order and the favourite ids. The list itself is paged, so this view
 * model never keeps more than the pages the grid is showing.
 */
/** What the videos tab is showing: everything, what arrived this week, or one folder. */
enum class VideoFilter { ALL, RECENT, FOLDERS }

/** The video the user stopped in the middle of, with where they stopped. */
data class ContinueWatching(val video: VideoItem, val positionMs: Long)

@HiltViewModel
class VideosViewModel @Inject constructor(
    private val observeVideos: ObserveVideosUseCase,
    private val observeFolders: ObserveVideoFoldersUseCase,
    private val loadVideo: LoadVideoUseCase,
    observeLastWatched: ObserveLastWatchedVideoUseCase,
    observePosition: ObservePlaybackPositionUseCase,
    observeFavourites: ObserveVideoFavouritesUseCase,
    private val toggleFavouriteUseCase: ToggleVideoFavouriteUseCase,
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
    private val filterState = MutableStateFlow(VideoFilter.ALL)
    val filter: StateFlow<VideoFilter> = filterState.asStateFlow()

    private val folderState = MutableStateFlow<String?>(null)
    val selectedFolder: StateFlow<String?> = folderState.asStateFlow()

    private val foldersState = MutableStateFlow<List<Album>>(emptyList())
    val folders: StateFlow<List<Album>> = foldersState.asStateFlow()

    /** Only what arrived in the last seven days, for the حديثة chip. */
    private fun weekAgoSeconds(): Long =
        (System.currentTimeMillis() / 1000L) - 7L * 24L * 60L * 60L

    @OptIn(ExperimentalCoroutinesApi::class)
    val videos: Flow<PagingData<VideoItem>> =
        combine(sortState, filterState, folderState) { sort, filter, folder ->
            Triple(sort, filter, folder)
        }
            .flatMapLatest { (sort, filter, folder) ->
                observeVideos(
                    sort = sort,
                    bucketId = if (filter == VideoFilter.FOLDERS) folder else null,
                    sinceSeconds = if (filter == VideoFilter.RECENT) weekAgoSeconds() else null,
                )
            }
        // A failing media query shows an empty grid instead of taking the app down.
        .catch { emit(PagingData.empty()) }
        .cachedIn(viewModelScope)

    val favourites: StateFlow<Set<Long>> = observeFavourites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    /** The last video played and where it stopped, or null when there is nothing to resume. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val continueWatching: StateFlow<ContinueWatching?> =
        combine(observeLastWatched(), this.mediaChanges) { id, tick -> id to tick }
            .flatMapLatest { (id, _) ->
                if (id == null) {
                    flowOf<ContinueWatching?>(null)
                } else {
                    combine(
                        flow { emit(loadVideo(id)) },
                        observePosition(id),
                    ) { video, position ->
                        if (video == null || position <= 0L) {
                            null
                        } else {
                            ContinueWatching(video, position)
                        }
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleFavourite(id: Long) {
        viewModelScope.launch { toggleFavouriteUseCase(id) }
    }

    fun setSort(sort: VideoSort) {
        if (sortState.value != sort) sortState.value = sort
    }

    fun selectFilter(filter: VideoFilter) {
        if (filterState.value == filter) return
        filterState.value = filter
        if (filter != VideoFilter.FOLDERS) folderState.value = null
    }

    fun selectFolder(bucketId: String?) {
        if (folderState.value != bucketId) folderState.value = bucketId
    }

    /** Called when the videos tab becomes visible with permission granted. */
    fun refreshFolders() {
        viewModelScope.launch { foldersState.value = observeFolders() }
    }
}
