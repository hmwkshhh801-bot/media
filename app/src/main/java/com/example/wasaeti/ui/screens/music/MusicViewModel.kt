package com.example.wasaeti.ui.screens.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.data.media.MediaChangeNotifier
import com.example.wasaeti.data.media.MediaStoreDataSource
import com.example.wasaeti.domain.models.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** The song list, read from the phone's own library and refreshed when it changes. */
@HiltViewModel
class MusicViewModel @Inject constructor(
    private val dataSource: MediaStoreDataSource,
    mediaChanges: MediaChangeNotifier,
    @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
) : ViewModel() {

    /** The last song and position, so the section opens where he left it. */
    val prefs = com.example.wasaeti.data.music.MusicPrefs(context)

    private val playlistStore = com.example.wasaeti.data.music.PlaylistStore(context)

    /** Saved playlists, kept on the phone. */
    val playlists: StateFlow<List<com.example.wasaeti.data.music.Playlist>> = playlistStore.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val activePlaylistState = MutableStateFlow<String?>(null)
    val activePlaylist: StateFlow<String?> = activePlaylistState.asStateFlow()

    fun selectPlaylist(id: String?) {
        activePlaylistState.value = id
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { playlistStore.create(name) }
    }

    fun deletePlaylist(id: String) {
        if (activePlaylistState.value == id) activePlaylistState.value = null
        viewModelScope.launch { playlistStore.delete(id) }
    }

    fun addToPlaylist(playlistId: String, songId: Long) {
        viewModelScope.launch { playlistStore.addSong(playlistId, songId) }
    }

    fun removeFromPlaylist(playlistId: String, songId: Long) {
        viewModelScope.launch { playlistStore.removeSong(playlistId, songId) }
    }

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
            // One refresh per burst of library changes instead of one per change.
            mediaChanges.changes.debounce(800).collect { reload() }
        }
    }

    fun reload() {
        viewModelScope.launch {
            loadingState.value = true
            try {
                songsState.value = dataSource.songs()
            } catch (error: Exception) {
                // A failed read must still end the spinner: leaving it on was the blue
                // circle that sat on the screen and never went away.
                songsState.value = emptyList()
            } finally {
                loadingState.value = false
            }
        }
    }

    fun setQuery(value: String) {
        queryState.value = value
    }

    fun setSort(value: MusicSort) {
        sortState.value = value
    }

    /**
     * The list the screen shows, computed once per change instead of on every
     * recomposition. It used to be a plain function called from inside composition, so the
     * whole library was filtered, lowercased and sorted again twice a second while he was
     * only listening - which is the music lag he reported.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val visibleSongs: StateFlow<List<Song>> =
        kotlinx.coroutines.flow.combine(
            songsState,
            queryState,
            activePlaylistState,
            playlists,
            sortState,
        ) { songs, query, activePlaylist, allPlaylists, sort ->
            val needle = query.trim()
            val inPlaylist = activePlaylist?.let { id ->
                allPlaylists.firstOrNull { it.id == id }?.songIds
            }
            val base = if (inPlaylist != null) {
                songs.filter { inPlaylist.contains(it.id) }
            } else {
                songs
            }
            val filtered = if (needle.isEmpty()) {
                base
            } else {
                base.filter {
                    it.title.contains(needle, ignoreCase = true) ||
                        it.artist.contains(needle, ignoreCase = true) ||
                        it.album.contains(needle, ignoreCase = true)
                }
            }
            when (sort) {
                // The comparison itself ignores case, so no lowercase copy is made.
                MusicSort.NAME -> filtered.sortedWith(
                    compareBy(String.CASE_INSENSITIVE_ORDER) { song -> song.title },
                )
                MusicSort.DATE -> filtered.sortedByDescending { it.dateAddedSeconds }
                MusicSort.DURATION -> filtered.sortedByDescending { it.durationMs }
            }
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )
}

/** How the song list is ordered. */
enum class MusicSort { NAME, DATE, DURATION }
