package com.example.wasaeti.data.appicon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Which icon the home screen shows. Each choice is its own launcher entry (an alias in the
 * manifest), and only one of them is enabled at a time. The chosen one is switched on
 * before the others are switched off, so the phone never ends up with no launcher entry at
 * all. The choice is stored in the app's own preferences, so it survives a restart.
 */
object AppIcon {

    const val CLASSIC = "classic"
    const val PLAY = "play"
    const val PHOTO = "photo"
    const val LOCK = "lock"

    val ids = listOf(CLASSIC, PLAY, PHOTO, LOCK)

    private const val KEY = "app_icon"

    private fun alias(id: String): String = when (id) {
        PLAY -> ".IconPlay"
        PHOTO -> ".IconPhoto"
        LOCK -> ".IconLock"
        else -> ".IconClassic"
    }

    fun current(context: Context): String =
        context.getSharedPreferences("app_icon", Context.MODE_PRIVATE)
            .getString(KEY, CLASSIC)
            ?.takeIf { it in ids }
            ?: CLASSIC

    fun apply(context: Context, id: String) {
        if (id !in ids) return
        val pm = context.packageManager
        val packageName = context.packageName
        val chosen = ComponentName(packageName, packageName + alias(id))
        // Enable first: if this fails the old icon is still there.
        runCatching {
            pm.setComponentEnabledSetting(
                chosen,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }.onFailure { return }
        ids.filter { it != id }.forEach { other ->
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(packageName, packageName + alias(other)),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
        context.getSharedPreferences("app_icon", Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, id)
            .apply()
    }
}
