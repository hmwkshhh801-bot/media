package com.reda.media.ui.screens.vault

import android.app.Activity
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reda.media.R
import com.reda.media.data.vault.VaultItem
import com.reda.media.data.vault.VaultKind
import com.reda.media.data.vault.VaultState

/**
 * The vault: a PIN gate, then the files that live inside it. Adding files copies and
 * encrypts them, verifies the copy, and only then asks Android to remove the original.
 */
@Composable
fun VaultScreen(
    onOpenPhoto: (String) -> Unit,
    onOpenPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val pendingConsent by viewModel.pendingConsent.collectAsStateWithLifecycle()

    var actionItem by remember { mutableStateOf<VaultItem?>(null) }
    var restoreTarget by remember { mutableStateOf<VaultItem?>(null) }
    var showPinSettings by remember { mutableStateOf(false) }
    var restoreResult by remember { mutableStateOf<Boolean?>(null) }

    // Nothing from the vault should appear in the recents preview or a screenshot.
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.lock() }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.import(uris)
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> viewModel.resolveConsent(result.resultCode == Activity.RESULT_OK) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { target ->
        val item = restoreTarget
        restoreTarget = null
        if (target != null && item != null) {
            viewModel.restore(item.id, target) { ok -> restoreResult = ok }
        }
    }

    LaunchedEffect(pendingConsent) {
        val waiting = pendingConsent
        if (waiting.isEmpty()) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val uris = waiting.mapNotNull { item -> item.originalUri?.let { Uri.parse(it) } }
            if (uris.isEmpty()) {
                viewModel.resolveConsent(false)
            } else {
                val request = runCatching {
                    MediaStore.createDeleteRequest(context.contentResolver, uris)
                }.getOrNull()
                if (request == null) {
                    // The picker returned a document the media store cannot delete for us.
                    viewModel.deleteOriginalsDirectly()
                } else {
                    consentLauncher.launch(
                        IntentSenderRequest.Builder(request.intentSender).build(),
                    )
                }
            }
        } else {
            viewModel.deleteOriginalsDirectly()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (lockState) {
            VaultLockState.LOADING -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
            )

            VaultLockState.NEEDS_PIN -> PinSetup(
                error = pinError,
                onCreate = { pin, confirmation -> viewModel.createPin(pin, confirmation) },
            )

            VaultLockState.LOCKED -> PinEntry(
                error = pinError,
                onUnlock = { pin -> viewModel.unlock(pin) },
            )

            VaultLockState.UNLOCKED -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.vault_items_count, items.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showPinSettings = true }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.vault_pin_settings),
                        )
                    }
                }

                if (importing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (items.isEmpty()) {
                    EmptyVault()
                } else {
                    VaultGrid(
                        items = items,
                        viewModel = viewModel,
                        onOpen = { item ->
                            when (item.kind) {
                                VaultKind.PHOTO -> onOpenPhoto(item.id)
                                else -> onOpenPlayer(item.id)
                            }
                        },
                        onLongPress = { item -> actionItem = item },
                    )
                }
            }
        }

        if (lockState == VaultLockState.UNLOCKED) {
            FloatingActionButton(
                onClick = { picker.launch(arrayOf("image/*", "video/*", "audio/*")) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.vault_add),
                )
            }
        }
    }

    actionItem?.let { item ->
        AlertDialog(
            onDismissRequest = { actionItem = null },
            title = { Text(text = item.displayName) },
            text = { Text(text = stateLabel(item.state)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        restoreTarget = item
                        actionItem = null
                        restoreLauncher.launch(item.displayName)
                    },
                ) { Text(text = stringResource(R.string.vault_restore)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        actionItem = null
                        viewModel.delete(item.id)
                    },
                ) { Text(text = stringResource(R.string.vault_delete)) }
            },
        )
    }

    if (showPinSettings) {
        ChangePinDialog(
            onChange = { current, newPin, confirmation, done ->
                viewModel.changePin(current, newPin, confirmation, done)
            },
            onDismiss = { showPinSettings = false },
        )
    }

    restoreResult?.let { ok ->
        AlertDialog(
            onDismissRequest = { restoreResult = null },
            confirmButton = {
                TextButton(onClick = { restoreResult = null }) {
                    Text(text = stringResource(R.string.close))
                }
            },
            title = { Text(text = stringResource(R.string.vault_restore)) },
            text = {
                Text(
                    text = stringResource(
                        if (ok) R.string.vault_restore_done else R.string.vault_restore_failed,
                    ),
                )
            },
        )
    }
}

