package com.example.wasaeti.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.wasaeti.ui.screens.gallery.PhotoViewerScreen
import com.example.wasaeti.ui.screens.gallery.PhotosScreen
import com.example.wasaeti.ui.screens.music.MusicScreen
import com.example.wasaeti.ui.screens.settings.AppearanceScreen
import com.example.wasaeti.ui.screens.settings.IconPickerScreen
import com.example.wasaeti.ui.screens.settings.SettingsScreen
import com.example.wasaeti.ui.screens.vault.VaultPhotoScreen
import com.example.wasaeti.ui.screens.vault.VaultPlayerScreen
import com.example.wasaeti.ui.screens.vault.VaultScreen
import com.example.wasaeti.ui.screens.video.VideoPlayerScreen
import com.example.wasaeti.ui.screens.video.VideosScreen

/**
 * The whole navigation graph. Every destination is declared here once; the player and
 * the photo viewer are full screen routes, the five tabs are not.
 */
@Composable
fun MediaNavHost(
    navController: NavHostController,
    vaultQueue: MutableList<Uri> = mutableListOf(),
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = MediaDestination.START.route,
        modifier = modifier,
        // No transition at all: the new page is simply there on the next frame, and the page
        // being left is never drawn again. A shorter fade was still something his eye could
        // catch, which is what he asked to stop seeing.
        enterTransition = { androidx.compose.animation.EnterTransition.None },
        exitTransition = { androidx.compose.animation.ExitTransition.None },
        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
        popExitTransition = { androidx.compose.animation.ExitTransition.None },
        // No size animation either. With the four transitions set to None the graph still
        // animated the container's own size, and while that ran it measured the page coming
        // in with loose constraints and kept drawing the page going out: that is the music
        // page sitting narrow on top of the videos page, and the videos page laid out twice.
        sizeTransform = null,
    ) {
        composable(route = MediaDestination.VIDEOS.route) {
            VideosScreen(
                onOpenVideo = { videoId ->
                    navController.navigate(Routes.player(videoId)) { launchSingleTop = true }
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
            )
        }
        composable(route = MediaDestination.PHOTOS.route) {
            PhotosScreen(
                onOpenPhoto = { bucketId, photoId ->
                    navController.navigate(Routes.viewer(bucketId, photoId)) { launchSingleTop = true }
                },
                onSendToVault = { uris ->
                    vaultQueue.addAll(uris)
                    navController.navigate(MediaDestination.VAULT.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
        composable(route = MediaDestination.MUSIC.route) {
            MusicScreen(
                onOpenPlayer = {
                    navController.navigate(Routes.MUSIC_PLAYER) { launchSingleTop = true }
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
            )
        }
        composable(route = Routes.MUSIC_PLAYER) {
            com.example.wasaeti.ui.screens.music.MusicPlayerScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(route = MediaDestination.VAULT.route) {
            VaultScreen(
                onOpenPhoto = { id ->
                    navController.navigate(Routes.vaultPhoto(id)) { launchSingleTop = true }
                },
                onOpenPlayer = { id ->
                    navController.navigate(Routes.vaultPlayer(id)) { launchSingleTop = true }
                },
                pendingUris = vaultQueue,
            )
        }
        composable(
            route = Routes.VAULT_PHOTO,
            arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.StringType }),
        ) {
            VaultPhotoScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.VAULT_PLAYER,
            arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.StringType }),
        ) {
            VaultPlayerScreen(onBack = { navController.popBackStack() })
        }
        composable(route = Routes.SETTINGS) {
            // The app bar in MediaApp owns the back arrow for this route.
            SettingsScreen(
                onOpenAppearance = {
                    navController.navigate(Routes.APPEARANCE) { launchSingleTop = true }
                },
                onOpenIconPicker = {
                    navController.navigate(Routes.ICON_PICKER) { launchSingleTop = true }
                },
            )
        }
        composable(route = Routes.APPEARANCE) {
            AppearanceScreen()
        }
        composable(route = Routes.ICON_PICKER) {
            IconPickerScreen()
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
            PhotoViewerScreen(
                onBack = { navController.popBackStack() },
                onSendToVault = { uris ->
                    vaultQueue.addAll(uris)
                    navController.navigate(MediaDestination.VAULT.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
    }
}

/** Routes that are not in the bottom bar, plus the helpers that build their arguments. */
object Routes {
    const val SETTINGS = "settings"
    const val MUSIC_PLAYER = "musicplayer"
    const val APPEARANCE = "appearance"
    const val ICON_PICKER = "appicon"

    const val ARG_VIDEO_ID = "videoId"
    const val ARG_ID = "id"
    const val ARG_ALBUM_ID = "albumId"
    const val ARG_PHOTO_ID = "photoId"

    const val PLAYER = "player/{$ARG_VIDEO_ID}"
    const val VIEWER = "viewer?$ARG_ALBUM_ID={$ARG_ALBUM_ID}&$ARG_PHOTO_ID={$ARG_PHOTO_ID}"
    const val VAULT_PHOTO = "vault/photo/{$ARG_ID}"
    const val VAULT_PLAYER = "vault/player/{$ARG_ID}"

    fun player(videoId: Long): String = "player/$videoId"

    fun vaultPhoto(id: String): String = "vault/photo/$id"

    fun vaultPlayer(id: String): String = "vault/player/$id"

    fun viewer(albumId: String?, photoId: Long): String =
        "viewer?$ARG_ALBUM_ID=${Uri.encode(albumId.orEmpty())}&$ARG_PHOTO_ID=$photoId"

    /** True for the routes that draw edge to edge, without the bars. */
    fun isFullScreen(route: String?): Boolean =
        route == PLAYER || route == VIEWER || route == VAULT_PHOTO || route == VAULT_PLAYER ||
            route == MUSIC_PLAYER
}
