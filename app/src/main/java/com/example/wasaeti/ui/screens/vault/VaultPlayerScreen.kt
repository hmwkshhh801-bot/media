package com.example.wasaeti.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import com.example.wasaeti.ui.components.rememberGuardedBack
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.wasaeti.ui.player.VideoPlayerSurface

/**
 * The vault player. It plays through the vault's own data source, so no external player
 * ever sees the file, and it uses the same surface and controls as the normal player -
 * the same component, not a copy of it.
 */
@Composable
fun VaultPlayerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VaultPlayerViewModel = hiltViewModel(),
) {
    val guardedBack = rememberGuardedBack(onBack)
    SecureScreen()
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The player is created after the encrypted copy is ready, so the screen follows it
    // instead of reading it once and being left with a black surface.
    val player by viewModel.playerFlow.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel.id) { viewModel.start() }


    DisposableEffect(Unit) {
        onDispose {
            // Leaving keeps the sound going only when it was shrunk into the mini player.
            if (!viewModel.state.value.minimized) viewModel.close()
        }
    }

    // The screen itself. Without this the vault player was an empty black page with the
    // sound of the video playing behind it: the state, the player and the close were all
    // here, and the surface that draws the picture was never rendered.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        VideoPlayerSurface(
            player = player,
            title = state.title,
            onBack = guardedBack,
            startPositionMs = remember(viewModel.id) { viewModel.startPosition() },
            onSavePosition = { viewModel.rememberPosition() },
            onMinimize = {
                // Minimising means leaving this screen while the sound keeps going: the
                // row used to flip a flag and leave the full screen sitting there, which
                // is a control that looks like it did nothing.
                viewModel.minimize()
                guardedBack()
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
