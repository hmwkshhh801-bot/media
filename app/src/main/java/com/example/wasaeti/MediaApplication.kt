package com.example.wasaeti

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** The application. It installs the crash log before anything else can fail. */
@HiltAndroidApp
class MediaApplication : Application() {

    override fun onCreate() {
        CrashLogger.install(this)
        super.onCreate()
    }
}
