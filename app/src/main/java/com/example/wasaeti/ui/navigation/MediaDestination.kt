package com.example.wasaeti.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.wasaeti.R

/**
 * The four tabs, in order. The app opens on the first one. The route strings are
 * stable: later phases add arguments to a destination rather than renaming it.
 */
enum class MediaDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    VIDEOS(
        route = "videos",
        labelRes = R.string.nav_videos,
        icon = Icons.Outlined.VideoLibrary,
        selectedIcon = Icons.Filled.VideoLibrary,
    ),
    PHOTOS(
        route = "photos",
        labelRes = R.string.nav_photos,
        icon = Icons.Outlined.PhotoLibrary,
        selectedIcon = Icons.Filled.PhotoLibrary,
    ),
    MUSIC(
        route = "music",
        labelRes = R.string.nav_music,
        icon = Icons.Outlined.MusicNote,
        selectedIcon = Icons.Filled.MusicNote,
    ),
    VAULT(
        route = "vault",
        labelRes = R.string.nav_vault,
        icon = Icons.Outlined.Lock,
        selectedIcon = Icons.Filled.Lock,
    ),
    ;

    companion object {
        val START: MediaDestination = VIDEOS
    }
}
