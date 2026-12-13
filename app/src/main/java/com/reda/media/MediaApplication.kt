package com.reda.media

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point. Hilt builds the dependency graph from here, so every
 * screen and view model in the app receives its dependencies instead of creating them.
 */
@HiltAndroidApp
class MediaApplication : Application()
