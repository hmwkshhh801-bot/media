package com.example.wasaeti.ui.screens.gallery

import android.app.PendingIntent
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.domain.models.PhotoItem
import com.example.wasaeti.domain.models.PhotoSort
import com.example.wasaeti.domain.usecases.DeleteMediaUseCase
import com.example.wasaeti.domain.usecases.LoadPhotoUseCase
import com.example.wasaeti.domain.usecases.ObservePhotoFavouritesUseCase
import com.example.wasaeti.domain.usecases.OrderedPhotoIdsUseCase
import com.example.wasaeti.domain.usecases.TogglePhotoFavouriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * One photo open in the viewer, plus the ordered ids of the album it belongs to so a
 * swipe moves to the next photo without reloading the grid.
 */
@HiltViewModel
class PhotoViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loadPhoto: LoadPhotoUseCase,
    private val orderedPhotoIds: OrderedPhotoIdsUseCase,
    private val toggleFavourite: TogglePhotoFavouriteUseCase,
    observeFavourites: ObservePhotoFavouritesUseCase,
    private val deleteMedia: DeleteMediaUseCase,
) : ViewModel() {

    val photoId: Long = savedStateHandle.get<Long>(ARG_PHOTO_ID) ?: 0L
    val albumId: String? = savedStateHandle.get<String>(ARG_ALBUM_ID)?.takeIf { it.isNotEmpty() }

    private val idsState = MutableStateFlow<List<Long>>(emptyList())
    val ids: StateFlow<List<Long>> = idsState.asStateFlow()

    private val detailsState = MutableStateFlow<PhotoItem?>(null)
    val details: StateFlow<PhotoItem?> = detailsState.asStateFlow()

    val favourites: StateFlow<Set<Long>> = observeFavourites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    init {
        viewModelScope.launch {
            idsState.value = orderedPhotoIds(PhotoSort.DATE, albumId)
            detailsState.value = loadPhoto(photoId)
        }
    }

    /** Loads the row for the page the user swiped to, so details stay in step. */
    fun loadDetails(id: Long) {
        if (detailsState.value?.id == id) return
        viewModelScope.launch { detailsState.value = loadPhoto(id) }
    }

    fun toggleFavourite(id: Long) {
        viewModelScope.launch { toggleFavourite(id) }
    }

    fun deleteRequest(id: Long): PendingIntent? {
        val item = detailsState.value ?: return null
        if (item.id != id) return null
        return deleteMedia.request(listOf(item.uri))
    }

    fun deleteDirectly(id: Long, onResult: (Boolean) -> Unit) {
        val item = detailsState.value ?: return
        if (item.id != id) return
        viewModelScope.launch { onResult(deleteMedia.deleteNow(item.uri)) }
    }

    companion object {
        const val ARG_ALBUM_ID = "albumId"
        const val ARG_PHOTO_ID = "photoId"
    }
}
