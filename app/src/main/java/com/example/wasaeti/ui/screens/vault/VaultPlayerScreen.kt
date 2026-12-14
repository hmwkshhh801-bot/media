package com.example.wasaeti.ui.screens.vault

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.Player
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wasaeti.ui.player.VideoPlayerSurface

/**
 * The vault player. It plays through the vault's own data source, so nothing is
 * decrypted to disk and no external player ever sees the file, and it uses the same
 * surface and controls as the normal player.
 */
@Composable
fun VaultPlayerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VaultPlayerViewModel = hiltViewModel(),
) {
    SecureScreen()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var player by remember { mutableStateOf<Player?>(null) }

    LaunchedEffect(viewModel.id) {
        viewModel.start()
        player = viewModel.player()
    }

    VideoPlayerSurface(
        player = player,
        title = viewModel.item?.displayName.orEmpty(),
        startPositionMs = viewModel.startPosition(),
        onSavePosition = { viewModel.rememberPosition() },
        onBack = onBack,
        onMinimize = {
            viewModel.minimize()
            onBack()
        },
        modifier = modifier.fillMaxSize(),
    )

    DisposableEffect(Unit) {
        onDispose {
            // Leaving keeps the sound going only when it was shrunk into the mini player.
            if (!viewModel.state.value.minimized) viewModel.close()
        }
    }
}
