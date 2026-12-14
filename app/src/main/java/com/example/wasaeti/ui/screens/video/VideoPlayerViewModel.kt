package com.example.wasaeti.ui.screens.video

import android.app.PendingIntent
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.VideoSort
import com.example.wasaeti.domain.usecases.DeleteMediaUseCase
import com.example.wasaeti.domain.usecases.LoadVideoUseCase
import com.example.wasaeti.domain.usecases.ObservePlaybackPositionUseCase
import com.example.wasaeti.domain.usecases.ObserveVideoFavouritesUseCase
import com.example.wasaeti.domain.usecases.OrderedVideoIdsUseCase
import com.example.wasaeti.domain.usecases.SavePlaybackPositionUseCase
import com.example.wasaeti.domain.usecases.ToggleVideoFavouriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State for one open video: the row, its neighbours in the library, its saved position. */
@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loadVideo: LoadVideoUseCase,
    private val orderedVideoIds: OrderedVideoIdsUseCase,
    private val observePosition: ObservePlaybackPositionUseCase,
    private val savePosition: SavePlaybackPositionUseCase,
    private val toggleFavourite: ToggleVideoFavouriteUseCase,
    observeFavourites: ObserveVideoFavouritesUseCase,
    private val deleteMedia: DeleteMediaUseCase,
) : ViewModel() {

    val videoId: Long = savedStateHandle.get<Long>(ARG_VIDEO_ID) ?: 0L

    private val videoState = MutableStateFlow<VideoItem?>(null)
    val video: StateFlow<VideoItem?> = videoState.asStateFlow()

    private val startPositionState = MutableStateFlow(0L)
    val startPosition: StateFlow<Long> = startPositionState.asStateFlow()

    private val neighboursState = MutableStateFlow(Neighbours(previousId = null, nextId = null))
    val neighbours: StateFlow<Neighbours> = neighboursState.asStateFlow()

    private val queueState = MutableStateFlow<List<VideoItem>>(emptyList())
    val queue: StateFlow<List<VideoItem>> = queueState.asStateFlow()

    private var queueLoaded = false

    private val missingState = MutableStateFlow(false)
    val missing: StateFlow<Boolean> = missingState.asStateFlow()

    val favourites: StateFlow<Set<Long>> = observeFavourites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    init {
        viewModelScope.launch {
            val item = loadVideo(videoId)
            if (item == null) {
                missingState.value = true
                return@launch
            }
            videoState.value = item
            startPositionState.value = observePosition(videoId).first()
            val ids = orderedVideoIds(VideoSort.DATE)
            val index = ids.indexOf(videoId)
            if (index >= 0) {
                neighboursState.value = Neighbours(
                    previousId = ids.getOrNull(index - 1),
                    nextId = ids.getOrNull(index + 1),
                )
            }
        }
    }

    /** The next few videos in the library, loaded only when the queue sheet is opened. */
    fun loadQueue() {
        if (queueLoaded) return
        queueLoaded = true
        viewModelScope.launch {
            val ids = orderedVideoIds(VideoSort.DATE)
            val index = ids.indexOf(videoId)
            if (index < 0) return@launch
            queueState.value = ids.drop(index + 1).take(QUEUE_SIZE).mapNotNull { loadVideo(it) }
        }
    }

    fun toggleFavourite() {
        viewModelScope.launch { toggleFavourite(videoId) }
    }

    fun savePlaybackPosition(positionMs: Long) {
        if (positionMs <= 0L) return
        viewModelScope.launch { savePosition(videoId, positionMs) }
    }

    /** Android 11+ needs this consent screen; null means delete directly. */
    fun deleteRequest(): PendingIntent? = videoState.value?.let { item ->
        deleteMedia.request(listOf(item.uri))
    }

    fun deleteDirectly(onResult: (Boolean) -> Unit) {
        val item = videoState.value ?: return
        viewModelScope.launch { onResult(deleteMedia.deleteNow(item.uri)) }
    }

    data class Neighbours(val previousId: Long?, val nextId: Long?)

    companion object {
        const val ARG_VIDEO_ID = "videoId"
        private const val QUEUE_SIZE = 12
    }
}
