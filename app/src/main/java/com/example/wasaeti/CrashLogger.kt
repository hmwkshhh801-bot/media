package com.example.wasaeti

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Writes the last crash to a file in the app's own storage and keeps the normal crash
 * handling afterwards. Without this a crash on a phone leaves nothing to look at.
 */
object CrashLogger {

    private const val FILE_NAME = "last-crash.txt"
    private const val LAUNCH_MARKER = "launch-open.marker"

    @Volatile
    private var installed = false

    /** True when the previous launch ended before it ever drew a screen. */
    @Volatile
    var lastLaunchFailed: Boolean = false
        private set

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    /**
     * Leaves a mark at the very start of a launch and removes it once a screen is really
     * up. A mark that is still there on the next start means the last launch died before
     * the first frame, which is exactly the case where nothing else would be shown.
     */
    fun beginLaunch(context: Context) {
        val app = context.applicationContext
        val marker = File(app.filesDir, LAUNCH_MARKER)
        lastLaunchFailed = marker.exists()
        runCatching { marker.writeText(System.currentTimeMillis().toString()) }
    }

    fun markLaunched(context: Context) {
        runCatching { File(context.applicationContext.filesDir, LAUNCH_MARKER).delete() }
    }

    /** The text of the last crash, or null when there is none. */
    fun lastCrash(context: Context): String? {
        val file = file(context)
        if (!file.exists()) return null
        return runCatching { file.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val writer = StringWriter()
        PrintWriter(writer).use { printer ->
            printer.println(
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
            )
            printer.println("thread: ${thread.name}")
            printer.println("android: ${android.os.Build.VERSION.SDK_INT} (${android.os.Build.MODEL})")
            printer.println("app: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            error.printStackTrace(printer)
        }
        file(context).writeText(writer.toString())
    }
}
