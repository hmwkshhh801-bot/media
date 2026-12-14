package com.example.wasaeti.ui.screens.vault

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.wasaeti.R
import com.example.wasaeti.ui.player.VideoPlayerSurface

/**
 * The vault player. It plays through the vault's own data source, so nothing is
 * decrypted to disk and no external player ever sees the file, and it uses the same
 * surface and controls as the normal player. Tapping the picture shows the same two
 * actions the vault's photo viewer has: put the file back on the phone, or delete it.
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
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.id) {
        viewModel.start()
        player = viewModel.player()
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { target ->
        if (target != null) viewModel.restore(viewModel.id, target) { }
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
        onRestore = { restoreLauncher.launch("vault-${viewModel.item?.displayName ?: viewModel.id}") },
        onDelete = { confirmDelete = true },
        modifier = modifier.fillMaxSize(),
    )

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(text = stringResource(R.string.vault_delete_title)) },
            text = { Text(text = stringResource(R.string.vault_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(viewModel.id) { onBack() }
                }) { Text(text = stringResource(R.string.vault_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            // Leaving keeps the sound going only when it was shrunk into the mini player.
            if (!viewModel.state.value.minimized) viewModel.close()
        }
    }
}
