package com.reda.media.ui.screens.vault

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.data.vault.VaultItem
import com.reda.media.data.vault.VaultPlaybackController
import com.reda.media.data.vault.VaultPlaybackState
import com.reda.media.data.vault.VaultRecovery
import com.reda.media.data.vault.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the vault screen is showing: the PIN gate or the contents. */
enum class VaultLockState { LOADING, NEEDS_PIN, LOCKED, UNLOCKED }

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

    private var recoveryGranted = false

    /** Thumbnails already decrypted in this session, so returning to the grid is instant. */
    private val thumbnails = mutableMapOf<String, Bitmap>()

    init {
        viewModelScope.launch {
            repository.load()
            val hasPin = repository.pinHash.first() != null
            lockModeInternal.value = if (repository.lockMode.first() == "PIN") {
                LockMode.PIN
            } else {
                LockMode.PATTERN
            }
            securityQuestionInternal.value = repository.securityQuestion.first()
            lockStateInternal.value = if (hasPin) VaultLockState.LOCKED else VaultLockState.NEEDS_PIN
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
            lockModeInternal.value = mode
            pinErrorInternal.value = false
            lockStateInternal.value = VaultLockState.UNLOCKED
            needsSecuritySetupInternal.value = repository.securityQuestion.first() == null
        }
        return true
    }

    /** Saves the security question and answer that make a forgotten lock recoverable. */
    fun saveSecurityQuestion(questionId: String, answer: String): Boolean {
        if (!VaultRecovery.isValidQuestion(questionId)) return false
        if (VaultRecovery.normalize(answer).isEmpty()) return false
        viewModelScope.launch {
            repository.setSecurityQuestion(questionId, answer)
            securityQuestionInternal.value = questionId
        }
        return true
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
        recoveryErrorInternal.value = false
        recoveryStepInternal.value = RecoveryStep.NONE
    }

    fun submitAnswer(answer: String) {
        viewModelScope.launch {
            if (System.currentTimeMillis() < recoveryBlockUntilInternal.value) return@launch
            if (repository.checkAnswer(answer)) {
                recoveryGranted = true
                recoveryErrorInternal.value = false
                repository.clearRecoveryFailures()
                recoveryBlockUntilInternal.value = 0L
                recoveryStepInternal.value = RecoveryStep.RESET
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
            lockModeInternal.value = mode
            pinErrorInternal.value = false
            recoveryGranted = false
            recoveryStepInternal.value = RecoveryStep.NONE
            lockStateInternal.value = VaultLockState.UNLOCKED
            needsSecuritySetupInternal.value = false
        }
        return true
    }

    fun chooseLockMode(mode: LockMode) {
        lockModeInternal.value = mode
        pinErrorInternal.value = false
    }

    fun unlock(pin: String) {
        viewModelScope.launch {
            if (repository.checkPin(pin)) {
                pinErrorInternal.value = false
                lockStateInternal.value = VaultLockState.UNLOCKED
            } else {
                pinErrorInternal.value = true
            }
        }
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
                repository.setPin(newSecret, if (mode == LockMode.PIN) "PIN" else "PATTERN")
                lockModeInternal.value = mode
            }
            onDone(ok)
        }
    }

    fun lock() {
        viewModelScope.launch {
            if (repository.pinHash.first() != null) {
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

    suspend fun thumbnail(id: String): Bitmap? {
        thumbnails[id]?.let { return it }
        val loaded = repository.thumbnail(id) ?: return null
        thumbnails[id] = loaded
        return loaded
    }

    suspend fun photoBytes(id: String): ByteArray? = repository.photoBytes(id)

    fun item(id: String): VaultItem? = repository.itemById(id)

    companion object {
        val VALID_PIN = Regex("^\\d{4,6}$")
        val VALID_PATTERN = Regex("^\\d(-\\d){3,8}$")
    }
}
