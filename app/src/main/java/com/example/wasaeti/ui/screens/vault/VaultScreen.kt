package com.example.wasaeti.ui.screens.vault

import android.app.Activity
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.example.wasaeti.R
import com.example.wasaeti.data.vault.VaultBiometric
import kotlinx.coroutines.launch
import com.example.wasaeti.data.vault.VaultItem
import com.example.wasaeti.data.vault.VaultKind
import com.example.wasaeti.data.vault.VaultState

/**
 * The vault: a lock gate, then the files that live inside it. Adding files copies and
 * encrypts them, verifies the copy, and only then asks Android to remove the original.
 */
@Composable
fun VaultScreen(
    onOpenPhoto: (String) -> Unit,
    onOpenPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
    pendingUris: MutableList<Uri> = mutableListOf(),
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? ComponentActivity
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val pendingConsent by viewModel.pendingConsent.collectAsStateWithLifecycle()
    val lockMode by viewModel.lockMode.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val needsSecuritySetup by viewModel.needsSecuritySetup.collectAsStateWithLifecycle()
    val recoveryStep by viewModel.recoveryStep.collectAsStateWithLifecycle()
    val recoveryError by viewModel.recoveryError.collectAsStateWithLifecycle()
    val recoveryBlockUntil by viewModel.recoveryBlockUntil.collectAsStateWithLifecycle()
    val securityQuestion by viewModel.securityQuestion.collectAsStateWithLifecycle()
    val recoveryStale by viewModel.recoveryStale.collectAsStateWithLifecycle()
    val indexDamaged by viewModel.indexDamaged.collectAsStateWithLifecycle()
    val indexRecovered by viewModel.indexRecovered.collectAsStateWithLifecycle()
    val lockBlockUntil by viewModel.lockBlockUntil.collectAsStateWithLifecycle()
    val unlocking by viewModel.unlocking.collectAsStateWithLifecycle()
    val lockedSummary by viewModel.lockedSummary.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val biometricAvailable = remember { VaultBiometric.isAvailable(context) }
    val transfer by viewModel.transfer.collectAsStateWithLifecycle()
    val backupResult by viewModel.backupResult.collectAsStateWithLifecycle()

    // The card is what he sees first; the pad appears when he asks to open the vault.
    var showLockEntry by remember { mutableStateOf(false) }
    val biometricScope = androidx.compose.runtime.rememberCoroutineScope()

    /** Asks the phone for a fingerprint, then opens the vault with the key it unwraps. */
    fun promptFingerprint() {
        val activity = context as? androidx.fragment.app.FragmentActivity ?: return
        biometricScope.launch {
            val blob = viewModel.biometricBlob() ?: return@launch
            val cipher = VaultBiometric.unlockCipher(blob) ?: return@launch
            val body = VaultBiometric.bodyOf(blob) ?: return@launch
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult,
                    ) {
                        val opened = result.cryptoObject?.cipher ?: cipher
                        val keyBytes = VaultBiometric.open(opened, body) ?: return
                        viewModel.unlockWithBiometricKey(keyBytes)
                    }
                },
            )
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(context.getString(R.string.vault_fingerprint_title))
                    .setSubtitle(context.getString(R.string.vault_fingerprint_subtitle))
                    .setNegativeButtonText(context.getString(R.string.close))
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    .build(),
                BiometricPrompt.CryptoObject(cipher),
            )
        }
    }
    var showBackup by remember { mutableStateOf(false) }

    LaunchedEffect(lockState) {
        if (lockState == VaultLockState.LOCKED) viewModel.refreshLockCooldown()
        if (lockState == VaultLockState.UNLOCKED) showLockEntry = false
    }

    // Photos handed over from the photo tab are taken in as soon as the vault is open.
    LaunchedEffect(lockState, pendingUris.size) {
        if (lockState == VaultLockState.UNLOCKED && pendingUris.isNotEmpty()) {
            val batch = pendingUris.toList()
            pendingUris.clear()
            viewModel.import(batch)
        }
    }

    var actionItem by remember { mutableStateOf<VaultItem?>(null) }
    var confirmDelete by remember { mutableStateOf<VaultItem?>(null) }
    var restoreTarget by remember { mutableStateOf<VaultItem?>(null) }
    var showPinSettings by remember { mutableStateOf(false) }

    var restoreResult by remember { mutableStateOf<Boolean?>(null) }

    // True while the phone is showing a system file picker or delete confirmation. Those
    // cover this screen, which is not the same as the user leaving the app.
    var systemFlow by remember { mutableStateOf(false) }
    var coveredAt by remember { mutableStateOf(0L) }

    // Nothing from the vault should appear in the recents preview or a screenshot.
    SecureScreen()

    // Lock when the whole app goes to the background. The screen's own lifecycle goes to
    // STOPPED whenever another screen covers it, so it cannot be used here.
    DisposableEffect(activity) {
        if (activity == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    if (systemFlow) {
                        coveredAt = System.currentTimeMillis()
                    } else {
                        viewModel.lock()
                    }
                }
            }
            activity.lifecycle.addObserver(observer)
            onDispose { activity.lifecycle.removeObserver(observer) }
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        systemFlow = false
        val away = coveredAt > 0L && System.currentTimeMillis() - coveredAt > 60_000L
        coveredAt = 0L
        if (uris.isNotEmpty()) viewModel.import(uris)
        if (away) viewModel.lock()
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        systemFlow = false
        viewModel.resolveConsent(result.resultCode == Activity.RESULT_OK)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { target ->
        val item = restoreTarget
        restoreTarget = null
        if (target != null && item != null) {
            viewModel.restore(item.id, target) { ok -> restoreResult = ok }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { target ->
        systemFlow = false
        if (target != null) viewModel.exportVaultBackup(target)
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { source ->
        systemFlow = false
        if (source != null) viewModel.restoreVaultBackup(source)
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
                    systemFlow = true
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

            VaultLockState.NEEDS_PIN -> LockSetup(
                mode = lockMode,
                error = pinError,
                onModeChange = { viewModel.chooseLockMode(it) },
                onCreate = { secret, confirmation, mode ->
                    viewModel.createPin(secret, confirmation, mode)
                },
            )

            VaultLockState.LOCKED -> if (!showLockEntry) {
                VaultLockedHome(
                    summary = lockedSummary,
                    fingerprintAvailable = biometricAvailable && biometricEnabled,
                    onOpen = { showLockEntry = true },
                    onFingerprint = { promptFingerprint() },
                    onAdd = { showLockEntry = true },
                )
            } else LockEntry(
                mode = lockMode,
                error = pinError,
                canRecover = securityQuestion != null,
                blockUntilMs = lockBlockUntil,
                unlocking = unlocking,
                onUnlock = { secret -> viewModel.unlock(secret) },
                onForgot = { viewModel.startRecovery() },
            )

            VaultLockState.UNLOCKED -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vault_items_count, items.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (importing) {
                            Text(
                                text = transfer?.let { moving ->
                                    stringResource(
                                        R.string.vault_importing_file,
                                        moving.name,
                                        (moving.fraction * 100).toInt(),
                                    )
                                } ?: stringResource(R.string.vault_importing),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (biometricAvailable) {
                        // Turns the fingerprint copy on and off. It is only offered on a
                        // phone that has a sensor, and it never replaces the PIN.
                        IconButton(
                            onClick = {
                                if (biometricEnabled) {
                                    viewModel.disableBiometric()
                                } else {
                                    viewModel.enableBiometric { ok ->
                                        android.widget.Toast.makeText(
                                            context,
                                            context.getString(
                                                if (ok) {
                                                    R.string.vault_fingerprint_enabled
                                                } else {
                                                    R.string.vault_fingerprint_failed
                                                },
                                            ),
                                            android.widget.Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = stringResource(R.string.vault_open_fingerprint),
                                tint = if (biometricEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            viewModel.clearBackupResult()
                            showBackup = true
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Backup,
                            contentDescription = stringResource(R.string.vault_backup),
                        )
                    }
                    IconButton(onClick = { showPinSettings = true }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.vault_pin_settings),
                        )
                    }
                }

                if (importing) {
                    val moving = transfer
                    if (moving != null) {
                        LinearProgressIndicator(
                            progress = { moving.fraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                if (indexDamaged) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.vault_index_damaged),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (indexRecovered) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clickable { viewModel.dismissRecoveredNotice() },
                    ) {
                        Text(
                            text = stringResource(R.string.vault_index_recovered),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // A vault whose index could not be read is not an empty vault: saying so
                // told him his files were gone when every one of them was still on disk.
                if (items.isEmpty() && !indexDamaged && !indexRecovered) {
                    EmptyVault(onAdd = { launchPicker(picker, onCover = { systemFlow = true }) })
                } else {
                    VaultGrid(
                        items = items,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f),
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
                onClick = { launchPicker(picker, onCover = { systemFlow = true }) },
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

        // The security question appears once, straight after the first lock is created.
        if (lockState == VaultLockState.UNLOCKED && needsSecuritySetup) {
            Surface(modifier = Modifier.fillMaxSize()) {
                SecurityQuestionScreen(
                    initialQuestion = securityQuestion,
                    onSave = { question, answer, done ->
                        viewModel.saveSecurityQuestion(question, answer, done)
                    },
                    onSkip = { viewModel.skipSecuritySetup() },
                    onDone = { viewModel.finishSecuritySetup() },
                )
            }
        }

        if (lockState == VaultLockState.LOCKED && recoveryStep == VaultViewModel.RecoveryStep.ANSWER) {
            Surface(modifier = Modifier.fillMaxSize()) {
                RecoveryAnswerScreen(
                    questionId = securityQuestion,
                    error = recoveryError,
                    blockUntilMs = recoveryBlockUntil,
                    stale = recoveryStale,
                    onSubmit = { answer -> viewModel.submitAnswer(answer) },
                    onCancel = { viewModel.cancelRecovery() },
                )
            }
        }

        if (lockState == VaultLockState.LOCKED && recoveryStep == VaultViewModel.RecoveryStep.RESET) {
            Surface(modifier = Modifier.fillMaxSize()) {
                LockSetup(
                    mode = lockMode,
                    error = pinError,
                    onModeChange = { viewModel.chooseLockMode(it) },
                    onCreate = { secret, confirmation, mode ->
                        viewModel.finishReset(secret, confirmation, mode)
                    },
                )
            }
        }

        if (lockState == VaultLockState.UNLOCKED && playback.active && playback.minimized) {
            MiniPlayer(
                title = playback.title,
                isPlaying = playback.isPlaying,
                onToggle = { viewModel.togglePlayback() },
                onExpand = { playback.itemId?.let(onOpenPlayer) },
                onClose = { viewModel.closePlayback() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 88.dp),
            )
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
                        restoreLauncher.launch(exportName(item))
                    },
                ) { Text(text = stringResource(R.string.vault_restore)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        actionItem = null
                        confirmDelete = item
                    },
                ) { Text(text = stringResource(R.string.vault_delete)) }
            },
        )
    }

    if (showBackup) {
        VaultBackupDialog(
            result = backupResult,
            onExport = {
                systemFlow = true
                backupExportLauncher.launch(backupFileName())
            },
            onRestore = {
                systemFlow = true
                backupImportLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = {
                showBackup = false
                viewModel.clearBackupResult()
            },
        )
    }

    if (showPinSettings) {
        // A screen, not a dialog: a dialog cannot lay out three entry boxes and a full
        // keypad on a phone, so the pad was clipped away and the passcode could not be
        // typed at all. This is the same screen he specified for creating the lock.
        ChangeVaultPinScreen(
            currentMode = lockMode,
            onChange = { current, newSecret, confirmation, mode, done ->
                viewModel.changePin(current, newSecret, confirmation, mode, done)
            },
            onClose = { showPinSettings = false },
        )
    }

    confirmDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(text = stringResource(R.string.vault_delete_title)) },
            text = { Text(text = stringResource(R.string.vault_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = null
                        viewModel.delete(item.id)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.vault_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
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

private fun launchPicker(
    launcher: androidx.activity.result.ActivityResultLauncher<Array<String>>,
    onCover: () -> Unit,
) {
    onCover()
    // The generic type is included on purpose: some providers hand a video over with no
    // type at all, and without this the picker hides those files completely.
    launcher.launch(arrayOf("image/*", "video/*", "audio/*", "application/octet-stream"))
}

@Composable
private fun MiniPlayer(
    title: String,
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        onClick = onExpand,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.player_pause else R.string.cd_play,
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.close),
                )
            }
        }
    }
}

@Composable
private fun EmptyVault(onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        }
        Text(
            text = stringResource(R.string.empty_vault_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            text = stringResource(R.string.empty_vault_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        Button(
            onClick = onAdd,
            modifier = Modifier.padding(top = 18.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.vault_add),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun VaultGrid(
    items: List<VaultItem>,
    viewModel: VaultViewModel,
    onOpen: (VaultItem) -> Unit,
    onLongPress: (VaultItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 110.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
    // Seeded from the session's decrypted set: a photo he has already seen shows its
    // picture the instant it scrolls back, with no placeholder and no second decrypt.
    var thumbnail by remember(item.id) {
        mutableStateOf(viewModel.cachedThumbnail(item.id))
    }

    LaunchedEffect(item.id, item.hasThumbnail) {
        if (item.hasThumbnail && thumbnail == null) thumbnail = viewModel.thumbnail(item.id)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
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
                    .size(28.dp),
            )
        }

        if (item.kind != VaultKind.PHOTO) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Icon(
                    imageVector = if (item.kind == VaultKind.VIDEO) {
                        Icons.Filled.VideoLibrary
                    } else {
                        Icons.Filled.MusicNote
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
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

/** The name the phone should save under, with the extension the file really has. */
private fun exportName(item: VaultItem): String {
    val name = item.displayName.ifBlank { "vault-file" }
    if (name.substringAfterLast('.', "").length in 2..5) return name
    val extension = when {
        item.mimeType.contains("mp4") -> "mp4"
        item.mimeType.contains("quicktime") -> "mov"
        item.mimeType.contains("matroska") -> "mkv"
        item.mimeType.contains("webm") -> "webm"
        item.mimeType.contains("3gpp") -> "3gp"
        item.mimeType.contains("mpeg") -> "mp3"
        item.mimeType.contains("aac") -> "aac"
        item.mimeType.contains("wav") -> "wav"
        item.mimeType.contains("flac") -> "flac"
        item.mimeType.contains("ogg") -> "ogg"
        item.mimeType.contains("jpeg") -> "jpg"
        item.mimeType.contains("png") -> "png"
        item.mimeType.contains("gif") -> "gif"
        item.mimeType.contains("webp") -> "webp"
        item.mimeType.contains("pdf") -> "pdf"
        else -> "bin"
    }
    return "$name.$extension"
}

private fun backupFileName(): String {
    val stamp = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .format(java.util.Date())
    return "media-vault-$stamp.mvb"
}

/** Saving and restoring the whole vault, kept off the main grid so it cannot be hit by accident. */
@Composable
private fun VaultBackupDialog(
    result: VaultBackupResult,
    onExport: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.vault_backup)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.vault_backup_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = onExport,
                    enabled = result != VaultBackupResult.WORKING,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(text = stringResource(R.string.vault_backup_export)) }
                Button(
                    onClick = onRestore,
                    enabled = result != VaultBackupResult.WORKING,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(text = stringResource(R.string.vault_backup_restore)) }
                val message = when (result) {
                    VaultBackupResult.WORKING -> stringResource(R.string.vault_backup_working)
                    VaultBackupResult.SAVED -> stringResource(R.string.vault_backup_saved)
                    VaultBackupResult.RESTORED -> stringResource(R.string.vault_backup_restored)
                    VaultBackupResult.NOTHING -> stringResource(R.string.vault_backup_nothing)
                    VaultBackupResult.FAILED -> stringResource(R.string.vault_backup_failed)
                    VaultBackupResult.NONE -> null
                }
                message?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (result == VaultBackupResult.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.close)) }
        },
    )
}
