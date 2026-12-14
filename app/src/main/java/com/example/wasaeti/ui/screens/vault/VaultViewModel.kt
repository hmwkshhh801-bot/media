package com.example.wasaeti.ui.screens.vault

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.data.vault.VaultCounts
import com.example.wasaeti.data.vault.VaultItem
import com.example.wasaeti.data.vault.VaultPlaybackController
import com.example.wasaeti.data.vault.VaultPlaybackState
import com.example.wasaeti.data.vault.MigrationProgress
import com.example.wasaeti.data.vault.TransferProgress
import com.example.wasaeti.data.vault.VaultRecovery
import com.example.wasaeti.data.vault.VaultRepository
import com.example.wasaeti.data.vault.VaultSession
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the vault screen is showing: the PIN gate or the contents. */
enum class VaultLockState { LOADING, NEEDS_PIN, LOCKED, UNLOCKED }

/** Where a whole-vault backup or restore stands. */
enum class VaultBackupResult { NONE, WORKING, SAVED, RESTORED, NOTHING, FAILED }

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val repository: VaultRepository,
    private val playbackController: VaultPlaybackController,
) : ViewModel() {

    val playback: StateFlow<VaultPlaybackState> = playbackController.state

    fun togglePlayback() = playbackController.togglePlayPause()

    fun closePlayback() = playbackController.close()

    val items: StateFlow<List<VaultItem>> = repository.items

    private val lockStateInternal = MutableStateFlow(VaultLockState.LOADING)
    val lockState: StateFlow<VaultLockState> = lockStateInternal.asStateFlow()

    private val pinErrorInternal = MutableStateFlow(false)
    val pinError: StateFlow<Boolean> = pinErrorInternal.asStateFlow()

    private val importingInternal = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = importingInternal.asStateFlow()

    private val pendingConsentInternal = MutableStateFlow<List<VaultItem>>(emptyList())
    val pendingConsent: StateFlow<List<VaultItem>> = pendingConsentInternal.asStateFlow()

    private val lockModeInternal = MutableStateFlow(LockMode.PATTERN)
    val lockMode: StateFlow<LockMode> = lockModeInternal.asStateFlow()

    /** True when a fingerprint copy of the vault key exists. */
    val biometricEnabled: StateFlow<Boolean> = repository.biometricEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    /** The stored blob the screen needs to run the fingerprint prompt. */
    suspend fun biometricBlob(): String? = repository.biometricBlob()

    /** Adds the fingerprint copy while the vault is open. The PIN is untouched. */
    fun enableBiometric(onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repository.enableBiometricUnlock()) }
    }

    fun disableBiometric() {
        viewModelScope.launch { repository.disableBiometricUnlock() }
    }

    /** Opens the vault with the key the fingerprint just unwrapped. */
    fun unlockWithBiometricKey(keyBytes: ByteArray) {
        if (unlockingInternal.value) return
        unlockingInternal.value = true
        viewModelScope.launch {
            val opened = repository.finishBiometricUnlock(keyBytes)
            if (opened) {
                repository.clearLockFailures()
                lockBlockUntilInternal.value = 0L
                pinErrorInternal.value = false
                repository.load()
                lockStateInternal.value = VaultLockState.UNLOCKED
                unlockingInternal.value = false
                startMigration()
            } else {
                unlockingInternal.value = false
                pinErrorInternal.value = true
            }
        }
    }

    /** Counts and three empty tiles the locked screen may show, no names. */
    val lockedSummary: StateFlow<VaultCounts> = repository.lockedSummary
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VaultCounts(),
        )

    val indexDamaged: StateFlow<Boolean> = repository.indexDamaged
    val indexRecovered: StateFlow<Boolean> = repository.indexRecovered

    fun dismissRecoveredNotice() = repository.clearRecoveredNotice()
    val transfer: StateFlow<TransferProgress?> = repository.transfer
    val migration: StateFlow<MigrationProgress> = repository.migration

    private val securityQuestionInternal = MutableStateFlow<String?>(null)
    val securityQuestion: StateFlow<String?> = securityQuestionInternal.asStateFlow()

    /** True right after the first lock is created and no question has been set yet. */
    private val needsSecuritySetupInternal = MutableStateFlow(false)
    val needsSecuritySetup: StateFlow<Boolean> = needsSecuritySetupInternal.asStateFlow()

    private val recoveryStepInternal = MutableStateFlow(RecoveryStep.NONE)
    val recoveryStep: StateFlow<RecoveryStep> = recoveryStepInternal.asStateFlow()

    private val recoveryErrorInternal = MutableStateFlow(false)
    val recoveryError: StateFlow<Boolean> = recoveryErrorInternal.asStateFlow()

    private val recoveryBlockUntilInternal = MutableStateFlow(0L)
    val recoveryBlockUntil: StateFlow<Long> = recoveryBlockUntilInternal.asStateFlow()

    /** The answer was right, but the vault key was never wrapped with it. */
    private val unlockingInternal = MutableStateFlow(false)

    /** True while the lock is being checked, so the screen can show it is working. */
    val unlocking: StateFlow<Boolean> = unlockingInternal.asStateFlow()

    private val lockBlockUntilInternal = MutableStateFlow(0L)
    val lockBlockUntil: StateFlow<Long> = lockBlockUntilInternal.asStateFlow()

    private val recoveryStaleInternal = MutableStateFlow(false)
    val recoveryStale: StateFlow<Boolean> = recoveryStaleInternal.asStateFlow()

    private var recoveryGranted = false

    /**
     * Thumbnails already decrypted in this session, so returning to the grid is instant.
     * Bounded, so a vault with thousands of files cannot grow memory without limit.
     */
    private val thumbnails = object : LinkedHashMap<String, Bitmap>(160, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>): Boolean =
            size > MAX_THUMBNAILS
    }

    init {
        viewModelScope.launch {
            // The file index is encrypted with the vault key, so it is only read once the
            // user has unlocked: nothing about the vault is in memory before that.
            val hasPin = repository.pinHash.first() != null
            lockModeInternal.value = if (repository.lockMode.first() == "PIN") {
                LockMode.PIN
            } else {
                LockMode.PATTERN
            }
            securityQuestionInternal.value = repository.securityQuestion.first()
            lockStateInternal.value = if (hasPin) VaultLockState.LOCKED else VaultLockState.NEEDS_PIN
        }
        // The app tells the vault to shut when he leaves it for another section, even when
        // this view model is kept alive in the background.
        viewModelScope.launch {
            VaultSession.lockRequests.drop(1).collect {
                lock()
                lockStateInternal.value =
                    if (repository.pinHash.first() != null) VaultLockState.LOCKED else VaultLockState.NEEDS_PIN
            }
        }
    }

    fun createPin(secret: String, confirmation: String, mode: LockMode): Boolean {
        val valid = if (mode == LockMode.PIN) VALID_PIN.matches(secret) else VALID_PATTERN.matches(secret)
        if (!valid || secret != confirmation) {
            pinErrorInternal.value = true
            return false
        }
        viewModelScope.launch {
            repository.setPin(secret, if (mode == LockMode.PIN) "PIN" else "PATTERN")
            repository.unlockVaultKey(secret)
            repository.load()
            lockModeInternal.value = mode
            pinErrorInternal.value = false
            lockStateInternal.value = VaultLockState.UNLOCKED
            needsSecuritySetupInternal.value = repository.securityQuestion.first() == null
            startMigration()
        }
        return true
    }

    /** Saves the security question and answer that make a forgotten lock recoverable. */
    fun saveSecurityQuestion(questionId: String, answer: String, onDone: (Boolean) -> Unit) {
        if (!VaultRecovery.isValidQuestion(questionId)) {
            onDone(false)
            return
        }
        if (VaultRecovery.normalize(answer).isEmpty()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            // The same answer also wraps a copy of the vault key, so it can recover the
            // vault itself and not only the screen. It only counts when that copy exists.
            val wrapped = repository.saveSecurityQuestionWithWrap(questionId, answer)
            if (wrapped) securityQuestionInternal.value = questionId
            onDone(wrapped)
        }
    }

    /** Called after the success message, to move on into the app. */
    fun finishSecuritySetup() {
        needsSecuritySetupInternal.value = false
    }

    fun skipSecuritySetup() {
        needsSecuritySetupInternal.value = false
    }

    fun startRecovery() {
        if (securityQuestionInternal.value == null) return
        recoveryGranted = false
        recoveryErrorInternal.value = false
        recoveryStepInternal.value = RecoveryStep.ANSWER
        viewModelScope.launch {
            recoveryBlockUntilInternal.value = repository.recoveryStatus().blockUntilMs
        }
    }

    fun cancelRecovery() {
        recoveryGranted = false
        recoveryStaleInternal.value = false
        recoveryErrorInternal.value = false
        recoveryStepInternal.value = RecoveryStep.NONE
    }

    fun submitAnswer(answer: String) {
        viewModelScope.launch {
            if (System.currentTimeMillis() < recoveryBlockUntilInternal.value) return@launch
            val answerRight = repository.checkAnswer(answer)
            if (answerRight && repository.unlockVaultKeyWithAnswer(answer)) {
                recoveryStaleInternal.value = false
                recoveryGranted = true
                recoveryErrorInternal.value = false
                repository.clearRecoveryFailures()
                recoveryBlockUntilInternal.value = 0L
                recoveryStepInternal.value = RecoveryStep.RESET
            } else if (answerRight) {
                // A question set before this version has no copy of the vault key.
                recoveryStaleInternal.value = true
                recoveryErrorInternal.value = false
            } else {
                val status = repository.recordRecoveryFailure()
                recoveryErrorInternal.value = true
                recoveryBlockUntilInternal.value = status.blockUntilMs
            }
        }
    }

    /** Creates the new lock after a correct answer. */
    fun finishReset(secret: String, confirmation: String, mode: LockMode): Boolean {
        if (!recoveryGranted) return false
        val valid = if (mode == LockMode.PIN) VALID_PIN.matches(secret) else VALID_PATTERN.matches(secret)
        if (!valid || secret != confirmation) {
            pinErrorInternal.value = true
            return false
        }
        viewModelScope.launch {
            repository.setPin(secret, if (mode == LockMode.PIN) "PIN" else "PATTERN")
            // The key was already rebuilt from the security answer; wrap it under the new lock.
            repository.wrapUnderSecret(secret)
            repository.load()
            lockModeInternal.value = mode
            pinErrorInternal.value = false
            recoveryGranted = false
            recoveryStepInternal.value = RecoveryStep.NONE
            lockStateInternal.value = VaultLockState.UNLOCKED
            needsSecuritySetupInternal.value = false
            startMigration()
        }
        return true
    }

    fun chooseLockMode(mode: LockMode) {
        lockModeInternal.value = mode
        pinErrorInternal.value = false
    }

    fun unlock(pin: String) {
        if (unlockingInternal.value) return
        unlockingInternal.value = true
        viewModelScope.launch {
            if (System.currentTimeMillis() < lockBlockUntilInternal.value) {
                unlockingInternal.value = false
                return@launch
            }
            // One derivation does both jobs now: it proves the secret and unwraps the
            // vault key, so the wait after the last dot is a single slow step.
            val result = repository.unlockWithSecret(pin)
            if (result) {
                repository.clearLockFailures()
                lockBlockUntilInternal.value = 0L
                repository.load()
                pinErrorInternal.value = false
                lockStateInternal.value = VaultLockState.UNLOCKED
                unlockingInternal.value = false
                startMigration()
            } else {
                val status = repository.recordLockFailure()
                lockBlockUntilInternal.value = status.blockUntilMs
                pinErrorInternal.value = true
                unlockingInternal.value = false
            }
        }
    }

    /** Loads the wait left on the lock screen, if any. */
    fun refreshLockCooldown() {
        viewModelScope.launch {
            lockBlockUntilInternal.value = repository.lockAttemptStatus().blockUntilMs
        }
    }

    /** Re-encrypts any file still using the old key, without blocking the screen. */
    private fun startMigration() {
        viewModelScope.launch { repository.migrateLegacyFiles() }
    }

    fun changePin(
        current: String,
        newSecret: String,
        confirmation: String,
        mode: LockMode,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val valid = if (mode == LockMode.PIN) {
                VALID_PIN.matches(newSecret)
            } else {
                VALID_PATTERN.matches(newSecret)
            }
            val ok = repository.checkPin(current) && valid && newSecret == confirmation
            if (ok) {
                val wasUnlocked = lockStateInternal.value == VaultLockState.UNLOCKED
                // The current secret rebuilds the vault key so it can be wrapped again
                // under the new one; nothing is re-encrypted, only the wrapping changes.
                if (repository.unlockVaultKey(current)) {
                    repository.setPin(newSecret, if (mode == LockMode.PIN) "PIN" else "PATTERN")
                    repository.wrapUnderSecret(newSecret)
                    // Proof, not a claim: the new passcode has to open the copy of the
                    // vault key that was just written for it, before anything is reported
                    // as changed. If it cannot, the change failed and he is told so,
                    // instead of being locked out on the next unlock.
                    if (!repository.unlockWithSecret(newSecret)) {
                        onDone(false)
                        return@launch
                    }
                    lockModeInternal.value = mode
                    if (!wasUnlocked) repository.lockVaultKey()
                } else {
                    onDone(false)
                    return@launch
                }
            }
            onDone(ok)
        }
    }

    fun lock() {
        viewModelScope.launch {
            if (repository.pinHash.first() != null) {
                // Dropping the key is what actually locks the vault: without it the files
                // cannot be read, even by this app.
                repository.lockVaultKey()
                // A hidden file must not keep playing after the vault is locked.
                playbackController.close()
                lockStateInternal.value = VaultLockState.LOCKED
            }
        }
    }

    enum class RecoveryStep { NONE, ANSWER, RESET }

    fun clearPinError() {
        pinErrorInternal.value = false
    }

    fun import(uris: List<Uri>) {
        viewModelScope.launch {
            importingInternal.value = true
            val awaitingConsent = repository.import(uris)
            pendingConsentInternal.value = awaitingConsent
            importingInternal.value = false
        }
    }

    fun resolveConsent(granted: Boolean) {
        val waiting = pendingConsentInternal.value
        pendingConsentInternal.value = emptyList()
        viewModelScope.launch { repository.resolveConsent(waiting, granted) }
    }

    fun deleteOriginalsDirectly() {
        val waiting = pendingConsentInternal.value
        pendingConsentInternal.value = emptyList()
        viewModelScope.launch { repository.deleteOriginalsDirectly(waiting) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteFromVault(id) }
    }

    fun restore(id: String, target: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repository.restore(id, target)) }
    }

    /** True while a whole-vault backup file is being written or read. */
    private val backupResultInternal = MutableStateFlow(VaultBackupResult.NONE)
    val backupResult: StateFlow<VaultBackupResult> = backupResultInternal.asStateFlow()

    /** Saves every encrypted vault file plus the lock settings into one file the user picks. */
    fun exportVaultBackup(target: Uri) {
        backupResultInternal.value = VaultBackupResult.WORKING
        viewModelScope.launch {
            val saved = repository.exportBackup(target)
            backupResultInternal.value =
                if (saved) VaultBackupResult.SAVED else VaultBackupResult.FAILED
        }
    }

    /** Adds whatever the backup holds that this vault is missing. Nothing is replaced. */
    fun restoreVaultBackup(source: Uri) {
        backupResultInternal.value = VaultBackupResult.WORKING
        viewModelScope.launch {
            val restored = repository.importBackup(source)
            backupResultInternal.value = when {
                restored > 0 -> VaultBackupResult.RESTORED
                restored == 0 -> VaultBackupResult.NOTHING
                else -> VaultBackupResult.FAILED
            }
        }
    }

    fun clearBackupResult() {
        backupResultInternal.value = VaultBackupResult.NONE
    }

    /**
     * The thumbnail if it is already decrypted in this session, without decrypting anything.
     * The grid asks for this first, so scrolling back to a photo shows its picture at once
     * instead of the placeholder and a decrypt it had already done.
     */
    fun cachedThumbnail(id: String): Bitmap? = thumbnails[id]

    suspend fun thumbnail(id: String): Bitmap? {
        thumbnails[id]?.let { return it }
        val loaded = repository.thumbnail(id) ?: return null
        thumbnails[id] = loaded
        return loaded
    }

    suspend fun photoBytes(id: String): ByteArray? = repository.photoBytes(id)

    fun item(id: String): VaultItem? = repository.itemById(id)

    companion object {
        private const val MAX_THUMBNAILS = 240

        val VALID_PIN = Regex("^\\d{4,6}$")
        val VALID_PATTERN = Regex("^\\d(-\\d){3,8}$")
    }
}
