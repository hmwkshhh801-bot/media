package com.example.wasaeti.ui.screens.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.wasaeti.data.media.MediaChangeNotifier
import com.example.wasaeti.domain.models.Album
import com.example.wasaeti.domain.models.PhotoItem
import com.example.wasaeti.domain.models.PhotoSort
import com.example.wasaeti.domain.usecases.LoadPhotoUseCase
import com.example.wasaeti.domain.usecases.ObserveAlbumsUseCase
import com.example.wasaeti.domain.usecases.ObservePhotoFavouritesUseCase
import com.example.wasaeti.domain.usecases.ObservePhotosUseCase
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the photos tab is showing: everything, one album, or the favourites. */
enum class PhotoFilter { ALL, ALBUMS, FAVOURITES }

/** Albums, the selected filter and the paged photo list for the grid. */
@HiltViewModel
class PhotosViewModel @Inject constructor(
    private val observePhotos: ObservePhotosUseCase,
    private val observeAlbums: ObserveAlbumsUseCase,
    observeFavourites: ObservePhotoFavouritesUseCase,
    private val loadPhoto: LoadPhotoUseCase,
    mediaChanges: MediaChangeNotifier,
) : ViewModel() {

    /** Ticks whenever the phone's library changes, so the grid can refresh itself. */
    val mediaChanges: StateFlow<Long> = mediaChanges.changes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val sortState = MutableStateFlow(PhotoSort.DATE)
    private val albumState = MutableStateFlow<String?>(null)

    private val albumsState = MutableStateFlow<List<Album>>(emptyList())
    val albums: StateFlow<List<Album>> = albumsState.asStateFlow()

    val selectedAlbum: StateFlow<String?> = albumState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val photos: Flow<PagingData<PhotoItem>> =
        combine(sortState, albumState) { sort, album -> sort to album }
            .flatMapLatest { (sort, album) -> observePhotos(sort, album) }
            // A failing media query shows an empty grid instead of taking the app down.
            .catch { emit(PagingData.empty()) }
            .cachedIn(viewModelScope)

    val favourites: StateFlow<Set<Long>> = observeFavourites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    private val filterState = MutableStateFlow(PhotoFilter.ALL)
    val filter: StateFlow<PhotoFilter> = filterState.asStateFlow()

    /**
     * The favourite photos themselves, newest first. Favourites are a saved list of ids, so
     * they are looked up one by one instead of through the paged query.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val favouritePhotos: StateFlow<List<PhotoItem>> =
        combine(favourites, this.mediaChanges) { ids: Set<Long>, tick: Long -> ids to tick }
            .flatMapLatest { (ids, _) ->
                flow {
                    emit(
                        ids.mapNotNull { id -> runCatching { loadPhoto(id) }.getOrNull() }
                            .sortedByDescending { it.dateAddedSeconds },
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Switching away from the albums filter drops the chosen album, so it cannot linger. */
    fun selectFilter(filter: PhotoFilter) {
        if (filterState.value == filter) return
        filterState.value = filter
        if (filter != PhotoFilter.ALBUMS) albumState.value = null
    }

    fun selectAlbum(bucketId: String?) {
        if (albumState.value != bucketId) albumState.value = bucketId
    }

    fun setSort(sort: PhotoSort) {
        if (sortState.value != sort) sortState.value = sort
    }

    /** Called when the screen becomes visible with permission granted. */
    fun refreshAlbums() {
        viewModelScope.launch { albumsState.value = observeAlbums() }
    }
}
