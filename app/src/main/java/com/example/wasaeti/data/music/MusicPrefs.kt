package com.example.wasaeti.data.music

import android.content.Context

/**
 * The little the music section must remember between launches: the last song, where it
 * stopped, and how it was being played. Kept in the app's own storage, so it survives a
 * restart and an update without touching the songs themselves.
 */
class MusicPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var lastSongId: Long
        get() = prefs.getLong(KEY_SONG, 0L)
        set(value) = prefs.edit().putLong(KEY_SONG, value).apply()

    var lastPositionMs: Long
        get() = prefs.getLong(KEY_POSITION, 0L)
        set(value) = prefs.edit().putLong(KEY_POSITION, value).apply()

    var shuffle: Boolean
        get() = prefs.getBoolean(KEY_SHUFFLE, false)
        set(value) = prefs.edit().putBoolean(KEY_SHUFFLE, value).apply()

    var repeatMode: Int
        get() = prefs.getInt(KEY_REPEAT, 0)
        set(value) = prefs.edit().putInt(KEY_REPEAT, value).apply()

    /** The songs he marked as favourites, kept as plain ids. */
    fun favourites(): Set<Long> =
        prefs.getStringSet(KEY_FAVOURITES, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun toggleFavourite(songId: Long): Set<Long> {
        val current = favourites().toMutableSet()
        if (!current.add(songId)) current.remove(songId)
        prefs.edit().putStringSet(KEY_FAVOURITES, current.map { it.toString() }.toSet()).apply()
        return current
    }

    fun forget() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val NAME = "music_prefs"
        const val KEY_SONG = "last_song"
        const val KEY_POSITION = "last_position"
        const val KEY_SHUFFLE = "shuffle"
        const val KEY_REPEAT = "repeat"
        const val KEY_FAVOURITES = "favourites"
    }
}
