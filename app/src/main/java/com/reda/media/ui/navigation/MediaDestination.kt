package com.reda.media.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.reda.media.R

/**
 * The five bottom-bar destinations, in order. The route strings are stable: later
 * phases add arguments to a destination rather than renaming it, so saved state and
 * deep links keep working.
 */
enum class MediaDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME(
        route = "home",
        labelRes = R.string.nav_home,
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.Home,
    ),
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
}

/** Routes that are not in the bottom bar. */
object Routes {
    const val SETTINGS = "settings"
}
