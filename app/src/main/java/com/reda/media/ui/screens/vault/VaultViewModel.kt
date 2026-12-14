package com.reda.media.ui.screens.vault

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.data.vault.VaultItem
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
) : ViewModel() {

    val items: StateFlow<List<VaultItem>> = repository.items

    private val lockStateInternal = MutableStateFlow(VaultLockState.LOADING)
    val lockState: StateFlow<VaultLockState> = lockStateInternal.asStateFlow()

    private val pinErrorInternal = MutableStateFlow(false)
    val pinError: StateFlow<Boolean> = pinErrorInternal.asStateFlow()

    private val importingInternal = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = importingInternal.asStateFlow()

    private val pendingConsentInternal = MutableStateFlow<List<VaultItem>>(emptyList())
    val pendingConsent: StateFlow<List<VaultItem>> = pendingConsentInternal.asStateFlow()

    init {
        viewModelScope.launch {
            repository.load()
            val hasPin = repository.pinHash.first() != null
            lockStateInternal.value = if (hasPin) VaultLockState.LOCKED else VaultLockState.NEEDS_PIN
        }
    }

    fun createPin(pin: String, confirmation: String): Boolean {
        if (!VALID_PIN.matches(pin) || pin != confirmation) {
            pinErrorInternal.value = true
            return false
        }
        viewModelScope.launch {
            repository.setPin(pin)
            pinErrorInternal.value = false
            lockStateInternal.value = VaultLockState.UNLOCKED
        }
        return true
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

    fun changePin(current: String, newPin: String, confirmation: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.checkPin(current) &&
                VALID_PIN.matches(newPin) &&
                newPin == confirmation
            if (ok) repository.setPin(newPin)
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

    suspend fun thumbnail(id: String): Bitmap? = repository.thumbnail(id)

    suspend fun photoBytes(id: String): ByteArray? = repository.photoBytes(id)

    fun item(id: String): VaultItem? = repository.itemById(id)

    companion object {
        val VALID_PIN = Regex("^\\d{4,6}$")
    }
}
