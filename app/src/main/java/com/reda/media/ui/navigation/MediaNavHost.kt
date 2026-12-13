package com.reda.media.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.reda.media.ui.screens.gallery.PhotoViewerScreen
import com.reda.media.ui.screens.gallery.PhotosScreen
import com.reda.media.ui.screens.home.HomeScreen
import com.reda.media.ui.screens.music.MusicScreen
import com.reda.media.ui.screens.settings.SettingsScreen
import com.reda.media.ui.screens.vault.VaultScreen
import com.reda.media.ui.screens.video.VideoPlayerScreen
import com.reda.media.ui.screens.video.VideosScreen

/**
 * The whole navigation graph. Every destination is declared here once; the player and
 * the photo viewer are full screen routes, the five tabs are not.
 */
@Composable
fun MediaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = MediaDestination.HOME.route,
        modifier = modifier,
        enterTransition = { androidx.compose.animation.EnterTransition.None },
        exitTransition = { androidx.compose.animation.ExitTransition.None },
        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
        popExitTransition = { androidx.compose.animation.ExitTransition.None },
    ) {
        composable(route = MediaDestination.HOME.route) {
            HomeScreen(
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                onOpenDestination = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
        composable(route = MediaDestination.VIDEOS.route) {
            VideosScreen(
                onOpenVideo = { videoId ->
                    navController.navigate(Routes.player(videoId))
                },
            )
        }
        composable(route = MediaDestination.PHOTOS.route) {
            PhotosScreen(
                onOpenPhoto = { bucketId, photoId ->
                    navController.navigate(Routes.viewer(bucketId, photoId))
                },
            )
        }
        composable(route = MediaDestination.MUSIC.route) { MusicScreen() }
        composable(route = MediaDestination.VAULT.route) { VaultScreen() }
        composable(route = Routes.SETTINGS) {
            // The app bar in MediaApp owns the back arrow for this route.
            SettingsScreen()
        }
        composable(
            route = Routes.PLAYER,
            arguments = listOf(navArgument(Routes.ARG_VIDEO_ID) { type = NavType.LongType }),
        ) {
            VideoPlayerScreen(
                onBack = { navController.popBackStack() },
                onOpenVideo = { videoId ->
                    navController.navigate(Routes.player(videoId)) {
                        popUpTo(Routes.PLAYER) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Routes.VIEWER,
            arguments = listOf(
                navArgument(Routes.ARG_ALBUM_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(Routes.ARG_PHOTO_ID) {
                    type = NavType.LongType
                    defaultValue = 0L
                },
            ),
        ) {
            PhotoViewerScreen(onBack = { navController.popBackStack() })
        }
    }
}

/** Routes that are not in the bottom bar, plus the helpers that build their arguments. */
object Routes {
    const val SETTINGS = "settings"

    const val ARG_VIDEO_ID = "videoId"
    const val ARG_ALBUM_ID = "albumId"
    const val ARG_PHOTO_ID = "photoId"

    const val PLAYER = "player/{$ARG_VIDEO_ID}"
    const val VIEWER = "viewer?$ARG_ALBUM_ID={$ARG_ALBUM_ID}&$ARG_PHOTO_ID={$ARG_PHOTO_ID}"

    fun player(videoId: Long): String = "player/$videoId"

    fun viewer(albumId: String?, photoId: Long): String =
        "viewer?$ARG_ALBUM_ID=${Uri.encode(albumId.orEmpty())}&$ARG_PHOTO_ID=$photoId"

    /** True for the routes that draw edge to edge, without the bars. */
    fun isFullScreen(route: String?): Boolean =
        route == PLAYER || route == VIEWER
}
