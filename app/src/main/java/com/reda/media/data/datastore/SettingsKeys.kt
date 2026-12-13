package com.reda.media.data.datastore

import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

/** Keys of the single preferences file the app owns. */
object SettingsKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")

    /** Ids of the videos and photos the user marked as favourite. */
    val FAVOURITE_VIDEOS = stringSetPreferencesKey("favourite_videos")
    val FAVOURITE_PHOTOS = stringSetPreferencesKey("favourite_photos")

    /** Saved playback positions, one "id:milliseconds" entry per video. */
    val PLAYBACK_POSITIONS = stringSetPreferencesKey("playback_positions")
}
