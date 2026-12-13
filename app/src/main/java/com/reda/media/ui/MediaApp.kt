package com.reda.media.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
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
 * The app shell: one Scaffold owns the top bar and the bottom bar, and the navigation
 * graph fills what is left. Home draws its own header, so the top bar is empty there.
 */
@Composable
fun MediaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentDestination = MediaDestination.entries.firstOrNull { it.route == currentRoute }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            when {
                currentRoute == Routes.SETTINGS -> {
                    MediaTopBar(
                        title = stringResource(R.string.settings_title),
                        onBack = { navController.popBackStack() },
                    )
                }

                currentDestination != null && currentDestination != MediaDestination.HOME -> {
                    MediaTopBar(title = stringResource(currentDestination.labelRes))
                }
            }
        },
        bottomBar = {
            if (currentDestination != null) {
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
        MediaNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
        )
    }
}
