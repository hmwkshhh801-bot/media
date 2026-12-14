package com.reda.media.ui.screens.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.data.media.MediaChangeNotifier
import com.reda.media.data.media.MediaStoreDataSource
import com.reda.media.domain.models.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The song list, read from the phone's own library and refreshed when it changes. */
@HiltViewModel
class MusicViewModel @Inject constructor(
    private val dataSource: MediaStoreDataSource,
    mediaChanges: MediaChangeNotifier,
    @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
) : ViewModel() {

    /** The last song and position, so the section opens where he left it. */
    val prefs = com.reda.media.data.music.MusicPrefs(context)

    private val songsState = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = songsState.asStateFlow()

    private val loadingState = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = loadingState.asStateFlow()

    private val queryState = MutableStateFlow("")

    private val sortState = MutableStateFlow(MusicSort.NAME)
    val sort: StateFlow<MusicSort> = sortState.asStateFlow()
    val query: StateFlow<String> = queryState.asStateFlow()

    init {
        viewModelScope.launch {
            reload()
            mediaChanges.changes.collect { reload() }
        }
    }

    fun reload() {
        viewModelScope.launch {
            loadingState.value = true
            songsState.value = dataSource.songs()
            loadingState.value = false
        }
    }

    fun setQuery(value: String) {
        queryState.value = value
    }

    fun setSort(value: MusicSort) {
        sortState.value = value
    }

    fun visibleSongs(): List<Song> {
        val needle = queryState.value.trim()
        val filtered = if (needle.isEmpty()) {
            songsState.value
        } else {
            songsState.value.filter {
                it.title.contains(needle, ignoreCase = true) ||
                    it.artist.contains(needle, ignoreCase = true) ||
                    it.album.contains(needle, ignoreCase = true)
            }
        }
        return when (sortState.value) {
            MusicSort.NAME -> filtered.sortedBy { it.title.lowercase() }
            MusicSort.DATE -> filtered.sortedByDescending { it.dateAddedSeconds }
            MusicSort.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
    }
}

/** How the song list is ordered. */
enum class MusicSort { NAME, DATE, DURATION }
