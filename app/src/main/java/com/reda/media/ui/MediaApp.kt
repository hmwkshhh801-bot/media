package com.reda.media.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reda.media.R
import com.reda.media.ui.components.MediaTopBar
import com.reda.media.ui.navigation.MediaBottomBar
import com.reda.media.ui.navigation.MediaDestination
import com.reda.media.ui.navigation.MediaNavHost
import com.reda.media.ui.navigation.Routes

/**
 * The app shell. One Scaffold owns the top bar and the bottom bar; the navigation
 * graph fills the rest. The player and the photo viewer are full screen routes, so the
 * bars disappear and their content is allowed to draw behind the system bars.
 *
 * The shell draws an opaque background of its own, and the graph has no screen
 * transition, so two screens are never painted on top of each other.
 */
@Composable
fun MediaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentDestination = MediaDestination.entries.firstOrNull { it.route == currentRoute }
    val fullScreen = Routes.isFullScreen(currentRoute)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!fullScreen) {
                    when {
                        currentRoute == Routes.SETTINGS -> {
                            MediaTopBar(
                                title = stringResource(R.string.settings_title),
                                onBack = { navController.popBackStack() },
                            )
                        }

                        currentDestination != null &&
                            currentDestination != MediaDestination.HOME -> {
                            MediaTopBar(title = stringResource(currentDestination.labelRes))
                        }
                    }
                }
            },
            bottomBar = {
                if (!fullScreen && currentDestination != null) {
                    MediaBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { destination ->
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            val contentModifier = if (fullScreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            }
            MediaNavHost(navController = navController, modifier = contentModifier)
        }
    }
}
