package com.example.wasaeti.data.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.wasaeti.domain.models.MediaPermissionStatus

/**
 * Which read permission the app needs on this Android version, and what it currently
 * holds. Nothing here writes: the app only ever reads media.
 */
object MediaPermissions {

    fun required(): Array<String> = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )

        Build.VERSION.SDK_INT >= 33 -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_AUDIO,
        )

        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** Music only needs the audio permission. */
    fun audioStatus(context: Context): MediaPermissionStatus = when {
        Build.VERSION.SDK_INT >= 33 -> if (granted(context, Manifest.permission.READ_MEDIA_AUDIO)) {
            MediaPermissionStatus.FULL
        } else {
            MediaPermissionStatus.DENIED
        }

        else -> if (granted(context, Manifest.permission.READ_EXTERNAL_STORAGE)) {
            MediaPermissionStatus.FULL
        } else {
            MediaPermissionStatus.DENIED
        }
    }

    fun status(context: Context): MediaPermissionStatus = when {
        Build.VERSION.SDK_INT >= 34 -> when {
            granted(context, Manifest.permission.READ_MEDIA_VIDEO) &&
                granted(context, Manifest.permission.READ_MEDIA_IMAGES) -> MediaPermissionStatus.FULL

            granted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ->
                MediaPermissionStatus.PARTIAL

            else -> MediaPermissionStatus.DENIED
        }

        Build.VERSION.SDK_INT >= 33 -> if (
            granted(context, Manifest.permission.READ_MEDIA_VIDEO) &&
            granted(context, Manifest.permission.READ_MEDIA_IMAGES)
        ) {
            MediaPermissionStatus.FULL
        } else {
            MediaPermissionStatus.DENIED
        }

        else -> if (granted(context, Manifest.permission.READ_EXTERNAL_STORAGE)) {
            MediaPermissionStatus.FULL
        } else {
            MediaPermissionStatus.DENIED
        }
    }

    private fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
