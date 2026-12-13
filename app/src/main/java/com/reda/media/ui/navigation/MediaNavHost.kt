package com.reda.media.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.reda.media.ui.screens.gallery.PhotosScreen
import com.reda.media.ui.screens.home.HomeScreen
import com.reda.media.ui.screens.music.MusicScreen
import com.reda.media.ui.screens.settings.SettingsScreen
import com.reda.media.ui.screens.vault.VaultScreen
import com.reda.media.ui.screens.video.VideosScreen

/**
 * The whole navigation graph. Every destination is declared here once; phases 2 to 11
 * add screens (player, viewer, vault lock) without changing the five routes above.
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
        composable(route = MediaDestination.VIDEOS.route) { VideosScreen() }
        composable(route = MediaDestination.PHOTOS.route) { PhotosScreen() }
        composable(route = MediaDestination.MUSIC.route) { MusicScreen() }
        composable(route = MediaDestination.VAULT.route) { VaultScreen() }
        composable(route = Routes.SETTINGS) {
            // The app bar in MediaApp owns the back arrow for this route.
            SettingsScreen()
        }
    }
}
