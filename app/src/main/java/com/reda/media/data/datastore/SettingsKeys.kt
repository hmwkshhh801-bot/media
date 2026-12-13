package com.reda.media.data.datastore

import androidx.datastore.preferences.core.stringPreferencesKey

/** Keys of the single preferences file the app owns. */
object SettingsKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
}
