package com.example.wasaeti.data.datastore

import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

/** Keys of the single preferences file the app owns. */
object SettingsKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")

    /** Appearance choices: palette id, button colour id and background id. */
    val THEME_PALETTE = stringPreferencesKey("theme_palette")
    val THEME_ACCENT = stringPreferencesKey("theme_accent")
    val THEME_BACKGROUND = stringPreferencesKey("theme_background")

    /** Ids of the videos and photos the user marked as favourite. */
    val FAVOURITE_VIDEOS = stringSetPreferencesKey("favourite_videos")
    val FAVOURITE_PHOTOS = stringSetPreferencesKey("favourite_photos")

    /** Saved playback positions, one "id:milliseconds" entry per video. */
    val PLAYBACK_POSITIONS = stringSetPreferencesKey("playback_positions")

    /** The video that was played last, for the continue-watching card. */
    val LAST_WATCHED_VIDEO = longPreferencesKey("last_watched_video")
}