@Composable
private fun EmptyVault() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = stringResource(R.string.empty_vault_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = stringResource(R.string.empty_vault_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun VaultGrid(
    items: List<VaultItem>,
    viewModel: VaultViewModel,
    onOpen: (VaultItem) -> Unit,
    onLongPress: (VaultItem) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 110.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(count = items.size, key = { index -> items[index].id }) { index ->
            VaultCell(
                item = items[index],
                viewModel = viewModel,
                onOpen = onOpen,
                onLongPress = onLongPress,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultCell(
    item: VaultItem,
    viewModel: VaultViewModel,
    onOpen: (VaultItem) -> Unit,
    onLongPress: (VaultItem) -> Unit,
) {
    var thumbnail by remember(item.id) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(item.id, item.hasThumbnail) {
        if (item.hasThumbnail) thumbnail = viewModel.thumbnail(item.id)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(
                onClick = { onOpen(item) },
                onLongClick = { onLongPress(item) },
            ),
    ) {
        val image = thumbnail
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = when (item.kind) {
                    VaultKind.VIDEO -> Icons.Filled.VideoLibrary
                    VaultKind.AUDIO -> Icons.Filled.MusicNote
                    VaultKind.PHOTO -> Icons.Filled.PhotoLibrary
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(30.dp),
            )
        }

        if (item.state != VaultState.DONE) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(4.dp),
            ) {
                Text(
                    text = stateLabel(item.state),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun stateLabel(state: VaultState): String = stringResource(
    when (state) {
        VaultState.PENDING -> R.string.vault_state_pending
        VaultState.COPYING -> R.string.vault_state_copying
        VaultState.ENCRYPTING -> R.string.vault_state_encrypting
        VaultState.WAITING_CONSENT -> R.string.vault_state_waiting
        VaultState.DONE -> R.string.vault_state_done
        VaultState.ORIGINAL_KEPT -> R.string.vault_state_original_kept
        VaultState.FAILED -> R.string.vault_state_failed
    },
)

@Composable
private fun PinSetup(error: Boolean, onCreate: (String, String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    PinCard(
        title = stringResource(R.string.vault_pin_create_title),
        body = stringResource(R.string.vault_pin_warning),
        error = error,
    ) {
        PinField(value = pin, label = stringResource(R.string.vault_pin), onChange = { pin = it })
        PinField(
            value = confirmation,
            label = stringResource(R.string.vault_pin_confirm),
            onChange = { confirmation = it },
        )
        Button(
            onClick = { onCreate(pin, confirmation) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.vault_pin_save))
        }
    }
}

@Composable
private fun PinEntry(error: Boolean, onUnlock: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    PinCard(
        title = stringResource(R.string.vault_pin_enter_title),
        body = stringResource(R.string.vault_pin_warning),
        error = error,
    ) {
        PinField(value = pin, label = stringResource(R.string.vault_pin), onChange = { pin = it })
        Button(onClick = { onUnlock(pin) }, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.vault_pin_unlock))
        }
    }
}

@Composable
private fun PinCard(
    title: String,
    body: String,
    error: Boolean,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                content()
                if (error) {
                    Text(
                        text = stringResource(R.string.vault_pin_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PinField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> if (input.length <= 6) onChange(input.filter { it.isDigit() }) },
        label = { Text(text = label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ChangePinDialog(
    onChange: (String, String, String, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.vault_pin_change)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PinField(current, stringResource(R.string.vault_pin_current)) { current = it }
                PinField(newPin, stringResource(R.string.vault_pin_new)) { newPin = it }
                PinField(confirmation, stringResource(R.string.vault_pin_confirm)) {
                    confirmation = it
                }
                if (error) {
                    Text(
                        text = stringResource(R.string.vault_pin_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onChange(current, newPin, confirmation) { ok ->
                        if (ok) onDismiss() else error = true
                    }
                },
            ) { Text(text = stringResource(R.string.vault_pin_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.delete_cancel)) }
        },
    )
}
