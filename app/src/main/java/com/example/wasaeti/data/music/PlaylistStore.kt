package com.example.wasaeti.data.music

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** One saved list of songs. The songs themselves are the phone's; only the ids are kept. */
data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
)

private val Context.playlistDataStore by preferencesDataStore(name = "music_playlists")

/**
 * Saved playlists, written to the app's own storage as one small JSON value, so they
 * survive a restart and an update, and an unreadable value can never take the section
 * down: it simply reads as empty and the songs are untouched.
 */
class PlaylistStore(private val context: Context) {

    private val key = stringPreferencesKey("playlists")

    val playlists: Flow<List<Playlist>> = context.playlistDataStore.data
        .map { preferences -> decode(preferences[key]) }

    suspend fun create(name: String): String {
        val id = UUID.randomUUID().toString()
        update { current ->
            current + Playlist(id = id, name = name.trim(), songIds = emptyList())
        }
        return id
    }

    suspend fun rename(id: String, name: String) {
        update { current ->
            current.map { if (it.id == id) it.copy(name = name.trim()) else it }
        }
    }

    suspend fun delete(id: String) {
        update { current -> current.filterNot { it.id == id } }
    }

    suspend fun addSong(playlistId: String, songId: Long) {
        update { current ->
            current.map { playlist ->
                if (playlist.id == playlistId && !playlist.songIds.contains(songId)) {
                    playlist.copy(songIds = playlist.songIds + songId)
                } else {
                    playlist
                }
            }
        }
    }

    suspend fun removeSong(playlistId: String, songId: Long) {
        update { current ->
            current.map { playlist ->
                if (playlist.id == playlistId) {
                    playlist.copy(songIds = playlist.songIds - songId)
                } else {
                    playlist
                }
            }
        }
    }

    private suspend fun update(change: (List<Playlist>) -> List<Playlist>) {
        context.playlistDataStore.edit { preferences ->
            val current = decode(preferences[key])
            preferences[key] = encode(change(current))
        }
    }

    private fun decode(raw: String?): List<Playlist> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val ids = item.optJSONArray("songs") ?: JSONArray()
                Playlist(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    songIds = (0 until ids.length()).map { ids.optLong(it) },
                )
            }.filter { it.id.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    private fun encode(playlists: List<Playlist>): String {
        val array = JSONArray()
        playlists.forEach { playlist ->
            val item = JSONObject()
            item.put("id", playlist.id)
            item.put("name", playlist.name)
            val songs = JSONArray()
            playlist.songIds.forEach { songs.put(it) }
            item.put("songs", songs)
            array.put(item)
        }
        return array.toString()
    }
}
