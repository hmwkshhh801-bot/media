package com.example.wasaeti.data.datastore

import android.content.Context

/**
 * The app's own haptic switch. It is read straight from the same preferences file the rest
 * of the app uses, so a screen can ask for it without holding a repository.
 */
object HapticPreference {

    private const val PREFS = "media_settings"

    fun isEnabled(context: Context): Boolean = runCatching {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)
    }.getOrDefault(true)

    fun setEnabled(context: Context, enabled: Boolean) {
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY, enabled)
                .apply()
        }
    }

    private const val KEY = "haptics_enabled"
}
