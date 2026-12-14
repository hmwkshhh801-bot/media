package com.example.wasaeti.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.wasaeti.R
import com.example.wasaeti.ui.components.MediaTopBar
import com.example.wasaeti.ui.navigation.MediaBottomBar
import com.example.wasaeti.ui.navigation.MediaDestination
import com.example.wasaeti.ui.navigation.MediaNavHost
import com.example.wasaeti.ui.navigation.Routes

/**
 * The app shell. Four tabs sit at the bottom, the settings gear sits at the end of
 * every tab's top bar, and the player and the photo viewer are full screen routes that
 * hide both bars.
 *
 * The shell draws an opaque background and the graph has no screen transition, so two
 * screens are never painted on top of each other.
 */
@Composable
fun MediaApp(
    startPlayerId: Long = 0L,
    onPlayerOpened: () -> Unit = {},
    sharedUris: List<android.net.Uri> = emptyList(),
    onSharedHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentDestination = MediaDestination.entries.firstOrNull { it.route == currentRoute }
    val fullScreen = Routes.isFullScreen(currentRoute)
    val appViewModel: com.example.wasaeti.ui.app.AppViewModel = androidx.hilt.navigation.compose.hiltViewModel()

    // Leaving the vault for any other section locks it at once.
    LaunchedEffect(currentRoute) { appViewModel.noteRoute(currentRoute) }

    // Photos chosen for the vault wait here until the vault is unlocked on its own tab.
    val vaultQueue = remember { androidx.compose.runtime.mutableStateListOf<android.net.Uri>() }

    // A file shared into the app from another app waits in the same queue the picker uses,
    // and the vault tab is opened for it.
    LaunchedEffect(sharedUris) {
        if (sharedUris.isEmpty()) return@LaunchedEffect
        vaultQueue.addAll(sharedUris)
        onSharedHandled()
        navController.navigate(MediaDestination.VAULT.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }


    // Coming back from the floating window opens the player on the same video again.
    androidx.compose.runtime.LaunchedEffect(startPlayerId) {
        if (startPlayerId > 0L) {
            navController.navigate(Routes.player(startPlayerId)) { launchSingleTop = true }
            onPlayerOpened()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!fullScreen) {
                    if (currentRoute == Routes.SETTINGS) {
                        MediaTopBar(
                            title = stringResource(R.string.settings_title),
                            onBack = { navController.popBackStack() },
                        )
                    } else if (currentRoute == Routes.ICON_PICKER) {
                        MediaTopBar(
                            title = stringResource(R.string.settings_icon_row),
                            onBack = { navController.popBackStack() },
                        )
                    } else if (currentRoute == Routes.APPEARANCE) {
                        MediaTopBar(
                            title = stringResource(R.string.settings_appearance_change),
                            onBack = { navController.popBackStack() },
                        )
                    } else if (currentDestination != null) {
                        MediaTopBar(
                            // The videos screen carries its own title, laid out the way the
                            // reference shows it, so the bar keeps only the settings button.
                            title = if (currentRoute == MediaDestination.VIDEOS.route) {
                                ""
                            } else {
                                stringResource(currentDestination.labelRes)
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        navController.navigate(Routes.SETTINGS) {
                                            launchSingleTop = true
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = stringResource(R.string.cd_settings),
                                    )
                                }
                            },
                        )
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
            MediaNavHost(
                navController = navController,
                vaultQueue = vaultQueue,
                modifier = contentModifier,
            )
        }
    }
}
