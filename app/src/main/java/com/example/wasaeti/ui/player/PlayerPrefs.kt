package com.example.wasaeti.ui.player

import android.content.Context

/** The player's own small settings, kept apart from the app's appearance settings. */
object PlayerPrefs {

    private const val NAME = "player_prefs"
    private const val KEY_AUTO_ROTATE = "auto_rotate"
    private const val KEY_BACKGROUND = "background_playback"

    /** Turning the phone into landscape when a video opens, unless he turns it off. */
    fun autoRotate(context: Context): Boolean =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_ROTATE, true)

    /** Keeping the video running after leaving the player. Off unless he turns it on. */
    fun backgroundPlayback(context: Context): Boolean =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BACKGROUND, false)

    fun setBackgroundPlayback(context: Context, value: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BACKGROUND, value)
            .apply()
    }

    fun setAutoRotate(context: Context, value: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_ROTATE, value)
            .apply()
    }
}
